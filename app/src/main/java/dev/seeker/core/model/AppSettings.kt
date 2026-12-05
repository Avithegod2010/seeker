package dev.seeker.core.model

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class HapticStrength { LIGHT, MEDIUM, STRONG }

/** App-wide behaviour, separate from how the pie looks. */
data class AppSettings(
    val enabled: Boolean = true,
    /** Packages in which the handle hides itself. */
    val pausedPackages: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val haptic: HapticStrength = HapticStrength.MEDIUM,
    /** Master switch for all tactile feedback, including the Vibrator patterns. */
    val vibration: Boolean = true,
    val holdDelayMs: Int = 500,
) {
    companion object {
        val HOLD_RANGE = 250..900
    }
}
