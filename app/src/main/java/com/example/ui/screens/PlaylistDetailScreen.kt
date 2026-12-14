package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    SwipeBackAnywhereContainer(onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBg)
        ) {
            // Collapsing top bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvasBg)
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
                    HorizontalDivider(color = colors.borderHighlight)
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
                    top = 12.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    // Header Card (Spotify Style Layout)
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val posters = state.tracks.mapNotNull { it.artworkModel }.distinct().take(4)
                            CollageArtwork(
                                posters = posters,
                                imageLoader = imageLoader,
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .aspectRatio(1f)
                                    .shadow(12.dp, RoundedCornerShape(20.dp)),
                                cornerRadius = 20.dp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = state.title.uppercase(Locale.US),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 26.sp
                                ),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentCrimson),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = state.title.take(1).uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = state.subtitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))

                            // Action Buttons Row (Play, Shuffle, Download)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onDownloadAll(state.tracks) },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(colors.cardElevated, CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Download All",
                                            tint = colors.accentGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPlayAll(true) },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(colors.cardElevated, CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = "Shuffle",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onPlayAll(false) },
                                    enabled = state.tracks.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("playlist_play_all")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play All",
                                        modifier = Modifier.size(32.dp)
                                    )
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
