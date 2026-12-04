package dev.seeker.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * The three permissions Seeker can use, and how to ask for each.
 * Accessibility is the one that matters; the other two only unlock the
 * brightness slices and a longer-lived service.
 */
object Setup {

    fun accessibilityEnabled(context: Context): Boolean =
        AccessibilitySupport.isEnabled(context)

    fun canWriteSettings(context: Context): Boolean =
        Settings.System.canWrite(context)

    fun batteryUnrestricted(context: Context): Boolean {
        val power = context.getSystemService(PowerManager::class.java) ?: return true
        return power.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openAccessibility(context: Context) {
        AccessibilitySupport.openSettings(context)
    }

    fun openWriteSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openBatterySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
