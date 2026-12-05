package dev.seeker.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.seeker.core.model.AppSettings
import dev.seeker.core.model.HapticStrength
import dev.seeker.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SettingsStore(private val context: Context) {

    val settings: Flow<AppSettings> = context.seekerDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val defaults = AppSettings()
            AppSettings(
                enabled = prefs[Enabled] ?: defaults.enabled,
                pausedPackages = prefs[PausedApps]?.split('\u001F')?.filter { it.isNotBlank() }?.toSet()
                    ?: defaults.pausedPackages,
                themeMode = prefs[ThemeModeKey]?.let {
                    runCatching { ThemeMode.valueOf(it) }.getOrNull()
                } ?: defaults.themeMode,
                dynamicColor = prefs[Dynamic] ?: defaults.dynamicColor,
                haptic = prefs[Haptic]?.let {
                    runCatching { HapticStrength.valueOf(it) }.getOrNull()
                } ?: defaults.haptic,
                vibration = prefs[Vibration] ?: defaults.vibration,
                holdDelayMs = prefs[HoldMs] ?: defaults.holdDelayMs,
            )
        }

    suspend fun save(settings: AppSettings) {
        context.seekerDataStore.edit { prefs ->
            prefs[Enabled] = settings.enabled
            prefs[PausedApps] = settings.pausedPackages.joinToString("\u001F")
            prefs[ThemeModeKey] = settings.themeMode.name
            prefs[Dynamic] = settings.dynamicColor
            prefs[Haptic] = settings.haptic.name
            prefs[Vibration] = settings.vibration
            prefs[HoldMs] = settings.holdDelayMs
        }
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setEnabled(enabled: Boolean) {
        save(current().copy(enabled = enabled))
    }

    private companion object {
        val Enabled = booleanPreferencesKey("app_enabled")
        val PausedApps = stringPreferencesKey("paused_packages")
        val ThemeModeKey = stringPreferencesKey("theme_mode")
        val Dynamic = booleanPreferencesKey("dynamic_color")
        val Haptic = stringPreferencesKey("haptic_strength")
        val Vibration = booleanPreferencesKey("vibration")
        val HoldMs = intPreferencesKey("hold_delay")
    }
}
