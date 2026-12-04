package dev.seeker.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.HandleConfigStore
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SeekerAccessibilityService : AccessibilityService() {

    private var overlay: EdgeOverlay? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        super.onServiceConnected()

        val created = EdgeOverlay(this).also { it.attach() }
        overlay = created

        // The overlay is a live view of the stored pie: edit slices in the app and
        // the very next swipe uses them, with no restart.
        scope.launch {
            PieConfigStore(applicationContext).sliceIds.collect { ids ->
                created.setSlices(ids.mapNotNull(ActionRegistry::find))
            }
        }

        scope.launch {
            HandleConfigStore(applicationContext).config.collect { config ->
                created.setHandle(config)
            }
        }

        scope.launch {
            LookConfigStore(applicationContext).config.collect { look ->
                created.setLook(look)
            }
        }

        scope.launch {
            SettingsStore(applicationContext).settings.collect { settings ->
                created.setPaused(!settings.enabled)
                created.setPausedPackages(settings.pausedPackages)
                created.setHoldDelay(settings.holdDelayMs)
                created.setHaptic(settings.haptic)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.toString()?.let { overlay?.onForegroundChanged(it) }
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.scheduleRebuild()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        overlay?.detach()
        overlay = null
        scope.cancel()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        overlay?.detach()
        overlay = null
        scope.cancel()
        super.onDestroy()
    }
}
