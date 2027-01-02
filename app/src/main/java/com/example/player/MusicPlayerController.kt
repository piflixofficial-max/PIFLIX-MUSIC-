package com.example.player

import android.content.Context
import android.net.Uri
import android.os.Looper
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.local.PlayerPreferences
import com.example.data.local.RepeatModePref
import com.example.data.local.SettingsDataStore
import com.example.data.repository.PiFlixRepository
import com.example.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    MIN_45("45m", 45),
    MIN_60("60m", 60),
    END_OF_TRACK("End of Track", -1)
}

@Immutable
data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Immutable
data class PlayerUiState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val plannedNextIndex: Int? = null,
    val plannedAfterIndex: Int? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isCrossfading: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val vibeMode: Boolean = false,
    val automixSetActive: Boolean = false,
    val isCurrentFavorite: Boolean = false,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingMs: Long = 0L,
    val preferences: PlayerPreferences = PlayerPreferences(),
    val playbackError: String? = null
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)

    val resolvedNextIndex: Int?
        get() {
            if (queue.size <= 1) return null
            val planned = plannedNextIndex?.takeIf { it in queue.indices && it != currentIndex }
            if (planned != null) return planned
            val sequential = currentIndex + 1
            return when {
                sequential in queue.indices -> sequential
                preferences.repeatMode == RepeatModePref.ALL -> 0
                else -> null
            }
        }

    val resolvedAfterIndex: Int?
        get() {
            val nextIdx = resolvedNextIndex ?: return null
            if (queue.size <= 2) return null
            val planned = plannedAfterIndex?.takeIf {
                it in queue.indices && it != currentIndex && it != nextIdx
            }
            if (planned != null) return planned
            val sequential = nextIdx + 1
            return when {
                sequential in queue.indices && sequential != currentIndex -> sequential
                preferences.repeatMode == RepeatModePref.ALL && 0 != currentIndex && 0 != nextIdx -> 0
                else -> null
            }
        }
}

@OptIn(UnstableApi::class)
class MusicPlayerController(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val repository: PiFlixRepository,
    private val settingsDataStore: SettingsDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val equalizerController = EqualizerController()
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val mediaAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgress())
    val progressState: StateFlow<PlaybackProgress> = _progressState.asStateFlow()

    private val _activeDeckFlow = MutableStateFlow<ExoPlayer?>(null)
    val activeDeckFlow: StateFlow<ExoPlayer?> = _activeDeckFlow.asStateFlow()

    private var deckA: ExoPlayer
    private var deckB: ExoPlayer
    private var activeIsA: Boolean = true

    private var isCrossfading = false
    private var crossfadeJob: Job? = null
    private var crossfadeNextIndex: Int = -1
    private var crossfadeNextTrack: Track? = null
    private var fadeStartMs = 0L
    private var fadeDurationMs = 8000L
    private var lastSavedTickSec = -10L
    private var playRecordedForTrackId: Int? = null
    private var sleepEndAtMs: Long? = null
    private var externalPartyMode = false
    private var onUserTransportAction: ((Track, Boolean, Long) -> Unit)? = null

    private var isFetchingVibeTopUp = false
    private var lastVibeSeedTrackId: Int? = null
    private var lastVibeFetchAtMs = 0L
    private var retriedTrackId: Int? = null
    private var consecutiveAutoErrors = 0
    private var errorRecoveryJob: Job? = null
    private var transportFadeJob: Job? = null
    private var isFadingOutToPause: Boolean = false

    private val activePlayer: ExoPlayer
        get() = if (activeIsA) deckA else deckB

    private val idlePlayer: ExoPlayer
        get() = if (activeIsA) deckB else deckA

    init {
        deckA = buildDeck(isPrimaryListener = true)
        deckB = buildDeck(isPrimaryListener = false)
        _activeDeckFlow.value = deckA

        scope.launch {
            repository.preferencesFlow.collect { prefs ->
                val prevPrefs = _state.value.preferences
                _state.update { it.copy(preferences = prefs) }
                equalizerController.applyGains(prefs.eqBassDb, prefs.eqMidDb, prefs.eqTrebleDb)
                if (!isCrossfading) {
                    applyNormalizationVolume(activePlayer, _state.value.currentTrack, prefs)
                }
                if (prefs.shuffleEnabled && _state.value.queue.size > 1 && _state.value.plannedNextIndex == null) {
                    recomputeShufflePlan()
                }
                if (prevPrefs.repeatMode != prefs.repeatMode || prevPrefs.shuffleEnabled != prefs.shuffleEnabled) {
                    syncRepeatMode(activePlayer, prefs.repeatMode)
                    syncUpcomingPrequeue(activePlayer)
                    _state.value.currentTrack?.let { maybeTopUpVibeQueue(it) }
                }
            }
        }

        scope.launch {
            repository.offlineMapFlow.collect { offMap ->
                if (offMap.isEmpty()) return@collect
                var queueChanged = false
                _state.update { st ->
                    val updatedQueue = st.queue.map { tr ->
                        val resolved = repository.resolvePlayableTrack(tr)
                        if (resolved !== tr) queueChanged = true
                        resolved
                    }
                    if (queueChanged) st.copy(queue = updatedQueue) else st
                }
                if (queueChanged && !isCrossfading) {
                    syncUpcomingPrequeue(activePlayer)
                }
            }
        }

        startTickerLoop()
    }

    private fun isScreenInteractive(): Boolean {
        return runCatching { powerManager?.isInteractive ?: true }.getOrDefault(true)
    }

    private fun buildDeck(isPrimaryListener: Boolean): ExoPlayer {
        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(mediaAudioAttributes, isPrimaryListener)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(true)
            .setLooper(Looper.getMainLooper())
            .build()
            .apply {
                addListener(createDeckListener(this))
            }
    }

    private fun transferAudioFocusTo(incoming: ExoPlayer, outgoing: ExoPlayer) {
        if (incoming === outgoing) return
        outgoing.setAudioAttributes(mediaAudioAttributes, false)
        incoming.setAudioAttributes(mediaAudioAttributes, true)
    }

    private fun syncRepeatMode(player: ExoPlayer, mode: RepeatModePref) {
        val target = if (mode == RepeatModePref.ONE && sleepEndAtMs != -1L && !externalPartyMode) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
        if (player.repeatMode != target) {
            player.repeatMode = target
        }
    }

    private fun createDeckListener(player: ExoPlayer): Player.Listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (player === activePlayer) {
                _state.update { it.copy(isPlaying = isPlaying) }
                _state.value.currentTrack?.let { tr ->
                    onUserTransportAction?.invoke(tr, isPlaying, player.currentPosition)
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (player !== activePlayer) return
            if (isCrossfading) return
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                handleRepeatOneTransition(player)
                return
            }
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || mediaItem == null) return
            handleAutoTransition(player, mediaItem)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (player !== activePlayer) return
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                Player.STATE_READY -> {
                    val dur = player.duration.takeIf { it > 0 } ?: 0L
                    consecutiveAutoErrors = 0
                    retriedTrackId = null
                    _progressState.update { it.copy(durationMs = dur) }
                    _state.update { it.copy(isBuffering = false, durationMs = dur, playbackError = null) }
                    equalizerController.attachToSession(player.audioSessionId)
                    applyNormalizationVolume(player, _state.value.currentTrack, _state.value.preferences)
                    syncUpcomingPrequeue(player)
                }
                Player.STATE_ENDED -> {
                    _state.update { it.copy(isBuffering = false) }
                    if (isCrossfading) {
                        val nextIdx = crossfadeNextIndex
                        val nextTrack = crossfadeNextTrack
                        if (nextTrack != null && nextIdx >= 0 &&
                            idlePlayer.playbackState != Player.STATE_IDLE &&
                            idlePlayer.mediaItemCount > 0 &&
                            (isScreenInteractive() || idlePlayer.isPlaying)
                        ) {
                            completeCrossfadeSwap(nextIdx, nextTrack)
                        } else {
                            cancelCrossfade()
                            handleTrackEndedNaturally()
                        }
                    } else {
                        handleTrackEndedNaturally()
                    }
                }
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (player !== activePlayer) return
            val httpErr = error.cause as? HttpDataSource.InvalidResponseCodeException
            val code = httpErr?.responseCode
            val message = when {
                code == 404 -> "Track unavailable on server (404)"
                code == 401 -> "Session expired — please sign in again"
                httpErr != null -> "Stream error ($code)"
                else -> "Playback failed: ${error.errorCodeName}"
            }

            val st = _state.value
            val currentTrack = st.currentTrack
            val shouldRecover = player.playWhenReady &&
                !externalPartyMode &&
                code != 401 &&
                currentTrack != null

            if (shouldRecover && code != 404 && retriedTrackId != currentTrack.id) {
                retriedTrackId = currentTrack.id
                val resumePos = player.currentPosition.coerceAtLeast(0L)
                errorRecoveryJob?.cancel()
                errorRecoveryJob = scope.launch {
                    delay(1500L)
                    if (_state.value.currentTrack?.id == currentTrack.id && activePlayer.playWhenReady) {
                        loadAndPlayTrackOnActive(currentTrack, resumePos, shouldPlay = true)
                    }
                }
                return
            }

            val nextIdx = resolveNextIndex(st, manual = false)
            if (shouldRecover && nextIdx != null && nextIdx != st.currentIndex && consecutiveAutoErrors < 3) {
                consecutiveAutoErrors++
                _state.update { it.copy(isBuffering = true, playbackError = message) }
                errorRecoveryJob?.cancel()
                errorRecoveryJob = scope.launch {
                    delay(600L)
                    if (_state.value.currentTrack?.id == currentTrack.id && activePlayer.playWhenReady) {
                        advanceToIndex(nextIdx, autoPlay = true)
                    }
                }
                return
            }

            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    playbackError = message
                )
            }
        }
    }

    private fun handleRepeatOneTransition(player: ExoPlayer) {
        val st = _state.value
        val track = st.currentTrack ?: return
        val durMs = _progressState.value.durationMs.takeIf { it > 0L } ?: st.durationMs
        scope.launch {
            repository.savePlayback(
                track.id,
                positionSec = 0.0,
                durationSec = (durMs / 1000.0).coerceAtLeast(track.durationSec),
                finished = true
            )
        }
        lastSavedTickSec = -10L
        playRecordedForTrackId = null
        _progressState.value = PlaybackProgress(positionMs = 0L, durationMs = durMs)
        _state.update { it.copy(positionMs = 0L, isPlaying = player.playWhenReady) }
    }

    private fun handleAutoTransition(player: ExoPlayer, mediaItem: MediaItem) {
        val st = _state.value
        val transitionedId = mediaItem.mediaId.toIntOrNull()
        val plannedNext = st.resolvedNextIndex
        val newIndex = when {
            plannedNext != null && st.queue.getOrNull(plannedNext)?.id == transitionedId -> plannedNext
            transitionedId != null -> st.queue.indexOfFirst { it.id == transitionedId }.takeIf { it >= 0 }
            else -> plannedNext
        } ?: return

        val nextTrack = st.queue.getOrNull(newIndex) ?: return
        val finishedTrack = st.currentTrack
        val finishedDurMs = _progressState.value.durationMs.takeIf { it > 0L } ?: st.durationMs

        if (finishedTrack != null) {
            scope.launch {
                repository.savePlayback(
                    finishedTrack.id,
                    positionSec = 0.0,
                    durationSec = (finishedDurMs / 1000.0).coerceAtLeast(finishedTrack.durationSec),
                    finished = true
                )
            }
        }

        if (sleepEndAtMs == -1L) {
            setSleepTimer(SleepTimerOption.OFF)
            player.pause()
            player.seekTo(0L)
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            return
        }

        consecutiveAutoErrors = 0
        retriedTrackId = null
        lastSavedTickSec = -10L
        playRecordedForTrackId = null

        val nextPlanned = if (st.preferences.shuffleEnabled && st.queue.size > 1) {
            st.plannedAfterIndex?.takeIf { it != newIndex && it in st.queue.indices }
                ?: pickRandomIndex(st.queue.size, exclude = setOf(newIndex))
        } else null
        val afterPlanned = if (st.preferences.shuffleEnabled && st.queue.size > 2 && nextPlanned != null) {
            pickRandomIndex(st.queue.size, exclude = setOf(newIndex, nextPlanned))
        } else null

        val nextDur = player.duration.takeIf { it > 0L }
            ?: (nextTrack.durationSec * 1000).toLong().coerceAtLeast(0L)
        val curPos = player.currentPosition.coerceAtLeast(0L)

        _progressState.value = PlaybackProgress(positionMs = curPos, durationMs = nextDur)
        _state.update {
            it.copy(
                currentIndex = newIndex,
                plannedNextIndex = nextPlanned,
                plannedAfterIndex = afterPlanned,
                positionMs = curPos,
                durationMs = nextDur,
                isPlaying = player.playWhenReady,
                playbackError = null
            )
        }

        val curItemIdx = player.currentMediaItemIndex
        if (curItemIdx > 0) {
            player.removeMediaItems(0, curItemIdx)
        }
        syncRepeatMode(player, _state.value.preferences.repeatMode)
        syncUpcomingPrequeue(player)
        applyNormalizationVolume(player, nextTrack, _state.value.preferences)
        equalizerController.attachToSession(player.audioSessionId)
        onUserTransportAction?.invoke(nextTrack, player.playWhenReady, curPos)
        enrichTrackTelemetry(nextTrack)
        maybeTopUpVibeQueue(nextTrack)
    }

    fun setPartyCallbacks(
        isPartyMember: Boolean,
        onTransport: ((Track, Boolean, Long) -> Unit)?
    ) {
        externalPartyMode = isPartyMember
        onUserTransportAction = onTransport
        syncRepeatMode(activePlayer, _state.value.preferences.repeatMode)
        syncUpcomingPrequeue(activePlayer)
    }

    fun getPlaybackPlayer(): ExoPlayer = activePlayer

    fun playQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        vibeMode: Boolean = false,
        automixSet: Boolean = false
    ) {
        if (tracks.isEmpty()) return
        cancelCrossfade()
        errorRecoveryJob?.cancel()
        consecutiveAutoErrors = 0
        retriedTrackId = null
        val resolvedTracks = tracks.map { repository.resolvePlayableTrack(it) }
        val safeIdx = startIndex.coerceIn(0, resolvedTracks.lastIndex)
        _state.update {
            it.copy(
                queue = resolvedTracks,
                currentIndex = safeIdx,
                plannedNextIndex = null,
                plannedAfterIndex = null,
                vibeMode = vibeMode,
                automixSetActive = automixSet,
                playbackError = null
            )
        }
        if (_state.value.preferences.shuffleEnabled && resolvedTracks.size > 1) {
            recomputeShufflePlan()
        }
        loadAndPlayTrackOnActive(resolvedTracks[safeIdx], startPositionMs, shouldPlay = true)
    }

    fun playTrackSingleOrInContext(track: Track, contextTracks: List<Track> = emptyList()) {
        if (contextTracks.isNotEmpty()) {
            val idx = contextTracks.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
            playQueue(contextTracks, startIndex = idx)
        } else {
            playQueue(listOf(track), startIndex = 0)
        }
    }

    fun playFromPartySync(track: Track, positionMs: Long, shouldPlay: Boolean) {
        val resolved = repository.resolvePlayableTrack(track)
        val current = _state.value.currentTrack
        if (current?.id == resolved.id) {
            val drift = kotlin.math.abs(activePlayer.currentPosition - positionMs)
            if (drift > 2500L) {
                activePlayer.seekTo(positionMs)
            }
            if (shouldPlay && !activePlayer.isPlaying) {
                activePlayer.play()
            } else if (!shouldPlay && activePlayer.isPlaying) {
                activePlayer.pause()
            }
        } else {
            cancelTransportFade(restoreVolume = true)
            cancelCrossfade()
            errorRecoveryJob?.cancel()
            _state.update {
                it.copy(
                    queue = listOf(resolved),
                    currentIndex = 0,
                    plannedNextIndex = null,
                    plannedAfterIndex = null,
                    vibeMode = false,
                    automixSetActive = false
                )
            }
            loadAndPlayTrackOnActive(resolved, positionMs, shouldPlay = shouldPlay)
        }
    }

    fun togglePlayPause() {
        val track = _state.value.currentTrack ?: return
        errorRecoveryJob?.cancel()
        if (activePlayer.isPlaying && !isFadingOutToPause) {
            pauseWithFade(track)
        } else {
            playWithFade(track)
        }
    }

    private fun cancelTransportFade(restoreVolume: Boolean = false) {
        transportFadeJob?.cancel()
        transportFadeJob = null
        isFadingOutToPause = false
        if (restoreVolume && !isCrossfading) {
            applyNormalizationVolume(activePlayer, _state.value.currentTrack, _state.value.preferences)
        }
    }

    private fun pauseWithFade(track: Track) {
        transportFadeJob?.cancel()
        val player = activePlayer
        val pos = player.currentPosition
        if (isCrossfading) {
            isFadingOutToPause = false
            player.pause()
            onUserTransportAction?.invoke(track, false, pos)
            return
        }
        val targetVol = computeNormalizedGain(track, _state.value.preferences)
        val startVol = player.volume.coerceIn(0f, targetVol.coerceAtLeast(0.05f))
        isFadingOutToPause = true
        transportFadeJob = scope.launch {
            val steps = 10
            val stepMs = 20L
            for (i in 1..steps) {
                if (player !== activePlayer || isCrossfading) {
                    isFadingOutToPause = false
                    transportFadeJob = null
                    return@launch
                }
                val frac = i.toFloat() / steps
                val gain = startVol * cos(frac * PI / 2.0).toFloat().coerceIn(0f, 1f)
                player.volume = gain
                delay(stepMs)
            }
            if (player === activePlayer) {
                player.pause()
                player.volume = targetVol
                onUserTransportAction?.invoke(track, false, player.currentPosition)
            }
            isFadingOutToPause = false
            transportFadeJob = null
        }
    }

    private fun playWithFade(track: Track) {
        transportFadeJob?.cancel()
        isFadingOutToPause = false
        val player = activePlayer
        val targetVol = computeNormalizedGain(track, _state.value.preferences)
        if (isCrossfading) {
            player.play()
            onUserTransportAction?.invoke(track, true, player.currentPosition)
            return
        }
        player.volume = 0f
        player.play()
        onUserTransportAction?.invoke(track, true, player.currentPosition)
        transportFadeJob = scope.launch {
            val steps = 12
            val stepMs = 20L
            for (i in 1..steps) {
                if (player !== activePlayer || isCrossfading) {
                    transportFadeJob = null
                    return@launch
                }
                val frac = i.toFloat() / steps
                val gain = targetVol * sin(frac * PI / 2.0).toFloat().coerceIn(0f, 1f)
                player.volume = gain
                delay(stepMs)
            }
            if (player === activePlayer) {
                player.volume = targetVol
            }
            transportFadeJob = null
        }
    }

    fun seekTo(positionMs: Long) {
        cancelTransportFade(restoreVolume = true)
        val clamped = positionMs.coerceAtLeast(0L)
        activePlayer.seekTo(clamped)
        _progressState.update { it.copy(positionMs = clamped) }
        _state.value.currentTrack?.let { track ->
            onUserTransportAction?.invoke(track, activePlayer.isPlaying, clamped)
        }
    }

    fun skipToNext() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        cancelTransportFade(restoreVolume = true)
        cancelCrossfade()
        errorRecoveryJob?.cancel()
        consecutiveAutoErrors = 0
        retriedTrackId = null
        val nextIdx = resolveNextIndex(st, manual = true) ?: return
        advanceToIndex(nextIdx, autoPlay = true)
    }

    fun skipToPrevious() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        errorRecoveryJob?.cancel()
        if (activePlayer.currentPosition > 3500L) {
            seekTo(0L)
            return
        }
        cancelTransportFade(restoreVolume = true)
        cancelCrossfade()
        consecutiveAutoErrors = 0
        retriedTrackId = null
        val prevIdx = if (st.currentIndex > 0) {
            st.currentIndex - 1
        } else if (st.preferences.repeatMode == RepeatModePref.ALL) {
            st.queue.lastIndex
        } else {
            0
        }
        advanceToIndex(prevIdx, autoPlay = true)
    }

    fun jumpToQueueIndex(index: Int) {
        val st = _state.value
        if (index !in st.queue.indices) return
        cancelTransportFade(restoreVolume = true)
        cancelCrossfade()
        errorRecoveryJob?.cancel()
        consecutiveAutoErrors = 0
        retriedTrackId = null
        advanceToIndex(index, autoPlay = true)
    }

    fun playNextInQueue(track: Track) {
        val resolved = repository.resolvePlayableTrack(track)
        var shouldLoadFirst = false
        _state.update { st ->
            if (st.queue.isEmpty() || st.currentIndex < 0) {
                shouldLoadFirst = true
                return@update st.copy(queue = listOf(resolved), currentIndex = 0)
            }
            shouldLoadFirst = false
            val insertAt = (st.currentIndex + 1).coerceAtMost(st.queue.size)
            val updated = st.queue.toMutableList().apply { add(insertAt, resolved) }
            st.copy(queue = updated, plannedNextIndex = insertAt)
        }
        if (shouldLoadFirst) {
            loadAndPlayTrackOnActive(resolved, 0L, shouldPlay = true)
        } else {
            syncUpcomingPrequeue(activePlayer)
        }
    }

    fun addToQueue(track: Track) {
        val resolved = repository.resolvePlayableTrack(track)
        var wasEmpty = false
        _state.update { st ->
            wasEmpty = st.queue.isEmpty()
            val updated = st.queue + resolved
            st.copy(
                queue = updated,
                currentIndex = if (wasEmpty) 0 else st.currentIndex
            )
        }
        if (wasEmpty) {
            loadAndPlayTrackOnActive(resolved, 0L, shouldPlay = true)
        } else {
            syncUpcomingPrequeue(activePlayer)
        }
    }

    fun appendTracksToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val resolvedList = tracks.map { repository.resolvePlayableTrack(it) }
        _state.update { st ->
            val existingIds = st.queue.map { it.id }.toSet()
            val fresh = resolvedList.filter { it.id !in existingIds }
            if (fresh.isEmpty()) st else st.copy(queue = st.queue + fresh)
        }
        syncUpcomingPrequeue(activePlayer)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _state.update { st ->
            if (fromIndex !in st.queue.indices || toIndex !in st.queue.indices || fromIndex == toIndex) {
                return@update st
            }
            val mutable = st.queue.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            val newCurrent = when (st.currentIndex) {
                fromIndex -> toIndex
                in (fromIndex + 1)..toIndex -> st.currentIndex - 1
                in toIndex until fromIndex -> st.currentIndex + 1
                else -> st.currentIndex
            }
            st.copy(queue = mutable, currentIndex = newCurrent, plannedNextIndex = null, plannedAfterIndex = null)
        }
        syncUpcomingPrequeue(activePlayer)
    }

    fun removeFromQueue(index: Int) {
        val st = _state.value
        if (index !in st.queue.indices || index == st.currentIndex) return
        _state.update { state ->
            val mutable = state.queue.toMutableList().apply { removeAt(index) }
            val newCurr = if (index < state.currentIndex) state.currentIndex - 1 else state.currentIndex
            state.copy(queue = mutable, currentIndex = newCurr, plannedNextIndex = null, plannedAfterIndex = null)
        }
        syncUpcomingPrequeue(activePlayer)
    }

    fun clearUpcomingQueue() {
        _state.update { st ->
            val current = st.currentTrack ?: return@update st.copy(queue = emptyList(), currentIndex = -1)
            st.copy(queue = listOf(current), currentIndex = 0, plannedNextIndex = null, plannedAfterIndex = null)
        }
        syncUpcomingPrequeue(activePlayer)
    }

    fun toggleShuffle() {
        val next = !_state.value.preferences.shuffleEnabled
        scope.launch { settingsDataStore.setShuffleEnabled(next) }
        _state.update { st ->
            st.copy(preferences = st.preferences.copy(shuffleEnabled = next))
        }
        if (next) {
            recomputeShufflePlan()
        } else {
            _state.update { it.copy(plannedNextIndex = null, plannedAfterIndex = null) }
            _state.value.currentTrack?.let { maybeTopUpVibeQueue(it) }
        }
        syncUpcomingPrequeue(activePlayer)
    }

    fun cycleRepeatMode() {
        val current = _state.value.preferences.repeatMode
        val next = when (current) {
            RepeatModePref.OFF -> RepeatModePref.ALL
            RepeatModePref.ALL -> RepeatModePref.ONE
            RepeatModePref.ONE -> RepeatModePref.OFF
        }
        scope.launch { settingsDataStore.setRepeatMode(next) }
        _state.update { it.copy(preferences = it.preferences.copy(repeatMode = next)) }
        syncRepeatMode(activePlayer, next)
        syncUpcomingPrequeue(activePlayer)
        if (next == RepeatModePref.OFF) {
            _state.value.currentTrack?.let { maybeTopUpVibeQueue(it) }
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepEndAtMs = when (val mins = option.minutes) {
            null -> null
            -1 -> -1L // End of current track
            else -> System.currentTimeMillis() + mins * 60_000L
        }
        _state.update {
            it.copy(
                sleepTimerOption = option,
                sleepRemainingMs = option.minutes?.takeIf { m -> m > 0 }?.times(60_000L) ?: 0L
            )
        }
        syncRepeatMode(activePlayer, _state.value.preferences.repeatMode)
        syncUpcomingPrequeue(activePlayer)
    }

    fun updateFavoriteStatus(trackId: Int, isFavorite: Boolean) {
        if (_state.value.currentTrack?.id == trackId) {
            _state.update { it.copy(isCurrentFavorite = isFavorite) }
        }
    }

    fun setVibeMode(enabled: Boolean) {
        _state.update { it.copy(vibeMode = enabled) }
    }

    private fun advanceToIndex(index: Int, autoPlay: Boolean) {
        val st = _state.value
        val track = st.queue.getOrNull(index) ?: return
        val nextPlanned = if (st.preferences.shuffleEnabled && st.queue.size > 1) {
            st.plannedAfterIndex?.takeIf { it != index && it in st.queue.indices }
                ?: pickRandomIndex(st.queue.size, exclude = setOf(index))
        } else null
        val afterPlanned = if (st.preferences.shuffleEnabled && st.queue.size > 2 && nextPlanned != null) {
            pickRandomIndex(st.queue.size, exclude = setOf(index, nextPlanned))
        } else null

        _state.update {
            it.copy(
                currentIndex = index,
                plannedNextIndex = nextPlanned,
                plannedAfterIndex = afterPlanned
            )
        }
        loadAndPlayTrackOnActive(track, 0L, shouldPlay = autoPlay)
    }

    private fun recomputeShufflePlan() {
        val st = _state.value
        if (st.queue.size <= 1) return
        val next = pickRandomIndex(st.queue.size, exclude = setOf(st.currentIndex))
        val after = if (st.queue.size > 2 && next != null) {
            pickRandomIndex(st.queue.size, exclude = setOf(st.currentIndex, next))
        } else null
        _state.update { it.copy(plannedNextIndex = next, plannedAfterIndex = after) }
    }

    private fun pickRandomIndex(size: Int, exclude: Set<Int>): Int? {
        val candidates = (0 until size).filter { it !in exclude }
        return if (candidates.isEmpty()) null else candidates[Random.nextInt(candidates.size)]
    }

    private fun resolveNextIndex(st: PlayerUiState, manual: Boolean): Int? {
        if (st.queue.isEmpty()) return null
        if (!manual && st.preferences.repeatMode == RepeatModePref.ONE) {
            return st.currentIndex
        }
        if (st.preferences.shuffleEnabled && st.queue.size > 1) {
            return st.plannedNextIndex?.takeIf { it in st.queue.indices && it != st.currentIndex }
                ?: pickRandomIndex(st.queue.size, setOf(st.currentIndex))
        }
        val next = st.currentIndex + 1
        return when {
            next < st.queue.size -> next
            st.preferences.repeatMode == RepeatModePref.ALL -> 0
            else -> null
        }
    }

    private fun resolveBestPlaybackUri(track: Track): String {
        val playable = repository.resolvePlayableTrack(track)
        if (playable.isOfflineCached) return playable.playbackUri
        val precached = repository.downloadManager.getPrecachedFile(playable.id)
        if (precached != null) return "file://${precached.absolutePath}"
        return playable.playbackUri
    }

    private fun buildMediaItem(track: Track): MediaItem {
        val playable = repository.resolvePlayableTrack(track)
        val uri = if (playable.isOfflineCached) {
            playable.playbackUri
        } else {
            repository.downloadManager.getPrecachedFile(playable.id)?.let { "file://${it.absolutePath}" }
                ?: playable.playbackUri
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(playable.title)
            .setArtist(playable.artist)
            .setAlbumTitle(playable.album)
            .setArtworkUri(playable.artworkModel?.let { Uri.parse(it) })
            .build()
        return MediaItem.Builder()
            .setMediaId(playable.id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun resolveUpcomingTrackForPrequeue(st: PlayerUiState): Track? {
        if (externalPartyMode || sleepEndAtMs == -1L) return null
        if (st.preferences.repeatMode == RepeatModePref.ONE) return null
        val nextIdx = resolveNextIndex(st, manual = false) ?: return null
        if (nextIdx == st.currentIndex) return null
        return st.queue.getOrNull(nextIdx)
    }

    /**
     * Keeps the active ExoPlayer timeline populated with [current, next] so
     * track endings transition natively and gaplessly inside the foreground
     * media session even when the device screen is locked.
     */
    private fun syncUpcomingPrequeue(player: ExoPlayer = activePlayer) {
        if (isCrossfading && player === activePlayer) return
        val itemCount = player.mediaItemCount
        if (itemCount == 0) return
        val curIdx = player.currentMediaItemIndex
        if (curIdx !in 0 until itemCount) return

        val nextTrack = resolveUpcomingTrackForPrequeue(_state.value)
        if (nextTrack == null) {
            if (itemCount > curIdx + 1) {
                player.removeMediaItems(curIdx + 1, itemCount)
            }
            return
        }

        // Smart background pre-cache of the next track (respects user toggle + Wi-Fi-only guard)
        repository.downloadManager.precacheNextTrack(nextTrack)

        val targetId = nextTrack.id.toString()
        val targetUri = resolveBestPlaybackUri(nextTrack)
        val existingNextIdx = curIdx + 1
        if (existingNextIdx < itemCount) {
            val existing = player.getMediaItemAt(existingNextIdx)
            val existingUri = existing.localConfiguration?.uri?.toString()
            if (existing.mediaId == targetId && existingUri == targetUri) {
                if (itemCount > existingNextIdx + 1) {
                    player.removeMediaItems(existingNextIdx + 1, itemCount)
                }
                return
            }
            player.removeMediaItems(existingNextIdx, itemCount)
        }
        player.addMediaItem(buildMediaItem(nextTrack))
    }

    private fun loadAndPlayTrackOnActive(track: Track, startMs: Long, shouldPlay: Boolean) {
        lastSavedTickSec = -10L
        playRecordedForTrackId = null

        val player = activePlayer
        syncRepeatMode(player, _state.value.preferences.repeatMode)
        val initialItems = buildList {
            add(buildMediaItem(track))
            resolveUpcomingTrackForPrequeue(_state.value)?.let { upcoming ->
                add(buildMediaItem(upcoming))
            }
        }
        // Replace timeline directly without stop()/clearMediaItems() so the
        // foreground MediaLibrarySession never briefly drops to an empty player.
        player.setMediaItems(initialItems, 0, startMs.coerceAtLeast(0L))
        player.prepare()
        applyNormalizationVolume(player, track, _state.value.preferences)
        player.playWhenReady = shouldPlay
        if (shouldPlay) player.play() else player.pause()

        val initialDurMs = (track.durationSec * 1000).toLong().coerceAtLeast(0L)
        _progressState.value = PlaybackProgress(positionMs = startMs, durationMs = initialDurMs)
        _state.update {
            it.copy(
                positionMs = startMs,
                durationMs = initialDurMs,
                isPlaying = shouldPlay,
                playbackError = null
            )
        }
        onUserTransportAction?.invoke(track, shouldPlay, startMs)
        enrichTrackTelemetry(track)
        maybeTopUpVibeQueue(track)
    }

    private fun handleTrackEndedNaturally() {
        val st = _state.value
        val finishedTrack = st.currentTrack
        val durMs = _progressState.value.durationMs.takeIf { it > 0L } ?: st.durationMs
        if (finishedTrack != null) {
            scope.launch {
                repository.savePlayback(
                    finishedTrack.id,
                    positionSec = 0.0,
                    durationSec = (durMs / 1000.0).coerceAtLeast(finishedTrack.durationSec),
                    finished = true
                )
            }
        }
        if (sleepEndAtMs == -1L) {
            setSleepTimer(SleepTimerOption.OFF)
            activePlayer.pause()
            _state.update { it.copy(isPlaying = false) }
            return
        }
        if (st.preferences.repeatMode == RepeatModePref.ONE && finishedTrack != null) {
            seekTo(0L)
            activePlayer.play()
            return
        }
        val nextIdx = resolveNextIndex(st, manual = false)
        if (nextIdx != null) {
            advanceToIndex(nextIdx, autoPlay = true)
            return
        }

        // Queue reached the end with Repeat Off: automatically fetch similar Vibe songs.
        if (!externalPartyMode && finishedTrack != null) {
            scope.launch {
                val exclude = _state.value.queue.map { it.id }.toSet()
                val fresh = repository.getSeedMix(
                    finishedTrack.id,
                    count = 15,
                    mode = "vibe",
                    excludeIds = exclude
                ).getOrNull()?.filter { it.id !in exclude }.orEmpty()

                if (fresh.isNotEmpty()) {
                    val startNextIdx = _state.value.queue.size
                    _state.update { cur -> cur.copy(queue = cur.queue + fresh, vibeMode = true) }
                    advanceToIndex(startNextIdx, autoPlay = true)
                } else {
                    _progressState.update { it.copy(positionMs = 0L) }
                    _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                }
            }
        } else {
            _progressState.update { it.copy(positionMs = 0L) }
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
        }
    }

    private fun enrichTrackTelemetry(track: Track) {
        scope.launch {
            val fav = repository.checkFavorite(track.id)
            if (_state.value.currentTrack?.id == track.id) {
                _state.update { it.copy(isCurrentFavorite = fav) }
            }
        }
        if (!track.analyzed) {
            scope.launch {
                val res = repository.analyzeTrack(track.id)
                if (res != null && res.analyzed) {
                    updateTrackInQueue(track.id) { t ->
                        t.copy(
                            bpm = res.bpm ?: t.bpm,
                            musicalKey = res.musicalKey ?: t.musicalKey,
                            introEnd = res.introEnd ?: t.introEnd,
                            outroStart = res.outroStart ?: t.outroStart,
                            durationSec = res.duration ?: t.durationSec,
                            analyzed = true
                        )
                    }
                }
            }
        }
        if (track.loudness == null) {
            scope.launch {
                val loud = repository.measureLoudness(track.id)
                if (loud?.loudness != null) {
                    updateTrackInQueue(track.id) { t ->
                        t.copy(loudness = loud.loudness, peakDb = loud.peakDb ?: t.peakDb)
                    }
                    val current = _state.value.currentTrack
                    if (current?.id == track.id && !isCrossfading) {
                        applyNormalizationVolume(activePlayer, current, _state.value.preferences)
                    }
                }
            }
        }
    }

    /**
     * Proactively fetches similar Vibe tracks when nearing the end of any queue
     * (including single-track playback) so the next track can be pre-queued
     * natively before the phone hits the end of the song while locked.
     */
    private fun maybeTopUpVibeQueue(track: Track) {
        val st = _state.value
        if (externalPartyMode || sleepEndAtMs == -1L) return
        if (st.preferences.repeatMode != RepeatModePref.OFF) return
        if (st.preferences.shuffleEnabled && st.queue.size > 1) return

        val remaining = (st.queue.size - 1 - st.currentIndex).coerceAtLeast(0)
        val threshold = if (st.vibeMode) 3 else 2
        if (remaining > threshold) return

        val now = System.currentTimeMillis()
        if (isFetchingVibeTopUp) return
        if (lastVibeSeedTrackId == track.id && now - lastVibeFetchAtMs < 20_000L) return

        isFetchingVibeTopUp = true
        lastVibeSeedTrackId = track.id
        lastVibeFetchAtMs = now
        scope.launch {
            try {
                val exclude = _state.value.queue.map { it.id }.toSet()
                repository.getSeedMix(track.id, count = 15, mode = "vibe", excludeIds = exclude)
                    .onSuccess { fresh ->
                        if (fresh.isNotEmpty()) {
                            appendTracksToQueue(fresh)
                        }
                    }
            } finally {
                isFetchingVibeTopUp = false
            }
        }
    }

    private fun updateTrackInQueue(trackId: Int, transform: (Track) -> Track) {
        _state.update { st ->
            st.copy(queue = st.queue.map { if (it.id == trackId) transform(it) else it })
        }
    }

    private fun computeNormalizedGain(track: Track?, prefs: PlayerPreferences): Float {
        if (!prefs.normalizeVolume || track?.loudness == null) return 1.0f
        var gainDb = -14.0 - track.loudness
        val peak = track.peakDb
        if (peak != null && peak + gainDb > -1.0) {
            gainDb = -1.0 - peak
        }
        gainDb = gainDb.coerceIn(-12.0, 0.0)
        return 10.0.pow(gainDb / 20.0).toFloat().coerceIn(0.18f, 1.0f)
    }

    private fun applyNormalizationVolume(player: ExoPlayer, track: Track?, prefs: PlayerPreferences) {
        player.volume = computeNormalizedGain(track, prefs)
    }

    private fun startTickerLoop() {
        scope.launch {
            while (isActive) {
                val activelyPlaying = activePlayer.isPlaying || isCrossfading
                delay(if (activelyPlaying || sleepEndAtMs != null) 250L else 600L)
                val st = _state.value
                val track = st.currentTrack
                if (track == null && sleepEndAtMs == null) continue
                val pos = activePlayer.currentPosition.coerceAtLeast(0L)
                val dur = activePlayer.duration.takeIf { it > 0 } ?: (track?.durationSec?.times(1000)?.toLong() ?: 0L)

                val prevProg = _progressState.value
                if (prevProg.positionMs != pos || prevProg.durationMs != dur) {
                    _progressState.value = PlaybackProgress(positionMs = pos, durationMs = dur)
                }

                // Sleep timer countdown with 30s smooth cosine volume fade-out
                val endMs = sleepEndAtMs
                if (endMs != null && endMs > 0L) {
                    val rem = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    if (st.sleepRemainingMs != rem) {
                        _state.update { it.copy(sleepRemainingMs = rem) }
                    }
                    if (rem <= 30000L && activePlayer.isPlaying && transportFadeJob?.isActive != true) {
                        val progress = (rem / 30000f).coerceIn(0f, 1f)
                        val fade = cos(((1f - progress) * PI / 2.0)).toFloat().coerceIn(0.05f, 1f)
                        activePlayer.volume = computeNormalizedGain(track, st.preferences) * fade
                    }
                    if (rem == 0L) {
                        setSleepTimer(SleepTimerOption.OFF)
                        activePlayer.pause()
                        _state.update { it.copy(isPlaying = false) }
                    }
                }

                // Telemetry & screen-on Auto-Mix crossfade trigger.
                // When the screen is locked/off or playing same-album gapless,
                // ExoPlayer advances natively via the pre-queued MediaItem.
                if (track != null && activePlayer.isPlaying) {
                    val posSec = pos / 1000.0
                    val durSec = (dur / 1000.0).coerceAtLeast(track.durationSec)

                    if (playRecordedForTrackId != track.id && durSec > 2.0) {
                        val threshold = min(30.0, maxOf(5.0, durSec * 0.5))
                        if (posSec >= threshold) {
                            playRecordedForTrackId = track.id
                            scope.launch { repository.recordPlay(track.id) }
                        }
                    }

                    if (posSec - lastSavedTickSec >= 10.0) {
                        lastSavedTickSec = posSec.toLong()
                        scope.launch { repository.savePlayback(track.id, posSec, durSec, finished = false) }
                    }

                    if (!isCrossfading &&
                        isScreenInteractive() &&
                        !externalPartyMode &&
                        sleepEndAtMs != -1L &&
                        st.preferences.automixEnabled &&
                        st.preferences.repeatMode != RepeatModePref.ONE &&
                        dur > 15_000L
                    ) {
                        val nextIdx = resolveNextIndex(st, manual = false)
                        val nextTrack = nextIdx?.let { st.queue.getOrNull(it) }
                        if (nextTrack != null) {
                            val sameAlbum = st.preferences.sameAlbumGapless &&
                                track.album.isNotBlank() &&
                                track.album.equals(nextTrack.album, ignoreCase = true)

                            if (!sameAlbum) {
                                val fadeMs = (st.preferences.automixSeconds * 1000L).toLong().coerceIn(1000L, 12000L)
                                val outroTriggerMs = track.outroStart
                                    ?.takeIf { it > 10.0 && it < (durSec - 2.0) }
                                    ?.times(1000.0)?.toLong()
                                    ?: (dur - fadeMs)

                                if (pos >= outroTriggerMs && dur - pos > 800L) {
                                    val actualFade = (dur - pos).coerceAtMost(fadeMs).coerceAtLeast(1500L)
                                    startCrossfadeTo(nextIdx, nextTrack, fadeMs = actualFade, seekIntro = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun startCrossfadeTo(nextIndex: Int, nextTrack: Track, fadeMs: Long, seekIntro: Boolean) {
        if (isCrossfading || !isScreenInteractive()) return
        isCrossfading = true
        crossfadeNextIndex = nextIndex
        crossfadeNextTrack = nextTrack
        _state.update { it.copy(isCrossfading = true) }
        fadeStartMs = System.currentTimeMillis()
        fadeDurationMs = fadeMs

        val outgoing = activePlayer
        val incoming = idlePlayer
        val prefs = _state.value.preferences
        val outgoingTarget = computeNormalizedGain(_state.value.currentTrack, prefs)
        val incomingTarget = computeNormalizedGain(nextTrack, prefs)

        val startAtMs = if (seekIntro && nextTrack.introEnd != null && nextTrack.introEnd > 0.5) {
            (nextTrack.introEnd * 1000.0).toLong()
        } else 0L

        incoming.setMediaItems(listOf(buildMediaItem(nextTrack)), 0, startAtMs)
        incoming.prepare()
        incoming.volume = 0f
        incoming.play()

        crossfadeJob = scope.launch {
            while (isActive && isCrossfading) {
                if (!isScreenInteractive()) {
                    // Screen locked mid-crossfade: finish handoff immediately so sleep cannot stall it.
                    break
                }
                val elapsed = System.currentTimeMillis() - fadeStartMs
                val p = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                val outVol = cos(p * (PI / 2.0)).toFloat() * outgoingTarget
                val inVol = sin(p * (PI / 2.0)).toFloat() * incomingTarget
                outgoing.volume = outVol
                incoming.volume = inVol
                if (p >= 1f) break
                delay(40L)
            }
            if (isCrossfading) {
                completeCrossfadeSwap(nextIndex, nextTrack)
            }
        }
    }

    private fun completeCrossfadeSwap(nextIndex: Int, nextTrack: Track) {
        if (!isCrossfading) return
        crossfadeJob?.cancel()
        crossfadeJob = null

        val outgoing = activePlayer
        val incoming = idlePlayer
        val prefs = _state.value.preferences
        val incomingTarget = computeNormalizedGain(nextTrack, prefs)

        transferAudioFocusTo(incoming = incoming, outgoing = outgoing)
        outgoing.pause()
        outgoing.stop()
        outgoing.clearMediaItems()
        activeIsA = !activeIsA
        isCrossfading = false
        crossfadeNextIndex = -1
        crossfadeNextTrack = null

        incoming.volume = incomingTarget
        incoming.playWhenReady = true
        if (!incoming.isPlaying && incoming.playbackState != Player.STATE_ENDED) {
            incoming.play()
        }
        equalizerController.attachToSession(incoming.audioSessionId)
        _activeDeckFlow.value = incoming

        val st = _state.value
        val nextPlanned = if (st.preferences.shuffleEnabled && st.queue.size > 1) {
            st.plannedAfterIndex?.takeIf { it != nextIndex && it in st.queue.indices }
                ?: pickRandomIndex(st.queue.size, setOf(nextIndex))
        } else null
        val afterPlanned = if (st.preferences.shuffleEnabled && st.queue.size > 2 && nextPlanned != null) {
            pickRandomIndex(st.queue.size, setOf(nextIndex, nextPlanned))
        } else null

        val nextDur = incoming.duration.takeIf { d -> d > 0 }
            ?: (nextTrack.durationSec * 1000).toLong()
        _progressState.value = PlaybackProgress(
            positionMs = incoming.currentPosition.coerceAtLeast(0L),
            durationMs = nextDur
        )
        _state.update {
            it.copy(
                currentIndex = nextIndex,
                plannedNextIndex = nextPlanned,
                plannedAfterIndex = afterPlanned,
                isCrossfading = false,
                isPlaying = incoming.playWhenReady,
                durationMs = nextDur,
                playbackError = null
            )
        }
        consecutiveAutoErrors = 0
        retriedTrackId = null
        playRecordedForTrackId = null
        lastSavedTickSec = -10L
        syncRepeatMode(incoming, _state.value.preferences.repeatMode)
        syncUpcomingPrequeue(incoming)
        enrichTrackTelemetry(nextTrack)
        maybeTopUpVibeQueue(nextTrack)
    }

    private fun cancelCrossfade() {
        crossfadeJob?.cancel()
        crossfadeJob = null
        crossfadeNextIndex = -1
        crossfadeNextTrack = null
        if (isCrossfading) {
            idlePlayer.pause()
            idlePlayer.stop()
            idlePlayer.clearMediaItems()
            isCrossfading = false
            _state.update { it.copy(isCrossfading = false) }
        }
    }

    fun stopAndClear() {
        cancelTransportFade()
        cancelCrossfade()
        errorRecoveryJob?.cancel()
        sleepEndAtMs = null
        lastSavedTickSec = -10L
        playRecordedForTrackId = null
        consecutiveAutoErrors = 0
        retriedTrackId = null
        isFetchingVibeTopUp = false
        lastVibeSeedTrackId = null
        deckA.repeatMode = Player.REPEAT_MODE_OFF
        deckB.repeatMode = Player.REPEAT_MODE_OFF
        deckA.pause()
        deckA.stop()
        deckA.clearMediaItems()
        deckB.pause()
        deckB.stop()
        deckB.clearMediaItems()
        activeIsA = true
        transferAudioFocusTo(incoming = deckA, outgoing = deckB)
        _activeDeckFlow.value = deckA
        val keptPrefs = _state.value.preferences
        _state.update { PlayerUiState(preferences = keptPrefs) }
        _progressState.value = PlaybackProgress()
    }

    fun release() {
        cancelTransportFade()
        cancelCrossfade()
        errorRecoveryJob?.cancel()
        equalizerController.release()
        deckA.release()
        deckB.release()
    }
}
