package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val username: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class LoginResponse(
    val success: Boolean = false,
    val token: String? = null,
    val username: String? = null,
    val role: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class MeResponse(
    val success: Boolean = false,
    val username: String? = null,
    val role: String? = null,
    val app: String? = null
)

@JsonClass(generateAdapter = true)
data class TrackDto(
    val id: Int,
    val title: String,
    @Json(name = "media_type") val mediaType: String? = "audio",
    val artist: String? = null,
    val album: String? = null,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    val year: Int? = null,
    val overview: String? = null,
    @Json(name = "play_count") val playCount: Int? = 0,
    val plays: Int? = null,
    val poster: String? = null,
    val loudness: Double? = null,
    @Json(name = "peak_db") val peakDb: Double? = null,
    val bpm: Double? = null,
    @Json(name = "musical_key") val musicalKey: String? = null,
    @Json(name = "intro_end") val introEnd: Double? = null,
    @Json(name = "outro_start") val outroStart: Double? = null,
    val analyzed: Boolean = false,
    val duration: Double? = null
)

@JsonClass(generateAdapter = true)
data class ResumeResponse(
    @Json(name = "has_resume") val hasResume: Boolean = false,
    @Json(name = "media_type") val mediaType: String? = null,
    @Json(name = "track_id") val trackId: Int? = null,
    val title: String? = null,
    val artist: String? = null,
    val position: Double = 0.0,
    val duration: Double = 0.0,
    val poster: String? = null
)

@JsonClass(generateAdapter = true)
data class SavePlaybackRequest(
    @Json(name = "track_id") val trackId: Int,
    val position: Double,
    val duration: Double,
    val finished: Boolean
)

@JsonClass(generateAdapter = true)
data class SuccessResponse(
    val success: Boolean = false,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class LyricLineDto(
    val t: Double? = null,
    val text: String = ""
)

@JsonClass(generateAdapter = true)
data class LyricsResponse(
    val id: Int = 0,
    val found: Boolean = false,
    val generating: Boolean = false,
    val synced: Boolean = false,
    val instrumental: Boolean = false,
    val source: String? = null,
    val lines: List<LyricLineDto> = emptyList(),
    val error: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SmartMixSummaryDto(
    val slug: String,
    val name: String,
    val description: String = "",
    val count: Int = 0,
    val posters: List<String> = emptyList(),
    val poster: String? = null
)

@JsonClass(generateAdapter = true)
data class SmartMixDetailDto(
    val slug: String,
    val name: String,
    val description: String = "",
    val total: Int = 0,
    val tracks: List<TrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AnalyzeTrackRequest(
    @Json(name = "track_id") val trackId: Int
)

@JsonClass(generateAdapter = true)
data class AnalyzeTrackResponse(
    @Json(name = "track_id") val trackId: Int = 0,
    val bpm: Double? = null,
    @Json(name = "musical_key") val musicalKey: String? = null,
    @Json(name = "intro_end") val introEnd: Double? = null,
    @Json(name = "outro_start") val outroStart: Double? = null,
    val duration: Double? = null,
    val analyzed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class LoudnessResponse(
    val loudness: Double? = null,
    @Json(name = "peak_db") val peakDb: Double? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteResponse(
    @Json(name = "is_favorite") val isFavorite: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PlaylistSummaryDto(
    val id: Int,
    val name: String,
    val count: Int = 0,
    val posters: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PlaylistDetailDto(
    val id: Int,
    val name: String,
    val tracks: List<TrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreatePlaylistRequest(
    val name: String
)

@JsonClass(generateAdapter = true)
data class CreatePlaylistResponse(
    val success: Boolean = false,
    @Json(name = "playlist_id") val playlistId: Int? = null,
    val name: String? = null,
    val count: Int? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistFromQueueRequest(
    val name: String,
    @Json(name = "track_ids") val trackIds: List<Int>
)

@JsonClass(generateAdapter = true)
data class PlaylistTrackRequest(
    @Json(name = "track_id") val trackId: Int
)

@JsonClass(generateAdapter = true)
data class ImportMusicRequest(
    val url: String
)

@JsonClass(generateAdapter = true)
data class ImportMusicResponse(
    val started: Boolean = false,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class MusicJobStatusDto(
    val running: Boolean = false,
    val kind: String? = null,
    val message: String? = null,
    val done: Int = 0,
    val total: Int = 0,
    val error: String? = null,
    val log: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TopSongStatDto(
    val id: Int,
    val title: String,
    val artist: String? = null,
    val plays: Int = 0
)

@JsonClass(generateAdapter = true)
data class TopArtistStatDto(
    val artist: String? = null,
    val plays: Int = 0,
    val songs: Int = 0
)

@JsonClass(generateAdapter = true)
data class ListeningStatsDto(
    val period: String = "month",
    @Json(name = "total_plays") val totalPlays: Int = 0,
    @Json(name = "unique_songs") val uniqueSongs: Int = 0,
    val minutes: Int = 0,
    val songs: List<TopSongStatDto> = emptyList(),
    val artists: List<TopArtistStatDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PartyCreateRequest(
    @Json(name = "item_id") val itemId: Int,
    val position: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class PartyJoinRequest(
    val code: String
)

@JsonClass(generateAdapter = true)
data class PartyStateUpdateRequest(
    @Json(name = "item_id") val itemId: Int? = null,
    val playing: Boolean? = null,
    val position: Double? = null,
    val rate: Double? = null
)

@JsonClass(generateAdapter = true)
data class PartyChatRequest(
    val text: String
)

@JsonClass(generateAdapter = true)
data class PartyMemberDto(
    val id: Int,
    val username: String,
    @Json(name = "is_host") val isHost: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PartyChatMessageDto(
    val id: Int,
    val user: String,
    val text: String,
    val ts: String = ""
)

@JsonClass(generateAdapter = true)
data class PartySnapshotDto(
    val code: String = "",
    @Json(name = "item_id") val itemId: Int = 0,
    @Json(name = "host_id") val hostId: Int = 0,
    @Json(name = "host_name") val hostName: String = "",
    @Json(name = "is_host") val isHost: Boolean = false,
    val kind: String = "audio",
    val track: TrackDto? = null,
    val playing: Boolean = false,
    val position: Double = 0.0,
    val rate: Double = 1.0,
    val seq: Int = 0,
    val members: List<PartyMemberDto> = emptyList(),
    val chat: List<PartyChatMessageDto> = emptyList(),
    val error: String? = null
)
