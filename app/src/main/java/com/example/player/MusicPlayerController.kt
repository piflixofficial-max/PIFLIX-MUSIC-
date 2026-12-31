package com.example.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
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
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.local.PlayerPreferences
import com.example.data.local.RepeatModePref
import com.example.data.local.SettingsDataStore
import com.example.data.remote.PiFlixConfig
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
    private var fadeStartMs = 0L
    private var fadeDurationMs = 8000L
    private var lastSavedTickSec = -10L
    private var playRecordedForTrackId: Int? = null
    private var sleepEndAtMs: Long? = null
    private var externalPartyMode = false
    private var onUserTransportAction: ((Track, Boolean, Long) -> Unit)? = null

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
                _state.update { it.copy(preferences = prefs) }
                equalizerController.applyGains(prefs.eqBassDb, prefs.eqMidDb, prefs.eqTrebleDb)
                if (!isCrossfading) {
                    applyNormalizationVolume(activePlayer, _state.value.currentTrack, prefs)
                }
                if (prefs.shuffleEnabled && _state.value.queue.size > 1 && _state.value.plannedNextIndex == null) {
                    recomputeShufflePlan()
                }
            }
        }

        startTickerLoop()
    }

    private fun buildDeck(isPrimaryListener: Boolean): ExoPlayer {
        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttrs, isPrimaryListener)
            .setHandleAudioBecomingNoisy(true)
            .setLooper(Looper.getMainLooper())
            .build()
            .apply {
                addListener(createDeckListener(this))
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

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (player !== activePlayer) return
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                Player.STATE_READY -> {
                    val dur = player.duration.takeIf { it > 0 } ?: 0L
                    _progressState.update { it.copy(durationMs = dur) }
                    _state.update { it.copy(isBuffering = false, durationMs = dur, playbackError = null) }
                    equalizerController.attachToSession(player.audioSessionId)
                    applyNormalizationVolume(player, _state.value.currentTrack, _state.value.preferences)
                }
                Player.STATE_ENDED -> {
                    _state.update { it.copy(isBuffering = false) }
                    if (!isCrossfading) {
                        handleTrackEndedNaturally()
                    }
                }
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (player === activePlayer) {
                val httpErr = error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
                val message = when {
                    httpErr?.responseCode == 404 -> "Track unavailable on server (404)"
                    httpErr?.responseCode == 401 -> "Session expired — please sign in again"
                    httpErr != null -> "Stream error (${httpErr.responseCode})"
                    else -> "Playback failed: ${error.errorCodeName}"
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
    }

    fun setPartyCallbacks(
        isPartyMember: Boolean,
        onTransport: ((Track, Boolean, Long) -> Unit)?
    ) {
        externalPartyMode = isPartyMember
        onUserTransportAction = onTransport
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
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIdx,
                plannedNextIndex = null,
                plannedAfterIndex = null,
                vibeMode = vibeMode,
                automixSetActive = automixSet,
                playbackError = null
            )
        }
        if (_state.value.preferences.shuffleEnabled && tracks.size > 1) {
            recomputeShufflePlan()
        }
        loadAndPlayTrackOnActive(tracks[safeIdx], startPositionMs, shouldPlay = true)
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
        val current = _state.value.currentTrack
        if (current?.id == track.id) {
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
            cancelCrossfade()
            _state.update {
                it.copy(
                    queue = listOf(track),
                    currentIndex = 0,
                    plannedNextIndex = null,
                    plannedAfterIndex = null,
                    vibeMode = false,
                    automixSetActive = false
                )
            }
            loadAndPlayTrackOnActive(track, positionMs, shouldPlay = shouldPlay)
        }
    }

    fun togglePlayPause() {
        val track = _state.value.currentTrack ?: return
        if (activePlayer.isPlaying) {
            activePlayer.pause()
            onUserTransportAction?.invoke(track, false, activePlayer.currentPosition)
        } else {
            activePlayer.play()
            onUserTransportAction?.invoke(track, true, activePlayer.currentPosition)
        }
    }

    fun seekTo(positionMs: Long) {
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
        cancelCrossfade()
        val nextIdx = resolveNextIndex(st, manual = true) ?: return
        advanceToIndex(nextIdx, autoPlay = true)
    }

    fun skipToPrevious() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        if (activePlayer.currentPosition > 3500L) {
            seekTo(0L)
            return
        }
        cancelCrossfade()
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
        cancelCrossfade()
        advanceToIndex(index, autoPlay = true)
    }

    fun playNextInQueue(track: Track) {
        _state.update { st ->
            if (st.queue.isEmpty() || st.currentIndex < 0) {
                return@update st.copy(queue = listOf(track), currentIndex = 0)
            }
            val insertAt = (st.currentIndex + 1).coerceAtMost(st.queue.size)
            val updated = st.queue.toMutableList().apply { add(insertAt, track) }
            st.copy(queue = updated, plannedNextIndex = insertAt)
        }
        if (_state.value.queue.size == 1 && activePlayer.mediaItemCount == 0) {
            loadAndPlayTrackOnActive(track, 0L, shouldPlay = true)
        }
    }

    fun addToQueue(track: Track) {
        val wasEmpty = _state.value.queue.isEmpty()
        _state.update { st ->
            val updated = st.queue + track
            st.copy(
                queue = updated,
                currentIndex = if (wasEmpty) 0 else st.currentIndex
            )
        }
        if (wasEmpty) {
            loadAndPlayTrackOnActive(track, 0L, shouldPlay = true)
        }
    }

    fun appendTracksToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        _state.update { st ->
            val existingIds = st.queue.map { it.id }.toSet()
            val fresh = tracks.filter { it.id !in existingIds }
            st.copy(queue = st.queue + fresh)
        }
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
    }

    fun removeFromQueue(index: Int) {
        val st = _state.value
        if (index !in st.queue.indices || index == st.currentIndex) return
        _state.update { state ->
            val mutable = state.queue.toMutableList().apply { removeAt(index) }
            val newCurr = if (index < state.currentIndex) state.currentIndex - 1 else state.currentIndex
            state.copy(queue = mutable, currentIndex = newCurr, plannedNextIndex = null, plannedAfterIndex = null)
        }
    }

    fun clearUpcomingQueue() {
        _state.update { st ->
            val current = st.currentTrack ?: return@update st.copy(queue = emptyList(), currentIndex = -1)
            st.copy(queue = listOf(current), currentIndex = 0, plannedNextIndex = null, plannedAfterIndex = null)
        }
    }

    fun toggleShuffle() {
        val next = !_state.value.preferences.shuffleEnabled
        scope.launch { settingsDataStore.setShuffleEnabled(next) }
        _state.update { st ->
            val updated = st.copy(preferences = st.preferences.copy(shuffleEnabled = next))
            updated
        }
        if (next) recomputeShufflePlan()
        else _state.update { it.copy(plannedNextIndex = null, plannedAfterIndex = null) }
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

    private fun buildMediaItem(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(track.artworkModel?.let { Uri.parse(it) })
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(track.playbackUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun loadAndPlayTrackOnActive(track: Track, startMs: Long, shouldPlay: Boolean) {
        lastSavedTickSec = -10L
        playRecordedForTrackId = null

        val player = activePlayer
        player.stop()
        player.clearMediaItems()
        player.setMediaItem(buildMediaItem(track))
        player.prepare()
        if (startMs > 0L) player.seekTo(startMs)
        applyNormalizationVolume(player, track, _state.value.preferences)
        player.playWhenReady = shouldPlay
        if (shouldPlay) player.play() else player.pause()

        val initialDurMs = (track.durationSec * 1000).toLong().coerceAtLeast(0L)
        _progressState.value = PlaybackProgress(positionMs = startMs, durationMs = initialDurMs)
        _state.update {
            it.copy(
                positionMs = startMs,
                durationMs = initialDurMs,
                isPlaying = shouldPlay
            )
        }
        onUserTransportAction?.invoke(track, shouldPlay, startMs)
        enrichTrackTelemetry(track)
        checkFavoriteAndMaybeTopUpVibe(track)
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

    private fun checkFavoriteAndMaybeTopUpVibe(track: Track) {
        val st = _state.value
        if (st.vibeMode && !externalPartyMode) {
            val remaining = (st.queue.size - 1 - st.currentIndex).coerceAtLeast(0)
            if (remaining <= 3) {
                scope.launch {
                    val exclude = _state.value.queue.map { it.id }.toSet()
                    repository.getSeedMix(track.id, count = 15, mode = "vibe", excludeIds = exclude)
                        .onSuccess { fresh -> appendTracksToQueue(fresh) }
                }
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
                    if (rem <= 30000L && activePlayer.isPlaying) {
                        val progress = (rem / 30000f).coerceIn(0f, 1f)
                        val fade = kotlin.math.cos(((1f - progress) * kotlin.math.PI / 2.0)).toFloat().coerceIn(0.05f, 1f)
                        activePlayer.volume = computeNormalizedGain(track, st.preferences) * fade
                    }
                    if (rem == 0L) {
                        setSleepTimer(SleepTimerOption.OFF)
                        activePlayer.pause()
                        _state.update { it.copy(isPlaying = false) }
                    }
                }

                // Telemetry & AutoMix trigger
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

                    if (!isCrossfading && !externalPartyMode && sleepEndAtMs != -1L &&
                        st.preferences.repeatMode != RepeatModePref.ONE && dur > 15_000L
                    ) {
                        val nextIdx = resolveNextIndex(st, manual = false)
                        val nextTrack = nextIdx?.let { st.queue.getOrNull(it) }
                        if (nextTrack != null) {
                            val sameAlbum = st.preferences.sameAlbumGapless &&
                                track.album.isNotBlank() &&
                                track.album.equals(nextTrack.album, ignoreCase = true)

                            if (sameAlbum) {
                                if (dur - pos <= 350L) {
                                    startCrossfadeTo(nextIdx, nextTrack, fadeMs = 250L, seekIntro = false)
                                }
                            } else if (st.preferences.automixEnabled) {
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
        if (isCrossfading) return
        isCrossfading = true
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

        incoming.stop()
        incoming.clearMediaItems()
        incoming.setMediaItem(buildMediaItem(nextTrack))
        incoming.prepare()
        if (startAtMs > 0L) incoming.seekTo(startAtMs)
        incoming.volume = 0f
        incoming.play()

        crossfadeJob = scope.launch {
            while (isActive && isCrossfading) {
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
                outgoing.pause()
                outgoing.stop()
                outgoing.clearMediaItems()
                activeIsA = !activeIsA
                isCrossfading = false
                incoming.volume = incomingTarget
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
                        isPlaying = incoming.isPlaying,
                        durationMs = nextDur
                    )
                }
                playRecordedForTrackId = null
                lastSavedTickSec = -10L
                enrichTrackTelemetry(nextTrack)
                checkFavoriteAndMaybeTopUpVibe(nextTrack)
            }
        }
    }

    private fun cancelCrossfade() {
        crossfadeJob?.cancel()
        crossfadeJob = null
        if (isCrossfading) {
            idlePlayer.pause()
            idlePlayer.stop()
            idlePlayer.clearMediaItems()
            isCrossfading = false
            _state.update { it.copy(isCrossfading = false) }
        }
    }

    fun stopAndClear() {
        cancelCrossfade()
        deckA.pause()
        deckA.stop()
        deckA.clearMediaItems()
        deckB.pause()
        deckB.stop()
        deckB.clearMediaItems()
        _state.update { PlayerUiState() }
        _progressState.value = PlaybackProgress()
    }

    fun release() {
        cancelCrossfade()
        equalizerController.release()
        deckA.release()
        deckB.release()
    }
}
