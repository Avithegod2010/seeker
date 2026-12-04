package dev.seeker.core.model

enum class HandleSide { LEFT, RIGHT }

enum class HandleShape {
    PILL,
    THREE,
    BEADS,
    GLOW,
    DROP,
    MOON,
    TAB,
    AURORA,
}

enum class HandleColor { ACCENT, CONTRAST, MUTED }

/**
 * Everything about the collapsed handle. Applied live: the overlay reads this
 * flow, so a slider on the Handle screen moves the real strip immediately.
 */
data class HandleConfig(
    val side: HandleSide = HandleSide.RIGHT,
    val lengthDp: Int = 220,
    val thicknessDp: Int = 4,
    val heightPercent: Int = 59,
    val shape: HandleShape = HandleShape.PILL,
    val color: HandleColor = HandleColor.ACCENT,
    val visibilityPercent: Int = 70,
) {
    /** Touch zone: wider than the drawn pill so it is easy to catch. */
    val touchWidthDp: Int get() = maxOf(14, thicknessDp + 10)

    val alpha: Int get() = (visibilityPercent.coerceIn(10, 100) * 255 / 100)

    companion object {
        val LENGTH_RANGE = 120..340
        val THICKNESS_RANGE = 2..12
        val HEIGHT_RANGE = 25..90
        val VISIBILITY_RANGE = 10..100
    }
}
