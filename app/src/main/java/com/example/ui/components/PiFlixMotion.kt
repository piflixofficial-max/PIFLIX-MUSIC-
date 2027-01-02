package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PiFlixTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Centralized Apple Music-inspired silk spring physics for Pflix Music.
 * Keeps motion cohesive across sheets, navigation, artwork zoom, and micro-interactions.
 */
object MotionTokens {
    val SheetSpring: SpringSpec<Float> = spring(dampingRatio = 0.84f, stiffness = 300f)
    val SheetOffsetSpring: SpringSpec<IntOffset> = spring(dampingRatio = 0.84f, stiffness = 300f)
    val HeroArtSpring: SpringSpec<Float> = spring(dampingRatio = 0.82f, stiffness = 290f)
    val NavSpring: SpringSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 360f)
    val NavOffsetSpring: SpringSpec<IntOffset> = spring(dampingRatio = 0.86f, stiffness = 360f)
    val EntranceSpring: SpringSpec<Float> = spring(dampingRatio = 0.84f, stiffness = 380f)
    val TactileSpring: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 620f)
    val PopSpring: SpringSpec<Float> = spring(dampingRatio = 0.56f, stiffness = 480f)
    val SwipeSpring: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 440f)
    const val ReducedFadeMs: Int = 120
    const val QuickFadeMs: Int = 180
}

/**
 * Composition local communicating whether the user has system reduce-motion enabled
 * (Settings.Global.ANIMATOR_DURATION_SCALE == 0f).
 */
val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0.01f
        } catch (_: Throwable) {
            false
        }
    }
}

/**
 * Smooth, GPU-only staggered flat tonal opacity pulse (100% gradient-free).
 * Adjacent skeleton rows shimmer in a calm vertical wave rather than blinking together.
 */
@Composable
fun rememberStaggeredShimmerBrush(staggerIndex: Int = 0): SolidColor {
    val colors = PiFlixTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val base = colors.cardElevated
    if (reduceMotion) {
        return SolidColor(base.copy(alpha = 0.72f))
    }
    val transition = rememberInfiniteTransition(label = "staggeredFlatShimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerPhase"
    )
    val wave = (sin(phase - staggerIndex * 0.55f) + 1f) * 0.5f
    val alpha = 0.42f + 0.52f * wave
    return SolidColor(base.copy(alpha = alpha))
}

/**
 * Applies a calm, GPU-only scroll-linked parallax shift and subtle fade to hero/header blocks
 * inside a [LazyListState]. Locked flat at 0 when reduce-motion is enabled.
 */
@Composable
fun Modifier.editorialParallax(
    listState: LazyListState,
    factor: Float = 0.24f,
    fadeOutDistancePx: Float = 420f
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) return this
    return this.graphicsLayer {
        if (listState.firstVisibleItemIndex == 0) {
            val scrollY = listState.firstVisibleItemScrollOffset.toFloat()
            translationY = scrollY * factor
            if (fadeOutDistancePx > 0f) {
                val frac = (scrollY / fadeOutDistancePx).coerceIn(0f, 1f)
                alpha = 1f - frac * 0.42f
            }
        } else {
            translationY = 0f
            alpha = 1f
        }
    }
}

/**
 * Gentle ambient breathing wrapper for empty-state artwork/icons.
 * Automatically pauses when system reduce-motion is enabled.
 */
@Composable
fun AmbientBreathingBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        Box(modifier = modifier, contentAlignment = Alignment.Center, content = content)
        return
    }
    val transition = rememberInfiniteTransition(label = "emptyBreathing")
    val scale by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathAlpha"
    )
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        },
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Flat, gradient-free expanding concentric ring pulse halo rendered behind active artwork or
 * play controls while audio plays.
 */
@Composable
fun FlatTonalPulseHalo(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    ringCount: Int = 2,
    strokeWidth: Dp = 1.25.dp
) {
    val reduceMotion = LocalReduceMotion.current
    if (!active || reduceMotion) return

    val transition = rememberInfiniteTransition(label = "tonalPulseHalo")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val minR = size.minDimension * 0.36f
        val maxR = size.minDimension * 0.52f
        val strokePx = strokeWidth.toPx()

        for (i in 0 until ringCount) {
            val offset = i.toFloat() / ringCount.coerceAtLeast(1)
            val t = (progress + offset) % 1f
            val radius = minR + (maxR - minR) * t
            val alpha = (1f - t) * (1f - t) * 0.30f
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Wraps a favorite heart control and emits a delicate flat expanding ring + radial dot burst
 * whenever [isFavorite] transitions from false to true.
 */
@Composable
fun HeartBurstContainer(
    isFavorite: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    burstSize: Dp = 56.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var wasFav by remember { mutableStateOf(isFavorite) }
    var burstTicket by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isFavorite) {
        if (isFavorite && !wasFav && !reduceMotion) {
            burstTicket += 1
        }
        wasFav = isFavorite
    }

    LaunchedEffect(burstTicket) {
        if (burstTicket > 0 && !reduceMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (burstTicket > 0 && progress.value > 0f && progress.value < 1f && !reduceMotion) {
            val p = progress.value
            Canvas(modifier = Modifier.size(burstSize)) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val maxR = size.minDimension * 0.48f

                // Flat expanding ring
                drawCircle(
                    color = accentColor.copy(alpha = (1f - p) * 0.55f),
                    radius = maxR * (0.28f + 0.72f * p),
                    center = center,
                    style = Stroke(width = (2.2f * (1f - p) + 0.6f).dp.toPx())
                )

                // 6 subtle radial particles (flat solid dots, no gradients)
                val dotCount = 6
                val dotR = (2.4f * (1f - p * 0.65f)).dp.toPx()
                for (i in 0 until dotCount) {
                    val angle = (i * 60.0 - 90.0) * (PI / 180.0)
                    val dist = maxR * (0.35f + 0.65f * p)
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - p) * 0.85f),
                        radius = dotR,
                        center = Offset(
                            x = center.x + (cos(angle) * dist).toFloat(),
                            y = center.y + (sin(angle) * dist).toFloat()
                        )
                    )
                }
            }
        }
        content()
    }
}

/**
 * Utility modifier for subtle full-screen depth scale-back while a fluid modal sheet expands.
 */
fun Modifier.sheetBackdropDepth(expansionProgress: Float, reduceMotion: Boolean): Modifier =
    this.graphicsLayer {
        val p = if (reduceMotion) 0f else expansionProgress.coerceIn(0f, 1f)
        val scale = 1f - 0.055f * p
        scaleX = scale
        scaleY = scale
        alpha = 1f - 0.14f * p
    }
