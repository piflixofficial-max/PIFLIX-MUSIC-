package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import com.example.ui.components.PiFlixIntroSplash
import com.example.ui.components.PillTabSpec
import com.example.ui.components.PushOverDrawerContainer
import com.example.ui.components.QuickMenuAction
import com.example.ui.components.TrackOptionsSheet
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
            AnimatedContent(
                targetState = authState is AuthUiState.Authenticated,
                transitionSpec = {
                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) + slideInVertically(tween(200)) { it / 20 }) togetherWith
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
                        libraryVm = libraryVm,
                        playerVm = playerVm,
                        partyStatsVm = partyStatsVm,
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
    LaunchedEffect(Unit) {
        playerVm.statusMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(pagerState.currentPage) {
        isNavCondensed = false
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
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
                                slideInHorizontally(tween(170, easing = FastOutSlowInEasing)) { it / 6 } +
                                    fadeIn(tween(140, easing = FastOutSlowInEasing))
                            },
                            exitTransition = {
                                slideOutHorizontally(tween(110, easing = FastOutSlowInEasing)) { -it / 7 } +
                                    fadeOut(tween(100, easing = FastOutSlowInEasing))
                            },
                            popEnterTransition = {
                                slideInHorizontally(tween(170, easing = FastOutSlowInEasing)) { -it / 7 } +
                                    fadeIn(tween(140, easing = FastOutSlowInEasing))
                            },
                            popExitTransition = {
                                slideOutHorizontally(tween(120, easing = FastOutSlowInEasing)) { it / 5 } +
                                    fadeOut(tween(100, easing = FastOutSlowInEasing))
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
                                                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                                                if (pageOffset > 0.002f) {
                                                    val pScale = 1f - (pageOffset * 0.03f)
                                                    val pAlpha = 1f - (pageOffset * 0.16f)
                                                    scaleX = pScale
                                                    scaleY = pScale
                                                    alpha = pAlpha
                                                } else {
                                                    scaleX = 1f
                                                    scaleY = 1f
                                                    alpha = 1f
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
                                                stats = statsState.stats,
                                                downloads = libraryState.downloads,
                                                isDarkTheme = isDarkTheme,
                                                imageLoader = container.networkModule.imageLoader,
                                                bottomContentPadding = contentBottomPadding,
                                                onToggleTheme = onToggleThemeLambda,
                                                onRefresh = onRefreshLambda,
                                                onLogout = onLogout,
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
                                    onToggleTheme = onToggleThemeLambda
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
                            visible = playerState.currentTrack != null && !menuExpanded,
                            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
                            exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 2 }
                        ) {
                            MiniPlayerBar(
                                playerState = playerState,
                                progressFlow = playerVm.playbackProgress,
                                imageLoader = container.networkModule.imageLoader,
                                glowColors = glowColors,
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

            androidx.compose.animation.AnimatedVisibility(
                visible = nowPlayingExpanded && playerState.currentTrack != null,
                enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } +
                    fadeIn(tween(200, easing = FastOutSlowInEasing)),
                exit = slideOutVertically(tween(170, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(140, easing = FastOutSlowInEasing))
            ) {
                NowPlayingOverlay(
                    playerState = playerState,
                    progressFlow = playerVm.playbackProgress,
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
                        partyStatsVm.startPartyFromTrack(tr, playerVm.playbackProgress.value.positionMs / 1000.0)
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
