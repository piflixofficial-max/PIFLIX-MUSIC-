package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onPlayAll: (List<Track>, Boolean) -> Unit = { _, _ -> },
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreOptions: (Track) -> Unit
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val offlineTracks = libraryState.tracks.filter { it.isOfflineCached }
    val activeDownloads = libraryState.downloads.values.filter { !it.isCompleted && !it.isFailed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.module_downloads),
            badgeText = "${offlineTracks.size} SAVED",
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
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "dl_header") {
                AnimatedEntranceItem(index = 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CollapsingLargeEditorialTitle(
                            title = stringResource(R.string.module_downloads),
                            eyebrow = stringResource(R.string.module_downloads_sub).uppercase(),
                            trailingBadge = "${offlineTracks.size} SAVED",
                            badgeAccent = colors.accentGreen,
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
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("downloads_play_all_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Play Offline",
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
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("downloads_shuffle_btn")
                                ) {
                                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle Offline",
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
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DownloadDone,
                                    contentDescription = null,
                                    tint = colors.accentCopperBright,
                                    modifier = Modifier.size(44.dp)
                                )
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
                itemsIndexed(offlineTracks, key = { _, t -> "dl_${t.id}" }) { idx, track ->
                    AnimatedEntranceItem(
                        index = idx.coerceAtMost(6),
                        modifier = Modifier.animateItem()
                    ) {
                        TrackRowItem(
                            index = idx,
                            track = track,
                            isPlayingCurrent = track.id == currentTrackId,
                            isFavorite = track.id in libraryState.favoriteIds,
                            downloadProgress = libraryState.downloads[track.id],
                            imageLoader = imageLoader,
                            onClick = { onPlayTrack(track, offlineTracks) },
                            onMoreClick = { onMoreOptions(track) }
                        )
                    }
                }
            }
        }
    }
}
