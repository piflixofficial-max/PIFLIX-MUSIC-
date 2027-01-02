package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.example.R
import com.example.data.remote.PiFlixConfig
import com.example.data.remote.TopArtistStatDto
import com.example.data.remote.TopSongStatDto
import com.example.domain.model.Track
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.ClayInsetBox
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.StatsCardSkeleton
import com.example.ui.components.SwipeBackAnywhereContainer
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowSkeleton
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PiFlixTheme
import com.example.ui.theme.StatsSlateSlice
import com.example.ui.viewmodel.StatsPeriod
import com.example.ui.viewmodel.StatsUiState
import com.example.ui.viewmodel.WatchPartyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyAndStatsScreen(
    statsState: StatsUiState,
    partyState: WatchPartyUiState,
    currentTrack: Track?,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    requestedTab: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onSelectStatsPeriod: (StatsPeriod) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onJoinParty: () -> Unit,
    onHostFromCurrentTrack: (Track) -> Unit,
    onLeaveParty: () -> Unit,
    onChatInputChange: (String) -> Unit,
    onSendChat: () -> Unit
) {
    val colors = PiFlixTheme.colors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null && requestedTab in 0..1) {
            selectedTab = requestedTab
            onConsumeRequestedTab()
        }
    }

    val statsListState = rememberLazyListState()
    val partyListState = rememberLazyListState()
    val activeListState = if (selectedTab == 0) statsListState else partyListState
    val condensed = rememberScrollCondenseState(activeListState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val screenTitle = if (selectedTab == 0) stringResource(R.string.module_stats) else stringResource(R.string.module_party)
    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.backgroundDeep,
        unfocusedContainerColor = colors.backgroundDeep,
        focusedBorderColor = colors.accentCrimson,
        unfocusedBorderColor = colors.borderHighlight,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accentCrimson
    )

    SwipeBackAnywhereContainer(
        onBack = { onBack?.invoke() },
        enabled = onBack != null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBg)
        ) {
            CollapsingTopChrome(
                compactTitle = screenTitle,
                badgeText = partyState.activeParty?.code,
                listState = activeListState,
                onBack = onBack,
                onOpenDrawer = onOpenDrawer
            )

            // Opaque elastic sliding pill-track segmented toggle
            com.example.ui.components.ElasticSegmentedPill(
                labels = listOf(
                    stringResource(R.string.segment_stats),
                    stringResource(R.string.segment_party)
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                testTags = listOf("segment_stats_btn", "segment_party_btn"),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w -> if (forward) w / 4 else -w / 4 } +
                        fadeIn(tween(200, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { w -> if (forward) -w / 6 else w / 6 } +
                            fadeOut(tween(130, easing = FastOutSlowInEasing)))
                },
                label = "partyStatsTab"
            ) { tab ->
                if (tab == 0) {
                    LazyColumn(
                        state = statsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.canvasBg),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "stats_hdr") {
                            AnimatedEntranceItem(index = 0) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val ringScale = remember { Animatable(0.76f) }
                                    LaunchedEffect(Unit) {
                                        ringScale.animateTo(
                                            1f,
                                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 280f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(104.dp)
                                            .graphicsLayer {
                                                val s = ringScale.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .clip(CircleShape)
                                            .background(colors.panelSurface)
                                            .border(1.dp, colors.borderHighlight, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(76.dp)
                                                .clip(CircleShape)
                                                .background(colors.cardElevated)
                                                .border(2.dp, colors.accentCrimson, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.BarChart,
                                                contentDescription = null,
                                                tint = colors.accentCrimson,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = stringResource(R.string.module_stats),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Listening · ${statsState.period.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }

                        item(key = "stats_period") {
                            AnimatedEntranceItem(index = 1) {
                                val periodScrollState = rememberScrollState()
                                Row(
                                    modifier = Modifier.horizontalScroll(periodScrollState),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatsPeriod.entries.forEach { period ->
                                        val selected = statsState.period == period
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectStatsPeriod(period) },
                                            shape = CircleShape,
                                            label = {
                                                Text(
                                                    text = period.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                    maxLines = 1
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = colors.cardSurface,
                                                labelColor = colors.textMuted,
                                                selectedContainerColor = colors.accentCopper,
                                                selectedLabelColor = Color.White
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = colors.borderHighlight,
                                                selectedBorderColor = Color.Transparent
                                            ),
                                            modifier = Modifier.testTag("stats_period_${period.apiValue}")
                                        )
                                    }
                                }
                            }
                        }

                        if (statsState.isLoading) {
                            item(key = "stats_loading") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StatsCardSkeleton()
                                    repeat(3) { i -> TrackRowSkeleton(index = i) }
                                }
                            }
                        } else {
                            val stats = statsState.stats
                            if (stats != null) {
                                item(key = "stats_metrics") {
                                    AnimatedEntranceItem(index = 2) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StatMetricCard(
                                                label = stringResource(R.string.stat_total_plays),
                                                targetValue = stats.totalPlays,
                                                accent = colors.accentCrimson,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatMetricCard(
                                                label = stringResource(R.string.stat_unique_songs),
                                                targetValue = stats.uniqueSongs,
                                                accent = colors.accentCopperBright,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatMetricCard(
                                                label = stringResource(R.string.stat_minutes),
                                                targetValue = stats.minutes,
                                                accent = colors.accentGreen,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                if (stats.songs.isNotEmpty()) {
                                    item(key = "stats_songs_bar_chart") {
                                        AnimatedEntranceItem(index = 3) {
                                            TopTracksBarChartCard(
                                                songs = stats.songs.take(5)
                                            )
                                        }
                                    }
                                }

                                if (stats.artists.isNotEmpty()) {
                                    item(key = "stats_artists_donut_chart") {
                                        AnimatedEntranceItem(index = 3) {
                                            ArtistShareDonutCard(
                                                artists = stats.artists.take(5)
                                            )
                                        }
                                    }
                                }

                                item(key = "stats_top_songs_hdr") {
                                    AnimatedEntranceItem(index = 3) {
                                        Text(
                                            text = stringResource(R.string.top_songs_header),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                                itemsIndexed(stats.songs, key = { _, s -> "song_${s.id}" }, contentType = { _, _ -> "stat_song_row" }) { idx, song ->
                                    AnimatedEntranceItem(
                                        index = idx.coerceAtMost(6),
                                        modifier = Modifier.animateItem()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = (idx + 1).toString(),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = if (idx < 3) colors.accentCrimson else colors.textDim,
                                                    modifier = Modifier.width(28.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = song.title,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Medium
                                                        ),
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = song.artist ?: "Unknown Artist",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = "${song.plays} plays",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 12.sp
                                                    ),
                                                    color = colors.textMuted
                                                )
                                            }
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 32.dp),
                                                thickness = 0.5.dp,
                                                color = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.55f else 0.40f)
                                            )
                                        }
                                    }
                                }

                                item(key = "stats_top_artists_hdr") {
                                    AnimatedEntranceItem(index = 4) {
                                        Text(
                                            text = stringResource(R.string.top_artists_header),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(top = 12.dp)
                                        )
                                    }
                                }
                                itemsIndexed(stats.artists, key = { idx, a -> "art_${a.artist}_$idx" }, contentType = { _, _ -> "stat_artist_row" }) { idx, art ->
                                    AnimatedEntranceItem(
                                        index = idx.coerceAtMost(6),
                                        modifier = Modifier.animateItem()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = (idx + 1).toString(),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = if (idx < 3) colors.accentCrimson else colors.textDim,
                                                    modifier = Modifier.width(28.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = art.artist ?: "Unknown Artist",
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Medium
                                                        ),
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${art.songs} tracks",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.textMuted
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = "${art.plays} plays",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 12.sp
                                                    ),
                                                    color = colors.textMuted
                                                )
                                            }
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 32.dp),
                                                thickness = 0.5.dp,
                                                color = colors.borderHighlight.copy(alpha = if (colors.isDark) 0.55f else 0.40f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = partyListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.canvasBg),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "party_hdr") {
                            AnimatedEntranceItem(index = 0) {
                                CollapsingLargeEditorialTitle(
                                    title = stringResource(R.string.module_party),
                                    eyebrow = "Listen together live",
                                    trailingBadge = partyState.activeParty?.code,
                                    badgeAccent = colors.accentGreen,
                                    listState = partyListState
                                )
                            }
                        }

                        val active = partyState.activeParty
                        if (active == null) {
                            item(key = "party_lobby") {
                                AnimatedEntranceItem(index = 1) {
                                    ClayPanel(modifier = Modifier.fillMaxWidth(), accentLeftBar = true) {
                                        Column(modifier = Modifier.padding(20.dp)) {
                                            Icon(
                                                imageVector = Icons.Default.Groups,
                                                contentDescription = null,
                                                tint = colors.accentCrimson,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = stringResource(R.string.party_empty_title),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = colors.textPrimary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.party_empty_sub),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textMuted
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Button(
                                                onClick = { currentTrack?.let(onHostFromCurrentTrack) },
                                                enabled = currentTrack != null && !partyState.isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.accentCrimson,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 52.dp)
                                                    .testTag("party_host_btn")
                                            ) {
                                                Text(
                                                    text = if (currentTrack != null) {
                                                        "${stringResource(R.string.party_create_btn)} (${currentTrack.title})"
                                                    } else {
                                                        "Play a track first to Host Party"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = partyState.joinCodeInput,
                                                    onValueChange = onJoinCodeChange,
                                                    placeholder = { Text(stringResource(R.string.party_code_hint), color = colors.textMuted) },
                                                    singleLine = true,
                                                    colors = inputColors,
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("party_join_code_input")
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Button(
                                                    onClick = onJoinParty,
                                                    enabled = !partyState.isBusy,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = colors.accentCopper,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 52.dp)
                                                        .testTag("party_join_btn")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.party_join_btn),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            AnimatedVisibility(
                                                visible = !partyState.errorMessage.isNullOrBlank(),
                                                enter = expandVertically() + fadeIn(),
                                                exit = shrinkVertically() + fadeOut()
                                            ) {
                                                Column {
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    TerminalBadge(
                                                        text = partyState.errorMessage.orEmpty(),
                                                        accent = colors.accentCrimson
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Active Watch Party Room
                            item(key = "party_room") {
                                AnimatedEntranceItem(index = 1) {
                                    ClayPanel(modifier = Modifier.fillMaxWidth(), accentLeftBar = true) {
                                        Column(modifier = Modifier.padding(18.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Room ${active.code}",
                                                        style = MaterialTheme.typography.headlineMedium,
                                                        color = colors.textPrimary
                                                    )
                                                    Text(
                                                        text = partyState.syncStatus ?: "Host · ${active.hostName}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.accentGreen
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Button(
                                                    onClick = onLeaveParty,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = colors.backgroundDeep,
                                                        contentColor = colors.accentCrimson
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.testTag("party_leave_btn")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.party_leave_btn),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                active.members.forEach { member ->
                                                    TerminalBadge(
                                                        text = if (member.isHost) "${member.username} · Host" else member.username,
                                                        accent = if (member.isHost) colors.accentCrimson else colors.textMuted
                                                    )
                                                }
                                            }
                                            active.track?.let { t ->
                                                Spacer(modifier = Modifier.height(14.dp))
                                                ClayInsetBox(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        TrackArtwork(
                                                            model = PiFlixConfig.resolveUrl(t.poster),
                                                            imageLoader = imageLoader,
                                                            contentDescription = t.title,
                                                            modifier = Modifier.size(48.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column {
                                                            Text(
                                                                text = t.title,
                                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                                color = colors.textPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = t.artist.orEmpty(),
                                                                style = MaterialTheme.typography.bodyMedium,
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

                            items(active.chat, key = { it.id }) { msg ->
                                val isSystem = msg.user == "SYS"
                                ClayPanel(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    shape = RoundedCornerShape(14.dp),
                                    elevated = !isSystem
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = msg.user,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSystem) colors.accentCopperBright else colors.accentCrimson
                                            )
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textPrimary
                                            )
                                        }
                                        Text(
                                            text = msg.ts,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }

                            item(key = "party_chat_box") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = partyState.chatInput,
                                        onValueChange = onChatInputChange,
                                        placeholder = { Text(stringResource(R.string.party_chat_hint), color = colors.textMuted) },
                                        singleLine = true,
                                        colors = inputColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("party_chat_input")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = onSendChat,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .background(colors.accentCrimson, RoundedCornerShape(14.dp))
                                            .testTag("party_chat_send_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = stringResource(R.string.party_send_cd),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    targetValue: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    val reduceMotion = com.example.ui.components.LocalReduceMotion.current
    val animatedValue by animateIntAsState(
        targetValue = targetValue,
        animationSpec = if (reduceMotion) tween(0) else tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "statCountUp"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.cardSurface,
        border = BorderStroke(0.75.dp, colors.borderHighlight.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = animatedValue.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TopTracksBarChartCard(
    songs: List<TopSongStatDto>
) {
    val colors = PiFlixTheme.colors
    val maxPlays = remember(songs) { songs.maxOfOrNull { it.plays }?.coerceAtLeast(1) ?: 1 }
    val reveal = remember(songs) { Animatable(0f) }
    LaunchedEffect(songs) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    ClayPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_top_tracks_chart"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_song_share_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Top ${songs.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            songs.forEachIndexed { idx, song ->
                val targetFrac = (song.plays.toFloat() / maxPlays.toFloat()).coerceIn(0.06f, 1f)
                val currentFrac = targetFrac * reveal.value
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}. ${song.title}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = "${song.plays}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.accentCopperBright
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(colors.backgroundDeep)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(currentFrac.coerceIn(0.02f, 1f))
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(colors.accentCrimson)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistShareDonutCard(
    artists: List<TopArtistStatDto>
) {
    val colors = PiFlixTheme.colors
    val totalPlays = remember(artists) { artists.sumOf { it.plays }.coerceAtLeast(1) }
    val palette = remember(colors) {
        listOf(
            colors.accentCrimson,
            colors.accentCopperBright,
            colors.accentGreen,
            StatsSlateSlice,
            colors.textDim
        )
    }
    val sweepAnim = remember(artists) { Animatable(0f) }
    LaunchedEffect(artists) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
    }

    ClayPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_artist_donut_chart"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_artist_mix_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val strokePx = 15.dp.toPx()
                        val arcSize = Size(size.width, size.height)
                        drawArc(
                            color = colors.backgroundDeep,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx),
                            size = arcSize,
                            topLeft = Offset.Zero
                        )
                        var startAngle = -90f
                        val gapDeg = if (artists.size > 1) 4f else 0f
                        artists.forEachIndexed { idx, artist ->
                            val rawSweep = (artist.plays.toFloat() / totalPlays.toFloat()) * 360f
                            val drawnSweep = ((rawSweep - gapDeg).coerceAtLeast(2f)) * sweepAnim.value
                            drawArc(
                                color = palette[idx % palette.size],
                                startAngle = startAngle,
                                sweepAngle = drawnSweep,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                                size = arcSize,
                                topLeft = Offset.Zero
                            )
                            startAngle += rawSweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalPlays",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "plays",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.textMuted
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    artists.forEachIndexed { idx, artist ->
                        val pct = kotlin.math.round((artist.plays.toFloat() / totalPlays.toFloat()) * 100f).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(palette[idx % palette.size])
                            )
                            Text(
                                text = artist.artist ?: "Unknown",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

