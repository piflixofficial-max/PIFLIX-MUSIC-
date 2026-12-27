package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.absoluteValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import com.example.R
import com.example.data.local.RepeatModePref
import com.example.domain.model.Track
import com.example.player.ArtworkGlowColors
import com.example.player.PlaybackProgress
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.BlurredIconSwap
import com.example.ui.components.ClayInsetBox
import com.example.ui.components.ClayPanel
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.components.tactileClickable
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.LyricsUiState
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    imageLoader: ImageLoader,
    glowColors: ArtworkGlowColors? = null,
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

    ClayPanel(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("mini_player_bar")
            .tactileClickable(pressedScale = 0.985f, onClick = onExpand),
        shape = RoundedCornerShape(22.dp),
        elevated = true
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MiniPlayerProgressIndicator(
                progressFlow = progressFlow,
                color = colors.accentCrimson,
                trackColor = colors.backgroundDeep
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
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = colors.accentCopperBright,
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
                    BlurredIconSwap(
                        targetState = playerState.isCurrentFavorite,
                        label = "miniFavSwap"
                    ) { isFav ->
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.favorite_cd),
                            tint = if (isFav) colors.accentCrimson else colors.textMuted
                        )
                    }
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("mini_player_play_pause_btn")
                ) {
                    BlurredIconSwap(
                        targetState = playerState.isPlaying,
                        label = "miniPlaySwap"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause_cd else R.string.play_cd),
                            tint = colors.accentCrimson
                        )
                    }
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
                        .defaultMinSize(44.dp, 48.dp)
                        .testTag("mini_player_tray_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Quick controls",
                        tint = if (trayOpen) colors.accentCrimson else colors.textMuted
                    )
                }
            }

            AnimatedVisibility(
                visible = trayOpen,
                enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    expandVertically(tween(200, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(110, easing = FastOutSlowInEasing)) +
                    shrinkVertically(tween(130, easing = FastOutSlowInEasing))
            ) {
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
        shape = RoundedCornerShape(10.dp),
        color = if (active) colors.cardElevated else colors.cardSurface,
        border = BorderStroke(1.dp, if (active) accent else colors.borderHighlight),
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .testTag(tag)
            .tactileClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) accent else colors.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniPlayerProgressIndicator(
    progressFlow: StateFlow<PlaybackProgress>,
    color: Color,
    trackColor: Color
) {
    val prog by progressFlow.collectAsStateWithLifecycle()
    val fraction = if (prog.durationMs > 0L) {
        (prog.positionMs.toFloat() / prog.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(trackColor)
            .drawBehind {
                drawRect(color = color, size = size.copy(width = size.width * fraction))
            }
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun NowPlayingOverlay(
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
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
    val track = playerState.currentTrack ?: return
    val colors = PiFlixTheme.colors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }
    var saveQueueName by remember { mutableStateOf("") }
    val isLyricsMode = selectedTab == 1
    val handleOverlayBack: () -> Unit = {
        if (isLyricsMode) {
            selectedTab = 0
        } else {
            onCollapse()
        }
    }

    BackHandler(onBack = handleOverlayBack)

    SwipeBackAnywhereContainer(onBack = handleOverlayBack) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.canvasBg
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvasBg)
                    .safeDrawingPadding()
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = if (isLyricsMode) 0.dp else 16.dp)
                ) {
                    AnimatedVisibility(
                        visible = !isLyricsMode,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(130)) + shrinkVertically(tween(160))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.cardSurface,
                                    border = BorderStroke(1.dp, colors.borderHighlight)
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
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = colors.cardSurface,
                                    border = BorderStroke(1.dp, colors.borderHighlight)
                                ) {
                                    Text(
                                        text = stringResource(R.string.now_playing_tag),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentCrimson,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = colors.cardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (playerState.isCurrentFavorite) colors.accentCrimson else colors.borderHighlight
                                    )
                                ) {
                                    IconButton(
                                        onClick = onToggleFavorite,
                                        modifier = Modifier
                                            .defaultMinSize(48.dp, 48.dp)
                                            .testTag("hud_fav_btn")
                                    ) {
                                        BlurredIconSwap(
                                            targetState = playerState.isCurrentFavorite,
                                            label = "hudFavSwap"
                                        ) { isFav ->
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = stringResource(R.string.favorite_cd),
                                                tint = if (isFav) colors.accentCrimson else colors.textPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val tabs = listOf(
                                stringResource(R.string.tab_hud_art),
                                stringResource(R.string.tab_hud_lyrics),
                                stringResource(R.string.tab_hud_queue),
                                stringResource(R.string.tab_hud_audio)
                            )
                            com.example.ui.components.ElasticSegmentedPill(
                                labels = tabs,
                                selectedIndex = selectedTab,
                                onSelect = { selectedTab = it },
                                tagPrefix = "hud_tab"
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            val forward = targetState > initialState
                            (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                                if (forward) w / 5 else -w / 5
                            } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { w ->
                                    if (forward) -w / 6 else w / 6
                                } + fadeOut(tween(160)))
                        },
                        label = "nowPlayingTabs"
                    ) { tab ->
                        when (tab) {
                            0 -> DeckTabContent(
                                track = track,
                                playerState = playerState,
                                progressFlow = progressFlow,
                                imageLoader = imageLoader,
                                onSeekTo = onSeekTo,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                onSkipPrevious = onSkipPrevious,
                                onToggleShuffle = onToggleShuffle,
                                onCycleRepeat = onCycleRepeat,
                                onJumpToNextTrack = {
                                    playerState.resolvedNextIndex?.let(onJumpToQueueIndex) ?: onSkipNext()
                                }
                            )

                            1 -> LyricsHudTab(
                                track = track,
                                playerState = playerState,
                                progressFlow = progressFlow,
                                lyricsState = lyricsState,
                                onReturnToDeck = { selectedTab = 0 },
                                onSelectTab = { selectedTab = it },
                                onTogglePlayPause = onTogglePlayPause,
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

                            else -> AudioAndSleepTab(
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

                if (showSaveQueueDialog) {
                    AlertDialog(
                        onDismissRequest = { showSaveQueueDialog = false },
                        containerColor = colors.panelSurface,
                        title = { Text(stringResource(R.string.queue_save_playlist), color = colors.textPrimary) },
                        text = {
                            OutlinedTextField(
                                value = saveQueueName,
                                onValueChange = { saveQueueName = it },
                                placeholder = { Text(stringResource(R.string.playlist_name_hint), color = colors.textMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.backgroundDeep,
                                    unfocusedContainerColor = colors.backgroundDeep,
                                    focusedBorderColor = colors.accentCrimson,
                                    unfocusedBorderColor = colors.borderHighlight,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.accentCrimson
                                ),
                                shape = RoundedCornerShape(14.dp),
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentCrimson,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("save_queue_confirm_btn")
                            ) {
                                Text(stringResource(R.string.create_btn))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showSaveQueueDialog = false }) {
                                Text(stringResource(R.string.cancel_btn), color = colors.textMuted)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckTabContent(
    track: Track,
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    imageLoader: ImageLoader,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onJumpToNextTrack: () -> Unit
) {
    val colors = PiFlixTheme.colors

    val artScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "deckArtScale"
    )

    val nextTrack = playerState.resolvedNextIndex?.let { idx -> playerState.queue.getOrNull(idx) }
    val thenTrack = playerState.resolvedAfterIndex?.let { idx -> playerState.queue.getOrNull(idx) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = track.id,
            transitionSpec = {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 3 } +
                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 3 } +
                    fadeIn(tween(180)) +
                    scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f))) togetherWith
                    (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 3 } +
                        slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 3 } +
                        fadeOut(tween(140)) +
                        scaleOut(targetScale = 0.88f, animationSpec = tween(140)))
            },
            label = "circularTrackTransition",
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                ClayPanel(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .widthIn(max = 330.dp)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        },
                    shape = RoundedCornerShape(28.dp),
                    elevated = true
                ) {
                    TrackArtwork(
                        model = track.artworkModel,
                        imageLoader = imageLoader,
                        contentDescription = track.title,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 28.dp
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (track.album.isNotBlank()) "${track.artist} · ${track.album}" else track.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.accentCopperBright,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        DeckSeekSection(
            progressFlow = progressFlow,
            onSeekTo = onSeekTo
        )

        Spacer(modifier = Modifier.height(12.dp))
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
            val playPulse = remember { Animatable(1f) }
            LaunchedEffect(playerState.isPlaying) {
                playPulse.snapTo(0.88f)
                playPulse.animateTo(
                    1f,
                    animationSpec = spring(dampingRatio = 0.46f, stiffness = 460f)
                )
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        val s = playPulse.value
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(colors.accentCrimson)
                    .testTag("hud_play_pause_btn")
                    .tactileClickable(pressedScale = 0.90f, onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (playerState.isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    BlurredIconSwap(
                        targetState = playerState.isPlaying,
                        label = "hudPlaySwap"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause_cd else R.string.play_cd),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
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

        if (nextTrack != null) {
            Spacer(modifier = Modifier.height(20.dp))
            ClayPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_up_next_card")
                    .tactileClickable(pressedScale = 0.985f, onClick = onJumpToNextTrack),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackArtwork(
                            model = nextTrack.artworkModel,
                            imageLoader = imageLoader,
                            contentDescription = nextTrack.title,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 10.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UP NEXT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accentCopperBright,
                                maxLines = 1
                            )
                            Text(
                                text = nextTrack.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = nextTrack.artist,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.cardElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = stringResource(R.string.next_track_cd),
                                tint = colors.accentCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (thenTrack != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Then: ${thenTrack.title} — ${thenTrack.artist}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckSeekSection(
    progressFlow: StateFlow<PlaybackProgress>,
    onSeekTo: (Long) -> Unit
) {
    val colors = PiFlixTheme.colors
    val prog by progressFlow.collectAsStateWithLifecycle()
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val durationMs = prog.durationMs.coerceAtLeast(1L)
    val currentSliderVal = if (scrubbing) scrubValue else {
        (prog.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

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
            inactiveTrackColor = colors.cardElevated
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
                if (scrubbing) (scrubValue * durationMs).toLong() else prog.positionMs
            ),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted
        )
        Text(
            text = formatDurationMs(prog.durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted
        )
    }
}

@Composable
private fun LyricsHudTab(
    track: Track,
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    lyricsState: LyricsUiState,
    onReturnToDeck: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onRefresh: () -> Unit,
    onAutoScrollPausedChange: (Boolean) -> Unit
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val lyrics = lyricsState.lyrics
    val density = LocalDensity.current
    var menuExpanded by remember { mutableStateOf(false) }

    val lines = lyrics?.lines.orEmpty()
    val hasDisplayableLines = lyrics?.found == true && lines.any { it.text.isNotBlank() }
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()

    // Ensure lyrics always start synced whenever the Lyrics screen becomes visible or track switches
    LaunchedEffect(track.id) {
        onAutoScrollPausedChange(false)
    }

    LaunchedEffect(isUserDragging) {
        if (isUserDragging && hasDisplayableLines) {
            onAutoScrollPausedChange(true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        // Minimal AeroPlay-inspired single-row header: chevron, centered title/artist, overflow menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onReturnToDeck,
                modifier = Modifier
                    .defaultMinSize(48.dp, 48.dp)
                    .testTag("lyrics_back_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.lyrics_back_to_deck_cd),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("lyrics_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = stringResource(R.string.lyrics_options_cd),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = colors.cardElevated,
                    border = BorderStroke(1.dp, colors.borderHighlight),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (lyrics?.found == true) {
                        val statusText = stringResource(
                            if (lyrics.synced) R.string.lyrics_status_synced else R.string.lyrics_status_plain
                        )
                        val srcSuffix = lyrics.source?.takeIf { it.isNotBlank() }?.let { " · ${it.uppercase(Locale.US)}" }.orEmpty()
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "$statusText$srcSuffix",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (lyrics.synced) colors.accentGreen else colors.accentCopperBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            onClick = {},
                            enabled = false
                        )
                        HorizontalDivider(color = colors.borderHighlight)
                    }
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = colors.accentCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.lyrics_refresh_btn),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRefresh()
                        },
                        modifier = Modifier.testTag("lyrics_menu_refresh_btn")
                    )
                    HorizontalDivider(color = colors.borderHighlight)
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Album,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.tab_hud_art),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectTab(0)
                        },
                        modifier = Modifier.testTag("lyrics_menu_deck_btn")
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.tab_hud_queue),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectTab(2)
                        },
                        modifier = Modifier.testTag("lyrics_menu_queue_btn")
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.tab_hud_audio),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectTab(3)
                        },
                        modifier = Modifier.testTag("lyrics_menu_audio_btn")
                    )
                }
            }
        }

        // Open solid lyrics viewport
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                lyricsState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accentCrimson)
                    }
                }

                lyrics == null || (!lyrics.found && !lyrics.instrumental && !lyrics.generating) || (lyrics.found && !hasDisplayableLines && !lyrics.instrumental) -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = colors.accentCopperBright,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.lyrics_not_found),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentCrimson,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("lyrics_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.lyrics_refresh_btn),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }

                lyrics.generating && !lyrics.found -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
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
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedEqualizerBars(color = colors.accentCopperBright)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.lyrics_instrumental),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    val viewportPx = with(density) { maxHeight.roundToPx() }
                    val edgeSpacerHeight = (maxHeight * 0.46f).coerceAtLeast(110.dp)
                    val activeLazyIdx = if (lyrics?.synced == true && lyricsState.activeLineIndex in lines.indices) {
                        lyricsState.activeLineIndex + 1
                    } else {
                        -1
                    }
                    val isActiveLineVisibleOnScreen by remember(activeLazyIdx) {
                        derivedStateOf {
                            if (activeLazyIdx < 0) {
                                false
                            } else {
                                listState.layoutInfo.visibleItemsInfo.any { it.index == activeLazyIdx }
                            }
                        }
                    }

                    // Automatically re-sync once scrolling settles: fast when active line is visible on screen,
                    // or after brief reading inactivity while playing if scrolled off-screen.
                    LaunchedEffect(
                        lyricsState.autoScrollPaused,
                        isUserDragging,
                        listState.isScrollInProgress,
                        isActiveLineVisibleOnScreen,
                        lyrics?.synced,
                        hasDisplayableLines,
                        playerState.isPlaying
                    ) {
                        if (hasDisplayableLines && lyricsState.autoScrollPaused && !isUserDragging && !listState.isScrollInProgress) {
                            if (lyrics?.synced == true && isActiveLineVisibleOnScreen) {
                                delay(700L)
                                onAutoScrollPausedChange(false)
                            } else if (playerState.isPlaying) {
                                delay(3500L)
                                onAutoScrollPausedChange(false)
                            }
                        }
                    }

                    // Center the active synced lyric strictly in the middle of the lyrics viewport
                    LaunchedEffect(lyricsState.activeLineIndex, lyricsState.autoScrollPaused, lines.size, viewportPx) {
                        if (lyrics?.synced == true && !lyricsState.autoScrollPaused && viewportPx > 0) {
                            if (lyricsState.activeLineIndex in lines.indices) {
                                val targetLazyIdx = lyricsState.activeLineIndex + 1 // +1 accounts for top spacer item
                                val activeInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetLazyIdx }
                                val halfItemPx = (activeInfo?.size ?: with(density) { 48.dp.roundToPx() }) / 2
                                val centerOffset = -((viewportPx / 2 - halfItemPx).coerceAtLeast(0))
                                listState.animateScrollToItem(
                                    index = targetLazyIdx,
                                    scrollOffset = centerOffset
                                )
                                if (activeInfo == null) {
                                    val measured = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetLazyIdx }
                                    if (measured != null) {
                                        val refinedOffset = -((viewportPx / 2 - measured.size / 2).coerceAtLeast(0))
                                        if (kotlin.math.abs(refinedOffset - centerOffset) > with(density) { 6.dp.roundToPx() }) {
                                            listState.animateScrollToItem(
                                                index = targetLazyIdx,
                                                scrollOffset = refinedOffset
                                            )
                                        }
                                    }
                                }
                            } else if (lines.isNotEmpty() && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)) {
                                listState.animateScrollToItem(index = 0, scrollOffset = 0)
                            }
                        }
                    }

                    // Smooth auto-scroll for unsynced plain lyrics (isolated from lyric LazyColumn recomposition)
                    if (hasDisplayableLines && lyrics?.synced == false && !lyricsState.autoScrollPaused && lines.isNotEmpty() && viewportPx > 0) {
                        PlainLyricsAutoScrollEffect(
                            progressFlow = progressFlow,
                            track = track,
                            linesCount = lines.size,
                            viewportPx = viewportPx,
                            listState = listState
                        )
                    }

                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "lyrics_top_spacer") {
                            Spacer(modifier = Modifier.height(edgeSpacerHeight))
                        }

                        itemsIndexed(lines, key = { idx, _ -> "lyric_$idx" }) { idx, line ->
                            val isActive = lyrics?.synced == true && idx == lyricsState.activeLineIndex
                            val isPast = lyrics?.synced == true && idx < lyricsState.activeLineIndex
                            val targetColor = when {
                                lyrics?.synced != true -> colors.textPrimary.copy(alpha = 0.90f)
                                isActive -> if (colors.isDark) Color.White else colors.textPrimary
                                isPast -> colors.textMuted.copy(alpha = if (colors.isDark) 0.46f else 0.50f)
                                else -> colors.textMuted.copy(alpha = if (colors.isDark) 0.56f else 0.60f)
                            }
                            val textColor by animateColorAsState(
                                targetValue = targetColor,
                                animationSpec = tween(220),
                                label = "lyricInk"
                            )
                            val timeMs = line.timeSec?.times(1000.0)?.toLong()
                            val displayText = line.text.trim().ifEmpty { "♪  ♪  ♪" }

                            Text(
                                text = displayText,
                                textAlign = TextAlign.Center,
                                style = if (isActive) {
                                    MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        lineHeight = 30.sp
                                    )
                                } else {
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = if (lyrics?.synced != true) FontWeight.Medium else FontWeight.SemiBold,
                                        fontSize = 17.sp,
                                        lineHeight = 26.sp
                                    )
                                },
                                color = textColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .testTag("lyric_line_$idx")
                                    .clickable(enabled = timeMs != null) {
                                        if (timeMs != null) {
                                            onAutoScrollPausedChange(false)
                                            onSeekToMs(timeMs)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = if (isActive) 8.dp else 4.dp)
                            )
                        }

                        item(key = "lyrics_bottom_spacer") {
                            Spacer(modifier = Modifier.height(edgeSpacerHeight))
                        }
                    }

                    // Opaque canvas-matched vertical fade masks at viewport edges (non-transparent solid theme)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(colors.canvasBg, colors.canvasBg.copy(alpha = 0f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(colors.canvasBg.copy(alpha = 0f), colors.canvasBg)
                                )
                            )
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = lyricsState.autoScrollPaused,
                        enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Button(
                            onClick = { onAutoScrollPausedChange(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentCrimson,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("lyrics_sync_btn")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lyrics_sync_btn),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Minimal bottom transport: slim interactive seek bar + timestamps + centered Play/Pause only
        LyricsMinimalTransportBar(
            progressFlow = progressFlow,
            isPlaying = playerState.isPlaying,
            isBuffering = playerState.isBuffering,
            onSeekToMs = onSeekToMs,
            onTogglePlayPause = onTogglePlayPause
        )
    }
}

@Composable
private fun PlainLyricsAutoScrollEffect(
    progressFlow: StateFlow<PlaybackProgress>,
    track: Track,
    linesCount: Int,
    viewportPx: Int,
    listState: androidx.compose.foundation.lazy.LazyListState
) {
    val prog by progressFlow.collectAsStateWithLifecycle()
    LaunchedEffect(prog.positionMs, linesCount, viewportPx) {
        if (linesCount > 0 && viewportPx > 0) {
            val durSec = (prog.durationMs / 1000.0).takeIf { it > 1.0 } ?: track.durationSec
            if (durSec > 1.0) {
                val t0 = track.introEnd ?: 0.0
                val t1 = (track.outroStart ?: (durSec * 0.90)).coerceAtLeast(t0 + 1.0)
                val curSec = prog.positionMs / 1000.0
                val ratio = ((curSec - t0) / (t1 - t0)).coerceIn(0.0, 1.0)
                val targetLazyIdx = (ratio * (linesCount - 1)).roundToInt().coerceIn(0, linesCount - 1) + 1
                val centerOffset = -(viewportPx * 0.42f).roundToInt()
                if (kotlin.math.abs(targetLazyIdx - listState.firstVisibleItemIndex) >= 2) {
                    listState.animateScrollToItem(targetLazyIdx, scrollOffset = centerOffset)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsMinimalTransportBar(
    progressFlow: StateFlow<PlaybackProgress>,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onSeekToMs: (Long) -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val colors = PiFlixTheme.colors
    val prog by progressFlow.collectAsStateWithLifecycle()
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val durationMs = prog.durationMs.coerceAtLeast(1L)
    val sliderVal = if (scrubbing) {
        scrubValue
    } else {
        (prog.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
    val activeInk = if (colors.isDark) Color.White else colors.textPrimary
    val trackBg = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.90f else 0.85f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvasBg)
            .padding(horizontal = 24.dp)
            .padding(top = 6.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Slider(
            value = sliderVal,
            onValueChange = {
                scrubbing = true
                scrubValue = it
            },
            onValueChangeFinished = {
                onSeekToMs((scrubValue * durationMs).toLong())
                scrubbing = false
            },
            thumb = {
                Box(
                    modifier = Modifier
                        .size(if (scrubbing) 14.dp else 10.dp)
                        .clip(CircleShape)
                        .background(activeInk)
                )
            },
            track = { sliderState ->
                val frac = sliderState.value.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(trackBg)
                        .drawBehind {
                            drawRect(
                                color = activeInk,
                                size = size.copy(width = size.width * frac)
                            )
                        }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("lyrics_seek_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDurationMs(
                    if (scrubbing) (scrubValue * durationMs).toLong() else prog.positionMs
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textMuted
            )
            Text(
                text = formatDurationMs(prog.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textMuted
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .testTag("lyrics_play_pause_btn")
                .tactileClickable(pressedScale = 0.90f, onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    color = activeInk,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.pause_cd else R.string.play_cd),
                    tint = activeInk,
                    modifier = Modifier.size(48.dp)
                )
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentCrimson,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("queue_save_playlist_btn")
            ) {
                Text(
                    text = stringResource(R.string.queue_save_playlist),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onClearUpcoming,
                enabled = playerState.queue.size > 1,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cardElevated,
                    contentColor = colors.textPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("queue_clear_btn")
            ) {
                Text(
                    text = stringResource(R.string.queue_clear_upcoming),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            itemsIndexed(playerState.queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
                val isCurrent = idx == playerState.currentIndex
                val isNext = idx == playerState.resolvedNextIndex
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) colors.cardElevated else Color.Transparent
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                model = item.artworkModel,
                                imageLoader = imageLoader,
                                contentDescription = item.title,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 9.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isCurrent -> "Now Playing · ${item.artist}"
                                        isNext -> "Up Next · ${item.artist}"
                                        else -> item.artist
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = when {
                                        isCurrent || isNext -> colors.accentCopperBright
                                        else -> colors.textMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                AnimatedEqualizerBars(
                                    color = colors.accentCrimson,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = { if (idx > 0) onMoveItem(idx, idx - 1) },
                                    modifier = Modifier.defaultMinSize(44.dp, 48.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = colors.textMuted)
                                }
                                IconButton(
                                    onClick = { if (idx < playerState.queue.lastIndex) onMoveItem(idx, idx + 1) },
                                    modifier = Modifier.defaultMinSize(44.dp, 48.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = colors.textMuted)
                                }
                                IconButton(
                                    onClick = { onRemoveItem(idx) },
                                    modifier = Modifier.defaultMinSize(44.dp, 48.dp)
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibe Queue (Auto-Seed)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                        text = "Crossfade: ${prefs.automixSeconds.roundToInt()}s (1s–12s)",
                        style = MaterialTheme.typography.labelMedium,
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.audio_sleep_title), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                            label = { Text(opt.label, maxLines = 1) },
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
            style = MaterialTheme.typography.labelMedium,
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
