package com.example.ui.components

import android.os.Build
import com.example.LocalPerformanceTier
import com.example.PerformanceTier
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.DownloadProgress
import com.example.domain.model.Track
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PiFlixTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

fun formatDuration(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0L)
    val mins = total / 60L
    val secs = total % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatDurationMs(ms: Long): String = formatDuration(ms / 1000.0)

/**
 * Immediate (< 16ms) tactile spring press feedback without layout shifts.
 */
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.968f,
    onClick: () -> Unit
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = MotionTokens.TactileSpring,
        label = "tactileScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Crossfades stateful icons (Play/Pause, Favorite/Unfavorite) with scale and subtle motion blur.
 */
@Composable
fun <T> BlurredIconSwap(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "iconSwap",
    content: @Composable (T) -> Unit
) {
    val perfTier = LocalPerformanceTier.current
    val useBlur = perfTier != PerformanceTier.LOW && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f)
                )) togetherWith
                (fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                    scaleOut(targetScale = 0.72f, animationSpec = tween(120, easing = FastOutSlowInEasing)))
        },
        label = label
    ) { state ->
        val blurModifier = if (useBlur) {
            val blurRadius by transition.animateDp(
                transitionSpec = { tween(180, easing = FastOutSlowInEasing) },
                label = "iconSwapBlur"
            ) { enterExit ->
                if (enterExit == EnterExitState.Visible) 0.dp else 4.dp
            }
            if (blurRadius > 0.2.dp) {
                Modifier.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
            } else {
                Modifier
            }
        } else {
            Modifier
        }
        Box(modifier = blurModifier, contentAlignment = Alignment.Center) {
            content(state)
        }
    }
}

@Composable
fun rememberShimmerBrush(staggerIndex: Int = 0): Brush {
    return rememberStaggeredShimmerBrush(staggerIndex)
}

@Composable
fun TrackRowSkeleton(modifier: Modifier = Modifier, index: Int = 0) {
    val colors = PiFlixTheme.colors
    val shimmer = rememberShimmerBrush(index)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmer)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmer)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(shimmer)
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 94.dp),
            thickness = 0.5.dp,
            color = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.55f else 0.40f)
        )
    }
}

@Composable
fun CarouselCardSkeleton(modifier: Modifier = Modifier, index: Int = 0) {
    val shimmer = rememberShimmerBrush(index)
    Column(modifier = modifier.width(156.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(shimmer)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(13.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmer)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmer)
        )
    }
}

@Composable
fun StatsCardSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerBrush()
    ClayPanel(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmer)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmer)
            )
        }
    }
}

@Composable
fun AnimatedEntranceItem(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (index > 0) delay(index.coerceAtMost(6) * 28L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = MotionTokens.EntranceSpring
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            if (!reduceMotion) {
                translationY = (1f - p) * 20f
                val s = 0.985f + 0.015f * p
                scaleX = s
                scaleY = s
            }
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
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        Row(
            modifier = modifier.height(16.dp),
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            listOf(0.55f, 0.90f, 0.65f).forEach { level ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height((14f * level).dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        return
    }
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
    shape: Shape = RoundedCornerShape(14.dp),
    elevated: Boolean = false,
    accentLeftBar: Boolean = false,
    accentBarColor: Color = PiFlixTheme.colors.accentCrimson,
    content: @Composable () -> Unit
) {
    val colors = PiFlixTheme.colors
    val perfTier = LocalPerformanceTier.current
    val isLowTier = perfTier == PerformanceTier.LOW

    val containerColor = if (elevated) colors.cardElevated else colors.cardSurface
    val hairlineTint = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.72f else 0.55f)

    val baseModifier = if (elevated && !isLowTier) {
        modifier.shadow(
            elevation = if (colors.isDark) 4.dp else 3.dp,
            shape = shape,
            ambientColor = colors.borderShadow,
            spotColor = colors.borderShadow
        )
    } else {
        modifier
    }

    Box(
        modifier = baseModifier
            .clip(shape)
            .background(containerColor)
            .drawWithContent {
                drawContent()
                if (accentLeftBar) {
                    drawRect(
                        color = accentBarColor,
                        topLeft = Offset.Zero,
                        size = Size(width = 3.dp.toPx(), height = size.height)
                    )
                }
            }
            .border(width = 0.75.dp, color = hairlineTint, shape = shape)
    ) {
        content()
    }
}

@Composable
fun ClayInsetBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    content: @Composable () -> Unit
) {
    val colors = PiFlixTheme.colors
    val hairlineTint = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.65f else 0.50f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.backgroundDeep)
            .border(width = 0.75.dp, color = hairlineTint, shape = shape)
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
    val knobFraction by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f),
        label = "themeKnobFraction"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .semantics { contentDescription = cd }
            .testTag("theme_switch")
            .tactileClickable(pressedScale = 0.94f, onClick = onToggle),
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
                        .align(Alignment.CenterStart)
                        .size(22.dp)
                        .graphicsLayer {
                            val clamped = knobFraction.coerceIn(0f, 1f)
                            val travelStretch = sin(clamped * PI).toFloat()
                            translationX = knobFraction * 26.dp.toPx()
                            scaleX = 1f + 0.28f * travelStretch
                            scaleY = 1f - 0.14f * travelStretch
                        }
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            if (isDark) colors.accentCopperBright else colors.accentCrimson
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
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(200, easing = FastOutSlowInEasing))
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
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.cardSurface,
                border = BorderStroke(0.75.dp, colors.borderHighlight.copy(alpha = 0.6f)),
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
                        text = stringResource(R.string.skip_intro),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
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
    val colors = PiFlixTheme.colors
    val bg = if (filled) accent else accent.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
    val fg = if (filled) Color.White else accent
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TrackArtwork(
    model: String?,
    imageLoader: ImageLoader,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    decodeSizePx: Int = 360
) {
    val colors = PiFlixTheme.colors
    val context = LocalContext.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val hairline = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.45f else 0.35f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.backgroundDeep)
            .border(0.5.dp, hairline, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = colors.textDim,
            modifier = Modifier.size(22.dp)
        )
        if (!model.isNullOrBlank()) {
            val request = remember(model, context, decodeSizePx) {
                ImageRequest.Builder(context)
                    .data(model)
                    .size(decodeSizePx)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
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
    cornerRadius: Dp = 10.dp
) {
    val colors = PiFlixTheme.colors
    val context = LocalContext.current
    val hairline = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.45f else 0.35f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.backgroundDeep)
            .border(0.5.dp, hairline, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (posters.isEmpty()) {
            Icon(
                imageVector = Icons.Default.Album,
                contentDescription = null,
                tint = colors.accentCrimson,
                modifier = Modifier.size(34.dp)
            )
        } else if (posters.size < 4) {
            val request = remember(posters.first(), context) {
                ImageRequest.Builder(context)
                    .data(posters.first())
                    .size(360)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = remember(posters[0], context) {
                            ImageRequest.Builder(context).data(posters[0]).size(200).crossfade(false).build()
                        },
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                    AsyncImage(
                        model = remember(posters[1], context) {
                            ImageRequest.Builder(context).data(posters[1]).size(200).crossfade(false).build()
                        },
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                }
                Row(modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = remember(posters[2], context) {
                            ImageRequest.Builder(context).data(posters[2]).size(200).crossfade(false).build()
                        },
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                    AsyncImage(
                        model = remember(posters[3], context) {
                            ImageRequest.Builder(context).data(posters[3]).size(200).crossfade(false).build()
                        },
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
    modifier: Modifier = Modifier,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeAddToQueue: (() -> Unit)? = null
) {
    val colors = PiFlixTheme.colors
    val titleColor = if (isPlayingCurrent) colors.accentCrimson else colors.textPrimary
    val artistColor = colors.textMuted
    val dividerColor = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.55f else 0.40f)

    val rowCard: @Composable (Modifier) -> Unit = { cardModifier ->
        Column(
            modifier = cardModifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isPlayingCurrent) {
                        if (colors.isDark) colors.cardElevated.copy(alpha = 0.65f) else colors.cardSurface
                    } else {
                        Color.Transparent
                    }
                )
                .testTag("track_row_${track.id}")
                .tactileClickable(pressedScale = 0.985f, onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.width(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlayingCurrent) {
                        AnimatedEqualizerBars(color = colors.accentCrimson)
                    } else {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = colors.textDim
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                TrackArtwork(
                    model = track.artworkModel,
                    imageLoader = imageLoader,
                    contentDescription = track.title,
                    modifier = Modifier.size(48.dp),
                    cornerRadius = 6.dp,
                    decodeSizePx = 144
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = if (isPlayingCurrent) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = artistColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (track.durationSec > 0.0) {
                            Text(
                                text = " · ${formatDuration(track.durationSec)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp
                                ),
                                color = colors.textDim,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                if (isFavorite) {
                    HeartBurstContainer(
                        isFavorite = true,
                        accentColor = colors.accentCrimson,
                        burstSize = 28.dp,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = colors.accentCrimson,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (downloadProgress != null && !downloadProgress.isCompleted && !downloadProgress.isFailed) {
                    CircularProgressIndicator(
                        progress = { downloadProgress.progress },
                        modifier = Modifier.padding(end = 4.dp).size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.accentGreen
                    )
                } else if (track.isOfflineCached) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Saved offline",
                        tint = colors.accentGreen,
                        modifier = Modifier.padding(end = 4.dp).size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .testTag("track_more_${track.id}")
                        .tactileClickable(pressedScale = 0.90f, onClick = onMoreClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = stringResource(R.string.track_options_cd),
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (!isPlayingCurrent) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 94.dp),
                    thickness = 0.5.dp,
                    color = dividerColor
                )
            }
        }
    }

    if (onSwipePlayNext == null && onSwipeAddToQueue == null) {
        rowCard(modifier)
        return
    }

    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val offsetX = remember(track.id) { Animatable(0f) }
    val thresholdPx = with(density) { 74.dp.toPx() }
    val maxDragPx = with(density) { 128.dp.toPx() }
    var crossedThreshold by remember(track.id) { mutableStateOf(false) }

    val swipingRight = offsetX.value > 2f
    val swipingLeft = offsetX.value < -2f
    val progress = (kotlin.math.abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxWidth()) {
        if (swipingRight || swipingLeft) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when {
                            swipingRight -> colors.accentCrimson.copy(alpha = 0.25f + 0.70f * progress)
                            else -> colors.accentGreen.copy(alpha = 0.25f + 0.70f * progress)
                        }
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = if (swipingRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        val pop = if (crossedThreshold) 1.09f else (0.84f + 0.16f * progress)
                        scaleX = pop
                        scaleY = pop
                        alpha = (0.38f + 0.62f * progress)
                    }
                ) {
                    if (swipingRight) {
                        Icon(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.swipe_play_next),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.swipe_add_queue),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        rowCard(
            Modifier
                .graphicsLayer { translationX = offsetX.value }
                .pointerInput(track.id, onSwipePlayNext, onSwipeAddToQueue) {
                    detectHorizontalDragGestures(
                        onDragStart = { crossedThreshold = false },
                        onDragEnd = {
                            val current = offsetX.value
                            scope.launch {
                                when {
                                    current >= thresholdPx && onSwipePlayNext != null -> onSwipePlayNext()
                                    current <= -thresholdPx && onSwipeAddToQueue != null -> onSwipeAddToQueue()
                                }
                                offsetX.animateTo(
                                    0f,
                                    animationSpec = MotionTokens.SwipeSpring
                                )
                            }
                            crossedThreshold = false
                        },
                        onDragCancel = {
                            crossedThreshold = false
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    animationSpec = MotionTokens.SwipeSpring
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            val candidate = offsetX.value + dragAmount
                            val allowedMin = if (onSwipeAddToQueue != null) -maxDragPx else 0f
                            val allowedMax = if (onSwipePlayNext != null) maxDragPx else 0f
                            val clamped = candidate.coerceIn(allowedMin, allowedMax)
                            if (clamped != offsetX.value) {
                                change.consume()
                                val nowCrossed = kotlin.math.abs(clamped) >= thresholdPx
                                if (nowCrossed && !crossedThreshold) {
                                    haptic.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                    )
                                }
                                crossedThreshold = nowCrossed
                                scope.launch { offsetX.snapTo(clamped) }
                            }
                        }
                    )
                }
        )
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
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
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

/**
 * 100% opaque segmented pill track with a GPU-drawn elastic sliding crimson capsule,
 * matching the feel of the FloatingPillNavigationBar across Player tabs and Stats/Party toggle.
 */
@Composable
fun ElasticSegmentedPill(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "seg_pill",
    testTags: List<String>? = null
) {
    val colors = PiFlixTheme.colors
    val count = labels.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val unit = 1f / count.toFloat()

    val leftFrac = remember { Animatable(safeIndex * unit) }
    val rightFrac = remember { Animatable((safeIndex + 1) * unit) }
    val pulseY = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(safeIndex, count) {
        val targetLeft = safeIndex * unit
        val targetRight = targetLeft + unit
        if (!initialized) {
            leftFrac.snapTo(targetLeft)
            rightFrac.snapTo(targetRight)
            pulseY.snapTo(1f)
            initialized = true
        } else {
            val movingRight = targetLeft >= leftFrac.value
            val leadingSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 540f)
            val trailingSpec = spring<Float>(dampingRatio = 0.68f, stiffness = 290f)
            launch {
                leftFrac.animateTo(
                    targetLeft,
                    animationSpec = if (movingRight) trailingSpec else leadingSpec
                )
            }
            launch {
                rightFrac.animateTo(
                    targetRight,
                    animationSpec = if (movingRight) leadingSpec else trailingSpec
                )
            }
            launch {
                pulseY.snapTo(0.90f)
                pulseY.animateTo(
                    1f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f)
                )
            }
        }
    }

    val pillColor = colors.accentCrimson

    Surface(
        shape = CircleShape,
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.borderHighlight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .drawBehind {
                    val leftPx = leftFrac.value.coerceIn(0f, 1f) * size.width
                    val rightPx = rightFrac.value.coerceIn(0f, 1f) * size.width
                    val drawW = (rightPx - leftPx).coerceAtLeast(0f)
                    if (drawW > 2f) {
                        val drawH = (size.height * pulseY.value).coerceAtLeast(4f)
                        val topPx = (size.height - drawH) * 0.5f
                        val radius = drawH * 0.5f
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(leftPx, topPx),
                            size = Size(drawW, drawH),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, label ->
                val isSelected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else colors.textMuted,
                    animationSpec = tween(160),
                    label = "segPillText"
                )
                val tag = testTags?.getOrNull(idx) ?: "${tagPrefix}_$idx"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .testTag(tag)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

