package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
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
import com.example.data.local.RepeatModePref
import com.example.domain.model.Track
import com.example.player.ArtworkGlowColors
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import com.example.ui.components.ClayInsetBox
import com.example.ui.components.ClayPanel
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.LyricsUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    imageLoader: ImageLoader,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSkipPrevious: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onDownloadOffline: (Track) -> Unit = {},
    onStartVibe: (Track) -> Unit = {},
    onToggleAutomix: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return
    val colors = PiFlixTheme.colors
    var trayOpen by rememberSaveable { mutableStateOf(false) }

    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    ClayPanel(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("mini_player_bar")
            .clickable(onClick = onExpand),
        shape = RoundedCornerShape(22.dp),
        elevated = true
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                color = colors.accentCrimson,
                trackColor = colors.backgroundDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(
                    model = track.artworkModel,
                    imageLoader = imageLoader,
                    contentDescription = stringResource(R.string.expand_player_cd),
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCrimson,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("mini_player_fav_btn")
                ) {
                    Icon(
                        imageVector = if (playerState.isCurrentFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.favorite_cd),
                        tint = if (playerState.isCurrentFavorite) colors.accentCrimson else colors.textMuted
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("mini_player_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(if (playerState.isPlaying) R.string.pause_cd else R.string.play_cd),
                        tint = colors.accentCopperBright
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("mini_player_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.next_track_cd),
                        tint = colors.textPrimary
                    )
                }
                IconButton(
                    onClick = { trayOpen = !trayOpen },
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("mini_player_tray_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Quick controls",
                        tint = if (trayOpen) colors.accentCrimson else colors.textMuted
                    )
                }
            }

            // Expandable #am-ctrl-tray matching index.html
            AnimatedVisibility(visible = trayOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.backgroundDeep)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrayPillButton(
                        label = "SHF",
                        active = playerState.preferences.shuffleEnabled,
                        accent = colors.accentCrimson,
                        tag = "tray_shuffle_btn",
                        onClick = onToggleShuffle
                    )
                    TrayPillButton(
                        label = "|<<",
                        active = false,
                        accent = colors.textPrimary,
                        tag = "tray_prev_btn",
                        onClick = onSkipPrevious
                    )
                    TrayPillButton(
                        label = when (playerState.preferences.repeatMode) {
                            RepeatModePref.ONE -> "RPT:1"
                            RepeatModePref.ALL -> "RPT:ALL"
                            RepeatModePref.OFF -> "RPT"
                        },
                        active = playerState.preferences.repeatMode != RepeatModePref.OFF,
                        accent = colors.accentCrimson,
                        tag = "tray_repeat_btn",
                        onClick = onCycleRepeat
                    )
                    TrayPillButton(
                        label = "VIBE",
                        active = playerState.vibeMode,
                        accent = colors.accentCopperBright,
                        tag = "tray_vibe_btn",
                        onClick = { onStartVibe(track) }
                    )
                    TrayPillButton(
                        label = "MIX",
                        active = playerState.preferences.automixEnabled,
                        accent = colors.accentCrimson,
                        tag = "tray_mix_btn",
                        onClick = onToggleAutomix
                    )
                    TrayPillButton(
                        label = if (track.isOfflineCached) "SAVED" else "DL",
                        active = track.isOfflineCached,
                        accent = colors.accentGreen,
                        tag = "tray_dl_btn",
                        onClick = { onDownloadOffline(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TrayPillButton(
    label: String,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val colors = PiFlixTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) accent.copy(alpha = 0.2f) else colors.cardSurface,
        border = BorderStroke(1.dp, if (active) accent else colors.borderHighlight),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) accent else colors.textMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowPlayingOverlay(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    glowColors: ArtworkGlowColors,
    imageLoader: ImageLoader,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onStartVibe: (Track) -> Unit,
    onStartAutoMix: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onStartParty: (Track) -> Unit,
    onRefreshLyrics: () -> Unit,
    onAutoScrollPausedChange: (Boolean) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit,
    onAutomixEnabledChange: (Boolean) -> Unit,
    onAutomixSecondsChange: (Float) -> Unit,
    onSameAlbumGaplessChange: (Boolean) -> Unit,
    onNormalizeVolumeChange: (Boolean) -> Unit,
    onVibeEnabledChange: (Boolean) -> Unit = {},
    onEqChange: (Float, Float, Float) -> Unit,
    onSleepTimerSelect: (SleepTimerOption) -> Unit
) {
    BackHandler(onBack = onCollapse)

    val track = playerState.currentTrack ?: return
    val colors = PiFlixTheme.colors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }
    var saveQueueName by remember { mutableStateOf("") }

    val animDom by animateColorAsState(glowColors.dominant, tween(500), label = "glow_dom")
    val animAcc by animateColorAsState(glowColors.accent, tween(500), label = "glow_acc")

    SwipeBackAnywhereContainer(onBack = onCollapse) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        animDom.copy(alpha = if (colors.isDark) 0.78f else 0.28f),
                        colors.canvasBg,
                        colors.canvasBg
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            // Top bar matching #hud-lyrics header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("hud_collapse_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.collapse_player_cd),
                        tint = colors.textPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TerminalBadge(
                        text = if (playerState.isPlaying) "QUEUE_SCAN_ACTIVE" else stringResource(R.string.now_playing_tag),
                        accent = animAcc
                    )
                    if (playerState.vibeMode) {
                        TerminalBadge(text = stringResource(R.string.vibe_badge), accent = colors.accentCopperBright)
                    }
                    if (playerState.preferences.automixEnabled) {
                        TerminalBadge(
                            text = if (playerState.isCrossfading) "CROSSFADING" else stringResource(R.string.automix_badge),
                            accent = colors.accentCrimson,
                            filled = playerState.isCrossfading
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("hud_fav_btn")
                ) {
                    Icon(
                        imageVector = if (playerState.isCurrentFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.favorite_cd),
                        tint = if (playerState.isCurrentFavorite) colors.accentCrimson else colors.textPrimary
                    )
                }
            }

            // Tab Bar: DECK | LYRICS | QUEUE | AUDIO
            val tabs = listOf(
                stringResource(R.string.tab_hud_art),
                stringResource(R.string.tab_hud_lyrics),
                stringResource(R.string.tab_hud_queue),
                stringResource(R.string.tab_hud_audio)
            )
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = colors.accentCrimson
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) colors.accentCrimson else colors.textMuted
                            )
                        },
                        modifier = Modifier.testTag("hud_tab_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> DeckTabContent(
                    track = track,
                    playerState = playerState,
                    accentGlow = animAcc,
                    imageLoader = imageLoader,
                    onSeekTo = onSeekTo,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onStartVibe = { onStartVibe(track) },
                    onStartAutoMix = { onStartAutoMix(track) },
                    onDownloadOffline = { onDownloadOffline(track) },
                    onStartParty = { onStartParty(track) },
                    onJumpToNextTrack = {
                        playerState.plannedNextIndex?.let(onJumpToQueueIndex) ?: onSkipNext()
                    }
                )

                1 -> LyricsHudTab(
                    track = track,
                    playerState = playerState,
                    lyricsState = lyricsState,
                    accentGlow = animAcc,
                    onSeekToMs = onSeekTo,
                    onRefresh = onRefreshLyrics,
                    onAutoScrollPausedChange = onAutoScrollPausedChange
                )

                2 -> QueueTabContent(
                    playerState = playerState,
                    imageLoader = imageLoader,
                    onJumpTo = onJumpToQueueIndex,
                    onMoveItem = onMoveQueueItem,
                    onRemoveItem = onRemoveFromQueue,
                    onClearUpcoming = onClearUpcoming,
                    onOpenSaveDialog = { showSaveQueueDialog = true }
                )

                3 -> AudioAndSleepTab(
                    playerState = playerState,
                    onAutomixEnabledChange = onAutomixEnabledChange,
                    onAutomixSecondsChange = onAutomixSecondsChange,
                    onSameAlbumGaplessChange = onSameAlbumGaplessChange,
                    onNormalizeVolumeChange = onNormalizeVolumeChange,
                    onVibeEnabledChange = onVibeEnabledChange,
                    onEqChange = onEqChange,
                    onSleepTimerSelect = onSleepTimerSelect
                )
            }
        }
    }
    }

    if (showSaveQueueDialog) {
        AlertDialog(
            onDismissRequest = { showSaveQueueDialog = false },
            containerColor = colors.panelSurface,
            title = { Text(stringResource(R.string.queue_save_playlist), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = saveQueueName,
                    onValueChange = { saveQueueName = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_queue_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (saveQueueName.isNotBlank()) {
                            onSaveQueueAsPlaylist(saveQueueName.trim())
                            saveQueueName = ""
                            showSaveQueueDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_queue_confirm_btn")
                ) {
                    Text(stringResource(R.string.create_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveQueueDialog = false }) {
                    Text(stringResource(R.string.cancel_btn))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckTabContent(
    track: Track,
    playerState: PlayerUiState,
    accentGlow: Color,
    imageLoader: ImageLoader,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onStartVibe: () -> Unit,
    onStartAutoMix: () -> Unit,
    onDownloadOffline: () -> Unit,
    onStartParty: () -> Unit,
    onJumpToNextTrack: () -> Unit
) {
    val colors = PiFlixTheme.colors
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val durationMs = playerState.durationMs.coerceAtLeast(1L)
    val currentSliderVal = if (scrubbing) scrubValue else {
        (playerState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val nextTrack = playerState.plannedNextIndex?.let { idx -> playerState.queue.getOrNull(idx) }
    val thenTrack = playerState.plannedNextIndex?.let { idx -> playerState.queue.getOrNull(idx + 1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        ClayPanel(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .widthIn(max = 300.dp)
                .aspectRatio(1f),
            shape = RoundedCornerShape(24.dp),
            elevated = true
        ) {
            TrackArtwork(
                model = track.artworkModel,
                imageLoader = imageLoader,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 22.dp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = track.title.uppercase(Locale.US),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (track.album.isNotBlank()) "${track.artist} · ${track.album}" else track.artist,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.accentCrimson,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TerminalBadge(
                text = if (playerState.isPlaying) "STATUS: STREAMING" else "STATUS: PAUSED",
                accent = colors.accentGreen
            )
            track.bpm?.let {
                TerminalBadge(text = "${it.roundToInt()} BPM", accent = colors.accentCopperBright)
            }
            track.musicalKey?.takeIf { it.isNotBlank() }?.let {
                TerminalBadge(text = "KEY $it", accent = accentGlow)
            }
            if (playerState.preferences.normalizeVolume && track.loudness != null) {
                TerminalBadge(text = "${String.format("%.1f", track.loudness)} LUFS", accent = colors.accentGreen)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Slider(
            value = currentSliderVal,
            onValueChange = {
                scrubbing = true
                scrubValue = it
            },
            onValueChangeFinished = {
                onSeekTo((scrubValue * durationMs).toLong())
                scrubbing = false
            },
            colors = SliderDefaults.colors(
                thumbColor = colors.accentCrimson,
                activeTrackColor = colors.accentCrimson,
                inactiveTrackColor = colors.backgroundDeep
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hud_seek_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDurationMs(
                    if (scrubbing) (scrubValue * durationMs).toLong() else playerState.positionMs
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            Text(
                text = formatDurationMs(playerState.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("hud_shuffle_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = stringResource(R.string.shuffle_cd),
                    tint = if (playerState.preferences.shuffleEnabled) colors.accentCrimson else colors.textMuted
                )
            }
            IconButton(
                onClick = onSkipPrevious,
                modifier = Modifier.defaultMinSize(52.dp, 52.dp).testTag("hud_prev_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = stringResource(R.string.prev_track_cd),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(colors.accentCrimson)
                    .testTag("hud_play_pause_btn")
                    .clickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (playerState.isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(if (playerState.isPlaying) R.string.pause_cd else R.string.play_cd),
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            IconButton(
                onClick = onSkipNext,
                modifier = Modifier.defaultMinSize(52.dp, 52.dp).testTag("hud_next_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = stringResource(R.string.next_track_cd),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("hud_repeat_btn")
            ) {
                val repIcon = if (playerState.preferences.repeatMode == RepeatModePref.ONE) {
                    Icons.Default.RepeatOne
                } else Icons.Default.Repeat
                Icon(
                    imageVector = repIcon,
                    contentDescription = stringResource(R.string.repeat_cd),
                    tint = if (playerState.preferences.repeatMode != RepeatModePref.OFF) colors.accentCrimson else colors.textMuted
                )
            }
        }

        // UP_NEXT & THEN preview card (#am-up-next)
        if (nextTrack != null) {
            Spacer(modifier = Modifier.height(14.dp))
            ClayInsetBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_up_next_card")
                    .clickable(onClick = onJumpToNextTrack),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TerminalBadge(text = "UP_NEXT", accent = colors.accentCopperBright)
                        Spacer(modifier = Modifier.width(10.dp))
                        TrackArtwork(
                            model = nextTrack.artworkModel,
                            imageLoader = imageLoader,
                            contentDescription = nextTrack.title,
                            modifier = Modifier.size(34.dp),
                            cornerRadius = 8.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nextTrack.title.uppercase(Locale.US),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = nextTrack.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (thenTrack != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "THEN: ${thenTrack.title.uppercase(Locale.US)} — ${thenTrack.artist}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStartVibe,
                colors = ButtonDefaults.buttonColors(containerColor = colors.cardElevated, contentColor = colors.accentCopperBright),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("hud_vibe_btn")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("VIBE", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onStartAutoMix,
                colors = ButtonDefaults.buttonColors(containerColor = colors.cardElevated, contentColor = colors.accentCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("hud_automix_btn")
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("MIX SET", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onDownloadOffline,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cardElevated,
                    contentColor = if (track.isOfflineCached) colors.accentGreen else colors.textPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("hud_download_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (track.isOfflineCached) "SAVED" else "OFFLINE", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onStartParty,
                colors = ButtonDefaults.buttonColors(containerColor = colors.cardElevated, contentColor = colors.textPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("hud_party_btn")
            ) {
                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("PARTY", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LyricsHudTab(
    track: Track,
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    accentGlow: Color,
    onSeekToMs: (Long) -> Unit,
    onRefresh: () -> Unit,
    onAutoScrollPausedChange: (Boolean) -> Unit
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val lyrics = lyricsState.lyrics

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && lyrics?.found == true) {
            onAutoScrollPausedChange(true)
        }
    }

    // Synced lyrics scroll
    LaunchedEffect(lyricsState.activeLineIndex, lyricsState.autoScrollPaused) {
        if (lyrics?.synced == true && !lyricsState.autoScrollPaused && lyricsState.activeLineIndex >= 0) {
            listState.animateScrollToItem(
                index = (lyricsState.activeLineIndex - 2).coerceAtLeast(0)
            )
        }
    }

    // Plain (unsynced) smooth auto-scroll matching hudPlainScroll in index.html
    LaunchedEffect(playerState.positionMs, lyrics?.found, lyrics?.synced, lyricsState.autoScrollPaused) {
        if (lyrics?.found == true && !lyrics.synced && !lyricsState.autoScrollPaused && lyrics.lines.isNotEmpty()) {
            val durSec = (playerState.durationMs / 1000.0).takeIf { it > 1.0 } ?: track.durationSec
            if (durSec > 1.0) {
                val t0 = track.introEnd ?: 0.0
                val t1 = (track.outroStart ?: (durSec * 0.90)).coerceAtLeast(t0 + 1.0)
                val curSec = playerState.positionMs / 1000.0
                val ratio = ((curSec - t0) / (t1 - t0)).coerceIn(0.0, 1.0)
                val targetIndex = (ratio * (lyrics.lines.size - 1)).roundToInt().coerceIn(0, lyrics.lines.lastIndex)
                val centeredIndex = (targetIndex - 3).coerceAtLeast(0)
                if (kotlin.math.abs(centeredIndex - listState.firstVisibleItemIndex) >= 1) {
                    listState.animateScrollToItem(centeredIndex)
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // #hud-lyrics header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title.uppercase(Locale.US),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val srcSuffix = lyrics?.source?.takeIf { it.isNotBlank() }?.let { " • ${it.uppercase(Locale.US)}" } ?: ""
                Text(
                    text = "${track.artist}$srcSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCopperBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (lyrics?.found == true) {
                    TerminalBadge(
                        text = if (lyrics.synced) "SYNCED" else "PLAIN",
                        accent = if (lyrics.synced) colors.accentGreen else colors.accentCopperBright
                    )
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                        .testTag("lyrics_header_refresh_btn")
                        .clickable(onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    TerminalBadge(text = stringResource(R.string.lyrics_refresh_btn), accent = colors.textMuted)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                lyricsState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accentCrimson)
                    }
                }
                lyrics == null || (!lyrics.found && !lyrics.instrumental && !lyrics.generating) -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.lyrics_not_found),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = onRefresh, modifier = Modifier.testTag("lyrics_refresh_btn")) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.lyrics_refresh_btn), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                lyrics.generating && !lyrics.found -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = colors.accentCopperBright)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.lyrics_generating),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                lyrics.instrumental -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.lyrics_instrumental),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accentCopperBright,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lyrics.lines) { idx, line ->
                            val isActive = lyrics.synced && idx == lyricsState.activeLineIndex
                            val isPast = lyrics.synced && idx < lyricsState.activeLineIndex
                            val lineScale by animateFloatAsState(
                                targetValue = if (isActive) 1.06f else 1.0f,
                                animationSpec = tween(220),
                                label = "lyricScale"
                            )
                            val lineAlpha by animateFloatAsState(
                                targetValue = when {
                                    !lyrics.synced -> 0.88f
                                    isActive -> 1.0f
                                    isPast -> 0.45f
                                    else -> 0.30f
                                },
                                animationSpec = tween(220),
                                label = "lyricAlpha"
                            )
                            val timeMs = line.timeSec?.times(1000.0)?.toLong()
                            Text(
                                text = line.text.ifBlank { "···" },
                                textAlign = TextAlign.Center,
                                style = if (isActive) {
                                    MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp,
                                        lineHeight = 32.sp
                                    )
                                } else {
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                        lineHeight = 26.sp
                                    )
                                },
                                color = if (isActive) colors.textPrimary else accentGlow.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(lineScale)
                                    .alpha(lineAlpha)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("lyric_line_$idx")
                                    .clickable(enabled = timeMs != null) {
                                        if (timeMs != null) {
                                            onAutoScrollPausedChange(false)
                                            onSeekToMs(timeMs)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (lyricsState.autoScrollPaused) {
                        Button(
                            onClick = { onAutoScrollPausedChange(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentCrimson, contentColor = Color.White),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp)
                                .testTag("lyrics_sync_btn")
                        ) {
                            Text(stringResource(R.string.lyrics_sync_btn), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueTabContent(
    playerState: PlayerUiState,
    imageLoader: ImageLoader,
    onJumpTo: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onOpenSaveDialog: () -> Unit
) {
    val colors = PiFlixTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenSaveDialog,
                enabled = playerState.queue.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentCrimson, contentColor = Color.White),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("queue_save_playlist_btn")
            ) {
                Text(stringResource(R.string.queue_save_playlist), style = MaterialTheme.typography.labelSmall)
            }
            Button(
                onClick = onClearUpcoming,
                enabled = playerState.queue.size > 1,
                colors = ButtonDefaults.buttonColors(containerColor = colors.cardElevated, contentColor = colors.textPrimary),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("queue_clear_btn")
            ) {
                Text(stringResource(R.string.queue_clear_upcoming), style = MaterialTheme.typography.labelSmall)
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            itemsIndexed(playerState.queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
                val isCurrent = idx == playerState.currentIndex
                val isNext = idx == playerState.plannedNextIndex
                ClayPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("queue_row_$idx")
                        .clickable { onJumpTo(idx) },
                    shape = RoundedCornerShape(14.dp),
                    elevated = isCurrent,
                    accentLeftBar = isCurrent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            model = item.artworkModel,
                            imageLoader = imageLoader,
                            contentDescription = item.title,
                            modifier = Modifier.size(42.dp),
                            cornerRadius = 8.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title.uppercase(Locale.US),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = if (isCurrent) colors.accentCopperBright else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isNext) "UP NEXT · ${item.artist}" else item.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNext) colors.accentCopperBright else colors.accentCrimson,
                                maxLines = 1
                            )
                        }
                        if (!isCurrent) {
                            IconButton(
                                onClick = { if (idx > 0) onMoveItem(idx, idx - 1) },
                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = colors.textMuted)
                            }
                            IconButton(
                                onClick = { if (idx < playerState.queue.lastIndex) onMoveItem(idx, idx + 1) },
                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = colors.textMuted)
                            }
                            IconButton(
                                onClick = { onRemoveItem(idx) },
                                modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = colors.accentCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioAndSleepTab(
    playerState: PlayerUiState,
    onAutomixEnabledChange: (Boolean) -> Unit,
    onAutomixSecondsChange: (Float) -> Unit,
    onSameAlbumGaplessChange: (Boolean) -> Unit,
    onNormalizeVolumeChange: (Boolean) -> Unit,
    onVibeEnabledChange: (Boolean) -> Unit,
    onEqChange: (Float, Float, Float) -> Unit,
    onSleepTimerSelect: (SleepTimerOption) -> Unit
) {
    val colors = PiFlixTheme.colors
    val prefs = playerState.preferences

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.accentCrimson,
        uncheckedThumbColor = colors.textMuted,
        uncheckedTrackColor = colors.backgroundDeep
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ClayPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VIBE_QUEUE (Auto-Seed)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Switch(
                        checked = prefs.vibeEnabled,
                        onCheckedChange = onVibeEnabledChange,
                        colors = switchColors,
                        modifier = Modifier.testTag("audio_vibe_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.audio_automix_title), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Switch(
                        checked = prefs.automixEnabled,
                        onCheckedChange = onAutomixEnabledChange,
                        colors = switchColors,
                        modifier = Modifier.testTag("audio_automix_switch")
                    )
                }
                if (prefs.automixEnabled) {
                    Text(
                        text = "AUTOMIX_FADE: ${prefs.automixSeconds.roundToInt()}s (1s–12s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCopperBright
                    )
                    Slider(
                        value = prefs.automixSeconds.coerceIn(1f, 12f),
                        onValueChange = onAutomixSecondsChange,
                        valueRange = 1f..12f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentCopperBright,
                            activeTrackColor = colors.accentCopperBright
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.audio_gapless_title), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Switch(
                        checked = prefs.sameAlbumGapless,
                        onCheckedChange = onSameAlbumGaplessChange,
                        colors = switchColors
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.audio_normalize_title), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Switch(
                        checked = prefs.normalizeVolume,
                        onCheckedChange = onNormalizeVolumeChange,
                        colors = switchColors
                    )
                }
            }
        }

        ClayPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.audio_eq_title), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                EqBandSlider("LOW (60Hz)", prefs.eqBassDb) { onEqChange(it, prefs.eqMidDb, prefs.eqTrebleDb) }
                EqBandSlider("MID (1kHz)", prefs.eqMidDb) { onEqChange(prefs.eqBassDb, it, prefs.eqTrebleDb) }
                EqBandSlider("HIGH (12kHz)", prefs.eqTrebleDb) { onEqChange(prefs.eqBassDb, prefs.eqMidDb, it) }
            }
        }

        ClayPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("SLEEP_TIMER (ZZZ)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    if (playerState.sleepRemainingMs > 0L) {
                        TerminalBadge(
                            text = formatDurationMs(playerState.sleepRemainingMs),
                            accent = colors.accentCopperBright
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SleepTimerOption.entries.forEach { opt ->
                        FilterChip(
                            selected = playerState.sleepTimerOption == opt,
                            onClick = { onSleepTimerSelect(opt) },
                            label = { Text(opt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentCrimson,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("sleep_timer_${opt.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqBandSlider(label: String, valueDb: Float, onChange: (Float) -> Unit) {
    val colors = PiFlixTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label ${if (valueDb >= 0) "+" else ""}${valueDb.roundToInt()}dB",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.width(126.dp)
        )
        Slider(
            value = valueDb.coerceIn(-20f, 20f),
            onValueChange = onChange,
            valueRange = -20f..20f,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentCrimson,
                activeTrackColor = colors.accentCrimson
            ),
            modifier = Modifier.weight(1f)
        )
    }
}
