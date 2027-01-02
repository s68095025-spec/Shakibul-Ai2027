package com.shakibulai.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var statusLabel: TextView
    private lateinit var conversation: TextView
    private lateinit var prompt: EditText
    private lateinit var tokenInput: EditText
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val prefs by lazy { getSharedPreferences("assistant_secure_config", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 24)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "SHAKIBUL AI"
            textSize = 27f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 12)
        }
        statusLabel = TextView(this).apply {
            text = "সংযোগের জন্য সার্ভার টোকেন সেট করুন।"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 14)
        }
        tokenInput = EditText(this).apply {
            hint = "Vercel OWNER_TOKEN (শুধু আপনার নিজের)"
            inputType = 129
            setText(decryptToken())
        }
        val save = Button(this).apply {
            text = "নিরাপদে টোকেন সংরক্ষণ ও সংযোগ পরীক্ষা"
            setOnClickListener { saveTokenAndCheck() }
        }
        conversation = TextView(this).apply {
            text = "আমি SHAKIBUL AI। বাংলায় লিখুন অথবা মাইক্রোফোন ব্যবহার করুন।"
            textSize = 16f
            setPadding(12, 16, 12, 16)
        }
        prompt = EditText(this).apply {
            hint = "আপনার নির্দেশ লিখুন..."
            minLines = 2
            gravity = Gravity.TOP or Gravity.START
        }
        val send = Button(this).apply {
            text = "বার্তা পাঠান"
            setOnClickListener { sendMessage() }
        }
        val voice = Button(this).apply {
            text = "🎙 বাংলায় কথা বলুন"
            setOnClickListener { startListening() }
        }
        val readScreen = Button(this).apply {
            text = "বর্তমান স্ক্রিন পড়ুন (শুধু এই ফোনে)"
            setOnClickListener {
                val snapshot = ShakibulAccessibilityService.readCurrentScreen()
                conversation.text = if (snapshot.isBlank()) {
                    "স্ক্রিন পড়া যায়নি। Accessibility permission চালু আছে কি না দেখুন।"
                } else "বর্তমান স্ক্রিনের লেখা (শুধু লোকালি):\n\n$snapshot"
                screenSnapshot = snapshot
            }
        }
        val askScreen = Button(this).apply {
            text = "স্ক্রিনের লেখা AI-কে পাঠিয়ে প্রশ্ন করুন"
            setOnClickListener {
                val snapshot = screenSnapshot
                if (snapshot.isBlank()) statusLabel.text = "আগে স্ক্রিন পড়ুন।"
                else {
                    val question = prompt.text.toString().trim().ifBlank { "এই স্ক্রিনে কী দেখা যাচ্ছে এবং আমি কী করতে পারি?" }
                    prompt.setText("$question\n\n[আমার অনুমতিতে বর্তমান স্ক্রিনের লেখা]:\n$snapshot")
                    sendMessage()
                }
            }
        }
        val speak = Button(this).apply {
            text = "🔊 সর্বশেষ উত্তর পড়ে শোনাও"
            setOnClickListener { speakBangla(lastReply) }
        }
        val permissions = Button(this).apply {
            text = "Accessibility Settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val openWeb = Button(this).apply {
            text = "SHAKIBUL AI ওয়েবসাইট খুলুন"
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(BASE_URL))) }
        }
        listOf(title, statusLabel, tokenInput, save, conversation, prompt, send, voice,
            readScreen, askScreen, speak, permissions, openWeb).forEach { content.addView(it, match()) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        if (decryptToken().isNotBlank()) checkServer()
    }

    private fun saveTokenAndCheck() {
        val token = tokenInput.text.toString().trim()
        if (token.length < 16) { statusLabel.text = "সঠিক OWNER_TOKEN দিন। এটি Vercel server environment থেকে নিতে হবে।"; return }
        try {
            prefs.edit().putString("owner_token_enc", encrypt(token)).apply()
            statusLabel.text = "টোকেন ফোনের Android Keystore দিয়ে এনক্রিপ্ট করে রাখা হয়েছে।"
            checkServer()
        } catch (e: Exception) {
            statusLabel.text = "নিরাপদে টোকেন সংরক্ষণ করা যায়নি: ${e.message}"
        }
    }

    private fun checkServer() {
        apiRequest("GET", "/api/status", null) { code, body ->
            statusLabel.text = if (code == 200) "সার্ভার সংযুক্ত • ${body.optString("provider", "AI")} • storage: ${body.optString("storage")}"
            else "সার্ভার সংযোগ হয়নি (HTTP $code): ${body.optString("error", "টোকেন বা সার্ভার পরীক্ষা করুন")}"
        }
    }

    private fun sendMessage() {
        val message = prompt.text.toString().trim()
        if (message.isBlank()) { statusLabel.text = "আগে আপনার নির্দেশ লিখুন বা বলুন।"; return }
        if (AssistantCommandRouter.handle(this, message) { status ->
                statusLabel.text = status
                conversation.text = status
            }) {
            prompt.setText("")
            return
        }
        prompt.setText("")
        conversation.text = "আপনি: $message\n\nSHAKIBUL AI ভাবছে…"
        statusLabel.text = "AI-এর সঙ্গে সংযোগ করা হচ্ছে…"
        apiRequest("POST", "/api/chat", JSONObject().put("message", message)) { code, body ->
            if (code == 200) {
                lastReply = body.optString("reply", "উত্তর পাওয়া যায়নি।")
                conversation.text = "আপনি: $message\n\nSHAKIBUL AI: $lastReply"
                statusLabel.text = "উত্তর পাওয়া গেছে।"
            } else {
                val error = body.optString("error", "HTTP $code")
                conversation.text = "অনুরোধ সম্পন্ন হয়নি।\n$error"
                statusLabel.text = "AI অনুরোধ ব্যর্থ (HTTP $code)।"
            }
        }
    }

    private fun apiRequest(method: String, path: String, payload: JSONObject?, done: (Int, JSONObject) -> Unit) {
        Thread {
            var code = 0
            var result = JSONObject()
            try {
                val token = decryptToken()
                if (token.isBlank()) throw IllegalStateException("প্রথমে OWNER_TOKEN সংরক্ষণ করুন।")
                val conn = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 12000
                    readTimeout = 60000
                    setRequestProperty("x-owner-token", token)
                    setRequestProperty("Accept", "application/json")
                    if (payload != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    }
                }
                if (payload != null) conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                result = try { JSONObject(raw) } catch (_: Exception) { JSONObject().put("error", raw.take(500)) }
                conn.disconnect()
            } catch (e: Exception) {
                result = JSONObject().put("error", e.message ?: "Network error")
            }
            runOnUiThread { done(code, result) }
        }.start()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { statusLabel.text = "Speech recognition service পাওয়া যায়নি।"; return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO); return
        }
        if (speechRecognizer == null) speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { statusLabel.text = "শুনছি… বাংলায় বলুন।" }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() { statusLabel.text = "কথা শনাক্ত করা হচ্ছে…" }
                override fun onError(error: Int) { statusLabel.text = "ভয়েস শনাক্ত হয়নি (কোড $error)। আবার চেষ্টা করুন।" }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank()) { prompt.setText(spoken); sendMessage() }
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { speechRecognizer?.startListening(intent) }
        catch (e: Exception) { statusLabel.text = "মাইক্রোফোন চালু হয়নি: ${e.message}" }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts?.setLanguage(Locale("bn", "BD"))
    }

    private fun speakBangla(text: String) {
        if (text.isBlank()) { statusLabel.text = "এখনো কোনো উত্তর নেই।"; return }
        if (!ttsReady) { statusLabel.text = "বাংলা voice engine প্রস্তুত নয়।"; return }
        val result = tts?.setLanguage(Locale("bn", "BD"))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            statusLabel.text = "Android Text-to-Speech settings থেকে বাংলা voice data ইনস্টল করুন।"; return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "shakibul-ai-reply")
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decryptToken(): String = try {
        val stored = prefs.getString("owner_token_enc", null) ?: return ""
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8)
    } catch (_: Exception) { "" }

    private fun secretKey(): SecretKey {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startListening()
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        .apply { setMargins(0, 6, 0, 6) }

    companion object {
        private const val BASE_URL = "https://shakibul-ai2027.vercel.app"
        private const val REQUEST_AUDIO = 4101
        private const val KEY_ALIAS = "shakibul_ai_owner_token_v1"
        private var lastReply = ""
        private var screenSnapshot = ""
    }
}
