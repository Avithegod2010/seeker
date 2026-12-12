package dev.seeker.core

import android.content.Context
import android.net.Uri
import dev.seeker.core.data.HandleConfigStore
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.data.PieCodec
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.data.SettingsStore
import dev.seeker.core.model.AppSettings
import dev.seeker.core.model.HandleColor
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleShape
import dev.seeker.core.model.HandleSide
import dev.seeker.core.model.HubContent
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieConfig
import dev.seeker.core.model.PieTheme
import dev.seeker.core.model.PieTint
import dev.seeker.core.model.SoundStyle
import dev.seeker.core.model.ThemeMode
import dev.seeker.core.model.parseMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Settings as one JSON file the user owns. No cloud, no account: export writes
 * wherever the picker points, import reads the same shape back.
 */
object BackupManager {

    suspend fun export(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val pie = PieConfigStore(context).config.first()
            val handle = HandleConfigStore(context).config.first()
            val look = LookConfigStore(context).config.first()
            val settings = SettingsStore(context).settings.first()

            val root = JSONObject().apply {
                put("version", 2)
                put("slices", JSONArray(pie.slices.map(PieCodec::encodeSlice)))
                put("rings", JSONArray(PieCodec.encodeRings(pie.rings.values)))
                put("icons", JSONObject(LinkedHashMap<String, Any>(pie.iconOverrides)))
                put("handle", handle.toJson())
                put("look", look.toJson())
                put("settings", settings.toJson())
            }

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(root.toString(2).toByteArray())
            } != null
        }.getOrDefault(false)
    }

    suspend fun import(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return@runCatching false

            val root = JSONObject(text)

            val sliceTokens = root.optJSONArray("slices")?.let { array ->
                (0 until array.length()).mapNotNull { array.optString(it) }
            }
            val slices = sliceTokens?.mapNotNull(PieCodec::decodeSlice)
            val rings = root.optJSONArray("rings")?.toString()?.let(PieCodec::decodeRings)
            val icons = root.optString("icons").takeIf { it.isNotBlank() }
                ?.let(PieCodec::decodeIcons)

            if (slices != null || rings != null || icons != null) {
                val current = PieConfigStore(context).config.first()
                PieConfigStore(context).save(
                    PieConfig(
                        slices = slices ?: current.slices,
                        rings = current.rings + (rings ?: emptyMap()),
                        iconOverrides = icons ?: current.iconOverrides,
                    ),
                )
            }

            root.optJSONObject("handle")?.let {
                HandleConfigStore(context).save(it.toHandle())
            }
            root.optJSONObject("look")?.let {
                LookConfigStore(context).save(it.toLook())
            }
            root.optJSONObject("settings")?.let {
                SettingsStore(context).save(it.toSettings())
            }
            true
        }.getOrDefault(false)
    }

    private fun HandleConfig.toJson(): JSONObject = JSONObject().apply {
        put("side", side.name)
        put("lengthDp", lengthDp)
        put("thicknessDp", thicknessDp)
        put("heightPercent", heightPercent)
        put("shape", shape.name)
        put("color", color.name)
        put("visibilityPercent", visibilityPercent)
    }

    private fun LookConfig.toJson(): JSONObject = JSONObject().apply {
        put("theme", theme.name)
        put("tint", tint.name)
        put("customAccent", customAccent ?: -1)
        put("holePercent", holePercent)
        put("cornerDp", cornerDp)
        put("iconDp", iconDp)
        put("motionPercent", motionPercent)
        put("radiusDp", radiusDp)
        put("fillEdge", fillEdge)
        put("centre", centre.name)
        put("sound", sound)
        put("soundStyle", soundStyle.name)
        put("shadowPercent", shadowPercent)
        put("bevel", bevel)
        put("dimPercent", dimPercent)
        put("motionPreset", motionPreset.name)
        put("sliceGapDp", sliceGapDp)
        put("outlineDp", outlineDp)
        put("shadowSoftness", shadowSoftness)
        put("depthPercent", depthPercent)
        put("frostPercent", frostPercent)
    }

    private fun AppSettings.toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("pausedPackages", JSONArray(pausedPackages.toList()))
        put("themeMode", themeMode.name)
        put("dynamicColor", dynamicColor)
        put("haptic", haptic.name)
        put("vibration", vibration)
        put("holdDelayMs", holdDelayMs)
    }

    private fun JSONObject.toHandle(): HandleConfig {
        val defaults = HandleConfig()
        return HandleConfig(
            side = optString("side").let { runCatching { HandleSide.valueOf(it) }.getOrNull() }
                ?: defaults.side,
            lengthDp = optInt("lengthDp", defaults.lengthDp),
            thicknessDp = optInt("thicknessDp", defaults.thicknessDp),
            heightPercent = optInt("heightPercent", defaults.heightPercent),
            shape = optString("shape").let { runCatching { HandleShape.valueOf(it) }.getOrNull() }
                ?: defaults.shape,
            color = optString("color").let { runCatching { HandleColor.valueOf(it) }.getOrNull() }
                ?: defaults.color,
            visibilityPercent = optInt("visibilityPercent", defaults.visibilityPercent),
        )
    }

    private fun JSONObject.toLook(): LookConfig {
        val defaults = LookConfig()
        return LookConfig(
            theme = optString("theme").let { runCatching { PieTheme.valueOf(it) }.getOrNull() }
                ?: defaults.theme,
            tint = optString("tint").let { runCatching { PieTint.valueOf(it) }.getOrNull() }
                ?: defaults.tint,
            customAccent = optInt("customAccent", -1).takeIf { it != -1 } ?: defaults.customAccent,
            holePercent = optInt("holePercent", defaults.holePercent),
            cornerDp = optInt("cornerDp", defaults.cornerDp),
            iconDp = optInt("iconDp", defaults.iconDp),
            motionPercent = optInt("motionPercent", defaults.motionPercent),
            radiusDp = optInt("radiusDp", defaults.radiusDp),
            fillEdge = optBoolean("fillEdge", defaults.fillEdge),
            centre = optString("centre").let { runCatching { HubContent.valueOf(it) }.getOrNull() }
                ?: defaults.centre,
            sound = optBoolean("sound", defaults.sound),
            soundStyle = optString("soundStyle")
                .let { runCatching { SoundStyle.valueOf(it) }.getOrNull() }
                ?: defaults.soundStyle,
            shadowPercent = optInt("shadowPercent", defaults.shadowPercent),
            bevel = optBoolean("bevel", defaults.bevel),
            dimPercent = optInt("dimPercent", defaults.dimPercent),
            motionPreset = parseMotion(optString("motionPreset")) ?: defaults.motionPreset,
            sliceGapDp = optInt("sliceGapDp", defaults.sliceGapDp),
            outlineDp = optInt("outlineDp", defaults.outlineDp),
            shadowSoftness = optInt("shadowSoftness", defaults.shadowSoftness),
            depthPercent = optInt("depthPercent", defaults.depthPercent),
            frostPercent = optInt("frostPercent", defaults.frostPercent),
        )
    }

    private fun JSONObject.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            enabled = optBoolean("enabled", defaults.enabled),
            pausedPackages = optJSONArray("pausedPackages")?.let { array ->
                (0 until array.length()).mapNotNull { array.optString(it) }.toSet()
            } ?: defaults.pausedPackages,
            themeMode = optString("themeMode")
                .let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: defaults.themeMode,
            dynamicColor = optBoolean("dynamicColor", defaults.dynamicColor),
            haptic = optString("haptic")
                .let { runCatching { dev.seeker.core.model.HapticStrength.valueOf(it) }.getOrNull() }
                ?: defaults.haptic,
            vibration = optBoolean("vibration", defaults.vibration),
            holdDelayMs = optInt("holdDelayMs", defaults.holdDelayMs),
        )
    }
}
