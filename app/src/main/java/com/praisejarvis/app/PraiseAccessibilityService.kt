package com.praisejarvis.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class PraiseAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // User-enabled accessibility service: future UI-reading/action workflows must be
        // explicit, scoped, visible to the user, and never silently execute consequential actions.
    }
    override fun onInterrupt() {}
}
