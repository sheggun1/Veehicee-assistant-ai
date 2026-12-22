package com.veehicee.ai

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log

/**
 * Accessibility integration is opt-in in Android Settings. This first pass
 * only detects the target app foreground and deliberately does not press
 * Send/Publish or inspect unrelated content.
 */
class VeehiceeAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == "com.whatsapp" || pkg == "com.whatsapp.w4b" || pkg == "com.instagram.android") {
            Log.d("VEEHICEE_AI", "Supported target app foreground: $pkg")
        }
    }
    override fun onInterrupt() {}
}
