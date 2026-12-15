package dev.seeker.overlay

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

/** Pure-JVM checks for the hit testing; no Android framework needed. */
class PieGeometryTest {

    private fun point(angleDeg: Float, radius: Float): Pair<Float, Float> {
        val rad = Math.toRadians(angleDeg.toDouble())
        return (radius * cos(rad)).toFloat() to (radius * sin(rad)).toFloat()
    }

    @Test
    fun rightEdgeFanSplitsIntoEqualSlices() {
        val expected = mapOf(108f to 0, 144f to 1, 180f to 2, 216f to 3, 252f to 4)
        for ((angle, index) in expected) {
            val (dx, dy) = point(angle, 300f)
            assertEquals(
                "angle $angle",
                index,
                PieGeometry.angularIndex(dx, dy, 150f, 500f, 90f, 180f, 5),
            )
        }
    }

    @Test
    fun anglesOutsideTheFanMiss() {
        val (ax, ay) = point(80f, 300f)
        assertEquals(-1, PieGeometry.angularIndexByAngle(ax, ay, 90f, 180f, 5))
        val (bx, by) = point(280f, 300f)
        assertEquals(-1, PieGeometry.angularIndexByAngle(bx, by, 90f, 180f, 5))
    }

    @Test
    fun fanEdgesBelongToFirstAndLastSlice() {
        val (ax, ay) = point(90f, 300f)
        assertEquals(0, PieGeometry.angularIndexByAngle(ax, ay, 90f, 180f, 5))
        val (bx, by) = point(270f, 300f)
        assertEquals(4, PieGeometry.angularIndexByAngle(bx, by, 90f, 180f, 5))
    }

    @Test
    fun distanceOutsideTheRingMissesEvenInsideTheFan() {
        val (hx, hy) = point(180f, 50f)
        assertEquals(-1, PieGeometry.angularIndex(hx, hy, 150f, 500f, 90f, 180f, 5))
        val (ox, oy) = point(180f, 560f)
        assertEquals(-1, PieGeometry.angularIndex(ox, oy, 150f, 500f, 90f, 180f, 5))
    }

    @Test
    fun distanceWithinToleranceStillHits() {
        val (ix, iy) = point(180f, 145f)
        assertEquals(2, PieGeometry.angularIndex(ix, iy, 150f, 500f, 90f, 180f, 5))
        val (ox, oy) = point(180f, 520f)
        assertEquals(2, PieGeometry.angularIndex(ox, oy, 150f, 500f, 90f, 180f, 5))
    }

    @Test
    fun centredPreviewFanOpensUpward() {
        val (ax, ay) = point(210f, 300f)
        assertEquals(0, PieGeometry.angularIndexByAngle(ax, ay, 180f, 180f, 3))
        val (bx, by) = point(270f, 300f)
        assertEquals(1, PieGeometry.angularIndexByAngle(bx, by, 180f, 180f, 3))
        val (cx, cy) = point(330f, 300f)
        assertEquals(2, PieGeometry.angularIndexByAngle(cx, cy, 180f, 180f, 3))
        val (dx, dy) = point(170f, 300f)
        assertEquals(-1, PieGeometry.angularIndexByAngle(dx, dy, 180f, 180f, 3))
    }
}
