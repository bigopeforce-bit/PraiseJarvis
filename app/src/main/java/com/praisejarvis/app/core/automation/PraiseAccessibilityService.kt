package com.praisejarvis.app.core.automation

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Accessibility foundation for future cross-app automation.
 * Disabled by default; user must enable it in Android Accessibility settings.
 * No background surveillance: it only exposes accessibility events when enabled by user.
 */
class PraiseAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Foundation: event stream hook for approved automation tasks.
    }

    override fun onInterrupt() {
        // No-op
    }
}
