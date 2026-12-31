package com.luma.music.hybrid.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.luma.music.hybrid.model.LyricLine
import com.luma.music.hybrid.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads synced lyrics strictly offline:
 * 1) User-imported .lrc stored in OfflineStore
 * 2) Sidecar `<songname>.lrc` next to the audio file (when accessible)
 */
class LyricsLoader(
    private val context: Context,
    private val store: OfflineStore
) {
    suspend fun loadLyricsFor(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        // 1. User-imported .lrc
        val saved = store.loadLyricsForTrack(track.id)
        if (!saved.isNullOrBlank()) {
            return@withContext LyricsParser.parseLrc(saved, track.durationMs)
        }

        // 2. Sidecar .lrc next to local audio file
        val path = track.filePath
        if (!path.isNullOrBlank()) {
            val lrcFile = File(path.substringBeforeLast('.') + ".lrc")
            if (lrcFile.exists() && lrcFile.canRead()) {
                val text = runCatching { lrcFile.readText() }.getOrNull()
                if (!text.isNullOrBlank()) {
                    return@withContext LyricsParser.parseLrc(text, track.durationMs)
                }
            }
        }
        emptyList()
    }

    suspend fun importLrcFromUri(track: Track, uri: Uri): List<LyricLine> = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()
        if (text.isNotBlank()) {
            store.saveLyricsForTrack(track.id, text)
            LyricsParser.parseLrc(text, track.durationMs)
        } else {
            emptyList()
        }
    }

    suspend fun readAudioTechInfo(track: Track): Pair<Int?, Int?> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(track.contentUri))
            val bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
            val sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
            val kbps = bitrateBps?.takeIf { it > 0 }?.div(1000) ?: track.bitrateKbps
            kbps to sampleRate
        } catch (_: Exception) {
            track.bitrateKbps to track.sampleRateHz
        } finally {
            runCatching { retriever.release() }
        }
    }
}
