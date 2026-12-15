package dev.seeker.core

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import rikka.shizuku.Shizuku
import kotlin.math.abs

/**
 * Advanced access through Shizuku (https://shizuku.rikka.app): the secure
 * settings Android reserves for the system. Every call checks the binder and the
 * permission first, and [state] reports the truth so the UI can tell "Shizuku is
 * not running" apart from "Seeker is not allowed yet".
 *
 * Nothing here reaches the network; Shizuku is a local binder to a service the
 * user started themselves over ADB or root.
 */
object Privileged {

    /** A secure setting that only shell or root may change. Reads need no permission. */
    enum class Toggle(val key: String, val label: String, val hint: String) {
        GRAYSCALE(
            "accessibility_display_grayscale_enabled",
            "Grayscale",
            "Renders the whole screen in black and white",
        ),
        INVERT(
            "accessibility_display_inversion_enabled",
            "Colour inversion",
            "Inverts every colour on screen",
        ),
        EXTRA_DIM(
            "reduce_bright_colors_enabled",
            "Extra dim",
            "Dims bright colours below the normal minimum",
        ),
    }

    enum class Speed(val value: String, val label: String) {
        NORMAL("1.0", "Normal"),
        HALF("0.5", "0.5×"),
        QUARTER("0.25", "0.25×"),
        OFF("0.0", "Off"),
    }

    enum class State { NOT_RUNNING, NEEDS_PERMISSION, GRANTED }

    private val animationKeys = listOf(
        Settings.Global.WINDOW_ANIMATION_SCALE,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        Settings.Global.ANIMATOR_DURATION_SCALE,
    )

    /** What the phone actually says right now. */
    fun state(): State = runCatching {
        if (!Shizuku.pingBinder()) return State.NOT_RUNNING
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            State.GRANTED
        } else {
            State.NEEDS_PERMISSION
        }
    }.getOrDefault(State.NOT_RUNNING)

    /** Asks Shizuku's own dialog. Must be called while an Activity is in front. */
    fun requestPermission(requestCode: Int): Boolean = runCatching {
        Shizuku.requestPermission(requestCode)
    }.isSuccess

    /**
     * Registers a permission-result listener and returns a function that removes
     * it. Safe to call when Shizuku is not running; the callback simply never fires.
     */
    fun registerPermissionListener(onResult: (requestCode: Int, granted: Boolean) -> Unit): () -> Unit {
        val wrapped = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            onResult(requestCode, grantResult == PackageManager.PERMISSION_GRANTED)
        }
        runCatching { Shizuku.addRequestPermissionResultListener(wrapped) }
        return { runCatching { Shizuku.removeRequestPermissionResultListener(wrapped) } }
    }

    /* ---------------------------------------------------------------------------------------
     * Reads: these settings are world-readable, so the switches show reality even without
     * Shizuku granted.
     * ------------------------------------------------------------------------------------- */

    fun isOn(context: Context, toggle: Toggle): Boolean = runCatching {
        Settings.Secure.getInt(context.contentResolver, toggle.key, 0) != 0
    }.getOrDefault(false)

    fun animationSpeed(context: Context): Speed {
        val current = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        return Speed.entries.minByOrNull { abs(it.value.toFloat() - current) } ?: Speed.NORMAL
    }

    /* ---------------------------------------------------------------------------------------
     * Writes: only through the Shizuku server, which runs as shell or root.
     * ------------------------------------------------------------------------------------- */

    fun setToggle(context: Context, toggle: Toggle, on: Boolean): Boolean {
        if (state() != State.GRANTED) return false
        return shell("settings", "put", "secure", toggle.key, if (on) "1" else "0")
    }

    fun setAnimationSpeed(speed: Speed): Boolean {
        if (state() != State.GRANTED) return false
        return animationKeys.all { key -> shell("settings", "put", "global", key, speed.value) }
    }

    private fun shell(vararg args: String): Boolean = runCatching {
        val process = Shizuku.newProcess(arrayOf(*args), null, null) ?: return false
        process.waitFor() == 0
    }.getOrDefault(false)
}
