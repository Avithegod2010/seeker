package dev.seeker.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import dev.seeker.core.action.Action
import dev.seeker.core.model.HubContent
import dev.seeker.core.model.HandleSide
import dev.seeker.core.model.PieStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The fan. Visual only: it lives in a non-touchable window and never handles input.
 *
 * All appearance comes from [PieStyle], which both the overlay and the Look screen
 * derive, so the theme you pick is the theme you get.
 */
class FanView(
    context: Context,
    initialStyle: PieStyle,
    /** Pulls the hub in from the right edge. Zero in the overlay, where the hub
     *  belongs on the screen edge; a little in the app preview so the hub is not
     *  cut in half by the card. */
    private val hubInset: Float = 0f,
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    var style: PieStyle = initialStyle
        set(value) {
            field = value
            invalidate()
        }

    private val gapDeg = 1.1f
    private val fanStart = 62f

    private var sliceCount = 5

    /** Slices to draw; empty until the configuration layer provides content. */
    var slices: List<Action> = emptyList()
        set(value) {
            field = value
            sliceCount = value.size.coerceIn(1, 7)
            invalidate()
        }

    var side: HandleSide = HandleSide.RIGHT
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    /** Practice mode: the view accepts touches and reports instead of acting. */
    var practice: Boolean = false
    var onHoverSlice: ((Int) -> Unit)? = null
    var onPickSlice: ((Int) -> Unit)? = null

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!practice) return super.onTouchEvent(event)

        val hubX = if (side == HandleSide.LEFT) 0f else width - hubInset
        val dx = event.x - hubX
        val dy = event.y - height / 2f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val index = hitTest(dx, dy)
                setHover(index)
                onHoverSlice?.invoke(index)
                return true
            }
            MotionEvent.ACTION_UP -> {
                val index = selectIndex(dx, dy)
                setHover(-1)
                onHoverSlice?.invoke(-1)
                onPickSlice?.invoke(index)
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                setHover(-1)
                onHoverSlice?.invoke(-1)
                return true
            }
        }
        return true
    }

    private val path = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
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

    private val iconPaint: Paint by lazy { AppIcons.paint(context, dp(30f), Color.WHITE) }
    private val mirror = Matrix()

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

            // Respect "remove animations" in system settings.
            if (!ValueAnimator.areAnimatorsEnabled()) {
                openProgress = if (value) 1f else 0f
                invalidate()
                return
            }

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
        if (!ValueAnimator.areAnimatorsEnabled()) {
            hoverProgress = 1f
            previousHovered = -1
            invalidate()
            return
        }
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
        if (openProgress <= 0.01f) {
            // Same reason as the handle: clear, do not skip.
            canvas.drawColor(0, android.graphics.PorterDuff.Mode.CLEAR)
            return
        }

        val left = side == HandleSide.LEFT
        val hubX = if (left) 0f else width - hubInset
        val buildCx = if (left) width.toFloat() else hubX
        val sign = if (left) -1f else 1f
        val cy = height / 2f

        if (left) mirror.setScale(-1f, 1f, width / 2f, 0f)

        val fanTotal = style.sweepDeg
        val spread = 0.86f + 0.14f * openProgress
        val total = fanTotal * spread
        val start = fanStart + (fanTotal - total) / 2f
        val sweep = total / sliceCount

        val base = style.radiusPx * (0.90f + 0.10f * openProgress)
        val outerBase = base
        val innerBase = base * style.holeRatio
        val alpha = (255 * openProgress).roundToInt().coerceIn(0, 255)
        val palette = style.palette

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
                corner = style.cornerPx,
            )
            if (left) path.transform(mirror)

            val chosen = index == hovered || (index == previousHovered && growth > 0.5f)

            if (style.glass) {
                fill.color = if (chosen) palette.selected else palette.slice
                fill.alpha = (alpha * (if (chosen) 0.82f else 0.28f)).roundToInt()
                canvas.drawPath(path, fill)

                rim.color = withAlpha(palette.rim, (alpha * (if (chosen) 0.85f else 0.45f)).toInt())
                rim.strokeWidth = dp(1.1f)
                canvas.drawPath(path, rim)
            } else {
                fill.color = blend(palette.slice, palette.selected, growth)
                fill.alpha = alpha
                canvas.drawPath(path, fill)
            }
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

        val palette = style.palette
        val midRadius = (innerBase + outerBase) / 2f

        for (index in slices.indices) {
            val glyph = AppIcons.glyph(slices[index].icon) ?: continue
            val growth = growthOf(index)
            val angle = Math.toRadians((start + (index + 0.5f) * sweep).toDouble())
            val x = hubX + sign * midRadius * cos(angle).toFloat()
            val y = cy + midRadius * sin(angle).toFloat()

            iconPaint.textSize = style.iconPx * (1f + 0.10f * growth)
            iconPaint.color = blend(palette.iconIdle, palette.iconSelected, growth)
            iconPaint.alpha = alpha
            canvas.drawText(glyph, x, y + iconPaint.textSize * 0.36f, iconPaint)
        }
    }

    private fun drawHub(canvas: Canvas, hubX: Float, sign: Float, cy: Float, innerBase: Float, alpha: Int) {
        val palette = style.palette

        fill.color = palette.hub
        fill.alpha = if (style.glass) (alpha * 0.62f).roundToInt() else alpha
        canvas.drawCircle(hubX, cy, innerBase * 0.97f, fill)

        ring.color = withAlpha(palette.rim, (alpha * 0.28f).toInt())
        ring.alpha = (alpha * 0.6f).roundToInt()
        ring.strokeWidth = dp(1.2f)
        canvas.drawCircle(hubX, cy, innerBase * 0.97f, ring)

        if (style.centre == HubContent.NONE) {
            drawDot(canvas, hubX, cy, alpha, palette)
            return
        }

        // The hub sits on the screen edge, so the readout goes in the visible half
        // rather than on a half-clipped circle.
        val textX = hubX - sign * innerBase * 0.46f
        val textAlpha = (alpha * ((openProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)).roundToInt()

        timePaint.alpha = textAlpha
        datePaint.alpha = (textAlpha * 0.75f).roundToInt()

        when (style.centre) {
            HubContent.CLOCK -> {
                canvas.drawText(clock, textX, cy + dp(2f), timePaint)
                canvas.drawText(date, textX, cy + dp(17f), datePaint)
            }
            HubContent.DATE -> {
                datePaint.textSize = dp(14f)
                canvas.drawText(date, textX, cy + dp(4f), datePaint)
                datePaint.textSize = dp(10.5f)
            }
            HubContent.NONE -> Unit
        }
    }

    private fun drawDot(canvas: Canvas, hubX: Float, cy: Float, alpha: Int, palette: dev.seeker.core.model.PiePalette) {
        fill.color = withAlpha(palette.rim, (alpha * 0.55f).toInt())
        fill.alpha = alpha
        canvas.drawCircle(hubX - dp(2f), cy, dp(2.5f), fill)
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
            inner = style.radiusPx * style.holeRatio,
            outer = style.radiusPx,
            startDeg = fanStart,
            sweepDeg = style.sweepDeg,
            count = sliceCount,
        )

    /**
     * Index to act on at release.
     *
     * Inside the ring wins. A flick that overshoots the rim falls back to direction,
     * so overshooting still lands. Anything inside the hub — the clock — selects
     * nothing: lifting there closes the fan without running an action.
     */
    fun selectIndex(dx: Float, dy: Float): Int {
        val strict = hitTest(dx, dy)
        if (strict >= 0) return strict

        val distance = kotlin.math.hypot(dx, dy)
        val overshotRim = distance > style.radiusPx * 1.06f
        if (!overshotRim) return -1

        return PieGeometry.angularIndexByAngle(dx, dy, fanStart, style.sweepDeg, sliceCount)
    }

    private fun refreshClock() {
        val now = Date()
        clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        date = SimpleDateFormat("EEE d", Locale.getDefault()).format(now)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun blend(from: Int, to: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val a = (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * f).roundToInt()
        val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * f).roundToInt()
        val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * f).roundToInt()
        val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * f).roundToInt()
        return Color.argb(a, r, g, b)
    }
}
