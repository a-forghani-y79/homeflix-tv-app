package ir.azanten.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playbackDataStore: DataStore<Preferences> by preferencesDataStore(name = "az_playback_prefs")

data class LocalPlaybackEntry(
    val key: String,              // "movie:{id}" or "episode:{id}"
    val kind: String,             // "MOVIE" or "EPISODE"
    val mediaId: Long,
    val slug: String,
    val title: String,
    val posterUrl: String? = null,
    val seriesSlug: String? = null,
    val seasonId: Long? = null,
    val positionSeconds: Long,
    val durationSeconds: Long,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Singleton
class PlaybackProgressStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val gson = Gson()
    private val KEY_ENTRIES = stringPreferencesKey("entries_json")
    private val KEY_SAVED_LIVES = stringPreferencesKey("saved_lives_json")

    suspend fun saveProgress(entry: LocalPlaybackEntry) {
        if (entry.durationSeconds <= 0 || entry.positionSeconds < 5) return
        val ratio = entry.positionSeconds.toFloat() / entry.durationSeconds.toFloat()
        val entries = loadAll().toMutableMap()
        if (ratio >= 0.96f) {
            entries.remove(entry.key)
        } else {
            entries[entry.key] = entry.copy(updatedAtMs = System.currentTimeMillis())
        }
        persist(entries)
    }

    suspend fun getProgress(key: String): LocalPlaybackEntry? {
        return loadAll()[key]
    }

    suspend fun getContinueWatching(limit: Int = 15): List<LocalPlaybackEntry> {
        return loadAll().values
            .sortedByDescending { it.updatedAtMs }
            .take(limit)
    }

    suspend fun getSavedLiveSlugs(): Set<String> {
        val raw = context.playbackDataStore.data.map { it[KEY_SAVED_LIVES] }.firstOrNull() ?: return emptySet()
        return try {
            val type = object : TypeToken<Set<String>>() {}.type
            gson.fromJson<Set<String>>(raw, type) ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun toggleSavedLive(slug: String): Boolean {
        val current = getSavedLiveSlugs().toMutableSet()
        val added = if (current.contains(slug)) {
            current.remove(slug)
            false
        } else {
            current.add(slug)
            true
        }
        context.playbackDataStore.edit { it[KEY_SAVED_LIVES] = gson.toJson(current) }
        return added
    }

    private suspend fun loadAll(): Map<String, LocalPlaybackEntry> {
        val raw = context.playbackDataStore.data.map { it[KEY_ENTRIES] }.firstOrNull() ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, LocalPlaybackEntry>>() {}.type
            gson.fromJson<Map<String, LocalPlaybackEntry>>(raw, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private suspend fun persist(entries: Map<String, LocalPlaybackEntry>) {
        // Keep max 40 entries ordered by recency
        val trimmed = entries.entries
            .sortedByDescending { it.value.updatedAtMs }
            .take(40)
            .associate { it.key to it.value }
        context.playbackDataStore.edit { it[KEY_ENTRIES] = gson.toJson(trimmed) }
    }
}
