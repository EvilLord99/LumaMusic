package com.luma.music.hybrid

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luma.music.hybrid.model.AppTab
import com.luma.music.hybrid.model.PlayerSheetMode
import com.luma.music.hybrid.player.PlayerViewModel
import com.luma.music.hybrid.ui.components.FloatingLiquidNavBar
import com.luma.music.hybrid.ui.components.FloatingMiniPlayer
import com.luma.music.hybrid.ui.components.LiquidGlassCard
import com.luma.music.hybrid.ui.components.LivingArtworkBackground
import com.luma.music.hybrid.ui.components.LumaSplashOverlay
import com.luma.music.hybrid.ui.screens.HomeScreen
import com.luma.music.hybrid.ui.screens.LibraryScreen
import com.luma.music.hybrid.ui.screens.NowPlayingOverlay
import com.luma.music.hybrid.ui.screens.SearchScreen
import com.luma.music.hybrid.ui.screens.SettingsScreen
import com.luma.music.hybrid.ui.theme.LocalLiquidGlass
import com.luma.music.hybrid.ui.theme.LumaMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumaOfflineRoot()
        }
    }
}

@Composable
private fun LumaOfflineRoot(vm: PlayerViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsState()
    var showSplash by remember { mutableStateOf(true) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.onPermissionResult(granted)
    }

    val lrcPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importLrcForCurrentTrack(uri)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        vm.onPermissionResult(granted)
    }

    LumaMusicTheme(darkTheme = state.isDarkTheme) {
        val g = LocalLiquidGlass.current

        Box(modifier = Modifier.fillMaxSize()) {
            LivingArtworkBackground(palette = state.activePalette)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Crossfade(targetState = state.activeTab, label = "tabCrossfade") { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            onSelectFilter = vm::setHomeFilter,
                            onPlayTrack = { track, list -> vm.playTrackInList(track.id, list, openSheet = true) },
                            onOpenNowPlaying = { vm.openPlayer(PlayerSheetMode.ARTWORK) },
                            onRequestPermission = { permissionLauncher.launch(audioPermission) },
                            onRescan = vm::scanDeviceLibrary
                        )
                        AppTab.SEARCH -> SearchScreen(
                            state = state,
                            onQueryChange = vm::updateSearchQuery,
                            onPlayTrack = { track, list -> vm.playTrackInList(track.id, list, openSheet = true) }
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            state = state,
                            onSelectLibraryTab = vm::setLibraryTab,
                            onPlayTrack = { track, list -> vm.playTrackInList(track.id, list, openSheet = true) },
                            onCreatePlaylist = vm::createPlaylist,
                            onDeletePlaylist = vm::deletePlaylist,
                            onToggleTrackInPlaylist = vm::toggleTrackInPlaylist
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onSelectPreset = vm::selectEqPreset,
                            onEqBandChange = vm::setEqBand,
                            onBassBoostChange = vm::setBassBoost,
                            onSpeedChange = vm::setPlaybackSpeed,
                            onSleepTimerMinutes = vm::setSleepTimerMinutes,
                            onSleepAtTrackEnd = vm::setSleepAtTrackEnd,
                            onToggleTheme = vm::toggleTheme,
                            onRescanLibrary = vm::scanDeviceLibrary
                        )
                    }
                }
            }

            state.statusBanner?.let { msg ->
                LiquidGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    strong = true,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 20.dp, end = 20.dp)
                        .clickable { vm.dismissBanner() }
                ) {
                    Text(
                        text = msg,
                        color = g.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                state.currentTrack?.let { active ->
                    FloatingMiniPlayer(
                        track = active,
                        palette = state.activePalette,
                        isPlaying = state.isPlaying,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        onOpenPlayer = { vm.openPlayer() },
                        onTogglePlay = vm::togglePlayPause,
                        onNext = vm::nextTrack
                    )
                    Spacer(Modifier.height(10.dp))
                }
                FloatingLiquidNavBar(
                    activeTab = state.activeTab,
                    onSelectTab = vm::selectTab
                )
            }

            NowPlayingOverlay(
                state = state,
                onClose = vm::closePlayer,
                onTogglePlay = vm::togglePlayPause,
                onNext = vm::nextTrack,
                onPrevious = vm::previousTrack,
                onSeek = vm::seekTo,
                onToggleShuffle = vm::toggleShuffle,
                onCycleRepeat = vm::cycleRepeatMode,
                onToggleFavorite = { vm.toggleFavorite() },
                onSetMode = vm::setPlayerMode,
                onImportLrc = { lrcPickerLauncher.launch(arrayOf("*/*")) },
                onPlayQueueIndex = vm::playQueueIndex
            )

            // iOS-style Liquid Glass Opening Splash Animation
            LumaSplashOverlay(
                visible = showSplash,
                onFinished = { showSplash = false }
            )
        }
    }
}
