package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import coil.ImageLoader
import com.example.R
import com.example.domain.model.DownloadProgress
import com.example.domain.model.Track
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.CollageArtwork
import com.example.ui.components.editorialParallax
import com.example.ui.components.StatsCardSkeleton
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.TrackRowSkeleton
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
    onRenamePlaylist: (Int, String) -> Unit = { _, _ -> },
    onMoveTrack: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onRemoveTrack: (Int, Int) -> Unit = { _, _ -> },
    onOpenAddSongs: () -> Unit = {},
    onAddTrackToPlaylist: (Int, Int) -> Unit = { _, _ -> },
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreOptions: (Track) -> Unit,
    isPinned: Boolean = false,
    onTogglePin: ((Int) -> Unit)? = null,
    onPlayNextTrack: ((Track) -> Unit)? = null,
    onAddToQueueTrack: ((Track) -> Unit)? = null
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val canEdit = !state.isSmartMix && state.playlistId != null
    var isEditing by rememberSaveable(state.playlistId) { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(state.title) { mutableStateOf(state.title) }
    var showAddSongsDialog by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }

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
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .graphicsLayer { alpha = collapseFraction }
                    )

                    if (canEdit && state.playlistId != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onTogglePin != null) {
                                IconButton(
                                    onClick = { onTogglePin(state.playlistId) },
                                    modifier = Modifier
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("playlist_pin_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = stringResource(
                                            if (isPinned) R.string.unpin_playlist_cd else R.string.pin_playlist_cd
                                        ),
                                        tint = if (isPinned) colors.accentCrimson else colors.textPrimary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isEditing = !isEditing },
                                modifier = Modifier
                                    .defaultMinSize(48.dp, 48.dp)
                                    .testTag("playlist_edit_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                                    contentDescription = if (isEditing) "Done editing" else "Edit playlist",
                                    tint = if (isEditing) colors.accentGreen else colors.textPrimary
                                )
                            }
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
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }
                if (collapseFraction > 0.05f) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.borderHighlight.copy(alpha = 0.55f)
                    )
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
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (state.isLoading) {
                    item(key = "pl_detail_loading") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatsCardSkeleton()
                            repeat(5) { i -> TrackRowSkeleton(index = i) }
                        }
                    }
                } else {
                    item(key = "pl_detail_header") {
                        AnimatedEntranceItem(index = 0) {
                            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val posters = state.tracks.mapNotNull { it.artworkModel }.distinct().take(4)
                                    CollageArtwork(
                                        posters = posters,
                                        imageLoader = imageLoader,
                                        modifier = Modifier
                                            .fillMaxWidth(0.56f)
                                            .aspectRatio(1f)
                                            .editorialParallax(listState, factor = 0.20f)
                                            .shadow(8.dp, RoundedCornerShape(12.dp)),
                                        cornerRadius = 12.dp
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = state.title,
                                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (canEdit && isEditing) {
                                            IconButton(
                                                onClick = {
                                                    renameText = state.title
                                                    showRenameDialog = true
                                                },
                                                modifier = Modifier
                                                    .defaultMinSize(48.dp, 48.dp)
                                                    .testTag("playlist_rename_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Rename playlist",
                                                    tint = colors.accentCopperBright,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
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
                                            text = if (isEditing) "Editing order · ${state.subtitle}" else state.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isEditing) colors.accentCopperBright else colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { onPlayAll(false) },
                                            enabled = state.tracks.isNotEmpty(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.accentCrimson,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("playlist_play_all")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Play All",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }
                                        Button(
                                            onClick = { onPlayAll(true) },
                                            enabled = state.tracks.isNotEmpty(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.accentCopper,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("playlist_shuffle_all")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Shuffle",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDownloadAll(state.tracks) },
                                            enabled = state.tracks.isNotEmpty(),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.backgroundDeep)
                                                .testTag("playlist_download_all")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = "Download All",
                                                tint = colors.accentGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (canEdit) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    onOpenAddSongs()
                                                    pickerQuery = ""
                                                    showAddSongsDialog = true
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.cardElevated,
                                                    contentColor = colors.textPrimary
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("playlist_add_songs_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = null,
                                                    tint = colors.accentGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Add Songs",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1
                                                )
                                            }
                                            Button(
                                                onClick = { isEditing = !isEditing },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isEditing) colors.accentGreen else colors.cardElevated,
                                                    contentColor = if (isEditing) Color.White else colors.textPrimary
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("playlist_reorder_mode_btn")
                                            ) {
                                                Icon(
                                                    imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (isEditing) "Done" else "Reorder & Edit",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isEditing && canEdit && state.playlistId != null) {
                        val pid = state.playlistId
                        itemsIndexed(state.tracks, key = { _, t -> "edit_${t.id}" }, contentType = { _, _ -> "playlist_edit_row" }) { idx, track ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.cardSurface,
                                border = BorderStroke(0.5.dp, colors.borderHighlight.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackArtwork(
                                        model = track.artworkModel,
                                        imageLoader = imageLoader,
                                        contentDescription = track.title,
                                        modifier = Modifier.size(44.dp),
                                        cornerRadius = 6.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveTrack(pid, idx, idx - 1) },
                                        enabled = idx > 0,
                                        modifier = Modifier
                                            .defaultMinSize(48.dp, 48.dp)
                                            .testTag("playlist_move_up_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Move up",
                                            tint = if (idx > 0) colors.textPrimary else colors.textDim,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveTrack(pid, idx, idx + 1) },
                                        enabled = idx < state.tracks.lastIndex,
                                        modifier = Modifier
                                            .defaultMinSize(48.dp, 48.dp)
                                            .testTag("playlist_move_down_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Move down",
                                            tint = if (idx < state.tracks.lastIndex) colors.textPrimary else colors.textDim,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveTrack(pid, track.id) },
                                        modifier = Modifier
                                            .defaultMinSize(48.dp, 48.dp)
                                            .testTag("playlist_remove_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RemoveCircleOutline,
                                            contentDescription = "Remove from playlist",
                                            tint = colors.accentCrimson,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(state.tracks, key = { _, t -> t.id }, contentType = { _, _ -> "playlist_track_row" }) { idx, track ->
                            Box(modifier = Modifier.animateItem()) {
                                TrackRowItem(
                                    index = idx,
                                    track = track,
                                    isPlayingCurrent = track.id == currentTrackId,
                                    isFavorite = track.id in favoriteIds,
                                    downloadProgress = downloads[track.id],
                                    imageLoader = imageLoader,
                                    onClick = { onPlayTrack(track, state.tracks) },
                                    onMoreClick = { onMoreOptions(track) },
                                    onSwipePlayNext = onPlayNextTrack?.let { cb -> { cb(track) } },
                                    onSwipeAddToQueue = onAddToQueueTrack?.let { cb -> { cb(track) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog && state.playlistId != null) {
        val pid = state.playlistId
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.panelSurface,
            title = { Text("Rename Playlist", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(64) },
                    singleLine = true,
                    placeholder = { Text("Playlist name", color = colors.textMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentCrimson,
                        unfocusedBorderColor = colors.borderHighlight,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accentCrimson
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_rename_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenamePlaylist(pid, renameText)
                        showRenameDialog = false
                    },
                    enabled = renameText.trim().isNotBlank()
                ) {
                    Text("Save", color = colors.accentCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.cancel_btn), color = colors.textMuted)
                }
            }
        )
    }

    if (showAddSongsDialog && state.playlistId != null) {
        val pid = state.playlistId
        val existingIds = remember(state.tracks) { state.tracks.map { it.id }.toSet() }
        val filteredCandidates = remember(state.pickerTracks, pickerQuery, existingIds) {
            state.pickerTracks.filter { tr ->
                tr.id !in existingIds && (
                    pickerQuery.isBlank() ||
                        tr.title.contains(pickerQuery, ignoreCase = true) ||
                        tr.artist.contains(pickerQuery, ignoreCase = true) ||
                        tr.album.contains(pickerQuery, ignoreCase = true)
                    )
            }
        }
        AlertDialog(
            onDismissRequest = { showAddSongsDialog = false },
            containerColor = colors.panelSurface,
            title = { Text("Add Songs", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.textMuted
                            )
                        },
                        placeholder = { Text("Search songs...", color = colors.textMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentCrimson,
                            unfocusedBorderColor = colors.borderHighlight,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accentCrimson
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("playlist_add_songs_search")
                    )
                    if (filteredCandidates.isEmpty()) {
                        Text(
                            text = if (state.pickerTracks.isEmpty()) "Loading songs…" else "No matching songs left to add.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredCandidates, key = { "pick_${it.id}" }) { cand ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.cardSurface)
                                        .clickable { onAddTrackToPlaylist(pid, cand.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackArtwork(
                                        model = cand.artworkModel,
                                        imageLoader = imageLoader,
                                        contentDescription = cand.title,
                                        modifier = Modifier.size(40.dp),
                                        cornerRadius = 8.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cand.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = cand.artist,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (cand.isOfflineCached) {
                                                TerminalBadge(text = "OFFLINE", accent = colors.accentGreen)
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add ${cand.title}",
                                        tint = colors.accentGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddSongsDialog = false }) {
                    Text("Done", color = colors.accentCrimson)
                }
            }
        )
    }
}
