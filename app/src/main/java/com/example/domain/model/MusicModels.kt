package com.example.domain.model

import androidx.compose.runtime.Immutable
import com.example.data.local.OfflineTrackEntity
import com.example.data.remote.LyricsResponse
import com.example.data.remote.PiFlixConfig
import com.example.data.remote.TrackDto
import java.io.File

@Immutable
data class Track(
    val id: Int,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Double,
    val year: Int? = null,
    val playCount: Int = 0,
    val isAvailable: Boolean = true,
    val posterUrl: String? = null,
    val loudness: Double? = null,
    val peakDb: Double? = null,
    val bpm: Double? = null,
    val musicalKey: String? = null,
    val introEnd: Double? = null,
    val outroStart: Double? = null,
    val analyzed: Boolean = false,
    val localAudioPath: String? = null,
    val localPosterPath: String? = null
) {
    val isOfflineCached: Boolean get() = !localAudioPath.isNullOrBlank()
    val artworkModel: String? get() = localPosterPath?.takeIf { it.isNotBlank() }?.let { "file://$it" } ?: posterUrl
    val playbackUri: String get() = localAudioPath?.takeIf { it.isNotBlank() }?.let { "file://$it" } ?: PiFlixConfig.streamUrl(id)
}

@Immutable
data class LyricLine(
    val timeSec: Double?,
    val text: String
)

@Immutable
data class TrackLyrics(
    val trackId: Int,
    val found: Boolean,
    val generating: Boolean,
    val synced: Boolean,
    val instrumental: Boolean,
    val source: String?,
    val lines: List<LyricLine>,
    val error: Boolean
)

@Immutable
data class SmartMix(
    val slug: String,
    val name: String,
    val description: String,
    val count: Int,
    val posterUrls: List<String>
)

@Immutable
data class UserPlaylist(
    val id: Int,
    val name: String,
    val count: Int,
    val posterUrls: List<String>
)

@Immutable
data class DownloadProgress(
    val trackId: Int,
    val progress: Float,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false
)

fun TrackDto.toDomain(offline: OfflineTrackEntity? = null): Track {
    val remotePoster = PiFlixConfig.resolveUrl(poster) ?: PiFlixConfig.posterUrl(id, 360)
    return Track(
        id = id,
        title = title.ifBlank { "Untitled Track" },
        artist = artist?.takeIf { it.isNotBlank() } ?: "Unknown Artist",
        album = album?.takeIf { it.isNotBlank() } ?: "",
        durationSec = (duration ?: offline?.duration ?: 0.0).coerceAtLeast(0.0),
        year = year,
        playCount = plays ?: playCount ?: 0,
        isAvailable = isAvailable || offline != null,
        posterUrl = remotePoster,
        loudness = loudness ?: offline?.loudness,
        peakDb = peakDb ?: offline?.peakDb,
        bpm = bpm ?: offline?.bpm,
        musicalKey = musicalKey ?: offline?.musicalKey,
        introEnd = introEnd ?: offline?.introEnd,
        outroStart = outroStart ?: offline?.outroStart,
        analyzed = analyzed || (offline?.analyzed == true),
        localAudioPath = offline?.localAudioPath,
        localPosterPath = offline?.localPosterPath
    )
}

fun OfflineTrackEntity.toDomain(): Track = Track(
    id = trackId,
    title = title,
    artist = artist,
    album = album,
    durationSec = duration,
    isAvailable = true,
    posterUrl = localPosterPath?.let { "file://$it" } ?: PiFlixConfig.posterUrl(trackId, 360),
    loudness = loudness,
    peakDb = peakDb,
    bpm = bpm,
    musicalKey = musicalKey,
    introEnd = introEnd,
    outroStart = outroStart,
    analyzed = analyzed,
    localAudioPath = localAudioPath,
    localPosterPath = localPosterPath
)

fun LyricsResponse.toDomain(): TrackLyrics = TrackLyrics(
    trackId = id,
    found = found,
    generating = generating,
    synced = synced,
    instrumental = instrumental,
    source = source,
    lines = lines.map { LyricLine(timeSec = it.t, text = it.text) },
    error = error
)
