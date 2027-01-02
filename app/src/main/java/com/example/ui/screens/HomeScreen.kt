package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.foundation.border
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.example.R
import com.example.data.remote.PiFlixConfig
import com.example.data.remote.ResumeResponse
import com.example.domain.model.DownloadProgress
import com.example.domain.model.SmartMix
import com.example.domain.model.Track
import com.example.domain.model.UserPlaylist
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.CarouselCardSkeleton
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollageArtwork
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.PiFlixThemeSwitch
import com.example.ui.components.PiFlixWordmark
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.TrackRowSkeleton
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.components.tactileClickable
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    username: String,
    currentTrackId: Int?,
    favoriteIds: Set<Int>,
    offlineIds: Set<Int> = emptySet(),
    downloads: Map<Int, DownloadProgress>,
    isDarkTheme: Boolean,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onResumeTrack: (ResumeResponse) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenSmartMix: (SmartMix) -> Unit,
    onOpenUserPlaylist: (UserPlaylist) -> Unit = {},
    onPlayTrackInList: (Track, List<Track>) -> Unit,
    onMoreTrackOptions: (Track) -> Unit,
    onOpenAudioHub: () -> Unit = {},
    onOpenLikedSongs: () -> Unit = {},
    onOpenPlaylists: () -> Unit = {},
    onOpenOfflineDownloads: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenWatchParty: () -> Unit = {},
    onTogglePinPlaylist: (Int) -> Unit = {},
    onPlayNextTrack: ((Track) -> Unit)? = null,
    onAddToQueueTrack: ((Track) -> Unit)? = null
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val recentTracks = remember(homeState.recentTracks) { homeState.recentTracks.take(3) }
    val pinnedPlaylists = remember(homeState.userPlaylists, homeState.pinnedPlaylistIds) {
        homeState.userPlaylists.filter { it.id in homeState.pinnedPlaylistIds }
    }
    val downloadsLabel = remember(homeState.offlineCount) {
        if (homeState.offlineCount > 0) {
            "Downloads (${homeState.offlineCount})"
        } else {
            "Downloads"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.home_banner_title),
            listState = listState,
            onOpenDrawer = onOpenDrawer,
            trailingActions = {
                PiFlixThemeSwitch(isDark = isDarkTheme, onToggle = onToggleTheme)
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .defaultMinSize(48.dp, 48.dp)
                        .testTag("home_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.sync_index_btn),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "home_header", contentType = "home_header") {
                AnimatedEntranceItem(index = 0) {
                    Column(
                        modifier = Modifier.padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Single clean editorial header: Title on left, compact wordmark + avatar on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CollapsingLargeEditorialTitle(
                                title = stringResource(R.string.home_banner_title),
                                listState = listState,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PiFlixWordmark(height = 22.dp)
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("home_logout_btn")
                                        .clickable(onClick = onOpenDrawer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.cardElevated)
                                            .border(0.75.dp, colors.borderHighlight, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = username.take(1).uppercase().ifBlank { "P" },
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Opaque pill search-jump bar with trailing solid Shuffle CTA pill
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clip(CircleShape)
                                .testTag("home_mount_audio_btn")
                                .tactileClickable(pressedScale = 0.985f, onClick = onOpenAudioHub),
                            shape = CircleShape,
                            color = colors.cardSurface,
                            border = BorderStroke(1.dp, colors.borderHighlight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.search_tracks_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onShuffleAll,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentCrimson,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("home_shuffle_all_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val quickPillsRowState = rememberLazyListState()
                        LazyRow(
                            state = quickPillsRowState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
) {
                            item(key = "pill_playlists", contentType = "quick_pill") {
                                HomeQuickPill(
                                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                                    label = stringResource(R.string.module_playlists),
                                    accent = colors.accentCopperBright,
                                    tag = "home_playlists_jump_btn",
                                    onClick = onOpenPlaylists
                                )
                            }
                            item(key = "pill_liked", contentType = "quick_pill") {
                                HomeQuickPill(
                                    icon = Icons.Default.Favorite,
                                    label = stringResource(R.string.module_liked_songs),
                                    accent = colors.accentCrimson,
                                    tag = "home_quick_liked",
                                    onClick = onOpenLikedSongs
                                )
                            }
                            item(key = "pill_downloads", contentType = "quick_pill") {
                                HomeQuickPill(
                                    icon = Icons.Default.DownloadDone,
                                    label = downloadsLabel,
                                    accent = colors.accentGreen,
                                    tag = "home_quick_downloads",
                                    onClick = onOpenOfflineDownloads
                                )
                            }
                            item(key = "pill_stats", contentType = "quick_pill") {
                                HomeQuickPill(
                                    icon = Icons.Default.BarChart,
                                    label = stringResource(R.string.module_stats),
                                    accent = colors.accentCopperBright,
                                    tag = "home_quick_stats",
                                    onClick = onOpenStats
                                )
                            }
                            item(key = "pill_party", contentType = "quick_pill") {
                                HomeQuickPill(
                                    icon = Icons.Default.Groups,
                                    label = stringResource(R.string.module_party),
                                    accent = colors.accentCrimson,
                                    tag = "home_quick_party",
                                    onClick = onOpenWatchParty
                                )
                            }
                        }
                    }
                }
            }

            // Continue Listening compact tonal strip
            homeState.resumeTrack?.let { resume ->
                item(key = "home_resume", contentType = "home_resume") {
                    AnimatedEntranceItem(index = 1) {
                        val pct = if (resume.duration > 0.0) {
                            (resume.position / resume.duration).toFloat().coerceIn(0f, 1f)
                        } else 0f
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                                .testTag("home_resume_card")
                                .tactileClickable(pressedScale = 0.985f) { onResumeTrack(resume) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val posterUrl = remember(resume.poster, resume.trackId) {
                                        PiFlixConfig.resolveUrl(resume.poster)
                                            ?: resume.trackId?.let { PiFlixConfig.posterUrl(it, 240) }
                                    }
                                    TrackArtwork(
                                        model = posterUrl,
                                        imageLoader = imageLoader,
                                        contentDescription = resume.title,
                                        modifier = Modifier.size(48.dp),
                                        cornerRadius = 8.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (resume.trackId != null && resume.trackId in offlineIds) {
                                                "Continue Listening · Offline"
                                            } else {
                                                "Continue Listening"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = resume.title.orEmpty(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${resume.artist.orEmpty()} · ${formatDuration(resume.position)} / ${formatDuration(resume.duration)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentCrimson),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = stringResource(R.string.resume_action),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (resume.duration > 0.0) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(colors.cardElevated)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(colors.accentCrimson)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned Playlists quick shelf
            if (pinnedPlaylists.isNotEmpty()) {
                item(key = "home_pinned_pl_hdr", contentType = "hdr_pinned_pl") {
                    AnimatedEntranceItem(index = 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.pinned_playlists_section),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${pinnedPlaylists.size} pinned",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                }
                item(key = "home_pinned_pl_row", contentType = "pinned_pl_row") {
                    AnimatedEntranceItem(index = 1) {
                        val pinnedRowState = rememberLazyListState()
                        LazyRow(
                            state = pinnedRowState,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .padding(bottom = 26.dp)
) {
                            items(
                                pinnedPlaylists,
                                key = { "pinned_${it.id}" },
                                contentType = { "pinned_playlist_item" }
                            ) { pl ->
                                ClayPanel(
                                    modifier = Modifier
                                        .width(216.dp)
                                        .testTag("home_pinned_playlist_${pl.id}")
                                        .tactileClickable(pressedScale = 0.97f) { onOpenUserPlaylist(pl) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CollageArtwork(
                                            posters = pl.posterUrls,
                                            imageLoader = imageLoader,
                                            modifier = Modifier.size(46.dp),
                                            cornerRadius = 8.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.name,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${pl.count} tracks",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                                color = colors.textMuted,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(
                                            onClick = { onTogglePinPlaylist(pl.id) },
                                            modifier = Modifier
                                                .defaultMinSize(48.dp, 48.dp)
                                                .testTag("home_unpin_playlist_${pl.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PushPin,
                                                contentDescription = stringResource(R.string.unpin_playlist_cd),
                                                tint = colors.accentCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (homeState.isLoading && homeState.recentTracks.isEmpty()) {
                item(key = "home_loading", contentType = "home_loading") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(3) { i -> TrackRowSkeleton(index = i) }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CarouselCardSkeleton(index = 3)
                            CarouselCardSkeleton(index = 4)
                        }
                    }
                }
            }

            // 1. Recently Added Songs (borderless hairline rows)
            if (recentTracks.isNotEmpty()) {
                item(key = "home_recent_hdr", contentType = "hdr_recent") {
                    AnimatedEntranceItem(index = 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.recently_added_section),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .tactileClickable(pressedScale = 0.94f, onClick = onOpenAudioHub),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = stringResource(R.string.see_all_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentCrimson
                                )
                            }
                        }
                    }
                }
                itemsIndexed(
                    recentTracks,
                    key = { _, t -> "recent_${t.id}" },
                    contentType = { _, _ -> "recent_track_item" }
                ) { index, track ->
                    val isCurrent = track.id == currentTrackId
                    val isFav = track.id in favoriteIds
                    TrackRowItem(
                        index = index,
                        track = track,
                        isPlayingCurrent = isCurrent,
                        isFavorite = isFav,
                        downloadProgress = downloads[track.id],
                        imageLoader = imageLoader,
                        onClick = { onPlayTrackInList(track, homeState.recentTracks) },
                        onMoreClick = { onMoreTrackOptions(track) },
                        onSwipePlayNext = onPlayNextTrack?.let { cb -> { cb(track) } },
                        onSwipeAddToQueue = onAddToQueueTrack?.let { cb -> { cb(track) } }
                    )
                }
            }

            // 2. Your Playlists Carousel (directly below Recently Added)
            item(key = "home_user_pl_hdr", contentType = "hdr_user_pl") {
                AnimatedEntranceItem(index = 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 26.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.user_playlists_section),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .tactileClickable(pressedScale = 0.94f, onClick = onOpenPlaylists),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = stringResource(R.string.see_all_btn),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentCrimson
                            )
                        }
                    }
                }
            }
            if (homeState.userPlaylists.isEmpty()) {
                item(key = "home_user_pl_empty", contentType = "user_pl_empty") {
                    AnimatedEntranceItem(index = 2) {
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_empty_playlists_card")
                                .tactileClickable(pressedScale = 0.985f, onClick = onOpenPlaylists),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = colors.accentCrimson,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = stringResource(R.string.empty_user_playlists_home),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "home_user_pl_row", contentType = "user_pl_row") {
                    AnimatedEntranceItem(index = 2) {
                        val userPlRowState = rememberLazyListState()
                        LazyRow(
                            state = userPlRowState,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                homeState.userPlaylists,
                                key = { it.id },
                                contentType = { "user_playlist_item" }
                            ) { pl ->
                                val isPinned = pl.id in homeState.pinnedPlaylistIds
                                Column(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("home_user_playlist_${pl.id}")
                                        .tactileClickable(pressedScale = 0.97f) { onOpenUserPlaylist(pl) }
                                ) {
                                    Box {
                                        CollageArtwork(
                                            posters = pl.posterUrls,
                                            imageLoader = imageLoader,
                                            modifier = Modifier.size(156.dp),
                                            cornerRadius = 10.dp
                                        )
                                        IconButton(
                                            onClick = { onTogglePinPlaylist(pl.id) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .defaultMinSize(48.dp, 48.dp)
                                                .testTag("home_pin_toggle_${pl.id}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isPinned) colors.accentCrimson
                                                        else Color.Black.copy(alpha = 0.55f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = stringResource(
                                                        if (isPinned) R.string.unpin_playlist_cd else R.string.pin_playlist_cd
                                                    ),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pl.count} tracks",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = colors.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Smart Playlists Carousel (frameless square artwork tiles)
            if (homeState.smartMixes.isNotEmpty()) {
                item(key = "home_smart_hdr", contentType = "hdr_smart") {
                    AnimatedEntranceItem(index = 3) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 26.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.smart_mixes_section),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .tactileClickable(pressedScale = 0.94f, onClick = onOpenPlaylists),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = stringResource(R.string.see_all_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentCrimson
                                )
                            }
                        }
                    }
                }
                item(key = "home_smart_row", contentType = "smart_row") {
                    AnimatedEntranceItem(index = 3) {
                        val smartRowState = rememberLazyListState()
                        LazyRow(
                            state = smartRowState,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                homeState.smartMixes,
                                key = { it.slug },
                                contentType = { "smart_mix_item" }
                            ) { mix ->
                                Column(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("home_smart_mix_${mix.slug}")
                                        .tactileClickable(pressedScale = 0.97f) { onOpenSmartMix(mix) }
                                ) {
                                    CollageArtwork(
                                        posters = mix.posterUrls,
                                        imageLoader = imageLoader,
                                        modifier = Modifier.size(156.dp),
                                        cornerRadius = 10.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = mix.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${mix.count} tracks",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = colors.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Popular Songs Horizontal Row (frameless square artwork tiles)
            if (homeState.heavyTracks.isNotEmpty()) {
                item(key = "home_heavy_hdr", contentType = "hdr_heavy") {
                    AnimatedEntranceItem(index = 4) {
                        Text(
                            text = stringResource(R.string.heavy_rotation_section),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = 28.dp, bottom = 12.dp)
                        )
                    }
                }
                item(key = "home_heavy_row", contentType = "heavy_row") {
                    AnimatedEntranceItem(index = 4) {
                        val heavyRowState = rememberLazyListState()
                        LazyRow(
                            state = heavyRowState,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                homeState.heavyTracks,
                                key = { it.id },
                                contentType = { "heavy_track_item" }
                            ) { track ->
                                val isCurrent = track.id == currentTrackId
                                Column(
                                    modifier = Modifier
                                        .width(146.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("home_heavy_${track.id}")
                                        .tactileClickable(pressedScale = 0.97f) {
                                            onPlayTrackInList(track, homeState.heavyTracks)
                                        }
                                ) {
                                    Box {
                                        TrackArtwork(
                                            model = track.artworkModel,
                                            imageLoader = imageLoader,
                                            contentDescription = track.title,
                                            modifier = Modifier.size(146.dp),
                                            cornerRadius = 10.dp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isCurrent) colors.cardSurface.copy(alpha = 0.92f)
                                                    else colors.accentCrimson.copy(alpha = 0.94f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isCurrent) {
                                                AnimatedEqualizerBars(color = colors.accentCrimson)
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = if (isCurrent) colors.accentCrimson else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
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
}

@Composable
private fun HomeQuickPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val colors = PiFlixTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.cardSurface,
        border = BorderStroke(0.5.dp, colors.borderHighlight.copy(alpha = if (colors.isDark) 0.55f else 0.45f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .testTag(tag)
            .tactileClickable(pressedScale = 0.96f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
