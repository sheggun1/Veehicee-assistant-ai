package com.veehicee.ai

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

/**
 * Opt-in accessibility bridge. A scheduled WhatsApp send is one-shot, requires
 * the explicit setting, a matching message visible in the composer, and a short
 * execution window. No unrelated screen text is collected or stored.
 */
class VeehiceeAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b" && pkg != "com.instagram.android") return
        if (pkg == "com.instagram.android") {
            Log.d("VEEHICEE_AI", "Instagram handoff is active; publishing remains user-controlled.")
            return
        }
        val prefs = getSharedPreferences("settings", 0)
        if (!prefs.getBoolean("auto_send_whatsapp", false)) return
        val taskId = prefs.getString("pending_whatsapp_task", null) ?: return
        val expected = prefs.getString("pending_whatsapp_message", null).orEmpty()
        val createdAt = prefs.getLong("pending_whatsapp_at", 0L)
        if (expected.isBlank() || System.currentTimeMillis() - createdAt > 120_000L) {
            clearPending(prefs)
            return
        }
        val root = rootInActiveWindow ?: return
        if (!containsText(root, expected)) return
        val sendButton = findSendButton(root) ?: return
        // Clear before click so repeated accessibility events cannot send twice.
        clearPending(prefs)
        val clicked = sendButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        sendButton.recycle()
        if (clicked) {
            runCatching {
                if (!Python.isStarted()) Python.start(AndroidPlatform(this))
                val engine = Python.getInstance().getModule("engine")
                engine.callAttr("set_data_dir", filesDir.absolutePath)
                engine.callAttr("mark_task", taskId, "completed")
            }
        }
        Log.d("VEEHICEE_AI", "Scheduled WhatsApp send attempted: $clicked")
    }

    private fun clearPending(prefs: android.content.SharedPreferences) {
        prefs.edit().remove("pending_whatsapp_task")
            .remove("pending_whatsapp_message")
            .remove("pending_whatsapp_at")
            .apply()
    }

    private fun containsText(node: AccessibilityNodeInfo, expected: String): Boolean {
        val own = node.text?.toString().orEmpty()
        if (node.isEditable && own.contains(expected, ignoreCase = false)) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = containsText(child, expected)
            child.recycle()
            if (found) return true
        }
        return false
    }

    private fun findSendButton(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val label = node.text?.toString().orEmpty().ifBlank { node.contentDescription?.toString().orEmpty() }
        if (label.equals("Send", ignoreCase = true) && node.isClickable) return AccessibilityNodeInfo.obtain(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findSendButton(child)
            child.recycle()
            if (found != null) return found
        }
        return null
    }

    override fun onInterrupt() {}
}
