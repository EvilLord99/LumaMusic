package com.luma.music.hybrid.player

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.luma.music.hybrid.data.LocalMediaScanner
import com.luma.music.hybrid.data.LyricsLoader
import com.luma.music.hybrid.data.OfflineStore
import com.luma.music.hybrid.model.AppTab
import com.luma.music.hybrid.model.LibraryTab
import com.luma.music.hybrid.model.LyricLine
import com.luma.music.hybrid.model.PlayerSheetMode
import com.luma.music.hybrid.model.Playlist
import com.luma.music.hybrid.model.RealListeningStats
import com.luma.music.hybrid.model.SavedAudioSettings
import com.luma.music.hybrid.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LumaUiState(
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val isDarkTheme: Boolean = true,
    val activeTab: AppTab = AppTab.HOME,
    val homeFilter: String = "All",
    val libraryTab: LibraryTab = LibraryTab.TRACKS,
    val searchQuery: String = "",
    val tracks: List<Track> = emptyList(),
    val queueTrackIds: List<String> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val currentTrackId: String? = null,
    val activePalette: List<Color> = listOf(Color(0xFF7C3AED), Color(0xFF0EA5E9), Color(0xFFEC4899)),
    val currentLyrics: List<LyricLine> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playerSheetOpen: Boolean = false,
    val playerSheetMode: PlayerSheetMode = PlayerSheetMode.ARTWORK,
    val eqPresetName: String = "Flat",
    val eqBandsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostPercent: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerMinutesLeft: Int? = null,
    val sleepAtTrackEnd: Boolean = false,
    val stats: RealListeningStats = RealListeningStats(),
    val statusBanner: String? = null
) {
    val currentTrack: Track?
        get() = tracks.firstOrNull { it.id == currentTrackId }

    val queueTracks: List<Track>
        get() {
            val map = tracks.associateBy { it.id }
            return queueTrackIds.mapNotNull { map[it] }
        }
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val store = OfflineStore(application)
    private val scanner = LocalMediaScanner(application)
    private val lyricsLoader = LyricsLoader(application, store)

    private var mediaController: MediaController? = null
    private var lastRecordedTrackId: String? = null
    private var accumulatedListenMs: Long = 0L
    private var sleepDeadlineMs: Long? = null

    private val _uiState = MutableStateFlow(LumaUiState())
    val uiState: StateFlow<LumaUiState> = _uiState.asStateFlow()

    init {
        val settings = store.loadSettings()
        PlaybackAudioBridge.applyBandsDb(settings.eqBandsDb)
        PlaybackAudioBridge.applyBassStrength(settings.bassBoostPercent)

        _uiState.update {
            it.copy(
                isDarkTheme = settings.isDarkTheme,
                eqPresetName = settings.eqPresetName,
                eqBandsDb = settings.eqBandsDb,
                bassBoostPercent = settings.bassBoostPercent,
                playbackSpeed = settings.playbackSpeed,
                favorites = store.loadFavorites(),
                playlists = store.loadPlaylists(),
                stats = store.loadStats()
            )
        }
        connectMediaController()
        startTickerLoop()
    }

    private fun connectMediaController() {
        val token = SessionToken(app, ComponentName(app, LumaPlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.setPlaybackSpeed(_uiState.value.playbackSpeed)
                    controller.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            _uiState.update { it.copy(isPlaying = isPlaying) }
                        }

                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            if (_uiState.value.sleepAtTrackEnd && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                                controller.pause()
                                _uiState.update { it.copy(sleepAtTrackEnd = false, statusBanner = "Sleep timer paused playback") }
                            }
                            val newId = mediaItem?.mediaId ?: return
                            onActiveTrackChanged(newId)
                        }

                        override fun onRepeatModeChanged(repeatMode: Int) {
                            _uiState.update { it.copy(repeatMode = repeatMode) }
                        }

                        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                            _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
                        }
                    })
                    val currentId = controller.currentMediaItem?.mediaId
                    if (currentId != null) {
                        onActiveTrackChanged(currentId)
                    }
                    _uiState.update {
                        it.copy(
                            isPlaying = controller.isPlaying,
                            repeatMode = controller.repeatMode,
                            shuffleEnabled = controller.shuffleModeEnabled
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(app)
        )
    }

    private fun startTickerLoop() {
        viewModelScope.launch {
            while (true) {
                delay(500L)
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _uiState.value.currentTrack?.durationMs ?: 0L
                    _uiState.update { it.copy(positionMs = pos, durationMs = dur) }

                    // Track real listening minutes while actually playing
                    if (controller.isPlaying) {
                        accumulatedListenMs += 500L
                        if (accumulatedListenMs >= 60_000L) {
                            accumulatedListenMs -= 60_000L
                            incrementListenMinute()
                        }
                    }
                }

                // Check Sleep Timer
                val deadline = sleepDeadlineMs
                if (deadline != null) {
                    val remainingMs = deadline - System.currentTimeMillis()
                    if (remainingMs <= 0L) {
                        sleepDeadlineMs = null
                        mediaController?.pause()
                        _uiState.update {
                            it.copy(sleepTimerMinutesLeft = null, statusBanner = "Sleep timer paused playback")
                        }
                    } else {
                        val mins = ((remainingMs + 59_999L) / 60_000L).toInt()
                        if (_uiState.value.sleepTimerMinutesLeft != mins) {
                            _uiState.update { it.copy(sleepTimerMinutesLeft = mins) }
                        }
                    }
                }
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasPermission = granted) }
        if (granted) scanDeviceLibrary()
    }

    fun scanDeviceLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val scanned = scanner.scanTracks()
            _uiState.update { state ->
                val queue = state.queueTrackIds.ifEmpty { scanned.map { it.id } }
                state.copy(
                    tracks = scanned,
                    queueTrackIds = queue,
                    isScanning = false,
                    statusBanner = if (scanned.isNotEmpty()) "Found ${scanned.size} local tracks" else null
                )
            }
        }
    }

    private fun onActiveTrackChanged(trackId: String) {
        val track = _uiState.value.tracks.firstOrNull { it.id == trackId } ?: return
        _uiState.update { it.copy(currentTrackId = track.id, durationMs = track.durationMs) }

        if (lastRecordedTrackId != track.id) {
            lastRecordedTrackId = track.id
            recordTrackPlay(track)
        }

        // Load offline lyrics & dynamic palette + exact audio sample rate
        viewModelScope.launch {
            val lyrics = lyricsLoader.loadLyricsFor(track)
            val palette = extractPaletteFromArt(track)
            val (kbps, sampleRate) = lyricsLoader.readAudioTechInfo(track)
            _uiState.update { state ->
                val updatedTracks = state.tracks.map { t ->
                    if (t.id == track.id) t.copy(bitrateKbps = kbps, sampleRateHz = sampleRate) else t
                }
                state.copy(
                    tracks = updatedTracks,
                    currentLyrics = if (state.currentTrackId == track.id) lyrics else state.currentLyrics,
                    activePalette = if (state.currentTrackId == track.id) palette else state.activePalette
                )
            }
        }
    }

    private suspend fun extractPaletteFromArt(track: Track): List<Color> = withContext(Dispatchers.IO) {
        val artUri = track.albumArtUri ?: return@withContext track.fallbackPalette
        runCatching {
            app.contentResolver.openInputStream(Uri.parse(artUri))?.use { input ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                val bmp: Bitmap = BitmapFactory.decodeStream(input, null, opts) ?: return@withContext track.fallbackPalette
                val palette = Palette.from(bmp).generate()
                bmp.recycle()
                val c1 = palette.vibrantSwatch?.rgb?.let { Color(it) } ?: track.fallbackPalette[0]
                val c2 = palette.lightVibrantSwatch?.rgb?.let { Color(it) }
                    ?: palette.dominantSwatch?.rgb?.let { Color(it) } ?: track.fallbackPalette[1]
                val c3 = palette.darkVibrantSwatch?.rgb?.let { Color(it) }
                    ?: palette.mutedSwatch?.rgb?.let { Color(it) } ?: track.fallbackPalette[2]
                listOf(c1, c2, c3)
            } ?: track.fallbackPalette
        }.getOrDefault(track.fallbackPalette)
    }

    private fun recordTrackPlay(track: Track) {
        val cur = _uiState.value.stats
        val newCounts = cur.playCountsByTrackId.toMutableMap()
        newCounts[track.id] = (newCounts[track.id] ?: 0) + 1
        val newRecent = (listOf(track.id) + cur.recentTrackIds.filterNot { it == track.id }).take(30)
        val updated = cur.copy(
            totalPlays = cur.totalPlays + 1,
            losslessPlays = cur.losslessPlays + if (track.isLossless) 1 else 0,
            playCountsByTrackId = newCounts,
            recentTrackIds = newRecent
        )
        store.saveStats(updated)
        _uiState.update { it.copy(stats = updated) }
    }

    private fun incrementListenMinute() {
        val cur = _uiState.value.stats
        val updated = cur.copy(totalMinutes = cur.totalMinutes + 1)
        store.saveStats(updated)
        _uiState.update { it.copy(stats = updated) }
    }

    fun playTrackInList(trackId: String, queueSource: List<Track> = _uiState.value.tracks, openSheet: Boolean = true) {
        val controller = mediaController ?: return
        val index = queueSource.indexOfFirst { it.id == trackId }
        if (index < 0) return

        val mediaItems = queueSource.map { t ->
            MediaItem.Builder()
                .setMediaId(t.id)
                .setUri(Uri.parse(t.contentUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .setAlbumTitle(t.album)
                        .setArtworkUri(t.albumArtUri?.let { Uri.parse(it) })
                        .build()
                )
                .build()
        }
        controller.setMediaItems(mediaItems, index, 0L)
        controller.prepare()
        controller.play()

        _uiState.update {
            it.copy(
                queueTrackIds = queueSource.map { t -> t.id },
                currentTrackId = trackId,
                playerSheetOpen = openSheet || it.playerSheetOpen
            )
        }
        onActiveTrackChanged(trackId)
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun nextTrack() {
        mediaController?.seekToNextMediaItem()
    }

    fun previousTrack() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4_000L) controller.seekTo(0L)
        else controller.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleFavorite(trackId: String? = _uiState.value.currentTrackId) {
        val id = trackId ?: return
        val next = _uiState.value.favorites.toMutableSet().apply {
            if (!add(id)) remove(id)
        }
        store.saveFavorites(next)
        _uiState.update { it.copy(favorites = next) }
    }

    fun importLrcForCurrentTrack(uri: Uri) {
        val track = _uiState.value.currentTrack ?: return
        viewModelScope.launch {
            val parsed = lyricsLoader.importLrcFromUri(track, uri)
            if (parsed.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        currentLyrics = parsed,
                        playerSheetMode = PlayerSheetMode.LYRICS,
                        statusBanner = "Imported ${parsed.size} synced lyric lines"
                    )
                }
            } else {
                _uiState.update { it.copy(statusBanner = "No timestamped [mm:ss] lines found in file") }
            }
        }
    }

    // Playlists
    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val next = _uiState.value.playlists + Playlist(
            id = store.newPlaylistId(),
            name = clean,
            trackIds = emptyList()
        )
        store.savePlaylists(next)
        _uiState.update { it.copy(playlists = next, statusBanner = "Created playlist \"$clean\"") }
    }

    fun deletePlaylist(playlistId: String) {
        val next = _uiState.value.playlists.filterNot { it.id == playlistId }
        store.savePlaylists(next)
        _uiState.update { it.copy(playlists = next) }
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: String) {
        val next = _uiState.value.playlists.map { p ->
            if (p.id != playlistId) p
            else {
                val ids = if (trackId in p.trackIds) p.trackIds - trackId else p.trackIds + trackId
                p.copy(trackIds = ids)
            }
        }
        store.savePlaylists(next)
        _uiState.update { it.copy(playlists = next) }
    }

    // Audio Lab & Settings
    private fun persistSettings(state: LumaUiState) {
        store.saveSettings(
            SavedAudioSettings(
                isDarkTheme = state.isDarkTheme,
                eqPresetName = state.eqPresetName,
                eqBandsDb = state.eqBandsDb,
                bassBoostPercent = state.bassBoostPercent,
                playbackSpeed = state.playbackSpeed
            )
        )
    }

    fun toggleTheme() {
        _uiState.update {
            val next = it.copy(isDarkTheme = !it.isDarkTheme)
            persistSettings(next)
            next
        }
    }

    fun selectEqPreset(name: String, bands: List<Int>) {
        PlaybackAudioBridge.applyBandsDb(bands)
        _uiState.update {
            val next = it.copy(eqPresetName = name, eqBandsDb = bands)
            persistSettings(next)
            next
        }
    }

    fun setEqBand(index: Int, db: Int) {
        val bands = _uiState.value.eqBandsDb.toMutableList().apply {
            if (index in indices) this[index] = db
        }
        PlaybackAudioBridge.applyBandsDb(bands)
        _uiState.update {
            val next = it.copy(eqPresetName = "Custom", eqBandsDb = bands)
            persistSettings(next)
            next
        }
    }

    fun setBassBoost(percent: Int) {
        PlaybackAudioBridge.applyBassStrength(percent)
        _uiState.update {
            val next = it.copy(bassBoostPercent = percent)
            persistSettings(next)
            next
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        mediaController?.setPlaybackSpeed(speed)
        _uiState.update {
            val next = it.copy(playbackSpeed = speed)
            persistSettings(next)
            next
        }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepDeadlineMs = minutes?.let { System.currentTimeMillis() + it * 60_000L }
        _uiState.update {
            it.copy(
                sleepTimerMinutesLeft = minutes,
                sleepAtTrackEnd = false,
                statusBanner = if (minutes != null) "Sleep timer set for ${minutes}m" else "Sleep timer turned off"
            )
        }
    }

    fun setSleepAtTrackEnd() {
        sleepDeadlineMs = null
        _uiState.update {
            it.copy(
                sleepTimerMinutesLeft = null,
                sleepAtTrackEnd = !it.sleepAtTrackEnd,
                statusBanner = if (!it.sleepAtTrackEnd) "Will pause after current track" else "Sleep timer turned off"
            )
        }
    }

    // Navigation
    fun selectTab(tab: AppTab) = _uiState.update { it.copy(activeTab = tab, playerSheetOpen = false) }
    fun setHomeFilter(filter: String) = _uiState.update { it.copy(homeFilter = filter) }
    fun setLibraryTab(tab: LibraryTab) = _uiState.update { it.copy(libraryTab = tab) }
    fun updateSearchQuery(query: String) = _uiState.update { it.copy(searchQuery = query) }
    fun openPlayer(mode: PlayerSheetMode = _uiState.value.playerSheetMode) = _uiState.update {
        if (it.currentTrack != null) it.copy(playerSheetOpen = true, playerSheetMode = mode) else it
    }
    fun closePlayer() = _uiState.update { it.copy(playerSheetOpen = false) }
    fun setPlayerMode(mode: PlayerSheetMode) = _uiState.update {
        it.copy(playerSheetMode = if (it.playerSheetMode == mode) PlayerSheetMode.ARTWORK else mode)
    }
    fun dismissBanner() = _uiState.update { it.copy(statusBanner = null) }

    override fun onCleared() {
        mediaController?.release()
        mediaController = null
        super.onCleared()
    }
}
