package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PiFlixTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class PillTabSpec(
    val index: Int,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val tag: String,
    val shortcuts: List<QuickMenuAction>
)

data class QuickMenuAction(
    val title: String,
    val subtitle: String = "",
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

/**
 * Tracks vertical scroll direction of a [LazyListState] so the floating bottom pill
 * shrinks cleanly when scrolling down and restores when scrolling up or near the top.
 */
@Composable
fun rememberScrollCondenseState(listState: LazyListState): Boolean {
    var condensed by remember(listState) { mutableStateOf(false) }
    var lastIndex by remember(listState) { mutableIntStateOf(0) }
    var lastOffset by remember(listState) { mutableIntStateOf(0) }

    val firstIndex by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex } }
    val firstOffset by remember(listState) { derivedStateOf { listState.firstVisibleItemScrollOffset } }

    LaunchedEffect(firstIndex, firstOffset) {
        if (firstIndex == 0 && firstOffset < 36) {
            condensed = false
        } else {
            val delta = (firstIndex - lastIndex) * 400 + (firstOffset - lastOffset)
            if (delta > 16) {
                condensed = true
            } else if (delta < -14) {
                condensed = false
            }
        }
        lastIndex = firstIndex
        lastOffset = firstOffset
    }
    return condensed
}

/**
 * Pattern #9 (Collapsing title) + drawer trigger for #7 (Push-over drawer).
 * Pinned top bar that reveals a compact title + status badge as the large editorial title scrolls up.
 */
@Composable
fun CollapsingTopChrome(
    compactTitle: String,
    listState: LazyListState,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onBack: (() -> Unit)? = null,
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    val colors = PiFlixTheme.colors
    val collapseFraction by remember(listState) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / 130f).coerceIn(0f, 1f)
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = collapseFraction * 0.96f }
                .background(colors.panelSurface)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("top_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = colors.textPrimary
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .defaultMinSize(48.dp, 48.dp)
                            .testTag("drawer_menu_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.menu_open_cd),
                            tint = colors.textPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .graphicsLayer {
                            val f = collapseFraction
                            alpha = f
                            translationY = (1f - f) * 10f
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = compactTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeText.isNullOrBlank()) {
                        TerminalBadge(text = badgeText, accent = colors.accentCrimson)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = trailingActions
                )
            }
            HorizontalDivider(
                color = colors.borderHighlight,
                thickness = 1.dp,
                modifier = Modifier.graphicsLayer { alpha = collapseFraction * 0.75f }
            )
        }
    }
}

/**
 * Pattern #9 large display title placed at the top of scrollable lists so it smoothly fades/scales
 * into the pinned [CollapsingTopChrome] when scrolled down.
 */
@Composable
fun CollapsingLargeEditorialTitle(
    title: String,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailingBadge: String? = null,
    badgeAccent: Color = PiFlixTheme.colors.accentCrimson
) {
    val colors = PiFlixTheme.colors
    val collapseFraction by remember(listState) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / 130f).coerceIn(0f, 1f)
            }
        }
    }
    val scale = 1f - (collapseFraction * 0.06f)
    val alpha = 1f - (collapseFraction * 0.70f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
    ) {
        if (!eyebrow.isNullOrBlank()) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium,
                color = colors.accentCopperBright
            )
            Spacer(Modifier.height(3.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!trailingBadge.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                TerminalBadge(text = trailingBadge, accent = badgeAccent)
            }
        }
    }
}

/**
 * Patterns #1 (Shrinks on scroll), #2 (Floating pill), #3 (Grows into a menu),
 * #5 (Animated icons), and #8 (Hold for shortcuts) unified into Pflix Music's clay pill dock.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingPillNavigationBar(
    tabs: List<PillTabSpec>,
    selectedIndex: Int,
    isCondensed: Boolean,
    menuExpanded: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onSelectTab: (Int) -> Unit,
    quickMenuActions: List<QuickMenuAction>,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    val haptics = LocalHapticFeedback.current
    var shortcutTabIndex by remember { mutableStateOf<Int?>(null) }

    val pillHeight by animateDpAsState(
        targetValue = if (isCondensed && !menuExpanded) 52.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "pillHeight"
    )
    val pillHorizontalPad by animateDpAsState(
        targetValue = if (isCondensed && !menuExpanded) 28.dp else 14.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "pillHPad"
    )
    val actionRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "plusRot"
    )

    val activeShortcutTab = shortcutTabIndex?.let { idx -> tabs.getOrNull(idx) }
    val popoverOrigin = remember(shortcutTabIndex, tabs.size) {
        val idx = shortcutTabIndex ?: 0
        val pivotX = ((idx + 0.5f) / (tabs.size + 1f)).coerceIn(0.15f, 0.85f)
        TransformOrigin(pivotFractionX = pivotX, pivotFractionY = 1f)
    }
    val hairlineBorder = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = pillHorizontalPad)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pattern #8: Origin-aware hold-for-shortcuts popover anchored above the held tab
        AnimatedVisibility(
            visible = activeShortcutTab != null && !menuExpanded,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = popoverOrigin,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 460f)
                ),
            exit = fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = 0.90f,
                    transformOrigin = popoverOrigin,
                    animationSpec = tween(130, easing = FastOutSlowInEasing)
                )
        ) {
            activeShortcutTab?.let { tab ->
                ClayPanel(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("tab_shortcuts_popover"),
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    accentLeftBar = true,
                    accentBarColor = colors.accentCopperBright
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${tab.label.uppercase(Locale.US)} · ${stringResource(R.string.shortcuts_label)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentCopperBright
                            )
                            IconButton(
                                onClick = { shortcutTabIndex = null },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cancel_btn),
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        tab.shortcuts.forEach { shortcut ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag(shortcut.tag)
                                    .tactileClickable(pressedScale = 0.98f) {
                                        shortcutTabIndex = null
                                        shortcut.onClick()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayInsetBox(
                                    modifier = Modifier.size(34.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = shortcut.icon,
                                            contentDescription = null,
                                            tint = shortcut.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shortcut.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                        color = colors.textPrimary
                                    )
                                    if (shortcut.subtitle.isNotBlank()) {
                                        Text(
                                            text = shortcut.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pattern #2 + #3: Floating pill surface that grows smoothly upward into the quick-action menu
        Surface(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (colors.isDark) 8.dp else 6.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = colors.borderShadow,
                    spotColor = colors.borderShadow
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            shape = RoundedCornerShape(30.dp),
            color = if (colors.isDark) colors.panelSurface.copy(alpha = 0.97f) else colors.cardElevated.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, hairlineBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = menuExpanded,
                    enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        expandVertically(tween(220, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                        shrinkVertically(tween(140, easing = FastOutSlowInEasing))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                            .testTag("floating_pill_expanded_menu")
                    ) {
                        Text(
                            text = stringResource(R.string.quick_menu_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentCrimson
                        )
                        Spacer(Modifier.height(8.dp))
                        quickMenuActions.forEach { action ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .testTag(action.tag)
                                    .clickable {
                                        onDismissMenu()
                                        action.onClick()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayInsetBox(
                                    modifier = Modifier.size(36.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = null,
                                            tint = action.accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (action.subtitle.isNotBlank()) {
                                        Text(
                                            text = action.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = colors.borderHighlight)
                    }
                }

                // Bottom row inside the floating pill with shared elastic sliding pill + expanding active label
                val showLabels = !isCondensed || menuExpanded
                val targetActiveWeight = if (showLabels) 2.25f else 1f
                val tabCount = tabs.size.coerceAtLeast(1)

                fun tabFractionBounds(index: Int, activeWeight: Float, count: Int): Pair<Float, Float> {
                    val safeIdx = index.coerceIn(0, (count - 1).coerceAtLeast(0))
                    val totalWeight = activeWeight + (count - 1).coerceAtLeast(0)
                    val unitW = 1f / totalWeight
                    val left = safeIdx * unitW
                    return left to (left + unitW * activeWeight)
                }

                val initialBounds = remember(tabs.size) {
                    tabFractionBounds(selectedIndex, targetActiveWeight, tabCount)
                }
                val pillLeftFrac = remember { Animatable(initialBounds.first) }
                val pillRightFrac = remember { Animatable(initialBounds.second) }
                val pillPulseY = remember { Animatable(1f) }
                var pillInitialized by remember { mutableStateOf(false) }

                LaunchedEffect(selectedIndex, showLabels, tabCount) {
                    val (targetLeft, targetRight) = tabFractionBounds(selectedIndex, targetActiveWeight, tabCount)
                    if (!pillInitialized) {
                        pillLeftFrac.snapTo(targetLeft)
                        pillRightFrac.snapTo(targetRight)
                        pillPulseY.snapTo(1f)
                        pillInitialized = true
                    } else {
                        val movingRight = targetLeft >= pillLeftFrac.value
                        val leadingSpec = spring<Float>(dampingRatio = 0.70f, stiffness = 560f)
                        val trailingSpec = spring<Float>(dampingRatio = 0.66f, stiffness = 290f)
                        launch {
                            pillLeftFrac.animateTo(
                                targetLeft,
                                animationSpec = if (movingRight) trailingSpec else leadingSpec
                            )
                        }
                        launch {
                            pillRightFrac.animateTo(
                                targetRight,
                                animationSpec = if (movingRight) leadingSpec else trailingSpec
                            )
                        }
                        launch {
                            pillPulseY.snapTo(0.88f)
                            pillPulseY.animateTo(
                                1f,
                                animationSpec = spring(dampingRatio = 0.50f, stiffness = 420f)
                            )
                        }
                    }
                }

                val pillTopColor = if (colors.isDark) {
                    colors.accentCrimson.copy(alpha = 0.24f)
                } else {
                    colors.accentCrimson.copy(alpha = 0.16f)
                }
                val pillBottomColor = if (colors.isDark) {
                    colors.accentCrimson.copy(alpha = 0.14f)
                } else {
                    colors.accentCrimson.copy(alpha = 0.09f)
                }
                val pillBorderColor = if (colors.isDark) {
                    colors.accentCrimson.copy(alpha = 0.42f)
                } else {
                    colors.accentCrimson.copy(alpha = 0.30f)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pillHeight)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .drawBehind {
                                val leftPx = (pillLeftFrac.value.coerceIn(0f, 1f)) * size.width
                                val rightPx = (pillRightFrac.value.coerceIn(0f, 1f)) * size.width
                                val drawW = (rightPx - leftPx).coerceAtLeast(0f)
                                if (drawW > 2f) {
                                    val baseVPad = 6.dp.toPx()
                                    val maxH = (size.height - baseVPad * 2f).coerceAtLeast(4f)
                                    val drawH = (maxH * pillPulseY.value).coerceAtLeast(4f)
                                    val topPx = (size.height - drawH) * 0.5f
                                    val radiusPx = drawH * 0.5f
                                    val corner = CornerRadius(radiusPx, radiusPx)
                                    val topLeft = Offset(leftPx, topPx)
                                    val pillSize = Size(drawW, drawH)

                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(pillTopColor, pillBottomColor),
                                            startY = topPx,
                                            endY = topPx + drawH
                                        ),
                                        topLeft = topLeft,
                                        size = pillSize,
                                        cornerRadius = corner
                                    )
                                    drawRoundRect(
                                        color = pillBorderColor,
                                        topLeft = topLeft,
                                        size = pillSize,
                                        cornerRadius = corner,
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val selected = selectedIndex == tab.index
                            val tabWeight by animateFloatAsState(
                                targetValue = if (selected) targetActiveWeight else 1f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                label = "tabWeight"
                            )
                            val iconScale = remember { Animatable(1f) }
                            val iconTilt = remember { Animatable(0f) }

                            LaunchedEffect(selected) {
                                if (selected) {
                                    iconScale.snapTo(0.84f)
                                    iconTilt.snapTo(-8f)
                                    launch {
                                        iconScale.animateTo(
                                            1.18f,
                                            animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f)
                                        )
                                        iconScale.animateTo(
                                            1f,
                                            animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f)
                                        )
                                    }
                                    launch {
                                        iconTilt.animateTo(
                                            0f,
                                            animationSpec = spring(dampingRatio = 0.5f, stiffness = 360f)
                                        )
                                    }
                                }
                            }

                            val iconTint by animateColorAsState(
                                targetValue = if (selected) colors.accentCrimson else colors.textMuted,
                                animationSpec = tween(180),
                                label = "tabIconTint"
                            )
                            val labelColor = if (colors.isDark) colors.textPrimary else colors.accentCrimson

                            Box(
                                modifier = Modifier
                                    .weight(tabWeight)
                                    .fillMaxHeight()
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .testTag(tab.tag)
                                    .combinedClickable(
                                        onClick = {
                                            shortcutTabIndex = null
                                            if (menuExpanded) onDismissMenu()
                                            onSelectTab(tab.index)
                                        },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (menuExpanded) onDismissMenu()
                                            shortcutTabIndex = if (shortcutTabIndex == tab.index) null else tab.index
                                        }
                                    )
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(if (isCondensed && !menuExpanded) 22.dp else 21.dp)
                                            .scale(iconScale.value)
                                            .rotate(iconTilt.value)
                                    )
                                    AnimatedVisibility(
                                        visible = selected && showLabels,
                                        enter = fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                                            expandHorizontally(
                                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                                expandFrom = Alignment.Start
                                            ),
                                        exit = fadeOut(tween(110, easing = FastOutSlowInEasing)) +
                                            shrinkHorizontally(
                                                animationSpec = tween(140, easing = FastOutSlowInEasing),
                                                shrinkTowards = Alignment.Start
                                            )
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = labelColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    // Pattern #3 trigger button: '+' circle that grows the pill into a quick menu & rotates to '×'
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(colors.accentCrimson, colors.accentCopper)
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .testTag("nav_menu_expand_btn")
                            .tactileClickable(pressedScale = 0.92f) {
                                shortcutTabIndex = null
                                onToggleMenu()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.quick_menu_cd),
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(actionRotation)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pattern #6: Thumb-zone bottom search bar docked cleanly above the floating pill.
 */
@Composable
fun BottomThumbSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingBadge: String? = null
) {
    val colors = PiFlixTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .shadow(
                elevation = if (colors.isDark) 12.dp else 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.borderShadow,
                spotColor = colors.borderShadow
            ),
        shape = RoundedCornerShape(22.dp),
        color = if (colors.isDark) colors.panelSurface.copy(alpha = 0.97f) else colors.cardElevated.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, colors.borderHighlight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!leadingBadge.isNullOrBlank()) {
                TerminalBadge(
                    text = leadingBadge,
                    accent = colors.accentCrimson,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.accentCrimson
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.defaultMinSize(48.dp, 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.clear_search_cd),
                                tint = colors.textMuted
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.accentCrimson
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("library_search_input")
            )
        }
    }
}

/**
 * Pattern #7: Push-over side drawer that slides and gently scales the main screen to the right,
 * revealing the PiFlix editorial navigation drawer behind it.
 */
@Composable
fun PushOverDrawerContainer(
    isOpen: Boolean,
    username: String,
    isDarkTheme: Boolean,
    offlineCount: Int,
    likedCount: Int,
    onClose: () -> Unit,
    onSelectHome: () -> Unit,
    onSelectLibrary: () -> Unit,
    onSelectLiked: () -> Unit,
    onSelectOffline: () -> Unit,
    onSelectPlaylists: () -> Unit,
    onSelectStats: () -> Unit,
    onSelectParty: () -> Unit,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = PiFlixTheme.colors
    BackHandler(enabled = isOpen) { onClose() }

    val drawerWidth = 276.dp
    val shiftX by animateDpAsState(
        targetValue = if (isOpen) drawerWidth else 0.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "drawerShiftX"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (isOpen) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "drawerScale"
    )
    val drawerActive = isOpen || shiftX > 0.5.dp
    val cornerRadius = if (drawerActive) 28.dp else 0.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (drawerActive) colors.backgroundDeep else colors.canvasBg)
    ) {
        if (drawerActive) {
            // Side Drawer Panel (only composed when open or animating)
            Column(
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    PiFlixWordmark(height = 30.dp)
                    Spacer(Modifier.height(16.dp))
                    ClayPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        accentLeftBar = true,
                        accentBarColor = colors.accentGreen
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentCrimson.copy(alpha = 0.20f))
                                    .border(1.dp, colors.accentCrimson, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = username.take(1).uppercase(Locale.US).ifBlank { "P" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.accentCrimson
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = username.ifBlank { "Member" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.drawer_signed_in_as),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentGreen
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    DrawerRowItem(Icons.Default.Home, stringResource(R.string.nav_home), "drawer_home") {
                        onSelectHome(); onClose()
                    }
                    DrawerRowItem(Icons.Default.LibraryMusic, stringResource(R.string.module_audio_hub), "drawer_library") {
                        onSelectLibrary(); onClose()
                    }
                    DrawerRowItem(
                        Icons.Default.Favorite,
                        "${stringResource(R.string.module_liked_songs)} ($likedCount)",
                        "drawer_liked"
                    ) {
                        onSelectLiked(); onClose()
                    }
                    DrawerRowItem(
                        Icons.Default.DownloadDone,
                        "${stringResource(R.string.module_downloads)} ($offlineCount)",
                        "drawer_offline"
                    ) {
                        onSelectOffline(); onClose()
                    }
                    DrawerRowItem(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.module_playlists), "drawer_playlists") {
                        onSelectPlaylists(); onClose()
                    }
                    DrawerRowItem(Icons.Default.BarChart, stringResource(R.string.module_stats), "drawer_stats") {
                        onSelectStats(); onClose()
                    }
                    DrawerRowItem(Icons.Default.Groups, stringResource(R.string.module_party), "drawer_party") {
                        onSelectParty(); onClose()
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = colors.borderHighlight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.drawer_theme_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                        PiFlixThemeSwitch(isDark = isDarkTheme, onToggle = onToggleTheme)
                    }
                    DrawerRowItem(Icons.Default.Refresh, stringResource(R.string.drawer_refresh_label), "drawer_refresh") {
                        onRefresh(); onClose()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accentCrimson.copy(alpha = 0.14f))
                            .border(1.dp, colors.accentCrimson.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .testTag("drawer_logout_btn")
                            .clickable {
                                onClose()
                                onLogout()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.logout_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentCrimson
                        )
                    }
                }
            }
        }

        // Main App Screen pushed to the right (zero clip/scale overhead while drawer is closed)
        val contentModifier = if (drawerActive) {
            Modifier
                .fillMaxSize()
                .offset(x = shiftX)
                .graphicsLayer {
                    scaleX = contentScale
                    scaleY = contentScale
                }
                .clip(RoundedCornerShape(cornerRadius))
        } else {
            Modifier.fillMaxSize()
        }
        Box(modifier = contentModifier) {
            content()
            if (isOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClose
                        )
                )
            }
        }
    }
}

@Composable
private fun DrawerRowItem(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val colors = PiFlixTheme.colors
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
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accentCopperBright,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Pattern #10: Swipe right from anywhere on the screen to navigate back smoothly,
 * without interfering with vertical list scrolling.
 */
@Composable
fun SwipeBackAnywhereContainer(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    BackHandler(enabled = enabled, onBack = onBack)

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val thresholdPx = with(density) { 108.dp.toPx() }
    val dragOffsetX = remember { Animatable(0f) }

    LaunchedEffect(enabled) {
        if (enabled) {
            dragOffsetX.snapTo(0f)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx().coerceAtLeast(300f) }
        val progress = (dragOffsetX.value / widthPx).coerceIn(0f, 1f)
        val dimStrength = (dragOffsetX.value / 36f).coerceIn(0f, 1f) * (1f - progress) * 0.28f

        if (dimStrength > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimStrength))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalX = 0f
                        var totalY = 0f
                        var horizontalSwipeActive = false
                        val touchSlop = viewConfig.touchSlop

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (horizontalSwipeActive) {
                                    val shouldPop = dragOffsetX.value >= thresholdPx
                                    scope.launch {
                                        if (shouldPop) {
                                            dragOffsetX.animateTo(
                                                widthPx,
                                                tween(160, easing = FastOutSlowInEasing)
                                            )
                                            onBack()
                                            dragOffsetX.snapTo(0f)
                                        } else {
                                            dragOffsetX.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.78f, stiffness = 420f)
                                            )
                                        }
                                    }
                                }
                                break
                            }

                            val delta = change.positionChange()
                            if (!horizontalSwipeActive) {
                                totalX += delta.x
                                totalY += delta.y
                                val absX = abs(totalX)
                                val absY = abs(totalY)
                                if (absY > touchSlop && absY > absX) {
                                    // Vertical scroll won — yield completely to LazyColumn
                                    break
                                }
                                if (totalX > touchSlop && absX > absY * 1.25f) {
                                    horizontalSwipeActive = true
                                    change.consume()
                                }
                            } else {
                                change.consume()
                                val next = (dragOffsetX.value + delta.x).coerceAtLeast(0f)
                                scope.launch { dragOffsetX.snapTo(next) }
                            }
                        }
                    }
                }
        ) {
            content()
        }
    }
}
