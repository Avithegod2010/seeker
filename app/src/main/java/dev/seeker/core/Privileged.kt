package dev.seeker.core

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import rikka.shizuku.Shizuku
import kotlin.math.abs

/**
 * Advanced access through Shizuku (https://shizuku.rikka.app): the secure
 * settings Android reserves for the system. Every call checks the binder and the
 * permission first, and [state] reports the truth so the UI can tell "Shizuku is
 * not running" apart from "Seeker is not allowed yet".
 *
 * Writes run in [PrivilegedService], a Shizuku user service hosted in the
 * Shizuku process (shell or root). Nothing here reaches the network.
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
        if (Shizuku.isPreV11()) return State.NEEDS_PERMISSION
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

    fun isKeepAwakeOn(context: Context): Boolean = runCatching {
        Settings.Global.getInt(context.contentResolver, "stay_on_while_plugged_in", 0) != 0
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
     * Writes: one command at a time through the Shizuku-hosted service.
     * The callback always fires once, on the main thread.
     * ------------------------------------------------------------------------------------- */

    fun setToggle(context: Context, toggle: Toggle, on: Boolean, onResult: (Boolean) -> Unit) {
        if (state() != State.GRANTED) {
            onResult(false)
            return
        }
        val value = if (on) "1" else "0"
        run(context, "settings put secure ${toggle.key} $value", onResult)
    }

    fun setKeepAwake(context: Context, on: Boolean, onResult: (Boolean) -> Unit) {
        if (state() != State.GRANTED) {
            onResult(false)
            return
        }
        val value = if (on) "7" else "0"
        run(context, "settings put global stay_on_while_plugged_in $value", onResult)
    }

    fun setAnimationSpeed(context: Context, speed: Speed, onResult: (Boolean) -> Unit) {
        if (state() != State.GRANTED) {
            onResult(false)
            return
        }
        val command = animationKeys.joinToString(" && ") {
            "settings put global $it ${speed.value}"
        }
        run(context, command, onResult)
    }

    private fun serviceArgs(context: Context): Shizuku.UserServiceArgs =
        Shizuku.UserServiceArgs(ComponentName(context, PrivilegedService::class.java))
            .daemon(false)
            .processNameSuffix("privileged")
            .debuggable((context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0)
            .version(2)

    private fun run(context: Context, command: String, onResult: (Boolean) -> Unit) {
        val app = context.applicationContext
        val args = serviceArgs(app)
        var done = false
        lateinit var connection: ServiceConnection
        val main = Handler(Looper.getMainLooper())
        val timeoutToken = Any()

        fun finish(ok: Boolean) {
            if (done) return
            done = true
            main.removeCallbacksAndMessages(timeoutToken)
            runCatching { Shizuku.unbindUserService(args, connection, true) }
            main.post { onResult(ok) }
        }

        main.postAtTime({ finish(false) }, timeoutToken, SystemClock.uptimeMillis() + 8000L)

        connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val service = IPrivilegedService.Stub.asInterface(binder)
                val ok = runCatching { service?.run(command) == true }.getOrDefault(false)
                finish(ok)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                finish(false)
            }
        }

        val bound = runCatching { Shizuku.bindUserService(args, connection) }.isSuccess
        if (!bound) finish(false)
    }
}
