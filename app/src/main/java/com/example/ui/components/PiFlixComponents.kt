package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.DownloadProgress
import com.example.domain.model.Track
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PiFlixTheme
import kotlinx.coroutines.delay
import java.util.Locale

fun formatDuration(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0L)
    val mins = total / 60L
    val secs = total % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatDurationMs(ms: Long): String = formatDuration(ms / 1000.0)

@Composable
fun AnimatedEntranceItem(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(7) * 32L))
        visible = true
    }
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "entranceAlpha"
    )
    val offsetY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "entranceOffsetY"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = offsetY
        }
    ) {
        content()
    }
}

@Composable
fun AnimatedEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eqBars")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq3"
    )
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { level ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14f * level).dp.coerceAtLeast(4.dp))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun PiFlixWordmark(
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
    tint: Color = PiFlixTheme.colors.wordmarkTint
) {
    Image(
        painter = painterResource(id = R.drawable.piflix_wordmark_mask),
        contentDescription = stringResource(id = R.string.app_name),
        colorFilter = ColorFilter.tint(tint),
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height)
    )
}

@Composable
fun ClayPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    accentLeftBar: Boolean = false,
    accentBarColor: Color = PiFlixTheme.colors.accentCrimson,
    content: @Composable () -> Unit
) {
    val colors = PiFlixTheme.colors
    val containerColor = if (elevated) colors.cardElevated else colors.cardSurface
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            colors.borderHighlight,
            colors.borderHighlight.copy(alpha = 0.18f),
            colors.borderShadow
        )
    )
    Box(
        modifier = modifier
            .shadow(
                elevation = if (elevated) {
                    if (colors.isDark) 14.dp else 11.dp
                } else {
                    if (colors.isDark) 9.dp else 7.dp
                },
                shape = shape,
                ambientColor = colors.borderShadow,
                spotColor = colors.borderShadow
            )
            .clip(shape)
            .background(containerColor)
            .drawWithContent {
                drawContent()
                if (accentLeftBar) {
                    drawRect(
                        color = accentBarColor,
                        topLeft = Offset.Zero,
                        size = Size(width = 4.dp.toPx(), height = size.height)
                    )
                }
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    ) {
        content()
    }
}

@Composable
fun ClayInsetBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    content: @Composable () -> Unit
) {
    val colors = PiFlixTheme.colors
    val insetBorder = Brush.linearGradient(
        colors = listOf(
            colors.borderShadow.copy(alpha = 0.55f),
            colors.borderHighlight.copy(alpha = 0.50f)
        )
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.backgroundDeep)
            .border(width = 1.dp, brush = insetBorder, shape = shape)
    ) {
        content()
    }
}

@Composable
fun PiFlixThemeSwitch(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    val cd = stringResource(R.string.toggle_theme_cd)
    val knobOffset by animateDpAsState(
        targetValue = if (isDark) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "themeKnob"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .semantics { contentDescription = cd }
            .testTag("theme_switch")
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        ClayInsetBox(
            modifier = Modifier
                .width(56.dp)
                .height(30.dp),
            shape = CircleShape
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                Text(
                    text = "☼",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!isDark) colors.accentCrimson else colors.textDim,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp)
                )
                Text(
                    text = "☾",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) colors.accentCopperBright else colors.textDim,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .offset(x = knobOffset)
                        .align(Alignment.CenterStart)
                        .size(22.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(colors.accentCopperBright, colors.accentCopper)
                                } else {
                                    listOf(colors.accentCrimson, colors.accentCopper)
                                }
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                )
            }
        }
    }
}

@Composable
fun PiFlixIntroSplash(
    visible: Boolean,
    onFinish: () -> Unit
) {
    val colors = PiFlixTheme.colors
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            alpha.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
            scale.animateTo(1.0f, animationSpec = tween(520, easing = FastOutSlowInEasing))
            delay(900L)
            onFinish()
        }
    }

    val shimmerTransition = rememberInfiniteTransition(label = "introShimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(340))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.splashBg)
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .scale(scale.value)
                    .alpha(alpha.value),
                contentAlignment = Alignment.Center
            ) {
                PiFlixWordmark(
                    height = 68.dp,
                    tint = colors.splashLogo
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    colors.splashBg.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = Offset(shimmerX * 420f - 80f, 0f),
                                end = Offset(shimmerX * 420f + 80f, 180f)
                            )
                        )
                )
            }

            Surface(
                shape = CircleShape,
                color = colors.splashLogo.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, colors.splashLogo.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                    .testTag("skip_intro_button")
                    .clickable(onClick = onFinish)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "[ ${stringResource(R.string.skip_intro).uppercase(Locale.US)} ]",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.splashLogo
                    )
                }
            }
        }
    }
}

@Composable
fun TerminalBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = PiFlixTheme.colors.accentCrimson,
    filled: Boolean = false,
    maxLines: Int = 1
) {
    val bg = if (filled) accent else accent.copy(alpha = 0.13f)
    val fg = if (filled) Color.White else accent
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = if (filled) null else BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TrackArtwork(
    model: String?,
    imageLoader: ImageLoader,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val colors = PiFlixTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.backgroundDeep)
            .border(1.dp, colors.borderHighlight, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = colors.textMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(24.dp)
        )
        if (!model.isNullOrBlank()) {
            AsyncImage(
                model = model,
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun CollageArtwork(
    posters: List<String>,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    val colors = PiFlixTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.backgroundDeep)
            .border(1.dp, colors.borderHighlight, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (posters.isEmpty()) {
            Icon(
                imageVector = Icons.Default.Album,
                contentDescription = null,
                tint = colors.accentCrimson.copy(alpha = 0.65f),
                modifier = Modifier.size(34.dp)
            )
        } else if (posters.size < 4) {
            AsyncImage(
                model = posters.first(),
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = posters[0],
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                    AsyncImage(
                        model = posters[1],
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                }
                Row(modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = posters[2],
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                    AsyncImage(
                        model = posters[3],
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun TrackRowItem(
    index: Int,
    track: Track,
    isPlayingCurrent: Boolean,
    isFavorite: Boolean,
    downloadProgress: DownloadProgress?,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "trackRowScale"
    )
    val titleColor by animateColorAsState(
        targetValue = colors.textPrimary,
        animationSpec = tween(220),
        label = "trackTitleColor"
    )
    val artistColor by animateColorAsState(
        targetValue = if (isPlayingCurrent) colors.accentCrimson else colors.textMuted,
        animationSpec = tween(220),
        label = "trackArtistColor"
    )

    ClayPanel(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("track_row_${track.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        elevated = isPlayingCurrent,
        accentLeftBar = isPlayingCurrent,
        accentBarColor = colors.accentCrimson
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isPlayingCurrent) {
                        colors.accentCrimson.copy(alpha = if (colors.isDark) 0.10f else 0.06f)
                    } else {
                        Color.Transparent
                    }
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(26.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isPlayingCurrent) {
                    AnimatedEqualizerBars(color = colors.accentCrimson)
                } else {
                    Text(
                        text = String.format(Locale.US, "%02d", index + 1),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textMuted
                    )
                }
            }
            TrackArtwork(
                model = track.artworkModel,
                imageLoader = imageLoader,
                contentDescription = track.title,
                modifier = Modifier.size(48.dp),
                cornerRadius = 11.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = artistColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track.durationSec > 0.0) {
                        Text(
                            text = " · ${formatDuration(track.durationSec)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = colors.textDim,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = colors.accentCrimson,
                    modifier = Modifier.padding(end = 4.dp).size(15.dp)
                )
            }
            if (downloadProgress != null && !downloadProgress.isCompleted && !downloadProgress.isFailed) {
                CircularProgressIndicator(
                    progress = { downloadProgress.progress },
                    modifier = Modifier.padding(end = 4.dp).size(17.dp),
                    strokeWidth = 2.dp,
                    color = colors.accentGreen
                )
            } else if (track.isOfflineCached) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Saved offline",
                    tint = colors.accentGreen,
                    modifier = Modifier.padding(end = 4.dp).size(15.dp)
                )
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 42.dp, minHeight = 44.dp)
                    .testTag("track_more_${track.id}")
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                ClayInsetBox(shape = RoundedCornerShape(10.dp)) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = stringResource(R.string.track_options_cd),
                        tint = colors.textMuted,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                            .size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: Track,
    isFavorite: Boolean,
    showRemoveFromPlaylist: Boolean,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartVibe: () -> Unit,
    onStartAutoMix: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleOffline: () -> Unit,
    onStartWatchParty: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    val colors = PiFlixTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.panelSurface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackArtwork(
                    model = track.artworkModel,
                    imageLoader = imageLoader,
                    contentDescription = track.title,
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (track.album.isNotBlank()) "${track.artist} · ${track.album}" else track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.borderHighlight)
            Spacer(modifier = Modifier.height(8.dp))

            SheetActionItem(Icons.Default.PlayArrow, stringResource(R.string.action_play_now), "sheet_play_now") {
                onPlayNow(); onDismiss()
            }
            SheetActionItem(Icons.Default.PlaylistPlay, stringResource(R.string.action_play_next), "sheet_play_next") {
                onPlayNext(); onDismiss()
            }
            SheetActionItem(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.action_add_queue), "sheet_add_queue") {
                onAddToQueue(); onDismiss()
            }
            SheetActionItem(Icons.Default.AutoAwesome, stringResource(R.string.action_start_vibe), "sheet_start_vibe", accent = colors.accentCopperBright) {
                onStartVibe(); onDismiss()
            }
            SheetActionItem(Icons.Default.GraphicEq, stringResource(R.string.action_start_automix), "sheet_start_automix", accent = colors.accentCrimson) {
                onStartAutoMix(); onDismiss()
            }
            SheetActionItem(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = stringResource(if (isFavorite) R.string.action_toggle_favorite_remove else R.string.action_toggle_favorite_add),
                tag = "sheet_toggle_fav",
                accent = if (isFavorite) colors.accentCrimson else colors.textPrimary
            ) {
                onToggleFavorite(); onDismiss()
            }
            SheetActionItem(Icons.AutoMirrored.Filled.PlaylistAdd, stringResource(R.string.action_add_to_playlist), "sheet_add_playlist") {
                onAddToPlaylist(); onDismiss()
            }
            SheetActionItem(
                icon = if (track.isOfflineCached) Icons.Default.DeleteOutline else Icons.Default.Download,
                label = stringResource(if (track.isOfflineCached) R.string.action_remove_offline else R.string.action_download_offline),
                tag = "sheet_toggle_offline",
                accent = if (track.isOfflineCached) colors.accentGreen else colors.textPrimary
            ) {
                onToggleOffline(); onDismiss()
            }
            SheetActionItem(Icons.Default.Groups, stringResource(R.string.action_start_party), "sheet_start_party") {
                onStartWatchParty(); onDismiss()
            }
            if (showRemoveFromPlaylist && onRemoveFromPlaylist != null) {
                SheetActionItem(
                    icon = Icons.Default.DeleteOutline,
                    label = stringResource(R.string.remove_from_playlist),
                    tag = "sheet_remove_from_playlist",
                    accent = colors.accentCrimson
                ) {
                    onRemoveFromPlaylist(); onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    tag: String,
    accent: Color = PiFlixTheme.colors.textPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = accent
        )
    }
}
