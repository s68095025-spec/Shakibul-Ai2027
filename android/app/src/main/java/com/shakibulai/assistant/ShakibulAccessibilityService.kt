package com.shakibulai.assistant

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityNodeInfo

/**
 * User-enabled, on-demand screen reader.
 * It does not continuously collect, transmit, tap, type, or send anything.
 * Screen text is read only after the owner presses the explicit in-app button.
 */
class ShakibulAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
        activeService = this
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (activeService === this) activeService = null
        isConnected = false
        super.onDestroy()
    }

    private fun snapshot(): String {
        val root = rootInActiveWindow ?: return ""
        val lines = ArrayList<String>()
        fun visit(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || lines.size >= 120 || depth > 12) return
            if (node.isPassword) return
            val text = node.text?.toString()?.trim().orEmpty()
            val description = node.contentDescription?.toString()?.trim().orEmpty()
            val value = if (text.isNotBlank()) text else description
            if (value.isNotBlank()) lines.add(value.take(240))
            for (i in 0 until minOf(node.childCount, 40)) visit(node.getChild(i), depth + 1)
        }
        visit(root, 0)
        return lines.distinct().joinToString("\n").take(6000)
    }

    companion object {
        @Volatile var isConnected: Boolean = false
            private set
        @Volatile private var activeService: ShakibulAccessibilityService? = null

        fun readCurrentScreen(): String = try { activeService?.snapshot().orEmpty() } catch (_: Exception) { "" }
    }
}
