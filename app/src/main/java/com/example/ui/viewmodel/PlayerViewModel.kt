package com.example.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import com.example.data.local.SettingsDataStore
import com.example.data.repository.PiFlixRepository
import com.example.domain.model.Track
import com.example.domain.model.TrackLyrics
import com.example.player.ArtworkGlowColors
import com.example.player.MusicPlayerController
import com.example.player.PlaybackProgress
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import com.example.ui.theme.DefaultGlowDark
import com.example.ui.theme.PiFlixCherry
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

@Immutable
data class LyricsUiState(
    val lyrics: TrackLyrics? = null,
    val isLoading: Boolean = false,
    val autoScrollPaused: Boolean = false,
    val activeLineIndex: Int = -1
)

class PlayerViewModel(
    private val appContext: Context,
    private val imageLoader: ImageLoader,
    private val repository: PiFlixRepository,
    private val playerController: MusicPlayerController,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val playerState: StateFlow<PlayerUiState> = playerController.state
    val playbackProgress: StateFlow<PlaybackProgress> = playerController.progressState

    // Static theme colors instead of song album art color extraction
    private val _glowColors = MutableStateFlow(
        ArtworkGlowColors(
            dominant = DefaultGlowDark,
            accent = PiFlixCherry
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
                .map { it.currentTrack?.id }
                .distinctUntilChanged()
                .collect { trackId ->
                    if (trackId == null) {
                        lyricsPollJob?.cancel()
                        loadedLyricsTrackId = null
                        _lyricsState.value = LyricsUiState()
                        return@collect
                    }

                    if (loadedLyricsTrackId != trackId) {
                        loadedLyricsTrackId = trackId
                        fetchLyrics(trackId, refresh = false)
                    }
                }
        }
    }

    private fun findActiveLyricIndex(lyrics: TrackLyrics?, positionMs: Long): Int {
        if (lyrics == null || !lyrics.found || !lyrics.synced || lyrics.lines.isEmpty()) return -1
        val posSec = positionMs / 1000.0
        var active = -1
        for (i in lyrics.lines.indices) {
            val t = lyrics.lines[i].timeSec ?: continue
            if (t <= posSec + 0.15) active = i else break
        }
        return active
    }

    private fun observeActiveLyricLine() {
        viewModelScope.launch {
            playerController.progressState
                .map { it.positionMs }
                .collect { posMs ->
                    val lyrics = _lyricsState.value.lyrics ?: return@collect
                    if (!lyrics.found || !lyrics.synced || lyrics.lines.isEmpty()) return@collect
                    val active = findActiveLyricIndex(lyrics, posMs)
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
            val initialActive = findActiveLyricIndex(result, playerController.progressState.value.positionMs)
            _lyricsState.update {
                it.copy(isLoading = false, lyrics = result, activeLineIndex = initialActive)
            }

            if (result != null && result.generating && !result.found && !result.instrumental) {
                lyricsPollJob = viewModelScope.launch {
                    repeat(20) {
                        delay(15_000L)
                        if (!isActive || loadedLyricsTrackId != trackId) return@launch
                        val next = repository.getLyrics(trackId, refresh = true)
                        if (next != null) {
                            val nextActive = findActiveLyricIndex(next, playerController.progressState.value.positionMs)
                            _lyricsState.update { st ->
                                st.copy(lyrics = next, activeLineIndex = nextActive)
                            }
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
    fun playNext(track: Track) = playerController.playNextInQueue(track)
    fun addToQueue(track: Track) = playerController.addToQueue(track)

    fun toggleCurrentFavorite() {
        val tr = playerState.value.currentTrack ?: return
        viewModelScope.launch {
            repository.toggleFavorite(tr.id).onSuccess { isFav ->
                playerController.updateFavoriteStatus(tr.id, isFav)
            }.onFailure {
                _statusMessages.tryEmit("Could not update Favorites")
            }
        }
    }

    fun startVibeQueue(track: Track) {
        viewModelScope.launch {
            repository.getSeedMix(trackId = track.id, mode = "vibe").onSuccess { tracks ->
                if (tracks.isNotEmpty()) {
                    playerController.playQueue(tracks, startIndex = 0)
                } else {
                    _statusMessages.tryEmit("No similar songs found")
                }
            }.onFailure {
                _statusMessages.tryEmit("Could not start Vibe queue")
            }
        }
    }

    fun startAutoMixSet(track: Track) {
        viewModelScope.launch {
            repository.getSeedMix(trackId = track.id, mode = "automix").onSuccess { tracks ->
                if (tracks.isNotEmpty()) {
                    playerController.playQueue(tracks, startIndex = 0)
                } else {
                    _statusMessages.tryEmit("No Auto-Mix tracks found")
                }
            }.onFailure {
                _statusMessages.tryEmit("Could not start Auto-Mix set")
            }
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            _statusMessages.tryEmit("Enter a playlist name")
            return
        }
        viewModelScope.launch {
            val trackIds = playerState.value.queue.map { it.id }
            if (trackIds.isEmpty()) return@launch
            repository.createPlaylistFromQueue(cleanName, trackIds).onSuccess { savedName ->
                _statusMessages.tryEmit("Saved queue as \"$savedName\"")
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Failed to save queue")
            }
        }
    }

    fun setAutomixEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setAutomixEnabled(enabled) }
    }

    fun setAutomixSeconds(sec: Float) {
        viewModelScope.launch { settingsDataStore.setAutomixSeconds(sec) }
    }

    fun setSameAlbumGapless(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setSameAlbumGapless(enabled) }
    }

    fun setNormalizeVolume(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setNormalizeVolume(enabled) }
    }

    fun setVibeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setVibeEnabled(enabled) }
    }

    fun setEqBands(bass: Float, mid: Float, treble: Float) {
        viewModelScope.launch { settingsDataStore.setEqBands(bass, mid, treble) }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        playerController.setSleepTimer(option)
        _statusMessages.tryEmit(
            if (option == SleepTimerOption.OFF) "Sleep timer turned off" else "Sleep timer set to ${option.label}"
        )
    }

    fun stopAndClear() {
        playerController.stopAndClear()
    }
}
