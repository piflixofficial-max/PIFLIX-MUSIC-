package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.example.R
import com.example.domain.model.Track
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackRowItem
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.LibraryUiState

@Composable
fun DownloadsScreen(
    libraryState: LibraryUiState,
    currentTrackId: Int?,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    wifiOnlyDownloads: Boolean = false,
    smartPrecacheNext: Boolean = true,
    waitingForWifi: Boolean = false,
    onWifiOnlyChange: (Boolean) -> Unit = {},
    onSmartPrecacheChange: (Boolean) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onPlayAll: (List<Track>, Boolean) -> Unit = { _, _ -> },
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreOptions: (Track) -> Unit,
    onPlayNextTrack: ((Track) -> Unit)? = null,
    onAddToQueueTrack: ((Track) -> Unit)? = null
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val offlineTracks = libraryState.offlineTracks
    val activeDownloads = remember(libraryState.downloads) {
        libraryState.downloads.values.filter { !it.isCompleted && !it.isFailed }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.module_downloads),
            listState = listState,
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colors.canvasBg),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "dl_header") {
                AnimatedEntranceItem(index = 0) {
                    Column(
                        modifier = Modifier.padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CollapsingLargeEditorialTitle(
                            title = stringResource(R.string.module_downloads),
                            eyebrow = "${offlineTracks.size} saved for offline",
                            listState = listState
                        )
                        if (offlineTracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onPlayAll(offlineTracks, false) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentCrimson,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("downloads_play_all_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onPlayAll(offlineTracks, true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.cardElevated,
                                        contentColor = colors.textPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("downloads_shuffle_btn")
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "dl_smart_settings") {
                ClayPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Offline Settings",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Wi-Fi only downloads",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (waitingForWifi) "Paused · waiting for Wi-Fi connection"
                                    else "Pause queue when on metered mobile data",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = if (waitingForWifi) colors.accentCopperBright else colors.textMuted
                                )
                            }
                            Switch(
                                checked = wifiOnlyDownloads,
                                onCheckedChange = onWifiOnlyChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentCrimson,
                                    uncheckedThumbColor = colors.textMuted,
                                    uncheckedTrackColor = colors.backgroundDeep
                                ),
                                modifier = Modifier.testTag("downloads_wifi_only_switch")
                            )
                        }
                        HorizontalDivider(color = colors.borderHighlight.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Pre-cache next song",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Buffers the upcoming track automatically for instant starts",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = colors.textMuted
                                )
                            }
                            Switch(
                                checked = smartPrecacheNext,
                                onCheckedChange = onSmartPrecacheChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentGreen,
                                    uncheckedThumbColor = colors.textMuted,
                                    uncheckedTrackColor = colors.backgroundDeep
                                ),
                                modifier = Modifier.testTag("downloads_precache_switch")
                            )
                        }
                    }
                }
            }

            if (activeDownloads.isNotEmpty()) {
                item(key = "dl_active_queue") {
                    AnimatedEntranceItem(index = 1) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            accentLeftBar = true,
                            accentBarColor = colors.accentCopperBright
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SYNCING OFFLINE (${activeDownloads.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentCopperBright
                                )
                                activeDownloads.take(3).forEach { dl ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Track #${dl.trackId} · ${(dl.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                        LinearProgressIndicator(
                                            progress = { dl.progress.coerceIn(0f, 1f) },
                                            color = colors.accentGreen,
                                            trackColor = colors.backgroundDeep,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (libraryState.isOfflineFallback) {
                item(key = "dl_offline_banner") {
                    AnimatedEntranceItem(index = 1) {
                        TerminalBadge(
                            text = stringResource(R.string.offline_mode_banner),
                            accent = colors.accentCopperBright,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (offlineTracks.isEmpty()) {
                item(key = "dl_empty") {
                    AnimatedEntranceItem(index = 1) {
                        ClayPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                com.example.ui.components.AmbientBreathingBox {
                                    Icon(
                                        imageVector = Icons.Default.DownloadDone,
                                        contentDescription = null,
                                        tint = colors.accentCopperBright,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No offline tracks saved yet",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap the menu on any song or playlist to cache tracks for offline playback.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(offlineTracks, key = { _, t -> "dl_${t.id}" }, contentType = { _, _ -> "download_track_item" }) { idx, track ->
                    TrackRowItem(
                        index = idx,
                        track = track,
                        isPlayingCurrent = track.id == currentTrackId,
                        isFavorite = track.id in libraryState.favoriteIds,
                        downloadProgress = libraryState.downloads[track.id],
                        imageLoader = imageLoader,
                        onClick = { onPlayTrack(track, offlineTracks) },
                        onMoreClick = { onMoreOptions(track) },
                        onSwipePlayNext = onPlayNextTrack?.let { cb -> { cb(track) } },
                        onSwipeAddToQueue = onAddToQueueTrack?.let { cb -> { cb(track) } }
                    )
                }
            }
        }
    }
}
