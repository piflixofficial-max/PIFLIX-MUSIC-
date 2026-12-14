package com.example.data.repository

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
import com.example.data.remote.LoginRequest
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
import com.example.data.remote.PlaylistTrackRequest
import com.example.data.remote.ResumeResponse
import com.example.data.remote.SavePlaybackRequest
import com.example.domain.model.SmartMix
import com.example.domain.model.Track
import com.example.domain.model.TrackLyrics
import com.example.domain.model.UserPlaylist
import com.example.domain.model.toDomain
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed class AuthResult {
    data class Success(val username: String, val role: String) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

class PiFlixRepository(
    private val api: PiFlixApi,
    private val networkModule: NetworkModule,
    private val settingsDataStore: SettingsDataStore,
    private val offlineDao: OfflineTrackDao,
    val downloadManager: OfflineDownloadManager,
    private val moshi: Moshi
) {
    val sessionFlow = settingsDataStore.sessionFlow
    val preferencesFlow = settingsDataStore.preferencesFlow

    val offlineTracksFlow: Flow<List<Track>> = offlineDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val offlineMapFlow: Flow<Map<Int, OfflineTrackEntity>> = offlineDao.observeAll().map { list ->
        list.associateBy { it.trackId }
    }

    suspend fun initTokenFromStore(): Boolean {
        val session = settingsDataStore.sessionFlow.first()
        if (!session.isLoggedIn) return false
        if (session.token == PiFlixConfig.COOKIE_SESSION_SENTINEL) {
            networkModule.activateCookieSessionFromJson(session.cookiesJson, session.csrfToken)
        } else {
            networkModule.updateToken(session.token)
        }
        return true
    }

    suspend fun validateSession(): Boolean = withContext(Dispatchers.IO) {
        initTokenFromStore()
    }

    suspend fun login(username: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Failure("Enter both username and password.")
        }
        return@withContext try {
            val response = api.login(LoginRequest(cleanUser, password))
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true && !body.token.isNullOrBlank()) {
                    val cleanToken = body.token.trim()
                    networkModule.updateToken(cleanToken)
                    settingsDataStore.saveSession(
                        token = cleanToken,
                        username = body.username ?: cleanUser,
                        role = body.role ?: "member"
                    )
                    AuthResult.Success(body.username ?: cleanUser, body.role ?: "member")
                } else {
                    AuthResult.Failure(body?.error ?: "Authentication failed.")
                }
            } else {
                val errBody = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
                val parsedJsonErr = runCatching { JSONObject(errBody).optString("error") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }

                val shouldTryCsrfFallback = response.code() in setOf(400, 404, 405) ||
                    (response.code() == 403 && parsedJsonErr == null) ||
                    errBody.contains("csrf", ignoreCase = true) ||
                    errBody.contains("Security check", ignoreCase = true)

                if (shouldTryCsrfFallback) {
                    when (val outcome = networkModule.loginWithCsrfAndFormFallback(cleanUser, password)) {
                        is CsrfLoginOutcome.BearerToken -> {
                            networkModule.updateToken(outcome.token)
                            settingsDataStore.saveSession(
                                token = outcome.token,
                                username = outcome.username ?: cleanUser,
                                role = outcome.role ?: "member"
                            )
                            return@withContext AuthResult.Success(
                                outcome.username ?: cleanUser,
                                outcome.role ?: "member"
                            )
                        }
                        is CsrfLoginOutcome.CookieSession -> {
                            networkModule.activateCookieSession(outcome.cookies, outcome.csrfToken)
                            settingsDataStore.saveSession(
                                token = PiFlixConfig.COOKIE_SESSION_SENTINEL,
                                username = outcome.username ?: cleanUser,
                                role = outcome.role ?: "member",
                                cookiesJson = NetworkModule.serializeCookies(outcome.cookies),
                                csrfToken = outcome.csrfToken.orEmpty()
                            )
                            return@withContext AuthResult.Success(
                                outcome.username ?: cleanUser,
                                outcome.role ?: "member"
                            )
                        }
                        is CsrfLoginOutcome.Failure -> {
                            if (!outcome.message.isNullOrBlank()) {
                                return@withContext AuthResult.Failure(outcome.message)
                            }
                        }
                    }
                }

                AuthResult.Failure(
                    parsedJsonErr ?: when (response.code()) {
                        401 -> "Invalid username or password."
                        403 -> "Access denied (403)."
                        429 -> "Too many login attempts. Please wait a minute."
                        else -> "Server error (${response.code()})."
                    }
                )
            }
        } catch (t: Throwable) {
            AuthResult.Failure("Unable to reach PiFlix server: ${t.localizedMessage ?: "Network error"}")
        }
    }

    suspend fun logout() {
        networkModule.clearAuth()
        settingsDataStore.clearSession()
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
        } catch (t: Throwable) {
            if (offlineById.isNotEmpty() && tab in setOf("audio", "recent", "heavy")) {
                val filtered = offlineById.values.map { it.toDomain() }.filter { track ->
                    query.isNullOrBlank() ||
                        track.title.contains(query, ignoreCase = true) ||
                        track.artist.contains(query, ignoreCase = true) ||
                        track.album.contains(query, ignoreCase = true)
                }
                Result.success(filtered)
            } else {
                Result.failure(t)
            }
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
        } catch (_: Throwable) {
            val cached = offlineDao.getById(trackId)?.lyricsJson ?: return@withContext null
            runCatching {
                moshi.adapter(LyricsResponse::class.java).fromJson(cached)?.toDomain()
            }.getOrNull()
        }
    }

    suspend fun getSmartMixes(): Result<List<SmartMix>> = withContext(Dispatchers.IO) {
        runCatching {
            api.getSmartMixes().map { dto ->
                SmartMix(
                    slug = dto.slug,
                    name = dto.name,
                    description = dto.description,
                    count = dto.count,
                    posterUrls = dto.posters.mapNotNull { PiFlixConfig.resolveUrl(it) }
                )
            }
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
        runCatching {
            api.getPlaylists().map { dto ->
                UserPlaylist(
                    id = dto.id,
                    name = dto.name,
                    count = dto.count,
                    posterUrls = dto.posters.mapNotNull { PiFlixConfig.resolveUrl(it) }
                )
            }
        }
    }

    suspend fun getPlaylistTracks(playlistId: Int): Result<Pair<String, List<Track>>> = withContext(Dispatchers.IO) {
        runCatching {
            val offlineById = offlineDao.getAllNow().associateBy { it.trackId }
            val detail = api.getPlaylistTracks(playlistId)
            val tracks = detail.tracks
                .filter { it.mediaType == null || it.mediaType == "audio" }
                .map { it.toDomain(offlineById[it.id]) }
            detail.name to tracks
        }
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
            val body = resp.body()
            if (resp.isSuccessful && body != null) body
            else error(extractError(resp.errorBody()?.string()) ?: "Room closed")
        }
    }

    suspend fun pushPartyState(
        code: String,
        trackId: Int? = null,
        playing: Boolean? = null,
        positionSec: Double? = null
    ): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.updatePartyState(
                code,
                PartyStateUpdateRequest(itemId = trackId, playing = playing, position = positionSec, rate = 1.0)
            )
            val body = resp.body()
            if (resp.isSuccessful && body != null) body
            else error(extractError(resp.errorBody()?.string()) ?: "Failed to sync room state")
        }
    }

    suspend fun sendPartyChat(code: String, text: String): Result<PartySnapshotDto> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.sendPartyChat(code, PartyChatRequest(text.trim()))
            val body = resp.body()
            if (resp.isSuccessful && body != null) body
            else error(extractError(resp.errorBody()?.string()) ?: "Failed to send message")
        }
    }

    suspend fun leaveParty(code: String) {
        withContext(Dispatchers.IO) {
            runCatching { api.leaveParty(code) }
        }
    }

    private fun extractError(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return runCatching { JSONObject(raw).optString("error").takeIf { it.isNotBlank() } }.getOrNull()
    }
}
