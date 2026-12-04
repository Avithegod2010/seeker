package dev.seeker.overlay

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionDispatcher
import dev.seeker.core.action.DefaultPie
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleSide
import dev.seeker.core.model.HapticStrength
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieStyle
import dev.seeker.core.model.PieTheme
import dev.seeker.core.model.paletteFor
import dev.seeker.core.model.toStyle

/**
 * Two windows, on purpose.
 *
 * The handle is the only touchable surface and never changes size while a finger
 * is down, so the gesture that starts on it is never interrupted. The fan lives in
 * a second, non-touchable window that is always present and simply stops drawing
 * when closed, which means it can cover half the screen without swallowing a tap
 * meant for the app underneath.
 */
class EdgeOverlay(private val service: AccessibilityService) : HandleStrip.Listener {

    private val windowManager: WindowManager =
        service.getSystemService(WindowManager::class.java)

    private val displayManager: DisplayManager =
        service.getSystemService(DisplayManager::class.java)

    private val handler = Handler(Looper.getMainLooper())

    private val density: Float = service.resources.displayMetrics.density
    private fun dp(value: Float): Int = (value * density).toInt()

    private var handleConfig = HandleConfig()
    private var look = LookConfig()

    private val audio: AudioManager = service.getSystemService(AudioManager::class.java)

    private var strip: HandleStrip? = null
    private var fan: FanView? = null
    private var stripParams: WindowManager.LayoutParams? = null
    private var fanParams: WindowManager.LayoutParams? = null
    private var attached = false
    private var listening = false

    /** Geometry the windows were built for; display events also fire for unrelated
     *  changes (screen on/off, refresh rate), so rebuild only on a real change. */
    private var builtWidth = 0
    private var builtHeight = 0

    private val slices = mutableListOf<Action>().apply { addAll(DefaultPie.slices) }

    /** Hold on one slice for this long and it fires without lifting. */
    private var holdDelayMs = 500L

    private val holdTask = Runnable {
        if (engaged && hovered >= 0) {
            val index = hovered
            closeGesture()
            run(index)
        }
    }

    private var hovered = -1
    private var engaged = false
    private var paused = false
    private var pausedPackages: Set<String> = emptySet()
    private var foreground: String? = null
    private var hapticStrength = HapticStrength.MEDIUM

    private val dispatcher by lazy { ActionDispatcher(service) }

    /* -----------------------------------------------------------------------------------------
     * Configuration
     * --------------------------------------------------------------------------------------- */

    fun setSlices(value: List<Action>) {
        slices.clear()
        slices.addAll(value.take(7))
        fan?.slices = slices.toList()
    }

    /** Quick Settings tile and the Settings screen both drive this. */
    fun setPaused(value: Boolean) {
        if (paused == value) return
        paused = value
        applyVisibility()
    }

    /** Hides the handle in the apps the user chose. */
    fun setPausedPackages(packages: Set<String>) {
        if (pausedPackages == packages) return
        pausedPackages = packages
        applyVisibility()
    }

    fun onForegroundChanged(packageName: String) {
        if (foreground == packageName) return
        foreground = packageName
        applyVisibility()
    }

    private fun applyVisibility() {
        val hide = paused || (foreground != null && foreground in pausedPackages)
        if (hide && attached) detach()
        if (!hide && !attached) attach()
    }

    fun setHoldDelay(milliseconds: Int) {
        holdDelayMs = milliseconds.toLong().coerceIn(150L, 2000L)
    }

    fun setHaptic(strength: HapticStrength) {
        hapticStrength = strength
        strip?.haptic = strength
    }

    fun setHandle(value: HandleConfig) {        val previous = handleConfig
        handleConfig = value

        strip?.config = value
        fan?.side = value.side

        if (attached && (
                previous.side != value.side ||
                    previous.touchWidthDp != value.touchWidthDp ||
                    previous.lengthDp != value.lengthDp ||
                    previous.heightPercent != value.heightPercent
                )
        ) {
            applyGeometry()
        }
    }

    private fun applyGeometry() {
        val stripView = strip ?: return
        val stripLayout = stripParams ?: return
        val fanView = fan
        val fanLayout = fanParams

        stripLayout.width = dp(handleConfig.touchWidthDp.toFloat())
        stripLayout.height = dp(handleConfig.lengthDp.toFloat())
        stripLayout.gravity = gravity()
        stripLayout.y = centreOffset()

        runCatching { windowManager.updateViewLayout(stripView, stripLayout) }

        if (fanView != null && fanLayout != null) {
            fanLayout.gravity = gravity()
            fanLayout.y = centreOffset()
            runCatching { windowManager.updateViewLayout(fanView, fanLayout) }
        }
    }

    fun setLook(value: LookConfig) {
        val previousRadius = fanRadius()
        look = value
        fan?.style = style()

        if (attached && fanRadius() != previousRadius) {
            val fanView = fan ?: return
            val fanLayout = fanParams ?: return
            fanLayout.width = fanRadius() + dp(28f)
            fanLayout.height = fanRadius() * 2 + dp(44f)
            runCatching { windowManager.updateViewLayout(fanView, fanLayout) }
        }
    }

    private fun style(): PieStyle = look.toStyle(fanRadius().toFloat(), density)

    private fun gravity(): Int =
        (if (handleConfig.side == HandleSide.LEFT) Gravity.START else Gravity.END) or
            Gravity.CENTER_VERTICAL

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) scheduleRebuild()
        }
    }

    private val rebuildTask = Runnable {
        val metrics = displayMetrics()
        val changed = metrics.widthPixels != builtWidth || metrics.heightPixels != builtHeight
        if (attached && changed) {
            detach()
            attach()
        }
    }

    fun scheduleRebuild() {
        handler.removeCallbacks(rebuildTask)
        handler.postDelayed(rebuildTask, 350L)
    }

    /* -----------------------------------------------------------------------------------------
     * Window lifecycle
     * --------------------------------------------------------------------------------------- */

    fun attach() {
        if (attached) return

        val stripView = HandleStrip(service, this).apply {
            config = handleConfig
            haptic = hapticStrength
        }
        val stripLayout = baseParams(
            dp(handleConfig.touchWidthDp.toFloat()),
            dp(handleConfig.lengthDp.toFloat()),
        ).apply { title = "Seeker handle" }

        if (!runCatching { windowManager.addView(stripView, stripLayout) }.isSuccess) return

        val fanView = FanView(service, style()).apply {
            slices = this@EdgeOverlay.slices.toList()
            side = handleConfig.side
        }
        val fanLayout = baseParams(
            fanRadius() + dp(28f),
            fanRadius() * 2 + dp(44f),
        ).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            title = "Seeker fan"
        }
        runCatching { windowManager.addView(fanView, fanLayout) }

        strip = stripView
        fan = fanView
        stripParams = stripLayout
        fanParams = fanLayout
        attached = true

        val metrics = displayMetrics()
        builtWidth = metrics.widthPixels
        builtHeight = metrics.heightPixels

        if (!listening) {
            displayManager.registerDisplayListener(displayListener, handler)
            listening = true
        }
    }

    fun detach() {
        handler.removeCallbacks(rebuildTask)
        handler.removeCallbacks(holdTask)
        if (listening) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
            listening = false
        }

        strip?.let {
            runCatching { windowManager.removeView(it) }
            it.release()
        }
        fan?.let { runCatching { windowManager.removeView(it) } }

        strip = null
        fan = null
        stripParams = null
        fanParams = null
        attached = false
        engaged = false
        hovered = -1
    }

    private fun baseParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = gravity()
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            y = centreOffset()
        }

    /* -----------------------------------------------------------------------------------------
     * Geometry
     * --------------------------------------------------------------------------------------- */

    private fun displayMetrics(): DisplayMetrics {
        val metrics = DisplayMetrics()
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) {
            @Suppress("DEPRECATION")
            display.getRealMetrics(metrics)
        } else {
            metrics.setTo(service.resources.displayMetrics)
        }
        return metrics
    }

    private fun screenHeight(): Int = displayMetrics().heightPixels
    private fun screenWidth(): Int = displayMetrics().widthPixels

    /** Handle centre at the configured share of the screen height. */
    private fun centreOffset(): Int =
        ((handleConfig.heightPercent - 50) / 100f * screenHeight()).toInt()

    private fun centreY(): Float = screenHeight() / 2f + centreOffset()

    private fun deltaX(screenX: Float): Float =
        if (handleConfig.side == HandleSide.LEFT) -screenX else screenX - screenWidth()

    /** Pie radius, clamped so the fan still fits a landscape screen. */
    private fun fanRadius(): Int =
        minOf(dp(look.radiusDp.toFloat()), (screenHeight() - dp(64f)) / 2)

    /* -----------------------------------------------------------------------------------------
     * Gesture routing
     * --------------------------------------------------------------------------------------- */

    override fun onPressStart(screenX: Float, screenY: Float) {
        engaged = true
        handler.removeCallbacks(holdTask)
        strip?.setEngaged(true)
        setFanVisible(true)
        updateHover(screenX, screenY)
    }

    override fun onPressMove(screenX: Float, screenY: Float) {
        if (engaged) updateHover(screenX, screenY)
    }

    override fun onPressEnd(screenX: Float, screenY: Float, cancelled: Boolean) {
        if (!engaged) return
        engaged = false
        handler.removeCallbacks(holdTask)

        val index = if (cancelled) {
            -1
        } else {
            fan?.selectIndex(deltaX(screenX), screenY - centreY()) ?: -1
        }
        hovered = -1

        setFanVisible(false)
        strip?.setEngaged(false)

        if (index >= 0) run(index)
    }

    private fun closeGesture() {
        engaged = false
        handler.removeCallbacks(holdTask)
        hovered = -1
        setFanVisible(false)
        strip?.setEngaged(false)
    }

    private fun run(index: Int) {
        val action = slices.getOrNull(index) ?: return

        if (look.sound) {
            runCatching {
                audio.playSoundEffect(android.view.SoundEffectConstants.CLICK)
            }
        }

        if (!dispatcher.canRun(action)) {
            Log.w(TAG, "cannot run ${action.id}: ${action.capability}")
            Toast.makeText(
                service,
                "${action.label} needs a permission Seeker does not have yet",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }

        if (!dispatcher.perform(action)) {
            Log.w(TAG, "action failed: ${action.id}")
            Toast.makeText(service, "Couldn't run ${action.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateHover(screenX: Float, screenY: Float) {
        val view = fan ?: return
        val index = view.hitTest(deltaX(screenX), screenY - centreY())
        if (index != hovered && index >= 0) strip?.tick()
        hovered = index
        view.setHover(index)

        handler.removeCallbacks(holdTask)
        if (engaged && index >= 0) {
            handler.postDelayed(holdTask, holdDelayMs)
        }
    }

    private fun setFanVisible(visible: Boolean) {
        fan?.open = visible
    }

    private companion object {
        const val TAG = "Seeker"
    }
}
