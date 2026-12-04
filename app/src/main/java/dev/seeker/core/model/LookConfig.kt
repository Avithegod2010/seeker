package dev.seeker.core.model

enum class PieTheme { EXPRESSIVE, GLASS }

enum class PieTint { LILAC, MONO, OCEAN, SUNSET }

enum class HubContent { CLOCK, DATE, NONE }

data class PiePalette(
    val slice: Int,
    val selected: Int,
    val hub: Int,
    val iconIdle: Int,
    val iconSelected: Int,
    val rim: Int,
)

/** Everything the Look screen controls. */
data class LookConfig(
    val theme: PieTheme = PieTheme.EXPRESSIVE,
    val tint: PieTint = PieTint.LILAC,
    val holePercent: Int = 41,
    val cornerDp: Int = 20,
    val iconDp: Int = 30,
    val motionPercent: Int = 100,
    val radiusDp: Int = 169,
    val fillEdge: Boolean = true,
    val centre: HubContent = HubContent.CLOCK,
    val sound: Boolean = false,
) {
    companion object {
        val HOLE_RANGE = 20..60
        val CORNER_RANGE = 4..34
        val ICON_RANGE = 20..40
        val MOTION_RANGE = 40..160
        val RADIUS_RANGE = 120..210
    }
}

/** Pixel form, derived once so the renderer never does config maths per frame. */
data class PieStyle(
    val radiusPx: Float,
    val holeRatio: Float,
    val cornerPx: Float,
    val iconPx: Float,
    val motionScale: Float,
    val sweepDeg: Float,
    val glass: Boolean,
    val palette: PiePalette,
    val centre: HubContent,
)

/** Shared conversion, so the overlay and every preview derive the same pixels. */
fun LookConfig.toStyle(radiusPx: Float, density: Float): PieStyle = PieStyle(
    radiusPx = radiusPx,
    holeRatio = holePercent / 100f,
    cornerPx = cornerDp * density,
    iconPx = iconDp * density,
    motionScale = 100f / motionPercent.coerceAtLeast(1),
    sweepDeg = if (fillEdge) 236f else 164f,
    glass = theme == PieTheme.GLASS,
    palette = paletteFor(tint),
    centre = centre,
)

fun paletteFor(tint: PieTint): PiePalette = when (tint) {    PieTint.LILAC -> PiePalette(
        slice = 0x26232E,
        selected = 0xC9B6F7,
        hub = 0x11101A,
        iconIdle = 0xCFC8DC,
        iconSelected = 0x241F2F,
        rim = 0xFFFFFF,
    )
    PieTint.MONO -> PiePalette(
        slice = 0x2A2A2E,
        selected = 0xF1F1F4,
        hub = 0x0C0C0E,
        iconIdle = 0xD8D8DE,
        iconSelected = 0x111114,
        rim = 0xFFFFFF,
    )
    PieTint.OCEAN -> PiePalette(
        slice = 0x1E2A33,
        selected = 0x8FD3F4,
        hub = 0x0B1216,
        iconIdle = 0xC7D8E2,
        iconSelected = 0x0B1216,
        rim = 0xBEE7FF,
    )
    PieTint.SUNSET -> PiePalette(
        slice = 0x33241F,
        selected = 0xF4A88F,
        hub = 0x150D0A,
        iconIdle = 0xE6D2C8,
        iconSelected = 0x2A1510,
        rim = 0xFFD9C9,
    )
}
