package dev.seeker.overlay

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Annular-sector geometry for one slice, with rounded corners.
 *
 * A true tangent fillet needs four exact constructions that fight each other as
 * the slice narrows. A quadratic whose control point sits on the sharp corner is
 * visually indistinguishable at 20 dp, stays continuous while the slice is
 * animated, and cannot produce self-intersections.
 *
 * Angles are degrees, 0 at three o'clock, increasing clockwise, matching
 * [android.graphics.Canvas.drawArc].
 */
object PieGeometry {

    private val outerRect = RectF()
    private val innerRect = RectF()

    fun slice(
        path: Path,
        cx: Float,
        cy: Float,
        outer: Float,
        inner: Float,
        startDeg: Float,
        endDeg: Float,
        corner: Float,
    ) {
        path.rewind()

        val sweep = endDeg - startDeg
        if (sweep < 0.5f || outer <= inner + 1f) return

        val halfSweep = sweep / 2f - 0.25f
        val halfArcOuter = Math.toRadians(halfSweep.toDouble()).toFloat() * outer
        val halfArcInner = Math.toRadians(halfSweep.toDouble()).toFloat() * inner
        val r = corner
            .coerceAtMost((outer - inner) * 0.42f)
            .coerceAtMost(halfArcOuter * 0.9f)
            .coerceAtMost(halfArcInner * 0.9f)
            .coerceAtLeast(0f)

        val dOut = Math.toDegrees((r / outer).toDouble()).toFloat()
        val dIn = Math.toDegrees((r / inner).toDouble()).toFloat()

        val a0 = startDeg
        val a1 = endDeg

        outerRect.set(cx - outer, cy - outer, cx + outer, cy + outer)
        innerRect.set(cx - inner, cy - inner, cx + inner, cy + inner)

        // Outer arc, then the fillet down to the radial edge at the end angle.
        val ox0 = x(cx, outer, a0 + dOut)
        val oy0 = y(cy, outer, a0 + dOut)
        path.moveTo(ox0, oy0)
        path.arcTo(outerRect, a0 + dOut, sweep - 2f * dOut, false)
        quadToAngle(path, cx, cy, outer, a1, outer - r, a1)

        // Radial edge inward.
        val ex = x(cx, outer - r, a1)
        val ey = y(cy, outer - r, a1)
        path.lineTo(ex, ey)
        val ix = x(cx, inner + r, a1)
        val iy = y(cy, inner + r, a1)
        path.lineTo(ix, iy)

        // Inner fillet, then the inner arc back.
        quadToAngle(path, cx, cy, inner, a1, inner, a1 - dIn)
        path.arcTo(innerRect, a1 - dIn, -(sweep - 2f * dIn), false)

        // Inner fillet at the start angle.
        quadToAngle(path, cx, cy, inner, a0, inner + r, a0)

        // Radial edge outward, then the outer fillet closing the shape.
        val sx = x(cx, inner + r, a0)
        val sy = y(cy, inner + r, a0)
        path.lineTo(sx, sy)
        val tx = x(cx, outer - r, a0)
        val ty = y(cy, outer - r, a0)
        path.lineTo(tx, ty)
        quadToAngle(path, cx, cy, outer, a0, outer, a0 + dOut)

        path.close()
    }

    /** Slice under a point, or -1 when outside the ring or the fan. */
    fun angularIndex(
        dx: Float,
        dy: Float,
        inner: Float,
        outer: Float,
        startDeg: Float,
        sweepDeg: Float,
        count: Int,
    ): Int {
        val distance = kotlin.math.hypot(dx, dy)
        if (distance < inner * 0.94f || distance > outer * 1.06f) return -1
        return angularIndexByAngle(dx, dy, startDeg, sweepDeg, count)
    }

    /** Direction only, so a flick that overshoots the ring still lands on a slice. */
    fun angularIndexByAngle(
        dx: Float,
        dy: Float,
        startDeg: Float,
        sweepDeg: Float,
        count: Int,
    ): Int {
        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (angle < 0f) angle += 360f
        if (angle < startDeg || angle > startDeg + sweepDeg) return -1

        val per = sweepDeg / count
        return ((angle - startDeg) / per).toInt().coerceIn(0, count - 1)
    }

    private fun x(cx: Float, radius: Float, deg: Float): Float {
        val rad = Math.toRadians(deg.toDouble())
        return cx + radius * cos(rad).toFloat()
    }

    private fun y(cy: Float, radius: Float, deg: Float): Float {
        val rad = Math.toRadians(deg.toDouble())
        return cy + radius * sin(rad).toFloat()
    }

    /** Quadratic from the current point to (endR, endDeg), bowed towards the sharp corner. */
    private fun quadToAngle(
        path: Path,
        cx: Float,
        cy: Float,
        controlR: Float,
        controlDeg: Float,
        endR: Float,
        endDeg: Float,
    ) {
        path.quadTo(
            x(cx, controlR, controlDeg),
            y(cy, controlR, controlDeg),
            x(cx, endR, endDeg),
            y(cy, endR, endDeg),
        )
    }
}
