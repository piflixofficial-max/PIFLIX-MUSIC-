package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineTrackEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.MusicJobStatusDto
import com.example.data.remote.ResumeResponse
import com.example.data.repository.PiFlixRepository
import com.example.domain.model.DownloadProgress
import com.example.domain.model.SmartMix
import com.example.domain.model.Track
import com.example.domain.model.UserPlaylist
import com.example.domain.model.toDomain
import com.example.player.MusicPlayerController
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class LibraryFilter {
    ALL,
    LIKED,
    OFFLINE
}

enum class LibrarySort(val apiValue: String, val label: String) {
    ADDED("added", "Date Added"),
    TITLE("title", "Title"),
    ARTIST("artist", "Artist"),
    YEAR("year", "Year"),
    PLAYS("plays", "Most Played")
}

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val resumeTrack: ResumeResponse? = null,
    val smartMixes: List<SmartMix> = emptyList(),
    val userPlaylists: List<UserPlaylist> = emptyList(),
    val pinnedPlaylistIds: Set<Int> = emptySet(),
    val heavyTracks: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val offlineCount: Int = 0,
    val errorMessage: String? = null
)

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val sort: LibrarySort = LibrarySort.ADDED,
    val filter: LibraryFilter = LibraryFilter.ALL,
    val tracks: List<Track> = emptyList(),
    val offlineTracks: List<Track> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val offlineIds: Set<Int> = emptySet(),
    val downloads: Map<Int, DownloadProgress> = emptyMap(),
    val isOfflineFallback: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class PlaylistsUiState(
    val isLoading: Boolean = true,
    val smartMixes: List<SmartMix> = emptyList(),
    val userPlaylists: List<UserPlaylist> = emptyList(),
    val pinnedPlaylistIds: Set<Int> = emptySet(),
    val importStatus: MusicJobStatusDto? = null,
    val errorMessage: String? = null
)

@Immutable
data class PlaylistDetailUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val subtitle: String = "",
    val isSmartMix: Boolean = false,
    val playlistId: Int? = null,
    val smartSlug: String? = null,
    val tracks: List<Track> = emptyList(),
    val pickerTracks: List<Track> = emptyList(),
    val errorMessage: String? = null
)

class LibraryViewModel(
    private val repository: PiFlixRepository,
    private val playerController: MusicPlayerController,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _libraryState = MutableStateFlow(LibraryUiState())
    val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()

    private val _playlistsState = MutableStateFlow(PlaylistsUiState())
    val playlistsState: StateFlow<PlaylistsUiState> = _playlistsState.asStateFlow()

    private val _detailState = MutableStateFlow(PlaylistDetailUiState())
    val detailState: StateFlow<PlaylistDetailUiState> = _detailState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val rawTracks = MutableStateFlow<List<Track>>(emptyList())
    private val offlineMap = MutableStateFlow<Map<Int, OfflineTrackEntity>>(emptyMap())
    private var searchJob: Job? = null
    private var libraryRefreshJob: Job? = null
    private var detailLoadJob: Job? = null
    private var importPollJob: Job? = null

    init {
        observeOfflineAndDownloads()
        viewModelScope.launch {
            settingsDataStore.recentSearchesFlow.collect { recent ->
                _libraryState.update { it.copy(recentSearches = recent) }
            }
        }
        viewModelScope.launch {
            settingsDataStore.pinnedPlaylistsFlow.collect { pinned ->
                _homeState.update { it.copy(pinnedPlaylistIds = pinned) }
                _playlistsState.update { it.copy(pinnedPlaylistIds = pinned) }
            }
        }
    }

    private fun observeOfflineAndDownloads() {
        viewModelScope.launch {
            combine(
                rawTracks,
                repository.offlineMapFlow,
                repository.downloadManager.downloads
            ) { tracks, offMap, dls ->
                offlineMap.value = offMap
                val merged = tracks.map { tr ->
                    val off = offMap[tr.id]
                    if (off != null) {
                        tr.copy(
                            localAudioPath = off.localAudioPath,
                            localPosterPath = off.localPosterPath,
                            posterUrl = tr.posterUrl
                        )
                    } else tr.copy(localAudioPath = null, localPosterPath = null)
                }
                Triple(merged, offMap, dls)
            }.collect { (merged, offMap, dls) ->
                val filter = _libraryState.value.filter
                val finalTracks = if (filter == LibraryFilter.OFFLINE) {
                    val offTracks = offMap.values.map { it.toDomain() }
                    val q = _libraryState.value.searchQuery
                    if (q.isBlank()) offTracks else offTracks.filter {
                        it.title.contains(q, ignoreCase = true) ||
                            it.artist.contains(q, ignoreCase = true) ||
                            it.album.contains(q, ignoreCase = true)
                    }
                } else {
                    merged
                }

                val allOfflineTracks = offMap.values
                    .sortedByDescending { it.savedAtMs }
                    .map { it.toDomain() }

                _libraryState.update {
                    it.copy(
                        tracks = finalTracks,
                        offlineTracks = allOfflineTracks,
                        offlineIds = offMap.keys,
                        downloads = dls
                    )
                }
                _homeState.update { home ->
                    home.copy(
                        offlineCount = offMap.size,
                        heavyTracks = home.heavyTracks.map { tr ->
                            val off = offMap[tr.id]
                            tr.copy(localAudioPath = off?.localAudioPath, localPosterPath = off?.localPosterPath)
                        },
                        recentTracks = home.recentTracks.map { tr ->
                            val off = offMap[tr.id]
                            tr.copy(localAudioPath = off?.localAudioPath, localPosterPath = off?.localPosterPath)
                        }
                    )
                }

                // Sync offline state into currently shown detail tracks too
                _detailState.update { detail ->
                    detail.copy(tracks = detail.tracks.map { tr ->
                        val off = offMap[tr.id]
                        tr.copy(
                            localAudioPath = off?.localAudioPath,
                            localPosterPath = off?.localPosterPath
                        )
                    })
                }
            }
        }
    }

    fun loadAllInitialData() {
        refreshHome()
        refreshLibrary()
        refreshPlaylists()
    }

    fun markOfflineFallback(active: Boolean) {
        _libraryState.update { it.copy(isOfflineFallback = active) }
    }

    fun refreshHome() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, errorMessage = null) }
            if (_libraryState.value.isOfflineFallback) {
                if (repository.isServerReachable()) {
                    _libraryState.update { it.copy(isOfflineFallback = false) }
                } else {
                    _homeState.update { it.copy(isLoading = false) }
                    return@launch
                }
            }
            val (resume, mixes, userPls, heavy, recent) = coroutineScope {
                val resumeDef = async { repository.getAudioResume() }
                val mixesDef = async { repository.getSmartMixes().getOrDefault(emptyList()) }
                val plsDef = async { repository.getPlaylists().getOrDefault(emptyList()) }
                val heavyDef = async {
                    repository.getAudioTracks(tab = "heavy", sort = "plays", limit = 16)
                        .getOrDefault(emptyList())
                }
                val recentDef = async {
                    repository.getAudioTracks(tab = "audio", sort = "added", limit = 20)
                        .getOrDefault(emptyList())
                }
                HomeLoadResult(
                    resume = resumeDef.await(),
                    mixes = mixesDef.await(),
                    playlists = plsDef.await(),
                    heavy = heavyDef.await(),
                    recent = recentDef.await()
                )
            }

            _homeState.update {
                it.copy(
                    isLoading = false,
                    resumeTrack = resume,
                    smartMixes = mixes,
                    userPlaylists = userPls,
                    heavyTracks = heavy,
                    recentTracks = recent
                )
            }
        }
    }

    fun refreshLibrary() {
        libraryRefreshJob?.cancel()
        libraryRefreshJob = viewModelScope.launch {
            _libraryState.update { it.copy(isLoading = true, errorMessage = null) }
            val st = _libraryState.value
            if (st.isOfflineFallback && st.filter != LibraryFilter.OFFLINE) {
                if (repository.isServerReachable()) {
                    _libraryState.update { it.copy(isOfflineFallback = false) }
                } else {
                    val offTracks = offlineMap.value.values.map { it.toDomain() }
                    rawTracks.value = offTracks
                    _libraryState.update { it.copy(isLoading = false, isOfflineFallback = true) }
                    return@launch
                }
            }
            if (st.filter == LibraryFilter.OFFLINE) {
                val offTracks = offlineMap.value.values.map { it.toDomain() }.filter { tr ->
                    st.searchQuery.isBlank() ||
                        tr.title.contains(st.searchQuery, true) ||
                        tr.artist.contains(st.searchQuery, true) ||
                        tr.album.contains(st.searchQuery, true)
                }
                rawTracks.value = offTracks
                _libraryState.update { it.copy(isLoading = false, isOfflineFallback = false) }
                return@launch
            }

            val tab = if (st.filter == LibraryFilter.LIKED) "favorites" else "audio"
            val favsFuture = repository.getAudioTracks(tab = "favorites")
            val favIds = favsFuture.getOrNull()?.map { it.id }?.toSet() ?: st.favoriteIds

            val res = repository.getAudioTracks(
                tab = tab,
                sort = st.sort.apiValue,
                query = st.searchQuery
            )
            res.onSuccess { list ->
                rawTracks.value = list
                _libraryState.update {
                    it.copy(
                        isLoading = false,
                        favoriteIds = if (tab == "favorites") list.map { t -> t.id }.toSet() else favIds,
                        isOfflineFallback = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _libraryState.update {
                    it.copy(
                        isLoading = false,
                        isOfflineFallback = offlineMap.value.isNotEmpty(),
                        errorMessage = err.localizedMessage ?: "Unable to load tracks"
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _libraryState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(280L)
            if (query.isNotBlank()) {
                settingsDataStore.addRecentSearch(query)
            }
            refreshLibrary()
        }
    }

    fun submitSearchImmediate(query: String) {
        val clean = query.trim()
        _libraryState.update { it.copy(searchQuery = clean) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (clean.isNotBlank()) {
                settingsDataStore.addRecentSearch(clean)
            }
            refreshLibrary()
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            settingsDataStore.removeRecentSearch(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            settingsDataStore.clearRecentSearches()
        }
    }

    fun updateSort(sort: LibrarySort) {
        _libraryState.update { it.copy(sort = sort) }
        refreshLibrary()
    }

    fun updateFilter(filter: LibraryFilter) {
        _libraryState.update { it.copy(filter = filter) }
        refreshLibrary()
    }

    fun refreshPlaylists() {
        viewModelScope.launch {
            _playlistsState.update { it.copy(isLoading = true, errorMessage = null) }
            val smart = repository.getSmartMixes().getOrDefault(emptyList())
            val userPls = repository.getPlaylists()
            val status = repository.getImportStatus()
            val userList = userPls.getOrDefault(emptyList())
            _playlistsState.update {
                it.copy(
                    isLoading = false,
                    smartMixes = smart,
                    userPlaylists = userList,
                    importStatus = status,
                    errorMessage = userPls.exceptionOrNull()?.localizedMessage
                )
            }
            if (userPls.isSuccess) {
                _homeState.update { it.copy(smartMixes = smart.ifEmpty { it.smartMixes }, userPlaylists = userList) }
            }
            if (status?.running == true) {
                startPollingImportStatus()
            }
        }
    }

    fun openUserPlaylist(playlistId: Int) {
        detailLoadJob?.cancel()
        detailLoadJob = viewModelScope.launch {
            _detailState.value = PlaylistDetailUiState(isLoading = true, playlistId = playlistId, isSmartMix = false)
            repository.getPlaylistTracks(playlistId).onSuccess { (name, tracks) ->
                _detailState.value = PlaylistDetailUiState(
                    isLoading = false,
                    title = name,
                    subtitle = "${tracks.size} tracks",
                    isSmartMix = false,
                    playlistId = playlistId,
                    tracks = tracks
                )
            }.onFailure { err ->
                _detailState.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun openSmartMix(slug: String) {
        detailLoadJob?.cancel()
        detailLoadJob = viewModelScope.launch {
            _detailState.value = PlaylistDetailUiState(isLoading = true, smartSlug = slug, isSmartMix = true)
            repository.getSmartMixDetail(slug).onSuccess { (summary, tracks) ->
                _detailState.value = PlaylistDetailUiState(
                    isLoading = false,
                    title = summary.name,
                    subtitle = summary.description,
                    isSmartMix = true,
                    smartSlug = slug,
                    tracks = tracks
                )
            }.onFailure { err ->
                _detailState.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun resumeSuspended(resume: ResumeResponse) {
        val tid = resume.trackId ?: return
        viewModelScope.launch {
            val existing = _homeState.value.recentTracks.find { it.id == tid }
                ?: _homeState.value.heavyTracks.find { it.id == tid }
                ?: offlineMap.value[tid]?.toDomain()
                ?: Track(
                    id = tid,
                    title = resume.title ?: "Resumed Track",
                    artist = resume.artist ?: "Unknown Artist",
                    album = "",
                    durationSec = resume.duration,
                    posterUrl = com.example.data.remote.PiFlixConfig.resolveUrl(resume.poster)
                        ?: com.example.data.remote.PiFlixConfig.posterUrl(tid, 360)
                )
            val playableExisting = repository.resolvePlayableTrack(existing)
            val allRecent = _homeState.value.recentTracks.ifEmpty { listOf(playableExisting) }
            val startIdx = allRecent.indexOfFirst { it.id == playableExisting.id }
            val queue = if (startIdx >= 0) allRecent else listOf(playableExisting) + allRecent
            val idx = if (startIdx >= 0) startIdx else 0
            playerController.playQueue(
                tracks = queue,
                startIndex = idx,
                startPositionMs = (resume.position * 1000.0).toLong().coerceAtLeast(0L)
            )
        }
    }

    fun playTrackInList(track: Track, list: List<Track>, fromAudioHub: Boolean = false) {
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playerController.playQueue(list, startIndex = idx)
        if (fromAudioHub) {
            val prefs = playerController.state.value.preferences
            if (prefs.vibeEnabled && !prefs.shuffleEnabled) {
                viewModelScope.launch {
                    val seedRes = repository.getSeedMix(track.id, count = 30, mode = "vibe")
                    val mixTracks = seedRes.getOrDefault(emptyList())
                    val cur = playerController.state.value.currentTrack
                    if (mixTracks.isNotEmpty() && cur?.id == track.id) {
                        val upcoming = mixTracks.filter { it.id != track.id }
                        if (upcoming.isNotEmpty()) {
                            playerController.clearUpcomingQueue()
                            playerController.appendTracksToQueue(upcoming)
                            playerController.setVibeMode(true)
                        }
                    }
                }
            }
        }
    }

    fun playAll(tracks: List<Track>, shuffle: Boolean) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            settingsDataStore.setShuffleEnabled(shuffle)
            val startIdx = if (shuffle) tracks.indices.random() else 0
            playerController.playQueue(tracks, startIndex = startIdx)
        }
    }

    fun shuffleEntireLibrary() {
        val tracks = _libraryState.value.tracks.ifEmpty { _homeState.value.recentTracks }
        if (tracks.isNotEmpty()) {
            playAll(tracks, shuffle = true)
        }
    }

    fun toggleFavorite(trackId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(trackId).onSuccess { isFav ->
                _libraryState.update { st ->
                    val nextFavs = if (isFav) st.favoriteIds + trackId else st.favoriteIds - trackId
                    st.copy(favoriteIds = nextFavs)
                }
                playerController.updateFavoriteStatus(trackId, isFav)
                _toastEvents.tryEmit(if (isFav) "Added to Favorites" else "Removed from Favorites")
                
                val prefs = settingsDataStore.preferencesFlow.first()
                if (isFav && prefs.autoDownloadLikedOnWifi) {
                    val track = rawTracks.value.find { it.id == trackId }
                    if (track != null && !track.isOfflineCached) {
                        repository.downloadManager.enqueue(track)
                        _toastEvents.tryEmit("Auto-downloading liked song: \"${track.title}\"")
                    }
                }

                if (_libraryState.value.filter == LibraryFilter.LIKED) refreshLibrary()
            }.onFailure {
                _toastEvents.tryEmit("Failed to update Favorites")
            }
        }
    }

    fun setAutoDownloadLikedOnWifi(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoDownloadLikedOnWifi(enabled)
            _toastEvents.tryEmit(if (enabled) "Auto-download liked songs enabled" else "Auto-download liked songs disabled")
        }
    }

    fun downloadOffline(track: Track) {
        repository.downloadManager.enqueue(track)
        _toastEvents.tryEmit("Downloading \"${track.title}\" for offline playback")
    }

    fun downloadAllOffline(tracks: List<Track>) {
        val pending = tracks.filter { !it.isOfflineCached }
        if (pending.isEmpty()) {
            _toastEvents.tryEmit("All tracks already saved offline")
            return
        }
        repository.downloadManager.enqueueAll(pending)
        _toastEvents.tryEmit("Downloading ${pending.size} tracks offline")
    }

    fun removeOffline(trackId: Int) {
        viewModelScope.launch {
            repository.downloadManager.removeOffline(trackId)
            _toastEvents.tryEmit("Removed offline copy")
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            repository.createPlaylist(name).onSuccess {
                _toastEvents.tryEmit("Playlist created")
                refreshPlaylists()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Failed to create playlist")
            }
        }
    }

    fun renamePlaylist(playlistId: Int, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.savePlaylistTitleOverride(playlistId, clean)
            _detailState.update { st ->
                if (st.playlistId == playlistId) st.copy(title = clean) else st
            }
            _playlistsState.update { st ->
                st.copy(userPlaylists = st.userPlaylists.map { if (it.id == playlistId) it.copy(name = clean) else it })
            }
            _homeState.update { st ->
                st.copy(userPlaylists = st.userPlaylists.map { if (it.id == playlistId) it.copy(name = clean) else it })
            }
            _toastEvents.tryEmit("Playlist renamed")
        }
    }

    fun moveTrackInPlaylist(playlistId: Int, fromIndex: Int, toIndex: Int) {
        val current = _detailState.value
        if (current.playlistId != playlistId) return
        if (fromIndex !in current.tracks.indices || toIndex !in current.tracks.indices || fromIndex == toIndex) return
        val reordered = current.tracks.toMutableList().apply {
            val item = removeAt(fromIndex)
            add(toIndex, item)
        }
        _detailState.update { it.copy(tracks = reordered) }
        viewModelScope.launch {
            repository.savePlaylistOrder(playlistId, reordered.map { it.id })
        }
    }

    fun loadTracksForPlaylistPicker() {
        viewModelScope.launch {
            val existing = (rawTracks.value + _libraryState.value.offlineTracks).distinctBy { it.id }
            if (existing.isNotEmpty()) {
                _detailState.update { it.copy(pickerTracks = existing) }
            }
            repository.getAudioTracks(tab = "audio", sort = "title").onSuccess { fetched ->
                val merged = (fetched + _libraryState.value.offlineTracks).distinctBy { it.id }
                _detailState.update { it.copy(pickerTracks = merged) }
            }
        }
    }

    fun addTrackToPlaylist(playlistId: Int, trackId: Int) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId).onSuccess {
                _toastEvents.tryEmit("Added to playlist")
                val track = rawTracks.value.find { it.id == trackId }
                    ?: _detailState.value.pickerTracks.find { it.id == trackId }
                if (track != null && _detailState.value.playlistId == playlistId &&
                    _detailState.value.tracks.none { it.id == trackId }
                ) {
                    val updated = _detailState.value.tracks + repository.resolvePlayableTrack(track)
                    _detailState.update { it.copy(tracks = updated, subtitle = "${updated.size} tracks") }
                    repository.savePlaylistOrder(playlistId, updated.map { it.id })
                }
                if (track != null && !track.isOfflineCached) {
                    repository.downloadManager.enqueue(track)
                    _toastEvents.tryEmit("Auto-downloading playlist track: \"${track.title}\"")
                }
                refreshPlaylists()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Could not add track")
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Int, trackId: Int) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId).onSuccess {
                _toastEvents.tryEmit("Removed from playlist")
                val updated = _detailState.value.tracks.filterNot { it.id == trackId }
                if (_detailState.value.playlistId == playlistId) {
                    _detailState.update { it.copy(tracks = updated, subtitle = "${updated.size} tracks") }
                    repository.savePlaylistOrder(playlistId, updated.map { it.id })
                }
                refreshPlaylists()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Could not remove track")
            }
        }
    }

    fun deletePlaylist(playlistId: Int, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId).onSuccess {
                _toastEvents.tryEmit("Playlist deleted")
                refreshPlaylists()
                onDeleted()
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Failed to delete playlist")
            }
        }
    }

    fun importPlaylistUrl(url: String) {
        viewModelScope.launch {
            repository.importMusicUrl(url).onSuccess { started ->
                if (started) {
                    _toastEvents.tryEmit("Import started on PiFlix server")
                    startPollingImportStatus()
                } else {
                    _toastEvents.tryEmit("Another import/download job is already running")
                }
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Import failed")
            }
        }
    }

    private fun startPollingImportStatus() {
        importPollJob?.cancel()
        importPollJob = viewModelScope.launch {
            while (isActive) {
                val status = repository.getImportStatus()
                _playlistsState.update { it.copy(importStatus = status) }
                if (status == null || !status.running) {
                    refreshPlaylists()
                    refreshLibrary()
                    break
                }
                delay(1500L)
            }
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch { settingsDataStore.setDarkTheme(isDark) }
    }

    fun togglePinPlaylist(playlistId: Int) {
        viewModelScope.launch {
            val pinned = settingsDataStore.togglePinPlaylist(playlistId)
            _toastEvents.tryEmit(if (pinned) "Pinned playlist to Home" else "Unpinned playlist from Home")
        }
    }
}

private data class HomeLoadResult(
    val resume: ResumeResponse?,
    val mixes: List<SmartMix>,
    val playlists: List<UserPlaylist>,
    val heavy: List<Track>,
    val recent: List<Track>
)
