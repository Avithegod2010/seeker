package dev.seeker.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.seeker.core.model.HubContent
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieTheme
import dev.seeker.core.model.PieTint
import dev.seeker.core.model.SoundStyle
import dev.seeker.core.model.parseMotion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Theme and pie-wide settings. */
class LookConfigStore(private val context: Context) {

    val config: Flow<LookConfig> = context.seekerDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val defaults = LookConfig()
            LookConfig(
                theme = prefs[Theme]?.let { runCatching { PieTheme.valueOf(it) }.getOrNull() }
                    ?: defaults.theme,
                tint = prefs[Tint]?.let { runCatching { PieTint.valueOf(it) }.getOrNull() }
                    ?: defaults.tint,
                customAccent = prefs[CustomAccent]?.takeIf { it != -1 } ?: defaults.customAccent,
                holePercent = prefs[Hole] ?: defaults.holePercent,
                cornerDp = prefs[Corner] ?: defaults.cornerDp,
                iconDp = prefs[Icon] ?: defaults.iconDp,
                motionPercent = prefs[Motion] ?: defaults.motionPercent,
                radiusDp = prefs[Radius] ?: defaults.radiusDp,
                fillEdge = prefs[FillEdge] ?: defaults.fillEdge,
                centre = prefs[Centre]?.let { runCatching { HubContent.valueOf(it) }.getOrNull() }
                    ?: defaults.centre,
                sound = prefs[Sound] ?: defaults.sound,
                soundStyle = prefs[SoundStyleKey]
                    ?.let { runCatching { SoundStyle.valueOf(it) }.getOrNull() }
                    ?: defaults.soundStyle,
                shadowPercent = prefs[Shadow] ?: defaults.shadowPercent,
                bevel = prefs[Bevel] ?: defaults.bevel,
                dimPercent = prefs[Dim] ?: defaults.dimPercent,
                motionPreset = prefs[MotionPreset]?.let(::parseMotion) ?: defaults.motionPreset,
                sliceGapDp = prefs[Gap] ?: defaults.sliceGapDp,
                outlineDp = prefs[Outline] ?: defaults.outlineDp,
                shadowSoftness = prefs[Softness] ?: defaults.shadowSoftness,
                depthPercent = prefs[Depth] ?: defaults.depthPercent,
                frostPercent = prefs[Frost] ?: defaults.frostPercent,
            )
        }

    suspend fun save(config: LookConfig) {
        context.seekerDataStore.edit { prefs ->
            prefs[Theme] = config.theme.name
            prefs[Tint] = config.tint.name
            prefs[CustomAccent] = config.customAccent ?: -1
            prefs[Hole] = config.holePercent
            prefs[Corner] = config.cornerDp
            prefs[Icon] = config.iconDp
            prefs[Motion] = config.motionPercent
            prefs[Radius] = config.radiusDp
            prefs[FillEdge] = config.fillEdge
            prefs[Centre] = config.centre.name
            prefs[Sound] = config.sound
            prefs[SoundStyleKey] = config.soundStyle.name
            prefs[Shadow] = config.shadowPercent
            prefs[Bevel] = config.bevel
            prefs[Dim] = config.dimPercent
            prefs[MotionPreset] = config.motionPreset.name
            prefs[Gap] = config.sliceGapDp
            prefs[Outline] = config.outlineDp
            prefs[Softness] = config.shadowSoftness
            prefs[Depth] = config.depthPercent
            prefs[Frost] = config.frostPercent
        }
    }

    private companion object {
        val Theme = stringPreferencesKey("look_theme")
        val Tint = stringPreferencesKey("look_tint")
        val CustomAccent = intPreferencesKey("look_custom_accent")
        val Hole = intPreferencesKey("look_hole")
        val Corner = intPreferencesKey("look_corner")
        val Icon = intPreferencesKey("look_icon")
        val Motion = intPreferencesKey("look_motion")
        val Radius = intPreferencesKey("look_radius")
        val FillEdge = booleanPreferencesKey("look_fill_edge")
        val Centre = stringPreferencesKey("look_centre")
        val Sound = booleanPreferencesKey("look_sound")
        val SoundStyleKey = stringPreferencesKey("look_sound_style")
        val Shadow = intPreferencesKey("look_shadow")
        val Bevel = booleanPreferencesKey("look_bevel")
        val Dim = intPreferencesKey("look_dim")
        val MotionPreset = stringPreferencesKey("look_motion_preset")
        val Gap = intPreferencesKey("look_gap")
        val Outline = intPreferencesKey("look_outline")
        val Softness = intPreferencesKey("look_softness")
        val Depth = intPreferencesKey("look_depth")
        val Frost = intPreferencesKey("look_frost")
    }
}
