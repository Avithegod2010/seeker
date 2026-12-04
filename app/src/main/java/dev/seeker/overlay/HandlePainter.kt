package dev.seeker.overlay

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import dev.seeker.core.model.HandleColor
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleShape
import dev.seeker.core.model.HandleSide

/**
 * Draws the collapsed handle. One painter for every shape, shared by the overlay
 * and by the shape picker in the app so the chips are not artist's impressions.
 */
object HandlePainter {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rect = RectF()
    private val path = Path()

    fun colorOf(color: HandleColor): Int = when (color) {
        HandleColor.ACCENT -> Color.rgb(0xC9, 0xB6, 0xF7)
        HandleColor.CONTRAST -> Color.WHITE
        HandleColor.MUTED -> Color.rgb(0x8E, 0x7B, 0xBF)
    }

    fun draw(
        canvas: Canvas,
        viewWidth: Int,
        viewHeight: Int,
        config: HandleConfig,
        density: Float,
        colorOverride: Int? = null,
        alphaOverride: Int? = null,
    ) {
        val thickness = config.thicknessDp * density
        val length = minOf(config.lengthDp * density, viewHeight - 8f * density)
        val color = colorOverride ?: colorOf(config.color)
        val alpha = alphaOverride ?: config.alpha
        val inset = 2f * density

        val cx = when (config.side) {
            HandleSide.RIGHT -> viewWidth - thickness / 2f - inset
            HandleSide.LEFT -> thickness / 2f + inset
        }
        val cy = viewHeight / 2f

        fill.shader = null
        fill.alpha = alpha
        fill.color = color

        when (config.shape) {
            HandleShape.PILL -> pill(canvas, cx, cy, thickness, length)
            HandleShape.THREE -> three(canvas, cx, cy, thickness, length)
            HandleShape.BEADS -> beads(canvas, cx, cy, thickness, length)
            HandleShape.GLOW -> glow(canvas, cx, cy, thickness, length, color, alpha)
            HandleShape.DROP -> drop(canvas, cx, cy, thickness, length)
            HandleShape.MOON -> moon(canvas, cx, cy, thickness, length, config.side)
            HandleShape.TAB -> tab(canvas, cx, cy, thickness, length)
            HandleShape.AURORA -> aurora(canvas, cx, cy, thickness, length, color, alpha)
        }
    }

    private fun pill(canvas: Canvas, cx: Float, cy: Float, thickness: Float, length: Float) {
        rect.set(cx - thickness / 2f, cy - length / 2f, cx + thickness / 2f, cy + length / 2f)
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, fill)
    }

    private fun three(canvas: Canvas, cx: Float, cy: Float, thickness: Float, length: Float) {
        val segment = length / 3.9f
        val gap = (length - segment * 3f) / 2f
        repeat(3) { index ->
            val top = cy - length / 2f + index * (segment + gap)
            rect.set(cx - thickness / 2f, top, cx + thickness / 2f, top + segment)
            canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, fill)
        }
    }

    private fun beads(canvas: Canvas, cx: Float, cy: Float, thickness: Float, length: Float) {
        val radius = thickness * 0.85f
        val count = 5
        val step = (length - radius * 2f) / (count - 1)
        repeat(count) { index ->
            val y = cy - length / 2f + radius + index * step
            canvas.drawCircle(cx, y, radius, fill)
        }
    }

    private fun glow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        thickness: Float,
        length: Float,
        color: Int,
        alpha: Int,
    ) {
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                length * 0.42f,
                intArrayOf(withAlpha(color, (alpha * 0.30f).toInt()), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, length * 0.42f, halo)
        fill.shader = null
        fill.alpha = alpha
        fill.color = color
        pill(canvas, cx, cy, thickness, length)
    }

    private fun drop(canvas: Canvas, cx: Float, cy: Float, thickness: Float, length: Float) {
        val half = length / 2f
        path.reset()
        path.moveTo(cx, cy - half)
        path.cubicTo(
            cx + thickness, cy - half + thickness * 1.6f,
            cx + thickness, cy + half - thickness * 2.6f,
            cx, cy + half,
        )
        path.cubicTo(
            cx - thickness, cy + half - thickness * 2.6f,
            cx - thickness, cy - half + thickness * 1.6f,
            cx, cy - half,
        )
        path.close()
        canvas.drawPath(path, fill)
    }

    private fun moon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        thickness: Float,
        length: Float,
        side: HandleSide,
    ) {
        val body = Path().apply {
            addRoundRect(
                cx - thickness / 2f,
                cy - length / 2f,
                cx + thickness / 2f,
                cy + length / 2f,
                thickness / 2f,
                thickness / 2f,
                Path.Direction.CW,
            )
        }
        val shift = if (side == HandleSide.RIGHT) -1f else 1f
        val bite = Path().apply {
            addCircle(cx + shift * thickness * 1.15f, cy, thickness * 0.92f, Path.Direction.CW)
        }
        body.op(bite, Path.Op.DIFFERENCE)
        canvas.drawPath(body, fill)
    }

    private fun tab(canvas: Canvas, cx: Float, cy: Float, thickness: Float, length: Float) {
        pill(canvas, cx, cy, thickness, length)
        rect.set(
            cx - thickness * 1.25f,
            cy - length / 2f - thickness * 0.6f,
            cx + thickness * 1.25f,
            cy - length / 2f + thickness * 2.6f,
        )
        canvas.drawRoundRect(rect, thickness * 1.1f, thickness * 1.1f, fill)
    }

    private fun aurora(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        thickness: Float,
        length: Float,
        color: Int,
        alpha: Int,
    ) {
        fill.shader = LinearGradient(
            cx,
            cy - length / 2f,
            cx,
            cy + length / 2f,
            intArrayOf(withAlpha(color, alpha), withAlpha(color, (alpha * 0.18f).toInt())),
            null,
            Shader.TileMode.CLAMP,
        )
        fill.color = Color.WHITE
        rect.set(cx - thickness / 2f, cy - length / 2f, cx + thickness / 2f, cy + length / 2f)
        canvas.drawRoundRect(rect, thickness / 2f, thickness / 2f, fill)
        fill.shader = null
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
