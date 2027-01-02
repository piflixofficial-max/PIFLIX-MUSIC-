package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.DownloadDone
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.MotionTokens
import com.example.ui.components.PiFlixIntroSplash
import com.example.ui.components.PillTabSpec
import com.example.ui.components.PushOverDrawerContainer
import com.example.ui.components.QuickMenuAction
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.components.sheetBackdropDepth
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.NowPlayingOverlay
import com.example.ui.screens.PartyAndStatsScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WidgetsGalleryScreen
import com.example.WidgetDeepLink
import com.example.widget.WidgetActions
import com.example.widget.WidgetSnapshotStore
import com.example.widget.WidgetUpdater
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
import kotlin.math.absoluteValue

@Serializable
data object MainTabsRoute

@Serializable
data class PlaylistDetailRoute(
    val playlistId: Int = -1,
    val smartSlug: String = ""
)

@Serializable
data class PartyAndStatsRoute(
    val initialTab: Int = 0
)

@Serializable
data object SettingsRoute

@Serializable
data object WidgetsGalleryRoute

private data class RailTabItem(
    val pageIndex: Int,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun PiFlixAppRoot(
    container: AppContainer,
    widgetDeepLink: WidgetDeepLink? = null,
    onConsumeWidgetDeepLink: () -> Unit = {}
) {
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
    val reduceMotion = LocalReduceMotion.current
    val isAuthedNow = authState is AuthUiState.Authenticated
    var showAuthenticatedShell by remember { mutableStateOf(isAuthedNow) }
    var wasUnauthenticated by remember { mutableStateOf(authState is AuthUiState.Unauthenticated) }

    LaunchedEffect(authState, reduceMotion) {
        when (authState) {
            is AuthUiState.Unauthenticated -> {
                wasUnauthenticated = true
                showAuthenticatedShell = false
            }
            is AuthUiState.Authenticated -> {
                if (wasUnauthenticated && !reduceMotion && !showAuthenticatedShell) {
                    kotlinx.coroutines.delay(460L)
                }
                wasUnauthenticated = false
                showAuthenticatedShell = true
            }
            is AuthUiState.Checking -> Unit
        }
    }

    PiFlixMusicTheme(darkTheme = prefs.isDarkTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = showAuthenticatedShell,
                transitionSpec = {
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) + slideInVertically(tween(220)) { it / 20 }) togetherWith
                        fadeOut(tween(140))
                },
                label = "authShellSwitch"
            ) { isAuthed ->
                if (!isAuthed) {
                    LoginScreen(
                        authState = authState,
                        isDarkTheme = prefs.isDarkTheme,
                        onToggleTheme = { libraryVm.setDarkTheme(!prefs.isDarkTheme) },
                        onLogin = { user, pass -> authVm.login(user, pass) },
                        onSetMode = { mode -> authVm.setMode(mode) },
                        onRegister = { user, pass -> authVm.register(user, pass) },
                        onForgotPassword = { user -> authVm.forgotPassword(user) }
                    )
                } else {
                    val authed = authState as? AuthUiState.Authenticated
                    AuthenticatedAppShell(
                        container = container,
                        username = authed?.username ?: "Member",
                        isDarkTheme = prefs.isDarkTheme,
                        startInOfflineDownloads = authed?.startInOfflineDownloads == true,
                        widgetDeepLink = widgetDeepLink,
                        onConsumeWidgetDeepLink = onConsumeWidgetDeepLink,
                        libraryVm = libraryVm,
                        playerVm = playerVm,
                        partyStatsVm = partyStatsVm,
                        onMarkOnline = { authVm.markOnline() },
                        onLogout = {
                            partyStatsVm.leaveParty()
                            playerVm.stopAndClear()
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
    startInOfflineDownloads: Boolean,
    widgetDeepLink: WidgetDeepLink?,
    onConsumeWidgetDeepLink: () -> Unit,
    libraryVm: LibraryViewModel,
    playerVm: PlayerViewModel,
    partyStatsVm: PartyAndStatsViewModel,
    onMarkOnline: () -> Unit,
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
    val waitingForWifi by container.offlineDownloadManager.waitingForWifi.collectAsStateWithLifecycle()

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

    val pagerState = rememberPagerState(
        initialPage = if (startInOfflineDownloads) 3 else 0,
        pageCount = { 4 }
    )

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        container.bindMediaSessionService()
        if (startInOfflineDownloads) {
            libraryVm.markOfflineFallback(true)
            snackbarHostState.showSnackbar(context.getString(R.string.servers_unavailable_downloads))
        } else {
            libraryVm.loadAllInitialData()
            partyStatsVm.loadStats()
        }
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
        container.repository.serverUnavailableEvents.collect {
            libraryVm.markOfflineFallback(true)
            navController.popBackStack(MainTabsRoute, inclusive = false)
            if (pagerState.currentPage != 3) {
                pagerState.animateScrollToPage(3)
            }
            snackbarHostState.showSnackbar(context.getString(R.string.servers_unavailable_downloads))
        }
    }

    LaunchedEffect(Unit) {
        libraryVm.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(statsState.stats) {
        statsState.stats?.let { stats ->
            WidgetSnapshotStore.saveStats(context, stats)
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    LaunchedEffect(libraryState.tracks.size, libraryState.favoriteIds, libraryState.offlineIds) {
        val liked = libraryState.tracks.filter { it.id in libraryState.favoriteIds }
        val featured = (liked + libraryState.offlineTracks + libraryState.tracks).distinctBy { it.id }.take(4)
        WidgetSnapshotStore.saveLibrarySnapshot(
            context = context,
            totalTracks = libraryState.tracks.size.coerceAtLeast(libraryState.offlineIds.size),
            likedCount = libraryState.favoriteIds.size,
            offlineCount = libraryState.offlineIds.size,
            featuredTracks = featured
        )
        WidgetUpdater.updateAllWidgets(context)
    }

    LaunchedEffect(widgetDeepLink, libraryState.tracks) {
        val link = widgetDeepLink ?: return@LaunchedEffect
        val targetTrack = link.trackId?.let { tid ->
            libraryState.tracks.firstOrNull { it.id == tid }
                ?: libraryState.offlineTracks.firstOrNull { it.id == tid }
        }
        if (link.trackId != null && targetTrack == null && libraryState.isLoading) {
            return@LaunchedEffect
        }
        if (targetTrack != null) {
            val ctxList = if (libraryState.tracks.isNotEmpty()) libraryState.tracks else libraryState.offlineTracks
            libraryVm.playTrackInList(targetTrack, ctxList)
            nowPlayingExpanded = true
        } else {
            when (link.destination) {
                WidgetActions.DEST_HOME -> {
                    nowPlayingExpanded = false
                    navController.popBackStack(MainTabsRoute, inclusive = false)
                    pagerState.animateScrollToPage(0)
                }
                WidgetActions.DEST_LIBRARY -> {
                    nowPlayingExpanded = false
                    navController.popBackStack(MainTabsRoute, inclusive = false)
                    libraryVm.updateFilter(LibraryFilter.ALL)
                    pagerState.animateScrollToPage(1)
                }
                WidgetActions.DEST_LIBRARY_SEARCH -> {
                    nowPlayingExpanded = false
                    navController.popBackStack(MainTabsRoute, inclusive = false)
                    libraryVm.updateFilter(LibraryFilter.ALL)
                    pagerState.animateScrollToPage(1)
                    focusSearchNonce++
                }
                WidgetActions.DEST_LIBRARY_LIKED -> {
                    nowPlayingExpanded = false
                    navController.popBackStack(MainTabsRoute, inclusive = false)
                    libraryVm.updateFilter(LibraryFilter.LIKED)
                    pagerState.animateScrollToPage(1)
                }
                WidgetActions.DEST_DOWNLOADS -> {
                    nowPlayingExpanded = false
                    navController.popBackStack(MainTabsRoute, inclusive = false)
                    pagerState.animateScrollToPage(3)
                }
                WidgetActions.DEST_STATS -> {
                    nowPlayingExpanded = false
                    navController.navigate(PartyAndStatsRoute(initialTab = 0))
                }
                WidgetActions.DEST_SETTINGS -> {
                    nowPlayingExpanded = false
                    navController.navigate(SettingsRoute)
                }
                WidgetActions.DEST_SHUFFLE_ALL -> {
                    val pool = if (libraryState.tracks.isNotEmpty()) libraryState.tracks else libraryState.offlineTracks
                    if (pool.isNotEmpty()) {
                        libraryVm.playAll(pool, shuffle = true)
                        nowPlayingExpanded = true
                    } else {
                        navController.popBackStack(MainTabsRoute, inclusive = false)
                        pagerState.animateScrollToPage(1)
                    }
                }
                WidgetActions.DEST_NOW_PLAYING -> {
                    if (playerState.currentTrack != null) {
                        nowPlayingExpanded = true
                    } else {
                        navController.popBackStack(MainTabsRoute, inclusive = false)
                        pagerState.animateScrollToPage(0)
                    }
                }
            }
        }
        onConsumeWidgetDeepLink()
    }
    LaunchedEffect(Unit) {
        playerVm.statusMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(pagerState.currentPage) {
        isNavCondensed = false
    }

    LaunchedEffect(libraryState.isOfflineFallback, startInOfflineDownloads) {
        if (startInOfflineDownloads && !libraryState.isOfflineFallback && !libraryState.isLoading) {
            onMarkOnline()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val isInDetailRoute = remember(backStackEntry) {
        backStackEntry?.destination?.hasRoute(PlaylistDetailRoute::class) == true
    }
    val isInPartyStatsRoute = remember(backStackEntry) {
        backStackEntry?.destination?.hasRoute(PartyAndStatsRoute::class) == true
    }
    val isInSettingsRoute = remember(backStackEntry) {
        backStackEntry?.destination?.hasRoute(SettingsRoute::class) == true
    }
    val isInSecondaryRoute = isInDetailRoute || isInPartyStatsRoute || isInSettingsRoute
    val colors = PiFlixTheme.colors

    val selectTab: (Int) -> Unit = remember(isInSecondaryRoute, navController, scope, pagerState) {
        { pageIndex ->
            menuExpanded = false
            if (isInSecondaryRoute) {
                navController.popBackStack(MainTabsRoute, inclusive = false)
            }
            scope.launch {
                pagerState.animateScrollToPage(pageIndex.coerceIn(0, 3))
            }
        }
    }

    val openPartyOrStats: (Int) -> Unit = remember(navController) {
        { tabIndex ->
            menuExpanded = false
            requestedPartyStatsTab = tabIndex
            navController.navigate(PartyAndStatsRoute(initialTab = tabIndex)) {
                launchSingleTop = true
            }
        }
    }

    val openSettings: () -> Unit = remember(navController) {
        {
            menuExpanded = false
            navController.navigate(SettingsRoute) {
                launchSingleTop = true
            }
        }
    }

    val railItems = remember {
        listOf(
            RailTabItem(0, R.string.nav_home, Icons.Default.Home, "nav_home"),
            RailTabItem(1, R.string.nav_library, Icons.Default.LibraryMusic, "nav_library"),
            RailTabItem(2, R.string.nav_playlists, Icons.AutoMirrored.Filled.QueueMusic, "nav_playlists"),
            RailTabItem(3, R.string.module_downloads, Icons.Default.DownloadDone, "nav_downloads")
        )
    }

    val navHomeLabel = stringResource(R.string.nav_home)
    val navLibraryLabel = stringResource(R.string.nav_library)
    val navPlaylistsLabel = stringResource(R.string.nav_playlists)
    val navDownloadsLabel = stringResource(R.string.module_downloads)

    val pillTabs = remember(
        navHomeLabel,
        navLibraryLabel,
        navPlaylistsLabel,
        navDownloadsLabel,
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
                        onClick = { selectTab(3) }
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
                label = navDownloadsLabel,
                activeIcon = Icons.Filled.DownloadDone,
                inactiveIcon = Icons.Outlined.DownloadDone,
                tag = "nav_downloads",
                shortcuts = emptyList()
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
    val quickSettingsTitle = stringResource(R.string.quick_action_settings)
    val quickSettingsSub = stringResource(R.string.quick_action_settings_sub)

    val quickMenuActions = remember(
        quickShuffleTitle,
        quickNewPlTitle,
        quickImportTitle,
        quickSearchTitle,
        quickPartyTitle,
        quickSettingsTitle,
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
                onClick = { openPartyOrStats(1) }
            ),
            QuickMenuAction(
                title = quickSettingsTitle,
                subtitle = quickSettingsSub,
                icon = Icons.Default.Settings,
                accent = colors.accentGreen,
                tag = "quick_menu_settings",
                onClick = { openSettings() }
            )
        )
    }

    val onToggleThemeLambda = remember(isDarkTheme, libraryVm) {
        { libraryVm.setDarkTheme(!isDarkTheme) }
    }
    val onRefreshLambda = remember(libraryVm) {
        { libraryVm.refreshHome() }
    }
    val onOpenDrawerLambda = remember {
        { drawerOpen = true }
    }
    val onCloseDrawerLambda = remember {
        { drawerOpen = false }
    }
    val onSelectHomeLambda = remember {
        { selectTab(0) }
    }
    val onSelectLibraryLambda = remember(libraryVm) {
        {
            libraryVm.updateFilter(LibraryFilter.ALL)
            selectTab(1)
        }
    }
    val onSelectLikedLambda = remember(libraryVm) {
        {
            libraryVm.updateFilter(LibraryFilter.LIKED)
            selectTab(1)
        }
    }
    val onSelectOfflineLambda = remember {
        { selectTab(3) }
    }
    val onSelectPlaylistsLambda = remember {
        { selectTab(2) }
    }
    val onSelectStatsLambda = remember {
        { openPartyOrStats(0) }
    }
    val onSelectPartyLambda = remember {
        { openPartyOrStats(1) }
    }
    val onSelectSettingsLambda = remember {
        { openSettings() }
    }

    val reduceMotion = LocalReduceMotion.current
    var sheetDragFraction by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playerState.currentTrack?.id) {
        if (playerState.currentTrack == null && nowPlayingExpanded) {
            sheetDragFraction = 0f
            nowPlayingExpanded = false
        }
    }
    val sheetExpansion by animateFloatAsState(
        targetValue = if (nowPlayingExpanded && playerState.currentTrack != null) 1f else 0f,
        animationSpec = if (reduceMotion) tween(MotionTokens.ReducedFadeMs) else MotionTokens.SheetSpring,
        label = "nowPlayingSheetExpansion"
    )
    val effectiveDepth = (sheetExpansion * (1f - sheetDragFraction.coerceIn(0f, 1f))).coerceIn(0f, 1f)

    PushOverDrawerContainer(
        isOpen = drawerOpen,
        username = username,
        isDarkTheme = isDarkTheme,
        offlineCount = homeState.offlineCount,
        likedCount = libraryState.favoriteIds.size,
        onClose = onCloseDrawerLambda,
        onSelectHome = onSelectHomeLambda,
        onSelectLibrary = onSelectLibraryLambda,
        onSelectLiked = onSelectLikedLambda,
        onSelectOffline = onSelectOfflineLambda,
        onSelectPlaylists = onSelectPlaylistsLambda,
        onSelectStats = onSelectStatsLambda,
        onSelectParty = onSelectPartyLambda,
        onSelectSettings = onSelectSettingsLambda,
        onToggleTheme = onToggleThemeLambda,
        onRefresh = onRefreshLambda,
        onLogout = onLogout
    ) {
        @OptIn(ExperimentalSharedTransitionApi::class)
        SharedTransitionLayout(
            modifier = Modifier
                .fillMaxSize()
                .background(if (colors.isDark) Color.Black else colors.canvasBg)
        ) {
            val sharedTransitionScope = this
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .sheetBackdropDepth(effectiveDepth, reduceMotion)
                    .clip(RoundedCornerShape(if (reduceMotion) 0.dp else (18f * effectiveDepth).dp))
                    .background(colors.canvasBg)
            ) {
            val isWide = maxWidth >= 600.dp
            val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val hasMiniPlayer = playerState.currentTrack != null
            val targetBottomClearance = when {
                isWide && hasMiniPlayer -> 92.dp + navBarBottomInset
                isWide -> navBarBottomInset + 16.dp
                hasMiniPlayer -> 164.dp + navBarBottomInset
                else -> 92.dp + navBarBottomInset
            }
            val bottomContentClearance by animateDpAsState(
                targetValue = targetBottomClearance,
                animationSpec = tween(150, easing = FastOutSlowInEasing),
                label = "bottomClearance"
            )
            val contentBottomPadding = remember(bottomContentClearance) {
                PaddingValues(bottom = bottomContentClearance)
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail(
                        containerColor = colors.panelSurface,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        railItems.forEach { item ->
                            val selected = !isInSecondaryRoute && pagerState.currentPage == item.pageIndex
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(item.pageIndex) },
                                icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = colors.accentCrimson,
                                    indicatorColor = colors.accentCrimson,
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
                            enterTransition = {
                                if (reduceMotion) fadeIn(tween(MotionTokens.ReducedFadeMs))
                                else slideInHorizontally(MotionTokens.NavOffsetSpring) { it / 5 } +
                                    fadeIn(tween(180, easing = FastOutSlowInEasing))
                            },
                            exitTransition = {
                                if (reduceMotion) fadeOut(tween(MotionTokens.ReducedFadeMs))
                                else slideOutHorizontally(MotionTokens.NavOffsetSpring) { -it / 6 } +
                                    fadeOut(tween(130, easing = FastOutSlowInEasing))
                            },
                            popEnterTransition = {
                                if (reduceMotion) fadeIn(tween(MotionTokens.ReducedFadeMs))
                                else slideInHorizontally(MotionTokens.NavOffsetSpring) { -it / 6 } +
                                    fadeIn(tween(180, easing = FastOutSlowInEasing))
                            },
                            popExitTransition = {
                                if (reduceMotion) fadeOut(tween(MotionTokens.ReducedFadeMs))
                                else slideOutHorizontally(MotionTokens.NavOffsetSpring) { it / 4 } +
                                    fadeOut(tween(140, easing = FastOutSlowInEasing))
                            },
                            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize()
                        ) {
                            composable<MainTabsRoute> {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                if (!reduceMotion) {
                                                    val rawOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                                    val absOffset = rawOffset.absoluteValue.coerceIn(0f, 1f)
                                                    if (absOffset > 0.002f) {
                                                        val pScale = 1f - (absOffset * 0.036f)
                                                        val pAlpha = 1f - (absOffset * 0.20f)
                                                        scaleX = pScale
                                                        scaleY = pScale
                                                        alpha = pAlpha
                                                        translationX = rawOffset * 18f
                                                    } else {
                                                        scaleX = 1f
                                                        scaleY = 1f
                                                        alpha = 1f
                                                        translationX = 0f
                                                    }
                                                }
                                            }
                                    ) {
                                        when (page) {
                                            0 -> HomeScreen(
                                                homeState = homeState,
                                                username = username,
                                                currentTrackId = playerState.currentTrack?.id,
                                                favoriteIds = libraryState.favoriteIds,
                                                offlineIds = libraryState.offlineIds,
                                                downloads = libraryState.downloads,
                                                isDarkTheme = isDarkTheme,
                                                imageLoader = container.networkModule.imageLoader,
                                                bottomContentPadding = contentBottomPadding,
                                                onToggleTheme = onToggleThemeLambda,
                                                onRefresh = onRefreshLambda,
                                                onOpenDrawer = onOpenDrawerLambda,
                                                onScrollCondenseChange = {
                                                    if (pagerState.currentPage == 0) isNavCondensed = it
                                                },
                                                onResumeTrack = { res ->
                                                    libraryVm.resumeSuspended(res)
                                                    nowPlayingExpanded = true
                                                },
                                                onShuffleAll = {
                                                    libraryVm.shuffleEntireLibrary()
                                                    nowPlayingExpanded = true
                                                },
                                                onOpenSmartMix = { mix ->
                                                    libraryVm.openSmartMix(mix.slug)
                                                    navController.navigate(PlaylistDetailRoute(smartSlug = mix.slug))
                                                },
                                                onOpenUserPlaylist = { pl ->
                                                    libraryVm.openUserPlaylist(pl.id)
                                                    navController.navigate(PlaylistDetailRoute(playlistId = pl.id))
                                                },
                                                onPlayTrackInList = { tr, list ->
                                                    libraryVm.playTrackInList(tr, list)
                                                    nowPlayingExpanded = true
                                                },
                                                onMoreTrackOptions = { tr ->
                                                    sheetFromPlaylistId = null
                                                    sheetTrack = tr
                                                },
                                                onOpenAudioHub = onSelectLibraryLambda,
                                                onOpenLikedSongs = onSelectLikedLambda,
                                                onOpenPlaylists = onSelectPlaylistsLambda,
                                                onOpenOfflineDownloads = onSelectOfflineLambda,
                                                onOpenStats = onSelectStatsLambda,
                                                onOpenWatchParty = onSelectPartyLambda,
                                                onTogglePinPlaylist = { libraryVm.togglePinPlaylist(it) },
                                                onPlayNextTrack = { playerVm.playNext(it) },
                                                onAddToQueueTrack = { playerVm.addToQueue(it) }
                                            )

                                            1 -> LibraryScreen(
                                                state = libraryState,
                                                currentTrackId = playerState.currentTrack?.id,
                                                imageLoader = container.networkModule.imageLoader,
                                                bottomContentPadding = contentBottomPadding,
                                                focusSearchNonce = focusSearchNonce,
                                                onOpenDrawer = onOpenDrawerLambda,
                                                onScrollCondenseChange = {
                                                    if (pagerState.currentPage == 1) isNavCondensed = it
                                                },
                                                onSearchChange = { libraryVm.updateSearchQuery(it) },
                                                onSubmitSearch = { libraryVm.submitSearchImmediate(it) },
                                                onRemoveRecentSearch = { libraryVm.removeRecentSearch(it) },
                                                onClearRecentSearches = { libraryVm.clearRecentSearches() },
                                                onSortChange = { libraryVm.updateSort(it) },
                                                onFilterChange = { libraryVm.updateFilter(it) },
                                                onPlayTrack = { tr ->
                                                    libraryVm.playTrackInList(tr, libraryState.tracks, fromAudioHub = true)
                                                },
                                                onMoreOptions = { tr ->
                                                    sheetFromPlaylistId = null
                                                    sheetTrack = tr
                                                },
                                                onPlayNextTrack = { playerVm.playNext(it) },
                                                onAddToQueueTrack = { playerVm.addToQueue(it) }
                                            )

                                            2 -> PlaylistsScreen(
                                                state = playlistsState,
                                                imageLoader = container.networkModule.imageLoader,
                                                bottomContentPadding = contentBottomPadding,
                                                openCreateNonce = openCreatePlaylistNonce,
                                                openImportNonce = openImportUrlNonce,
                                                onOpenDrawer = onOpenDrawerLambda,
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
                                                },
                                                onTogglePinPlaylist = { libraryVm.togglePinPlaylist(it) }
                                            )

                                            3 -> DownloadsScreen(
                                                libraryState = libraryState,
                                                currentTrackId = playerState.currentTrack?.id,
                                                imageLoader = container.networkModule.imageLoader,
                                                bottomContentPadding = contentBottomPadding,
                                                wifiOnlyDownloads = playerState.preferences.wifiOnlyDownloads,
                                                smartPrecacheNext = playerState.preferences.smartPrecacheNext,
                                                waitingForWifi = waitingForWifi,
                                                onWifiOnlyChange = { enabled ->
                                                    scope.launch { container.settingsDataStore.setWifiOnlyDownloads(enabled) }
                                                },
                                                onSmartPrecacheChange = { enabled ->
                                                    scope.launch { container.settingsDataStore.setSmartPrecacheNext(enabled) }
                                                },
                                                onOpenDrawer = onOpenDrawerLambda,
                                                onScrollCondenseChange = {
                                                    if (pagerState.currentPage == 3) isNavCondensed = it
                                                },
                                                onPlayAll = { tracks, shuffle -> libraryVm.playAll(tracks, shuffle) },
                                                onPlayTrack = { tr: Track, list: List<Track> -> libraryVm.playTrackInList(tr, list) },
                                                onMoreOptions = { tr ->
                                                    sheetTrack = tr
                                                    sheetFromPlaylistId = null
                                                },
                                                onPlayNextTrack = { playerVm.playNext(it) },
                                                onAddToQueueTrack = { playerVm.addToQueue(it) }
                                            )
                                        }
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
                                    onRenamePlaylist = { pid, newName ->
                                        libraryVm.renamePlaylist(pid, newName)
                                    },
                                    onMoveTrack = { pid, from, to ->
                                        libraryVm.moveTrackInPlaylist(pid, from, to)
                                    },
                                    onRemoveTrack = { pid, tid ->
                                        libraryVm.removeTrackFromPlaylist(pid, tid)
                                    },
                                    onOpenAddSongs = {
                                        libraryVm.loadTracksForPlaylistPicker()
                                    },
                                    onAddTrackToPlaylist = { pid, tid ->
                                        libraryVm.addTrackToPlaylist(pid, tid)
                                    },
                                    onPlayTrack = { tr, list -> libraryVm.playTrackInList(tr, list) },
                                    onMoreOptions = { tr ->
                                        sheetFromPlaylistId = if (!detailState.isSmartMix) detailState.playlistId else null
                                        sheetTrack = tr
                                    },
                                    isPinned = detailState.playlistId != null && detailState.playlistId in playlistsState.pinnedPlaylistIds,
                                    onTogglePin = { libraryVm.togglePinPlaylist(it) },
                                    onPlayNextTrack = { playerVm.playNext(it) },
                                    onAddToQueueTrack = { playerVm.addToQueue(it) }
                                )
                            }

                            composable<PartyAndStatsRoute> { entry ->
                                val args = entry.toRoute<PartyAndStatsRoute>()
                                PartyAndStatsScreen(
                                    statsState = statsState,
                                    partyState = partyState,
                                    currentTrack = playerState.currentTrack,
                                    imageLoader = container.networkModule.imageLoader,
                                    bottomContentPadding = contentBottomPadding,
                                    requestedTab = requestedPartyStatsTab ?: args.initialTab,
                                    onConsumeRequestedTab = { requestedPartyStatsTab = null },
                                    onBack = { navController.popBackStack() },
                                    onOpenDrawer = onOpenDrawerLambda,
                                    onScrollCondenseChange = { isNavCondensed = it },
                                    onSelectStatsPeriod = { partyStatsVm.loadStats(it) },
                                    onJoinCodeChange = { partyStatsVm.updateJoinCode(it) },
                                    onJoinParty = { partyStatsVm.joinParty() },
                                    onHostFromCurrentTrack = { tr ->
                                        partyStatsVm.startPartyFromTrack(tr, playerVm.playbackProgress.value.positionMs / 1000.0)
                                    },
                                    onLeaveParty = { partyStatsVm.leaveParty() },
                                    onChatInputChange = { partyStatsVm.updateChatInput(it) },
                                    onSendChat = { partyStatsVm.sendChat() }
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    playerState = playerState,
                                    isDarkTheme = isDarkTheme,
                                    waitingForWifi = waitingForWifi,
                                    bottomContentPadding = contentBottomPadding,
                                    onBack = { navController.popBackStack() },
                                    onOpenDrawer = onOpenDrawerLambda,
                                    onScrollCondenseChange = { isNavCondensed = it },
                                    onAutomixEnabledChange = { playerVm.setAutomixEnabled(it) },
                                    onAutomixSecondsChange = { playerVm.setAutomixSeconds(it) },
                                    onSameAlbumGaplessChange = { playerVm.setSameAlbumGapless(it) },
                                    onNormalizeVolumeChange = { playerVm.setNormalizeVolume(it) },
                                    onVibeEnabledChange = { playerVm.setVibeEnabled(it) },
                                    onEqChange = { b, m, t -> playerVm.setEqBands(b, m, t) },
                                    onSleepTimerSelect = { playerVm.setSleepTimer(it) },
                                    onWifiOnlyChange = { enabled ->
                                        scope.launch { container.settingsDataStore.setWifiOnlyDownloads(enabled) }
                                    },
                                    onSmartPrecacheChange = { enabled ->
                                        scope.launch { container.settingsDataStore.setSmartPrecacheNext(enabled) }
                                    },
                                    onToggleTheme = onToggleThemeLambda,
                                    onOpenWidgets = { navController.navigate(WidgetsGalleryRoute) }
                                )
                            }

                            composable<WidgetsGalleryRoute> {
                                val progress by playerVm.playbackProgress.collectAsStateWithLifecycle()
                                WidgetsGalleryScreen(
                                    playerState = playerState,
                                    progressState = progress,
                                    libraryState = libraryState,
                                    statsState = statsState,
                                    imageLoader = container.networkModule.imageLoader,
                                    bottomContentPadding = contentBottomPadding,
                                    onBack = { navController.popBackStack() },
                                    onOpenDrawer = onOpenDrawerLambda,
                                    onScrollCondenseChange = { isNavCondensed = it },
                                    onPinResultMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = menuExpanded,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { menuExpanded = false }
                                )
                        )
                    }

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
                        androidx.compose.animation.AnimatedVisibility(
                            visible = playerState.currentTrack != null && !menuExpanded && !nowPlayingExpanded,
                            enter = if (reduceMotion) fadeIn(tween(MotionTokens.ReducedFadeMs))
                            else fadeIn(tween(180)) + slideInVertically(MotionTokens.SheetOffsetSpring) { it / 2 },
                            exit = if (reduceMotion) fadeOut(tween(MotionTokens.ReducedFadeMs))
                            else fadeOut(tween(140)) + slideOutVertically(MotionTokens.SheetOffsetSpring) { it / 2 }
                        ) {
                            MiniPlayerBar(
                                playerState = playerState,
                                progressFlow = playerVm.playbackProgress,
                                imageLoader = container.networkModule.imageLoader,
                                glowColors = glowColors,
                                sharedTransitionScope = if (reduceMotion) null else sharedTransitionScope,
                                animatedVisibilityScope = if (reduceMotion) null else this,
                                onExpand = {
                                    sheetDragFraction = 0f
                                    nowPlayingExpanded = true
                                },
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

            androidx.compose.animation.AnimatedVisibility(
                visible = nowPlayingExpanded && playerState.currentTrack != null,
                enter = if (reduceMotion) fadeIn(tween(MotionTokens.ReducedFadeMs))
                else slideInVertically(MotionTokens.SheetOffsetSpring) { (it * 0.92f).toInt() } +
                    fadeIn(tween(220, easing = FastOutSlowInEasing)),
                exit = if (reduceMotion) fadeOut(tween(MotionTokens.ReducedFadeMs))
                else slideOutVertically(MotionTokens.SheetOffsetSpring) { it } +
                    fadeOut(tween(180, easing = FastOutSlowInEasing))
            ) {
                NowPlayingOverlay(
                    playerState = playerState,
                    progressFlow = playerVm.playbackProgress,
                    lyricsState = lyricsState,
                    glowColors = glowColors,
                    imageLoader = container.networkModule.imageLoader,
                    sharedTransitionScope = if (reduceMotion) null else sharedTransitionScope,
                    animatedVisibilityScope = if (reduceMotion) null else this,
                    onDragDismissFraction = { frac -> sheetDragFraction = frac },
                    onCollapse = {
                        sheetDragFraction = 0f
                        nowPlayingExpanded = false
                    },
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
                        partyStatsVm.startPartyFromTrack(tr, playerVm.playbackProgress.value.positionMs / 1000.0)
                        sheetDragFraction = 0f
                        nowPlayingExpanded = false
                        openPartyOrStats(1)
                    },
                    onRefreshLyrics = { playerVm.refreshCurrentLyrics() },
                    onAutoScrollPausedChange = { playerVm.setAutoScrollPaused(it) },
                    onJumpToQueueIndex = { playerVm.jumpToQueueIndex(it) },
                    onMoveQueueItem = { from, to -> playerVm.moveQueueItem(from, to) },
                    onRemoveFromQueue = { playerVm.removeFromQueue(it) },
                    onClearUpcoming = { playerVm.clearUpcomingQueue() },
                    onSaveQueueAsPlaylist = { playerVm.saveQueueAsPlaylist(it) }
                )
            }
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
                openPartyOrStats(1)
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
                        items(playlistsState.userPlaylists, key = { it.id }, contentType = { "user_playlist_dialog" }) { pl ->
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
