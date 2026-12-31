package com.luma.music.hybrid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luma.music.hybrid.model.Track
import com.luma.music.hybrid.player.LumaUiState
import com.luma.music.hybrid.ui.components.ArtworkTile
import com.luma.music.hybrid.ui.components.GlassBadge
import com.luma.music.hybrid.ui.components.LiquidGlassCard
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass

@Composable
fun SearchScreen(
    state: LumaUiState,
    onQueryChange: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit
) {
    val g = LocalLiquidGlass.current
    var category by remember { mutableStateOf<String?>(null) }

    val q = state.searchQuery.trim().lowercase()
    val baseList = when (category) {
        "Lossless" -> state.tracks.filter { it.isLossless }
        "Favorites" -> state.tracks.filter { it.id in state.favorites }
        "Recent" -> state.tracks.sortedByDescending { it.dateAddedSec }
        "Long" -> state.tracks.filter { it.durationMs >= 240_000L }
        else -> state.tracks
    }
    val results = if (q.isEmpty()) baseList else baseList.filter {
        "${it.title} ${it.artist} ${it.album}".lowercase().contains(q)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 184.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Search", color = g.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Instant offline search across your device library", color = g.textMuted, fontSize = 12.sp)
        }

        item {
            LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = g.textMuted, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text("Songs, artists, albums...", color = g.textDim, fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = g.textPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(g.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.searchQuery.isNotEmpty() || category != null) {
                        IconButton(
                            onClick = {
                                onQueryChange("")
                                category = null
                            },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = g.textMuted)
                        }
                    }
                }
            }
        }

        // Functional clickable smart filter cards
        if (q.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SmartFilterCard(
                            title = "Lossless & Hi-Res",
                            subtitle = "${state.tracks.count { it.isLossless }} tracks",
                            selected = category == "Lossless",
                            c1 = Color(0xFF6366F1),
                            c2 = Color(0xFF8B5CF6),
                            modifier = Modifier.weight(1f)
                        ) { category = if (category == "Lossless") null else "Lossless" }
                        SmartFilterCard(
                            title = "Favorites",
                            subtitle = "${state.favorites.size} saved",
                            selected = category == "Favorites",
                            c1 = Color(0xFFF43F5E),
                            c2 = Color(0xFFF97316),
                            modifier = Modifier.weight(1f)
                        ) { category = if (category == "Favorites") null else "Favorites" }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SmartFilterCard(
                            title = "Recently Added",
                            subtitle = "Newest files",
                            selected = category == "Recent",
                            c1 = Color(0xFF0EA5E9),
                            c2 = Color(0xFF14B8A6),
                            modifier = Modifier.weight(1f)
                        ) { category = if (category == "Recent") null else "Recent" }
                        SmartFilterCard(
                            title = "Extended Cuts",
                            subtitle = "4+ minutes",
                            selected = category == "Long",
                            c1 = Color(0xFF10B981),
                            c2 = Color(0xFF06B6D4),
                            modifier = Modifier.weight(1f)
                        ) { category = if (category == "Long") null else "Long" }
                    }
                }
            }
        }

        item {
            val heading = when {
                q.isNotEmpty() -> "MATCHES (${results.size})"
                category != null -> "${category!!.uppercase()} (${results.size})"
                else -> "ALL TRACKS (${results.size})"
            }
            Text(heading, color = g.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        if (results.isEmpty()) {
            item {
                LiquidGlassCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No matching local tracks found.",
                        color = g.textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(results, key = { it.id }) { track ->
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(track, results) }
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
                                "${track.artist} · ${track.album}",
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

@Composable
private fun SmartFilterCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    c1: Color,
    c2: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(c1, c2)))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                shape = shape
            )
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Column {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
        }
    }
}
