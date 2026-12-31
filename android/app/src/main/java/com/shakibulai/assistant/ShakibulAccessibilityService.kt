package com.shakibulai.assistant

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * User-enabled Android accessibility entry point.
 *
 * This foundation deliberately does not tap, type, send messages, or read screen
 * contents to a server. Those capabilities will be added only with an authenticated
 * device pairing channel and a visible per-action approval step.
 */
class ShakibulAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No remote commands or automatic actions are executed in this foundation.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        isConnected = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set
    }
}
