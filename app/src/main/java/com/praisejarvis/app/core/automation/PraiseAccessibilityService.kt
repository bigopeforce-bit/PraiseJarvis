package com.praisejarvis.app.core.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/**
 * Accessibility foundation for user-approved automation actions.
 * User must enable it in Android Accessibility settings.
 */
class PraiseAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: PraiseAccessibilityService? = null
        @Volatile var lastPackage: String = ""
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString().orEmpty()
        if (pkg.isNotBlank()) lastPackage = pkg
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun doBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun doHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun doRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun doNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    fun click(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 100)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }
}
