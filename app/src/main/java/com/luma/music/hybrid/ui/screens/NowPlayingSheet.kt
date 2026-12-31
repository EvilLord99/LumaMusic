package com.luma.music.hybrid.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.luma.music.hybrid.model.PlayerSheetMode
import com.luma.music.hybrid.model.Track
import com.luma.music.hybrid.player.LumaUiState
import com.luma.music.hybrid.ui.components.ArtworkTile
import com.luma.music.hybrid.ui.components.GlassBadge
import com.luma.music.hybrid.ui.components.LiquidGlassCard
import com.luma.music.hybrid.ui.components.LivingArtworkBackground
import com.luma.music.hybrid.ui.components.formatTimeMs
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass

@Composable
fun NowPlayingOverlay(
    state: LumaUiState,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetMode: (PlayerSheetMode) -> Unit,
    onImportLrc: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit
) {
    val track = state.currentTrack
    AnimatedVisibility(
        visible = state.playerSheetOpen && track != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        if (track == null) return@AnimatedVisibility
        val g = LocalLiquidGlass.current
        val dur = state.durationMs.takeIf { it > 0L } ?: track.durationMs.coerceAtLeast(1L)
        val isFav = track.id in state.favorites
        val artScale by animateFloatAsState(
            targetValue = if (state.isPlaying) 1.0f else 0.90f,
            label = "artScale"
        )

        Box(modifier = Modifier.fillMaxSize()) {
            LivingArtworkBackground(palette = state.activePalette)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = if (g.isDark) 0.24f else 0.04f),
                                Color.Black.copy(alpha = if (g.isDark) 0.58f else 0.14f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClose() },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(g.textPrimary.copy(alpha = 0.42f))
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassBadge(text = "Offline · Local")
                        GlassBadge(text = "Done")
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (state.playerSheetMode) {
                        PlayerSheetMode.ARTWORK -> {
                            ArtworkTile(
                                artUri = track.albumArtUri,
                                palette = state.activePalette,
                                cornerRadius = 34.dp,
                                largeFallback = true,
                                modifier = Modifier
                                    .size(286.dp)
                                    .scale(artScale)
                            )
                        }
                        PlayerSheetMode.LYRICS -> {
                            OfflineLyricsView(
                                state = state,
                                onSeek = onSeek,
                                onImportLrc = onImportLrc
                            )
                        }
                        PlayerSheetMode.QUEUE -> {
                            QueueListView(state = state, onPlayQueueIndex = onPlayQueueIndex)
                        }
                        PlayerSheetMode.INFO -> {
                            AudioInfoView(track = track)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = g.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} — ${track.album}", color = g.textMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    LiquidGlassCard(
                        shape = CircleShape,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onToggleFavorite() }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) Color(0xFFFB7185) else g.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Slider(
                    value = state.positionMs.toFloat().coerceIn(0f, dur.toFloat()),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..dur.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = g.textPrimary,
                        activeTrackColor = g.textPrimary,
                        inactiveTrackColor = g.textPrimary.copy(alpha = 0.22f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formatTimeMs(state.positionMs), color = g.textMuted, fontSize = 12.sp)
                    GlassBadge(
                        text = track.qualityDetail,
                        modifier = Modifier.clickable { onSetMode(PlayerSheetMode.INFO) }
                    )
                    Text(formatTimeMs(dur), color = g.textMuted, fontSize = 12.sp)
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (state.shuffleEnabled) g.accent else g.textMuted)
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = g.textPrimary, modifier = Modifier.size(34.dp))
                    }
                    LiquidGlassCard(
                        shape = CircleShape,
                        strong = true,
                        modifier = Modifier
                            .size(68.dp)
                            .clickable { onTogglePlay() }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = g.textPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = g.textPrimary, modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) g.accent else g.textMuted
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModePill("Lyrics", state.playerSheetMode == PlayerSheetMode.LYRICS, Modifier.weight(1f)) { onSetMode(PlayerSheetMode.LYRICS) }
                    ModePill("Queue", state.playerSheetMode == PlayerSheetMode.QUEUE, Modifier.weight(1f)) { onSetMode(PlayerSheetMode.QUEUE) }
                    ModePill("Info", state.playerSheetMode == PlayerSheetMode.INFO, Modifier.weight(1f)) { onSetMode(PlayerSheetMode.INFO) }
                }
            }
        }
    }
}

@Composable
private fun ModePill(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val g = LocalLiquidGlass.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) g.activePill else g.chipBackground)
            .border(1.dp, if (active) g.specularTop else g.specularMid, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = g.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfflineLyricsView(
    state: LumaUiState,
    onSeek: (Long) -> Unit,
    onImportLrc: () -> Unit
) {
    val g = LocalLiquidGlass.current
    val lines = state.currentLyrics
    val activeIdx = lines.indexOfLast { state.positionMs >= it.startMs }.coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Offline Synced Lyrics", color = g.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            GlassBadge(
                text = "Import .lrc",
                modifier = Modifier.clickable { onImportLrc() }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (lines.isEmpty()) {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = g.accent, modifier = Modifier.size(32.dp))
                    Text("No .lrc Lyrics Attached", color = g.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Place a matching .lrc file beside your song or import one from storage to enable word-synced playback.",
                        color = g.textMuted,
                        fontSize = 12.sp
                    )
                    Button(onClick = onImportLrc) { Text("Import .lrc File") }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(lines) { li, line ->
                    val isActive = li == activeIdx
                    val isPast = li < activeIdx
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeek(line.startMs) },
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        line.words.forEach { w ->
                            val isCurrentWord = isActive && state.positionMs in w.startMs..w.endMs
                            val wordColor = when {
                                isCurrentWord -> g.textPrimary
                                isPast || (isActive && state.positionMs > w.endMs) -> g.textPrimary.copy(alpha = 0.85f)
                                isActive -> g.textPrimary.copy(alpha = 0.48f)
                                else -> g.textMuted.copy(alpha = 0.38f)
                            }
                            Text(
                                text = w.text,
                                color = wordColor,
                                fontSize = if (isActive) 22.sp else 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueListView(state: LumaUiState, onPlayQueueIndex: (Int) -> Unit) {
    val g = LocalLiquidGlass.current
    val queue = state.queueTracks
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Up Next — Gapless Queue (${queue.size})", color = g.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(queue) { idx, track ->
                val isCurrent = track.id == state.currentTrackId
                LiquidGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    strong = isCurrent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayQueueIndex(idx) }
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        ArtworkTile(
                            artUri = track.albumArtUri,
                            palette = track.fallbackPalette,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = g.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = g.textMuted, fontSize = 11.sp, maxLines = 1)
                        }
                        Text(formatTimeMs(track.durationMs), color = g.textMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioInfoView(track: Track) {
    val g = LocalLiquidGlass.current
    val sizeMb = "%.2f MB".format(track.sizeBytes / (1024f * 1024f))
    LiquidGlassCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Audio File Info", color = g.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            InfoRow("Format", track.qualityDetail)
            HorizontalDivider(color = g.specularMid)
            InfoRow("Bitrate", track.bitrateKbps?.let { "$it kbps" } ?: "Unknown")
            HorizontalDivider(color = g.specularMid)
            InfoRow("Sample Rate", track.sampleRateHz?.let { "${it} Hz" } ?: "Unknown")
            HorizontalDivider(color = g.specularMid)
            InfoRow("MIME Type", track.mimeType.ifBlank { "audio/*" })
            HorizontalDivider(color = g.specularMid)
            InfoRow("File Size", sizeMb)
            if (!track.filePath.isNullOrBlank()) {
                HorizontalDivider(color = g.specularMid)
                InfoRow("Location", track.filePath)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val g = LocalLiquidGlass.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = g.textMuted, fontSize = 12.sp)
        Spacer(Modifier.width(12.dp))
        Text(value, color = g.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
