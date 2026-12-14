package com.example.ui.viewmodel

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import com.example.data.local.SettingsDataStore
import com.example.data.repository.PiFlixRepository
import com.example.domain.model.Track
import com.example.domain.model.TrackLyrics
import com.example.player.ArtworkColorExtractor
import com.example.player.ArtworkGlowColors
import com.example.player.MusicPlayerController
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class LyricsUiState(
    val isLoading: Boolean = false,
    val lyrics: TrackLyrics? = null,
    val activeLineIndex: Int = -1,
    val autoScrollPaused: Boolean = false
)

class PlayerViewModel(
    private val appContext: Context,
    private val imageLoader: ImageLoader,
    private val repository: PiFlixRepository,
    private val playerController: MusicPlayerController,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val playerState: StateFlow<PlayerUiState> = playerController.state

    private val _glowColors = MutableStateFlow(
        ArtworkGlowColors(
            dominant = Color(0xFF281216),
            accent = Color(0xFFE50914)
        )
    )
    val glowColors: StateFlow<ArtworkGlowColors> = _glowColors.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private var lyricsPollJob: Job? = null
    private var loadedLyricsTrackId: Int? = null

    init {
        observeTrackChanges()
        observeActiveLyricLine()
    }

    private fun observeTrackChanges() {
        viewModelScope.launch {
            playerController.state
                .map { it.currentTrack?.id to it.currentTrack?.artworkModel }
                .distinctUntilChanged()
                .collect { (trackId, artwork) ->
                    if (trackId == null) {
                        lyricsPollJob?.cancel()
                        loadedLyricsTrackId = null
                        _lyricsState.value = LyricsUiState()
                        return@collect
                    }

                    // Extract album-art radial glow colors
                    viewModelScope.launch {
                        val extracted = ArtworkColorExtractor.extract(
                            context = appContext,
                            imageLoader = imageLoader,
                            model = artwork,
                            fallbackPrimary = Color(0xFF281216),
                            fallbackAccent = Color(0xFFE50914)
                        )
                        _glowColors.value = extracted
                    }

                    if (loadedLyricsTrackId != trackId) {
                        loadedLyricsTrackId = trackId
                        fetchLyrics(trackId, refresh = false)
                    }
                }
        }
    }

    private fun observeActiveLyricLine() {
        viewModelScope.launch {
            playerController.state
                .map { it.positionMs }
                .collect { posMs ->
                    val lyrics = _lyricsState.value.lyrics ?: return@collect
                    if (!lyrics.found || !lyrics.synced || lyrics.lines.isEmpty()) return@collect
                    val posSec = posMs / 1000.0
                    var active = -1
                    for (i in lyrics.lines.indices) {
                        val t = lyrics.lines[i].timeSec ?: continue
                        if (t <= posSec + 0.15) active = i else break
                    }
                    if (active != _lyricsState.value.activeLineIndex) {
                        _lyricsState.update { it.copy(activeLineIndex = active) }
                    }
                }
        }
    }

    fun fetchLyrics(trackId: Int, refresh: Boolean = false) {
        lyricsPollJob?.cancel()
        viewModelScope.launch {
            _lyricsState.update {
                it.copy(isLoading = true, autoScrollPaused = false, activeLineIndex = -1)
            }
            val result = repository.getLyrics(trackId, refresh = refresh)
            _lyricsState.update { it.copy(isLoading = false, lyrics = result) }

            if (result != null && result.generating && !result.found && !result.instrumental) {
                lyricsPollJob = viewModelScope.launch {
                    repeat(20) {
                        delay(15_000L)
                        if (!isActive || loadedLyricsTrackId != trackId) return@launch
                        val next = repository.getLyrics(trackId, refresh = true)
                        if (next != null) {
                            _lyricsState.update { st -> st.copy(lyrics = next) }
                            if (next.found || next.instrumental || !next.generating) return@launch
                        }
                    }
                }
            }
        }
    }

    fun refreshCurrentLyrics() {
        val tid = playerState.value.currentTrack?.id ?: return
        fetchLyrics(tid, refresh = true)
    }

    fun setAutoScrollPaused(paused: Boolean) {
        _lyricsState.update { it.copy(autoScrollPaused = paused) }
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(ms: Long) = playerController.seekTo(ms)
    fun skipToNext() = playerController.skipToNext()
    fun skipToPrevious() = playerController.skipToPrevious()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = playerController.jumpToQueueIndex(index)
    fun moveQueueItem(from: Int, to: Int) = playerController.moveQueueItem(from, to)
    fun removeFromQueue(index: Int) = playerController.removeFromQueue(index)
    fun clearUpcomingQueue() = playerController.clearUpcomingQueue()
    fun playNext(track: Track) {
        playerController.playNextInQueue(track)
        _statusMessages.tryEmit("Playing \"${track.title}\" next")
    }

    fun addToQueue(track: Track) {
        playerController.addToQueue(track)
        _statusMessages.tryEmit("Added \"${track.title}\" to queue")
    }

    fun startVibeQueue(seedTrack: Track) {
        viewModelScope.launch {
            _statusMessages.tryEmit("Building Vibe Queue from ${seedTrack.title}...")
            val seedRes = repository.getSeedMix(seedTrack.id, count = 24, mode = "vibe")
            val queue = listOf(seedTrack) + seedRes.getOrDefault(emptyList()).filter { it.id != seedTrack.id }
            playerController.playQueue(queue, startIndex = 0, vibeMode = true, automixSet = false)
        }
    }

    fun startAutoMixSet(seedTrack: Track) {
        viewModelScope.launch {
            _statusMessages.tryEmit("Generating harmonic AutoMix set...")
            val mixRes = repository.getSeedMix(seedTrack.id, count = 24, mode = null)
            val queue = listOf(seedTrack) + mixRes.getOrDefault(emptyList()).filter { it.id != seedTrack.id }
            settingsDataStore.setAutomixEnabled(true)
            playerController.playQueue(queue, startIndex = 0, vibeMode = false, automixSet = true)
        }
    }

    fun toggleCurrentFavorite() {
        val current = playerState.value.currentTrack ?: return
        viewModelScope.launch {
            repository.toggleFavorite(current.id).onSuccess { fav ->
                playerController.updateFavoriteStatus(current.id, fav)
                _statusMessages.tryEmit(if (fav) "Saved to Favorites" else "Removed from Favorites")
            }
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val ids = playerState.value.queue.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.createPlaylistFromQueue(name, ids).onSuccess { savedName ->
                _statusMessages.tryEmit("Saved queue as \"$savedName\"")
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Could not save queue")
            }
        }
    }

    fun setSleepTimer(option: SleepTimerOption) = playerController.setSleepTimer(option)

    fun setAutomixEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setAutomixEnabled(enabled) }
    }

    fun setAutomixSeconds(seconds: Float) {
        viewModelScope.launch { settingsDataStore.setAutomixSeconds(seconds) }
    }

    fun setSameAlbumGapless(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setSameAlbumGapless(enabled) }
    }

    fun setNormalizeVolume(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setNormalizeVolume(enabled) }
    }

    fun setVibeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setVibeEnabled(enabled)
            playerController.setVibeMode(enabled)
        }
    }

    fun setEqBands(bass: Float, mid: Float, treble: Float) {
        viewModelScope.launch { settingsDataStore.setEqBands(bass, mid, treble) }
    }
}
