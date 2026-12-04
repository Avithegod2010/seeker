package dev.seeker.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Draws the collapsed handle and, once touched, the fan.
 *
 * The fan is temporary geometry for the part 2 spike: part 3 replaces the
 * drawing and hit-testing with the real renderer, driven by configuration.
 */
class EdgeSurface(
    context: Context,
    private val onExpand: (Boolean) -> Unit,
    private val onSlice: (Int) -> Unit,
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val radius = dp(169f)
    private val innerRadius = radius * 0.41f
    private val sliceCount = 6
    private val fanStart = 60f
    private val fanTotal = 240f
    private val gap = 2.2f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val rect = RectF()

    private var expanded = false
    private var hovered = -1

    private val handler = Handler(Looper.getMainLooper())
    private val cancelFallback = Runnable { finish() }

    /* -----------------------------------------------------------------------------------------
     * System gesture exclusion
     *
     * Android's back gesture runs as an input monitor and sees the raw touch before window
     * dispatch, so consuming the event is not enough: swiping our handle would also navigate
     * back. Declaring an exclusion over the handle tells the system to leave that strip alone.
     * --------------------------------------------------------------------------------------- */

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGestureExclusion()
    }

    private fun updateGestureExclusion() {
        if (width == 0 || height == 0) return
        if (expanded) {
            systemGestureExclusionRects = emptyList()
            return
        }
        // The platform only honours 200 dp of exclusion per edge, and clamps whatever
        // exceeds it from one end. Submit an exactly 200 dp band centred on the handle
        // so nothing is silently dropped.
        val maxHeight = (200f * resources.displayMetrics.density).toInt()
        val excluded = minOf(height, maxHeight)
        val top = (height - excluded) / 2
        systemGestureExclusionRects = listOf(Rect(0, top, width, top + excluded))
    }

    /* -----------------------------------------------------------------------------------------
     * Touch
     * --------------------------------------------------------------------------------------- */

    override fun onTouchEvent(event: MotionEvent): Boolean {
        Log.d(TAG, "touch ${event.actionMasked} at ${event.x.toInt()},${event.y.toInt()} size ${width}x$height")
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                handler.removeCallbacks(cancelFallback)
                hovered = -1
                if (!expanded) {
                    expanded = true
                    updateGestureExclusion()
                    onExpand(true)
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                // A resize can deliver a cancel on some OEM builds; ignore it while
                // movement is still arriving.
                handler.removeCallbacks(cancelFallback)
                val index = hitTest(event.x, event.y)
                if (index != hovered) {
                    hovered = index
                    if (index >= 0) {
                        performHapticFeedback(
                            HapticFeedbackConstants.CLOCK_TICK,
                            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
                        )
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(cancelFallback)
                val index = hitTest(event.x, event.y)
                if (index >= 0) onSlice(index)
                finish()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(cancelFallback)
                handler.postDelayed(cancelFallback, 160L)
                return true
            }

            MotionEvent.ACTION_OUTSIDE -> {
                finish()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun finish() {
        handler.removeCallbacks(cancelFallback)
        if (!expanded) return
        expanded = false
        hovered = -1
        invalidate()
        updateGestureExclusion()
        onExpand(false)
    }

    fun release() {
        handler.removeCallbacks(cancelFallback)
    }

    private fun hitTest(x: Float, y: Float): Int {
        val cx = width.toFloat()
        val cy = height / 2f
        val dx = x - cx
        val dy = y - cy
        val distance = hypot(dx, dy)
        if (distance < innerRadius * 0.94f || distance > radius * 1.06f) return -1

        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (angle < 0f) angle += 360f
        if (angle < fanStart || angle > fanStart + fanTotal) return -1

        val sweep = fanTotal / sliceCount
        return ((angle - fanStart) / sweep).toInt().coerceIn(0, sliceCount - 1)
    }

    /* -----------------------------------------------------------------------------------------
     * Drawing
     * --------------------------------------------------------------------------------------- */

    override fun onDraw(canvas: Canvas) {
        val cy = height / 2f
        val cx = width.toFloat()

        if (expanded) {
            drawFan(canvas, cx, cy)
        }
        drawHandle(canvas, cy)
    }

    private fun drawFan(canvas: Canvas, cx: Float, cy: Float) {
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

    private fun drawHandle(canvas: Canvas, cy: Float) {
        val thickness = dp(4f)
        val length = dp(220f)
        val left = width - thickness - dp(2f)

        rect.set(left, cy - length / 2f, left + thickness, cy + length / 2f)
        fill.color = Handle
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, fill)
    }

    private companion object {
        const val TAG = "SeekerEdge"
        val IdleSlice = Color.rgb(0x26, 0x23, 0x2E)
        val SelectedSlice = Color.rgb(0xC9, 0xB6, 0xF7)
        val Hub = Color.rgb(0x11, 0x10, 0x1A)
        val HubRing = Color.argb(0x59, 0xC9, 0xB6, 0xF7)
        val Handle = Color.argb(0x8C, 0xE4, 0xD9, 0xFF)
    }
}
