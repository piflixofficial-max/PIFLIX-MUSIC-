package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.PiFlixApplication
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class PiFlixMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? PiFlixApplication ?: return
        val controller = app.container.playerController
        when (intent.action) {
            ACTION_PLAY_PAUSE -> {
                if (controller.state.value.currentTrack != null) {
                    app.container.bindMediaSessionService()
                    controller.togglePlayPause()
                } else {
                    openApp(context)
                }
                updateAll(context)
            }
            ACTION_NEXT -> {
                if (controller.state.value.currentTrack != null) {
                    app.container.bindMediaSessionService()
                    controller.skipToNext()
                } else {
                    openApp(context)
                }
                updateAll(context)
            }
            ACTION_PREV -> {
                if (controller.state.value.currentTrack != null) {
                    app.container.bindMediaSessionService()
                    controller.skipToPrevious()
                } else {
                    openApp(context)
                }
                updateAll(context)
            }
        }
    }

    private fun openApp(context: Context) {
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(launch) }
    }

    companion object {
        private const val ACTION_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
        private const val ACTION_NEXT = "com.example.widget.ACTION_NEXT"
        private const val ACTION_PREV = "com.example.widget.ACTION_PREV"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val artCache = ConcurrentHashMap<Int, Bitmap>()

        fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, PiFlixMusicWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(appContext, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val app = context.applicationContext as? PiFlixApplication ?: return
            val state = app.container.playerController.state.value
            val track = state.currentTrack?.let { app.container.repository.resolvePlayableTrack(it) }

            val views = RemoteViews(context.packageName, R.layout.widget_piflix_music)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            views.setOnClickPendingIntent(R.id.widget_artwork, openPending)
            views.setOnClickPendingIntent(R.id.widget_text_container, openPending)

            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                actionPendingIntent(context, ACTION_PREV, 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionPendingIntent(context, ACTION_PLAY_PAUSE, 102)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                actionPendingIntent(context, ACTION_NEXT, 103)
            )

            if (track != null) {
                views.setTextViewText(R.id.widget_title, track.title)
                views.setTextViewText(R.id.widget_artist, track.artist)
                val badge = if (track.isOfflineCached) "OFFLINE · LOCAL" else "STREAMING"
                views.setTextViewText(R.id.widget_source_badge, badge)
                views.setTextColor(
                    R.id.widget_source_badge,
                    Color.parseColor(if (track.isOfflineCached) "#E5B363" else "#EE9352")
                )

                val cachedBmp = artCache[track.id]
                if (cachedBmp != null) {
                    views.setImageViewBitmap(R.id.widget_artwork, cachedBmp)
                } else {
                    views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_widget_music_note)
                    loadArtworkAsync(context, app, track.id, track.localPosterPath, track.posterUrl)
                }
            } else {
                views.setTextViewText(R.id.widget_source_badge, "PFLIX MUSIC")
                views.setTextColor(R.id.widget_source_badge, Color.parseColor("#EE9352"))
                views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_idle_title))
                views.setTextViewText(R.id.widget_artist, context.getString(R.string.widget_idle_subtitle))
                views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_widget_music_note)
            }

            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun loadArtworkAsync(
            context: Context,
            app: PiFlixApplication,
            trackId: Int,
            localPosterPath: String?,
            posterUrl: String?
        ) {
            widgetScope.launch {
                val bmp = runCatching {
                    val localFile = localPosterPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                    if (localFile != null) {
                        decodeScaledBitmap(localFile.readBytes())
                    } else if (!posterUrl.isNullOrBlank()) {
                        val req = Request.Builder().url(posterUrl).get().build()
                        app.container.networkModule.okHttpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                resp.body?.bytes()?.let { decodeScaledBitmap(it) }
                            } else null
                        }
                    } else null
                }.getOrNull()

                if (bmp != null) {
                    if (artCache.size > 12) artCache.clear()
                    artCache[trackId] = bmp
                    updateAll(context)
                }
            }
        }

        private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 240 || bounds.outHeight / sample > 240) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }

        private fun actionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, PiFlixMusicWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
