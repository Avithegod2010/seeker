package dev.seeker.core.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.seeker.core.action.ActionRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * One stored list of action ids, in pie order. Slices can repeat, so the order
 * is the identity and the picker adds/removes by position.
 */
class PieConfigStore(private val context: Context) {

    val sliceIds: Flow<List<String>> = context.seekerDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[KEY]?.let(::decode) ?: DEFAULT }
        .map { ids -> ids.mapNotNull { ActionRegistry.find(it)?.id }.take(MAX_SLICES) }

    suspend fun setSlices(ids: List<String>) {
        context.seekerDataStore.edit { prefs ->
            prefs[KEY] = encode(ids.take(MAX_SLICES))
        }
    }

    private fun encode(ids: List<String>): String = ids.joinToString("\u001F")

    private fun decode(raw: String): List<String> =
        raw.split('\u001F').map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        const val MAX_SLICES = 7
        val DEFAULT = listOf("quick_settings", "home", "back", "recents", "notifications")
        private val KEY = stringPreferencesKey("slices")
    }
}
