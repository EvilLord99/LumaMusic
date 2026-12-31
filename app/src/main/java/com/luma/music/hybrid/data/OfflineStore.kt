package com.luma.music.hybrid.data

import android.content.Context
import com.luma.music.hybrid.model.Playlist
import com.luma.music.hybrid.model.RealListeningStats
import com.luma.music.hybrid.model.SavedAudioSettings
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Lightweight 100% offline JSON persistence backed by SharedPreferences.
 * Stores favorites, custom playlists, real listening stats, imported .lrc lyrics,
 * and Audio Lab preferences without heavy database dependencies.
 */
class OfflineStore(context: Context) {
    private val prefs = context.getSharedPreferences("luma_offline_store", Context.MODE_PRIVATE)

    // Favorites
    fun loadFavorites(): Set<String> =
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

    fun saveFavorites(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVORITES, ids).apply()
    }

    // Audio & Appearance settings
    fun loadSettings(): SavedAudioSettings {
        val bandsRaw = prefs.getString(KEY_EQ_BANDS, null)
        val bands = if (bandsRaw != null) {
            bandsRaw.split(",").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 5 }
                ?: listOf(0, 0, 0, 0, 0)
        } else {
            listOf(0, 0, 0, 0, 0)
        }
        return SavedAudioSettings(
            isDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            eqPresetName = prefs.getString(KEY_EQ_PRESET, "Flat") ?: "Flat",
            eqBandsDb = bands,
            bassBoostPercent = prefs.getInt(KEY_BASS_BOOST, 0),
            playbackSpeed = prefs.getFloat(KEY_SPEED, 1.0f)
        )
    }

    fun saveSettings(settings: SavedAudioSettings) {
        prefs.edit()
            .putBoolean(KEY_DARK_THEME, settings.isDarkTheme)
            .putString(KEY_EQ_PRESET, settings.eqPresetName)
            .putString(KEY_EQ_BANDS, settings.eqBandsDb.joinToString(","))
            .putInt(KEY_BASS_BOOST, settings.bassBoostPercent)
            .putFloat(KEY_SPEED, settings.playbackSpeed)
            .apply()
    }

    // Playlists
    fun loadPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val trackArr = obj.optJSONArray("trackIds") ?: JSONArray()
                    val ids = buildList {
                        for (j in 0 until trackArr.length()) add(trackArr.getString(j))
                    }
                    add(
                        Playlist(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            trackIds = ids
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val arr = JSONArray()
        playlists.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("trackIds", JSONArray(p.trackIds))
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun newPlaylistId(): String = UUID.randomUUID().toString()

    // Real Listening Stats
    fun loadStats(): RealListeningStats {
        val raw = prefs.getString(KEY_STATS, null) ?: return RealListeningStats()
        return runCatching {
            val obj = JSONObject(raw)
            val countsObj = obj.optJSONObject("counts") ?: JSONObject()
            val counts = buildMap {
                countsObj.keys().forEach { k -> put(k, countsObj.optInt(k, 0)) }
            }
            val recentArr = obj.optJSONArray("recent") ?: JSONArray()
            val recent = buildList {
                for (i in 0 until recentArr.length()) add(recentArr.getString(i))
            }
            RealListeningStats(
                totalPlays = obj.optInt("totalPlays", 0),
                totalMinutes = obj.optInt("totalMinutes", 0),
                losslessPlays = obj.optInt("losslessPlays", 0),
                playCountsByTrackId = counts,
                recentTrackIds = recent
            )
        }.getOrDefault(RealListeningStats())
    }

    fun saveStats(stats: RealListeningStats) {
        val countsObj = JSONObject()
        stats.playCountsByTrackId.forEach { (k, v) -> countsObj.put(k, v) }
        val obj = JSONObject()
            .put("totalPlays", stats.totalPlays)
            .put("totalMinutes", stats.totalMinutes)
            .put("losslessPlays", stats.losslessPlays)
            .put("counts", countsObj)
            .put("recent", JSONArray(stats.recentTrackIds.take(30)))
        prefs.edit().putString(KEY_STATS, obj.toString()).apply()
    }

    // Imported Offline .lrc Lyrics per Track
    fun saveLyricsForTrack(trackId: String, lrcContent: String) {
        prefs.edit().putString("$KEY_LYRICS_PREFIX$trackId", lrcContent).apply()
    }

    fun loadLyricsForTrack(trackId: String): String? =
        prefs.getString("$KEY_LYRICS_PREFIX$trackId", null)

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands"
        private const val KEY_BASS_BOOST = "bass_boost"
        private const val KEY_SPEED = "playback_speed"
        private const val KEY_PLAYLISTS = "playlists"
        private const val KEY_STATS = "listening_stats"
        private const val KEY_LYRICS_PREFIX = "lrc_"
    }
}
