package com.luma.music.hybrid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luma.music.hybrid.model.Track
import com.luma.music.hybrid.player.LumaUiState
import com.luma.music.hybrid.ui.components.ArtworkTile
import com.luma.music.hybrid.ui.components.GlassBadge
import com.luma.music.hybrid.ui.components.LiquidGlassCard
import com.luma.music.hybrid.ui.components.formatTimeMs
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass

@Composable
fun HomeScreen(
    state: LumaUiState,
    onSelectFilter: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit
) {
    val g = LocalLiquidGlass.current
    val filters = listOf("All", "Lossless", "Favorites", "Recent")

    val filtered = when (state.homeFilter) {
        "Lossless" -> state.tracks.filter { it.isLossless }
        "Favorites" -> state.tracks.filter { it.id in state.favorites }
        "Recent" -> state.stats.recentTrackIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
        else -> state.tracks
    }

    val recentTracks = state.stats.recentTrackIds
        .mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
        .take(10)

    val active = state.currentTrack

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 184.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("100% Offline", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Luma Music",
                        color = g.textPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                }
                if (state.hasPermission) {
                    LiquidGlassCard(
                        shape = CircleShape,
                        modifier = Modifier.clickable { onRescan() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", tint = g.textPrimary, modifier = Modifier.size(15.dp))
                            Text("${state.tracks.size}", color = g.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    GlassBadge(text = "No Internet")
                }
            }
        }

        // Real onboarding state when no permission or no audio found yet
        if (!state.hasPermission || state.tracks.isEmpty()) {
            item {
                LiquidGlassCard(shape = RoundedCornerShape(28.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (!state.hasPermission) Icons.Rounded.Shield else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = g.accent,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (!state.hasPermission) "Private Offline Library" else "No Local Music Found",
                            color = g.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (!state.hasPermission) {
                                "Luma Music has zero internet permissions. Grant local audio access to scan songs stored on your device."
                            } else {
                                "Add MP3, FLAC, WAV, or M4A files to your device Music folder, then tap Rescan."
                            },
                            color = g.textMuted,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(onClick = if (!state.hasPermission) onRequestPermission else onRescan) {
                            Text(if (!state.hasPermission) "Grant Audio Access" else "Rescan Device")
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // Real filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { chip ->
                    val selected = state.homeFilter == chip
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) g.activePill else g.chipBackground)
                            .border(1.dp, if (selected) g.specularTop else g.specularMid, CircleShape)
                            .clickable { onSelectFilter(chip) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = chip,
                            color = if (selected) g.textPrimary else g.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Active Now Playing Hero Card
        if (active != null) {
            val dur = state.durationMs.takeIf { it > 0L } ?: active.durationMs.coerceAtLeast(1L)
            val progress = (state.positionMs.toFloat() / dur).coerceIn(0f, 1f)
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNowPlaying() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(
                            artUri = active.albumArtUri,
                            palette = state.activePalette,
                            badge = active.badge.label,
                            cornerRadius = 18.dp,
                            modifier = Modifier.size(82.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            GlassBadge(text = "Continue Listening", color = g.accentSoft)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                active.title,
                                color = g.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${active.artist} — ${active.album}",
                                color = g.textMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(g.textPrimary.copy(alpha = 0.16f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progress)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(g.textPrimary)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(formatTimeMs(state.positionMs), color = g.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Filtered Track Shelf
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when (state.homeFilter) {
                        "Lossless" -> "Lossless & Hi-Res"
                        "Favorites" -> "Your Favorites"
                        "Recent" -> "Recently Played"
                        else -> "Recently Added"
                    },
                    color = g.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text("${filtered.size} tracks", color = g.textMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                LiquidGlassCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No tracks match \"${state.homeFilter}\" yet.",
                        color = g.textMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filtered.take(15), key = { it.id }) { track ->
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .clickable { onPlayTrack(track, filtered) }
                        ) {
                            ArtworkTile(
                                artUri = track.albumArtUri,
                                palette = track.fallbackPalette,
                                badge = track.badge.label,
                                cornerRadius = 22.dp,
                                modifier = Modifier.size(138.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                track.title,
                                color = g.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                track.artist,
                                color = g.textMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Jump Back In (real play history)
        if (recentTracks.isNotEmpty() && state.homeFilter != "Recent") {
            item {
                Text("Jump Back In", color = g.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            items(recentTracks.take(5), key = { "recent-${it.id}" }) { track ->
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(track, recentTracks) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(
                            artUri = track.albumArtUri,
                            palette = track.fallbackPalette,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                track.title,
                                color = g.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${track.artist} · ${formatTimeMs(track.durationMs)}",
                                color = g.textMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GlassBadge(text = track.badge.label)
                    }
                }
            }
        }
    }
}
