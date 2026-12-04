package dev.seeker.overlay

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast

/**
 * Owns the single overlay window that hosts both the collapsed handle and the
 * open fan. One window, resized in place, so the gesture that started on the
 * handle keeps flowing to the same view after the fan opens.
 */
class EdgeOverlay(private val service: AccessibilityService) {

    private val windowManager: WindowManager =
        service.getSystemService(WindowManager::class.java)

    private val density: Float = service.resources.displayMetrics.density
    private fun dp(value: Float): Int = (value * density).toInt()

    /** Touchable strip. Wider than the drawn pill so it is easy to catch. */
    private val collapsedWidth = dp(14f)
    private val handleLength = dp(220f)
    private val fanRadius = dp(169f)

    private var surface: EdgeSurface? = null
    private var params: WindowManager.LayoutParams? = null

    fun attach() {
        if (surface != null) return

        val view = EdgeSurface(
            context = service,
            onExpand = ::applyExpanded,
            onSlice = { index ->
                Toast.makeText(service, "Slice ${index + 1}", Toast.LENGTH_SHORT).show()
            },
        )

        val screenHeight = service.resources.displayMetrics.heightPixels
        val layout = WindowManager.LayoutParams(
            collapsedWidth,
            handleLength,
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
            // Handle centre sits at 59% of the screen height.
            y = ((0.59f - 0.5f) * screenHeight).toInt()
            title = "Seeker edge"
        }

        val added = runCatching { windowManager.addView(view, layout) }.isSuccess
        if (added) {
            surface = view
            params = layout
        }
    }

    fun detach() {
        val view = surface ?: return
        surface = null
        params = null
        runCatching { windowManager.removeView(view) }
        view.release()
    }

    private fun applyExpanded(expanded: Boolean) {
        val view = surface ?: return
        val layout = params ?: return

        layout.width = if (expanded) fanRadius + dp(28f) else collapsedWidth
        layout.height = if (expanded) fanRadius * 2 + dp(44f) else handleLength
        runCatching { windowManager.updateViewLayout(view, layout) }
    }
}
