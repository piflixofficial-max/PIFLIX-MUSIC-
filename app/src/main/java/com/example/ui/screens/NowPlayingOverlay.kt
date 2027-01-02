package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.BlurredIconSwap
import com.example.ui.components.ClayPanel
import com.example.ui.components.FlatTonalPulseHalo
import com.example.ui.components.HeartBurstContainer
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.MotionTokens
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.components.tactileClickable
import com.example.ui.theme.PiFlixTheme
import com.example.ui.theme.PiFlixVinylPlatter
import com.example.ui.viewmodel.LyricsUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    imageLoader: ImageLoader,
    glowColors: ArtworkGlowColors? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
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
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var trayOpen by rememberSaveable { mutableStateOf(false) }
    val swipeOffsetX = remember { Animatable(0f) }
    val swipeThresholdPx = with(density) { 74.dp.toPx() }
    val tintColor = glowColors?.dominant ?: colors.accentCrimson

    ClayPanel(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .graphicsLayer {
                translationX = swipeOffsetX.value * 0.42f
                rotationZ = (swipeOffsetX.value / 260f) * 1.2f
            }
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = swipeOffsetX.value
                        scope.launch {
                            when {
                                current <= -swipeThresholdPx -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSkipNext()
                                }
                                current >= swipeThresholdPx -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSkipPrevious()
                                }
                            }
                            swipeOffsetX.animateTo(
                                0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 520f))
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            val next = (swipeOffsetX.value + dragAmount).coerceIn(-160f, 160f)
                            swipeOffsetX.snapTo(next)
                        }
                    }
                )
            }
            .testTag("mini_player_bar")
            .tactileClickable(pressedScale = 0.985f, onClick = onExpand),
        shape = RoundedCornerShape(14.dp),
        elevated = true
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            MiniPlayerProgressIndicator(
                progressFlow = progressFlow,
                color = colors.accentCrimson,
                accentColor = colors.accentCopperBright,
                trackColor = colors.backgroundDeep
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sharedArtModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedElement(
                            state = rememberSharedContentState(key = "player_artwork_${track.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 290f) }
                        )
                    }
                } else {
                    Modifier
                }
                TrackArtwork(
                    model = track.artworkModel,
                    imageLoader = imageLoader,
                    contentDescription = stringResource(R.string.expand_player_cd),
                    modifier = Modifier.size(44.dp).then(sharedArtModifier),
                    cornerRadius = 6.dp,
                    decodeSizePx = 132
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (playerState.isPlaying) {
                            AnimatedEqualizerBars(
                                color = colors.accentCrimson,
                                modifier = Modifier.height(10.dp)
                            )
                        }
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = colors.accentCopperBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (track.isOfflineCached) {
                            Text(
                                text = "· Offline",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                color = colors.accentGreen,
                                maxLines = 1
                            )
                        }
                    }
                }
                HeartBurstContainer(
                    isFavorite = playerState.isCurrentFavorite,
                    accentColor = colors.accentCrimson,
                    burstSize = 52.dp
                ) {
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
                                tint = if (isFav) colors.accentCrimson else colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .clip(CircleShape)
                        .testTag("mini_player_play_pause_btn")
                        .tactileClickable(pressedScale = 0.88f, onClick = onTogglePlayPause)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.accentCrimson),
                        contentAlignment = Alignment.Center
                    ) {
                        BlurredIconSwap(
                            targetState = playerState.isPlaying,
                            label = "miniPlaySwap"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(if (playing) R.string.pause_cd else R.string.play_cd),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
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
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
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
                        tint = if (trayOpen) colors.accentCrimson else colors.textMuted,
                        modifier = Modifier.size(20.dp)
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
                        label = "Vibe",
                        active = playerState.vibeMode,
                        accent = colors.accentCopperBright,
                        tag = "tray_vibe_btn",
                        onClick = { onStartVibe(track) }
                    )
                    TrayPillButton(
                        label = "Mix",
                        active = playerState.preferences.automixEnabled,
                        accent = colors.accentCrimson,
                        tag = "tray_mix_btn",
                        onClick = onToggleAutomix
                    )
                    TrayPillButton(
                        label = if (track.isOfflineCached) "Saved" else "Save",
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
    accentColor: Color = color,
    trackColor: Color
) {
    val prog by progressFlow.collectAsStateWithLifecycle()
    val fraction = if (prog.durationMs > 0L) {
        (prog.positionMs.toFloat() / prog.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(trackColor)
            .drawBehind {
                if (fraction > 0f) {
                    drawRect(color = color, size = size.copy(width = size.width * fraction))
                }
            }
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun NowPlayingOverlay(
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    lyricsState: LyricsUiState,
    glowColors: ArtworkGlowColors,
    imageLoader: ImageLoader,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onDragDismissFraction: (Float) -> Unit = {},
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
    onSaveQueueAsPlaylist: (String) -> Unit
) {
    val track = playerState.currentTrack ?: return
    val colors = PiFlixTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(selectedTab) {
        if (selectedTab > 2) selectedTab = 0
    }
    var showSaveQueueDialog by remember { mutableStateOf(false) }
    var saveQueueName by remember { mutableStateOf("") }
    val isLyricsMode = selectedTab == 1
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 116.dp.toPx() }
    val maxSheetRangePx = with(density) { 420.dp.toPx() }

    LaunchedEffect(dragOffsetY.value) {
        onDragDismissFraction((dragOffsetY.value / maxSheetRangePx).coerceIn(0f, 1f))
    }

    val handleOverlayBack: () -> Unit = {
        if (isLyricsMode) {
            selectedTab = 0
        } else {
            onDragDismissFraction(0f)
            onCollapse()
        }
    }

    BackHandler(onBack = handleOverlayBack)

    val ambientDominant by animateColorAsState(
        targetValue = glowColors.dominant,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ambientDominant"
    )
    val ambientAccent by animateColorAsState(
        targetValue = glowColors.accent,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ambientAccent"
    )

    SwipeBackAnywhereContainer(onBack = handleOverlayBack) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dy = dragOffsetY.value
                    translationY = dy
                    if (!reduceMotion && dy > 0f) {
                        val frac = (dy / maxSheetRangePx).coerceIn(0f, 1f)
                        val s = 1f - 0.03f * frac
                        scaleX = s
                        scaleY = s
                        clip = true
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    } else {
                        clip = false
                    }
                },
            color = colors.canvasBg
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvasBg)
                    .drawBehind {
                        val ringAlpha = if (colors.isDark) 0.14f else 0.18f
                        val stageCenter = Offset(size.width * 0.50f, size.height * 0.33f)

                        // Subtle concentric acoustic studio rings behind turntable stage
                        val baseRadius = size.minDimension * 0.36f
                        for (i in 0..2) {
                            drawCircle(
                                color = colors.borderHighlight.copy(alpha = ringAlpha * (1f - i * 0.25f)),
                                radius = baseRadius + i * size.minDimension * 0.11f,
                                center = stageCenter,
                                style = Stroke(width = 0.75.dp.toPx())
                            )
                        }
                    }
                    .safeDrawingPadding()
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(track.id) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        val dy = dragOffsetY.value
                                        scope.launch {
                                            if (dy >= dismissThresholdPx) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDragDismissFraction(0f)
                                                onCollapse()
                                            } else {
                                                dragOffsetY.animateTo(0f, MotionTokens.SheetSpring)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffsetY.animateTo(0f, MotionTokens.SheetSpring)
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        if (next > 0f || dragOffsetY.value > 0f) {
                                            change.consume()
                                            scope.launch { dragOffsetY.snapTo(next) }
                                        }
                                    }
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.borderHighlight.copy(alpha = 0.75f))
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.cardSurface.copy(alpha = 0.92f),
                                    border = BorderStroke(0.75.dp, colors.borderHighlight)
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
                                    color = colors.cardSurface.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, colors.borderHighlight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (playerState.isPlaying) colors.accentCrimson
                                                    else colors.textDim
                                                )
                                        )
                                        Text(
                                            text = stringResource(R.string.now_playing_tag),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                letterSpacing = 1.1.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textPrimary
                                        )
                                        if (playerState.queue.size > 1 && playerState.currentIndex >= 0) {
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "%02d/%02d",
                                                    playerState.currentIndex + 1,
                                                    playerState.queue.size
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = colors.accentCopperBright
                                            )
                                        }
                                    }
                                }

                                HeartBurstContainer(
                                    isFavorite = playerState.isCurrentFavorite,
                                    accentColor = colors.accentCrimson,
                                    burstSize = 62.dp
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.cardSurface.copy(alpha = 0.92f),
                                        border = BorderStroke(
                                            0.75.dp,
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
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val tabs = listOf(
                                stringResource(R.string.tab_hud_art),
                                stringResource(R.string.tab_hud_lyrics),
                                stringResource(R.string.tab_hud_queue)
                            )
                            com.example.ui.components.ElasticSegmentedPill(
                                labels = tabs,
                                selectedIndex = selectedTab.coerceIn(0, 2),
                                onSelect = { selectedTab = it },
                                tagPrefix = "hud_tab"
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(MotionTokens.ReducedFadeMs)) togetherWith
                                    fadeOut(tween(MotionTokens.ReducedFadeMs))
                            } else {
                                val forward = targetState > initialState
                                (slideInHorizontally(MotionTokens.NavOffsetSpring) { w ->
                                    if (forward) w / 5 else -w / 5
                                } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(MotionTokens.NavOffsetSpring) { w ->
                                        if (forward) -w / 6 else w / 6
                                    } + fadeOut(tween(130)))
                            }
                        },
                        label = "nowPlayingTabs"
                    ) { tab ->
                        when (tab) {
                            0 -> DeckTabContent(
                                track = track,
                                playerState = playerState,
                                progressFlow = progressFlow,
                                glowColors = ArtworkGlowColors(ambientDominant, ambientAccent),
                                imageLoader = imageLoader,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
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

                            else -> QueueTabContent(
                                playerState = playerState,
                                imageLoader = imageLoader,
                                onJumpTo = onJumpToQueueIndex,
                                onMoveItem = onMoveQueueItem,
                                onRemoveItem = onRemoveFromQueue,
                                onClearUpcoming = onClearUpcoming,
                                onOpenSaveDialog = { showSaveQueueDialog = true }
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun DeckTabContent(
    track: Track,
    playerState: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    glowColors: ArtworkGlowColors,
    imageLoader: ImageLoader,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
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
    val nextTrack = playerState.resolvedNextIndex?.let { idx -> playerState.queue.getOrNull(idx) }
    val thenTrack = playerState.resolvedAfterIndex?.let { idx -> playerState.queue.getOrNull(idx) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        VinylArtworkStage(
            track = track,
            isPlaying = playerState.isPlaying,
            vibeActive = playerState.vibeMode,
            automixActive = playerState.automixSetActive,
            glowColors = glowColors,
            imageLoader = imageLoader,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            onTogglePlayPause = onTogglePlayPause,
            onSwipeNext = onSkipNext,
            onSwipePrevious = onSkipPrevious
        )

        Spacer(modifier = Modifier.height(20.dp))

        AnimatedContent(
            targetState = track.id,
            transitionSpec = {
                (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(130)))
            },
            label = "deckTrackMeta"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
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
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TerminalBadge(
                        text = if (track.isOfflineCached) "Offline" else "Streaming",
                        accent = if (track.isOfflineCached) colors.accentGreen else colors.accentCopperBright,
                        modifier = Modifier.testTag("hud_source_badge")
                    )
                    if (playerState.vibeMode) {
                        TerminalBadge(
                            text = "Vibe Radio",
                            accent = colors.accentCopperBright
                        )
                    } else if (playerState.isCrossfading) {
                        TerminalBadge(
                            text = "Mixing",
                            accent = colors.accentCrimson
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        DeckSeekSection(
            trackId = track.id,
            isPlaying = playerState.isPlaying,
            progressFlow = progressFlow,
            onSeekTo = onSeekTo
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Sculpted Clay Transport Console
        val playPulse = remember { Animatable(1f) }
        LaunchedEffect(playerState.isPlaying) {
            playPulse.snapTo(0.88f)
            playPulse.animateTo(
                1f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = 560f)
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportToggleButton(
                    icon = Icons.Default.Shuffle,
                    contentDescription = stringResource(R.string.shuffle_cd),
                    active = playerState.preferences.shuffleEnabled,
                    activeTint = colors.accentCrimson,
                    tag = "hud_shuffle_btn",
                    onClick = onToggleShuffle
                )
                Surface(
                    shape = CircleShape,
                    color = colors.cardElevated.copy(alpha = 0.65f)
                ) {
                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier
                            .defaultMinSize(52.dp, 52.dp)
                            .testTag("hud_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.prev_track_cd),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(82.dp)
                ) {
                    FlatTonalPulseHalo(
                        active = playerState.isPlaying,
                        color = colors.accentCrimson,
                        modifier = Modifier.size(102.dp),
                        ringCount = 2,
                        strokeWidth = 1.5.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .graphicsLayer {
                                val s = playPulse.value
                                scaleX = s
                                scaleY = s
                            }
                            .shadow(12.dp, CircleShape, ambientColor = colors.accentCrimson, spotColor = colors.accentCrimson)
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
                }
                Surface(
                    shape = CircleShape,
                    color = colors.cardElevated,
                    border = BorderStroke(1.dp, colors.borderHighlight)
                ) {
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .defaultMinSize(52.dp, 52.dp)
                            .testTag("hud_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.next_track_cd),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                val repIcon = if (playerState.preferences.repeatMode == RepeatModePref.ONE) {
                    Icons.Default.RepeatOne
                } else Icons.Default.Repeat
                TransportToggleButton(
                    icon = repIcon,
                    contentDescription = stringResource(R.string.repeat_cd),
                    active = playerState.preferences.repeatMode != RepeatModePref.OFF,
                    activeTint = colors.accentCrimson,
                    tag = "hud_repeat_btn",
                    onClick = onCycleRepeat
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Action Dock wired to real player callbacks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeckQuickAction(
                icon = Icons.Default.AutoAwesome,
                label = "Vibe",
                active = playerState.vibeMode,
                accent = colors.accentCopperBright,
                tag = "hud_action_vibe",
                onClick = onStartVibe,
                modifier = Modifier.weight(1f)
            )
            DeckQuickAction(
                icon = Icons.Default.Sync,
                label = "AutoMix",
                active = playerState.automixSetActive || playerState.preferences.automixEnabled,
                accent = colors.accentCrimson,
                tag = "hud_action_automix",
                onClick = onStartAutoMix,
                modifier = Modifier.weight(1f)
            )
            DeckQuickAction(
                icon = if (track.isOfflineCached) Icons.Default.DownloadDone else Icons.Default.Download,
                label = if (track.isOfflineCached) "Saved" else "Save",
                active = track.isOfflineCached,
                accent = colors.accentGreen,
                tag = "hud_action_download",
                onClick = onDownloadOffline,
                modifier = Modifier.weight(1f)
            )
            DeckQuickAction(
                icon = Icons.Default.Groups,
                label = "Party",
                active = false,
                accent = colors.accentCopperBright,
                tag = "hud_action_party",
                onClick = onStartParty,
                modifier = Modifier.weight(1f)
            )
        }

        if (nextTrack != null) {
            Spacer(modifier = Modifier.height(16.dp))
            ClayPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_up_next_card")
                    .tactileClickable(pressedScale = 0.985f, onClick = onJumpToNextTrack),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackArtwork(
                            model = nextTrack.artworkModel,
                            imageLoader = imageLoader,
                            contentDescription = nextTrack.title,
                            modifier = Modifier.size(46.dp),
                            cornerRadius = 8.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "UP NEXT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = colors.accentCopperBright,
                                    maxLines = 1
                                )
                                if (nextTrack.isOfflineCached) {
                                    Text(
                                        text = "· OFFLINE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentGreen,
                                        maxLines = 1
                                    )
                                }
                            }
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
                        HorizontalDivider(color = colors.borderHighlight.copy(alpha = 0.45f))
                        Spacer(modifier = Modifier.height(6.dp))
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun VinylArtworkStage(
    track: Track,
    isPlaying: Boolean,
    vibeActive: Boolean,
    automixActive: Boolean,
    glowColors: ArtworkGlowColors,
    imageLoader: ImageLoader,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onTogglePlayPause: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit
) {
    val colors = PiFlixTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Slide the vinyl disc out further while playing, tuck in smoothly when paused
    val vinylSlideFraction by animateFloatAsState(
        targetValue = if (isPlaying) 0.30f else 0.12f,
        animationSpec = MotionTokens.SheetSpring,
        label = "vinylSlide"
    )
    val sleeveScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.955f,
        animationSpec = MotionTokens.SheetSpring,
        label = "sleeveScale"
    )
    val gentleTiltSway = if (isPlaying && !reduceMotion) {
        val tiltTrans = rememberInfiniteTransition(label = "vinylTiltSway")
        val sway by tiltTrans.animateFloat(
            initialValue = -1.1f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sleeveTiltDeg"
        )
        sway
    } else {
        0f
    }

    // Continuous smooth turntable rotation that pauses in place without snapping back
    var vinylRotationDeg by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, reduceMotion) {
        if (isPlaying && !reduceMotion) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        vinylRotationDeg = (vinylRotationDeg + dtSec * 28f) % 360f
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    val swipeOffsetX = remember { Animatable(0f) }
    val swipeThresholdPx = with(density) { 86.dp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(track.id) {
                detectTapGestures(
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlayPause()
                    }
                )
            }
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = swipeOffsetX.value
                        scope.launch {
                            when {
                                current <= -swipeThresholdPx -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSwipeNext()
                                }
                                current >= swipeThresholdPx -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSwipePrevious()
                                }
                            }
                            swipeOffsetX.animateTo(
                                0f,
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 380f))
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            val next = (swipeOffsetX.value + dragAmount * 0.65f).coerceIn(-160f, 160f)
                            swipeOffsetX.snapTo(next)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val sleeveSize = (maxWidth * 0.68f).coerceAtMost(272.dp)
        val vinylSize = sleeveSize * 0.94f
        val vinylShiftDp = sleeveSize * vinylSlideFraction
        val stageShiftLeft = -(vinylShiftDp * 0.48f)

        Box(
            modifier = Modifier
                .size(width = maxWidth, height = sleeveSize + 18.dp)
                .graphicsLayer {
                    translationX = swipeOffsetX.value
                    rotationZ = (swipeOffsetX.value / 160f) * 3.5f + gentleTiltSway
                },
            contentAlignment = Alignment.Center
        ) {
            // Flat, gradient-free tonal concentric pulse rings while playing
            FlatTonalPulseHalo(
                active = isPlaying,
                color = colors.accentCrimson,
                modifier = Modifier
                    .offset(x = stageShiftLeft)
                    .size(sleeveSize + 64.dp),
                ringCount = 2,
                strokeWidth = 1.dp
            )
            // Spinning Vinyl Record Disc peeking from behind the right side of the sleeve
            Canvas(
                modifier = Modifier
                    .offset(x = stageShiftLeft + vinylShiftDp)
                    .size(vinylSize)
                    .clip(CircleShape)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f

                // Outer obsidian platter
                drawCircle(
                    color = PiFlixVinylPlatter,
                    radius = radius,
                    center = center
                )

                // Rotating micro-grooves + center label
                rotate(degrees = vinylRotationDeg, pivot = center) {
                    // Concentric pressed vinyl grooves
                    val grooveStart = radius * 0.44f
                    val grooveEnd = radius * 0.94f
                    val grooveCount = 12
                    for (i in 0 until grooveCount) {
                        val t = i.toFloat() / (grooveCount - 1)
                        val r = grooveStart + (grooveEnd - grooveStart) * t
                        drawCircle(
                            color = if (i % 3 == 0) Color.White.copy(alpha = 0.12f)
                            else Color.White.copy(alpha = 0.05f),
                            radius = r,
                            center = center,
                            style = Stroke(width = if (i == grooveCount - 1) 1.5.dp.toPx() else 0.8.dp.toPx())
                        )
                    }

                    // Inner solid crimson record label
                    val labelRadius = radius * 0.36f
                    drawCircle(
                        color = colors.accentCrimson,
                        radius = labelRadius,
                        center = center
                    )

                    // Label index notch (makes rotation unmistakably visible)
                    val notchDist = labelRadius * 0.66f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.82f),
                        radius = labelRadius * 0.10f,
                        center = Offset(
                            center.x + cos(0.0).toFloat() * notchDist,
                            center.y + sin(0.0).toFloat() * notchDist
                        )
                    )
                    drawCircle(
                        color = PiFlixVinylPlatter.copy(alpha = 0.55f),
                        radius = labelRadius * 0.72f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Stationary outer rim hairline & spindle hole
                drawCircle(
                    color = colors.accentCrimson.copy(alpha = 0.35f),
                    radius = radius - 1.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = colors.canvasBg,
                    radius = radius * 0.07f,
                    center = center
                )
            }

            // Album Sleeve in foreground with shared artwork zoom & animated track swap
            val sharedSleeveModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                with(sharedTransitionScope) {
                    Modifier.sharedElement(
                        state = rememberSharedContentState(key = "player_artwork_${track.id}"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 290f) }
                    )
                }
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .offset(x = stageShiftLeft)
                    .size(sleeveSize)
                    .then(sharedSleeveModifier)
                    .graphicsLayer {
                        scaleX = sleeveScale
                        scaleY = sleeveScale
                    }
            ) {
                AnimatedContent(
                    targetState = track.id,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(MotionTokens.ReducedFadeMs)) togetherWith
                                fadeOut(tween(MotionTokens.ReducedFadeMs))
                        } else {
                            (slideInHorizontally(MotionTokens.SheetOffsetSpring) { it / 3 } +
                                fadeIn(tween(200)) +
                                scaleIn(initialScale = 0.90f, animationSpec = MotionTokens.HeroArtSpring)) togetherWith
                                (slideOutHorizontally(MotionTokens.SheetOffsetSpring) { -it / 3 } +
                                    fadeOut(tween(150)) +
                                    scaleOut(targetScale = 0.90f, animationSpec = tween(150)))
                        }
                    },
                    label = "sleeveArtTransition",
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(12.dp),
                                    ambientColor = Color.Black,
                                    spotColor = glowColors.dominant
                                ),
                            shape = RoundedCornerShape(12.dp),
                            elevated = true
                        ) {
                            TrackArtwork(
                                model = track.artworkModel,
                                imageLoader = imageLoader,
                                contentDescription = track.title,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 12.dp
                            )
                        }

                        if (vibeActive || automixActive) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.canvasBg.copy(alpha = 0.86f),
                                border = BorderStroke(
                                    1.dp,
                                    if (vibeActive) colors.accentCopperBright else colors.accentCrimson
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (vibeActive) "VIBE" else "MIX",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp
                                    ),
                                    color = if (vibeActive) colors.accentCopperBright else colors.accentCrimson,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportToggleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeTint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val colors = PiFlixTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(48.dp, 48.dp)
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeTint else colors.textMuted,
                modifier = Modifier.size(22.dp)
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (active) activeTint else Color.Transparent)
            )
        }
    }
}

@Composable
private fun DeckQuickAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.16f) else colors.cardSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, if (active) accent else colors.borderHighlight),
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag(tag)
            .tactileClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) accent else colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeckSeekSection(
    trackId: Int,
    isPlaying: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    onSeekTo: (Long) -> Unit
) {
    val colors = PiFlixTheme.colors
    val haptic = LocalHapticFeedback.current
    val prog by progressFlow.collectAsStateWithLifecycle()
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    var showRemaining by rememberSaveable { mutableStateOf(true) }
    var lastHapticBar by remember { mutableIntStateOf(-1) }

    val durationMs = prog.durationMs.coerceAtLeast(1L)
    val currentFraction = if (scrubbing) scrubValue else {
        (prog.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val barCount = 44
    val waveform = remember(trackId) {
        val rng = Random(trackId * 31337 + 17)
        FloatArray(barCount) { idx ->
            val pos = idx.toFloat() / (barCount - 1)
            val envelope = 0.36f + 0.64f * sin(pos * PI).toFloat()
            val detail = 0.42f + 0.58f * rng.nextFloat()
            val accent = if (idx % 7 == 2 || idx % 11 == 5) 1.15f else 1f
            (envelope * detail * accent).coerceIn(0.18f, 1f)
        }
    }

    val playedColor = colors.accentCrimson

    val wavePhase: Float
    val playheadPulse: Float
    if (isPlaying && !scrubbing) {
        val waveTransition = rememberInfiniteTransition(label = "deckWaveformAnim")
        val animPhase by waveTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        )
        val animPulse by waveTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "playheadPulse"
        )
        wavePhase = animPhase
        playheadPulse = animPulse
    } else {
        wavePhase = 0f
        playheadPulse = 0f
    }

    val unplayedBarColor = remember(colors.isDark, colors.textDim) {
        colors.textDim.copy(alpha = if (colors.isDark) 0.44f else 0.32f)
    }
    val trackLineColor = remember(colors.isDark, colors.textDim) {
        colors.textDim.copy(alpha = if (colors.isDark) 0.50f else 0.40f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("hud_seek_slider")
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeekTo((frac * durationMs).toLong())
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            scrubbing = true
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scrubValue = frac
                            lastHapticBar = (frac * barCount).toInt()
                        },
                        onDragEnd = {
                            onSeekTo((scrubValue * durationMs).toLong())
                            scrubbing = false
                            lastHapticBar = -1
                        },
                        onDragCancel = {
                            scrubbing = false
                            lastHapticBar = -1
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scrubValue = frac
                            val barIdx = (frac * barCount).toInt()
                            if (barIdx != lastHapticBar) {
                                lastHapticBar = barIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val slot = w / barCount
            val barWidth = (slot * 0.56f).coerceAtLeast(2.5.dp.toPx())
            val maxBarHeight = h * (if (scrubbing) 0.90f else 0.78f)
            val playedX = currentFraction * w
            val clampedX = playedX.coerceIn(barWidth, w - barWidth)

            // Continuous horizontal center track line across full width
            drawLine(
                color = trackLineColor,
                start = Offset(0f, centerY),
                end = Offset(w, centerY),
                strokeWidth = 2.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            if (clampedX > 0f) {
                drawLine(
                    color = playedColor,
                    start = Offset(0f, centerY),
                    end = Offset(clampedX, centerY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }

            for (i in 0 until barCount) {
                val centerX = i * slot + slot / 2f
                val baseAmp = waveform[i]
                val amp = if (isPlaying && !scrubbing) {
                    val distFromHead = kotlin.math.abs((centerX - playedX) / w.coerceAtLeast(1f))
                    val proximityBoost = (1f - (distFromHead * 4.5f).coerceIn(0f, 1f)) * 0.22f
                    val wave = sin(wavePhase * 2f + i * 0.62f) * 0.14f +
                        cos(wavePhase - i * 0.35f) * 0.08f
                    (baseAmp * (1f + wave + proximityBoost * sin(wavePhase * 2f + i))).coerceIn(0.18f, 1f)
                } else {
                    baseAmp
                }
                val barHeight = (maxBarHeight * amp).coerceAtLeast(6.dp.toPx())
                val top = (h - barHeight) / 2f
                val isPlayed = centerX <= playedX
                val isPlayheadBar = scrubbing && (i == (currentFraction * (barCount - 1)).roundToInt())

                if (isPlayed) {
                    drawRoundRect(
                        color = playedColor,
                        topLeft = Offset(centerX - barWidth / 2f, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                } else {
                    drawRoundRect(
                        color = unplayedBarColor,
                        topLeft = Offset(centerX - barWidth / 2f, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                if (isPlayheadBar) {
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(centerX, centerY)
                    )
                }
            }

            // Crisp playhead marker needle + live breathing glow while playing
            if (isPlaying && !scrubbing) {
                drawCircle(
                    color = colors.accentCrimson.copy(alpha = 0.30f * (1f - playheadPulse * 0.6f)),
                    radius = (6.dp + 5.dp * playheadPulse).toPx(),
                    center = Offset(clampedX, centerY)
                )
            }
            drawLine(
                color = if (scrubbing) Color.White else colors.accentCrimson,
                start = Offset(clampedX, h * 0.08f),
                end = Offset(clampedX, h * 0.92f),
                strokeWidth = if (scrubbing) 2.5.dp.toPx() else 2.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawCircle(
                color = colors.accentCrimson,
                radius = if (scrubbing) 5.dp.toPx() else 3.5.dp.toPx(),
                center = Offset(clampedX, centerY)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val displayPosMs = if (scrubbing) (scrubValue * durationMs).toLong() else prog.positionMs
            val remainingMs = (prog.durationMs - displayPosMs).coerceAtLeast(0L)

            Text(
                text = formatDurationMs(displayPosMs),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (scrubbing) colors.accentCrimson else colors.textMuted
            )

            if (isPlaying && !scrubbing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedEqualizerBars(color = colors.accentCrimson, modifier = Modifier.height(12.dp))
                    Text(
                        text = "PLAYING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textDim
                    )
                }
            } else {
                Text(
                    text = if (scrubbing) "SEEKING" else "PAUSED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (scrubbing) colors.accentCopperBright else colors.textDim
                )
            }

            Text(
                text = if (showRemaining && prog.durationMs > 0L) {
                    "-${formatDurationMs(remainingMs)}"
                } else {
                    formatDurationMs(prog.durationMs)
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showRemaining = !showRemaining }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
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
            .padding(top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Blended compact track & lyrics status bar matching Queue and Audio tabs
        ClayPanel(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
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

                if (lyrics?.found == true) {
                    TerminalBadge(
                        text = stringResource(
                            if (lyrics.synced) R.string.lyrics_status_synced else R.string.lyrics_status_plain
                        ),
                        accent = if (lyrics.synced) colors.accentGreen else colors.accentCopperBright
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
                            modifier = Modifier.size(22.dp)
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
                            val srcSuffix = lyrics.source?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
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
                    }
                }
            }
        }

        // Blended rounded lyrics card viewport sharing the Now Playing ambient backdrop
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.cardSurface.copy(alpha = if (colors.isDark) 0.72f else 0.80f),
            border = BorderStroke(0.75.dp, colors.borderHighlight.copy(alpha = 0.65f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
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

                        itemsIndexed(lines, key = { idx, _ -> "lyric_$idx" }, contentType = { _, _ -> "lyric_line" }) { idx, line ->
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
        }

        // Minimal bottom transport blended cleanly inside a ClayPanel card
        ClayPanel(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevated = true
        ) {
            LyricsMinimalTransportBar(
                progressFlow = progressFlow,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering,
                onSeekToMs = onSeekToMs,
                onTogglePlayPause = onTogglePlayPause
            )
        }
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            itemsIndexed(playerState.queue, key = { idx, t -> "${idx}_${t.id}" }, contentType = { _, _ -> "queue_track_row" }) { idx, item ->
                val isCurrent = idx == playerState.currentIndex
                val isNext = idx == playerState.resolvedNextIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isCurrent) colors.cardElevated.copy(alpha = 0.6f) else Color.Transparent
                        )
                        .testTag("queue_row_$idx")
                        .clickable { onJumpTo(idx) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            model = item.artworkModel,
                            imageLoader = imageLoader,
                            contentDescription = item.title,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 6.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isCurrent) colors.accentCrimson else colors.textPrimary,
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
                                color = if (isNext) colors.accentCrimson else colors.textMuted,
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
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { if (idx < playerState.queue.lastIndex) onMoveItem(idx, idx + 1) },
                                modifier = Modifier.defaultMinSize(44.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onRemoveItem(idx) },
                                modifier = Modifier.defaultMinSize(44.dp, 48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (!isCurrent) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp),
                            thickness = 0.5.dp,
                            color = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.55f else 0.40f)
                        )
                    }
                }
            }
        }
    }
}

