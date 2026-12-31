package com.luma.music.hybrid.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import com.luma.music.hybrid.model.AudioQualityBadge
import com.luma.music.hybrid.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Fully offline Android MediaStore scanner with album art URIs, unique per-song
 * aesthetic fallback gradients, file metadata, and lossless/Hi-Res classification.
 */
class LocalMediaScanner(private val context: Context) {
    private val fallbackPalettes = listOf(
        listOf(Color(0xFF6D28D9), Color(0xFF0EA5E9), Color(0xFFEC4899)), // Aurora Violet
        listOf(Color(0xFF0891B2), Color(0xFF2563EB), Color(0xFF10B981)), // Cyan Lagoon
        listOf(Color(0xFFEA580C), Color(0xFFE11D48), Color(0xFFF59E0B)), // Amber Sunset
        listOf(Color(0xFF4338CA), Color(0xFFDB2777), Color(0xFFA855F7)), // Velvet Orchid
        listOf(Color(0xFF0F766E), Color(0xFF0284C7), Color(0xFF6366F1)), // Deep Tide
        listOf(Color(0xFFBE123C), Color(0xFF7E22CE), Color(0xFFFB7185)), // Rose Quartz
        listOf(Color(0xFF059669), Color(0xFF06B6D4), Color(0xFF84CC16)), // Emerald Mist
        listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED), Color(0xFF38BDF8)), // Midnight Prism
        listOf(Color(0xFFD97706), Color(0xFFDC2626), Color(0xFF9333EA)), // Solar Flare
        listOf(Color(0xFF334155), Color(0xFF0EA5E9), Color(0xFF64748B))  // Slate Glass
    )

    suspend fun scanTracks(limit: Int = 500): List<Track> = withContext(Dispatchers.IO) {
        val results = mutableListOf<Track>()
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1

                val albumArtBase = Uri.parse("content://media/external/audio/albumart")
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled Track" }
                    val artist = cursor.getString(artistCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)
                        ?.takeIf { it.isNotBlank() } ?: "Single"
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(1_000L)
                    val mime = cursor.getString(mimeCol).orEmpty().lowercase()
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dateAdded = cursor.getLong(addedCol).coerceAtLeast(0L)
                    val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val bitrateBps = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                    val bitrateKbps = if (bitrateBps > 0) bitrateBps / 1000 else null

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    ).toString()
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBase, albumId).toString()
                    } else null

                    val lowerPath = filePath.orEmpty().lowercase()
                    val isLossless = mime.contains("flac") || mime.contains("alac") ||
                        mime.contains("wav") || mime.contains("aiff") ||
                        lowerPath.endsWith(".flac") || lowerPath.endsWith(".wav")
                    val isHiRes = isLossless && ((bitrateKbps ?: 0) >= 1500)

                    val badge = when {
                        isHiRes -> AudioQualityBadge.HI_RES
                        isLossless -> AudioQualityBadge.LOSSLESS
                        else -> AudioQualityBadge.HIGH
                    }

                    // Deterministic distinct gradient per song
                    val paletteIndex = abs((mediaId.toString() + title).hashCode()) % fallbackPalettes.size

                    results.add(
                        Track(
                            id = "local-$mediaId",
                            mediaId = mediaId,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            filePath = filePath,
                            mimeType = mime,
                            bitrateKbps = bitrateKbps,
                            sampleRateHz = null,
                            sizeBytes = sizeBytes,
                            dateAddedSec = dateAdded,
                            badge = badge,
                            fallbackPalette = fallbackPalettes[paletteIndex]
                        )
                    )
                    count++
                }
            }
        }
        results
    }
}
