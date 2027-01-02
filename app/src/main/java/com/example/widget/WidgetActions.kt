package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.MainActivity

object WidgetActions {
    const val EXTRA_DESTINATION = "piflix_widget_destination"
    const val EXTRA_TRACK_ID = "piflix_widget_track_id"

    const val DEST_HOME = "home"
    const val DEST_LIBRARY = "library"
    const val DEST_LIBRARY_SEARCH = "library_search"
    const val DEST_LIBRARY_LIKED = "library_liked"
    const val DEST_DOWNLOADS = "downloads"
    const val DEST_STATS = "stats"
    const val DEST_SETTINGS = "settings"
    const val DEST_NOW_PLAYING = "now_playing"
    const val DEST_SHUFFLE_ALL = "shuffle_all"

    const val ACTION_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.widget.ACTION_NEXT"
    const val ACTION_PREV = "com.example.widget.ACTION_PREV"
    const val ACTION_SEEK_BACK = "com.example.widget.ACTION_SEEK_BACK"
    const val ACTION_SHUFFLE = "com.example.widget.ACTION_SHUFFLE"
    const val ACTION_REPEAT = "com.example.widget.ACTION_REPEAT"
    const val ACTION_VOLUME_PANEL = "com.example.widget.ACTION_VOLUME_PANEL"
    const val ACTION_PLAY_TRACK = "com.example.widget.ACTION_PLAY_TRACK"
    const val ACTION_TOGGLE_FAVORITE = "com.example.widget.ACTION_TOGGLE_FAVORITE"

    fun broadcastIntent(
        context: Context,
        action: String,
        requestCode: Int,
        trackId: Int? = null
    ): PendingIntent {
        val intent = Intent(context, PiFlixMusicWidgetProvider::class.java).apply {
            this.action = action
            `package` = context.packageName
            if (trackId != null) putExtra(EXTRA_TRACK_ID, trackId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun openAppIntent(
        context: Context,
        destination: String,
        requestCode: Int,
        trackId: Int? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_DESTINATION, destination)
            if (trackId != null) putExtra(EXTRA_TRACK_ID, trackId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

object WidgetUpdater {
    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)

        fun dispatch(cls: Class<*>, updater: (Context, AppWidgetManager, Int) -> Unit) {
            val ids = manager.getAppWidgetIds(ComponentName(appContext, cls))
            if (ids.isEmpty()) return
            for (id in ids) {
                updater(appContext, manager, id)
            }
        }

        dispatch(PiFlixMusicWidgetProvider::class.java, WidgetRenderers::renderTransportBar)
        dispatch(PiFlixVerticalNavWidgetProvider::class.java, WidgetRenderers::renderVerticalNav)
        dispatch(PiFlixMixesWidgetProvider::class.java, WidgetRenderers::renderMixesCard)
        dispatch(PiFlixDialWidgetProvider::class.java, WidgetRenderers::renderDialCard)
        dispatch(PiFlixPreferencesWidgetProvider::class.java, WidgetRenderers::renderPreferencesCard)
        dispatch(PiFlixQueuePillWidgetProvider::class.java, WidgetRenderers::renderQueuePill)
        dispatch(PiFlixWaveformWidgetProvider::class.java, WidgetRenderers::renderWaveformPill)
        dispatch(PiFlixStatsWidgetProvider::class.java, WidgetRenderers::renderStatsCard)
        dispatch(PiFlixFavoritesWidgetProvider::class.java, WidgetRenderers::renderFavoritesCard)
        dispatch(PiFlixAudioStatusWidgetProvider::class.java, WidgetRenderers::renderAudioStatusCard)
        dispatch(PiFlixHeroCardWidgetProvider::class.java, WidgetRenderers::renderHeroCard)
    }
}
