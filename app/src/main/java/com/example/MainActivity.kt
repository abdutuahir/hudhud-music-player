package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.animation.LocalAnimatedVisibilityScope
import com.example.ui.animation.LocalSharedTransitionScope
import com.example.ui.components.BottomNavBar
import com.example.ui.components.EqualizerSheet
import com.example.ui.components.MiniPlayer
import com.example.ui.components.NavDestination
import com.example.ui.screens.BrowseScreen
import com.example.ui.screens.DlnaBrowserScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.state.MusicViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: MusicViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val primaryAccentColor by viewModel.primaryAccentColor.collectAsStateWithLifecycle(initialValue = "#FA2D48")

            val isDarkTheme = when (uiState.themeMode) {
                "Dark" -> true
                "Light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            MyApplicationTheme(
                darkTheme = isDarkTheme,
                dynamicColor = false,
                accentColorHex = primaryAccentColor
            ) {
                if (!uiState.isSetupCompleted) {
                    SetupWizardScreen(
                        currentThemeMode = uiState.themeMode,
                        currentAccentHex = primaryAccentColor,
                        onThemeModeChange = { viewModel.setThemeMode(it) },
                        onAccentChange = { viewModel.setPrimaryAccentHex(it) },
                        onComplete = { viewModel.completeSetup() }
                    )
                } else {
                    AppleMusicApp(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppleMusicApp(viewModel: MusicViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavDestination.Library.route

    // Runtime Permission Request Flow for Android 13+ READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE
    val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.scanLocalSongs()
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, permissionToRequest) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(permissionToRequest)
        }
    }

    SharedTransitionLayout {
        val sharedTransitionScope = this
        CompositionLocalProvider(
            LocalSharedTransitionScope provides sharedTransitionScope
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    bottomBar = {
                        Column {
                            // Sticky Floating Mini-Player positioned above bottom navbar
                            AnimatedVisibility(
                                visible = uiState.currentSong != null && !uiState.isFullPlayerVisible,
                                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(animationSpec = tween(300)),
                                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(animationSpec = tween(300))
                            ) {
                                val miniPlayerAnimatedScope = this
                                CompositionLocalProvider(
                                    LocalAnimatedVisibilityScope provides miniPlayerAnimatedScope
                                ) {
                                    MiniPlayer(
                                        song = uiState.currentSong,
                                        isPlaying = uiState.isPlaying,
                                        currentPositionMs = uiState.currentPositionMs,
                                        durationMs = uiState.durationMs,
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onSkipNext = { viewModel.skipNext() },
                                        onClick = { viewModel.showFullPlayer(true) }
                                    )
                                }
                            }

                            BottomNavBar(
                                currentRoute = currentRoute,
                                onNavigate = { route ->
                                    if (route != currentRoute) {
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (uiState.selectedPlaylist != null) {
                            PlaylistDetailScreen(
                                playlist = uiState.selectedPlaylist!!,
                                state = uiState,
                                onBack = { viewModel.selectPlaylist(null) },
                                onSongSelect = { song, queue -> viewModel.playSong(song, queue) },
                                onDeletePlaylist = { id -> viewModel.deletePlaylist(id) }
                            )
                        } else {
                            NavHost(
                                navController = navController,
                                startDestination = NavDestination.Library.route
                            ) {
                                composable(NavDestination.Library.route) {
                                    LibraryScreen(
                                        state = uiState,
                                        onSongSelect = { song, queue -> viewModel.playSong(song, queue) },
                                        onSetFilter = { filter -> viewModel.setLibraryFilter(filter) },
                                        onSetSegment = { segment -> viewModel.setLibrarySegment(segment) },
                                        onScanLocal = { viewModel.scanLocalSongs() },
                                        onCreatePlaylist = { title, desc -> viewModel.createPlaylist(title, desc, emptyList()) },
                                        onSelectPlaylist = { playlist -> viewModel.selectPlaylist(playlist) },
                                        onDownloadSong = { song -> viewModel.downloadSong(song) },
                                        onRemoveDownload = { song -> viewModel.removeDownload(song) },
                                        onClearAllDownloads = { viewModel.clearAllDownloads() },
                                        onOpenEqualizer = { viewModel.toggleEqualizerSheet(true) }
                                    )
                                }

                                composable(NavDestination.Browse.route) {
                                    BrowseScreen(
                                        state = uiState,
                                        onSongSelect = { song, queue -> viewModel.playSong(song, queue) }
                                    )
                                }

                                composable(NavDestination.Search.route) {
                                    SearchScreen(
                                        state = uiState,
                                        onSearchQueryChange = { query -> viewModel.onSearchQueryChange(query) },
                                        onSongSelect = { song, queue -> viewModel.playSong(song, queue) }
                                    )
                                }

                                composable(NavDestination.Settings.route) {
                                    SettingsScreen(
                                        crossfadeSeconds = uiState.crossfadeSeconds,
                                        isVolumeNormalized = uiState.isVolumeNormalized,
                                        streamQuality = uiState.streamQuality,
                                        autoPlayHeadphones = uiState.autoPlayHeadphones,
                                        gaplessPlayback = uiState.gaplessPlayback,
                                        themeMode = uiState.themeMode,
                                        primaryAccentHex = uiState.primaryAccentHex,
                                        startScreen = uiState.startScreen,
                                        isCastAutoDiscover = uiState.isCastAutoDiscover,
                                        isDlnaAutoSearch = uiState.isDlnaAutoSearch,
                                        smartShuffleEnabled = uiState.smartShuffleEnabled,
                                        autoResumeOnStartup = uiState.autoResumeOnStartup,
                                        onCrossfadeChange = { viewModel.setCrossfade(it) },
                                        onVolumeNormalizationChange = { viewModel.setVolumeNormalized(it) },
                                        onStreamQualityChange = { viewModel.setStreamQuality(it) },
                                        onAutoPlayHeadphonesChange = { viewModel.setAutoPlayHeadphones(it) },
                                        onGaplessChange = { viewModel.setGaplessPlayback(it) },
                                        onThemeModeChange = { viewModel.setThemeMode(it) },
                                        onPrimaryAccentChange = { viewModel.setPrimaryAccentHex(it) },
                                        onStartScreenChange = { viewModel.setStartScreen(it) },
                                        onCastAutoDiscoverChange = { viewModel.setCastAutoDiscover(it) },
                                        onDlnaAutoSearchChange = { viewModel.setDlnaAutoSearch(it) },
                                        onSmartShuffleChange = { viewModel.toggleSmartShuffle() },
                                        onAutoResumeOnStartupChange = { viewModel.setAutoResumeOnStartup(it) },
                                        onOpenEqualizer = { viewModel.toggleEqualizerSheet(true) },
                                        onOpenDlnaBrowser = { navController.navigate("dlna_browser") },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("dlna_browser") {
                                    DlnaBrowserScreen(
                                        servers = uiState.dlnaServers,
                                        currentServer = uiState.selectedDlnaServer,
                                        folderItems = uiState.dlnaFolderItems,
                                        folderBreadcrumbs = uiState.dlnaBreadcrumbs,
                                        isScanning = uiState.isScanningDlna,
                                        onScanServers = { viewModel.scanDlnaServers() },
                                        onSelectServer = { server -> viewModel.selectDlnaServer(server) },
                                        onOpenFolder = { item -> viewModel.openDlnaFolder(item) },
                                        onNavigateBreadcrumb = { idx -> viewModel.navigateDlnaBreadcrumb(idx) },
                                        onPlayDlnaSong = { song -> viewModel.playDlnaSong(song) },
                                        onBack = {
                                            if (uiState.selectedDlnaServer != null) {
                                                viewModel.resetDlnaSelection()
                                            } else {
                                                navController.popBackStack()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Full Screen Now Playing Overlay
                AnimatedVisibility(
                    visible = uiState.isFullPlayerVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(animationSpec = tween(300)),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(animationSpec = tween(300))
                ) {
                    val fullPlayerAnimatedScope = this
                    CompositionLocalProvider(
                        LocalAnimatedVisibilityScope provides fullPlayerAnimatedScope
                    ) {
                        NowPlayingScreen(
                            state = uiState,
                            onCollapse = { viewModel.showFullPlayer(false) },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onSeekTo = { pos -> viewModel.seekTo(pos) },
                            onSkipNext = { viewModel.skipNext() },
                            onSkipPrevious = { viewModel.skipPrevious() },
                            onToggleShuffle = { viewModel.toggleShuffle() },
                            onToggleRepeat = { viewModel.toggleRepeat() },
                            onToggleFavorite = { song -> viewModel.toggleFavorite(song) },
                            onSetVolume = { vol -> viewModel.setVolume(vol) },
                            onToggleLyrics = { viewModel.toggleLyricsSheet() },
                            onToggleEqualizer = { viewModel.toggleEqualizerSheet() },
                            onDownloadSong = { song -> viewModel.downloadSong(song) },
                            onRemoveDownload = { song -> viewModel.removeDownload(song) }
                        )
                    }
                }

                // Equalizer Bottom Sheet Overlay
                if (uiState.showEqualizerSheet) {
                    EqualizerSheet(
                        isEnabled = uiState.isEqualizerEnabled,
                        bassLevel = uiState.equalizerBass,
                        midLevel = uiState.equalizerMid,
                        trebleLevel = uiState.equalizerTreble,
                        selectedPreset = uiState.equalizerPreset,
                        onToggleEnable = { enabled -> viewModel.toggleEqualizer(enabled) },
                        onLevelsChange = { bass, mid, treble -> viewModel.setEqualizerLevels(bass, mid, treble) },
                        onSelectPreset = { preset -> viewModel.applyEqualizerPreset(preset) },
                        onDismiss = { viewModel.toggleEqualizerSheet(false) }
                    )
                }
            }
        }
    }
}
