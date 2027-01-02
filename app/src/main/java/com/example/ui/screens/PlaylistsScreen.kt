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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.example.R
import com.example.domain.model.SmartMix
import com.example.domain.model.UserPlaylist
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.CarouselCardSkeleton
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollageArtwork
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.components.tactileClickable
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.PlaylistsUiState

@Composable
fun PlaylistsScreen(
    state: PlaylistsUiState,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    openCreateNonce: Int = 0,
    openImportNonce: Int = 0,
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onCreatePlaylist: (String) -> Unit,
    onImportUrl: (String) -> Unit,
    onOpenSmartMix: (SmartMix) -> Unit,
    onOpenUserPlaylist: (UserPlaylist) -> Unit,
    onTogglePinPlaylist: (Int) -> Unit = {}
) {
    val colors = PiFlixTheme.colors
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var importUrl by remember { mutableStateOf("") }

    LaunchedEffect(openCreateNonce) {
        if (openCreateNonce > 0) showCreateDialog = true
    }
    LaunchedEffect(openImportNonce) {
        if (openImportNonce > 0) showImportDialog = true
    }

    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val dialogFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.backgroundDeep,
        unfocusedContainerColor = colors.backgroundDeep,
        focusedBorderColor = colors.accentCrimson,
        unfocusedBorderColor = colors.borderHighlight,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accentCrimson
    )

    val orderedUserPlaylists = remember(state.userPlaylists, state.pinnedPlaylistIds) {
        state.userPlaylists.sortedByDescending { it.id in state.pinnedPlaylistIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.module_playlists),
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "pl_header") {
                AnimatedEntranceItem(index = 0) {
                    Column {
                        CollapsingLargeEditorialTitle(
                            title = stringResource(R.string.module_playlists),
                            eyebrow = "${state.userPlaylists.size} saved",
                            listState = listState
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentCrimson,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("playlists_new_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.new_playlist_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = { showImportDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.cardElevated,
                                    contentColor = colors.textPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("playlists_import_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.import_url_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Import job status panel
            state.importStatus?.let { job ->
                if (job.running || !job.error.isNullOrBlank()) {
                    item(key = "pl_import_status") {
                        AnimatedEntranceItem(index = 1) {
                            ClayPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = if (job.running) "Importing tracks" else "Import status",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textMuted
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = job.error ?: job.message ?: "Working…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                    if (job.running) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (job.total > 0) {
                                            LinearProgressIndicator(
                                                progress = { (job.done.toFloat() / job.total.toFloat()).coerceIn(0f, 1f) },
                                                color = colors.accentCrimson,
                                                trackColor = colors.backgroundDeep,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(
                                                color = colors.accentCrimson,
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
            }

            if (state.isLoading && state.smartMixes.isEmpty() && state.userPlaylists.isEmpty()) {
                items(2, key = { "pl_skel_row_$it" }) { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CarouselCardSkeleton(modifier = Modifier.weight(1f), index = rowIdx * 2)
                        CarouselCardSkeleton(modifier = Modifier.weight(1f), index = rowIdx * 2 + 1)
                    }
                }
            }

            if (state.smartMixes.isNotEmpty()) {
                item(key = "pl_smart_hdr") {
                    AnimatedEntranceItem(index = 1) {
                        Text(
                            text = stringResource(R.string.smart_mixes_section),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                    }
                }
                items(state.smartMixes.chunked(2), key = { row -> "sm_${row.joinToString("_") { it.slug }}" }, contentType = { "smart_mix_pair" }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { mix ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .testTag("smart_mix_card_${mix.slug}")
                                    .tactileClickable(pressedScale = 0.97f) { onOpenSmartMix(mix) }
                            ) {
                                CollageArtwork(
                                    posters = mix.posterUrls,
                                    imageLoader = imageLoader,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    cornerRadius = 10.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = mix.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mix.count} tracks · Smart",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item(key = "pl_user_hdr") {
                AnimatedEntranceItem(index = 3) {
                    Text(
                        text = stringResource(R.string.user_playlists_section),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            items(orderedUserPlaylists.chunked(2), key = { row -> "pl_${row.joinToString("_") { it.id.toString() }}" }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { pl ->
                        val isPinned = pl.id in state.pinnedPlaylistIds
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .testTag("user_playlist_card_${pl.id}")
                                .tactileClickable(pressedScale = 0.97f) { onOpenUserPlaylist(pl) }
                        ) {
                            Box {
                                CollageArtwork(
                                    posters = pl.posterUrls,
                                    imageLoader = imageLoader,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    cornerRadius = 10.dp
                                )
                                IconButton(
                                    onClick = { onTogglePinPlaylist(pl.id) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .defaultMinSize(48.dp, 48.dp)
                                        .testTag("playlists_pin_btn_${pl.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isPinned) colors.accentCrimson
                                                else Color.Black.copy(alpha = 0.55f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = stringResource(
                                                if (isPinned) R.string.unpin_playlist_cd else R.string.pin_playlist_cd
                                            ),
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isPinned) "${pl.count} tracks · Pinned" else "${pl.count} tracks",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = if (isPinned) colors.accentCrimson else colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.panelSurface,
            title = { Text(stringResource(R.string.create_playlist_title), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_hint), color = colors.textMuted) },
                    singleLine = true,
                    colors = dialogFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_playlist_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreatePlaylist(newName.trim())
                            newName = ""
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("create_playlist_confirm")
                ) {
                    Text(stringResource(R.string.create_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.cancel_btn), color = colors.textMuted)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = colors.panelSurface,
            title = { Text(stringResource(R.string.import_music_title), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = importUrl,
                    onValueChange = { importUrl = it },
                    placeholder = { Text(stringResource(R.string.import_url_hint), color = colors.textMuted) },
                    singleLine = true,
                    colors = dialogFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("import_url_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (importUrl.isNotBlank()) {
                            onImportUrl(importUrl.trim())
                            importUrl = ""
                            showImportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("import_url_confirm")
                ) {
                    Text(stringResource(R.string.import_start_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.cancel_btn), color = colors.textMuted)
                }
            }
        )
    }
}
