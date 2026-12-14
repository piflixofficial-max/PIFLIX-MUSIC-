package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface PiFlixApi {

    @POST("api/app/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/app/me")
    suspend fun getMe(): Response<MeResponse>

    @GET("api/items")
    suspend fun getItems(
        @Query("tab") tab: String = "audio",
        @Query("sort") sort: String = "added",
        @Query("q") query: String? = null,
        @Query("limit") limit: Int? = null
    ): List<TrackDto>

    @GET("api/dashboard/resume")
    suspend fun getDashboardResume(): ResumeResponse

    @POST("api/playback/save")
    suspend fun savePlayback(@Body request: SavePlaybackRequest): SuccessResponse

    @POST("api/track/play/{trackId}")
    suspend fun recordTrackPlay(@Path("trackId") trackId: Int): SuccessResponse

    @GET("api/lyrics/{trackId}")
    suspend fun getLyrics(
        @Path("trackId") trackId: Int,
        @Query("refresh") refresh: Int? = null
    ): LyricsResponse

    @GET("api/smart")
    suspend fun getSmartMixes(): List<SmartMixSummaryDto>

    @GET("api/smart/{slug}")
    suspend fun getSmartMixTracks(@Path("slug") slug: String): SmartMixDetailDto

    @GET("api/mix/seed/{trackId}")
    suspend fun getSeedMix(
        @Path("trackId") trackId: Int,
        @Query("n") count: Int = 25,
        @Query("mode") mode: String? = null,
        @Query("exclude") exclude: String? = null
    ): List<TrackDto>

    @POST("api/music/analyze")
    suspend fun analyzeTrack(@Body request: AnalyzeTrackRequest): AnalyzeTrackResponse

    @POST("api/loudness/{itemId}")
    suspend fun measureLoudness(@Path("itemId") itemId: Int): LoudnessResponse

    @GET("api/favorites/check/{trackId}")
    suspend fun checkFavorite(@Path("trackId") trackId: Int): FavoriteResponse

    @POST("api/favorites/toggle/{trackId}")
    suspend fun toggleFavorite(@Path("trackId") trackId: Int): FavoriteResponse

    @GET("api/playlists")
    suspend fun getPlaylists(): List<PlaylistSummaryDto>

    @GET("api/playlists/{plId}")
    suspend fun getPlaylistTracks(@Path("plId") playlistId: Int): PlaylistDetailDto

    @POST("api/playlists/create")
    suspend fun createPlaylist(@Body request: CreatePlaylistRequest): CreatePlaylistResponse

    @POST("api/playlists/from_queue")
    suspend fun createPlaylistFromQueue(@Body request: PlaylistFromQueueRequest): CreatePlaylistResponse

    @POST("api/playlists/{plId}/add")
    suspend fun addTrackToPlaylist(
        @Path("plId") playlistId: Int,
        @Body request: PlaylistTrackRequest
    ): SuccessResponse

    @POST("api/playlists/{plId}/remove")
    suspend fun removeTrackFromPlaylist(
        @Path("plId") playlistId: Int,
        @Body request: PlaylistTrackRequest
    ): SuccessResponse

    @POST("api/playlists/{plId}/delete")
    suspend fun deletePlaylist(@Path("plId") playlistId: Int): SuccessResponse

    @POST("api/music/import")
    suspend fun importMusic(@Body request: ImportMusicRequest): Response<ImportMusicResponse>

    @GET("api/music/status")
    suspend fun getMusicStatus(): MusicJobStatusDto

    @GET("api/stats")
    suspend fun getStats(@Query("period") period: String = "month"): ListeningStatsDto

    @POST("api/party/create")
    suspend fun createParty(@Body request: PartyCreateRequest): Response<PartySnapshotDto>

    @POST("api/party/join")
    suspend fun joinParty(@Body request: PartyJoinRequest): Response<PartySnapshotDto>

    @GET("api/party/{code}/state")
    suspend fun getPartyState(@Path("code") code: String): Response<PartySnapshotDto>

    @POST("api/party/{code}/state")
    suspend fun updatePartyState(
        @Path("code") code: String,
        @Body request: PartyStateUpdateRequest
    ): Response<PartySnapshotDto>

    @POST("api/party/{code}/chat")
    suspend fun sendPartyChat(
        @Path("code") code: String,
        @Body request: PartyChatRequest
    ): Response<PartySnapshotDto>

    @POST("api/party/{code}/leave")
    suspend fun leaveParty(@Path("code") code: String): Response<SuccessResponse>
}
