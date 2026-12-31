package com.luma.music.hybrid.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luma.music.hybrid.model.EqPreset
import com.luma.music.hybrid.player.LumaUiState
import com.luma.music.hybrid.ui.components.GlassBadge
import com.luma.music.hybrid.ui.components.LiquidGlassCard
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass

private const val RELEASES_URL = "https://github.com/EvilLord99/LumaMusic/releases"

@Composable
fun SettingsScreen(
    state: LumaUiState,
    onSelectPreset: (String, List<Int>) -> Unit,
    onEqBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimerMinutes: (Int?) -> Unit,
    onSleepAtTrackEnd: () -> Unit,
    onToggleTheme: () -> Unit,
    onRescanLibrary: () -> Unit
) {
    val g = LocalLiquidGlass.current
    val context = LocalContext.current
    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6k", "14k")
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val timerOptions = listOf(null, 15, 30, 45, 60)

    var showUpdateDialog by remember { mutableStateOf(false) }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("Check for Updates") },
            text = {
                Text(
                    "Luma Music v1.0.0-offline is 100% offline with zero internet permissions. " +
                        "You can check for newer APK releases on GitHub using your browser."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showUpdateDialog = false
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))
                        context.startActivity(intent)
                    }
                }) {
                    Text("Open Releases")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text("Close") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 184.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Settings", color = g.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Audio, equalizer, library & about", color = g.textMuted, fontSize = 12.sp)
                }
                GlassBadge(text = "Gapless On", color = Color(0xFF10B981).copy(alpha = 0.22f))
            }
        }

        // AUDIO — EQUALIZER & BASS BOOST
        item { SectionLabel("AUDIO & EQUALIZER") }
        item {
            LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("5-Band Equalizer", color = g.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(state.eqPresetName, color = g.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqPreset.all.forEach { preset ->
                            val active = state.eqPresetName == preset.name
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) g.activePill else g.chipBackground)
                                    .border(1.dp, if (active) g.specularTop else g.specularMid, CircleShape)
                                    .clickable { onSelectPreset(preset.name, preset.bandsDb) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(preset.name, color = if (active) g.textPrimary else g.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        bandLabels.forEachIndexed { idx, freq ->
                            val db = state.eqBandsDb.getOrElse(idx) { 0 }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(freq, color = g.textMuted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(0.16f))
                                Slider(
                                    value = db.toFloat(),
                                    onValueChange = { onEqBandChange(idx, it.toInt()) },
                                    valueRange = -10f..10f,
                                    colors = SliderDefaults.colors(thumbColor = g.accent, activeTrackColor = g.accent),
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${if (db > 0) "+" else ""}${db}dB", color = g.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(0.18f))
                            }
                        }
                    }

                    HorizontalDivider(color = g.specularMid)
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bass Boost", color = g.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${state.bassBoostPercent}%", color = g.textMuted, fontSize = 12.sp)
                        }
                        Slider(
                            value = state.bassBoostPercent.toFloat(),
                            onValueChange = { onBassBoostChange(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(thumbColor = g.accent, activeTrackColor = g.accent)
                        )
                    }
                }
            }
        }

        // PLAYBACK CONTROLS
        item { SectionLabel("PLAYBACK") }
        item {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Playback Speed", color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        speeds.forEach { spd ->
                            val active = state.playbackSpeed == spd
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) g.activePill else g.chipBackground)
                                    .border(1.dp, if (active) g.specularTop else g.specularMid, RoundedCornerShape(12.dp))
                                    .clickable { onSpeedChange(spd) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${spd}×", color = g.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    HorizontalDivider(color = g.specularMid)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sleep Timer", color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        val label = when {
                            state.sleepAtTrackEnd -> "End of track"
                            state.sleepTimerMinutesLeft != null -> "${state.sleepTimerMinutesLeft}m left"
                            else -> "Off"
                        }
                        Text(label, color = g.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timerOptions.forEach { mins ->
                            val active = !state.sleepAtTrackEnd &&
                                ((mins == null && state.sleepTimerMinutesLeft == null) ||
                                    (mins != null && state.sleepTimerMinutesLeft == mins))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) g.activePill else g.chipBackground)
                                    .border(1.dp, if (active) g.specularTop else g.specularMid, CircleShape)
                                    .clickable { onSleepTimerMinutes(mins) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(mins?.let { "${it}m" } ?: "Off", color = g.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (state.sleepAtTrackEnd) g.activePill else g.chipBackground)
                                .border(1.dp, if (state.sleepAtTrackEnd) g.specularTop else g.specularMid, CircleShape)
                                .clickable { onSleepAtTrackEnd() }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("Track End", color = g.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // APPEARANCE & LIBRARY
        item { SectionLabel("APPEARANCE & LIBRARY") }
        item {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Dark Matte Glass", color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Switch between Dark Matte & Light Glass", color = g.textMuted, fontSize = 11.sp)
                        }
                        Switch(checked = state.isDarkTheme, onCheckedChange = { onToggleTheme() })
                    }
                    HorizontalDivider(color = g.specularMid)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRescanLibrary() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = g.textPrimary, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Rescan Local Music", color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("${state.tracks.size} indexed tracks on device", color = g.textMuted, fontSize = 11.sp)
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = g.textMuted)
                    }
                    HorizontalDivider(color = g.specularMid)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBox("Plays", state.stats.totalPlays.toString(), Modifier.weight(1f))
                        StatBox("Minutes", state.stats.totalMinutes.toString(), Modifier.weight(1f))
                        StatBox("Lossless", "${state.stats.losslessPercent}%", Modifier.weight(1f))
                    }
                }
            }
        }

        // ABOUT
        item { SectionLabel("ABOUT") }
        item {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF6D28D9), Color(0xFFEC4899), Color(0xFF0EA5E9))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Luma Music", color = g.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Version 1.0.0-offline · Zero Internet", color = g.textMuted, fontSize = 12.sp)
                        }
                    }

                    HorizontalDivider(color = g.specularMid)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Built by", color = g.textMuted, fontSize = 13.sp)
                        Text("EvilLord Satya", color = g.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = g.specularMid)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showUpdateDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = g.accent, modifier = Modifier.size(19.dp))
                            Column {
                                Text("Check for Updates", color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("View latest releases on GitHub", color = g.textMuted, fontSize = 11.sp)
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = g.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val g = LocalLiquidGlass.current
    Text(
        text = text,
        color = g.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    val g = LocalLiquidGlass.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(g.chipBackground)
            .border(1.dp, g.specularMid, RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = g.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = g.textMuted, fontSize = 11.sp)
    }
}
