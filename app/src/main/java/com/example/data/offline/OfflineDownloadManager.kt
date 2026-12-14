package com.example.data.offline

import android.content.Context
import com.example.data.local.OfflineTrackDao
import com.example.data.local.OfflineTrackEntity
import com.example.data.remote.LyricsResponse
import com.example.data.remote.PiFlixApi
import com.example.data.remote.PiFlixConfig
import com.example.domain.model.DownloadProgress
import com.example.domain.model.Track
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class OfflineDownloadManager(
    context: Context,
    private val okHttpClient: OkHttpClient,
    private val api: PiFlixApi,
    private val dao: OfflineTrackDao,
    private val moshi: Moshi
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val offlineDir = File(context.filesDir, "offline").apply { mkdirs() }
    private val activeJobs = ConcurrentHashMap<Int, Job>()

    private val _downloads = MutableStateFlow<Map<Int, DownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<Int, DownloadProgress>> = _downloads.asStateFlow()

    fun enqueue(track: Track) {
        if (activeJobs.containsKey(track.id)) return
        val job = scope.launch {
            downloadInternal(track)
        }
        activeJobs[track.id] = job
        job.invokeOnCompletion { activeJobs.remove(track.id) }
    }

    fun enqueueAll(tracks: List<Track>) {
        tracks.filter { !it.isOfflineCached }.forEach { enqueue(it) }
    }

    fun cancel(trackId: Int) {
        activeJobs.remove(trackId)?.cancel()
        _downloads.update { it - trackId }
    }

    suspend fun removeOffline(trackId: Int) = withContext(Dispatchers.IO) {
        activeJobs.remove(trackId)?.cancel()
        dao.getById(trackId)?.let { entity ->
            runCatching { File(entity.localAudioPath).delete() }
            entity.localPosterPath?.let { path -> runCatching { File(path).delete() } }
        }
        dao.deleteById(trackId)
        _downloads.update { it - trackId }
    }

    private suspend fun downloadInternal(track: Track) {
        _downloads.update { it + (track.id to DownloadProgress(track.id, 0f)) }

        val tempAudio = File(offlineDir, "track_${track.id}.tmp")
        val finalAudio = File(offlineDir, "track_${track.id}.mp3")
        val posterFile = File(offlineDir, "poster_${track.id}.jpg")

        try {
            val streamReq = Request.Builder().url(PiFlixConfig.streamUrl(track.id)).build()
            okHttpClient.newCall(streamReq).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body ?: error("Empty stream")
                val totalBytes = body.contentLength().coerceAtLeast(1L)
                body.byteStream().use { input ->
                    FileOutputStream(tempAudio).use { output ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastReported = -1
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            copied += read
                            val pct = ((copied * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            if (pct != lastReported && (pct - lastReported >= 3 || pct == 99)) {
                                lastReported = pct
                                _downloads.update {
                                    it + (track.id to DownloadProgress(track.id, pct / 100f))
                                }
                            }
                        }
                    }
                }
            }

            if (finalAudio.exists()) finalAudio.delete()
            if (!tempAudio.renameTo(finalAudio)) {
                tempAudio.copyTo(finalAudio, overwrite = true)
                tempAudio.delete()
            }

            val savedPosterPath: String? = runCatching {
                val posterReq = Request.Builder().url(PiFlixConfig.posterUrl(track.id, 640)).build()
                okHttpClient.newCall(posterReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.body?.byteStream()?.use { input ->
                            FileOutputStream(posterFile).use { output -> input.copyTo(output) }
                        }
                        if (posterFile.length() > 0L) posterFile.absolutePath else null
                    } else null
                }
            }.getOrNull()

            val lyricsJson: String? = runCatching {
                val lyrics = api.getLyrics(track.id)
                moshi.adapter(LyricsResponse::class.java).toJson(lyrics)
            }.getOrNull()

            val entity = OfflineTrackEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                duration = track.durationSec,
                bpm = track.bpm,
                musicalKey = track.musicalKey,
                introEnd = track.introEnd,
                outroStart = track.outroStart,
                analyzed = track.analyzed,
                loudness = track.loudness,
                peakDb = track.peakDb,
                localAudioPath = finalAudio.absolutePath,
                localPosterPath = savedPosterPath,
                lyricsJson = lyricsJson,
                fileSizeBytes = finalAudio.length(),
                savedAtMs = System.currentTimeMillis()
            )
            dao.upsert(entity)
            _downloads.update { it + (track.id to DownloadProgress(track.id, 1f, isCompleted = true)) }
        } catch (_: Throwable) {
            runCatching { tempAudio.delete() }
            _downloads.update { it + (track.id to DownloadProgress(track.id, 0f, isFailed = true)) }
        }
    }
}
