package com.example.player

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.example.MainActivity
import com.example.PiFlixApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private var bitmapLoader: AuthenticatedBitmapLoader? = null
    private var wrappedPlayer: QueueAwareForwardingPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        val app = applicationContext as PiFlixApplication
        val controller = app.container.playerController
        val repository = app.container.repository
        val initialPlayer = controller.getPlaybackPlayer()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val loader = AuthenticatedBitmapLoader(this, app.container.networkModule.okHttpClient)
        bitmapLoader = loader

        val forwarding = QueueAwareForwardingPlayer(initialPlayer, controller)
        wrappedPlayer = forwarding

        val callback = CarLibrarySessionCallback(
            context = this,
            repository = repository,
            controller = controller,
            serviceScope = serviceScope,
            launchAppPendingIntent = sessionPendingIntent
        )

        val session = MediaLibrarySession.Builder(this, forwarding, callback)
            .setSessionActivity(sessionPendingIntent)
            .setBitmapLoader(loader)
            .build()
        mediaLibrarySession = session

        serviceScope.launch {
            controller.activeDeckFlow.collect { deck ->
                if (deck != null && wrappedPlayer?.wrappedPlayer !== deck) {
                    val updated = QueueAwareForwardingPlayer(deck, controller)
                    wrappedPlayer = updated
                    mediaLibrarySession?.player = updated
                }
            }
        }

        serviceScope.launch {
            controller.state
                .map { Triple(it.queue.size, it.currentIndex, it.resolvedNextIndex != null) }
                .distinctUntilChanged()
                .collect {
                    wrappedPlayer?.notifyAvailableCommandsChanged()
                }
        }

        serviceScope.launch {
            controller.state
                .map {
                    listOf(
                        it.currentTrack?.id,
                        it.isPlaying,
                        it.currentTrack?.isOfflineCached,
                        it.isCurrentFavorite,
                        it.preferences.shuffleEnabled,
                        it.preferences.repeatMode,
                        it.preferences.eqBassDb,
                        it.preferences.eqMidDb,
                        it.preferences.eqTrebleDb,
                        it.preferences.normalizeVolume,
                        it.preferences.automixEnabled
                    )
                }
                .distinctUntilChanged()
                .collect {
                    com.example.widget.WidgetUpdater.updateAllWidgets(this@PlaybackService)
                }
        }

        serviceScope.launch {
            controller.progressState
                .map { prog ->
                    if (prog.durationMs > 0L) ((prog.positionMs * 50L) / prog.durationMs).toInt()
                    else 0
                }
                .distinctUntilChanged()
                .collect {
                    com.example.widget.WidgetUpdater.updateAllWidgets(this@PlaybackService)
                }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaLibrarySession?.release()
        mediaLibrarySession = null
        wrappedPlayer = null
        bitmapLoader?.release()
        bitmapLoader = null
        super.onDestroy()
    }
}
