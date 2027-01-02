package com.example.widget

import android.content.Context
import android.graphics.Color
import com.example.data.remote.ListeningStatsDto
import com.example.domain.model.Track
import org.json.JSONArray
import org.json.JSONObject

/**
 * Centralized colors for Pflix home-screen widgets (RemoteViews + Canvas bitmaps),
 * styled to match the minimalist obsidian capsule reference aesthetic.
 */
object WidgetPalette {
    val CardBg: Int = Color.parseColor("#0A0A0C")
    val CardSurface: Int = Color.parseColor("#18181D")
    val CardStroke: Int = Color.parseColor("#282830")
    val InnerPillWhite: Int = Color.parseColor("#FFFFFF")
    val InkLight: Int = Color.parseColor("#F5F5F7")
    val InkMuted: Int = Color.parseColor("#9A9AA5")
    val InkDim: Int = Color.parseColor("#54545E")
    val InkDark: Int = Color.parseColor("#0F1115")

    val AccentGreen: Int = Color.parseColor("#34D36A")
    val AccentGreenGlow: Int = Color.parseColor("#4034D36A")
    val AccentGreenDim: Int = Color.parseColor("#2E3B33")
    val AccentRed: Int = Color.parseColor("#FF453A")
    val AccentBlue: Int = Color.parseColor("#3B9EFF")
    val AccentBlueDim: Int = Color.parseColor("#293445")
    val AccentAmber: Int = Color.parseColor("#F5C443")
    val TrackRail: Int = Color.parseColor("#26262E")
}

data class WidgetTrackSummary(
    val id: Int,
    val title: String,
    val artist: String,
    val durationSec: Double,
    val posterUrl: String?,
    val localPosterPath: String?
)

data class WidgetStatsSnapshot(
    val totalPlays: Int = 0,
    val uniqueSongs: Int = 0,
    val minutes: Int = 0,
    val sparklineValues: List<Float> = emptyList(),
    val peakLabel: String = "",
    val barValues: List<Float> = emptyList(),
    val barLabels: List<String> = emptyList()
)

data class WidgetLibrarySnapshot(
    val totalTracks: Int = 0,
    val likedCount: Int = 0,
    val offlineCount: Int = 0,
    val favoriteTracks: List<WidgetTrackSummary> = emptyList()
)

/**
 * Lightweight SharedPreferences cache so widgets always render real Pflix stats,
 * favorites, and library counts immediately even before network calls complete.
 */
object WidgetSnapshotStore {
    private const val PREFS_NAME = "piflix_widget_snapshots"
    private const val KEY_STATS_JSON = "stats_json"
    private const val KEY_LIB_JSON = "library_json"

    fun saveStats(context: Context, stats: ListeningStatsDto) {
        val songPlays = stats.songs.take(8).map { it.plays.toFloat().coerceAtLeast(0f) }
        val peakVal = stats.songs.maxOfOrNull { it.plays } ?: 0
        val peakLabel = if (peakVal > 0) "${peakVal}p" else ""
        val artistTop = stats.artists.take(4)
        val barValues = artistTop.map { it.plays.toFloat().coerceAtLeast(0f) }
        val barLabels = artistTop.map { it.artist?.takeIf { a -> a.isNotBlank() } ?: "Artist" }

        val obj = JSONObject().apply {
            put("totalPlays", stats.totalPlays)
            put("uniqueSongs", stats.uniqueSongs)
            put("minutes", stats.minutes)
            put("peakLabel", peakLabel)
            put("spark", JSONArray(songPlays))
            put("bars", JSONArray(barValues))
            put("barLabels", JSONArray(barLabels))
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STATS_JSON, obj.toString())
            .apply()
    }

    fun loadStats(context: Context): WidgetStatsSnapshot {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STATS_JSON, null) ?: return WidgetStatsSnapshot()
        return runCatching {
            val obj = JSONObject(raw)
            val sparkArr = obj.optJSONArray("spark") ?: JSONArray()
            val barsArr = obj.optJSONArray("bars") ?: JSONArray()
            val labelsArr = obj.optJSONArray("barLabels") ?: JSONArray()
            WidgetStatsSnapshot(
                totalPlays = obj.optInt("totalPlays", 0),
                uniqueSongs = obj.optInt("uniqueSongs", 0),
                minutes = obj.optInt("minutes", 0),
                peakLabel = obj.optString("peakLabel", ""),
                sparklineValues = List(sparkArr.length()) { sparkArr.optDouble(it, 0.0).toFloat() },
                barValues = List(barsArr.length()) { barsArr.optDouble(it, 0.0).toFloat() },
                barLabels = List(labelsArr.length()) { labelsArr.optString(it, "") }
            )
        }.getOrDefault(WidgetStatsSnapshot())
    }

    fun saveLibrarySnapshot(
        context: Context,
        totalTracks: Int,
        likedCount: Int,
        offlineCount: Int,
        featuredTracks: List<Track>
    ) {
        val arr = JSONArray()
        featuredTracks.take(4).forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("durationSec", t.durationSec)
                    put("posterUrl", t.posterUrl.orEmpty())
                    put("localPosterPath", t.localPosterPath.orEmpty())
                }
            )
        }
        val obj = JSONObject().apply {
            put("totalTracks", totalTracks)
            put("likedCount", likedCount)
            put("offlineCount", offlineCount)
            put("tracks", arr)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIB_JSON, obj.toString())
            .apply()
    }

    fun loadLibrarySnapshot(context: Context): WidgetLibrarySnapshot {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIB_JSON, null) ?: return WidgetLibrarySnapshot()
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("tracks") ?: JSONArray()
            val tracks = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        WidgetTrackSummary(
                            id = item.optInt("id", -1),
                            title = item.optString("title", "Untitled"),
                            artist = item.optString("artist", "Unknown Artist"),
                            durationSec = item.optDouble("durationSec", 0.0),
                            posterUrl = item.optString("posterUrl").takeIf { it.isNotBlank() },
                            localPosterPath = item.optString("localPosterPath").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            WidgetLibrarySnapshot(
                totalTracks = obj.optInt("totalTracks", 0),
                likedCount = obj.optInt("likedCount", 0),
                offlineCount = obj.optInt("offlineCount", 0),
                featuredTracksFromJson(tracks)
            )
        }.getOrDefault(WidgetLibrarySnapshot())
    }

    private fun featuredTracksFromJson(list: List<WidgetTrackSummary>) = list.filter { it.id > 0 }
}
