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
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var statusLabel: TextView? = null
    private var voiceText: EditText? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
        }
        val title = TextView(this).apply {
            text = "SHAKIBUL AI"
            textSize = 26f
            gravity = Gravity.CENTER
        }
        statusLabel = TextView(this).apply {
            text = serviceStatus()
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
        }
        val voiceTitle = TextView(this).apply {
            text = "বাংলায় কথা বলুন"
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 8)
        }
        voiceText = EditText(this).apply {
            hint = "আপনার কথা এখানে দেখা যাবে..."
            minLines = 2
            gravity = Gravity.TOP or Gravity.START
        }
        val listen = Button(this).apply {
            text = "🎙 কথা বলুন"
            setOnClickListener { startBanglaListening() }
        }
        val speak = Button(this).apply {
            text = "🔊 লেখাটি পড়ে শোনাও"
            setOnClickListener {
                val text = voiceText?.text?.toString()?.trim().orEmpty()
                if (text.isNotEmpty()) speakBangla(text)
                else statusLabel?.text = "আগে কিছু লিখুন অথবা মাইক্রোফোনে কথা বলুন।"
            }
        }
        val explain = TextView(this).apply {
            text = "ভয়েস ইনপুট ও বাংলা Text-to-Speech এই ডিভাইসের speech engine ব্যবহার করে। AI chat সংযোগ ও ফোন নিয়ন্ত্রণ এখনো চালু হয়নি; সেগুলো নিরাপদ device pairing-এর পর যুক্ত হবে।"
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 14)
        }
        val settings = Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val web = Button(this).apply {
            text = "Open SHAKIBUL AI website"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://shakibul-ai2027.vercel.app"))
                startActivity(intent)
            }
        }

        root.addView(title, match())
        root.addView(statusLabel, match())
        root.addView(voiceTitle, match())
        root.addView(voiceText, match())
        root.addView(listen, match())
        root.addView(speak, match())
        root.addView(explain, match())
        root.addView(settings, match())
        root.addView(web, match())
        setContentView(root)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            val result = textToSpeech?.setLanguage(Locale("bn", "BD"))
            val supported = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            statusLabel?.text = if (supported) {
                serviceStatus() + " • বাংলা voice ready"
            } else {
                serviceStatus() + " • এই ডিভাইসে বাংলা voice data নেই"
            }
        } else {
            statusLabel?.text = "Text-to-Speech চালু করা যায়নি।"
        }
    }

    private fun startBanglaListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusLabel?.text = "এই ডিভাইসে speech recognition service পাওয়া যায়নি।"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
            return
        }
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        statusLabel?.text = "শুনছি… এখন বাংলায় কথা বলুন।"
                    }
                    override fun onBeginningOfSpeech() {
                        statusLabel?.text = "আপনার কথা রেকর্ড হচ্ছে…"
                    }
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        statusLabel?.text = "কথা শনাক্ত করা হচ্ছে…"
                    }
                    override fun onError(error: Int) {
                        statusLabel?.text = "কথা শনাক্ত করা যায়নি (কোড $error)। আবার চেষ্টা করুন।"
                    }
                    override fun onResults(results: Bundle?) {
                        val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        if (spoken.isNotBlank()) {
                            voiceText?.setText(spoken)
                            statusLabel?.text = "আপনার কথা লেখা হয়েছে।"
                        } else {
                            statusLabel?.text = "কোনো কথা শনাক্ত হয়নি।"
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            statusLabel?.text = "মাইক্রোফোন চালু করা যায়নি: ${e.localizedMessage}"
        }
    }

    private fun speakBangla(text: String) {
        if (!ttsReady) {
            statusLabel?.text = "Voice engine এখনো প্রস্তুত নয়।"
            return
        }
        val result = textToSpeech?.setLanguage(Locale("bn", "BD"))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            statusLabel?.text = "আপনার Android Text-to-Speech settings থেকে বাংলা voice data ইনস্টল করুন।"
            return
        }
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "shakibul-bn-voice")
        statusLabel?.text = "SHAKIBUL AI কথা বলছে…"
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startBanglaListening()
            else statusLabel?.text = "ভয়েস ব্যবহারের জন্য মাইক্রোফোন permission প্রয়োজন।"
        }
    }

    override fun onResume() {
        super.onResume()
        statusLabel?.text = serviceStatus()
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }

    private fun serviceStatus(): String =
        if (ShakibulAccessibilityService.isConnected) "Screen assistant: enabled"
        else "Screen assistant: not enabled"

    private fun match() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { setMargins(0, 8, 0, 8) }

    companion object {
        private const val REQUEST_AUDIO = 4101
    }
}
