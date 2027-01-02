package com.example.data.repository

import com.example.data.local.AppCacheDao
import com.example.data.local.AppCacheEntity
import com.example.data.local.OfflineTrackDao
import com.example.data.local.OfflineTrackEntity
import com.example.data.local.SettingsDataStore
import com.example.data.offline.OfflineDownloadManager
import com.example.data.remote.AnalyzeTrackRequest
import com.example.data.remote.AnalyzeTrackResponse
import com.example.data.remote.CreatePlaylistRequest
import com.example.data.remote.CsrfLoginOutcome
import com.example.data.remote.ImportMusicRequest
import com.example.data.remote.ListeningStatsDto
import com.example.data.remote.LoudnessResponse
import com.example.data.remote.LyricsResponse
import com.example.data.remote.MusicJobStatusDto
import com.example.data.remote.NetworkModule
import com.example.data.remote.PartyChatRequest
import com.example.data.remote.PartyCreateRequest
import com.example.data.remote.PartyJoinRequest
import com.example.data.remote.PartySnapshotDto
import com.example.data.remote.PartyStateUpdateRequest
import com.example.data.remote.PiFlixApi
import com.example.data.remote.PiFlixConfig
import com.example.data.remote.PlaylistFromQueueRequest
import com.example.data.remote.PlaylistSummaryDto
import com.example.data.remote.PlaylistTrackRequest
import com.example.data.remote.ResumeResponse
import com.example.data.remote.SavePlaybackRequest
import com.example.data.remote.SmartMixSummaryDto
import com.example.domain.model.SmartMix
import com.example.domain.model.Track
import com.example.domain.model.TrackLyrics
import com.example.domain.model.UserPlaylist
import com.example.domain.model.toDomain
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

sealed class AuthResult {
    data class Success(val username: String, val role: String) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

class PiFlixRepository(
    private val api: PiFlixApi,
    private val networkModule: NetworkModule,
    private val settingsDataStore: SettingsDataStore,
    private val offlineDao: OfflineTrackDao,
    private val appCacheDao: AppCacheDao,
    val downloadManager: OfflineDownloadManager,
    private val moshi: Moshi
) {
    val sessionFlow = settingsDataStore.sessionFlow
    val preferencesFlow = settingsDataStore.preferencesFlow
    val serverUnavailableEvents = networkModule.serverUnavailableEvents
    val reauthRequiredEvents = networkModule.reauthRequiredEvents

    private val offlineEntityCache = ConcurrentHashMap<Int, OfflineTrackEntity>()

    val offlineTracksFlow: Flow<List<Track>> = offlineDao.observeAll()
        .map { list ->
            val valid = syncOfflineCache(list)
            valid.map { it.toDomain() }
        }
        .flowOn(Dispatchers.IO)

    val offlineMapFlow: Flow<Map<Int, OfflineTrackEntity>> = offlineDao.observeAll()
        .map { list -> syncOfflineCache(list).associateBy { it.trackId } }
        .flowOn(Dispatchers.IO)

    private fun syncOfflineCache(list: List<OfflineTrackEntity>): List<OfflineTrackEntity> {
        val validList = list.mapNotNull { entity ->
            val audioFile = File(entity.localAudioPath)
            if (!audioFile.exists() || audioFile.length() <= 0L) {
                null
            } else {
                val poster = entity.localPosterPath?.takeIf { p ->
                    val pf = File(p)
                    pf.exists() && pf.length() > 0L
                }
                if (poster == entity.localPosterPath) entity else entity.copy(localPosterPath = poster)
            }
        }
        val freshIds = validList.map { it.trackId }.toSet()
        offlineEntityCache.keys.retainAll(freshIds)
        validList.forEach { entity ->
            offlineEntityCache[entity.trackId] = entity
        }
        return validList
    }

    suspend fun refreshOfflineCache() = withContext(Dispatchers.IO) {
        syncOfflineCache(offlineDao.getAllNow())
    }

    /**
     * Ensures any track already downloaded on device plays from local storage
     * rather than streaming over the network, regardless of which screen or
     * cached list initiated playback.
     */
    fun resolvePlayableTrack(track: Track): Track {
        val existingPath = track.localAudioPath
        if (!existingPath.isNullOrBlank()) {
            val f = File(existingPath)
            if (f.exists() && f.length() > 0L) return track
        }
        val entity = offlineEntityCache[track.id] ?: return track.copy(localAudioPath = null)
        val cachedFile = File(entity.localAudioPath)
        if (!cachedFile.exists() || cachedFile.length() <= 0L) {
            offlineEntityCache.remove(track.id)
            return track.copy(localAudioPath = null)
        }
        val validPoster = entity.localPosterPath?.takeIf { p ->
            val pf = File(p)
            pf.exists() && pf.length() > 0L
        }
        return track.copy(
            localAudioPath = entity.localAudioPath,
            localPosterPath = validPoster ?: track.localPosterPath,
            loudness = track.loudness ?: entity.loudness,
            peakDb = track.peakDb ?: entity.peakDb,
            bpm = track.bpm ?: entity.bpm,
            musicalKey = track.musicalKey ?: entity.musicalKey,
            introEnd = track.introEnd ?: entity.introEnd,
            outroStart = track.outroStart ?: entity.outroStart,
            analyzed = track.analyzed || entity.analyzed,
            durationSec = if (track.durationSec > 0.0) track.durationSec else entity.duration
        )
    }

    suspend fun initTokenFromStore(): Boolean {
        settingsDataStore.clearLegacyNonVercelSession()
        runCatching { refreshOfflineCache() }
        val session = settingsDataStore.sessionFlow.first()
        if (!session.isLoggedIn) return false
        if (session.token == PiFlixConfig.COOKIE_SESSION_SENTINEL) {
            networkModule.activateCookieSessionFromJson(session.cookiesJson, session.csrfToken)
        } else {
            networkModule.updateToken(session.token)
        }
        return true
    }

    suspend fun isServerReachable(): Boolean = networkModule.isServerReachable()

    suspend fun validateSession(): Boolean = withContext(Dispatchers.IO) {
        initTokenFromStore()
    }

    suspend fun login(username: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Failure("Enter both username and password.")
        }
        return@withContext when (val outcome = networkModule.loginWithCsrfAndFormFallback(cleanUser, password)) {
            is CsrfLoginOutcome.BearerToken -> {
                networkModule.updateToken(outcome.token)
                networkModule.markOnlineConfirmed()
                settingsDataStore.saveSession(
                    token = outcome.token,
                    username = outcome.username ?: cleanUser,
                    role = outcome.role ?: "member"
                )
                AuthResult.Success(outcome.username ?: cleanUser, outcome.role ?: "member")
            }
            is CsrfLoginOutcome.CookieSession -> {
                networkModule.activateCookieSession(outcome.cookies, outcome.csrfToken)
                networkModule.markOnlineConfirmed()
                settingsDataStore.saveSession(
                    token = PiFlixConfig.COOKIE_SESSION_SENTINEL,
                    username = outcome.username ?: cleanUser,
                    role = outcome.role ?: "member",
                    cookiesJson = NetworkModule.serializeCookies(outcome.cookies),
                    csrfToken = outcome.csrfToken.orEmpty()
                )
                AuthResult.Success(outcome.username ?: cleanUser, outcome.role ?: "member")
            }
            is CsrfLoginOutcome.Failure -> {
                AuthResult.Failure(outcome.message ?: "Invalid username or password.")
            }
        }
    }

    suspend fun logout() {
        networkModule.clearAuth()
        settingsDataStore.clearSession()
    }

    suspend fun register(username: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Failure("Enter both username and password.")
        }
        val (success, err) = networkModule.registerUser(cleanUser, password)
        if (success) {
            return@withContext AuthResult.Success(cleanUser, "pending")
        } else {
            return@withContext AuthResult.Failure(err ?: "Registration failed.")
        }
    }

    suspend fun forgotPassword(username: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty()) {
            return@withContext AuthResult.Failure("Enter your username.")
        }
        val (success, err) = networkModule.requestPasswordReset(cleanUser)
        if (success) {
            return@withContext AuthResult.Success(cleanUser, "reset_requested")
        } else {
            return@withContext AuthResult.Failure(err ?: "Password reset request failed.")
        }
    }

    suspend fun getAudioTracks(
        tab: String = "audio",
        sort: String = "added",
        query: String? = null,
        limit: Int? = null
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        val offlineById = offlineDao.getAllNow().associateBy { it.trackId }
        try {
            val remote = api.getItems(tab = tab, sort = sort, query = query?.takeIf { it.isNotBlank() }, limit = limit)
            val audioOnly = remote
                .filter { it.mediaType == null || it.mediaType == "audio" }
                .map { it.toDomain(offlineById[it.id]) }
            Result.success(audioOnly)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            val filtered = offlineById.values.map { it.toDomain() }.filter { track ->
                query.isNullOrBlank() ||
                    track.title.contains(query, ignoreCase = true) ||
                    track.artist.contains(query, ignoreCase = true) ||
                    track.album.contains(query, ignoreCase = true)
            }
            Result.success(filtered)
        }
    }

    suspend fun getAudioResume(): ResumeResponse? = withContext(Dispatchers.IO) {
        runCatching {
            val resume = api.getDashboardResume()
            if (resume.hasResume && resume.mediaType == "audio" && resume.trackId != null) resume else null
        }.getOrNull()
    }

    suspend fun savePlayback(trackId: Int, positionSec: Double, durationSec: Double, finished: Boolean) {
        withContext(Dispatchers.IO) {
            runCatching {
                api.savePlayback(
                    SavePlaybackRequest(
                        trackId = trackId,
                        position = positionSec,
                        duration = durationSec,
                        finished = finished
                    )
                )
            }
        }
    }

    suspend fun recordPlay(trackId: Int) {
        withContext(Dispatchers.IO) {
            runCatching { api.recordTrackPlay(trackId) }
        }
    }

    suspend fun getLyrics(trackId: Int, refresh: Boolean = false): TrackLyrics? = withContext(Dispatchers.IO) {
        try {
            api.getLyrics(trackId, refresh = if (refresh) 1 else null).toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            val cached = offlineDao.getById(trackId)?.lyricsJson ?: return@withContext null
            runCatching {
                moshi.adapter(LyricsResponse::class.java).fromJson(cached)?.toDomain()
            }.getOrNull()
        }
    }

    suspend fun getSmartMixes(): Result<List<SmartMix>> = withContext(Dispatchers.IO) {
        val cacheKey = "smart_mixes_cache"
        val smartMixType = Types.newParameterizedType(List::class.java, SmartMixSummaryDto::class.java)
        val adapter = moshi.adapter<List<SmartMixSummaryDto>>(smartMixType)

        try {
            val dtos = api.getSmartMixes()
            runCatching {
                val json = adapter.toJson(dtos)
                appCacheDao.upsertCache(AppCacheEntity(cacheKey, json, System.currentTimeMillis()))
            }
            Result.success(dtos.map { dto ->
                SmartMix(
                    slug = dto.slug,
                    name = dto.name,
                    description = dto.description,
                    count = dto.count,
                    posterUrls = dto.posters.mapNotNull { PiFlixConfig.resolveUrl(it) }
                )
            })
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            val cachedJson = appCacheDao.getCache(cacheKey)
            if (!cachedJson.isNullOrBlank()) {
                val cachedDtos = runCatching { adapter.fromJson(cachedJson) }.getOrNull()
                if (!cachedDtos.isNullOrEmpty()) {
                    return@withContext Result.success(cachedDtos.map { dto ->
                        SmartMix(
                            slug = dto.slug,
                            name = dto.name,
                            description = dto.description,
                            count = dto.count,
                            posterUrls = dto.posters.mapNotNull { PiFlixConfig.resolveUrl(it) }
                        )
                    })
                }
            }
            Result.failure(t)
        }
    }

    suspend fun getSmartMixDetail(slug: String): Result<Pair<SmartMix, List<Track>>> = withContext(Dispatchers.IO) {
        runCatching {
            val offlineById = offlineDao.getAllNow().associateBy { it.trackId }
            val detail = api.getSmartMixTracks(slug)
            val tracks = detail.tracks
                .filter { it.mediaType == null || it.mediaType == "audio" }
                .map { it.toDomain(offlineById[it.id]) }
            val summary = SmartMix(
                slug = detail.slug,
                name = detail.name,
                description = detail.description,
                count = detail.total,
                posterUrls = tracks.mapNotNull { it.artworkModel }.distinct().take(4)
            )
            summary to tracks
        }
    }

    suspend fun getSeedMix(
        trackId: Int,
        count: Int = 25,
        mode: String? = null,
        excludeIds: Set<Int> = emptySet()
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            val offlineById = offlineDao.getAllNow().associateBy { it.trackId }
            val excludeParam = excludeIds.takeIf { it.isNotEmpty() }?.joinToString(",")
            api.getSeedMix(trackId, count, mode, excludeParam)
                .filter { it.mediaType == null || it.mediaType == "audio" }
                .map { it.toDomain(offlineById[it.id]) }
        }
    }

    suspend fun analyzeTrack(trackId: Int): AnalyzeTrackResponse? = withContext(Dispatchers.IO) {
        runCatching { api.analyzeTrack(AnalyzeTrackRequest(trackId)) }.getOrNull()
    }

    suspend fun measureLoudness(trackId: Int): LoudnessResponse? = withContext(Dispatchers.IO) {
        runCatching { api.measureLoudness(trackId) }.getOrNull()
    }

    suspend fun checkFavorite(trackId: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching { api.checkFavorite(trackId).isFavorite }.getOrDefault(false)
    }

    suspend fun toggleFavorite(trackId: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching { api.toggleFavorite(trackId).isFavorite }
    }

    suspend fun getPlaylists(): Result<List<UserPlaylist>> = withContext(Dispatchers.IO) {
        val cacheKey = "playlists_cache"
        val playlistType = Types.newParameterizedType(List::class.java, PlaylistSummaryDto::class.java)
        val adapter = moshi.adapter<List<PlaylistSummaryDto>>(playlistType)

        try {
            val dtos = api.getPlaylists()
            runCatching {
                val json = adapter.toJson(dtos)
                appCacheDao.upsertCache(AppCacheEntity(cacheKey, json, System.currentTimeMillis()))
            }
            val mapped = dtos.map { dto ->
                val overrideName = settingsDataStore.getPlaylistTitleOverride(dto.id)
                UserPlaylist(
                    id = dto.id,
                    name = overrideName ?: dto.name,
                    count = dto.count,
                    posterUrls = dto.posters.mapNotNull { PiFlixConfig.resolveUrl(it) }
                )
            }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            val cachedJson = appCacheDao.getCache(cacheKey)
            if (!cachedJson.isNullOrBlank()) {
                val cachedDtos = runCatching { adapter.fromJson(cachedJson) }.getOrNull()
                if (!cachedDtos.isNullOrEmpty()) {
                    return@withContext Result.success(cachedDtos.map { dto ->
                        val overrideName = settingsDataStore.getPlaylistTitleOverride(dto.id)
                        UserPlaylist(
                            id = dto.id,
                            name = overrideName ?: dto.name,
                            count = dto.count,
                            posterUrls = dto.posters.mapNotNull { PiFlixConfig.resolveUrl(it) }
                        )
                    })
                }
            }
            Result.failure(t)
        }
    }

    suspend fun getPlaylistTracks(playlistId: Int): Result<Pair<String, List<Track>>> = withContext(Dispatchers.IO) {
        runCatching {
            val allOffline = offlineDao.getAllNow()
            syncOfflineCache(allOffline)
            val offlineById = allOffline.associateBy { it.trackId }
            val detail = api.getPlaylistTracks(playlistId)
            val rawTracks = detail.tracks
                .filter { it.mediaType == null || it.mediaType == "audio" }
                .map { it.toDomain(offlineById[it.id]) }
            val orderedIds = settingsDataStore.getPlaylistOrder(playlistId)
            val orderedTracks = applyPlaylistOrder(rawTracks, orderedIds)
            val displayName = settingsDataStore.getPlaylistTitleOverride(playlistId) ?: detail.name
            displayName to orderedTracks
        }
    }

    private fun applyPlaylistOrder(tracks: List<Track>, orderedIds: List<Int>): List<Track> {
        if (orderedIds.isEmpty()) return tracks
        val rankById = orderedIds.withIndex().associate { it.value to it.index }
        return tracks.withIndex().sortedWith(
            compareBy<IndexedValue<Track>>(
                { rankById[it.value.id] ?: Int.MAX_VALUE },
                { it.index }
            )
        ).map { it.value }
    }

    suspend fun savePlaylistOrder(playlistId: Int, trackIds: List<Int>) = withContext(Dispatchers.IO) {
        settingsDataStore.savePlaylistOrder(playlistId, trackIds)
    }

    suspend fun savePlaylistTitleOverride(playlistId: Int, newTitle: String) = withContext(Dispatchers.IO) {
        settingsDataStore.savePlaylistTitleOverride(playlistId, newTitle)
    }

    suspend fun createPlaylist(name: String): Result<Int?> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.createPlaylist(CreatePlaylistRequest(name.trim()))
            if (!resp.success) error(resp.error ?: "Failed to create playlist")
            resp.playlistId
        }
    }

    suspend fun createPlaylistFromQueue(name: String, trackIds: List<Int>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.createPlaylistFromQueue(PlaylistFromQueueRequest(name.trim(), trackIds))
            if (!resp.success) error(resp.error ?: "Failed to save queue")
            resp.name ?: name
        }
    }

    suspend fun addTrackToPlaylist(playlistId: Int, trackId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.addTrackToPlaylist(playlistId, PlaylistTrackRequest(trackId))
            if (!resp.success) error(resp.error ?: "Could not add track")
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: Int, trackId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.removeTrackFromPlaylist(playlistId, PlaylistTrackRequest(trackId))
            if (!resp.success) error(resp.error ?: "Could not remove track")
        }
    }

    suspend fun deletePlaylist(playlistId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.deletePlaylist(playlistId)
            if (!resp.success) error(resp.error ?: "Could not delete playlist")
            settingsDataStore.clearPlaylistOverrides(playlistId)
        }
    }

    suspend fun importMusicUrl(url: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.importMusic(ImportMusicRequest(url.trim()))
            if (resp.isSuccessful) {
                resp.body()?.started ?: false
            } else {
                val errBody = runCatching { resp.errorBody()?.string() }.getOrNull().orEmpty()
                val msg = runCatching { JSONObject(errBody).optString("error") }.getOrNull()
                error(msg?.takeIf { it.isNotBlank() } ?: "Import failed (${resp.code()})")
            }
        }
    }

    suspend fun getImportStatus(): MusicJobStatusDto? = withContext(Dispatchers.IO) {
        runCatching { api.getMusicStatus() }.getOrNull()
    }

    suspend fun getStats(period: String): Result<ListeningStatsDto> = withContext(Dispatchers.IO) {
        runCatching { api.getStats(period) }
    }

    suspend fun createParty(trackId: Int, positionSec: Double): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.createParty(PartyCreateRequest(trackId, positionSec))
            val body = resp.body()
            if (resp.isSuccessful && body != null) body
            else error(extractError(resp.errorBody()?.string()) ?: "Failed to create Watch Party")
        }
    }

    suspend fun joinParty(code: String): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.joinParty(PartyJoinRequest(code.trim().uppercase()))
            val body = resp.body()
            if (resp.isSuccessful && body != null) body
            else error(extractError(resp.errorBody()?.string()) ?: "Room not found or expired")
        }
    }

    suspend fun pollPartyState(code: String): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.getPartyState(code)
            resp.body() ?: error("Failed to get party state")
        }
    }

    suspend fun leaveParty(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            api.leaveParty(code)
            Unit
        }
    }

    suspend fun sendPartyChat(code: String, message: String): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.sendPartyChat(code, PartyChatRequest(message.trim()))
            resp.body() ?: error("Failed to send chat")
        }
    }

    suspend fun pushPartyState(code: String, trackId: Int, playing: Boolean, positionSec: Double): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.updatePartyState(code, PartyStateUpdateRequest(itemId = trackId, playing = playing, position = positionSec))
            resp.body() ?: error("Failed to push party state")
        }
    }
}

private fun extractError(errBody: String?): String? {
    return runCatching {
        JSONObject(errBody.orEmpty()).optString("error").takeIf { it.isNotBlank() }
    }.getOrNull()
}
