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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import java.util.LinkedHashSet

/**
 * Manages offline downloads ensuring songs are downloaded strictly one by one (serial queue)
 * and requesting only one song at a time from the network, complete with all metadata, artwork, and lyrics.
 */
class OfflineDownloadManager(
    context: Context,
    private val okHttpClient: OkHttpClient,
    private val api: PiFlixApi,
    private val dao: OfflineTrackDao,
    private val moshi: Moshi
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val offlineDir = File(context.filesDir, "offline").apply { mkdirs() }

    private val _downloads = MutableStateFlow<Map<Int, DownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<Int, DownloadProgress>> = _downloads.asStateFlow()

    // FIFO queue ensuring songs are downloaded strictly one by one
    private val downloadQueue = Collections.synchronizedList(mutableListOf<Track>())
    private val queuedTrackIds = Collections.synchronizedSet(LinkedHashSet<Int>())
    private var workerJob: Job? = null
    private var activeDownloadJob: Job? = null
    private var activeTrackId: Int? = null

    init {
        startWorker()
    }

    fun enqueue(track: Track) {
        if (track.isOfflineCached) return
        synchronized(downloadQueue) {
            if (queuedTrackIds.contains(track.id)) return
            if (_downloads.value[track.id]?.isCompleted == true) return
            queuedTrackIds.add(track.id)
            downloadQueue.add(track)
            _downloads.update { it + (track.id to DownloadProgress(track.id, 0f)) }
        }
    }

    fun enqueueAll(tracks: List<Track>) {
        tracks.filter { !it.isOfflineCached }.forEach { enqueue(it) }
    }

    fun cancel(trackId: Int) {
        synchronized(downloadQueue) {
            queuedTrackIds.remove(trackId)
            downloadQueue.removeIf { it.id == trackId }
        }
        if (activeTrackId == trackId) {
            activeDownloadJob?.cancel()
            activeTrackId = null
        }
        _downloads.update { it - trackId }
    }

    suspend fun removeOffline(trackId: Int) = withContext(Dispatchers.IO) {
        cancel(trackId)
        dao.getById(trackId)?.let { entity ->
            runCatching { File(entity.localAudioPath).delete() }
            entity.localPosterPath?.let { path -> runCatching { File(path).delete() } }
        }
        dao.deleteById(trackId)
        _downloads.update { it - trackId }
    }

    private fun startWorker() {
        workerJob = scope.launch {
            while (isActive) {
                val nextTrack = synchronized(downloadQueue) {
                    if (downloadQueue.isNotEmpty()) downloadQueue.removeAt(0) else null
                }
                if (nextTrack != null) {
                    queuedTrackIds.remove(nextTrack.id)
                    activeTrackId = nextTrack.id
                    val job = launch {
                        downloadWithMetadata(nextTrack)
                    }
                    activeDownloadJob = job
                    job.join()
                    activeTrackId = null
                    activeDownloadJob = null
                } else {
                    delay(300L)
                }
            }
        }
    }

    private suspend fun downloadWithMetadata(track: Track) {
        _downloads.update { it + (track.id to DownloadProgress(track.id, 0f)) }

        val tempAudio = File(offlineDir, "track_${track.id}.tmp")
        val finalAudio = File(offlineDir, "track_${track.id}.mp3")
        val posterFile = File(offlineDir, "poster_${track.id}.jpg")

        try {
            // 1. Download audio stream (requesting only one song at a time)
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

            // 2. Download artwork poster with metadata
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

            // 3. Fetch synchronized lyrics metadata
            val lyricsJson: String? = runCatching {
                val lyrics = api.getLyrics(track.id)
                moshi.adapter(LyricsResponse::class.java).toJson(lyrics)
            }.getOrNull()

            // 4. Save entity with complete track metadata into local DAO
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
