package dev.seeker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ---------------------------------------------------------------------------------------------
 * Colour
 * ------------------------------------------------------------------------------------------- */

@Immutable
data class SeekerColors(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceAccent: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    /** Content colour that sits on [accentSoft] in both themes. */
    val onAccentSoft: Color,
    val text: Color,
    val textMuted: Color,
    val outline: Color,
    val danger: Color,
    val success: Color,
)

private val SeekerDark = SeekerColors(
    bg = Color(0xFF0E0D12),
    surface = Color(0xFF17161C),
    surfaceHigh = Color(0xFF1D1B23),
    surfaceAccent = Color(0xFF241F2F),
    accent = Color(0xFFC9B6F7),
    accentDeep = Color(0xFF4B3A70),
    accentSoft = Color(0xFFE4D9FF),
    onAccentSoft = Color(0xFF241F2F),
    text = Color(0xFFF2EFF7),
    textMuted = Color(0xFFA7A1B4),
    outline = Color(0x14FFFFFF),
    danger = Color(0xFFFF8A80),
    success = Color(0xFF9BE7C4),
)

private val SeekerLight = SeekerColors(
    bg = Color(0xFFF7F5FA),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF1EEF7),
    surfaceAccent = Color(0xFFE9E2F8),
    accent = Color(0xFF6B4FA8),
    accentDeep = Color(0xFFDCD0F5),
    accentSoft = Color(0xFF3B2A5C),
    onAccentSoft = Color(0xFFF6F2FF),
    text = Color(0xFF17151C),
    textMuted = Color(0xFF5F5A6B),
    outline = Color(0x14000000),
    danger = Color(0xFFB3261E),
    success = Color(0xFF1E6F4C),
)

private val LocalSeekerColors = staticCompositionLocalOf { SeekerDark }

/* ---------------------------------------------------------------------------------------------
 * Type, spacing, shape, motion
 * ------------------------------------------------------------------------------------------- */

private val UiFamily = FontFamily.Default

val SeekerTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = UiFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
    ),
)

object Dimens {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val gutter = 18.dp
    val cardPadding = 18.dp
    val rowMinHeight = 64.dp
}

object Radii {
    val chip = 14.dp
    val control = 18.dp
    val card = 26.dp
    val hero = 32.dp
    val sheet = 36.dp
}

object Motion {
    const val quick = 160
    const val standard = 220
    const val emphasized = 300
}

private val SeekerShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(Radii.chip),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(Radii.control),
    large = androidx.compose.foundation.shape.RoundedCornerShape(Radii.card),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(Radii.hero),
)

/* ---------------------------------------------------------------------------------------------
 * Theme
 * ------------------------------------------------------------------------------------------- */

object Seeker {
    val colors: SeekerColors
        @Composable @ReadOnlyComposable
        get() = LocalSeekerColors.current
}

@Composable
fun SeekerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) SeekerDark else SeekerLight
    val colors = if (dynamicColor) dynamicVariant(base, darkTheme) else base

    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.surfaceAccent,
            primaryContainer = colors.accentDeep,
            onPrimaryContainer = colors.accentSoft,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceHigh,
            onSurfaceVariant = colors.textMuted,
            outline = colors.outline,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryContainer = colors.accentDeep,
            onPrimaryContainer = colors.accentSoft,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceHigh,
            onSurfaceVariant = colors.textMuted,
            outline = colors.outline,
            error = colors.danger,
        )
    }

    CompositionLocalProvider(LocalSeekerColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SeekerTypography,
            shapes = SeekerShapes,
            content = content,
        )
    }
}

/**
 * Wallpaper colour, applied to the accent family only. The surfaces stay ours:
 * a full Material scheme would replace the whole design rather than tint it.
 */
@Composable
private fun dynamicVariant(base: SeekerColors, darkTheme: Boolean): SeekerColors {
    val context = LocalContext.current
    val scheme = if (darkTheme) {
        dynamicDarkColorScheme(context)
    } else {
        dynamicLightColorScheme(context)
    }

    val accent = scheme.primary
    val deep = mix(accent, if (darkTheme) Color.Black else Color.White, if (darkTheme) 0.55f else 0.72f)

    return base.copy(
        accent = accent,
        accentDeep = deep,
        accentSoft = scheme.primaryContainer,
        onAccentSoft = scheme.onPrimaryContainer,
    )
}

private fun mix(from: Color, to: Color, amount: Float): Color = Color(
    red = from.red + (to.red - from.red) * amount,
    green = from.green + (to.green - from.green) * amount,
    blue = from.blue + (to.blue - from.blue) * amount,
    alpha = 1f,
)
