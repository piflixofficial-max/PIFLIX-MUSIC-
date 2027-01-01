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
import androidx.compose.material.icons.filled.LibraryMusic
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.example.R
import com.example.data.remote.ListeningStatsDto
import com.example.data.remote.PiFlixConfig
import com.example.data.remote.ResumeResponse
import com.example.domain.model.DownloadProgress
import com.example.domain.model.SmartMix
import com.example.domain.model.Track
import com.example.domain.model.UserPlaylist
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.CarouselCardSkeleton
import com.example.ui.components.ClayInsetBox
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollageArtwork
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.PiFlixThemeSwitch
import com.example.ui.components.PiFlixWordmark
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.TrackRowSkeleton
import com.example.ui.components.fadingHorizontalEdges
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
    stats: ListeningStatsDto? = null,
    downloads: Map<Int, DownloadProgress>,
    isDarkTheme: Boolean,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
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

    val recentTracks = remember(homeState.recentTracks) { homeState.recentTracks.take(6) }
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
            .drawBehind {
                val ringAlpha = if (colors.isDark) 0.14f else 0.18f
                val heroCenter = Offset(size.width * 0.85f, size.height * 0.08f)
                for (i in 0..2) {
                    drawCircle(
                        color = colors.borderHighlight.copy(alpha = ringAlpha * (1f - i * 0.28f)),
                        radius = size.minDimension * (0.24f + i * 0.12f),
                        center = heroCenter,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.home_banner_title),
            badgeText = username.ifBlank { null },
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
                        contentDescription = "Refresh",
                        tint = colors.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("home_logout_btn")
                        .clickable(onClick = onLogout),
                    contentAlignment = Alignment.Center
                ) {
                    TerminalBadge(
                        text = stringResource(R.string.logout_label),
                        accent = colors.accentCrimson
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
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "home_header", contentType = "home_header") {
                AnimatedEntranceItem(index = 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Greeting row with circular avatar initial + wordmark
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardElevated)
                                    .border(1.5.dp, colors.accentCrimson, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = username.take(1).uppercase().ifBlank { "P" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentCrimson
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Good to see you,",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                                Text(
                                    text = username.ifBlank { "Listener" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PiFlixWordmark(height = 24.dp)
                        }

                        // Bold editorial headline
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Your music. Your flow.",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentCopperBright
                            )
                            CollapsingLargeEditorialTitle(
                                title = "Listen to what moves you",
                                listState = listState
                            )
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
                                .fadingHorizontalEdges(quickPillsRowState)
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

            // Suspended Process Resume Card
            homeState.resumeTrack?.let { resume ->
                item(key = "home_resume", contentType = "home_resume") {
                    AnimatedEntranceItem(index = 1) {
                        val pct = if (resume.duration > 0.0) {
                            (resume.position / resume.duration).toFloat().coerceIn(0f, 1f)
                        } else 0f
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_resume_card")
                                .tactileClickable(pressedScale = 0.985f) { onResumeTrack(resume) },
                            shape = RoundedCornerShape(20.dp),
                            elevated = true,
                            accentLeftBar = true,
                            accentBarColor = colors.accentCopperBright
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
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
                                        modifier = Modifier.size(54.dp),
                                        cornerRadius = 12.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "CONTINUE LISTENING",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.accentCopperBright,
                                                maxLines = 1
                                            )
                                            if (resume.trackId != null && resume.trackId in offlineIds) {
                                                Text(
                                                    text = "· OFFLINE",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.accentGreen,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = resume.title.orEmpty(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${resume.artist.orEmpty()} · ${formatDuration(resume.position)} / ${formatDuration(resume.duration)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TerminalBadge(
                                        text = "RESUME",
                                        accent = colors.accentCrimson,
                                        filled = true
                                    )
                                }
                                if (resume.duration > 0.0) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ClayInsetBox(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp),
                                        shape = CircleShape
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .fillMaxHeight()
                                                .background(colors.accentCrimson)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned Playlists quick shelf for Home personalization
            if (pinnedPlaylists.isNotEmpty()) {
                item(key = "home_pinned_pl_hdr", contentType = "hdr_pinned_pl") {
                    AnimatedEntranceItem(index = 1) {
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
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = null,
                                    tint = colors.accentCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.pinned_playlists_section),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                            TerminalBadge(
                                text = "${pinnedPlaylists.size} PINNED",
                                accent = colors.accentCrimson
                            )
                        }
                    }
                }
                item(key = "home_pinned_pl_row", contentType = "pinned_pl_row") {
                    AnimatedEntranceItem(index = 1) {
                        val pinnedRowState = rememberLazyListState()
                        LazyRow(
                            state = pinnedRowState,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fadingHorizontalEdges(pinnedRowState)
                        ) {
                            items(
                                pinnedPlaylists,
                                key = { "pinned_${it.id}" },
                                contentType = { "pinned_playlist_item" }
                            ) { pl ->
                                ClayPanel(
                                    modifier = Modifier
                                        .width(214.dp)
                                        .testTag("home_pinned_playlist_${pl.id}")
                                        .tactileClickable(pressedScale = 0.97f) { onOpenUserPlaylist(pl) },
                                    shape = RoundedCornerShape(18.dp),
                                    elevated = true,
                                    accentLeftBar = true,
                                    accentBarColor = colors.accentCrimson
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CollageArtwork(
                                            posters = pl.posterUrls,
                                            imageLoader = imageLoader,
                                            modifier = Modifier.size(48.dp),
                                            cornerRadius = 10.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.name,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${pl.count} tracks",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                                color = colors.accentCopperBright,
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
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Listening Pulse insights card
            if (stats != null && stats.totalPlays > 0) {
                item(key = "home_listening_pulse", contentType = "home_pulse") {
                    AnimatedEntranceItem(index = 1) {
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_listening_pulse_card")
                                .tactileClickable(pressedScale = 0.985f, onClick = onOpenStats),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                                            imageVector = Icons.Default.BarChart,
                                            contentDescription = null,
                                            tint = colors.accentCopperBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "LISTENING PULSE",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accentCopperBright
                                        )
                                    }
                                    TerminalBadge(
                                        text = "STATS",
                                        accent = colors.accentCrimson
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "${stats.totalPlays}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Plays",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "${stats.minutes}m",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Listened",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${stats.uniqueSongs}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Tracks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                                stats.artists.firstOrNull()?.let { topArtist ->
                                    Text(
                                        text = "Top artist: ${topArtist.artist} (${topArtist.plays} plays)",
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

            if (homeState.isLoading && homeState.recentTracks.isEmpty()) {
                item(key = "home_loading", contentType = "home_loading") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(3) { TrackRowSkeleton() }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CarouselCardSkeleton()
                            CarouselCardSkeleton()
                        }
                    }
                }
            }

            // 1. Recently Added Songs
            if (recentTracks.isNotEmpty()) {
                item(key = "home_recent_hdr", contentType = "hdr_recent") {
                    AnimatedEntranceItem(index = 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.recently_added_section),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .tactileClickable(pressedScale = 0.94f, onClick = onOpenAudioHub),
                                contentAlignment = Alignment.Center
                            ) {
                                TerminalBadge(
                                    text = stringResource(R.string.see_all_btn),
                                    accent = colors.accentCopperBright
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

            // 2. Smart Playlists Carousel
            if (homeState.smartMixes.isNotEmpty()) {
                item(key = "home_smart_hdr", contentType = "hdr_smart") {
                    AnimatedEntranceItem(index = 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.smart_mixes_section),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                color = colors.accentCrimson
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .tactileClickable(pressedScale = 0.94f, onClick = onOpenPlaylists),
                                contentAlignment = Alignment.Center
                            ) {
                                TerminalBadge(
                                    text = stringResource(R.string.see_all_btn),
                                    accent = colors.accentCrimson
                                )
                            }
                        }
                    }
                }
                item(key = "home_smart_row", contentType = "smart_row") {
                    AnimatedEntranceItem(index = 2) {
                        val smartRowState = rememberLazyListState()
                        LazyRow(
                            state = smartRowState,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fadingHorizontalEdges(smartRowState)
                        ) {
                            items(
                                homeState.smartMixes,
                                key = { it.slug },
                                contentType = { "smart_mix_item" }
                            ) { mix ->
                                ClayPanel(
                                    modifier = Modifier
                                        .width(164.dp)
                                        .testTag("home_smart_mix_${mix.slug}")
                                        .tactileClickable(pressedScale = 0.97f) { onOpenSmartMix(mix) },
                                    shape = RoundedCornerShape(22.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Box {
                                            CollageArtwork(
                                                posters = mix.posterUrls,
                                                imageLoader = imageLoader,
                                                modifier = Modifier.fillMaxWidth().height(132.dp),
                                                cornerRadius = 12.dp
                                            )
                                            TerminalBadge(
                                                text = "SMART",
                                                accent = colors.accentCopperBright,
                                                filled = true,
                                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = mix.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${mix.count} tracks",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                            color = colors.accentCopperBright,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Popular Songs Horizontal Row
            if (homeState.heavyTracks.isNotEmpty()) {
                item(key = "home_heavy_hdr", contentType = "hdr_heavy") {
                    AnimatedEntranceItem(index = 3) {
                        Text(
                            text = stringResource(R.string.heavy_rotation_section),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                            color = colors.accentCopperBright
                        )
                    }
                }
                item(key = "home_heavy_row", contentType = "heavy_row") {
                    AnimatedEntranceItem(index = 3) {
                        val heavyRowState = rememberLazyListState()
                        LazyRow(
                            state = heavyRowState,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fadingHorizontalEdges(heavyRowState)
                        ) {
                            items(
                                homeState.heavyTracks,
                                key = { it.id },
                                contentType = { "heavy_track_item" }
                            ) { track ->
                                val isCurrent = track.id == currentTrackId
                                val cardArtistColor = if (isCurrent) colors.accentCopperBright else colors.textMuted
                                ClayPanel(
                                    modifier = Modifier
                                        .width(152.dp)
                                        .testTag("home_heavy_${track.id}")
                                        .tactileClickable(pressedScale = 0.97f) {
                                            onPlayTrackInList(track, homeState.heavyTracks)
                                        },
                                    shape = RoundedCornerShape(22.dp),
                                    elevated = isCurrent,
                                    accentLeftBar = isCurrent,
                                    accentBarColor = colors.accentCrimson
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Box {
                                            TrackArtwork(
                                                model = track.artworkModel,
                                                imageLoader = imageLoader,
                                                contentDescription = track.title,
                                                modifier = Modifier.fillMaxWidth().height(126.dp),
                                                cornerRadius = 12.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(6.dp)
                                                    .size(36.dp)
                                                    .background(
                                                        if (isCurrent) colors.cardElevated else colors.accentCrimson,
                                                        CircleShape
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isCurrent) colors.accentCrimson else Color.Transparent,
                                                        CircleShape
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
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                            color = cardArtistColor,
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

            // 4. User Playlists Carousel
            item(key = "home_user_pl_hdr", contentType = "hdr_user_pl") {
                AnimatedEntranceItem(index = 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.user_playlists_section)} (${homeState.userPlaylists.size})",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                            color = colors.accentCrimson
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .tactileClickable(pressedScale = 0.94f, onClick = onOpenPlaylists),
                            contentAlignment = Alignment.Center
                        ) {
                            TerminalBadge(
                                text = stringResource(R.string.see_all_btn),
                                accent = colors.accentCrimson
                            )
                        }
                    }
                }
            }
            if (homeState.userPlaylists.isEmpty()) {
                item(key = "home_user_pl_empty", contentType = "user_pl_empty") {
                    AnimatedEntranceItem(index = 4) {
                        ClayPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_empty_playlists_card")
                                .tactileClickable(pressedScale = 0.985f, onClick = onOpenPlaylists),
                            shape = RoundedCornerShape(16.dp)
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
                                    modifier = Modifier.size(26.dp)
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
                    AnimatedEntranceItem(index = 4) {
                        val userPlRowState = rememberLazyListState()
                        LazyRow(
                            state = userPlRowState,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fadingHorizontalEdges(userPlRowState)
                        ) {
                            items(
                                homeState.userPlaylists,
                                key = { it.id },
                                contentType = { "user_playlist_item" }
                            ) { pl ->
                                val isPinned = pl.id in homeState.pinnedPlaylistIds
                                ClayPanel(
                                    modifier = Modifier
                                        .width(164.dp)
                                        .testTag("home_user_playlist_${pl.id}")
                                        .tactileClickable(pressedScale = 0.97f) { onOpenUserPlaylist(pl) },
                                    shape = RoundedCornerShape(22.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Box {
                                            CollageArtwork(
                                                posters = pl.posterUrls,
                                                imageLoader = imageLoader,
                                                modifier = Modifier.fillMaxWidth().height(132.dp),
                                                cornerRadius = 12.dp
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
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isPinned) colors.accentCrimson
                                                            else colors.backgroundDeep.copy(alpha = 0.78f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = stringResource(
                                                            if (isPinned) R.string.unpin_playlist_cd else R.string.pin_playlist_cd
                                                        ),
                                                        tint = if (isPinned) Color.White else colors.textPrimary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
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
    val hairline = colors.borderHighlight
    Surface(
        shape = CircleShape,
        color = colors.cardSurface,
        border = BorderStroke(1.dp, hairline),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .testTag(tag)
            .tactileClickable(pressedScale = 0.95f, onClick = onClick)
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
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
