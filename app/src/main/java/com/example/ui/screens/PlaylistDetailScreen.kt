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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.R
import com.example.domain.model.DownloadProgress
import com.example.domain.model.Track
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollageArtwork
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackRowItem
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.PlaylistDetailUiState
import java.util.Locale

@Composable
fun PlaylistDetailScreen(
    state: PlaylistDetailUiState,
    currentTrackId: Int?,
    favoriteIds: Set<Int>,
    downloads: Map<Int, DownloadProgress>,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onDownloadAll: (List<Track>) -> Unit,
    onDeletePlaylist: (Int) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreOptions: (Track) -> Unit
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val collapseFraction by remember(listState) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / 130f).coerceIn(0f, 1f)
            }
        }
    }

    // Pattern #10: Swipe right from anywhere on the screen to go back smoothly
    SwipeBackAnywhereContainer(onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBg)
        ) {
            // Pattern #9: Collapsing title bar for detail screen
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvasBg.copy(alpha = 0.95f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("playlist_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = colors.textPrimary
                        )
                    }

                    Text(
                        text = state.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .graphicsLayer { alpha = collapseFraction }
                    )

                    if (!state.isSmartMix && state.playlistId != null) {
                        IconButton(
                            onClick = { onDeletePlaylist(state.playlistId) },
                            modifier = Modifier
                                .defaultMinSize(48.dp, 48.dp)
                                .testTag("playlist_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.delete_playlist_btn),
                                tint = colors.accentCrimson
                            )
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }
                if (collapseFraction > 0.05f) {
                    HorizontalDivider(color = colors.borderHighlight.copy(alpha = collapseFraction))
                }
            }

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
                if (state.isLoading) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.accentCrimson)
                        }
                    }
                } else {
                    item {
                        ClayPanel(modifier = Modifier.fillMaxWidth(), accentLeftBar = true) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val posters = state.tracks.mapNotNull { it.artworkModel }.distinct().take(4)
                                    CollageArtwork(
                                        posters = posters,
                                        imageLoader = imageLoader,
                                        modifier = Modifier.size(92.dp),
                                        cornerRadius = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        TerminalBadge(
                                            text = if (state.isSmartMix) "SMART_PLAYLIST" else "STORED_PLAYLIST",
                                            accent = if (state.isSmartMix) colors.accentCopperBright else colors.accentCrimson
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = state.title.uppercase(Locale.US),
                                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = colors.textPrimary,
                                            modifier = Modifier.graphicsLayer {
                                                alpha = 1f - collapseFraction * 0.6f
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = state.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { onPlayAll(false) },
                                        enabled = state.tracks.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentCrimson,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("playlist_play_all")
                                    ) {
                                        Text(stringResource(R.string.play_all_btn), style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = { onPlayAll(true) },
                                        enabled = state.tracks.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.cardElevated,
                                            contentColor = colors.textPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("playlist_shuffle_all")
                                    ) {
                                        Text(stringResource(R.string.shuffle_play_btn), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { onDownloadAll(state.tracks) },
                                    enabled = state.tracks.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentGreen.copy(alpha = 0.2f),
                                        contentColor = colors.accentGreen
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("playlist_download_all")
                                ) {
                                    Text(stringResource(R.string.download_all_btn), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    itemsIndexed(state.tracks, key = { _, t -> t.id }) { idx, track ->
                        TrackRowItem(
                            index = idx,
                            track = track,
                            isPlayingCurrent = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            downloadProgress = downloads[track.id],
                            imageLoader = imageLoader,
                            onClick = { onPlayTrack(track, state.tracks) },
                            onMoreClick = { onMoreOptions(track) }
                        )
                    }
                }
            }
        }
    }
}
