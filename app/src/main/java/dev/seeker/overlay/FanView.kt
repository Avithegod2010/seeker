package dev.seeker.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import dev.seeker.core.model.FanSlice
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
 * A ring opens a second fan in this same view, at [childRadiusScale] of the
 * parent radius, over the same arc and hub. The parent is dimmed as one layer
 * (not one alpha pass per slice), and the hub turns into a back control only at
 * depth 1.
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

    /**
     * Ring geometry, declared together and never inline: the child fan keeps
     * the parent's inner radius (so the hub is the boundary), and its outer
     * radius is this share of the parent's.
     */
    private val childRadiusScale = 0.62f
    private val childIconScale = 0.74f
    private val parentDimAlpha = 0.35f
    private val ringDotRadiusDp = 1.7f

    private var sliceCount = 5

    /** Top-level slices to draw; empty until the configuration layer provides content. */
    var slices: List<FanSlice> = emptyList()
        set(value) {
            field = value
            sliceCount = if (value.isEmpty()) 5 else value.size.coerceIn(1, 7)
            invalidate()
        }

    private var ringCount = 0

    /** Children of the open ring. Empty at depth 0. */
    var ringSlices: List<FanSlice> = emptyList()
        set(value) {
            field = value
            ringCount = value.size
            invalidate()
        }

    /** 0 = top level, 1 = inside a ring. */
    var ringDepth: Int = 0
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    /** The parent slice that opened the ring, kept highlighted at depth 1. */
    var ringAnchor: Int = -1
        set(value) {
            if (field == value) return
            field = value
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
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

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
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mirror = Matrix()
    private val appIconCache = HashMap<String, Bitmap?>()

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
                // Never leave a ring half-open behind a dismissed fan, and never
                // reopen with the last gesture's highlight still lit.
                ringDepth = 0
                ringSlices = emptyList()
                ringAnchor = -1
                clearHover()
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

    /** Drops the highlight without animating, so the child fan never inherits
     *  a parent's previous hover index. */
    fun clearHover() {
        hoverAnimator.cancel()
        hovered = -1
        previousHovered = -1
        hoverProgress = 0f
        invalidate()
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

        val base = style.radiusPx * (0.90f + 0.10f * openProgress)
        val innerBase = base * style.holeRatio
        val alpha = (255 * openProgress).roundToInt().coerceIn(0, 255)
        val depth = if (ringDepth == 1 && ringSlices.isNotEmpty()) 1 else 0

        if (depth == 1) {
            // One layer for the whole parent fan: 35% opacity, not 12 alpha passes.
            canvas.saveLayerAlpha(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                (255 * parentDimAlpha).roundToInt(),
            )
        }

        drawFan(
            canvas = canvas,
            list = slices,
            count = sliceCount,
            hubX = hubX,
            sign = sign,
            cy = cy,
            outerBase = base,
            innerBase = innerBase,
            start = start,
            sweep = total / sliceCount,
            alpha = alpha,
            hoverIndex = if (depth == 1) -1 else hovered,
            anchorIndex = if (depth == 1) ringAnchor else -1,
            iconScale = 1f,
            child = false,
        )

        if (depth == 1) canvas.restore()

        if (depth == 1) {
            drawFan(
                canvas = canvas,
                list = ringSlices,
                count = ringCount,
                hubX = hubX,
                sign = sign,
                cy = cy,
                outerBase = base * childRadiusScale,
                innerBase = innerBase,
                start = start,
                sweep = total / ringCount.coerceAtLeast(1),
                alpha = alpha,
                hoverIndex = hovered,
                anchorIndex = -1,
                iconScale = childIconScale,
                child = true,
            )
        }

        drawHub(canvas, hubX, sign, cy, innerBase, alpha)
    }

    private fun drawFan(
        canvas: Canvas,
        list: List<FanSlice>,
        count: Int,
        hubX: Float,
        sign: Float,
        cy: Float,
        outerBase: Float,
        innerBase: Float,
        start: Float,
        sweep: Float,
        alpha: Int,
        hoverIndex: Int,
        anchorIndex: Int,
        iconScale: Float,
        child: Boolean,
    ) {
        if (count <= 0) return
        val palette = style.palette

        for (index in 0 until count) {
            val growth = growthOf(index, hoverIndex, anchorIndex)
            val outer = outerBase * (1f + 0.055f * growth)
            val inner = innerBase * (1f - 0.05f * growth)
            val gap = gapDeg * (1f - 0.55f * growth)

            PieGeometry.slice(
                path = path,
                cx = hubX,
                cy = cy,
                outer = outer,
                inner = inner,
                startDeg = start + index * sweep + gap,
                endDeg = start + (index + 1) * sweep - gap,
                corner = style.cornerPx,
            )
            if (sign < 0f) path.transform(mirror)

            val chosen = index == hoverIndex || (index == previousHovered && growth > 0.5f) ||
                index == anchorIndex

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

        drawIcons(canvas, list, count, hubX, sign, cy, innerBase, outerBase, start, sweep, alpha, hoverIndex, anchorIndex, iconScale, child)
    }

    private fun drawIcons(
        canvas: Canvas,
        list: List<FanSlice>,
        count: Int,
        hubX: Float,
        sign: Float,
        cy: Float,
        innerBase: Float,
        outerBase: Float,
        start: Float,
        sweep: Float,
        alpha: Int,
        hoverIndex: Int,
        anchorIndex: Int,
        iconScale: Float,
        child: Boolean,
    ) {
        if (list.isEmpty()) return

        val palette = style.palette
        val midRadius = (innerBase + outerBase) / 2f

        for (index in list.indices) {
            val slice = list[index]
            val growth = growthOf(index, hoverIndex, anchorIndex)
            val angle = Math.toRadians((start + (index + 0.5f) * sweep).toDouble())
            val x = hubX + sign * midRadius * cos(angle).toFloat()
            val y = cy + midRadius * sin(angle).toFloat()
            val size = style.iconPx * iconScale * (1f + 0.10f * growth)

            val packageName = slice.appPackage
            if (packageName != null) {
                drawAppIcon(canvas, packageName, x, y, size, alpha, palette.iconIdle)
            } else {
                val glyph = AppIcons.glyph(slice.icon) ?: continue
                iconPaint.textSize = size
                iconPaint.color = blend(palette.iconIdle, palette.iconSelected, growth)
                iconPaint.alpha = alpha
                canvas.drawText(glyph, x, y + size * 0.36f, iconPaint)
            }

            if (!child && slice.isRing) {
                dot.color = withAlpha(palette.iconIdle, (alpha * 0.72f).toInt())
                canvas.drawCircle(x, y + size * 0.56f, dp(ringDotRadiusDp), dot)
            }
        }
    }

    private fun drawAppIcon(
        canvas: Canvas,
        packageName: String,
        x: Float,
        y: Float,
        size: Float,
        alpha: Int,
        fallback: Int,
    ) {
        val bitmap = loadAppIcon(packageName)
        if (bitmap == null) {
            val glyph = AppIcons.glyph("apps") ?: return
            iconPaint.textSize = size
            iconPaint.color = fallback
            iconPaint.alpha = alpha
            canvas.drawText(glyph, x, y + size * 0.36f, iconPaint)
            return
        }

        bitmapPaint.alpha = alpha
        val half = size * 0.54f
        canvas.drawBitmap(
            bitmap,
            null,
            RectF(x - half, y - half, x + half, y + half),
            bitmapPaint,
        )
    }

    private fun loadAppIcon(packageName: String): Bitmap? {
        if (appIconCache.containsKey(packageName)) return appIconCache[packageName]
        val bitmap = runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val size = (style.iconPx * 2f).toInt().coerceIn(64, 192)
            val target = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(target)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            target
        }.getOrNull()
        appIconCache[packageName] = bitmap
        return bitmap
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

        // At depth 1 the hub is the way back, so it says so instead of showing
        // a clock that cannot be read mid-gesture.
        if (ringDepth == 1 && ringSlices.isNotEmpty()) {
            val glyph = AppIcons.glyph("arrow_back") ?: return
            val size = style.iconPx * 0.74f
            iconPaint.textSize = size
            iconPaint.color = palette.iconIdle
            iconPaint.alpha = alpha
            canvas.drawText(glyph, hubX - sign * innerBase * 0.46f, cy + size * 0.36f, iconPaint)
            return
        }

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

    private fun growthOf(index: Int, hoverIndex: Int, anchorIndex: Int): Float = when {
        anchorIndex >= 0 && index == anchorIndex -> 1f
        index == hoverIndex -> hoverProgress
        index == previousHovered -> 1f - hoverProgress
        else -> 0f
    }

    /* -----------------------------------------------------------------------------------------
     * Hit testing and content
     * --------------------------------------------------------------------------------------- */

    private fun innerRadius(): Float = style.radiusPx * style.holeRatio

    private fun childOuterRadius(): Float = style.radiusPx * childRadiusScale

    /** The hub is the back control at depth 1 and inert at depth 0. */
    fun inHub(dx: Float, dy: Float): Boolean =
        kotlin.math.hypot(dx, dy) < innerRadius()

    fun hitTest(dx: Float, dy: Float): Int {
        if (ringDepth == 1 && ringCount > 0) {
            return PieGeometry.angularIndex(
                dx = dx,
                dy = dy,
                inner = innerRadius(),
                outer = childOuterRadius(),
                startDeg = fanStart,
                sweepDeg = style.sweepDeg,
                count = ringCount,
            )
        }

        return PieGeometry.angularIndex(
            dx = dx,
            dy = dy,
            inner = innerRadius(),
            outer = style.radiusPx,
            startDeg = fanStart,
            sweepDeg = style.sweepDeg,
            count = sliceCount,
        )
    }

    /**
     * Index to act on at release.
     *
     * At depth 1 only children count; the parent band is dimmed and inert, and
     * its inner radius is the boundary. A flick past the whole fan still lands
     * by direction, so overshooting remains usable.
     */
    fun selectIndex(dx: Float, dy: Float): Int {
        val strict = hitTest(dx, dy)
        if (strict >= 0) return strict

        val distance = kotlin.math.hypot(dx, dy)
        if (ringDepth == 1 && ringCount > 0) {
            if (distance <= style.radiusPx * 1.06f) return -1
            return PieGeometry.angularIndexByAngle(
                dx, dy, fanStart, style.sweepDeg, ringCount,
            )
        }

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
