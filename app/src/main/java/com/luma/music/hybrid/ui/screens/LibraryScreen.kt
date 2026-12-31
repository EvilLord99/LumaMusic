package com.luma.music.hybrid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luma.music.hybrid.model.LibraryTab
import com.luma.music.hybrid.model.Track
import com.luma.music.hybrid.player.LumaUiState
import com.luma.music.hybrid.ui.components.ArtworkTile
import com.luma.music.hybrid.ui.components.GlassBadge
import com.luma.music.hybrid.ui.components.LiquidGlassCard
import com.luma.music.hybrid.ui.components.formatTimeMs
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass

@Composable
fun LibraryScreen(
    state: LumaUiState,
    onSelectLibraryTab: (LibraryTab) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onToggleTrackInPlaylist: (String, String) -> Unit
) {
    val g = LocalLiquidGlass.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreatePlaylist(name)
                    showCreateDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    addToPlaylistTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTrack = null },
            title = { Text("Add \"${track.title}\" to playlist") },
            text = {
                if (state.playlists.isEmpty()) {
                    Text("Create a playlist first in the Playlists tab.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.playlists.forEach { pl ->
                            val included = track.id in pl.trackIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleTrackInPlaylist(pl.id, track.id) }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, fontWeight = FontWeight.SemiBold)
                                Text(if (included) "Added ✓" else "Add", fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addToPlaylistTrack = null }) { Text("Done") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 184.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", color = g.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                GlassBadge(text = "${state.tracks.size} songs")
            }
        }

        // Segmented Liquid Glass switcher
        item {
            LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LibraryTab.values().forEach { tab ->
                        val active = state.libraryTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) g.activePill else Color.Transparent)
                                .clickable { onSelectLibraryTab(tab) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab.label,
                                color = if (active) g.textPrimary else g.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (state.libraryTab) {
            LibraryTab.TRACKS -> {
                items(state.tracks, key = { it.id }) { track ->
                    val isCurrent = track.id == state.currentTrackId
                    LiquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        strong = isCurrent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayTrack(track, state.tracks) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkTile(
                                artUri = track.albumArtUri,
                                palette = track.fallbackPalette,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        track.title,
                                        color = g.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (track.id in state.favorites) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFFB7185), modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    "${track.artist} · ${formatTimeMs(track.durationMs)}",
                                    color = g.textMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { addToPlaylistTrack = track },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = g.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            LibraryTab.ALBUMS -> {
                val albums = state.tracks.groupBy { it.album }.entries.toList()
                items(albums, key = { it.key }) { (albumName, tracks) ->
                    val lead = tracks.first()
                    LiquidGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayTrack(lead, tracks) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkTile(
                                artUri = lead.albumArtUri,
                                palette = lead.fallbackPalette,
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(albumName, color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${lead.artist} · ${tracks.size} tracks", color = g.textMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            LibraryTab.ARTISTS -> {
                val artists = state.tracks.groupBy { it.artist }.entries.toList()
                items(artists, key = { it.key }) { (artistName, tracks) ->
                    val lead = tracks.first()
                    LiquidGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayTrack(lead, tracks) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkTile(
                                artUri = lead.albumArtUri,
                                palette = lead.fallbackPalette,
                                cornerRadius = 27.dp,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(artistName, color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tracks.size} songs · ${tracks.map { it.album }.distinct().size} albums", color = g.textMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCreateDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = g.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Create Offline Playlist", color = g.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (state.playlists.isEmpty()) {
                    item {
                        LiquidGlassCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No playlists yet. Create one above and add tracks via the playlist icon.",
                                color = g.textMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.playlists, key = { it.id }) { pl ->
                        val plTracks = pl.trackIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                        LiquidGlassCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { plTracks.firstOrNull()?.let { onPlayTrack(it, plTracks) } }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(pl.name, color = g.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(2.dp))
                                    Text("${plTracks.size} tracks", color = g.textMuted, fontSize = 12.sp)
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = g.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
