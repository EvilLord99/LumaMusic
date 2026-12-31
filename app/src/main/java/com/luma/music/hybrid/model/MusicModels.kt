package com.luma.music.hybrid.model

import androidx.compose.ui.graphics.Color

enum class AudioQualityBadge(val label: String) {
    HI_RES("Hi-Res"),
    LOSSLESS("Lossless"),
    HIGH("Audio")
}

data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

data class LyricLine(
    val startMs: Long,
    val endMs: Long,
    val words: List<LyricWord>
)

data class Track(
    val id: String,
    val mediaId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String?,
    val filePath: String?,
    val mimeType: String,
    val bitrateKbps: Int?,
    val sampleRateHz: Int?,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val badge: AudioQualityBadge,
    val fallbackPalette: List<Color>
) {
    val isLossless: Boolean
        get() = badge == AudioQualityBadge.HI_RES || badge == AudioQualityBadge.LOSSLESS

    val qualityDetail: String
        get() {
            val format = mimeType.substringAfterLast("/").uppercase()
                .replace("MPEG", "MP3")
                .replace("X-FLAC", "FLAC")
                .replace("MP4", "M4A")
                .replace("X-WAV", "WAV")
                .ifBlank { "AUDIO" }
            val sr = sampleRateHz?.takeIf { it > 0 }?.let { "${"%.1f".format(it / 1000f)} kHz" }
            val br = bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" }
            return listOfNotNull(format, sr ?: br).joinToString(" · ")
        }
}

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String>
)

data class EqPreset(
    val name: String,
    val bandsDb: List<Int>
) {
    companion object {
        val all: List<EqPreset> = listOf(
            EqPreset("Flat", listOf(0, 0, 0, 0, 0)),
            EqPreset("Liquid Bass", listOf(6, 4, 0, 2, 3)),
            EqPreset("Vocal Air", listOf(-1, 1, 5, 4, 2)),
            EqPreset("Studio", listOf(2, 1, 0, 2, 3)),
            EqPreset("Late Night", listOf(4, 2, -2, -1, 1))
        )
    }
}

data class RealListeningStats(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val losslessPlays: Int = 0,
    val playCountsByTrackId: Map<String, Int> = emptyMap(),
    val recentTrackIds: List<String> = emptyList()
) {
    val losslessPercent: Int
        get() = if (totalPlays == 0) 0 else ((losslessPlays * 100f) / totalPlays).toInt()
}

data class SavedAudioSettings(
    val isDarkTheme: Boolean = true,
    val eqPresetName: String = "Flat",
    val eqBandsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostPercent: Int = 0,
    val playbackSpeed: Float = 1.0f
)

enum class AppTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library"),
    SETTINGS("Settings")
}

enum class LibraryTab(val label: String) {
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

enum class PlayerSheetMode {
    ARTWORK,
    LYRICS,
    QUEUE,
    INFO
}
