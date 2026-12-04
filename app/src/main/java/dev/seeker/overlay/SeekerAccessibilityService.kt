package dev.seeker.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent

class SeekerAccessibilityService : AccessibilityService() {

    private var overlay: EdgeOverlay? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlay = EdgeOverlay(this).also { it.attach() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.scheduleRebuild()
    }
    override fun onUnbind(intent: Intent?): Boolean {
        overlay?.detach()
        overlay = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        overlay?.detach()
        overlay = null
        super.onDestroy()
    }
}
