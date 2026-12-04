package dev.seeker.core.action

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent

/**
 * Runs one action. Everything here is a platform call with no UI of its own;
 * failures are reported back so the caller can explain them instead of
 * pretending something happened.
 */
class ActionDispatcher(private val service: AccessibilityService) {

    private val audio: AudioManager = service.getSystemService(AudioManager::class.java)
    private val cameras: CameraManager = service.getSystemService(CameraManager::class.java)

    private var torchOn = false
    private var torchId: String? = null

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

        "flashlight" -> toggleTorch()
        "brightness_up" -> nudgeBrightness(+28)
        "brightness_down" -> nudgeBrightness(-28)
        "adaptive_brightness" -> toggleAdaptiveBrightness()

        "apps" -> openApps()
        "web_search" -> openUrl("https://www.google.com/search")

        else -> false
    }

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

    private fun openApps(): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
    }.isSuccess

    private fun openUrl(url: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
    }.isSuccess

    /** True when the permission this action needs is currently granted. */
    fun canRun(action: Action): Boolean = when (action.capability) {
        Capability.ACCESSIBILITY -> true
        Capability.WRITE_SETTINGS -> Settings.System.canWrite(service)
        Capability.NOTIFICATION_LISTENER, Capability.PRIVILEGED -> false
    }

    fun hasTorch(): Boolean = runCatching {
        cameras.cameraIdList.any {
            cameras.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrDefault(false)

    @Suppress("unused")
    private fun context(): Context = service
}
