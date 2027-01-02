package com.example.data.offline

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.OfflineTrackDao
import com.example.data.local.OfflineTrackEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.LyricsResponse
import com.example.data.remote.PiFlixApi
import com.example.data.remote.PiFlixConfig
import com.example.domain.model.DownloadProgress
import com.example.domain.model.Track
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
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
 * Manages offline downloads strictly one by one (serial queue) with optional Wi-Fi-only gating
 * plus a separate LRU smart pre-cache for the next queued song.
 */
class OfflineDownloadManager(
    context: Context,
    private val okHttpClient: OkHttpClient,
    private val api: PiFlixApi,
    private val dao: OfflineTrackDao,
    private val moshi: Moshi,
    private val settingsDataStore: SettingsDataStore? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val offlineDir = File(appContext.filesDir, "offline").apply { mkdirs() }
    private val precacheDir = File(appContext.cacheDir, "precache").apply { mkdirs() }

    private val _downloads = MutableStateFlow<Map<Int, DownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<Int, DownloadProgress>> = _downloads.asStateFlow()

    private val _waitingForWifi = MutableStateFlow(false)
    val waitingForWifi: StateFlow<Boolean> = _waitingForWifi.asStateFlow()

    @Volatile
    private var wifiOnlyEnabled: Boolean = false

    @Volatile
    private var smartPrecacheEnabled: Boolean = true

    // FIFO queue ensuring songs are downloaded strictly one by one
    private val downloadQueue = Collections.synchronizedList(mutableListOf<Track>())
    private val queuedTrackIds = Collections.synchronizedSet(LinkedHashSet<Int>())
    private var workerJob: Job? = null
    private var activeDownloadJob: Job? = null
    private var activeTrackId: Int? = null
    private var precacheJob: Job? = null

    init {
        settingsDataStore?.let { store ->
            scope.launch {
                store.preferencesFlow.collect { prefs ->
                    wifiOnlyEnabled = prefs.wifiOnlyDownloads
                    smartPrecacheEnabled = prefs.smartPrecacheNext
                    if (!prefs.wifiOnlyDownloads) {
                        _waitingForWifi.value = false
                    }
                    if (!prefs.smartPrecacheNext) {
                        precacheJob?.cancel()
                    }
                }
            }
        }
        startWorker()
    }

    fun isOnUnmeteredWifi(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            !cm.isActiveNetworkMetered
    }

    fun getPrecachedFile(trackId: Int): File? {
        val file = File(precacheDir, "track_$trackId.mp3")
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun getPrecacheStats(): Pair<Int, Long> {
        val files = precacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") }.orEmpty()
        return files.size to files.sumOf { it.length() }
    }

    fun clearPrecache() {
        precacheJob?.cancel()
        scope.launch {
            precacheDir.listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    /**
     * Pre-caches the complete audio file for the upcoming queued track into app cache
     * (LRU capped to 3 tracks / ~45 MB) so gapless transitions start instantaneously.
     */
    fun precacheNextTrack(track: Track) {
        if (!smartPrecacheEnabled) return
        if (track.isOfflineCached) return
        if (getPrecachedFile(track.id) != null) return
        if (wifiOnlyEnabled && !isOnUnmeteredWifi()) return

        precacheJob?.cancel()
        precacheJob = scope.launch {
            val tempFile = File(precacheDir, "track_${track.id}.tmp")
            val finalFile = File(precacheDir, "track_${track.id}.mp3")
            try {
                val req = Request.Builder().url(PiFlixConfig.streamUrl(track.id)).build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@launch
                    val body = resp.body ?: return@launch
                    val expectedLen = body.contentLength()
                    // Skip unreasonably huge lossless files (> 24 MB) in background pre-cache
                    if (expectedLen > 24L * 1024 * 1024) return@launch
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var total = 0L
                            while (isActive) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > 24L * 1024 * 1024) {
                                    runCatching { tempFile.delete() }
                                    return@launch
                                }
                                output.write(buf, 0, read)
                            }
                            if (expectedLen > 0L && total != expectedLen) {
                                runCatching { tempFile.delete() }
                                return@launch
                            }
                        }
                    }
                }
                if (tempFile.exists() && tempFile.length() > 0L) {
                    if (finalFile.exists()) finalFile.delete()
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }
                    trimPrecacheLru()
                }
            } catch (e: CancellationException) {
                runCatching { tempFile.delete() }
                throw e
            } catch (_: Throwable) {
                runCatching { tempFile.delete() }
            }
        }
    }

    private fun trimPrecacheLru() {
        val files = precacheDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".mp3") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        var totalBytes = 0L
        files.forEachIndexed { idx, file ->
            totalBytes += file.length()
            if (idx >= 3 || totalBytes > 45L * 1024 * 1024) {
                runCatching { file.delete() }
            }
        }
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

    private fun isInsideOfflineDir(file: File): Boolean {
        return runCatching {
            val base = offlineDir.canonicalFile.path + File.separator
            file.canonicalFile.path.startsWith(base)
        }.getOrDefault(false)
    }

    suspend fun removeOffline(trackId: Int) = withContext(Dispatchers.IO) {
        cancel(trackId)
        dao.getById(trackId)?.let { entity ->
            val audioFile = File(entity.localAudioPath)
            if (isInsideOfflineDir(audioFile)) runCatching { audioFile.delete() }
            entity.localPosterPath?.let { path ->
                val posterFile = File(path)
                if (isInsideOfflineDir(posterFile)) runCatching { posterFile.delete() }
            }
        }
        dao.deleteById(trackId)
        _downloads.update { it - trackId }
    }

    private fun startWorker() {
        workerJob = scope.launch {
            while (isActive) {
                val hasPending = synchronized(downloadQueue) { downloadQueue.isNotEmpty() }
                if (hasPending && wifiOnlyEnabled && !isOnUnmeteredWifi()) {
                    _waitingForWifi.value = true
                    delay(1500L)
                    continue
                }
                _waitingForWifi.value = false

                val nextTrack = synchronized(downloadQueue) {
                    if (downloadQueue.isNotEmpty()) {
                        downloadQueue.removeAt(0).also { queuedTrackIds.remove(it.id) }
                    } else null
                }
                if (nextTrack != null) {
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
        val tempPoster = File(offlineDir, "poster_${track.id}.tmp")
        val posterFile = File(offlineDir, "poster_${track.id}.jpg")

        try {
            // Promote already pre-cached complete file directly to offline storage when available
            val promotedFromPrecache = getPrecachedFile(track.id)?.let { precached ->
                runCatching {
                    precached.copyTo(tempAudio, overwrite = true)
                    if (finalAudio.exists()) finalAudio.delete()
                    if (!tempAudio.renameTo(finalAudio)) {
                        tempAudio.copyTo(finalAudio, overwrite = true)
                        tempAudio.delete()
                    }
                    finalAudio.exists() && finalAudio.length() > 0L
                }.getOrDefault(false)
            } ?: false

            if (promotedFromPrecache) {
                _downloads.update { it + (track.id to DownloadProgress(track.id, 0.99f)) }
            } else {
                val streamReq = Request.Builder().url(PiFlixConfig.streamUrl(track.id)).build()
                okHttpClient.newCall(streamReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty stream")
                    val expectedBytes = body.contentLength()
                    body.byteStream().use { input ->
                        FileOutputStream(tempAudio).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var copied = 0L
                            var lastReported = -1
                            while (currentCoroutineContext().isActive) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                copied += read
                                if (expectedBytes > 0L) {
                                    val pct = ((copied * 100L) / expectedBytes).toInt().coerceIn(0, 99)
                                    if (pct != lastReported && (pct - lastReported >= 3 || pct == 99)) {
                                        lastReported = pct
                                        _downloads.update {
                                            it + (track.id to DownloadProgress(track.id, pct / 100f))
                                        }
                                    }
                                } else {
                                    // Smooth progress for chunked responses without Content-Length
                                    val est = (copied.toFloat() / (copied.toFloat() + 2_500_000f)).coerceIn(0.05f, 0.92f)
                                    val pct = (est * 100).toInt()
                                    if (pct - lastReported >= 5) {
                                        lastReported = pct
                                        _downloads.update {
                                            it + (track.id to DownloadProgress(track.id, est))
                                        }
                                    }
                                }
                            }
                            if (!currentCoroutineContext().isActive) {
                                throw CancellationException("Download canceled")
                            }
                            if (copied <= 0L) {
                                error("Downloaded audio stream was empty")
                            }
                            if (expectedBytes > 0L && copied != expectedBytes) {
                                error("Incomplete download ($copied / $expectedBytes bytes)")
                            }
                        }
                    }
                }
                if (finalAudio.exists()) finalAudio.delete()
                if (!tempAudio.renameTo(finalAudio)) {
                    tempAudio.copyTo(finalAudio, overwrite = true)
                    tempAudio.delete()
                }
            }

            // 2. Download artwork poster atomically with metadata
            val savedPosterPath: String? = runCatching {
                val posterReq = Request.Builder().url(PiFlixConfig.posterUrl(track.id, 640)).build()
                okHttpClient.newCall(posterReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.body?.byteStream()?.use { input ->
                            FileOutputStream(tempPoster).use { output -> input.copyTo(output) }
                        }
                        if (tempPoster.exists() && tempPoster.length() > 0L) {
                            if (posterFile.exists()) posterFile.delete()
                            if (!tempPoster.renameTo(posterFile)) {
                                tempPoster.copyTo(posterFile, overwrite = true)
                                tempPoster.delete()
                            }
                            posterFile.absolutePath
                        } else {
                            runCatching { tempPoster.delete() }
                            null
                        }
                    } else null
                }
            }.getOrElse {
                runCatching { tempPoster.delete() }
                null
            }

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
        } catch (e: CancellationException) {
            runCatching { tempAudio.delete() }
            runCatching { tempPoster.delete() }
            _downloads.update { it - track.id }
            throw e
        } catch (_: Throwable) {
            runCatching { tempAudio.delete() }
            runCatching { tempPoster.delete() }
            _downloads.update { it + (track.id to DownloadProgress(track.id, 0f, isFailed = true)) }
        }
    }
}
