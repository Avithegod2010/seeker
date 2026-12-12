package dev.seeker.core.model

import android.graphics.Color

enum class PieTheme {
    EXPRESSIVE,
    GLASS,
    RETRO,
    MONOLITH,
    NOIR,
    DOT,
    MIDNIGHT,
    EMBER,
}

enum class PieTint { LILAC, MONO, OCEAN, SUNSET, VIOLET, CUSTOM }

enum class PieMotion { FAN, RIPPLE, CASCADE, FLIP, GATHER, SWEEP }

/** The six soft cues a pick can make. Synthesised on device; no audio is bundled. */
enum class SoundStyle { TILE, PEBBLE, GLASS, KEYS, NOIR, WOOD }

enum class HubContent { CLOCK, DATE, BATTERY, ALARM, NOW_PLAYING, NONE }

data class PiePalette(
    val slice: Int,
    val selected: Int,
    val hub: Int,
    val iconIdle: Int,
    val iconSelected: Int,
    val rim: Int,
    /** Odd slices, so a theme can alternate two surfaces like Retro does. */
    val sliceAlt: Int = slice,
    val iconIdleAlt: Int = iconIdle,
    val iconSelectedAlt: Int = iconSelected,
    /** Text on the hub, so light themes are readable. */
    val hubText: Int = 0xFFF2EFF7.toInt(),
    val hubTextMuted: Int = 0xB0F2EFF7.toInt(),
)

/** Everything the Look screen controls. */
data class LookConfig(
    val theme: PieTheme = PieTheme.EXPRESSIVE,
    val tint: PieTint = PieTint.LILAC,
    /** ARGB used when [tint] is CUSTOM; null means no custom colour chosen yet. */
    val customAccent: Int? = null,
    val holePercent: Int = 41,
    val cornerDp: Int = 20,
    val iconDp: Int = 30,
    val motionPercent: Int = 100,
    val radiusDp: Int = 169,
    val fillEdge: Boolean = true,
    val centre: HubContent = HubContent.CLOCK,
    val sound: Boolean = false,
    val soundStyle: SoundStyle = SoundStyle.PEBBLE,
    val shadowPercent: Int = 28,
    val bevel: Boolean = false,
    val dimPercent: Int = 0,
    val motionPreset: PieMotion = PieMotion.FAN,
    /** Space between slices, in dp, like the reference's Slice gap. */
    val sliceGapDp: Int = 2,
    /** Hairline around each slice, in dp. Zero hides it. */
    val outlineDp: Int = 1,
    /** Softer shadows spread further and stay lighter. */
    val shadowSoftness: Int = 50,
    /** How frosted the glass surfaces are, 0..100. */
    val frostPercent: Int = 40,
    /** How far the shadow sits below the slice. */
    val depthPercent: Int = 30,
) {
    companion object {
        val HOLE_RANGE = 0..70
        val CORNER_RANGE = 0..24
        val ICON_RANGE = 18..40
        val MOTION_RANGE = 50..205
        val RADIUS_RANGE = 100..240
        val SHADOW_RANGE = 0..100
        val DIM_RANGE = 0..70
        val GAP_RANGE = 0..12
        val OUTLINE_RANGE = 0..4
        val SOFTNESS_RANGE = 0..100
        val DEPTH_RANGE = 0..100
        val FROST_RANGE = 0..100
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
    val shadowPercent: Int = 0,
    val bevel: Boolean = false,
    val dimPercent: Int = 0,
    val motion: PieMotion = PieMotion.FAN,
    val gapDeg: Float = 1.1f,
    val outlinePx: Float = 0f,
    val shadowSoftness: Int = 50,
    val depthPercent: Int = 30,
    val frostPercent: Int = 40,
)

/** Shared conversion, so the overlay and every preview derive the same pixels. */
fun LookConfig.toStyle(radiusPx: Float, density: Float): PieStyle = PieStyle(
    radiusPx = radiusPx,
    holeRatio = holePercent / 100f,
    cornerPx = cornerDp * density,
    iconPx = iconDp * density,
    motionScale = 100f / motionPercent.coerceAtLeast(1),
    sweepDeg = if (fillEdge) 180f else 150f,
    glass = theme == PieTheme.GLASS,
    palette = paletteFor(theme, tint, customAccent),
    centre = centre,
    shadowPercent = shadowPercent,
    bevel = bevel,
    dimPercent = dimPercent,
    motion = motionPreset,
    gapDeg = (sliceGapDp * 0.22f).coerceIn(0f, 4.5f),
    outlinePx = outlineDp * density,
    shadowSoftness = shadowSoftness,
    depthPercent = depthPercent,
    frostPercent = frostPercent,
)

/* ---------------------------------------------------------------------------------------------
 * Theme presets
 * ------------------------------------------------------------------------------------------- */

data class ThemePreset(
    val label: String,
    val mode: String,
    val defaultTint: PieTint,
    val holePercent: Int,
    val cornerDp: Int,
    val iconDp: Int,
    val motionPercent: Int,
    val motion: PieMotion,
    val shadowPercent: Int,
    val bevel: Boolean,
    val dimPercent: Int,
    /** Two colours for the card preview background, light at the top-left. */
    val previewStart: Int,
    val previewEnd: Int,
)

fun PieTheme.preset(): ThemePreset = when (this) {
    PieTheme.EXPRESSIVE -> ThemePreset(
        label = "Expressive",
        mode = "Dark",
        defaultTint = PieTint.LILAC,
        holePercent = 41,
        cornerDp = 20,
        iconDp = 30,
        motionPercent = 100,
        motion = PieMotion.FAN,
        shadowPercent = 28,
        bevel = false,
        dimPercent = 0,
        previewStart = 0xFF17131F.toInt(),
        previewEnd = 0xFF2A2138.toInt(),
    )

    PieTheme.GLASS -> ThemePreset(
        label = "Glass",
        mode = "Dark",
        defaultTint = PieTint.LILAC,
        holePercent = 41,
        cornerDp = 22,
        iconDp = 30,
        motionPercent = 100,
        motion = PieMotion.FAN,
        shadowPercent = 0,
        bevel = false,
        dimPercent = 22,
        previewStart = 0xFF10171E.toInt(),
        previewEnd = 0xFF223040.toInt(),
    )

    PieTheme.RETRO -> ThemePreset(
        label = "Retro",
        mode = "Light",
        defaultTint = PieTint.SUNSET,
        holePercent = 34,
        cornerDp = 18,
        iconDp = 28,
        motionPercent = 100,
        motion = PieMotion.FAN,
        shadowPercent = 24,
        bevel = true,
        dimPercent = 0,
        previewStart = 0xFFF2E4CC.toInt(),
        previewEnd = 0xFFE3CEAC.toInt(),
    )

    PieTheme.MONOLITH -> ThemePreset(
        label = "Monolith",
        mode = "Dark",
        defaultTint = PieTint.VIOLET,
        holePercent = 37,
        cornerDp = 26,
        iconDp = 32,
        motionPercent = 90,
        motion = PieMotion.GATHER,
        shadowPercent = 40,
        bevel = true,
        dimPercent = 12,
        previewStart = 0xFFF1F1F3.toInt(),
        previewEnd = 0xFFD8D8DE.toInt(),
    )

    PieTheme.NOIR -> ThemePreset(
        label = "Noir",
        mode = "Dark",
        defaultTint = PieTint.MONO,
        holePercent = 41,
        cornerDp = 20,
        iconDp = 30,
        motionPercent = 100,
        motion = PieMotion.FAN,
        shadowPercent = 24,
        bevel = false,
        dimPercent = 8,
        previewStart = 0xFF0B0B0D.toInt(),
        previewEnd = 0xFF2A2A2E.toInt(),
    )

    PieTheme.DOT -> ThemePreset(
        label = "Dot",
        mode = "Dark",
        defaultTint = PieTint.SUNSET,
        holePercent = 40,
        cornerDp = 22,
        iconDp = 30,
        motionPercent = 100,
        motion = PieMotion.FAN,
        shadowPercent = 30,
        bevel = true,
        dimPercent = 10,
        previewStart = 0xFF0B0B0D.toInt(),
        previewEnd = 0xFF3A0C0C.toInt(),
    )

    PieTheme.MIDNIGHT -> ThemePreset(
        label = "Midnight",
        mode = "Dark",
        defaultTint = PieTint.OCEAN,
        holePercent = 44,
        cornerDp = 22,
        iconDp = 28,
        motionPercent = 110,
        motion = PieMotion.FAN,
        shadowPercent = 34,
        bevel = true,
        dimPercent = 18,
        previewStart = 0xFF0B1524.toInt(),
        previewEnd = 0xFF17304A.toInt(),
    )

    PieTheme.EMBER -> ThemePreset(
        label = "Ember",
        mode = "Dark",
        defaultTint = PieTint.SUNSET,
        holePercent = 39,
        cornerDp = 24,
        iconDp = 30,
        motionPercent = 104,
        motion = PieMotion.FAN,
        shadowPercent = 32,
        bevel = true,
        dimPercent = 10,
        previewStart = 0xFF1A110C.toInt(),
        previewEnd = 0xFF2E1B11.toInt(),
    )
}

/** Selecting a theme applies its design, leaving the pie-wide settings alone. */
fun LookConfig.applyTheme(theme: PieTheme): LookConfig {
    val preset = theme.preset()
    return copy(
        theme = theme,
        tint = preset.defaultTint,
        holePercent = preset.holePercent,
        cornerDp = preset.cornerDp,
        iconDp = preset.iconDp,
        motionPercent = preset.motionPercent,
        motionPreset = preset.motion,
        shadowPercent = preset.shadowPercent,
        bevel = preset.bevel,
        dimPercent = preset.dimPercent,
    )
}

/** Reset the current theme to the design it ships with. */
fun LookConfig.resetTheme(): LookConfig = applyTheme(theme)

fun PieTheme.label(): String = preset().label
fun PieTheme.mode(): String = preset().mode

fun PieTint.label(): String = when (this) {
    PieTint.LILAC -> "Lilac"
    PieTint.MONO -> "Mono"
    PieTint.OCEAN -> "Ocean"
    PieTint.SUNSET -> "Sunset"
    PieTint.VIOLET -> "Violet"
    PieTint.CUSTOM -> "Custom"
}

fun PieMotion.label(): String = when (this) {
    PieMotion.FAN -> "Fan"
    PieMotion.RIPPLE -> "Ripple"
    PieMotion.CASCADE -> "Cascade"
    PieMotion.FLIP -> "Flip"
    PieMotion.GATHER -> "Gather"
    PieMotion.SWEEP -> "Sweep"
}

fun PieMotion.subtitle(): String = when (this) {
    PieMotion.FAN -> "Opens as one"
    PieMotion.RIPPLE -> "Middle first"
    PieMotion.CASCADE -> "Slice by slice"
    PieMotion.FLIP -> "Turns face up"
    PieMotion.GATHER -> "Settles in"
    PieMotion.SWEEP -> "Sweeps round"
}

fun PieMotion.glyph(): String = when (this) {
    PieMotion.FAN -> "flare"
    PieMotion.RIPPLE -> "track_changes"
    PieMotion.CASCADE -> "stairs"
    PieMotion.FLIP -> "flip"
    PieMotion.GATHER -> "call_merge"
    PieMotion.SWEEP -> "rotate_right"
}

/**
 * Reads a stored motion name, including the retired `SLIDE` value, which is now
 * [PieMotion.GATHER] (it described the same settle-in feel).
 */
fun parseMotion(name: String?): PieMotion? = when (name) {
    null, "" -> null
    "SLIDE" -> PieMotion.GATHER
    else -> runCatching { PieMotion.valueOf(name) }.getOrNull()
}

fun SoundStyle.label(): String = when (this) {
    SoundStyle.TILE -> "Tile"
    SoundStyle.PEBBLE -> "Pebble"
    SoundStyle.GLASS -> "Glass"
    SoundStyle.KEYS -> "Keys"
    SoundStyle.NOIR -> "Noir"
    SoundStyle.WOOD -> "Wood"
}

fun SoundStyle.subtitle(): String = when (this) {
    SoundStyle.TILE -> "A short, flat tick"
    SoundStyle.PEBBLE -> "A soft round thud"
    SoundStyle.GLASS -> "A clear little chime"
    SoundStyle.KEYS -> "A two-step key click"
    SoundStyle.NOIR -> "A low, muted tap"
    SoundStyle.WOOD -> "A warm woody knock"
}

fun SoundStyle.glyph(): String = when (this) {
    SoundStyle.TILE -> "grid_view"
    SoundStyle.PEBBLE -> "blur_circular"
    SoundStyle.GLASS -> "wine_bar"
    SoundStyle.KEYS -> "piano"
    SoundStyle.NOIR -> "nightlight"
    SoundStyle.WOOD -> "forest"
}

fun HubContent.label(): String = when (this) {
    HubContent.CLOCK -> "Clock"
    HubContent.DATE -> "Date"
    HubContent.BATTERY -> "Battery"
    HubContent.ALARM -> "Alarm"
    HubContent.NOW_PLAYING -> "Playing"
    HubContent.NONE -> "Nothing"
}

/* ---------------------------------------------------------------------------------------------
 * Colour
 * ------------------------------------------------------------------------------------------- */

private fun tintColor(tint: PieTint): Int = when (tint) {
    PieTint.LILAC -> 0xFFC9B6F7.toInt()
    PieTint.MONO -> 0xFFF1F1F4.toInt()
    PieTint.OCEAN -> 0xFF8FD3F4.toInt()
    PieTint.SUNSET -> 0xFFF4A88F.toInt()
    PieTint.VIOLET -> 0xFF7C5CFC.toInt()
    PieTint.CUSTOM -> 0xFFC9B6F7.toInt()
}

private fun isLight(color: Int): Boolean {
    val luminance = 0.2126f * Color.red(color) / 255f +
        0.7152f * Color.green(color) / 255f +
        0.0722f * Color.blue(color) / 255f
    return luminance > 0.62f
}

/** The theme's own surfaces, before the user's accent preference. */
private fun basePalette(theme: PieTheme): PiePalette = when (theme) {
    PieTheme.EXPRESSIVE, PieTheme.GLASS -> PiePalette(
        slice = 0x26232E,
        selected = 0xC9B6F7,
        hub = 0x11101A,
        iconIdle = 0xCFC8DC,
        iconSelected = 0x241F2F,
        rim = 0xFFFFFF,
        sliceAlt = 0x26232E,
        iconIdleAlt = 0xCFC8DC,
        iconSelectedAlt = 0x241F2F,
        hubText = 0xFFF2EFF7.toInt(),
        hubTextMuted = 0xB0F2EFF7.toInt(),
    )

    PieTheme.RETRO -> PiePalette(
        slice = 0xFFF6EAD6.toInt(),
        selected = 0xFFF0A18C.toInt(),
        hub = 0xFFF6EAD6.toInt(),
        iconIdle = 0xFF1C1917.toInt(),
        iconSelected = 0xFF1C1917.toInt(),
        rim = 0xFF1C1917.toInt(),
        sliceAlt = 0xFF1C1917.toInt(),
        iconIdleAlt = 0xFFF6EAD6.toInt(),
        iconSelectedAlt = 0xFF1C1917.toInt(),
        hubText = 0xFF1C1917.toInt(),
        hubTextMuted = 0x991C1917.toInt(),
    )

    PieTheme.MONOLITH -> PiePalette(
        slice = 0xFFF7F7F8.toInt(),
        selected = 0xFF7C5CFC.toInt(),
        hub = 0xFF0B0B0D.toInt(),
        iconIdle = 0xFF0B0B0D.toInt(),
        iconSelected = 0xFFFFFFFF.toInt(),
        rim = 0xFF0B0B0D.toInt(),
        sliceAlt = 0xFF101012.toInt(),
        iconIdleAlt = 0xFFF7F7F8.toInt(),
        iconSelectedAlt = 0xFFFFFFFF.toInt(),
        hubText = 0xFFF7F7F8.toInt(),
        hubTextMuted = 0xB3F7F7F8.toInt(),
    )

    PieTheme.NOIR -> PiePalette(
        slice = 0xFF0B0B0D.toInt(),
        selected = 0xFFFFFFFF.toInt(),
        hub = 0xFF0B0B0D.toInt(),
        iconIdle = 0xFFF5F5F5.toInt(),
        iconSelected = 0xFF0B0B0D.toInt(),
        rim = 0xFFFFFFFF.toInt(),
        sliceAlt = 0xFFF4F4F4.toInt(),
        iconIdleAlt = 0xFF0B0B0D.toInt(),
        iconSelectedAlt = 0xFFFFFFFF.toInt(),
        hubText = 0xFFF7F7F7.toInt(),
        hubTextMuted = 0xB3F7F7F7.toInt(),
    )

    PieTheme.DOT -> PiePalette(
        slice = 0xFF0B0B0D.toInt(),
        selected = 0xFFE02424.toInt(),
        hub = 0xFF050506.toInt(),
        iconIdle = 0xFFF2F2F2.toInt(),
        iconSelected = 0xFFFFFFFF.toInt(),
        rim = 0xFF2C2C31.toInt(),
        sliceAlt = 0xFF141417.toInt(),
        iconIdleAlt = 0xFFE2E2E2.toInt(),
        iconSelectedAlt = 0xFFFFFFFF.toInt(),
        hubText = 0xFFF5F5F5.toInt(),
        hubTextMuted = 0xB3F5F5F5.toInt(),
    )

    PieTheme.MIDNIGHT -> PiePalette(
        slice = 0xFF18243A.toInt(),
        selected = 0xFF6BD5F2.toInt(),
        hub = 0xFF070D17.toInt(),
        iconIdle = 0xFFD8E6F2.toInt(),
        iconSelected = 0xFF06202A.toInt(),
        rim = 0xFF6BD5F2.toInt(),
        sliceAlt = 0xFF0E1726.toInt(),
        iconIdleAlt = 0xFFC3D6E6.toInt(),
        iconSelectedAlt = 0xFF06202A.toInt(),
        hubText = 0xFFEAF3FB.toInt(),
        hubTextMuted = 0xA6EAF3FB.toInt(),
    )

    PieTheme.EMBER -> PiePalette(
        slice = 0xFF231A14.toInt(),
        selected = 0xFFF0A05E.toInt(),
        hub = 0xFF0C0806.toInt(),
        iconIdle = 0xFFEAD8C8.toInt(),
        iconSelected = 0xFF2A1508.toInt(),
        rim = 0xFFF0A05E.toInt(),
        sliceAlt = 0xFF140F0C.toInt(),
        iconIdleAlt = 0xFFD8C2B0.toInt(),
        iconSelectedAlt = 0xFF2A1508.toInt(),
        hubText = 0xFFF6E8DA.toInt(),
        hubTextMuted = 0xA6F6E8DA.toInt(),
    )
}

/** The theme's surfaces with the chosen accent applied. */
fun paletteFor(theme: PieTheme, tint: PieTint, customAccent: Int? = null): PiePalette {
    val base = basePalette(theme)
    val accent = if (tint == PieTint.CUSTOM && customAccent != null) customAccent else tintColor(tint)
    return base.copy(
        selected = accent,
        iconSelected = if (isLight(accent)) 0xFF17141C.toInt() else 0xFFFFFFFF.toInt(),
    )
}
