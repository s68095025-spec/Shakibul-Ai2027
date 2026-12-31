package com.shakibulai.assistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var statusLabel: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        val explain = TextView(this).apply {
            text = "Screen assistance is optional. Android will show you the system permission screen. Enable the service only if you want SHAKIBUL AI to help interact with apps. Actions that send messages or change accounts will require your approval."
            textSize = 14f
            gravity = Gravity.CENTER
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
        root.addView(explain, match())
        root.addView(settings, match())
        root.addView(web, match())
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        statusLabel?.text = serviceStatus()
    }

    private fun serviceStatus(): String =
        if (ShakibulAccessibilityService.isConnected) "Screen assistant: enabled"
        else "Screen assistant: not enabled"

    private fun match() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { setMargins(0, 10, 0, 10) }
}
