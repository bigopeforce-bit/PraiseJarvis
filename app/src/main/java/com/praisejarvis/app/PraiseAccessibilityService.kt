package com.praisejarvis.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Optional, user-enabled screen text reader. It stores a short local snapshot only
 * while the in-app switch is enabled. Actions are limited to one queued action after explicit in-app confirmation.
 */
class PraiseAccessibilityService : AccessibilityService() {
    companion object {
        /** Queue one action only after the user confirms it in the app. */
        fun requestConfirmedAction(context: android.content.Context, kind: String, target: String, value: String = "") {
            context.getSharedPreferences("praisejarvis_accessibility", android.content.Context.MODE_PRIVATE).edit()
                .putString("pending_kind", kind).putString("pending_target", target)
                .putString("pending_value", value).putLong("pending_created_at", System.currentTimeMillis())
                .putBoolean("pending_action", true).apply()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val actionPrefs = getSharedPreferences("praisejarvis_accessibility", MODE_PRIVATE)
        if (actionPrefs.getBoolean("pending_action", false)) {
            val createdAt = actionPrefs.getLong("pending_created_at", 0L)
            if (createdAt == 0L || System.currentTimeMillis() - createdAt > 30_000L) {
                actionPrefs.edit().remove("pending_action").remove("pending_kind")
                    .remove("pending_target").remove("pending_value").remove("pending_created_at").apply()
            }
            val root = if (actionPrefs.getBoolean("pending_action", false)) rootInActiveWindow else null
            // Never execute against PraiseJarvis itself: the user must switch to the target app.
            if (root != null && root.packageName?.toString() != packageName) {
                try {
                    val kind = actionPrefs.getString("pending_kind", "").orEmpty()
                    val target = actionPrefs.getString("pending_target", "").orEmpty()
                    val value = actionPrefs.getString("pending_value", "").orEmpty()
                    val success = when (kind) {
                        "tap" -> findMatchingNode(root, target, "tap")?.let { node ->
                            try { node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK) }
                            finally { node.recycle() }
                        } ?: false
                        "long-press" -> findMatchingNode(root, target, "long-press")?.let { node ->
                            try { node.isLongClickable && node.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK) }
                            finally { node.recycle() }
                        } ?: false
                        "back" -> performGlobalAction(GLOBAL_ACTION_BACK)
                        "home" -> performGlobalAction(GLOBAL_ACTION_HOME)
                        "notifications" -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                        "quick-settings" -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
                        "recents" -> performGlobalAction(GLOBAL_ACTION_RECENTS)
                        "type" -> findMatchingNode(root, target, "type")?.let { node ->
                            try {
                                if (!node.isEditable || node.isPassword) false else {
                                    val args = android.os.Bundle().apply {
                                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
                                    }
                                    node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                                }
                            } finally { node.recycle() }
                        } ?: false
                        "scroll-down" -> root.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                        "scroll-up" -> root.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                        else -> false
                    }
                    actionPrefs.edit().putBoolean("last_action_success", success)
                        .putString("last_action_result", if (success) "Confirmed accessibility action completed." else "No matching accessible control was found, or Android rejected the action.")
                        .remove("pending_action").remove("pending_kind").remove("pending_target").remove("pending_value").remove("pending_created_at").apply()
                } finally { root.recycle() }
            }
        }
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

    private fun findMatchingNode(node: AccessibilityNodeInfo?, query: String, kind: String, depth: Int = 0): AccessibilityNodeInfo? {
        if (node == null || depth > 18) return null
        val needle = query.trim()
        val text = node.text?.toString().orEmpty()
        val description = node.contentDescription?.toString().orEmpty()
        val hint = node.hintText?.toString().orEmpty()
        val matches = needle.isNotBlank() && listOf(text, description, hint).any {
            it.equals(needle, true) || it.contains(needle, true)
        }
        val suitable = when (kind) {
            "tap" -> node.isClickable
            "long-press" -> node.isLongClickable
            else -> node.isEditable && !node.isPassword
        }
        if (matches && suitable) return AccessibilityNodeInfo.obtain(node)
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = try { findMatchingNode(child, query, kind, depth + 1) } finally { child.recycle() }
            if (found != null) return found
        }
        return null
    }

    private fun collectText(node: AccessibilityNodeInfo?, out: StringBuilder, depth: Int) {
        if (node == null || depth > 18 || out.length >= 2400) return
        if (!node.isPassword) {
            val value = node.text?.toString()?.trim().orEmpty()
            if (value.isNotBlank() && out.length < 2400) {
                if (out.isNotEmpty()) out.append(" • ")
                out.append(value.take(240))
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                try { collectText(child, out, depth + 1) } finally { child.recycle() }
            }
        }
    }

    override fun onInterrupt() {}
}
