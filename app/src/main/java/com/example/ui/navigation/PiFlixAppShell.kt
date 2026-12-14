package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.AppContainer
import com.example.R
import com.example.domain.model.Track
import com.example.ui.components.FloatingPillNavigationBar
import com.example.ui.components.PiFlixIntroSplash
import com.example.ui.components.PillTabSpec
import com.example.ui.components.PushOverDrawerContainer
import com.example.ui.components.QuickMenuAction
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.NowPlayingOverlay
import com.example.ui.screens.PartyAndStatsScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.PiFlixMusicTheme
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PartyAndStatsViewModel
import com.example.ui.viewmodel.PiFlixViewModelFactory
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object MainTabsRoute

@Serializable
data class PlaylistDetailRoute(
    val playlistId: Int = -1,
    val smartSlug: String = ""
)

private data class RailTabItem(
    val pageIndex: Int,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun PiFlixAppRoot(container: AppContainer) {
    val factory = remember(container) { PiFlixViewModelFactory(container) }
    val authVm: AuthViewModel = viewModel(factory = factory)
    val libraryVm: LibraryViewModel = viewModel(factory = factory)
    val playerVm: PlayerViewModel = viewModel(factory = factory)
    val partyStatsVm: PartyAndStatsViewModel = viewModel(factory = factory)

    val authState by authVm.authState.collectAsStateWithLifecycle()
    val prefs by container.settingsDataStore.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.local.PlayerPreferences()
    )
    var showSplash by rememberSaveable { mutableStateOf(true) }

    PiFlixMusicTheme(darkTheme = prefs.isDarkTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = authState) {
                is AuthUiState.Checking, is AuthUiState.Unauthenticated -> {
                    LoginScreen(
                        authState = state,
                        isDarkTheme = prefs.isDarkTheme,
                        onToggleTheme = { libraryVm.setDarkTheme(!prefs.isDarkTheme) },
                        onLogin = { user, pass -> authVm.login(user, pass) }
                    )
                }
                is AuthUiState.Authenticated -> {
                    AuthenticatedAppShell(
                        container = container,
                        username = state.username,
                        isDarkTheme = prefs.isDarkTheme,
                        libraryVm = libraryVm,
                        playerVm = playerVm,
                        partyStatsVm = partyStatsVm,
                        onLogout = {
                            partyStatsVm.leaveParty()
                            authVm.logout()
                        }
                    )
                }
            }

            PiFlixIntroSplash(
                visible = showSplash,
                onFinish = { showSplash = false }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    container: AppContainer,
    username: String,
    isDarkTheme: Boolean,
    libraryVm: LibraryViewModel,
    playerVm: PlayerViewModel,
    partyStatsVm: PartyAndStatsViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val homeState by libraryVm.homeState.collectAsStateWithLifecycle()
    val libraryState by libraryVm.libraryState.collectAsStateWithLifecycle()
    val playlistsState by libraryVm.playlistsState.collectAsStateWithLifecycle()
    val detailState by libraryVm.detailState.collectAsStateWithLifecycle()
    val playerState by playerVm.playerState.collectAsStateWithLifecycle()
    val lyricsState by playerVm.lyricsState.collectAsStateWithLifecycle()
    val glowColors by playerVm.glowColors.collectAsStateWithLifecycle()
    val statsState by partyStatsVm.statsState.collectAsStateWithLifecycle()
    val partyState by partyStatsVm.partyState.collectAsStateWithLifecycle()

    var nowPlayingExpanded by rememberSaveable { mutableStateOf(false) }
    var sheetTrack by remember { mutableStateOf<Track?>(null) }
    var sheetFromPlaylistId by remember { mutableStateOf<Int?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var requestedPartyStatsTab by rememberSaveable { mutableStateOf<Int?>(null) }

    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var isNavCondensed by remember { mutableStateOf(false) }
    var focusSearchNonce by remember { mutableIntStateOf(0) }
    var openCreatePlaylistNonce by remember { mutableIntStateOf(0) }
    var openImportUrlNonce by remember { mutableIntStateOf(0) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        container.bindMediaSessionService()
        libraryVm.loadAllInitialData()
        partyStatsVm.loadStats()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        libraryVm.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        playerVm.statusMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    // Reset pill condensation when switching tabs so labels appear freshly on arrival
    LaunchedEffect(pagerState.currentPage) {
        isNavCondensed = false
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val isInDetailRoute = backStackEntry?.destination?.hasRoute(PlaylistDetailRoute::class) == true
    val colors = PiFlixTheme.colors

    fun selectTab(pageIndex: Int) {
        menuExpanded = false
        if (isInDetailRoute) {
            navController.popBackStack(MainTabsRoute, inclusive = false)
        }
        scope.launch {
            pagerState.animateScrollToPage(pageIndex.coerceIn(0, 3))
        }
    }

    val railItems = remember {
        listOf(
            RailTabItem(0, R.string.nav_home, Icons.Default.Home, "nav_home"),
            RailTabItem(1, R.string.nav_library, Icons.Default.LibraryMusic, "nav_library"),
            RailTabItem(2, R.string.nav_playlists, Icons.AutoMirrored.Filled.QueueMusic, "nav_playlists"),
            RailTabItem(3, R.string.nav_party_stats, Icons.Default.GraphicEq, "nav_party_stats")
        )
    }

    val navHomeLabel = stringResource(R.string.nav_home)
    val navLibraryLabel = stringResource(R.string.nav_library)
    val navPlaylistsLabel = stringResource(R.string.nav_playlists)
    val navStatsLabel = stringResource(R.string.nav_party_stats)

    val pillTabs = remember(
        navHomeLabel,
        navLibraryLabel,
        navPlaylistsLabel,
        navStatsLabel,
        homeState.resumeTrack,
        colors
    ) {
        listOf(
            PillTabSpec(
                index = 0,
                label = navHomeLabel,
                activeIcon = Icons.Filled.Home,
                inactiveIcon = Icons.Outlined.Home,
                tag = "nav_home",
                shortcuts = buildList {
                    add(
                        QuickMenuAction(
                            title = "Shuffle Library",
                            subtitle = "Instant random mix",
                            icon = Icons.Default.Shuffle,
                            accent = colors.accentCrimson,
                            tag = "shortcut_home_shuffle",
                            onClick = { libraryVm.shuffleEntireLibrary() }
                        )
                    )
                    homeState.resumeTrack?.let { res ->
                        add(
                            QuickMenuAction(
                                title = "Resume Last Track",
                                subtitle = res.title.orEmpty(),
                                icon = Icons.Default.Home,
                                accent = colors.accentCopperBright,
                                tag = "shortcut_home_resume",
                                onClick = { libraryVm.resumeSuspended(res) }
                            )
                        )
                    }
                    add(
                        QuickMenuAction(
                            title = "Sync Home Index",
                            subtitle = "Refresh smart mixes & recent tracks",
                            icon = Icons.Default.Refresh,
                            accent = colors.accentGreen,
                            tag = "shortcut_home_refresh",
                            onClick = { libraryVm.refreshHome() }
                        )
                    )
                }
            ),
            PillTabSpec(
                index = 1,
                label = navLibraryLabel,
                activeIcon = Icons.Filled.LibraryMusic,
                inactiveIcon = Icons.Outlined.LibraryMusic,
                tag = "nav_library",
                shortcuts = listOf(
                    QuickMenuAction(
                        title = "Focus Thumb Search",
                        subtitle = "Search songs, artists & albums",
                        icon = Icons.Default.Search,
                        accent = colors.accentCrimson,
                        tag = "shortcut_lib_search",
                        onClick = {
                            selectTab(1)
                            focusSearchNonce++
                        }
                    ),
                    QuickMenuAction(
                        title = "Liked Songs",
                        subtitle = "Filter by favorites",
                        icon = Icons.Default.Favorite,
                        accent = colors.accentCrimson,
                        tag = "shortcut_lib_liked",
                        onClick = {
                            libraryVm.updateFilter(LibraryFilter.LIKED)
                            selectTab(1)
                        }
                    ),
                    QuickMenuAction(
                        title = "Offline Saved",
                        subtitle = "Cached tracks on device",
                        icon = Icons.Default.DownloadDone,
                        accent = colors.accentGreen,
                        tag = "shortcut_lib_offline",
                        onClick = {
                            libraryVm.updateFilter(LibraryFilter.OFFLINE)
                            selectTab(1)
                        }
                    )
                )
            ),
            PillTabSpec(
                index = 2,
                label = navPlaylistsLabel,
                activeIcon = Icons.AutoMirrored.Filled.QueueMusic,
                inactiveIcon = Icons.AutoMirrored.Outlined.QueueMusic,
                tag = "nav_playlists",
                shortcuts = listOf(
                    QuickMenuAction(
                        title = "Create New Playlist",
                        subtitle = "Build a custom collection",
                        icon = Icons.Default.AddCircle,
                        accent = colors.accentCrimson,
                        tag = "shortcut_pl_new",
                        onClick = {
                            selectTab(2)
                            openCreatePlaylistNonce++
                        }
                    ),
                    QuickMenuAction(
                        title = "Import Spotify / YouTube",
                        subtitle = "Paste a track or playlist URL",
                        icon = Icons.Default.Link,
                        accent = colors.accentCopperBright,
                        tag = "shortcut_pl_import",
                        onClick = {
                            selectTab(2)
                            openImportUrlNonce++
                        }
                    )
                )
            ),
            PillTabSpec(
                index = 3,
                label = navStatsLabel,
                activeIcon = Icons.Filled.GraphicEq,
                inactiveIcon = Icons.Outlined.GraphicEq,
                tag = "nav_party_stats",
                shortcuts = listOf(
                    QuickMenuAction(
                        title = "Listening Stats",
                        subtitle = "Top tracks & listening minutes",
                        icon = Icons.Default.BarChart,
                        accent = colors.accentCopperBright,
                        tag = "shortcut_stats_view",
                        onClick = {
                            requestedPartyStatsTab = 0
                            selectTab(3)
                        }
                    ),
                    QuickMenuAction(
                        title = "Listen Party Room",
                        subtitle = "Host or join synced playback",
                        icon = Icons.Default.Groups,
                        accent = colors.accentCrimson,
                        tag = "shortcut_party_view",
                        onClick = {
                            requestedPartyStatsTab = 1
                            selectTab(3)
                        }
                    )
                )
            )
        )
    }

    val quickShuffleTitle = stringResource(R.string.quick_action_shuffle)
    val quickShuffleSub = stringResource(R.string.quick_action_shuffle_sub)
    val quickNewPlTitle = stringResource(R.string.quick_action_new_playlist)
    val quickNewPlSub = stringResource(R.string.quick_action_new_playlist_sub)
    val quickImportTitle = stringResource(R.string.quick_action_import)
    val quickImportSub = stringResource(R.string.quick_action_import_sub)
    val quickSearchTitle = stringResource(R.string.quick_action_search)
    val quickSearchSub = stringResource(R.string.quick_action_search_sub)
    val quickPartyTitle = stringResource(R.string.quick_action_party)
    val quickPartySub = stringResource(R.string.quick_action_party_sub)

    val quickMenuActions = remember(
        quickShuffleTitle,
        quickNewPlTitle,
        quickImportTitle,
        quickSearchTitle,
        quickPartyTitle,
        colors
    ) {
        listOf(
            QuickMenuAction(
                title = quickShuffleTitle,
                subtitle = quickShuffleSub,
                icon = Icons.Default.Shuffle,
                accent = colors.accentCrimson,
                tag = "quick_menu_shuffle",
                onClick = { libraryVm.shuffleEntireLibrary() }
            ),
            QuickMenuAction(
                title = quickSearchTitle,
                subtitle = quickSearchSub,
                icon = Icons.Default.Search,
                accent = colors.accentCopperBright,
                tag = "quick_menu_search",
                onClick = {
                    selectTab(1)
                    focusSearchNonce++
                }
            ),
            QuickMenuAction(
                title = quickNewPlTitle,
                subtitle = quickNewPlSub,
                icon = Icons.Default.AddCircle,
                accent = colors.accentCrimson,
                tag = "quick_menu_new_playlist",
                onClick = {
                    selectTab(2)
                    openCreatePlaylistNonce++
                }
            ),
            QuickMenuAction(
                title = quickImportTitle,
                subtitle = quickImportSub,
                icon = Icons.Default.Link,
                accent = colors.accentGreen,
                tag = "quick_menu_import",
                onClick = {
                    selectTab(2)
                    openImportUrlNonce++
                }
            ),
            QuickMenuAction(
                title = quickPartyTitle,
                subtitle = quickPartySub,
                icon = Icons.Default.Groups,
                accent = colors.accentCopperBright,
                tag = "quick_menu_party",
                onClick = {
                    requestedPartyStatsTab = 1
                    selectTab(3)
                }
            )
        )
    }

    // Pattern #7: Push-over side drawer wrapping the authenticated experience
    PushOverDrawerContainer(
        isOpen = drawerOpen,
        username = username,
        isDarkTheme = isDarkTheme,
        offlineCount = homeState.offlineCount,
        likedCount = libraryState.favoriteIds.size,
        onClose = { drawerOpen = false },
        onSelectHome = { selectTab(0) },
        onSelectLibrary = {
            libraryVm.updateFilter(LibraryFilter.ALL)
            selectTab(1)
        },
        onSelectLiked = {
            libraryVm.updateFilter(LibraryFilter.LIKED)
            selectTab(1)
        },
        onSelectOffline = {
            libraryVm.updateFilter(LibraryFilter.OFFLINE)
            selectTab(1)
        },
        onSelectPlaylists = { selectTab(2) },
        onSelectStats = {
            requestedPartyStatsTab = 0
            selectTab(3)
        },
        onSelectParty = {
            requestedPartyStatsTab = 1
            selectTab(3)
        },
        onToggleTheme = { libraryVm.setDarkTheme(!isDarkTheme) },
        onRefresh = { libraryVm.refreshHome() },
        onLogout = onLogout
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBg)
        ) {
            val isWide = maxWidth >= 600.dp
            val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val hasMiniPlayer = playerState.currentTrack != null
            val bottomContentClearance = when {
                isWide && hasMiniPlayer -> 92.dp + navBarBottomInset
                isWide -> navBarBottomInset + 16.dp
                hasMiniPlayer -> 158.dp + navBarBottomInset
                else -> 88.dp + navBarBottomInset
            }
            val contentBottomPadding = PaddingValues(bottom = bottomContentClearance)

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail(
                        containerColor = colors.panelSurface,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        railItems.forEach { item ->
                            val selected = !isInDetailRoute && pagerState.currentPage == item.pageIndex
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(item.pageIndex) },
                                icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.accentCrimson,
                                    selectedTextColor = colors.accentCrimson,
                                    indicatorColor = colors.accentCrimson.copy(alpha = 0.16f),
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = MainTabsRoute,
                            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize()
                        ) {
                            composable<MainTabsRoute> {
                                // Pattern #4: Swipe horizontally sideways between all 4 main tabs
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    when (page) {
                                        0 -> HomeScreen(
                                            homeState = homeState,
                                            username = username,
                                            currentTrackId = playerState.currentTrack?.id,
                                            favoriteIds = libraryState.favoriteIds,
                                            downloads = libraryState.downloads,
                                            isDarkTheme = isDarkTheme,
                                            imageLoader = container.networkModule.imageLoader,
                                            bottomContentPadding = contentBottomPadding,
                                            onToggleTheme = { libraryVm.setDarkTheme(!isDarkTheme) },
                                            onRefresh = { libraryVm.refreshHome() },
                                            onLogout = onLogout,
                                            onOpenDrawer = { drawerOpen = true },
                                            onScrollCondenseChange = {
                                                if (pagerState.currentPage == 0) isNavCondensed = it
                                            },
                                            onResumeTrack = { res -> libraryVm.resumeSuspended(res) },
                                            onShuffleAll = { libraryVm.shuffleEntireLibrary() },
                                            onOpenSmartMix = { mix ->
                                                libraryVm.openSmartMix(mix.slug)
                                                navController.navigate(PlaylistDetailRoute(smartSlug = mix.slug))
                                            },
                                            onOpenUserPlaylist = { pl ->
                                                libraryVm.openUserPlaylist(pl.id)
                                                navController.navigate(PlaylistDetailRoute(playlistId = pl.id))
                                            },
                                            onPlayTrackInList = { tr, list -> libraryVm.playTrackInList(tr, list) },
                                            onMoreTrackOptions = { tr ->
                                                sheetFromPlaylistId = null
                                                sheetTrack = tr
                                            },
                                            onOpenAudioHub = {
                                                libraryVm.updateFilter(LibraryFilter.ALL)
                                                selectTab(1)
                                            },
                                            onOpenLikedSongs = {
                                                libraryVm.updateFilter(LibraryFilter.LIKED)
                                                selectTab(1)
                                            },
                                            onOpenPlaylists = { selectTab(2) },
                                            onOpenOfflineDownloads = {
                                                libraryVm.updateFilter(LibraryFilter.OFFLINE)
                                                selectTab(1)
                                            },
                                            onOpenStats = {
                                                requestedPartyStatsTab = 0
                                                selectTab(3)
                                            },
                                            onOpenWatchParty = {
                                                requestedPartyStatsTab = 1
                                                selectTab(3)
                                            }
                                        )

                                        1 -> LibraryScreen(
                                            state = libraryState,
                                            currentTrackId = playerState.currentTrack?.id,
                                            imageLoader = container.networkModule.imageLoader,
                                            bottomContentPadding = contentBottomPadding,
                                            focusSearchNonce = focusSearchNonce,
                                            onOpenDrawer = { drawerOpen = true },
                                            onScrollCondenseChange = {
                                                if (pagerState.currentPage == 1) isNavCondensed = it
                                            },
                                            onSearchChange = { libraryVm.updateSearchQuery(it) },
                                            onSortChange = { libraryVm.updateSort(it) },
                                            onFilterChange = { libraryVm.updateFilter(it) },
                                            onPlayTrack = { tr ->
                                                libraryVm.playTrackInList(tr, libraryState.tracks, fromAudioHub = true)
                                            },
                                            onMoreOptions = { tr ->
                                                sheetFromPlaylistId = null
                                                sheetTrack = tr
                                            }
                                        )

                                        2 -> PlaylistsScreen(
                                            state = playlistsState,
                                            imageLoader = container.networkModule.imageLoader,
                                            bottomContentPadding = contentBottomPadding,
                                            openCreateNonce = openCreatePlaylistNonce,
                                            openImportNonce = openImportUrlNonce,
                                            onOpenDrawer = { drawerOpen = true },
                                            onScrollCondenseChange = {
                                                if (pagerState.currentPage == 2) isNavCondensed = it
                                            },
                                            onCreatePlaylist = { libraryVm.createPlaylist(it) },
                                            onImportUrl = { libraryVm.importPlaylistUrl(it) },
                                            onOpenSmartMix = { mix ->
                                                libraryVm.openSmartMix(mix.slug)
                                                navController.navigate(PlaylistDetailRoute(smartSlug = mix.slug))
                                            },
                                            onOpenUserPlaylist = { pl ->
                                                libraryVm.openUserPlaylist(pl.id)
                                                navController.navigate(PlaylistDetailRoute(playlistId = pl.id))
                                            }
                                        )

                                        3 -> PartyAndStatsScreen(
                                            statsState = statsState,
                                            partyState = partyState,
                                            currentTrack = playerState.currentTrack,
                                            imageLoader = container.networkModule.imageLoader,
                                            bottomContentPadding = contentBottomPadding,
                                            requestedTab = requestedPartyStatsTab,
                                            onConsumeRequestedTab = { requestedPartyStatsTab = null },
                                            onOpenDrawer = { drawerOpen = true },
                                            onScrollCondenseChange = {
                                                if (pagerState.currentPage == 3) isNavCondensed = it
                                            },
                                            onSelectStatsPeriod = { partyStatsVm.loadStats(it) },
                                            onJoinCodeChange = { partyStatsVm.updateJoinCode(it) },
                                            onJoinParty = { partyStatsVm.joinParty() },
                                            onHostFromCurrentTrack = { tr ->
                                                partyStatsVm.startPartyFromTrack(tr, playerState.positionMs / 1000.0)
                                            },
                                            onLeaveParty = { partyStatsVm.leaveParty() },
                                            onChatInputChange = { partyStatsVm.updateChatInput(it) },
                                            onSendChat = { partyStatsVm.sendChat() }
                                        )
                                    }
                                }
                            }

                            composable<PlaylistDetailRoute> { entry ->
                                val args = entry.toRoute<PlaylistDetailRoute>()
                                LaunchedEffect(args.playlistId, args.smartSlug) {
                                    if (args.smartSlug.isNotBlank() && detailState.smartSlug != args.smartSlug) {
                                        libraryVm.openSmartMix(args.smartSlug)
                                    } else if (args.playlistId > 0 && detailState.playlistId != args.playlistId) {
                                        libraryVm.openUserPlaylist(args.playlistId)
                                    }
                                }
                                PlaylistDetailScreen(
                                    state = detailState,
                                    currentTrackId = playerState.currentTrack?.id,
                                    favoriteIds = libraryState.favoriteIds,
                                    downloads = libraryState.downloads,
                                    imageLoader = container.networkModule.imageLoader,
                                    bottomContentPadding = contentBottomPadding,
                                    onScrollCondenseChange = { isNavCondensed = it },
                                    onBack = { navController.popBackStack() },
                                    onPlayAll = { shuffle -> libraryVm.playAll(detailState.tracks, shuffle) },
                                    onDownloadAll = { tracks -> libraryVm.downloadAllOffline(tracks) },
                                    onDeletePlaylist = { pid ->
                                        libraryVm.deletePlaylist(pid) { navController.popBackStack() }
                                    },
                                    onPlayTrack = { tr, list -> libraryVm.playTrackInList(tr, list) },
                                    onMoreOptions = { tr ->
                                        sheetFromPlaylistId = if (!detailState.isSmartMix) detailState.playlistId else null
                                        sheetTrack = tr
                                    }
                                )
                            }
                        }
                    }

                    // Dim backdrop behind expanded bottom menu (#3 Grows into a menu)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = menuExpanded,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { menuExpanded = false }
                                )
                        )
                    }

                    // Bottom floating dock: Snackbar + MiniPlayerBar + FloatingPillNavigationBar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        if (playerState.currentTrack != null && !menuExpanded) {
                            MiniPlayerBar(
                                playerState = playerState,
                                imageLoader = container.networkModule.imageLoader,
                                onExpand = { nowPlayingExpanded = true },
                                onTogglePlayPause = { playerVm.togglePlayPause() },
                                onSkipNext = { playerVm.skipToNext() },
                                onToggleFavorite = { playerVm.toggleCurrentFavorite() },
                                onSkipPrevious = { playerVm.skipToPrevious() },
                                onToggleShuffle = { playerVm.toggleShuffle() },
                                onCycleRepeat = { playerVm.cycleRepeatMode() },
                                onDownloadOffline = { tr ->
                                    if (tr.isOfflineCached) libraryVm.removeOffline(tr.id) else libraryVm.downloadOffline(tr)
                                },
                                onStartVibe = { tr -> playerVm.startVibeQueue(tr) },
                                onToggleAutomix = {
                                    playerVm.setAutomixEnabled(!playerState.preferences.automixEnabled)
                                },
                                modifier = Modifier.widthIn(max = 600.dp)
                            )
                        }
                        if (!isWide) {
                            FloatingPillNavigationBar(
                                tabs = pillTabs,
                                selectedIndex = pagerState.currentPage,
                                isCondensed = isNavCondensed,
                                menuExpanded = menuExpanded,
                                onToggleMenu = { menuExpanded = !menuExpanded },
                                onDismissMenu = { menuExpanded = false },
                                onSelectTab = { idx -> selectTab(idx) },
                                quickMenuActions = quickMenuActions
                            )
                        }
                    }
                }
            }

            // Full-Screen Now Playing Overlay (also supports Swipe Back Anywhere via NowPlayingOverlay)
            AnimatedVisibility(
                visible = nowPlayingExpanded && playerState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                NowPlayingOverlay(
                    playerState = playerState,
                    lyricsState = lyricsState,
                    glowColors = glowColors,
                    imageLoader = container.networkModule.imageLoader,
                    onCollapse = { nowPlayingExpanded = false },
                    onTogglePlayPause = { playerVm.togglePlayPause() },
                    onSeekTo = { playerVm.seekTo(it) },
                    onSkipNext = { playerVm.skipToNext() },
                    onSkipPrevious = { playerVm.skipToPrevious() },
                    onToggleShuffle = { playerVm.toggleShuffle() },
                    onCycleRepeat = { playerVm.cycleRepeatMode() },
                    onToggleFavorite = { playerVm.toggleCurrentFavorite() },
                    onStartVibe = { tr -> playerVm.startVibeQueue(tr) },
                    onStartAutoMix = { tr -> playerVm.startAutoMixSet(tr) },
                    onDownloadOffline = { tr ->
                        if (tr.isOfflineCached) libraryVm.removeOffline(tr.id) else libraryVm.downloadOffline(tr)
                    },
                    onStartParty = { tr ->
                        partyStatsVm.startPartyFromTrack(tr, playerState.positionMs / 1000.0)
                        nowPlayingExpanded = false
                        requestedPartyStatsTab = 1
                        selectTab(3)
                    },
                    onRefreshLyrics = { playerVm.refreshCurrentLyrics() },
                    onAutoScrollPausedChange = { playerVm.setAutoScrollPaused(it) },
                    onJumpToQueueIndex = { playerVm.jumpToQueueIndex(it) },
                    onMoveQueueItem = { from, to -> playerVm.moveQueueItem(from, to) },
                    onRemoveFromQueue = { playerVm.removeFromQueue(it) },
                    onClearUpcoming = { playerVm.clearUpcomingQueue() },
                    onSaveQueueAsPlaylist = { playerVm.saveQueueAsPlaylist(it) },
                    onAutomixEnabledChange = { playerVm.setAutomixEnabled(it) },
                    onAutomixSecondsChange = { playerVm.setAutomixSeconds(it) },
                    onSameAlbumGaplessChange = { playerVm.setSameAlbumGapless(it) },
                    onNormalizeVolumeChange = { playerVm.setNormalizeVolume(it) },
                    onVibeEnabledChange = { playerVm.setVibeEnabled(it) },
                    onEqChange = { b, m, t -> playerVm.setEqBands(b, m, t) },
                    onSleepTimerSelect = { playerVm.setSleepTimer(it) }
                )
            }
        }
    }

    sheetTrack?.let { tr ->
        TrackOptionsSheet(
            track = tr,
            isFavorite = tr.id in libraryState.favoriteIds,
            showRemoveFromPlaylist = sheetFromPlaylistId != null,
            imageLoader = container.networkModule.imageLoader,
            onDismiss = { sheetTrack = null },
            onPlayNow = { libraryVm.playTrackInList(tr, listOf(tr)) },
            onPlayNext = { playerVm.playNext(tr) },
            onAddToQueue = { playerVm.addToQueue(tr) },
            onStartVibe = { playerVm.startVibeQueue(tr) },
            onStartAutoMix = { playerVm.startAutoMixSet(tr) },
            onToggleFavorite = { libraryVm.toggleFavorite(tr.id) },
            onAddToPlaylist = { addToPlaylistTrack = tr },
            onToggleOffline = {
                if (tr.isOfflineCached) libraryVm.removeOffline(tr.id) else libraryVm.downloadOffline(tr)
            },
            onStartWatchParty = {
                partyStatsVm.startPartyFromTrack(tr, 0.0)
                requestedPartyStatsTab = 1
                selectTab(3)
            },
            onRemoveFromPlaylist = sheetFromPlaylistId?.let { pid ->
                { libraryVm.removeTrackFromPlaylist(pid, tr.id) }
            }
        )
    }

    addToPlaylistTrack?.let { tr ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTrack = null },
            containerColor = colors.panelSurface,
            title = { Text(stringResource(R.string.action_add_to_playlist), color = colors.textPrimary) },
            text = {
                if (playlistsState.userPlaylists.isEmpty()) {
                    Text("No playlists yet. Create one in the Playlists tab.", color = colors.textMuted)
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(playlistsState.userPlaylists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        libraryVm.addTrackToPlaylist(pl.id, tr.id)
                                        addToPlaylistTrack = null
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                            ) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addToPlaylistTrack = null }) {
                    Text(stringResource(R.string.cancel_btn))
                }
            }
        )
    }
}
