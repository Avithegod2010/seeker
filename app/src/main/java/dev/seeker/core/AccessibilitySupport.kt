package dev.seeker.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import dev.seeker.overlay.SeekerAccessibilityService

object AccessibilitySupport {

    /** True when the user has switched Seeker on in system accessibility settings. */
    fun isEnabled(context: Context): Boolean {
        val expected = ComponentName(context, SeekerAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
    }

    fun openSettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
