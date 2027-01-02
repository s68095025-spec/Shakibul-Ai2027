package com.shakibulai.assistant

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri

/**
 * Handles a deliberately small, explicit set of local phone commands.
 * It never sends messages or presses a Send button.
 */
object AssistantCommandRouter {
    fun handle(activity: Activity, rawCommand: String, status: (String) -> Unit): Boolean {
        val command = rawCommand.trim()
        val lower = command.lowercase()

        val apps = listOf(
            Triple(listOf("facebook", "ফেসবুক"), "com.facebook.katana", "Facebook"),
            Triple(listOf("messenger", "মেসেঞ্জার"), "com.facebook.orca", "Messenger"),
            Triple(listOf("whatsapp", "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ"), "com.whatsapp", "WhatsApp"),
            Triple(listOf("youtube", "ইউটিউব"), "com.google.android.youtube", "YouTube"),
            Triple(listOf("chrome", "ক্রোম", "ব্রাউজার"), "com.android.chrome", "Chrome")
        )
        val openVerb = listOf("খোলো", "খুলে দাও", "open ", "চালু করো", "চালু")
        val app = apps.firstOrNull { item ->
            item.first.any { lower.contains(it) } && openVerb.any { lower.contains(it) }
        }
        if (app != null) {
            val launch = activity.packageManager.getLaunchIntentForPackage(app.second)
            if (launch == null) {
                status("${app.third} অ্যাপটি ফোনে ইনস্টল করা নেই।")
            } else {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(launch)
                status("${app.third} খোলা হয়েছে। মেসেজ পাঠানো হয়নি। কথোপকথন খুলে লেখার ঘরে ট্যাপ করুন; তারপর “টাইপ করো: …” বলুন।")
            }
            return true
        }

        val prefixes = listOf("টাইপ করো:", "টাইপ করো ", "লিখে দাও:", "লিখে দাও ", "type:")
        val prefix = prefixes.firstOrNull { lower.startsWith(it) } ?: return false
        val text = command.substring(prefix.length).trim()
        if (text.isBlank()) {
            status("যে লেখাটি টাইপ করতে হবে, সেটি বলুন।")
            return true
        }

        AlertDialog.Builder(activity)
            .setTitle("টাইপ করার অনুমতি")
            .setMessage("নিচের লেখাটি বর্তমান ফোকাস করা লেখার ঘরে টাইপ করা হবে। পাঠানো হবে না।\n\n$text")
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("টাইপ করো") { _, _ ->
                val result = ShakibulAccessibilityService.typeIntoFocusedField(text)
                status(result)
            }
            .show()
        return true
    }
}
