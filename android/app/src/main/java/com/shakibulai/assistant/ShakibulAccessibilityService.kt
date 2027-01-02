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

    private fun typeIntoFocusedField(text: String): String {
        if (text.isBlank()) return "টাইপ করার মতো কোনো লেখা নেই।"
        val root = rootInActiveWindow ?: return "বর্তমান অ্যাপের স্ক্রিন পাওয়া যায়নি। লেখার ঘরে আবার ট্যাপ করুন।"
        val field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: return "কোনো লেখার ঘর ফোকাস করা নেই। আগে মেসেজ লেখার ঘরে ট্যাপ করুন।"
        if (field.isPassword || !field.isEditable || !field.isEnabled) {
            return "নিরাপত্তার কারণে এই ফিল্ডে লেখা যাবে না। সাধারণ মেসেজ লেখার ঘরে ট্যাপ করুন।"
        }
        val args = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val changed = field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return if (changed) "লেখাটি বর্তমান মেসেজ ফিল্ডে টাইপ করা হয়েছে। এটি পাঠানো হয়নি—পাঠানোর আগে নিজে যাচাই করুন।"
        else "এই অ্যাপের লেখার ঘরে টাইপ করা যায়নি। প্রয়োজনে নিজে লিখুন।"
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

        fun typeIntoFocusedField(text: String): String = try {
            activeService?.typeIntoFocusedField(text)
                ?: "SHAKIBUL AI Accessibility Service চালু নেই। Android Accessibility Settings থেকে এটি চালু করুন।"
        } catch (_: Exception) {
            "লেখাটি টাইপ করা যায়নি। লেখার ঘরে আবার ট্যাপ করে চেষ্টা করুন।"
        }
    }
}
