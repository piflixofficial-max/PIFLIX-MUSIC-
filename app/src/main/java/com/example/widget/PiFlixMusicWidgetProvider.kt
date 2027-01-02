package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import com.example.MainActivity
import com.example.PiFlixApplication
import kotlinx.coroutines.launch

class PiFlixMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            WidgetRenderers.renderTransportBar(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? PiFlixApplication ?: return
        val controller = app.container.playerController

        when (intent.action) {
            WidgetActions.ACTION_PLAY_PAUSE -> {
                if (controller.state.value.currentTrack != null) {
                    app.container.bindMediaSessionService()
                    controller.togglePlayPause()
                } else {
                    openApp(context, WidgetActions.DEST_HOME)
                }
                updateAll(context)
            }
            WidgetActions.ACTION_NEXT -> {
                if (controller.state.value.currentTrack != null) {
                    app.container.bindMediaSessionService()
                    controller.skipToNext()
                } else {
                    openApp(context, WidgetActions.DEST_HOME)
                }
                updateAll(context)
            }
            WidgetActions.ACTION_PREV -> {
                if (controller.state.value.currentTrack != null) {
                    app.container.bindMediaSessionService()
                    controller.skipToPrevious()
                } else {
                    openApp(context, WidgetActions.DEST_HOME)
                }
                updateAll(context)
            }
            WidgetActions.ACTION_SEEK_BACK -> {
                if (controller.state.value.currentTrack != null) {
                    val cur = controller.progressState.value.positionMs
                    controller.seekTo((cur - 15_000L).coerceAtLeast(0L))
                } else {
                    openApp(context, WidgetActions.DEST_NOW_PLAYING)
                }
                updateAll(context)
            }
            WidgetActions.ACTION_SHUFFLE -> {
                controller.toggleShuffle()
                updateAll(context)
            }
            WidgetActions.ACTION_REPEAT -> {
                controller.cycleRepeatMode()
                updateAll(context)
            }
            WidgetActions.ACTION_VOLUME_PANEL -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_SAME,
                    AudioManager.FLAG_SHOW_UI
                )
                updateAll(context)
            }
            WidgetActions.ACTION_PLAY_TRACK -> {
                val trackId = intent.getIntExtra(WidgetActions.EXTRA_TRACK_ID, -1)
                if (trackId > 0) {
                    openApp(context, WidgetActions.DEST_NOW_PLAYING, trackId)
                } else {
                    openApp(context, WidgetActions.DEST_LIBRARY_LIKED)
                }
            }
            WidgetActions.ACTION_TOGGLE_FAVORITE -> {
                val currentTrack = controller.state.value.currentTrack
                if (currentTrack == null) {
                    openApp(context, WidgetActions.DEST_LIBRARY_LIKED)
                } else {
                    val pendingResult = goAsync()
                    val appContext = context.applicationContext
                    actionScope.launch {
                        try {
                            app.container.repository.toggleFavorite(currentTrack.id)
                                .onSuccess { isFav ->
                                    controller.updateFavoriteStatus(currentTrack.id, isFav)
                                }
                            updateAll(appContext)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun openApp(context: Context, destination: String, trackId: Int? = null) {
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(WidgetActions.EXTRA_DESTINATION, destination)
            if (trackId != null) putExtra(WidgetActions.EXTRA_TRACK_ID, trackId)
        }
        runCatching { context.startActivity(launch) }
    }

    companion object {
        private val actionScope = kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
        )

        fun updateAll(context: Context) {
            WidgetUpdater.updateAllWidgets(context)
        }
    }
}
