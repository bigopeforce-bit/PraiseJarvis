package com.praisejarvis.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Optional, user-enabled screen text reader. It stores a short local snapshot only
 * while the in-app switch is enabled. It does not click, type, or transmit screen text.
 */
class PraiseAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val prefs = getSharedPreferences("praisejarvis_screen", MODE_PRIVATE)
        if (!prefs.getBoolean("screen_reading_enabled", false)) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val root = rootInActiveWindow ?: return
        try {
            val text = StringBuilder()
            collectText(root, text, 0)
            val snapshot = text.toString().trim().take(2400)
            if (snapshot.isNotBlank()) {
                prefs.edit()
                    .putString("latest_screen_text", snapshot)
                    .putLong("latest_screen_time", System.currentTimeMillis())
                    .apply()
            }
        } finally {
            root.recycle()
        }
    }

    private fun collectText(node: AccessibilityNodeInfo?, out: StringBuilder, depth: Int) {
        if (node == null || depth > 18 || out.length >= 2400) return
        if (!node.isPassword) {
            val value = node.text?.toString()?.trim().orEmpty()
            if (value.isNotBlank() && out.length < 2400) {
                if (out.isNotEmpty()) out.append(" • ")
                out.append(value.take(240))
            }
            for (i in 0 until node.childCount) collectText(node.getChild(i), out, depth + 1)
        }
    }

    override fun onInterrupt() {}
}
