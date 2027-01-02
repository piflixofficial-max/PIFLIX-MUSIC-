package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import com.example.R
import com.example.player.PlaybackProgress
import com.example.player.PlayerUiState
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.theme.WidgetAmber
import com.example.ui.theme.WidgetBlue
import com.example.ui.theme.WidgetGreen
import com.example.ui.theme.WidgetInkDark
import com.example.ui.theme.WidgetInkLight
import com.example.ui.theme.WidgetInkMuted
import com.example.ui.theme.WidgetObsidianBg
import com.example.ui.theme.WidgetObsidianChip
import com.example.ui.theme.WidgetObsidianStroke
import com.example.ui.theme.WidgetRed
import com.example.ui.viewmodel.LibraryUiState
import com.example.ui.viewmodel.StatsUiState
import com.example.widget.PiFlixAudioStatusWidgetProvider
import com.example.widget.PiFlixDialWidgetProvider
import com.example.widget.PiFlixFavoritesWidgetProvider
import com.example.widget.PiFlixHeroCardWidgetProvider
import com.example.widget.PiFlixMixesWidgetProvider
import com.example.widget.PiFlixMusicWidgetProvider
import com.example.widget.PiFlixPreferencesWidgetProvider
import com.example.widget.PiFlixQueuePillWidgetProvider
import com.example.widget.PiFlixStatsWidgetProvider
import com.example.widget.PiFlixVerticalNavWidgetProvider
import com.example.widget.PiFlixWaveformWidgetProvider
import com.example.widget.WidgetCanvasRenderer
import kotlin.math.roundToInt

@Composable
fun WidgetsGalleryScreen(
    playerState: PlayerUiState,
    progressState: PlaybackProgress,
    libraryState: LibraryUiState,
    statsState: StatsUiState,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onScrollCondenseChange: (Boolean) -> Unit,
    onPinResultMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val track = playerState.currentTrack
    val durationMs = progressState.durationMs.takeIf { it > 0L }
        ?: ((track?.durationSec ?: 0.0) * 1000.0).toLong()
    val positionMs = progressState.positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (fraction * 100f).roundToInt()

    val volumeFraction = remember(playerState.currentTrack?.id, playerState.isPlaying) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val max = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = am?.getStreamVolume(AudioManager.STREAM_MUSIC)?.coerceIn(0, max) ?: 0
        cur.toFloat() / max.toFloat()
    }
    val volumePct = (volumeFraction * 100f).roundToInt()

    val prefs = playerState.preferences
    val dialBmp = remember(percent) { WidgetCanvasRenderer.drawDialDots(fraction).asImageBitmap() }
    val amberScrubberBmp = remember(percent) { WidgetCanvasRenderer.drawAmberScrubber(fraction).asImageBitmap() }
    val eqBmp = remember(prefs.eqBassDb, prefs.eqMidDb, prefs.eqTrebleDb, prefs.normalizeVolume, prefs.automixEnabled) {
        WidgetCanvasRenderer.drawEqualizerRails(
            prefs.eqBassDb, prefs.eqMidDb, prefs.eqTrebleDb,
            prefs.normalizeVolume, prefs.automixEnabled
        ).asImageBitmap()
    }
    val compactWaveBmp = remember(playerState.isPlaying) {
        WidgetCanvasRenderer.drawCompactWaveform(playerState.isPlaying).asImageBitmap()
    }
    val blueWaveBmp = remember(percent) {
        WidgetCanvasRenderer.drawBlueWaveform(fraction).asImageBitmap()
    }
    val statsValues = remember(statsState.stats) {
        statsState.stats?.songs?.take(8)?.map { it.plays.toFloat() }.orEmpty()
    }
    val peakLabel = remember(statsState.stats) {
        val p = statsState.stats?.songs?.maxOfOrNull { it.plays } ?: 0
        if (p > 0) "${p}p" else ""
    }
    val sparkBmp = remember(statsValues, peakLabel) {
        WidgetCanvasRenderer.drawStatsSparkline(statsValues, peakLabel).asImageBitmap()
    }
    val barValues = remember(statsState.stats) {
        statsState.stats?.artists?.take(4)?.map { it.plays.toFloat() }.orEmpty()
    }
    val favBarsBmp = remember(barValues) {
        WidgetCanvasRenderer.drawFavoritesBars(barValues).asImageBitmap()
    }
    val leftArcBmp = remember(volumePct) {
        WidgetCanvasRenderer.drawArcGauge(volumeFraction, isLeft = true).asImageBitmap()
    }
    val rightArcFraction = when {
        durationMs > 0L -> fraction
        libraryState.tracks.isNotEmpty() -> (libraryState.offlineIds.size.toFloat() / libraryState.tracks.size.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val rightArcBmp = remember(rightArcFraction) {
        WidgetCanvasRenderer.drawArcGauge(rightArcFraction, isLeft = false).asImageBitmap()
    }

    val featuredTracks = remember(libraryState.tracks, libraryState.favoriteIds, libraryState.offlineTracks) {
        val liked = libraryState.tracks.filter { it.id in libraryState.favoriteIds }
        (liked + libraryState.offlineTracks + libraryState.tracks).distinctBy { it.id }.take(2)
    }

    fun pin(providerClass: Class<*>, label: String) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, providerClass)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val requested = manager.requestPinAppWidget(provider, null, null)
            onPinResultMessage(
                if (requested) "Pin prompt opened for $label"
                else "Long-press your home screen to add $label"
            )
        } else {
            onPinResultMessage("Long-press your home screen → Widgets → Pflix Music to add $label")
        }
    }

    SwipeBackAnywhereContainer(onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBg)
        ) {
            CollapsingTopChrome(
                compactTitle = stringResource(R.string.settings_widgets_title),
                badgeText = "11",
                listState = listState,
                onOpenDrawer = onOpenDrawer,
                onBack = onBack
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "widgets_header") {
                    CollapsingLargeEditorialTitle(
                        title = stringResource(R.string.settings_widgets_title),
                        eyebrow = stringResource(R.string.settings_widgets_sub),
                        listState = listState
                    )
                }

                // 0. Hero Player Card (4x4 light card matching reference)
                item(key = "w_hero_card") {
                    WidgetPreviewCard(
                        title = "Hero Player Card",
                        sizeTag = "4×4",
                        testTag = "pin_widget_hero",
                        onAdd = { pin(PiFlixHeroCardWidgetProvider::class.java, "Hero Player Card") }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(Color.White)
                                .border(1.dp, WidgetObsidianStroke.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .background(WidgetObsidianBg)
                            ) {
                                if (track?.artworkModel != null) {
                                    AsyncImage(
                                        model = track.artworkModel,
                                        imageLoader = imageLoader,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = WidgetInkMuted,
                                        modifier = Modifier.size(48.dp).align(Alignment.Center)
                                    )
                                }
                                Icon(
                                    imageVector = if (playerState.isCurrentFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = stringResource(R.string.favorite_cd),
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track?.title ?: "Nothing playing",
                                            color = WidgetInkDark,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track?.artist ?: "Tap to open Pflix Music",
                                            color = WidgetInkMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.Default.Headphones,
                                        contentDescription = null,
                                        tint = WidgetInkDark,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(WidgetCanvasRenderer.formatMmSs(positionMs), color = WidgetInkMuted, fontSize = 10.sp)
                                    Text(WidgetCanvasRenderer.formatMmSs(durationMs), color = WidgetInkMuted, fontSize = 10.sp)
                                }
                                Image(
                                    bitmap = amberScrubberBmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxWidth().height(18.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = null, tint = WidgetInkDark.copy(alpha = if (prefs.shuffleEnabled) 1f else 0.45f), modifier = Modifier.size(20.dp))
                                    Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(24.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(WidgetInkDark)
                                    ) {
                                        Icon(
                                            if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Icon(Icons.Default.SkipNext, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(24.dp))
                                    Icon(Icons.Default.Repeat, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // 1. Transport Pill Bar (4x1)
                item(key = "w_transport") {
                    WidgetPreviewCard(
                        title = "Transport Pill Bar",
                        sizeTag = "4×1",
                        testTag = "pin_widget_transport",
                        onAdd = { pin(PiFlixMusicWidgetProvider::class.java, "Transport Pill Bar") }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(50))
                                .background(WidgetObsidianBg)
                                .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(WidgetObsidianChip)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(18.dp))
                            }
                            Icon(Icons.Default.Replay, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(18.dp))
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, tint = WidgetInkDark.copy(alpha = if (prefs.shuffleEnabled) 1f else 0.45f), modifier = Modifier.size(17.dp))
                                Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(19.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(32.dp).clip(CircleShape).background(WidgetInkDark)
                                ) {
                                    Icon(
                                        if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)
                                    )
                                }
                                Icon(Icons.Default.SkipNext, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(19.dp))
                                Icon(Icons.Default.Repeat, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(17.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(WidgetObsidianChip)
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // 2. Vertical Nav Pill (1x3) + Quick Pick (2x2) side-by-side
                item(key = "w_rail_mixes") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WidgetPreviewCard(
                            title = "Quick Rail",
                            sizeTag = "1×3",
                            testTag = "pin_widget_rail",
                            modifier = Modifier.weight(0.40f),
                            onAdd = { pin(PiFlixVerticalNavWidgetProvider::class.java, "Quick Rail") }
                        ) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(WidgetObsidianBg)
                                        .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(50))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(WidgetObsidianChip)) {
                                        Icon(Icons.Default.Home, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(20.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(WidgetObsidianChip)) {
                                        Icon(Icons.Default.FastForward, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(20.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White)) {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }

                        WidgetPreviewCard(
                            title = "Quick Pick",
                            sizeTag = "2×2",
                            testTag = "pin_widget_mixes",
                            modifier = Modifier.weight(0.60f),
                            onAdd = { pin(PiFlixMixesWidgetProvider::class.java, "Quick Pick") }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(166.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(WidgetObsidianBg)
                                    .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(24.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(WidgetObsidianChip)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(13.dp))
                                    Text("Library", color = WidgetInkLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                MixRowItem(Icons.Default.MusicNote, WidgetGreen, "All Songs")
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, tint = WidgetRed, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Liked", color = WidgetInkLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    if (libraryState.favoriteIds.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(50)).background(WidgetAmber).padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(libraryState.favoriteIds.size.toString(), color = WidgetInkDark, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                MixRowItem(Icons.Default.DownloadDone, WidgetBlue, "Offline")
                                MixRowItem(Icons.Default.Shuffle, WidgetAmber, "Shuffle Mix")
                            }
                        }
                    }
                }

                // 3. Playback Dial Card (3x3)
                item(key = "w_dial") {
                    WidgetPreviewCard(
                        title = "Playback Dial",
                        sizeTag = "3×3",
                        testTag = "pin_widget_dial",
                        onAdd = { pin(PiFlixDialWidgetProvider::class.java, "Playback Dial") }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(WidgetObsidianBg)
                                .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(26.dp))
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("$percent%", color = WidgetInkLight, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Image(
                                bitmap = dialBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(76.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            if (track?.artworkModel != null) {
                                AsyncImage(
                                    model = track.artworkModel,
                                    imageLoader = imageLoader,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)).background(WidgetObsidianChip)
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = WidgetInkMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(track?.title ?: "Nothing playing", color = WidgetInkLight, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track?.artist ?: "Tap to open Pflix Music", color = WidgetInkMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = Color.White,
                                trackColor = WidgetObsidianStroke,
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50))
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(WidgetCanvasRenderer.formatMmSs(positionMs), color = WidgetInkMuted, fontSize = 10.sp)
                                Text(WidgetCanvasRenderer.formatMmSs(durationMs), color = WidgetInkMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // 4. Compact Queue Pill (3x1) & Blue Waveform Pill (4x1)
                item(key = "w_pills") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        WidgetPreviewCard(
                            title = "Queue Waveform Pill",
                            sizeTag = "3×1",
                            testTag = "pin_widget_queue_pill",
                            onAdd = { pin(PiFlixQueuePillWidgetProvider::class.java, "Queue Pill") }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(WidgetObsidianBg)
                                    .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                                    repeat(3) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(if (idx == 0) WidgetObsidianChip else WidgetObsidianStroke)
                                                .border(2.dp, WidgetObsidianBg, CircleShape)
                                        )
                                    }
                                }
                                Image(
                                    bitmap = compactWaveBmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.weight(1f).height(26.dp)
                                )
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White)) {
                                    Icon(
                                        if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        WidgetPreviewCard(
                            title = "Blue Waveform Bar",
                            sizeTag = "4×1",
                            testTag = "pin_widget_wave",
                            onAdd = { pin(PiFlixWaveformWidgetProvider::class.java, "Waveform Bar") }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(WidgetObsidianBg)
                                    .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(50))
                                    .padding(start = 14.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    bitmap = blueWaveBmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.weight(1f).height(30.dp)
                                )
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(WidgetObsidianChip).padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(WidgetCanvasRenderer.formatMmSs(if (durationMs > 0L) durationMs else positionMs), color = WidgetInkLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(CircleShape).background(WidgetBlue)) {
                                    Icon(
                                        if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Preferences EQ Card (3x3)
                item(key = "w_prefs") {
                    WidgetPreviewCard(
                        title = "Equalizer & Search",
                        sizeTag = "3×3",
                        testTag = "pin_widget_prefs",
                        onAdd = { pin(PiFlixPreferencesWidgetProvider::class.java, "Equalizer & Search") }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(WidgetObsidianBg)
                                .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(26.dp))
                                .padding(14.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Preferences", color = WidgetInkLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Icon(Icons.Default.MoreVert, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Image(
                                bitmap = eqBmp,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxWidth().height(92.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("What kind of music are you looking for?", color = WidgetInkMuted, fontSize = 14.sp, lineHeight = 19.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(WidgetObsidianChip).padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text("Library ▾", color = WidgetInkLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp).clip(CircleShape).background(WidgetObsidianChip)) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 6. Pflix Audio Dual Arc Gauges (4x2)
                item(key = "w_audio") {
                    WidgetPreviewCard(
                        title = "Pflix Audio",
                        sizeTag = "4×2",
                        testTag = "pin_widget_audio",
                        onAdd = { pin(PiFlixAudioStatusWidgetProvider::class.java, "Pflix Audio") }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(WidgetObsidianBg)
                                .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(26.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Pflix Audio", color = WidgetInkLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (playerState.isPlaying) "Playing" else if (libraryState.offlineIds.isNotEmpty()) "${libraryState.offlineIds.size} saved offline" else "Connected",
                                color = WidgetGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth().height(86.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Image(bitmap = leftArcBmp, contentDescription = null, modifier = Modifier.size(82.dp))
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(22.dp))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text("$volumePct%", color = WidgetInkLight, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text("volume", color = WidgetInkMuted, fontSize = 10.sp)
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Image(bitmap = rightArcBmp, contentDescription = null, modifier = Modifier.size(82.dp))
                                    Icon(Icons.Default.Headphones, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }

                // 7. Statistic (2x2) & Favorites (3x4)
                item(key = "w_stats_fav") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        WidgetPreviewCard(
                            title = "Listening Statistic",
                            sizeTag = "2×2",
                            testTag = "pin_widget_stats",
                            onAdd = { pin(PiFlixStatsWidgetProvider::class.java, "Statistics") }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(WidgetObsidianBg)
                                    .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(24.dp))
                                    .padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(13.dp))
                                    Text("Statistic", color = WidgetInkLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Image(bitmap = sparkBmp, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.weight(1f).fillMaxWidth())
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(26.dp).clip(CircleShape).background(Color.White)) {
                                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = WidgetInkDark, modifier = Modifier.size(15.dp))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = if ((statsState.stats?.totalPlays ?: 0) > 0) "● ${statsState.stats?.totalPlays} plays" else "No plays yet",
                                        color = WidgetAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        WidgetPreviewCard(
                            title = "Favorites & Top Tracks",
                            sizeTag = "3×4",
                            testTag = "pin_widget_favorites",
                            onAdd = { pin(PiFlixFavoritesWidgetProvider::class.java, "Favorites") }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(WidgetObsidianBg)
                                    .border(1.dp, WidgetObsidianStroke, RoundedCornerShape(26.dp))
                                    .padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = WidgetInkLight, modifier = Modifier.size(15.dp))
                                    Text("Favorites", color = WidgetInkLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(6.dp))
                                Image(bitmap = favBarsBmp, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxWidth().height(84.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("SAVED & LIKED", color = WidgetInkMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    (if (libraryState.favoriteIds.isNotEmpty()) libraryState.favoriteIds.size else libraryState.offlineIds.size).toString(),
                                    color = WidgetInkLight, fontSize = 20.sp, fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(8.dp))
                                featuredTracks.forEach { t ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(WidgetObsidianChip)
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (t.artworkModel != null) {
                                            AsyncImage(
                                                model = t.artworkModel,
                                                imageLoader = imageLoader,
                                                contentDescription = t.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(7.dp))
                                            )
                                        } else {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(WidgetObsidianStroke)
                                            ) {
                                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = WidgetInkMuted, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.title, color = WidgetInkLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(t.artist, color = WidgetInkMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MixRowItem(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = WidgetInkLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WidgetPreviewCard(
    title: String,
    sizeTag: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
    preview: @Composable () -> Unit
) {
    val colors = PiFlixTheme.colors
    Surface(
        color = colors.cardSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = sizeTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
                FilledTonalButton(
                    onClick = onAdd,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.accentCrimson.copy(alpha = 0.14f),
                        contentColor = colors.accentCrimson
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag(testTag)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            preview()
        }
    }
}
