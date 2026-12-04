package dev.seeker.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import dev.seeker.core.action.Action
import dev.seeker.core.model.HandleSide
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The fan. Visual only: it lives in a non-touchable window and never handles input.
 *
 * Geometry, motion and the centre hub are real here; slice content (icons and
 * actions) arrives with the configuration layer in parts 4-6.
 */
class FanView(
    context: Context,
    private val radius: Float,
    /** Pulls the hub in from the right edge. Zero in the overlay, where the hub
     *  belongs on the screen edge; a little in the app preview so the hub is not
     *  cut in half by the card. */
    private val hubInset: Float = 0f,
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val holeRatio = 0.41f
    private val cornerRadius = dp(20f)
    private val gapDeg = 1.1f
    private val fanStart = 62f
    private val fanTotal = 236f

    private var sliceCount = 5

    /** Slices to draw; empty until the configuration layer provides content. */
    var slices: List<Action> = emptyList()
        set(value) {
            field = value
            sliceCount = value.size.coerceIn(1, 7)
            invalidate()
        }

    private val path = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(0xF2, 0xEF, 0xF7)
        textSize = dp(19f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(0xB0, 0xF2, 0xEF, 0xF7)
        textSize = dp(10.5f)
        textAlign = Paint.Align.CENTER
    }

    private val iconPaint: Paint by lazy { AppIcons.paint(context, dp(30f), IdleIcon) }
    private val mirror = Matrix()

    var side: HandleSide = HandleSide.RIGHT
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    private var clock = ""
    private var date = ""

    /* -----------------------------------------------------------------------------------------
     * State and motion
     * --------------------------------------------------------------------------------------- */

    var open: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            if (value) {
                refreshClock()
                openAnimator.interpolator = DecelerateInterpolator(2.2f)
            } else {
                openAnimator.interpolator = AccelerateInterpolator(1.6f)
            }
            openAnimator.cancel()
            openAnimator.setFloatValues(openProgress, if (value) 1f else 0f)
            openAnimator.start()
        }

    private var openProgress = 0f
    private val openAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 230L
        addUpdateListener {
            openProgress = it.animatedValue as Float
            invalidate()
        }
    }

    private var hovered = -1
    private var previousHovered = -1
    private var hoverProgress = 0f
    private val hoverAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 140L
        addUpdateListener {
            hoverProgress = it.animatedValue as Float
            invalidate()
        }
    }

    fun setHover(index: Int) {
        if (index == hovered) return
        previousHovered = hovered
        hovered = index
        hoverAnimator.cancel()
        hoverAnimator.setFloatValues(0f, 1f)
        hoverAnimator.start()
    }

    override fun onDetachedFromWindow() {
        openAnimator.cancel()
        hoverAnimator.cancel()
        super.onDetachedFromWindow()
    }

    /* -----------------------------------------------------------------------------------------
     * Drawing
     * --------------------------------------------------------------------------------------- */

    override fun onDraw(canvas: Canvas) {
        if (openProgress <= 0.01f) return

        val left = side == HandleSide.LEFT
        val hubX = if (left) 0f else width - hubInset
        val buildCx = if (left) width.toFloat() else hubX
        val sign = if (left) -1f else 1f
        val cy = height / 2f

        if (left) mirror.setScale(-1f, 1f, width / 2f, 0f)

        val spread = 0.86f + 0.14f * openProgress
        val total = fanTotal * spread
        val start = fanStart + (fanTotal - total) / 2f
        val sweep = total / sliceCount

        val base = radius * (0.90f + 0.10f * openProgress)
        val outerBase = base
        val innerBase = base * holeRatio

        val alpha = (255 * openProgress).roundToInt().coerceIn(0, 255)

        for (index in 0 until sliceCount) {
            val growth = growthOf(index)
            val outer = outerBase * (1f + 0.055f * growth)
            val inner = innerBase * (1f - 0.05f * growth)
            val gap = gapDeg * (1f - 0.55f * growth)

            PieGeometry.slice(
                path = path,
                cx = buildCx,
                cy = cy,
                outer = outer,
                inner = inner,
                startDeg = start + index * sweep + gap,
                endDeg = start + (index + 1) * sweep - gap,
                corner = cornerRadius,
            )
            if (left) path.transform(mirror)

            fill.color = blend(IdleSlice, SelectedSlice, growth)
            fill.alpha = alpha
            canvas.drawPath(path, fill)
        }

        drawIcons(canvas, hubX, sign, cy, innerBase, outerBase, start, sweep, alpha)
        drawHub(canvas, hubX, sign, cy, innerBase, alpha)
    }

    private fun drawIcons(
        canvas: Canvas,
        hubX: Float,
        sign: Float,
        cy: Float,
        innerBase: Float,
        outerBase: Float,
        start: Float,
        sweep: Float,
        alpha: Int,
    ) {
        if (slices.isEmpty()) return

        val midRadius = (innerBase + outerBase) / 2f
        val baseSize = dp(30f)

        for (index in slices.indices) {
            val glyph = AppIcons.glyph(slices[index].icon) ?: continue
            val growth = growthOf(index)
            val angle = Math.toRadians((start + (index + 0.5f) * sweep).toDouble())
            val x = hubX + sign * midRadius * cos(angle).toFloat()
            val y = cy + midRadius * sin(angle).toFloat()

            iconPaint.textSize = baseSize * (1f + 0.10f * growth)
            iconPaint.color = blend(IdleIcon, SelectedIcon, growth)
            iconPaint.alpha = alpha
            canvas.drawText(glyph, x, y + iconPaint.textSize * 0.36f, iconPaint)
        }
    }

    private fun drawHub(canvas: Canvas, hubX: Float, sign: Float, cy: Float, innerBase: Float, alpha: Int) {
        fill.color = Hub
        fill.alpha = alpha
        canvas.drawCircle(hubX, cy, innerBase * 0.97f, fill)

        ring.color = HubRing
        ring.alpha = (alpha * 0.6f).roundToInt()
        ring.strokeWidth = dp(1.2f)
        canvas.drawCircle(hubX, cy, innerBase * 0.97f, ring)

        // The hub sits on the screen edge, so the readout goes in the visible half
        // rather than on a half-clipped circle.
        val textX = hubX - sign * innerBase * 0.46f
        val textAlpha = (alpha * ((openProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)).roundToInt()

        timePaint.alpha = textAlpha
        datePaint.alpha = (textAlpha * 0.75f).roundToInt()

        canvas.drawText(clock, textX, cy + dp(2f), timePaint)
        canvas.drawText(date, textX, cy + dp(17f), datePaint)
    }

    private fun growthOf(index: Int): Float = when (index) {
        hovered -> hoverProgress
        previousHovered -> 1f - hoverProgress
        else -> 0f
    }

    /* -----------------------------------------------------------------------------------------
     * Hit testing and content
     * --------------------------------------------------------------------------------------- */

    fun hitTest(dx: Float, dy: Float): Int =
        PieGeometry.angularIndex(
            dx = dx,
            dy = dy,
            inner = radius * holeRatio,
            outer = radius,
            startDeg = fanStart,
            sweepDeg = fanTotal,
            count = sliceCount,
        )

    /** Index to act on at release: inside the ring wins, otherwise the flick direction. */
    fun selectIndex(dx: Float, dy: Float): Int {
        val strict = hitTest(dx, dy)
        if (strict >= 0) return strict
        return PieGeometry.angularIndexByAngle(dx, dy, fanStart, fanTotal, sliceCount)
    }

    private fun refreshClock() {
        val now = Date()
        clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        date = SimpleDateFormat("EEE d", Locale.getDefault()).format(now)
    }

    private fun blend(from: Int, to: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val a = (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * f).roundToInt()
        val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * f).roundToInt()
        val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * f).roundToInt()
        val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * f).roundToInt()
        return Color.argb(a, r, g, b)
    }

    private companion object {
        val IdleSlice = Color.rgb(0x26, 0x23, 0x2E)
        val SelectedSlice = Color.rgb(0xC9, 0xB6, 0xF7)
        val Hub = Color.rgb(0x11, 0x10, 0x1A)
        val HubRing = Color.argb(0x59, 0xC9, 0xB6, 0xF7)
        val IdleIcon = Color.rgb(0xCF, 0xC8, 0xDC)
        val SelectedIcon = Color.rgb(0x24, 0x1F, 0x2F)
    }
}
