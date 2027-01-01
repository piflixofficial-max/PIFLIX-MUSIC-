package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.PiFlixDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.offline.OfflineDownloadManager
import com.example.data.remote.NetworkModule
import com.example.data.repository.PiFlixRepository
import com.example.player.MusicPlayerController
import com.example.player.PlaybackService
import com.google.common.util.concurrent.MoreExecutors

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val deviceCapabilities: DeviceCapabilities = DevicePerformance.inspect(appContext)
    val settingsDataStore = SettingsDataStore(appContext)
    val networkModule = NetworkModule(appContext, deviceCapabilities)
    val database: PiFlixDatabase by lazy { PiFlixDatabase.build(appContext) }
    val offlineDownloadManager: OfflineDownloadManager by lazy {
        OfflineDownloadManager(
            context = appContext,
            okHttpClient = networkModule.okHttpClient,
            api = networkModule.api,
            dao = database.offlineTrackDao(),
            moshi = networkModule.moshi,
            settingsDataStore = settingsDataStore
        )
    }
    val repository: PiFlixRepository by lazy {
        PiFlixRepository(
            api = networkModule.api,
            networkModule = networkModule,
            settingsDataStore = settingsDataStore,
            offlineDao = database.offlineTrackDao(),
            appCacheDao = database.appCacheDao(),
            downloadManager = offlineDownloadManager,
            moshi = networkModule.moshi
        )
    }
    val playerController: MusicPlayerController by lazy {
        MusicPlayerController(
            context = appContext,
            okHttpClient = networkModule.okHttpClient,
            repository = repository,
            settingsDataStore = settingsDataStore
        )
    }

    @Volatile
    private var mediaController: MediaController? = null

    fun bindMediaSessionService() {
        if (mediaController != null) return
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            runCatching {
                mediaController = future.get()
            }
        }, MoreExecutors.directExecutor())
    }
}

class PiFlixApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!::container.isInitialized) return
        when {
            level >= TRIM_MEMORY_MODERATE -> container.networkModule.imageLoader.memoryCache?.clear()
            level >= TRIM_MEMORY_RUNNING_LOW -> {
                container.networkModule.imageLoader.memoryCache?.let { cache ->
                    cache.trimMemory(level)
                }
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (::container.isInitialized) {
            container.networkModule.imageLoader.memoryCache?.clear()
        }
    }
}
