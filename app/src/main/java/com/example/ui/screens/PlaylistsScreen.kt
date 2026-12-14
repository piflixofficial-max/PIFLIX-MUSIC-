package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollageArtwork
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.TerminalBadge
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.PlaylistsUiState
import java.util.Locale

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
    onOpenUserPlaylist: (UserPlaylist) -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = "./playlists",
            badgeText = "${state.userPlaylists.size} SAVED",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    CollapsingLargeEditorialTitle(
                        title = "./playlists",
                        trailingBadge = "${state.userPlaylists.size} SAVED",
                        listState = listState
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentCrimson,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("playlists_new_btn")
                        ) {
                            Text(stringResource(R.string.new_playlist_btn), style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { showImportDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.cardElevated,
                                contentColor = colors.textPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("playlists_import_btn")
                        ) {
                            Text(stringResource(R.string.import_url_btn), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

        // Import job status card
        state.importStatus?.let { job ->
            if (job.running || !job.error.isNullOrBlank()) {
                item {
                    ClayPanel(modifier = Modifier.fillMaxWidth(), accentLeftBar = true) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (job.running) "IMPORTING ON SERVER" else "IMPORT STATUS",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentCopperBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = job.error ?: job.message ?: "Working...",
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

        if (state.isLoading && state.smartMixes.isEmpty() && state.userPlaylists.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accentCrimson)
                }
            }
        }

        if (state.smartMixes.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.smart_mixes_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentCopperBright
                )
            }
            items(state.smartMixes.chunked(2), key = { row -> "sm_${row.joinToString("_") { it.slug }}" }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { mix ->
                        ClayPanel(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("smart_mix_card_${mix.slug}")
                                .clickable { onOpenSmartMix(mix) },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
                                Box {
                                    CollageArtwork(
                                        posters = mix.posterUrls,
                                        imageLoader = imageLoader,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                        cornerRadius = 12.dp
                                    )
                                    TerminalBadge(
                                        text = "SMART MIX",
                                        accent = colors.accentCopperBright,
                                        filled = true,
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = mix.name.uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mix.count} ITEMS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Text(
                text = "STORED_PLAYLISTS (${state.userPlaylists.size})",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
        }

        items(state.userPlaylists.chunked(2), key = { row -> "pl_${row.joinToString("_") { it.id.toString() }}" }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { pl ->
                    ClayPanel(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("user_playlist_card_${pl.id}")
                            .clickable { onOpenUserPlaylist(pl) },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            CollageArtwork(
                                posters = pl.posterUrls,
                                imageLoader = imageLoader,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = pl.name.uppercase(Locale.US),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pl.count} ITEMS",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentCrimson
                            )
                        }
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
                    placeholder = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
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
                    modifier = Modifier.testTag("create_playlist_confirm")
                ) {
                    Text(stringResource(R.string.create_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.cancel_btn))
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
                    placeholder = { Text(stringResource(R.string.import_url_hint)) },
                    singleLine = true,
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
                    modifier = Modifier.testTag("import_url_confirm")
                ) {
                    Text(stringResource(R.string.import_start_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.cancel_btn))
                }
            }
        )
    }
}
