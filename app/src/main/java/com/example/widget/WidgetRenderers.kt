package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.media.AudioManager
import android.view.View
import android.widget.RemoteViews
import com.example.PiFlixApplication
import com.example.R
import com.example.data.local.RepeatModePref
import kotlin.math.roundToInt

/**
 * Pure RemoteViews renderers for all 10 Pflix home-screen widgets.
 * Every readout, chart, cover, and control uses real app state or real Android APIs.
 */
object WidgetRenderers {

    fun renderTransportBar(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val state = app.container.playerController.state.value
        val views = RemoteViews(context.packageName, R.layout.widget_piflix_music)

        views.setOnClickPendingIntent(
            R.id.widget_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_NOW_PLAYING, 100)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_open,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_HOME, 101)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_replay,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_SEEK_BACK, 102)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_shuffle,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_SHUFFLE, 103)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_prev,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PREV, 104)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_play_pause,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PLAY_PAUSE, 105)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_next,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_NEXT, 106)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_repeat,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_REPEAT, 107)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_volume,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_VOLUME_PANEL, 108)
        )

        views.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        views.setInt(
            R.id.widget_btn_shuffle,
            "setImageAlpha",
            if (state.preferences.shuffleEnabled) 255 else 115
        )
        views.setInt(
            R.id.widget_btn_repeat,
            "setImageAlpha",
            if (state.preferences.repeatMode != RepeatModePref.OFF) 255 else 115
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderVerticalNav(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_vertical_nav)
        views.setOnClickPendingIntent(
            R.id.widget_vnav_home,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_HOME, 201)
        )
        views.setOnClickPendingIntent(
            R.id.widget_vnav_next,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_NEXT, 202)
        )
        views.setOnClickPendingIntent(
            R.id.widget_vnav_play,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_NOW_PLAYING, 203)
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderMixesCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val lib = WidgetSnapshotStore.loadLibrarySnapshot(context)
        val views = RemoteViews(context.packageName, R.layout.widget_mixes)
        views.setOnClickPendingIntent(
            R.id.widget_mixes_header,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY, 300)
        )
        views.setOnClickPendingIntent(
            R.id.widget_mix_all,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY, 301)
        )
        views.setOnClickPendingIntent(
            R.id.widget_mix_liked,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY_LIKED, 302)
        )
        views.setOnClickPendingIntent(
            R.id.widget_mix_offline,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_DOWNLOADS, 303)
        )
        views.setOnClickPendingIntent(
            R.id.widget_mix_shuffle,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_SHUFFLE_ALL, 304)
        )

        if (lib.likedCount > 0) {
            views.setViewVisibility(R.id.widget_mix_liked_badge, View.VISIBLE)
            views.setTextViewText(R.id.widget_mix_liked_badge, lib.likedCount.toString())
        } else {
            views.setViewVisibility(R.id.widget_mix_liked_badge, View.GONE)
        }
        manager.updateAppWidget(widgetId, views)
    }

    fun renderDialCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val state = app.container.playerController.state.value
        val progressState = app.container.playerController.progressState.value
        val track = state.currentTrack?.let { app.container.repository.resolvePlayableTrack(it) }

        val durationMs = progressState.durationMs.takeIf { it > 0L }
            ?: ((track?.durationSec ?: 0.0) * 1000.0).toLong()
        val positionMs = progressState.positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        val percent = (fraction * 100f).roundToInt()

        val views = RemoteViews(context.packageName, R.layout.widget_dial)
        views.setOnClickPendingIntent(
            R.id.widget_dial_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_NOW_PLAYING, 400)
        )
        views.setTextViewText(R.id.widget_dial_percent, "$percent%")
        views.setImageViewBitmap(R.id.widget_dial_dots, WidgetCanvasRenderer.drawDialDots(fraction))
        views.setProgressBar(R.id.widget_dial_progress, 100, percent, false)
        views.setTextViewText(R.id.widget_dial_elapsed, WidgetCanvasRenderer.formatMmSs(positionMs))
        views.setTextViewText(R.id.widget_dial_duration, WidgetCanvasRenderer.formatMmSs(durationMs))

        if (track != null) {
            views.setTextViewText(R.id.widget_dial_title, track.title)
            views.setTextViewText(R.id.widget_dial_artist, track.artist)
            val cached = WidgetArtworkLoader.getCached(track.id)
            if (cached != null) {
                views.setImageViewBitmap(
                    R.id.widget_dial_artwork,
                    WidgetArtworkLoader.roundedBitmap(cached, 128, 22f)
                )
            } else {
                views.setImageViewResource(R.id.widget_dial_artwork, R.drawable.ic_widget_music_note)
                WidgetArtworkLoader.requestLoad(
                    context = context,
                    app = app,
                    trackId = track.id,
                    localPosterPath = track.localPosterPath,
                    posterUrl = track.posterUrl
                ) { WidgetUpdater.updateAllWidgets(context) }
            }
        } else {
            views.setTextViewText(R.id.widget_dial_title, context.getString(R.string.widget_idle_title))
            views.setTextViewText(R.id.widget_dial_artist, context.getString(R.string.widget_idle_subtitle))
            views.setImageViewResource(R.id.widget_dial_artwork, R.drawable.ic_widget_music_note)
        }
        manager.updateAppWidget(widgetId, views)
    }

    fun renderPreferencesCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val prefs = app.container.playerController.state.value.preferences
        val views = RemoteViews(context.packageName, R.layout.widget_preferences)

        views.setImageViewBitmap(
            R.id.widget_prefs_eq_chart,
            WidgetCanvasRenderer.drawEqualizerRails(
                eqBassDb = prefs.eqBassDb,
                eqMidDb = prefs.eqMidDb,
                eqTrebleDb = prefs.eqTrebleDb,
                normalizeEnabled = prefs.normalizeVolume,
                automixEnabled = prefs.automixEnabled
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_prefs_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_SETTINGS, 500)
        )
        views.setOnClickPendingIntent(
            R.id.widget_prefs_settings,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_SETTINGS, 501)
        )
        views.setOnClickPendingIntent(
            R.id.widget_prefs_library_chip,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY, 502)
        )
        views.setOnClickPendingIntent(
            R.id.widget_prefs_search_btn,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY_SEARCH, 503)
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderQueuePill(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val state = app.container.playerController.state.value
        val lib = WidgetSnapshotStore.loadLibrarySnapshot(context)

        val candidates = if (state.queue.isNotEmpty()) {
            val start = state.currentIndex.coerceAtLeast(0)
            state.queue.drop(start).take(3).map { Triple(it.id, it.localPosterPath, it.posterUrl) }
        } else {
            lib.favoriteTracks.take(3).map { Triple(it.id, it.localPosterPath, it.posterUrl) }
        }

        val bitmaps = candidates.mapNotNull { (id, local, url) ->
            val cached = WidgetArtworkLoader.getCached(id)
            if (cached == null) {
                WidgetArtworkLoader.requestLoad(context, app, id, local, url) {
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
            cached
        }

        val views = RemoteViews(context.packageName, R.layout.widget_queue_pill)
        val stackBmp = if (bitmaps.isNotEmpty()) {
            WidgetArtworkLoader.stackedCirclesBitmap(bitmaps, diameterPx = 78, overlapPx = 28)
        } else {
            WidgetArtworkLoader.placeholderCirclesBitmap(3, diameterPx = 78, overlapPx = 28)
        }
        views.setImageViewBitmap(R.id.widget_queue_avatars, stackBmp)
        views.setImageViewBitmap(
            R.id.widget_queue_wave,
            WidgetCanvasRenderer.drawCompactWaveform(state.isPlaying)
        )
        views.setImageViewResource(
            R.id.widget_queue_play_btn,
            if (state.isPlaying) R.drawable.ic_widget_pause_dark else R.drawable.ic_widget_play_dark
        )
        views.setOnClickPendingIntent(
            R.id.widget_queue_pill_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_NOW_PLAYING, 600)
        )
        views.setOnClickPendingIntent(
            R.id.widget_queue_play_btn,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PLAY_PAUSE, 601)
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderWaveformPill(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val state = app.container.playerController.state.value
        val progressState = app.container.playerController.progressState.value
        val track = state.currentTrack
        val durationMs = progressState.durationMs.takeIf { it > 0L }
            ?: ((track?.durationSec ?: 0.0) * 1000.0).toLong()
        val positionMs = progressState.positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

        val views = RemoteViews(context.packageName, R.layout.widget_waveform)
        views.setImageViewBitmap(
            R.id.widget_wave_bars,
            WidgetCanvasRenderer.drawBlueWaveform(fraction)
        )
        views.setTextViewText(
            R.id.widget_wave_time,
            WidgetCanvasRenderer.formatMmSs(if (durationMs > 0L) durationMs else positionMs)
        )
        views.setImageViewResource(
            R.id.widget_wave_play_btn,
            if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        views.setOnClickPendingIntent(
            R.id.widget_wave_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_NOW_PLAYING, 700)
        )
        views.setOnClickPendingIntent(
            R.id.widget_wave_play_btn,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PLAY_PAUSE, 701)
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderStatsCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val stats = WidgetSnapshotStore.loadStats(context)
        val views = RemoteViews(context.packageName, R.layout.widget_stats)
        views.setImageViewBitmap(
            R.id.widget_stats_chart,
            WidgetCanvasRenderer.drawStatsSparkline(stats.sparklineValues, stats.peakLabel)
        )
        val summary = if (stats.totalPlays > 0) {
            "● ${stats.totalPlays} plays"
        } else {
            context.getString(R.string.widget_stats_empty)
        }
        views.setTextViewText(R.id.widget_stats_label, summary)
        views.setOnClickPendingIntent(
            R.id.widget_stats_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_STATS, 800)
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderFavoritesCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val stats = WidgetSnapshotStore.loadStats(context)
        val lib = WidgetSnapshotStore.loadLibrarySnapshot(context)
        val views = RemoteViews(context.packageName, R.layout.widget_favorites)

        views.setImageViewBitmap(
            R.id.widget_fav_bars,
            WidgetCanvasRenderer.drawFavoritesBars(stats.barValues)
        )
        val legendText = if (stats.barLabels.isNotEmpty()) {
            stats.barLabels.take(3).joinToString("  ·  ")
        } else {
            context.getString(R.string.widget_fav_legend_default)
        }
        views.setTextViewText(R.id.widget_fav_legend, legendText)

        val displayCount = if (lib.likedCount > 0) lib.likedCount else lib.offlineCount
        views.setTextViewText(R.id.widget_fav_count, displayCount.toString())

        val stackBitmaps = lib.favoriteTracks.take(3).mapNotNull { t ->
            val cached = WidgetArtworkLoader.getCached(t.id)
            if (cached == null) {
                WidgetArtworkLoader.requestLoad(context, app, t.id, t.localPosterPath, t.posterUrl) {
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
            cached
        }
        views.setImageViewBitmap(
            R.id.widget_fav_stack,
            if (stackBitmaps.isNotEmpty()) {
                WidgetArtworkLoader.stackedCirclesBitmap(stackBitmaps, diameterPx = 56, overlapPx = 18)
            } else {
                WidgetArtworkLoader.placeholderCirclesBitmap(3, diameterPx = 56, overlapPx = 18)
            }
        )

        views.setOnClickPendingIntent(
            R.id.widget_fav_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY_LIKED, 900)
        )

        bindFavoriteRow(
            context = context,
            app = app,
            views = views,
            track = lib.favoriteTracks.getOrNull(0),
            rowId = R.id.widget_fav_row_1,
            artId = R.id.widget_fav_art_1,
            titleId = R.id.widget_fav_title_1,
            artistId = R.id.widget_fav_artist_1,
            requestCode = 901
        )
        bindFavoriteRow(
            context = context,
            app = app,
            views = views,
            track = lib.favoriteTracks.getOrNull(1),
            rowId = R.id.widget_fav_row_2,
            artId = R.id.widget_fav_art_2,
            titleId = R.id.widget_fav_title_2,
            artistId = R.id.widget_fav_artist_2,
            requestCode = 902
        )
        manager.updateAppWidget(widgetId, views)
    }

    private fun bindFavoriteRow(
        context: Context,
        app: PiFlixApplication,
        views: RemoteViews,
        track: WidgetTrackSummary?,
        rowId: Int,
        artId: Int,
        titleId: Int,
        artistId: Int,
        requestCode: Int
    ) {
        if (track != null) {
            views.setViewVisibility(rowId, View.VISIBLE)
            views.setTextViewText(titleId, track.title)
            views.setTextViewText(artistId, track.artist)
            val cached = WidgetArtworkLoader.getCached(track.id)
            if (cached != null) {
                views.setImageViewBitmap(artId, WidgetArtworkLoader.roundedBitmap(cached, 96, 16f))
            } else {
                views.setImageViewResource(artId, R.drawable.ic_widget_music_note)
                WidgetArtworkLoader.requestLoad(context, app, track.id, track.localPosterPath, track.posterUrl) {
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
            views.setOnClickPendingIntent(
                rowId,
                WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PLAY_TRACK, requestCode, track.id)
            )
        } else {
            views.setTextViewText(titleId, context.getString(R.string.car_liked_songs))
            views.setTextViewText(artistId, context.getString(R.string.widget_idle_subtitle))
            views.setImageViewResource(artId, R.drawable.ic_widget_music_note)
            views.setOnClickPendingIntent(
                rowId,
                WidgetActions.openAppIntent(context, WidgetActions.DEST_LIBRARY_LIKED, requestCode)
            )
        }
    }

    fun renderAudioStatusCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC)?.coerceIn(0, maxVol) ?: 0
        val volFraction = curVol.toFloat() / maxVol.toFloat()
        val volPct = (volFraction * 100f).roundToInt()

        val state = app.container.playerController.state.value
        val progressState = app.container.playerController.progressState.value
        val lib = WidgetSnapshotStore.loadLibrarySnapshot(context)
        val durationMs = progressState.durationMs.takeIf { it > 0L }
            ?: ((state.currentTrack?.durationSec ?: 0.0) * 1000.0).toLong()
        val rightFraction = when {
            durationMs > 0L -> (progressState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            lib.totalTracks > 0 -> (lib.offlineCount.toFloat() / lib.totalTracks.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

        val views = RemoteViews(context.packageName, R.layout.widget_audio_status)
        val subtitle = when {
            state.isPlaying -> "Playing · ${state.currentTrack?.title.orEmpty().ifBlank { "Pflix" }}"
            lib.offlineCount > 0 -> "${lib.offlineCount} saved offline"
            else -> context.getString(R.string.widget_audio_ready)
        }
        views.setTextViewText(R.id.widget_audio_subtitle, subtitle)
        views.setTextViewText(R.id.widget_audio_center_pct, "$volPct%")
        views.setImageViewBitmap(
            R.id.widget_audio_arc_left,
            WidgetCanvasRenderer.drawArcGauge(volFraction, isLeft = true)
        )
        views.setImageViewBitmap(
            R.id.widget_audio_arc_right,
            WidgetCanvasRenderer.drawArcGauge(rightFraction, isLeft = false)
        )

        views.setOnClickPendingIntent(
            R.id.widget_audio_left,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_VOLUME_PANEL, 1001)
        )
        views.setOnClickPendingIntent(
            R.id.widget_audio_center,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_VOLUME_PANEL, 1002)
        )
        views.setOnClickPendingIntent(
            R.id.widget_audio_right,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_DOWNLOADS, 1003)
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun renderHeroCard(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val app = context.applicationContext as? PiFlixApplication ?: return
        val state = app.container.playerController.state.value
        val progressState = app.container.playerController.progressState.value
        val track = state.currentTrack?.let { app.container.repository.resolvePlayableTrack(it) }

        val durationMs = progressState.durationMs.takeIf { it > 0L }
            ?: ((track?.durationSec ?: 0.0) * 1000.0).toLong()
        val positionMs = progressState.positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

        val views = RemoteViews(context.packageName, R.layout.widget_hero_card)
        views.setOnClickPendingIntent(
            R.id.widget_hero_root,
            WidgetActions.openAppIntent(context, WidgetActions.DEST_NOW_PLAYING, 1100)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_favorite,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_TOGGLE_FAVORITE, 1101)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_output,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_VOLUME_PANEL, 1102)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_shuffle,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_SHUFFLE, 1103)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_prev,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PREV, 1104)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_play_pause,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_PLAY_PAUSE, 1105)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_next,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_NEXT, 1106)
        )
        views.setOnClickPendingIntent(
            R.id.widget_hero_repeat,
            WidgetActions.broadcastIntent(context, WidgetActions.ACTION_REPEAT, 1107)
        )

        views.setImageViewResource(
            R.id.widget_hero_favorite,
            if (state.isCurrentFavorite) R.drawable.ic_widget_heart_white
            else R.drawable.ic_widget_heart_outline_white
        )
        views.setImageViewResource(
            R.id.widget_hero_play_pause,
            if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        views.setInt(
            R.id.widget_hero_shuffle,
            "setImageAlpha",
            if (state.preferences.shuffleEnabled) 255 else 120
        )
        views.setInt(
            R.id.widget_hero_repeat,
            "setImageAlpha",
            if (state.preferences.repeatMode != RepeatModePref.OFF) 255 else 120
        )
        views.setTextViewText(R.id.widget_hero_elapsed, WidgetCanvasRenderer.formatMmSs(positionMs))
        views.setTextViewText(R.id.widget_hero_duration, WidgetCanvasRenderer.formatMmSs(durationMs))
        views.setImageViewBitmap(
            R.id.widget_hero_scrubber,
            WidgetCanvasRenderer.drawAmberScrubber(fraction)
        )

        if (track != null) {
            views.setTextViewText(R.id.widget_hero_title, track.title)
            views.setTextViewText(R.id.widget_hero_artist, track.artist)
            val cached = WidgetArtworkLoader.getCached(track.id)
            if (cached != null) {
                views.setImageViewBitmap(
                    R.id.widget_hero_artwork,
                    WidgetArtworkLoader.topRoundedBitmap(cached, widthPx = 640, heightPx = 380, radiusPx = 48f)
                )
            } else {
                views.setImageViewResource(R.id.widget_hero_artwork, R.drawable.ic_widget_music_note)
                WidgetArtworkLoader.requestLoad(
                    context = context,
                    app = app,
                    trackId = track.id,
                    localPosterPath = track.localPosterPath,
                    posterUrl = track.posterUrl
                ) { WidgetUpdater.updateAllWidgets(context) }
            }
        } else {
            views.setTextViewText(R.id.widget_hero_title, context.getString(R.string.widget_idle_title))
            views.setTextViewText(R.id.widget_hero_artist, context.getString(R.string.widget_idle_subtitle))
            views.setImageViewResource(R.id.widget_hero_artwork, R.drawable.ic_widget_music_note)
        }
        manager.updateAppWidget(widgetId, views)
    }
}
