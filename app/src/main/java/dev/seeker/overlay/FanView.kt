package dev.seeker.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/**
 * Visual-only fan. Hosted in a non-touchable window, so it never steals input
 * from the app underneath; the handle window owns the gesture.
 *
 * Temporary geometry for the part 2 spike: part 3 replaces this with the real
 * renderer driven by configuration.
 */
class FanView(context: Context, private val radius: Float) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val innerRadius = radius * 0.41f
    private val sliceCount = 6
    private val fanStart = 60f
    private val fanTotal = 240f
    private val gap = 2.2f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = android.graphics.Path()
    private val rect = RectF()

    var hovered: Int = -1
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    /** Draws only while the handle is held; the window itself never appears or disappears. */
    var open: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        if (!open) return

        val cx = width.toFloat()
        val cy = height / 2f
        val sweep = fanTotal / sliceCount

        for (index in 0 until sliceCount) {
            val from = fanStart + index * sweep + gap / 2f
            val to = fanStart + (index + 1) * sweep - gap / 2f
            val chosen = index == hovered
            val outer = if (chosen) radius * 1.03f else radius
            val inner = if (chosen) innerRadius * 0.94f else innerRadius

            path.reset()
            rect.set(cx - outer, cy - outer, cx + outer, cy + outer)
            path.arcTo(rect, from, to - from, false)
            rect.set(cx - inner, cy - inner, cx + inner, cy + inner)
            path.arcTo(rect, to, -(to - from), false)
            path.close()

            fill.color = if (chosen) SelectedSlice else IdleSlice
            canvas.drawPath(path, fill)
        }

        fill.color = Hub
        canvas.drawCircle(cx, cy, innerRadius * 0.92f, fill)
        stroke.color = HubRing
        stroke.strokeWidth = dp(1.2f)
        canvas.drawCircle(cx, cy, innerRadius * 0.92f, stroke)
    }

    /** Slice under a screen-space point, or -1. */
    fun hitTest(screenX: Float, screenY: Float, centreX: Float, centreY: Float): Int {
        val dx = screenX - centreX
        val dy = screenY - centreY
        val distance = kotlin.math.hypot(dx, dy)
        if (distance < innerRadius * 0.94f || distance > radius * 1.06f) return -1

        var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (angle < 0f) angle += 360f
        if (angle < fanStart || angle > fanStart + fanTotal) return -1

        val sweep = fanTotal / sliceCount
        return ((angle - fanStart) / sweep).toInt().coerceIn(0, sliceCount - 1)
    }

    private companion object {
        val IdleSlice = Color.rgb(0x26, 0x23, 0x2E)
        val SelectedSlice = Color.rgb(0xC9, 0xB6, 0xF7)
        val Hub = Color.rgb(0x11, 0x10, 0x1A)
        val HubRing = Color.argb(0x59, 0xC9, 0xB6, 0xF7)
    }
}
