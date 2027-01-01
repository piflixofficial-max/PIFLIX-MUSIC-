package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.example.R
import com.example.domain.model.Track
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.BottomThumbSearchBar
import com.example.ui.components.ClayInsetBox
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackRowItem
import com.example.ui.components.TrackRowSkeleton
import com.example.ui.components.fadingHorizontalEdges
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.LibrarySort
import com.example.ui.viewmodel.LibraryUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    currentTrackId: Int?,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    focusSearchNonce: Int = 0,
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit = onSearchChange,
    onRemoveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onSortChange: (LibrarySort) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onMoreOptions: (Track) -> Unit,
    onPlayNextTrack: ((Track) -> Unit)? = null,
    onAddToQueueTrack: ((Track) -> Unit)? = null
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(focusSearchNonce) {
        if (focusSearchNonce > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val chipTextStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.module_audio_hub),
            badgeText = "${state.tracks.size} TRACKS",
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
                bottom = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "lib_header") {
                AnimatedEntranceItem(index = 0) {
                    CollapsingLargeEditorialTitle(
                        title = stringResource(R.string.module_audio_hub),
                        eyebrow = stringResource(R.string.module_audio_hub_sub).uppercase(),
                        trailingBadge = "${state.tracks.size} TRACKS",
                        listState = listState
                    )
                }
            }

            if (state.isOfflineFallback) {
                item(key = "lib_offline_banner") {
                    AnimatedEntranceItem(index = 1) {
                        TerminalBadge(
                            text = stringResource(R.string.offline_mode_banner),
                            accent = colors.accentCopperBright,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Clean opaque pill filter & sort rows directly on canvas
            item(key = "lib_filters") {
                AnimatedEntranceItem(index = 1) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filterScrollState = rememberScrollState()
                        Row(
                            modifier = Modifier
                                .fadingHorizontalEdges(filterScrollState)
                                .horizontalScroll(filterScrollState),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.filter == LibraryFilter.ALL,
                                onClick = { onFilterChange(LibraryFilter.ALL) },
                                shape = CircleShape,
                                label = { Text(stringResource(R.string.filter_all_tracks), style = chipTextStyle, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.cardSurface,
                                    labelColor = colors.textMuted,
                                    selectedContainerColor = colors.accentCrimson,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = state.filter == LibraryFilter.ALL,
                                    borderColor = colors.borderHighlight,
                                    selectedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("library_filter_all")
                            )
                            FilterChip(
                                selected = state.filter == LibraryFilter.LIKED,
                                onClick = { onFilterChange(LibraryFilter.LIKED) },
                                shape = CircleShape,
                                label = { Text(stringResource(R.string.filter_liked), style = chipTextStyle, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.cardSurface,
                                    labelColor = colors.textMuted,
                                    selectedContainerColor = colors.accentCrimson,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = state.filter == LibraryFilter.LIKED,
                                    borderColor = colors.borderHighlight,
                                    selectedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("library_filter_liked")
                            )
                            FilterChip(
                                selected = state.filter == LibraryFilter.OFFLINE,
                                onClick = { onFilterChange(LibraryFilter.OFFLINE) },
                                shape = CircleShape,
                                label = { Text("${stringResource(R.string.filter_offline)} (${state.offlineIds.size})", style = chipTextStyle, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.cardSurface,
                                    labelColor = colors.textMuted,
                                    selectedContainerColor = colors.accentCrimson,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = state.filter == LibraryFilter.OFFLINE,
                                    borderColor = colors.borderHighlight,
                                    selectedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("library_filter_offline")
                            )
                        }

                        AnimatedVisibility(
                            visible = state.filter != LibraryFilter.OFFLINE,
                            enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) +
                                fadeIn(tween(180, easing = FastOutSlowInEasing)),
                            exit = shrinkVertically(tween(130, easing = FastOutSlowInEasing)) +
                                fadeOut(tween(110, easing = FastOutSlowInEasing))
                        ) {
                            val sortScrollState = rememberScrollState()
                            Row(
                                modifier = Modifier
                                    .fadingHorizontalEdges(sortScrollState)
                                    .horizontalScroll(sortScrollState),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LibrarySort.entries.forEach { sortOption ->
                                    val selected = state.sort == sortOption
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSortChange(sortOption) },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                text = sortOption.label,
                                                style = chipTextStyle,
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
                                        modifier = Modifier.testTag("library_sort_${sortOption.apiValue}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Searches & dynamic Quick Suggestions (derived strictly from user's real tracks)
            if (state.searchQuery.isBlank() && (state.recentSearches.isNotEmpty() || state.tracks.isNotEmpty())) {
                item(key = "lib_recent_suggestions") {
                    val quickSuggestions = remember(state.tracks, state.recentSearches) {
                        val existing = state.recentSearches.map { it.lowercase() }.toSet()
                        val topArtists = state.tracks
                            .map { it.artist.trim() }
                            .filter { it.isNotBlank() && it.lowercase() != "unknown artist" }
                            .groupingBy { it }
                            .eachCount()
                            .entries
                            .sortedByDescending { it.value }
                            .map { it.key }
                        val topAlbums = state.tracks
                            .map { it.album.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                        (topArtists.take(4) + topAlbums.take(2))
                            .distinct()
                            .filterNot { it.lowercase() in existing }
                            .take(6)
                    }
                    if (state.recentSearches.isNotEmpty() || quickSuggestions.isNotEmpty()) {
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("library_search_suggestions_card"),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (state.recentSearches.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.History,
                                                contentDescription = null,
                                                tint = colors.accentCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "RECENT SEARCHES",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                ),
                                                color = colors.textMuted
                                            )
                                        }
                                        TextButton(
                                            onClick = onClearRecentSearches,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("clear_recent_searches_btn")
                                        ) {
                                            Text(
                                                text = "Clear",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.accentCrimson
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        state.recentSearches.forEach { query ->
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.cardElevated,
                                                border = BorderStroke(1.dp, colors.borderHighlight),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onSubmitSearch(query) }
                                                    .testTag("recent_search_chip_$query")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Search,
                                                        contentDescription = null,
                                                        tint = colors.textDim,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = query,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onRemoveRecentSearch(query) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Remove $query",
                                                            tint = colors.textMuted,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (quickSuggestions.isNotEmpty()) {
                                    Text(
                                        text = "QUICK SUGGESTIONS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = colors.accentCopperBright
                                    )
                                    val suggScroll = rememberScrollState()
                                    Row(
                                        modifier = Modifier
                                            .fadingHorizontalEdges(suggScroll)
                                            .horizontalScroll(suggScroll),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        quickSuggestions.forEach { term ->
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.backgroundDeep,
                                                border = BorderStroke(1.dp, colors.accentCopper.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onSubmitSearch(term) }
                                                    .testTag("quick_suggestion_$term")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = term,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                        color = colors.accentCopperBright,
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
                }
            }

            if (state.isLoading && state.tracks.isEmpty()) {
                items(6, key = { "lib_skel_$it" }) {
                    TrackRowSkeleton()
                }
            } else if (state.tracks.isEmpty()) {
                item(key = "lib_empty") {
                    AnimatedEntranceItem(index = 2) {
                        ClayPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.empty_library_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.empty_library_sub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(state.tracks, key = { _, t -> t.id }) { idx, track ->
                    TrackRowItem(
                        index = idx,
                        track = track,
                        isPlayingCurrent = track.id == currentTrackId,
                        isFavorite = track.id in state.favoriteIds,
                        downloadProgress = state.downloads[track.id],
                        imageLoader = imageLoader,
                        onClick = { onPlayTrack(track) },
                        onMoreClick = { onMoreOptions(track) },
                        onSwipePlayNext = onPlayNextTrack?.let { cb -> { cb(track) } },
                        onSwipeAddToQueue = onAddToQueueTrack?.let { cb -> { cb(track) } },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        // Pattern #6: Thumb-zone search bar anchored at the bottom above floating navigation
        BottomThumbSearchBar(
            query = state.searchQuery,
            onQueryChange = onSearchChange,
            placeholder = stringResource(R.string.search_tracks_hint),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .focusRequester(searchFocusRequester)
        )
        Spacer(modifier = Modifier.height(bottomContentPadding.calculateBottomPadding()))
    }
}
