package dev.seeker.overlay

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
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

/**
 * Two windows, on purpose.
 *
 * The handle is the only touchable surface and never changes size, so the gesture
 * that starts on it is never interrupted by a relayout. The fan lives in a second,
 * non-touchable window that is shown while the finger is down, which means it can
 * cover half the screen without ever swallowing a tap meant for the app underneath.
 */
class EdgeOverlay(private val service: AccessibilityService) : HandleStrip.Listener {

    private val windowManager: WindowManager =
        service.getSystemService(WindowManager::class.java)

    private val displayManager: DisplayManager =
        service.getSystemService(DisplayManager::class.java)

    private val handler = Handler(Looper.getMainLooper())

    private val density: Float = service.resources.displayMetrics.density
    private fun dp(value: Float): Int = (value * density).toInt()

    private val stripWidth = dp(14f)
    private val handleLength = dp(220f)

    private var strip: HandleStrip? = null
    private var fan: FanView? = null
    private var attached = false
    private var listening = false

    /** Geometry the current windows were built for; display events also fire for
     *  unrelated changes (screen on/off, refresh rate), so rebuild only on a real change. */
    private var builtWidth = 0
    private var builtHeight = 0

    private var hovered = -1
    private var engaged = false

    private val slices = mutableListOf<Action>().apply { addAll(DefaultPie.slices) }

    fun setSlices(value: List<Action>) {
        slices.clear()
        slices.addAll(value.take(7))
        fan?.slices = slices.toList()
    }

    private val dispatcher by lazy { ActionDispatcher(service) }

    /** Hold on one slice for this long and it fires without lifting. */
    private val holdDelayMs = 500L
    private val holdTask = Runnable {
        if (engaged && hovered >= 0) {
            val index = hovered
            closeGesture()
            run(index)
        }
    }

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

        val stripView = HandleStrip(service, this)
        val stripLayout = baseParams(stripWidth, handleLength).apply {
            width = stripWidth
            height = handleLength
            title = "Seeker handle"
        }
        if (!runCatching { windowManager.addView(stripView, stripLayout) }.isSuccess) return

        val fanView = FanView(service, fanRadius().toFloat()).apply {
            slices = this@EdgeOverlay.slices.toList()
        }
        val fanLayout = baseParams(fanRadius() + dp(28f), fanRadius() * 2 + dp(44f)).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            width = fanRadius() + dp(28f)
            height = fanRadius() * 2 + dp(44f)
            title = "Seeker fan"
        }
        runCatching { windowManager.addView(fanView, fanLayout) }

        strip = stripView
        fan = fanView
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
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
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

    /** Renders the handle centre at 59% of the screen height. */
    private fun centreOffset(): Int = ((0.59f - 0.5f) * screenHeight()).toInt()

    private fun centreX(): Float = displayMetrics().widthPixels.toFloat()
    private fun centreY(): Float = screenHeight() / 2f + centreOffset()

    /** Pie radius, clamped so the fan still fits a landscape screen. */
    private fun fanRadius(): Int = minOf(dp(169f), (screenHeight() - dp(64f)) / 2)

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

        val index = if (cancelled) -1 else fan?.selectIndex(screenX, screenY, centreX(), centreY()) ?: -1
        hovered = -1

        setFanVisible(false)
        strip?.setEngaged(false)

        if (index >= 0) {
            run(index)
        }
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
        val index = view.hitTest(screenX, screenY, centreX(), centreY())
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
