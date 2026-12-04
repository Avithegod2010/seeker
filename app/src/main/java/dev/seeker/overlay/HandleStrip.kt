package dev.seeker.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/**
 * The collapsed pill and the only touchable surface. It never resizes, which is
 * what keeps the gesture alive: Android delivers the rest of a gesture to the
 * window that received ACTION_DOWN, wherever the finger travels afterwards.
 *
 * Points are reported in screen coordinates so the fan can hit-test against the
 * same origin it draws from.
 */
class HandleStrip(
    context: Context,
    private val listener: Listener,
) : View(context) {

    interface Listener {
        fun onPressStart(screenX: Float, screenY: Float)
        fun onPressMove(screenX: Float, screenY: Float)
        fun onPressEnd(screenX: Float, screenY: Float, cancelled: Boolean)
    }

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rect = RectF()

    private val handler = Handler(Looper.getMainLooper())
    private val staleGuard = Runnable { listener.onPressEnd(0f, 0f, true) }

    /** A cancel from the platform gets a short grace period: if movement resumes,
     *  the gesture is still ours. */
    private val cancelGrace = Runnable { listener.onPressEnd(0f, 0f, true) }

    private var engaged = false
    private val location = IntArray(2)

    /**
     * Android's back gesture is an input monitor and sees the raw stream before
     * window dispatch, so consuming the touch is not enough. Declaring an
     * exclusion over the strip tells the system to leave this band alone.
     * The platform honours at most 200 dp per edge, so the rect is capped and centred.
     */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val maxHeight = (200f * resources.displayMetrics.density).toInt()
        val excluded = minOf(h, maxHeight)
        val top = (h - excluded) / 2
        systemGestureExclusionRects = listOf(Rect(0, top, w, top + excluded))
    }

    /** The pill steps aside while the fan is open. */
    fun setEngaged(value: Boolean) {
        if (engaged == value) return
        engaged = value
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        getLocationOnScreen(location)
        val x = location[0] + event.x
        val y = location[1] + event.y

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                armStaleGuard()
                disarmCancelGrace()
                listener.onPressStart(x, y)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                armStaleGuard()
                disarmCancelGrace()
                listener.onPressMove(x, y)
                return true
            }

            MotionEvent.ACTION_UP -> {
                disarmStaleGuard()
                disarmCancelGrace()
                listener.onPressEnd(x, y, false)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                // Hold the gesture briefly: the platform sometimes cancels on a
                // relayout or a hand-off, then keeps sending movement.
                disarmStaleGuard()
                handler.removeCallbacks(cancelGrace)
                handler.postDelayed(cancelGrace, 180L)
                return true
            }

            MotionEvent.ACTION_OUTSIDE -> {
                disarmStaleGuard()
                disarmCancelGrace()
                listener.onPressEnd(x, y, true)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun armStaleGuard() {
        handler.removeCallbacks(staleGuard)
        handler.postDelayed(staleGuard, 8_000L)
    }

    private fun disarmStaleGuard() {
        handler.removeCallbacks(staleGuard)
    }

    private fun disarmCancelGrace() {
        handler.removeCallbacks(cancelGrace)
    }

    fun release() {
        handler.removeCallbacks(staleGuard)
        handler.removeCallbacks(cancelGrace)
    }

    /** Light tick when the pointer crosses into a new slice. */
    fun tick() {
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    override fun onDraw(canvas: Canvas) {
        if (engaged) return

        val thickness = dp(4f)
        val length = dp(220f)
        val left = width - thickness - dp(2f)
        val cy = height / 2f

        rect.set(left, cy - length / 2f, left + thickness, cy + length / 2f)
        fill.color = Handle
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, fill)
    }

    private companion object {
        val Handle = Color.argb(0x8C, 0xE4, 0xD9, 0xFF)
    }
}
