package dev.seeker.core.action

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import dev.seeker.core.Privileged
import dev.seeker.core.Setup
import dev.seeker.overlay.MediaSessions
import dev.seeker.overlay.SeekerNotificationListener

/**
 * Runs one action. Everything here is a platform call with no UI of its own;
 * failures are reported back so the caller can explain them instead of
 * pretending something happened.
 *
 * The app-facing actions need to know which package is in front; the
 * accessibility service feeds [foregroundPackage] from window-state events.
 */
class ActionDispatcher(private val service: AccessibilityService) {

    private val audio: AudioManager = service.getSystemService(AudioManager::class.java)
    private val cameras: CameraManager = service.getSystemService(CameraManager::class.java)
    private val media = MediaSessions(service)
    private val handler = Handler(Looper.getMainLooper())

    private var torchOn = false
    private var torchId: String? = null

    /** The package the user is looking at, kept current by the service. */
    var foregroundPackage: String? = null

    /**
     * The package in front right now. The cached value can lag after a service
     * restart, so the active window wins when it is available.
     */
    fun currentPackage(): String? =
        runCatching { service.rootInActiveWindow?.packageName?.toString() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: foregroundPackage

    fun perform(action: Action): Boolean = when (action.id) {
        "quick_settings" -> global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        "notifications" -> global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        "home" -> global(AccessibilityService.GLOBAL_ACTION_HOME)
        "back" -> global(AccessibilityService.GLOBAL_ACTION_BACK)
        "recents" -> global(AccessibilityService.GLOBAL_ACTION_RECENTS)
        "split_screen" -> global(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        "lock_screen" -> global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        "screenshot" -> global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        "power_menu" -> global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)

        "volume_up" -> volume(AudioManager.ADJUST_RAISE)
        "volume_down" -> volume(AudioManager.ADJUST_LOWER)
        "mute" -> volume(AudioManager.ADJUST_TOGGLE_MUTE)
        "volume_panel" -> runCatching {
            audio.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI,
            )
        }.isSuccess

        "play_pause" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        "next_track" -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        "previous_track" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

        "media_play_pause" -> mediaAction { controller ->
            if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
        "media_next" -> mediaAction { it.transportControls.skipToNext() }
        "media_previous" -> mediaAction { it.transportControls.skipToPrevious() }

        "flashlight" -> toggleTorch()
        "brightness_up" -> nudgeBrightness(+28)
        "brightness_down" -> nudgeBrightness(-28)
        "adaptive_brightness" -> toggleAdaptiveBrightness()

        "apps" -> openApps()
        "web_search" -> openUrl("https://www.google.com/search")

        "clear_notifications" -> SeekerNotificationListener.clearAll()

        "app_force_stop" -> forceStopForeground()
        "app_info" -> openForegroundSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        "app_notifications" -> openForegroundSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS)

        "internet" -> startActivity(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        "bluetooth" -> openBluetoothPanel()
        "location" -> startActivity(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        "alarms" -> openAlarms()
        "timer" -> startTimer(5 * 60)
        "auto_rotate" -> toggleAutoRotate()
        "screen_timeout" -> cycleScreenTimeout()
        "keep_awake" -> false // Run asynchronously through Shizuku; see EdgeOverlay.

        "scroll_down" -> scrollPage(forward = true)
        "scroll_up" -> scrollPage(forward = false)
        "previous_app" -> previousApp()
        "clear_recents" -> clearRecents()
        "keyboard" -> showKeyboardPicker()
        "assistant" -> startActivity(Intent.ACTION_ASSIST)

        else -> false
    }

    /** Why an action cannot run, in words the UI can show. Null means ready. */
    fun reasonFor(action: Action): String? = when {
        action.id.startsWith("media_") && !Setup.notificationAccess(service) ->
            "Now playing needs notification access"

        action.id.startsWith("media_") && media.active() == null ->
            "Nothing is playing"

        action.id == "clear_notifications" && !Setup.notificationAccess(service) ->
            "Clearing notifications needs notification access"

        action.id.startsWith("app_") && currentPackage() == null ->
            "No app in front yet"

        action.id == "app_force_stop" && !canReadWindows() ->
            "Force stop needs screen reading, which is off"

        action.id == "keep_awake" -> when (Privileged.state()) {
            Privileged.State.NOT_RUNNING ->
                "Keep awake needs Shizuku, which isn't running"

            Privileged.State.NEEDS_PERMISSION ->
                "Keep awake needs Shizuku access — allow it in Settings › Advanced access"

            Privileged.State.GRANTED -> null
        }

        action.id in setOf("scroll_down", "scroll_up", "clear_recents") && !canReadWindows() ->
            "${action.label} needs screen reading, which is off"

        (action.id == "auto_rotate" || action.id == "screen_timeout") &&
            !Settings.System.canWrite(service) ->
            "${action.label} needs \"Modify system settings\""

        else -> null
    }

    /** True when the permission this action needs is currently granted. */
    fun canRun(action: Action): Boolean = when (action.capability) {
        Capability.ACCESSIBILITY -> true
        Capability.WRITE_SETTINGS -> Settings.System.canWrite(service)
        Capability.NOTIFICATION_LISTENER -> Setup.notificationAccess(service)
        Capability.PRIVILEGED -> Privileged.state() == Privileged.State.GRANTED
    }

    fun hasTorch(): Boolean = runCatching {
        cameras.cameraIdList.any {
            cameras.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrDefault(false)

    fun openPackage(packageName: String): Boolean = runCatching {
        val intent = service.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return false
        service.startActivity(intent)
    }.isSuccess

    /* -----------------------------------------------------------------------------------------
     * Platform actions
     * --------------------------------------------------------------------------------------- */

    private fun global(action: Int): Boolean =
        runCatching { service.performGlobalAction(action) }.getOrDefault(false)

    private fun volume(direction: Int): Boolean = runCatching {
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI,
        )
    }.isSuccess

    private fun mediaKey(keyCode: Int): Boolean = runCatching {
        val now = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }.isSuccess

    private fun mediaAction(block: (android.media.session.MediaController) -> Unit): Boolean {
        val controller = media.active() ?: return false
        return runCatching { block(controller) }.isSuccess
    }

    private fun toggleTorch(): Boolean = runCatching {
        val id = torchId ?: cameras.cameraIdList.firstOrNull { candidate ->
            cameras.getCameraCharacteristics(candidate)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false

        torchId = id
        torchOn = !torchOn
        cameras.setTorchMode(id, torchOn)
    }.isSuccess

    private fun nudgeBrightness(delta: Int): Boolean {
        if (!Settings.System.canWrite(service)) return false
        return runCatching {
            val resolver = service.contentResolver
            val current = Settings.System.getInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS,
                120,
            )
            val next = (current + delta).coerceIn(8, 255)
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, next)
        }.isSuccess
    }

    private fun toggleAdaptiveBrightness(): Boolean {
        if (!Settings.System.canWrite(service)) return false
        return runCatching {
            val resolver = service.contentResolver
            val mode = Settings.System.getInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            val next = if (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            } else {
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            }
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, next)
        }.isSuccess
    }

    /* -----------------------------------------------------------------------------------------
     * Tier B: panels, clock, reading the screen and secure-ish toggles
     * --------------------------------------------------------------------------------------- */

    private fun startActivity(intent: Intent): Boolean = runCatching {
        service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    private fun startActivity(action: String): Boolean = startActivity(Intent(action))

    /** No Bluetooth panel action exists in the SDK; settings is the public route. */
    private fun openBluetoothPanel(): Boolean = startActivity(Settings.ACTION_BLUETOOTH_SETTINGS)

    private fun openAlarms(): Boolean = startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))

    private fun startTimer(seconds: Int): Boolean = startActivity(
        Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    /**
     * Pages whichever scrollable view is in front. If the screen has nothing to
     * scroll, the run says so instead of pretending it moved.
     */
    private fun scrollPage(forward: Boolean): Boolean {
        if (!canReadWindows()) return false
        val root = runCatching { service.rootInActiveWindow }.getOrNull() ?: return false
        val target = findScrollable(root, depth = 0)
        if (target == null) {
            toast(if (forward) "Nothing to scroll down here" else "Nothing to scroll up here")
            return true
        }
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        if (!target.performAction(action)) toast("Can't scroll this screen")
        return true
    }

    private fun findScrollable(node: AccessibilityNodeInfo, depth: Int): AccessibilityNodeInfo? {
        if (depth > 24) return null
        if (node.isScrollable && node.isVisibleToUser) return node
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            if (!child.isVisibleToUser) continue
            findScrollable(child, depth + 1)?.let { return it }
        }
        return null
    }

    /**
     * The recents key pressed twice is the platform's own switch to the last
     * app; the second press is spaced so the first animation has started.
     */
    private fun previousApp(): Boolean {
        if (!global(AccessibilityService.GLOBAL_ACTION_RECENTS)) return false
        handler.postDelayed({ global(AccessibilityService.GLOBAL_ACTION_RECENTS) }, 160L)
        return true
    }

    /** Opens recents and presses the overview's own Close all / Clear all button. */
    private fun clearRecents(): Boolean {
        if (!canReadWindows()) return false
        if (!global(AccessibilityService.GLOBAL_ACTION_RECENTS)) return false
        clickByText(match = ::isClearAll, attempts = 16) { found ->
            if (!found) toast("Couldn't find Clear all on this screen")
        }
        return true
    }

    private fun isClearAll(text: String): Boolean {
        val value = text.trim().lowercase()
        return value.contains("clear all") || value.contains("close all") || value.contains("dismiss all")
    }

    private fun showKeyboardPicker(): Boolean = runCatching {
        service.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
    }.getOrNull() != null

    private fun toggleAutoRotate(): Boolean {
        if (!Settings.System.canWrite(service)) return false
        return runCatching {
            val resolver = service.contentResolver
            val current = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0)
            val next = if (current == 1) 0 else 1
            Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, next)
            toast(if (next == 1) "Auto-rotate on" else "Auto-rotate off")
        }.isSuccess
    }

    /** Steps through the usual timeout values and names the new one. */
    private fun cycleScreenTimeout(): Boolean {
        if (!Settings.System.canWrite(service)) return false
        val steps = intArrayOf(15_000, 30_000, 60_000, 120_000, 300_000, 600_000)
        return runCatching {
            val resolver = service.contentResolver
            val current = Settings.System.getInt(
                resolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                30_000,
            )
            val next = steps.firstOrNull { it > current } ?: steps.first()
            Settings.System.putInt(resolver, Settings.System.SCREEN_OFF_TIMEOUT, next)
            val label = if (next < 60_000) "${next / 1000} s" else "${next / 60_000} min"
            toast("Screen timeout: $label")
        }.isSuccess
    }

    private fun openApps(): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
    }.isSuccess

    private fun openUrl(url: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
    }.isSuccess

    /* -----------------------------------------------------------------------------------------
     * Current-app actions
     * --------------------------------------------------------------------------------------- */

    private fun canReadWindows(): Boolean {
        val info: AccessibilityServiceInfo = service.serviceInfo ?: return false
        return info.canRetrieveWindowContent
    }

    private fun openForegroundSettings(action: String, packageName: String? = currentPackage()): Boolean {
        val pkg = packageName ?: return false
        return runCatching {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                intent.data = Uri.parse("package:$pkg")
            } else {
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
            }
            service.startActivity(intent)
        }.isSuccess
    }

    /**
     * Android has no public force-stop API. Seeker opens the app's own info
     * screen and presses Force stop through the accessibility tree, including
     * the confirmation dialog. If the OEM screen differs, the button is not
     * invented: the user is told it could not be found.
     */
    private fun forceStopForeground(): Boolean {
        val pkg = currentPackage() ?: return false
        if (!canReadWindows()) return false
        if (pkg == service.packageName) {
            toast("Seeker is the app in front")
            return true
        }
        if (!openForegroundSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)) return false

        clickByText(match = ::isForceStop, attempts = 14) { found ->
            if (!found) {
                toast("Couldn't find Force stop on this screen")
                return@clickByText
            }
            // Samsung animates the confirmation in; give it a moment, then poll.
            handler.postDelayed({
                clickByText(match = ::isConfirm, attempts = 25) { confirmed ->
                    if (!confirmed) toast("Force stop needs one more tap")
                }
            }, 400L)
        }
        return true
    }

    private fun isForceStop(text: String): Boolean =
        text.trim().lowercase().contains("force stop")

    private fun isConfirm(text: String): Boolean {
        val value = text.trim().lowercase()
        return value == "ok" || value == "force stop" || value == "confirm"
    }

    /** Polls the active window because a settings screen is not instant. */
    private fun clickByText(match: (String) -> Boolean, attempts: Int, then: (Boolean) -> Unit) {
        if (attempts <= 0) {
            then(false)
            return
        }
        val root = runCatching { service.rootInActiveWindow }.getOrNull()
        if (root != null && clickFirst(root, match, depth = 0)) {
            then(true)
            return
        }
        handler.postDelayed({ clickByText(match, attempts - 1, then) }, 200L)
    }

    private fun clickFirst(node: AccessibilityNodeInfo, match: (String) -> Boolean, depth: Int): Boolean {
        if (depth > 24) return false
        val text = node.text?.toString().orEmpty()
        val description = node.contentDescription?.toString().orEmpty()
        if (node.isClickable && (match(text) || match(description))) {
            if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        }
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            if (child.isVisibleToUser && clickFirst(child, match, depth + 1)) return true
        }
        return false
    }

    private fun toast(message: String) {
        Toast.makeText(service, message, Toast.LENGTH_SHORT).show()
    }

    @Suppress("unused")
    private fun context(): Context = service
}
