package dev.seeker.overlay

import android.animation.ValueAnimator
import android.app.AlarmManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadata
import android.os.BatteryManager
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import dev.seeker.core.model.FanSlice
import dev.seeker.core.model.HubContent
import dev.seeker.core.model.HandleSide
import dev.seeker.core.model.PieMotion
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
    /** Shrinks the hub readout for very small previews. */
    private val hubTextScale: Float = 1f,
    /** 0.5 centres the hub; larger pushes the whole fan toward the card's bottom. */
    private val hubBias: Float = 0.5f,
    /** Preview stage: hub at the bottom centre and the fan opening upward. */
    private val centeredStage: Boolean = false,
    /** The overlay clears its own window when closed so no last frame is left
     *  behind. A preview drawn inside a card must not punch through the card. */
    private val clearWhenClosed: Boolean = true,
) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    var style: PieStyle = initialStyle
        set(value) {
            field = value
            invalidate()
        }

    /** Straight down from the edge hub; the fan then covers the visible half-circle. */
    private val fanStart = 90f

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

    /** Short label for the current layer, e.g. "Apps ›" or "All apps 2/5". */
    var layerLabel: String = ""
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    /**
     * Floating pill above the pointed slice. Null follows the hovered slice;
     * a string pins a label (previews show one at rest); blank hides it.
     */
    var labelText: String? = null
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
        val dy = event.y - height * hubBias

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
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.BLACK
    }
    private val bevel = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val bounds = RectF()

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
    private var battery = ""
    private var alarm = ""
    private var nowTitle = ""
    private var nowArtist = ""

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
                layerLabel = ""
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

            openAnimator.duration = openDuration(closing = !value)
            openAnimator.setFloatValues(openProgress, if (value) 1f else 0f)
            openAnimator.start()
        }

    /**
     * Plays the opening animation again without closing first. The Look preview
     * uses it when the theme or motion style changes, so the choice is visible.
     */
    fun replay() {
        openAnimator.cancel()
        openProgress = 0f
        invalidate()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            openProgress = 1f
            invalidate()
            return
        }
        refreshClock()
        openAnimator.interpolator = DecelerateInterpolator(2.2f)
        openAnimator.duration = openDuration(closing = false)
        openAnimator.setFloatValues(0f, 1f)
        openAnimator.start()
    }

    /** The speed control drives the real duration, not a cosmetic number. */
    private fun openDuration(closing: Boolean): Long {
        val base = 210f * style.motionScale
        val scaled = if (closing) base * 0.78f else base
        return scaled.roundToInt().toLong().coerceIn(90L, 520L)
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
            // The overlay must clear so its window never keeps a stale frame.
            // A preview sits over a card and must leave that card visible.
            if (clearWhenClosed) {
                canvas.drawColor(0, android.graphics.PorterDuff.Mode.CLEAR)
            }
            return
        }

        val left = side == HandleSide.LEFT && !centeredStage
        val hubX = when {
            centeredStage -> width / 2f
            left -> 0f
            else -> width - hubInset
        }
        val buildCx = when {
            centeredStage -> hubX
            left -> width.toFloat()
            else -> hubX
        }
        val sign = if (left) -1f else 1f
        val cy = if (centeredStage) height * 0.775f else height * hubBias

        if (left) mirror.setScale(-1f, 1f, width / 2f, 0f)

        val fanTotal = style.sweepDeg
        val spread = 0.86f + 0.14f * openProgress
        val total = fanTotal * spread
        // Sweep starts the arc further round and lets it settle into place.
        val sweepIn = if (style.motion == PieMotion.SWEEP) (1f - openProgress) * 38f else 0f
        val startAngle = if (centeredStage) 180f else fanStart
        val start = startAngle + (fanTotal - total) / 2f + sweepIn

        val base = style.radiusPx * when (style.motion) {
            PieMotion.FAN, PieMotion.SWEEP -> 0.90f + 0.10f * openProgress
            PieMotion.GATHER -> 1f
            PieMotion.RIPPLE, PieMotion.CASCADE, PieMotion.FLIP ->
                0.94f + 0.06f * openProgress
        }
        val innerBase = base * style.holeRatio
        val alpha = (255 * openProgress).roundToInt().coerceIn(0, 255)
        val depth = if (ringDepth == 1 && ringSlices.isNotEmpty()) 1 else 0

        // A soft scrim inside the fan window, so bright apps cannot wash the pie out.
        if (style.dimPercent > 0) {
            val scrimRadius = style.radiusPx * 1.12f
            val core = ((style.dimPercent / 100f) * 190f).toInt().coerceIn(0, 190)
            scrim.shader = RadialGradient(
                hubX,
                cy,
                scrimRadius,
                intArrayOf(Color.argb(core, 0, 0, 0), Color.TRANSPARENT),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(hubX, cy, scrimRadius, scrim)
            scrim.shader = null
        }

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
            pathCx = buildCx,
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
                pathCx = buildCx,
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

        drawPill(
            canvas = canvas,
            hubX = hubX,
            sign = sign,
            cy = cy,
            innerBase = innerBase,
            outerBase = if (depth == 1) base * childRadiusScale else base,
            start = start,
            sweep = total / (if (depth == 1) ringCount.coerceAtLeast(1) else sliceCount),
            depth = depth,
            alpha = alpha,
        )
    }

    /** A light chip above the pointed slice, naming what a lift would run. */
    private fun drawPill(
        canvas: Canvas,
        hubX: Float,
        sign: Float,
        cy: Float,
        innerBase: Float,
        outerBase: Float,
        start: Float,
        sweep: Float,
        depth: Int,
        alpha: Int,
    ) {
        val pinned = labelText
        if (pinned == null && hovered < 0) return
        val index = hovered.coerceAtLeast(0)
        val text = when {
            pinned != null -> pinned
            depth == 1 -> ringSlices.getOrNull(index)?.label
            else -> slices.getOrNull(index)?.label
        }
        if (text.isNullOrBlank() || alpha < 60) return

        pillText.textSize = dp(12.5f)
        val width = pillText.measureText(text) + dp(22f)
        val height = dp(29f)
        val angle = Math.toRadians((start + (index + 0.5f) * sweep).toDouble())
        val radius = (innerBase + outerBase) / 2f
        var x = if (centeredStage) hubX else hubX + sign * radius * cos(angle).toFloat()
        var y = if (centeredStage) {
            cy - outerBase - dp(18f)
        } else {
            cy + radius * sin(angle).toFloat() - dp(36f)
        }
        val viewW = this.width.toFloat()
        val viewH = this.height.toFloat()
        x = x.coerceIn(width / 2f + dp(4f), (viewW - width / 2f - dp(4f)).coerceAtLeast(width / 2f))
        y = y.coerceIn(height / 2f + dp(4f), (viewH - height / 2f - dp(4f)).coerceAtLeast(height / 2f))

        pill.color = Color.rgb(0xF3, 0xF0, 0xF8)
        pill.alpha = alpha
        canvas.drawRoundRect(
            x - width / 2f,
            y - height / 2f,
            x + width / 2f,
            y + height / 2f,
            height / 2f,
            height / 2f,
            pill,
        )
        pillText.color = Color.rgb(0x21, 0x1C, 0x2B)
        pillText.alpha = alpha
        canvas.drawText(text, x, y + dp(4.5f), pillText)
    }

    private fun drawFan(
        canvas: Canvas,
        list: List<FanSlice>,
        count: Int,
        pathCx: Float,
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
        val midRadius = (innerBase + outerBase) / 2f

        for (index in 0 until count) {
            // Every style is a different way for one slice to arrive. The global
            // arc still breathes; this is the per-slice part.
            val appear = sliceAppear(index, count)
            if (appear <= 0.002f) continue

            val growth = growthOf(index, hoverIndex, anchorIndex)
            val sliceAlpha = (alpha * appear).roundToInt().coerceIn(0, 255)
            val angle = Math.toRadians((start + (index + 0.5f) * sweep).toDouble())

            val outer = outerBase * (1f + 0.055f * growth)
            val inner = innerBase * (1f - 0.05f * growth)
            val gap = style.gapDeg * (1f - 0.55f * growth)

            PieGeometry.slice(
                path = path,
                cx = pathCx,
                cy = cy,
                outer = outer,
                inner = inner,
                startDeg = start + index * sweep + gap,
                endDeg = start + (index + 1) * sweep - gap,
                corner = style.cornerPx,
            )
            if (sign < 0f) path.transform(mirror)

            val settle = when (style.motion) {
                PieMotion.GATHER -> dp(22f) * (1f - appear)
                PieMotion.RIPPLE -> dp(7f) * (1f - appear)
                else -> 0f
            }

            canvas.save()
            if (settle > 0.01f) {
                canvas.translate(
                    cos(angle).toFloat() * settle * sign,
                    sin(angle).toFloat() * settle,
                )
            }
            if (style.motion == PieMotion.FLIP) {
                canvas.scale(1f, flipScale(appear), hubX, cy)
            }

            val chosen = index == hoverIndex || (index == previousHovered && growth > 0.5f) ||
                index == anchorIndex
            val baseColor = if (index % 2 == 1) palette.sliceAlt else palette.slice

            if (style.shadowPercent > 0) {
                val soft = 40f + style.shadowSoftness * 0.56f
                shadow.alpha = (sliceAlpha / 255f * (style.shadowPercent / 100f) * soft)
                    .toInt().coerceIn(0, 96)
                val drop = dp(1.5f + style.shadowPercent * 0.03f + style.depthPercent * 0.12f)
                canvas.save()
                canvas.translate(0f, drop)
                canvas.drawPath(path, shadow)
                canvas.restore()
            }

            if (style.glass) {
                // Frost drives the glass surface: clear at 0, dense at 100.
                // 40 is the design default, so the theme looks unchanged there.
                val frost = (style.frostPercent / 100f).coerceIn(0f, 1f)
                val whiten = ((style.frostPercent - 40) / 60f).coerceIn(0f, 1f)
                fill.color = if (chosen) {
                    palette.selected
                } else {
                    blend(baseColor, android.graphics.Color.WHITE, whiten * 0.35f)
                }
                val glassAlpha = if (chosen) 0.70f + 0.30f * frost else 0.14f + 0.35f * frost
                fill.alpha = (sliceAlpha * glassAlpha).roundToInt()
                canvas.drawPath(path, fill)
            } else {
                fill.color = blend(baseColor, palette.selected, growth)
                fill.alpha = sliceAlpha
                canvas.drawPath(path, fill)
            }

            if (style.bevel) {
                path.computeBounds(bounds, true)
                bevel.shader = LinearGradient(
                    bounds.left,
                    bounds.top,
                    bounds.left,
                    bounds.bottom,
                    intArrayOf(0x2EFFFFFF, 0x00FFFFFF, 0x24000000),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.save()
                canvas.clipPath(path)
                canvas.drawRect(bounds, bevel)
                canvas.restore()
                bevel.shader = null
            }

            if (style.outlinePx > 0f) {
                rim.color = withAlpha(
                    palette.rim,
                    (sliceAlpha * (if (chosen) 0.85f else if (style.glass) 0.45f else 0.22f))
                        .toInt(),
                )
                rim.strokeWidth = style.outlinePx
                canvas.drawPath(path, rim)
            }

            // The icon lives inside the same transform, so it flips and settles
            // with its slice instead of hovering over it.
            val iconX = hubX + sign * midRadius * cos(angle).toFloat()
            val iconY = cy + midRadius * sin(angle).toFloat()
            val size = style.iconPx * iconScale * (1f + 0.10f * growth)
            val idleColor = if (index % 2 == 1) palette.iconIdleAlt else palette.iconIdle
            val slice = list.getOrNull(index)

            if (slice != null) {
                if (slice.appPackage != null) {
                    drawAppIcon(canvas, slice.appPackage, iconX, iconY, size, sliceAlpha, idleColor)
                } else {
                    val glyph = AppIcons.glyph(slice.icon)
                    if (glyph != null) {
                        iconPaint.textSize = size
                        iconPaint.color = blend(idleColor, palette.iconSelected, growth)
                        iconPaint.alpha = sliceAlpha
                        canvas.drawText(glyph, iconX, iconY + size * 0.36f, iconPaint)
                    }
                }

                if (!child && slice.isRing) {
                    dot.color = withAlpha(idleColor, (sliceAlpha * 0.72f).toInt())
                    canvas.drawCircle(iconX, iconY + size * 0.56f, dp(ringDotRadiusDp), dot)
                }
            }

            canvas.restore()
        }
    }

    /**
     * 0..1 for one slice's entrance.
     *
     * FAN, GATHER and SWEEP move every slice together. RIPPLE starts at the
     * middle and spreads out. CASCADE runs left to right, and FLIP deals each
     * slice up in turn.
     */
    private fun sliceAppear(index: Int, count: Int): Float {
        val p = openProgress
        if (p <= 0f) return 0f
        if (p >= 1f) return 1f
        val n = count.coerceAtLeast(1)

        val delay = when (style.motion) {
            PieMotion.FAN, PieMotion.GATHER, PieMotion.SWEEP -> 0f
            PieMotion.RIPPLE -> {
                val middle = (n - 1) / 2f
                val span = middle.coerceAtLeast(0.5f)
                (kotlin.math.abs(index - middle) / span) * 0.42f
            }
            PieMotion.CASCADE -> (index.toFloat() / n) * 0.50f
            PieMotion.FLIP -> (index.toFloat() / n) * 0.38f
        }
        if (delay <= 0f) return p
        return ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
    }

    /** A card turning face up: a brief squash, a small overshoot, then flat. */
    private fun flipScale(appear: Float): Float {
        if (appear >= 1f) return 1f
        val e = 1f - (1f - appear) * (1f - appear) * (1f - appear)
        val overshoot = 1f + 0.05f * sin(Math.PI.toFloat() * e)
        return (0.05f + 0.95f * e) * overshoot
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
            val labelX = hubX - sign * innerBase * 0.46f
            iconPaint.textSize = size
            iconPaint.color = palette.hubText
            iconPaint.alpha = alpha
            canvas.drawText(glyph, labelX, cy - dp(6f), iconPaint)

            if (layerLabel.isNotBlank()) {
                datePaint.color = palette.hubTextMuted
                datePaint.textSize = dp(9.5f) * hubTextScale
                datePaint.alpha = (alpha * 0.85f).roundToInt()
                val label = fit(layerLabel, datePaint, innerBase * 1.02f)
                canvas.drawText(label, labelX, cy + dp(11f) * hubTextScale, datePaint)
            }
            return
        }

        if (style.centre == HubContent.NONE) {
            drawDot(canvas, hubX, cy, alpha, palette)
            return
        }

        // The hub sits on the screen edge, so the readout goes in the visible half
        // rather than on a half-clipped circle.
        val textX = if (centeredStage) hubX else hubX - sign * innerBase * 0.46f
        val textAlpha = (alpha * ((openProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)).roundToInt()

        timePaint.color = palette.hubText
        datePaint.color = palette.hubTextMuted
        timePaint.textSize = dp(19f) * hubTextScale
        datePaint.textSize = dp(10.5f) * hubTextScale
        timePaint.alpha = textAlpha
        datePaint.alpha = (textAlpha * 0.75f).roundToInt()

        when (style.centre) {
            HubContent.CLOCK -> {
                canvas.drawText(clock, textX, cy + dp(2f) * hubTextScale, timePaint)
                canvas.drawText(date, textX, cy + dp(17f) * hubTextScale, datePaint)
            }
            HubContent.DATE -> {
                datePaint.textSize = dp(14f) * hubTextScale
                canvas.drawText(date, textX, cy + dp(4f) * hubTextScale, datePaint)
                datePaint.textSize = dp(10.5f) * hubTextScale
            }
            HubContent.BATTERY -> {
                timePaint.textSize = dp(18f) * hubTextScale
                canvas.drawText(battery.ifBlank { "—" }, textX, cy + dp(2f) * hubTextScale, timePaint)
                canvas.drawText("Battery", textX, cy + dp(17f) * hubTextScale, datePaint)
            }
            HubContent.ALARM -> {
                timePaint.textSize = dp(17f) * hubTextScale
                canvas.drawText(alarm.ifBlank { "None" }, textX, cy + dp(2f) * hubTextScale, timePaint)
                canvas.drawText("Alarm", textX, cy + dp(17f) * hubTextScale, datePaint)
            }
            HubContent.NOW_PLAYING -> {
                timePaint.textSize = dp(12.5f) * hubTextScale
                datePaint.textSize = dp(9.5f) * hubTextScale
                val maxWidth = innerBase * 1.02f
                val title = fit(nowTitle.ifBlank { "No media" }, timePaint, maxWidth)
                val sub = if (nowTitle.isBlank()) "—" else nowArtist.ifBlank { "Playing" }
                canvas.drawText(title, textX, cy - dp(1f) * hubTextScale, timePaint)
                canvas.drawText(fit(sub, datePaint, maxWidth), textX, cy + dp(12f) * hubTextScale, datePaint)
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

    /**
     * The lowest slice the finger can actually reach. The fan starts at 62° but
     * the handle is on a screen edge, so angles under 90° fall off screen. A
     * seven-slice page would otherwise have an unreachable first child.
     */
    fun firstVisibleIndex(count: Int): Int {
        val per = style.sweepDeg / count.coerceAtLeast(1)
        return ((90f - fanStart) / per).toInt().coerceIn(0, count - 1)
    }

    /**
     * True when the finger has slid past the far end of the child band. That is
     * the "keep scrolling at the end" gesture that reveals the extras layer.
     */
    fun pushedPastChildEnd(dx: Float, dy: Float): Boolean {
        if (ringCount <= 0) return false
        val distance = kotlin.math.hypot(dx, dy)
        if (distance < childOuterRadius() * 1.06f) return false
        var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (angle < 0f) angle += 360f
        return angle >= fanStart + style.sweepDeg - 16f
    }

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

        battery = runCatching {
            val manager = context.getSystemService(BatteryManager::class.java)
            val percent = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (percent in 0..100) "$percent%" else "—"
        }.getOrDefault("—")

        alarm = runCatching {
            val manager = context.getSystemService(AlarmManager::class.java)
            val next = manager?.nextAlarmClock?.triggerTime
            if (next != null) {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(next))
            } else {
                "None"
            }
        }.getOrDefault("None")

        runCatching {
            val controller = MediaSessions(context).active()
            nowTitle = controller?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            nowArtist = controller?.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: controller?.metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        }
    }

    /** Shortens a hub line to the visible half of the hub. */
    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 0) {
            val candidate = text.substring(0, end).trimEnd() + "…"
            if (paint.measureText(candidate) <= maxWidth) return candidate
            end--
        }
        return "…"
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
