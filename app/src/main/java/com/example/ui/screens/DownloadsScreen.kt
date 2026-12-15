package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.domain.model.Track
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
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreOptions: (Track) -> Unit
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val offlineTracks = libraryState.tracks.filter { it.isOfflineCached }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = "./downloads",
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
            item {
                CollapsingLargeEditorialTitle(
                    title = "./downloads",
                    trailingBadge = "${offlineTracks.size} SAVED",
                    listState = listState
                )
            }

            if (libraryState.isOfflineFallback) {
                item {
                    TerminalBadge(
                        text = "OFFLINE MODE: Server unreachable. Accessing downloaded songs.",
                        accent = colors.accentCrimson
                    )
                }
            }

            if (offlineTracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No offline downloaded songs yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                itemsIndexed(offlineTracks, key = { _, t -> "dl_${t.id}" }) { idx, track ->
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
