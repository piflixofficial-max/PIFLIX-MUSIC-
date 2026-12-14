package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.HomeUiState
import java.util.Locale

private data class HomeModuleDef(
    val index: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    username: String,
    currentTrackId: Int?,
    favoriteIds: Set<Int>,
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
    onOpenWatchParty: () -> Unit = {}
) {
    val colors = PiFlixTheme.colors
    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val modules = listOf(
        HomeModuleDef(
            index = "01",
            title = stringResource(R.string.module_audio_hub),
            subtitle = stringResource(R.string.module_audio_hub_sub),
            icon = Icons.Default.LibraryMusic,
            accent = colors.accentCrimson,
            tag = "home_mod_audio",
            onClick = onOpenAudioHub
        ),
        HomeModuleDef(
            index = "02",
            title = stringResource(R.string.module_liked_songs),
            subtitle = "${favoriteIds.size} ${stringResource(R.string.module_liked_songs_sub)}",
            icon = Icons.Default.Favorite,
            accent = colors.accentCrimson,
            tag = "home_mod_liked",
            onClick = onOpenLikedSongs
        ),
        HomeModuleDef(
            index = "03",
            title = stringResource(R.string.module_playlists),
            subtitle = stringResource(R.string.module_playlists_sub),
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            accent = colors.accentCopperBright,
            tag = "home_mod_playlists",
            onClick = onOpenPlaylists
        ),
        HomeModuleDef(
            index = "04",
            title = stringResource(R.string.module_downloads),
            subtitle = "${homeState.offlineCount} ${stringResource(R.string.module_downloads_sub)}",
            icon = Icons.Default.DownloadDone,
            accent = colors.accentGreen,
            tag = "home_mod_downloads",
            onClick = onOpenOfflineDownloads
        ),
        HomeModuleDef(
            index = "05",
            title = stringResource(R.string.module_stats),
            subtitle = stringResource(R.string.module_stats_sub),
            icon = Icons.Default.BarChart,
            accent = colors.accentCopperBright,
            tag = "home_mod_stats",
            onClick = onOpenStats
        ),
        HomeModuleDef(
            index = "06",
            title = stringResource(R.string.module_party),
            subtitle = stringResource(R.string.module_party_sub),
            icon = Icons.Default.Groups,
            accent = colors.accentCrimson,
            tag = "home_mod_party",
            onClick = onOpenWatchParty
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = stringResource(R.string.home_banner_title),
            badgeText = stringResource(R.string.home_terminal_path),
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
                .fillMaxWidth()
                .background(colors.canvasBg),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PiFlixWordmark(height = 28.dp)
                        ClayInsetBox(shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = stringResource(R.string.home_terminal_path),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    CollapsingLargeEditorialTitle(
                        title = stringResource(R.string.home_banner_title),
                        listState = listState
                    )
                }
            }

        // Hero Banner matching #view-home hero card
        item {
            ClayPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                accentLeftBar = true,
                accentBarColor = colors.accentCrimson
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    colors.accentCopper.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                                    colors.accentCrimson.copy(alpha = if (colors.isDark) 0.10f else 0.06f),
                                    Color.Transparent
                                ),
                                radius = 750f
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.home_banner_status),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentGreen
                                )
                            }
                            TerminalBadge(
                                text = "> User $username",
                                accent = colors.accentCopperBright
                            )
                            if (homeState.offlineCount > 0) {
                                TerminalBadge(
                                    text = "${homeState.offlineCount} SAVED",
                                    accent = colors.accentGreen
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.home_banner_title).uppercase(Locale.US),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_banner_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenAudioHub,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentCrimson,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_mount_audio_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.quick_mount_audio),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Button(
                                onClick = onOpenPlaylists,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.cardElevated,
                                    contentColor = colors.textPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_playlists_jump_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.quick_playlists),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Button(
                                onClick = onShuffleAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentCopper.copy(alpha = 0.22f),
                                    contentColor = colors.accentCopperBright
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_shuffle_all_btn")
                            ) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.quick_shuffle_all),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Suspended Process Resume Card (#resume-box)
        homeState.resumeTrack?.let { resume ->
            item {
                val pct = if (resume.duration > 0.0) {
                    (resume.position / resume.duration).toFloat().coerceIn(0f, 1f)
                } else 0f
                ClayPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_resume_card")
                        .clickable { onResumeTrack(resume) },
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
                            val posterUrl = PiFlixConfig.resolveUrl(resume.poster)
                                ?: resume.trackId?.let { PiFlixConfig.posterUrl(it, 240) }
                            TrackArtwork(
                                model = posterUrl,
                                imageLoader = imageLoader,
                                contentDescription = resume.title,
                                modifier = Modifier.size(56.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.resume_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCopperBright
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = resume.title.orEmpty().uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${resume.artist.orEmpty()} · ${formatDuration(resume.position)} / ${formatDuration(resume.duration)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TerminalBadge(
                                text = stringResource(R.string.resume_action),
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

        if (homeState.isLoading && homeState.recentTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accentCrimson)
                }
            }
        }

        // 1. Recently Added Songs
        if (homeState.recentTracks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recently_added_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clickable(onClick = onOpenAudioHub),
                        contentAlignment = Alignment.Center
                    ) {
                        TerminalBadge(
                            text = stringResource(R.string.see_all_btn),
                            accent = colors.accentCopperBright
                        )
                    }
                }
            }
            itemsIndexed(homeState.recentTracks.take(5), key = { _, t -> "recent_${t.id}" }) { index, track ->
                TrackRowItem(
                    index = index,
                    track = track,
                    isPlayingCurrent = track.id == currentTrackId,
                    isFavorite = track.id in favoriteIds,
                    downloadProgress = downloads[track.id],
                    imageLoader = imageLoader,
                    onClick = { onPlayTrackInList(track, homeState.recentTracks) },
                    onMoreClick = { onMoreTrackOptions(track) }
                )
            }
        }

        // 2. Smart Playlists Carousel
        if (homeState.smartMixes.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.smart_mixes_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentCrimson
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clickable(onClick = onOpenPlaylists),
                        contentAlignment = Alignment.Center
                    ) {
                        TerminalBadge(
                            text = stringResource(R.string.see_all_btn),
                            accent = colors.accentCrimson
                        )
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(homeState.smartMixes, key = { it.slug }) { mix ->
                        ClayPanel(
                            modifier = Modifier
                                .width(164.dp)
                                .testTag("home_smart_mix_${mix.slug}")
                                .clickable { onOpenSmartMix(mix) },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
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
                                    text = mix.name.uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mix.count} TRACKS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCopperBright
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Popular Songs Horizontal Row
        if (homeState.heavyTracks.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.heavy_rotation_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentCopperBright
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(homeState.heavyTracks, key = { it.id }) { track ->
                        ClayPanel(
                            modifier = Modifier
                                .width(148.dp)
                                .testTag("home_heavy_${track.id}")
                                .clickable { onPlayTrackInList(track, homeState.heavyTracks) },
                            shape = RoundedCornerShape(18.dp),
                            elevated = track.id == currentTrackId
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
                                            .size(34.dp)
                                            .background(colors.accentCrimson, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = track.title.uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = if (track.id == currentTrackId) colors.accentCopperBright else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCrimson.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. User Playlists Carousel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.user_playlists_section)} (${homeState.userPlaylists.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentCrimson
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clickable(onClick = onOpenPlaylists),
                    contentAlignment = Alignment.Center
                ) {
                    TerminalBadge(
                        text = stringResource(R.string.see_all_btn),
                        accent = colors.accentCrimson
                    )
                }
            }
        }
        if (homeState.userPlaylists.isEmpty()) {
            item {
                ClayPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_empty_playlists_card")
                        .clickable(onClick = onOpenPlaylists),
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
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(homeState.userPlaylists, key = { it.id }) { pl ->
                        ClayPanel(
                            modifier = Modifier
                                .width(164.dp)
                                .testTag("home_user_playlist_${pl.id}")
                                .clickable { onOpenUserPlaylist(pl) },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
                                CollageArtwork(
                                    posters = pl.posterUrls,
                                    imageLoader = imageLoader,
                                    modifier = Modifier.fillMaxWidth().height(132.dp),
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = pl.name.uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.count} TRACKS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCrimson
                                )
                            }
                        }
                    }
                }
            }
        }

        // ./modules 2-column grid matching #fx-tour
        item {
            Text(
                text = stringResource(R.string.modules_section),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted
            )
        }
        items(modules.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { mod ->
                    ClayPanel(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(mod.tag)
                            .clickable(onClick = mod.onClick),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayInsetBox(
                                    modifier = Modifier.size(38.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = mod.icon,
                                            contentDescription = null,
                                            tint = mod.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = mod.index,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textDim
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = mod.title.uppercase(Locale.US),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mod.subtitle,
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
