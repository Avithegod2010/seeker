package dev.seeker.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.seeker.core.model.HandleColor
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleShape
import dev.seeker.core.model.HandleSide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Handle settings, stored beside the pie. */
class HandleConfigStore(private val context: Context) {

    val config: Flow<HandleConfig> = context.seekerDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val defaults = HandleConfig()
            HandleConfig(
                side = prefs[Side]?.let { runCatching { HandleSide.valueOf(it) }.getOrNull() }
                    ?: defaults.side,
                lengthDp = prefs[Length] ?: defaults.lengthDp,
                thicknessDp = prefs[Thickness] ?: defaults.thicknessDp,
                heightPercent = prefs[Height] ?: defaults.heightPercent,
                shape = prefs[Shape]?.let { runCatching { HandleShape.valueOf(it) }.getOrNull() }
                    ?: defaults.shape,
                color = prefs[Color]?.let { runCatching { HandleColor.valueOf(it) }.getOrNull() }
                    ?: defaults.color,
                visibilityPercent = prefs[Visibility] ?: defaults.visibilityPercent,
            )
        }

    suspend fun save(config: HandleConfig) {
        context.seekerDataStore.edit { prefs ->
            prefs[Side] = config.side.name
            prefs[Length] = config.lengthDp
            prefs[Thickness] = config.thicknessDp
            prefs[Height] = config.heightPercent
            prefs[Shape] = config.shape.name
            prefs[Color] = config.color.name
            prefs[Visibility] = config.visibilityPercent
        }
    }

    private companion object {
        val Side = stringPreferencesKey("handle_side")
        val Length = intPreferencesKey("handle_length")
        val Thickness = intPreferencesKey("handle_thickness")
        val Height = intPreferencesKey("handle_height")
        val Shape = stringPreferencesKey("handle_shape")
        val Color = stringPreferencesKey("handle_color")
        val Visibility = intPreferencesKey("handle_visibility")
    }
}
