package dev.seeker.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.seeker.core.model.BuiltInRings
import dev.seeker.core.model.MAX_RING_CHILDREN
import dev.seeker.core.model.PieConfig
import dev.seeker.core.model.RingDef
import dev.seeker.core.model.RingKind
import dev.seeker.core.model.SliceContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * The pie is two keys: an ordered list of slice tokens, and the rings those
 * tokens can point at as JSON. Rings are separate because a ring is not flat
 * (it owns an ordered child list) and the same ring may appear more than once.
 *
 * A single slice is stored as its action id, exactly as before rings existed, so
 * an existing install keeps its pie. A ring slice is `ring:<id>`.
 */
class PieConfigStore(private val context: Context) {

    val config: Flow<PieConfig> = context.seekerDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val tokens = prefs[SLICES]?.let(PieCodec::decodeTokens) ?: DEFAULT_TOKENS
            val stored = prefs[RINGS]?.let(PieCodec::decodeRings) ?: emptyMap()
            PieConfig(
                slices = tokens.mapNotNull(PieCodec::decodeSlice).take(MAX_SLICES),
                // Built-ins are implicit; a stored copy is an edited version.
                rings = BuiltInRings.byId + stored,
                iconOverrides = prefs[ICON_OVERRIDES]?.let(PieCodec::decodeIcons) ?: emptyMap(),
            )
        }

    suspend fun save(config: PieConfig) {
        val trimmed = config.copy(slices = config.slices.take(MAX_SLICES))
        context.seekerDataStore.edit { prefs ->
            prefs[SLICES] = trimmed.slices.joinToString("\u001F", transform = PieCodec::encodeSlice)
            prefs[RINGS] = PieCodec.encodeRings(trimmed.rings.values)
            prefs[ICON_OVERRIDES] = PieCodec.encodeIcons(trimmed.iconOverrides)
        }
    }

    suspend fun setSlices(slices: List<SliceContent>) {
        val current = configSnapshot()
        save(current.copy(slices = slices.take(MAX_SLICES)))
    }

    suspend fun setRing(ring: RingDef) {
        val current = configSnapshot()
        save(current.copy(rings = current.rings + (ring.id to ring)))
    }

    /** Null restores the action's or ring's own icon. */
    suspend fun setIconOverride(key: String, icon: String?) {
        val current = configSnapshot()
        val next = current.iconOverrides.toMutableMap().apply {
            if (icon.isNullOrBlank()) remove(key) else put(key, icon)
        }
        save(current.copy(iconOverrides = next))
    }

    private suspend fun configSnapshot(): PieConfig =
        config.first()

    companion object {
        const val MAX_SLICES = 7
        const val MAX_CHILDREN = MAX_RING_CHILDREN

        val DEFAULT_SLICES: List<SliceContent> = listOf(
            "quick_settings",
            "home",
            "back",
            "recents",
            "notifications",
        ).map(SliceContent::Single)

        private val DEFAULT_TOKENS: List<String> = DEFAULT_SLICES.map(PieCodec::encodeSlice)

        fun defaultConfig(): PieConfig = PieConfig(
            slices = DEFAULT_SLICES,
            rings = BuiltInRings.byId,
        )

        fun newRingId(): String = "ring_" + UUID.randomUUID().toString().take(8)

        private val SLICES = stringPreferencesKey("slices")
        private val RINGS = stringPreferencesKey("rings")
        private val ICON_OVERRIDES = stringPreferencesKey("icon_overrides")
    }
}

/** Token and JSON encoding, shared with the backup file so both stay in step. */
object PieCodec {

    private const val RING_PREFIX = "ring:"

    fun encodeSlice(slice: SliceContent): String = slice.key()

    fun decodeSlice(token: String): SliceContent? {
        val value = token.trim()
        if (value.isEmpty()) return null
        return if (value.startsWith(RING_PREFIX)) {
            SliceContent.Ring(value.removePrefix(RING_PREFIX)).takeIf { it.id.isNotEmpty() }
        } else {
            SliceContent.Single(value)
        }
    }

    fun decodeTokens(raw: String): List<String> =
        raw.split('\u001F').map { it.trim() }.filter { it.isNotEmpty() }

    fun encodeIcons(overrides: Map<String, String>): String =
        JSONObject(LinkedHashMap<String, Any>(overrides)).toString()

    fun decodeIcons(raw: String): Map<String, String> = runCatching {
        val json = JSONObject(raw)
        json.keys().asSequence().associateWith { key -> json.optString(key) }
            .filter { it.value.isNotBlank() }
    }.getOrDefault(emptyMap())

    fun encodeRings(rings: Collection<RingDef>): String {
        val array = JSONArray()
        rings.sortedBy { it.id }.forEach { ring ->
            array.put(
                JSONObject().apply {
                    put("id", ring.id)
                    put("label", ring.label)
                    put("icon", ring.icon)
                    put("children", JSONArray(ring.children))
                    put("kind", ring.kind.name)
                    put("builtIn", ring.builtIn)
                },
            )
        }
        return array.toString()
    }

    fun decodeRings(raw: String): Map<String, RingDef> = runCatching {
        val array = JSONArray(raw)
        buildMap {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                if (id.isEmpty()) continue
                val kind = runCatching {
                    RingKind.valueOf(item.optString("kind", RingKind.ACTIONS.name))
                }.getOrDefault(RingKind.ACTIONS)
                put(
                    id,
                    RingDef(
                        id = id,
                        label = item.optString("label", "Ring").takeIf { it.isNotBlank() } ?: "Ring",
                        icon = item.optString("icon", "layers").takeIf { it.isNotBlank() } ?: "layers",
                        children = item.optJSONArray("children")?.let { children ->
                            (0 until children.length())
                                .mapNotNull { children.optString(it) }
                                .filter { it.isNotBlank() }
                                .take(PieConfigStore.MAX_CHILDREN)
                        } ?: emptyList(),
                        kind = kind,
                        builtIn = item.optBoolean("builtIn", false),
                    ),
                )
            }
        }
    }.getOrDefault(emptyMap())
}
