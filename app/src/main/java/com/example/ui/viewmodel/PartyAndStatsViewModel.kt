package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.ListeningStatsDto
import com.example.data.remote.PartySnapshotDto
import com.example.data.repository.PiFlixRepository
import com.example.domain.model.Track
import com.example.domain.model.toDomain
import com.example.player.MusicPlayerController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class StatsPeriod(val apiValue: String, val label: String) {
    MONTH("month", "30 Days"),
    YEAR("year", "1 Year"),
    ALL("all", "All Time")
}

data class StatsUiState(
    val isLoading: Boolean = true,
    val period: StatsPeriod = StatsPeriod.MONTH,
    val stats: ListeningStatsDto? = null,
    val errorMessage: String? = null
)

data class WatchPartyUiState(
    val activeParty: PartySnapshotDto? = null,
    val isBusy: Boolean = false,
    val joinCodeInput: String = "",
    val chatInput: String = "",
    val syncStatus: String? = null,
    val errorMessage: String? = null
)

class PartyAndStatsViewModel(
    private val repository: PiFlixRepository,
    private val playerController: MusicPlayerController
) : ViewModel() {

    private val _statsState = MutableStateFlow(StatsUiState())
    val statsState: StateFlow<StatsUiState> = _statsState.asStateFlow()

    private val _partyState = MutableStateFlow(WatchPartyUiState())
    val partyState: StateFlow<WatchPartyUiState> = _partyState.asStateFlow()

    private var partyPollJob: Job? = null
    private var lastHostPushMs = 0L

    fun loadStats(period: StatsPeriod = _statsState.value.period) {
        viewModelScope.launch {
            _statsState.update { it.copy(isLoading = true, period = period, errorMessage = null) }
            repository.getStats(period.apiValue).onSuccess { data ->
                _statsState.update { it.copy(isLoading = false, stats = data) }
            }.onFailure { err ->
                _statsState.update {
                    it.copy(isLoading = false, errorMessage = err.localizedMessage ?: "Failed to load stats")
                }
            }
        }
    }

    fun updateJoinCode(code: String) {
        val cleaned = code.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _partyState.update { it.copy(joinCodeInput = cleaned, errorMessage = null) }
    }

    fun updateChatInput(text: String) {
        _partyState.update { it.copy(chatInput = text.take(300)) }
    }

    fun startPartyFromTrack(track: Track, positionSec: Double = 0.0) {
        viewModelScope.launch {
            _partyState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.createParty(track.id, positionSec).onSuccess { snap ->
                _partyState.update {
                    it.copy(
                        isBusy = false,
                        activeParty = snap,
                        syncStatus = "Hosting room ${snap.code}"
                    )
                }
                playerController.playFromPartySync(track, (positionSec * 1000).toLong(), shouldPlay = true)
                pushHostState(snap.code, track.id, true, positionSec)
                attachPartySyncLoop(snap.code)
            }.onFailure { err ->
                _partyState.update {
                    it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Unable to host party")
                }
            }
        }
    }

    fun joinParty() {
        val code = _partyState.value.joinCodeInput.trim()
        if (code.length < 4) {
            _partyState.update { it.copy(errorMessage = "Enter a valid room code.") }
            return
        }
        viewModelScope.launch {
            _partyState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.joinParty(code).onSuccess { snap ->
                if (snap.kind != "audio") {
                    repository.leaveParty(snap.code)
                    _partyState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "That room is a video room. Pflix Music supports music Watch Parties only."
                        )
                    }
                    return@onSuccess
                }
                _partyState.update {
                    it.copy(
                        isBusy = false,
                        activeParty = snap,
                        joinCodeInput = "",
                        syncStatus = "Synced with host ${snap.hostName}"
                    )
                }
                applyGuestSync(snap)
                attachPartySyncLoop(snap.code)
            }.onFailure { err ->
                _partyState.update {
                    it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Room not found or expired.")
                }
            }
        }
    }

    fun sendChat() {
        val code = _partyState.value.activeParty?.code ?: return
        val msg = _partyState.value.chatInput.trim()
        if (msg.isEmpty()) return
        viewModelScope.launch {
            _partyState.update { it.copy(chatInput = "", errorMessage = null) }
            repository.sendPartyChat(code, msg).onSuccess { snap ->
                _partyState.update { it.copy(activeParty = snap) }
            }.onFailure { err ->
                _partyState.update { st ->
                    st.copy(
                        chatInput = st.chatInput.ifBlank { msg },
                        errorMessage = err.localizedMessage ?: "Could not send message"
                    )
                }
            }
        }
    }

    fun leaveParty() {
        val code = _partyState.value.activeParty?.code
        partyPollJob?.cancel()
        playerController.setPartyCallbacks(isPartyMember = false, onTransport = null)
        _partyState.update {
            it.copy(activeParty = null, syncStatus = null, errorMessage = null)
        }
        if (code != null) {
            viewModelScope.launch { repository.leaveParty(code) }
        }
    }

    private fun attachPartySyncLoop(code: String) {
        partyPollJob?.cancel()
        playerController.setPartyCallbacks(isPartyMember = true) { track, isPlaying, posMs ->
            val currentParty = _partyState.value.activeParty
            if (currentParty != null && currentParty.code == code && currentParty.isHost) {
                val now = System.currentTimeMillis()
                if (now - lastHostPushMs > 300L) {
                    lastHostPushMs = now
                    pushHostState(code, track.id, isPlaying, posMs / 1000.0)
                }
            }
        }

        partyPollJob = viewModelScope.launch {
            while (isActive) {
                delay(1500L)
                val current = _partyState.value.activeParty ?: break
                if (current.isHost) {
                    val pState = playerController.state.value
                    val currTrack = pState.currentTrack
                    if (currTrack != null && pState.isPlaying) {
                        repository.pushPartyState(
                            code = code,
                            trackId = currTrack.id,
                            playing = true,
                            positionSec = playerController.progressState.value.positionMs / 1000.0
                        ).onSuccess { snap ->
                            _partyState.update { it.copy(activeParty = snap) }
                        }
                    } else {
                        repository.pollPartyState(code).onSuccess { snap ->
                            _partyState.update { it.copy(activeParty = snap) }
                        }.onFailure { err ->
                            handleRoomClosed(err.localizedMessage)
                        }
                    }
                } else {
                    repository.pollPartyState(code).onSuccess { snap ->
                        if (snap.kind != "audio") {
                            leaveParty()
                            return@launch
                        }
                        _partyState.update {
                            it.copy(
                                activeParty = snap,
                                syncStatus = if (snap.isHost) "You are now Host" else "Synced with ${snap.hostName}"
                            )
                        }
                        if (!snap.isHost) applyGuestSync(snap)
                    }.onFailure { err ->
                        handleRoomClosed(err.localizedMessage)
                    }
                }
            }
        }
    }

    private fun pushHostState(code: String, trackId: Int, playing: Boolean, posSec: Double) {
        viewModelScope.launch {
            repository.pushPartyState(code, trackId, playing, posSec).onSuccess { snap ->
                _partyState.update { it.copy(activeParty = snap) }
            }
        }
    }

    private fun applyGuestSync(snap: PartySnapshotDto) {
        val track = snap.track?.toDomain() ?: return
        playerController.playFromPartySync(
            track = track,
            positionMs = (snap.position * 1000.0).toLong().coerceAtLeast(0L),
            shouldPlay = snap.playing
        )
    }

    private fun handleRoomClosed(msg: String?) {
        partyPollJob?.cancel()
        playerController.setPartyCallbacks(isPartyMember = false, onTransport = null)
        _partyState.update {
            it.copy(
                activeParty = null,
                syncStatus = null,
                errorMessage = msg ?: "Watch Party room ended."
            )
        }
    }

    override fun onCleared() {
        partyPollJob?.cancel()
        playerController.setPartyCallbacks(isPartyMember = false, onTransport = null)
        super.onCleared()
    }
}
