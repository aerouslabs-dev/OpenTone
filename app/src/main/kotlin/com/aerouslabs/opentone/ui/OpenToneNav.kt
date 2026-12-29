package com.aerouslabs.opentone.ui

import android.net.Uri
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.pointer.pointerInput
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.motion.HeartBurstButton
import com.aerouslabs.opentone.core.designsystem.motion.LocalAnimatedVisibilityScope
import com.aerouslabs.opentone.core.designsystem.motion.LocalHapticsEnabled
import com.aerouslabs.opentone.core.designsystem.motion.LocalSharedTransitionScope
import com.aerouslabs.opentone.core.designsystem.motion.MorphingPlayPauseIcon
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneMotionTokens
import com.aerouslabs.opentone.core.designsystem.motion.rememberEffectiveReduceMotion
import kotlin.math.abs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aerouslabs.opentone.MainActivity
import com.aerouslabs.opentone.core.data.ThemeMode
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.designsystem.theme.Motion
import com.aerouslabs.opentone.core.designsystem.theme.OpenToneTheme
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.model.PlaybackState
import com.aerouslabs.opentone.core.model.PlaybackStatus
import com.aerouslabs.opentone.ui.screens.BootSplashScreen
import com.aerouslabs.opentone.ui.screens.DetailScreen
import com.aerouslabs.opentone.ui.screens.EqualizerScreen
import com.aerouslabs.opentone.ui.screens.AlbumsScreen
import com.aerouslabs.opentone.ui.screens.ExploreScreen
import com.aerouslabs.opentone.ui.screens.GlassDialog
import com.aerouslabs.opentone.ui.screens.LibraryScreen
import com.aerouslabs.opentone.ui.screens.ListeningJournalScreen
import com.aerouslabs.opentone.ui.screens.NowPlayingScreen
import com.aerouslabs.opentone.ui.screens.OnboardingScreen
import com.aerouslabs.opentone.ui.screens.OpenToneSettingsScreen
import com.aerouslabs.opentone.ui.screens.QueueScreen
import com.aerouslabs.opentone.ui.screens.SearchScreen
import com.aerouslabs.opentone.ui.screens.TrackArtwork
import com.aerouslabs.opentone.ui.screens.bouncyPress
import com.aerouslabs.opentone.ui.settings.AboutScreen
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.MainViewModel

object NavRoutes {
    const val EXPLORE = "explore"
    const val SEARCH = "search"
    const val NOW_PLAYING = "now_playing"
    const val LIBRARY = "library"
    const val ALBUMS = "albums"
    const val QUEUE = "queue"
    const val JOURNAL = "journal"
    const val EQUALIZER = "equalizer"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val DETAIL = "detail/{kind}/{id}"

    fun detail(kind: DetailKind, id: String): String = "detail/${kind.name}/${Uri.encode(id)}"
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun OpenToneAppShell(
    onDarkThemeChanged: (Boolean) -> Unit = {},
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val settingsReady by mainViewModel.settingsReady.collectAsStateWithLifecycle()
    val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
    val onboarded by mainViewModel.onboarded.collectAsStateWithLifecycle()
    val userReduceMotion by mainViewModel.reduceMotion.collectAsStateWithLifecycle()
    val reduceMotion = rememberEffectiveReduceMotion(userReduceMotion)
    val hapticsEnabled by mainViewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val floatingLyrics by mainViewModel.floatingLyrics.collectAsStateWithLifecycle()
    val playback by mainViewModel.playbackState.collectAsStateWithLifecycle()
    val isCurrentLiked by mainViewModel.isCurrentLiked.collectAsStateWithLifecycle()
    val positionMs by mainViewModel.positionMs.collectAsStateWithLifecycle()
    val currentLyricsPair by mainViewModel.currentLyrics.collectAsStateWithLifecycle()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.BLACK_GLASS -> true
    }

    LaunchedEffect(darkTheme) {
        onDarkThemeChanged(darkTheme)
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(
        NavRoutes.EXPLORE,
        NavRoutes.ALBUMS,
        NavRoutes.SEARCH,
        NavRoutes.JOURNAL,
        NavRoutes.LIBRARY,
    )

    val wrappedPopupYear by mainViewModel.wrappedPopupYear.collectAsStateWithLifecycle()
    val newYearPopupYear by mainViewModel.newYearPopupYear.collectAsStateWithLifecycle()
    val wrappedReport by mainViewModel.wrappedReport.collectAsStateWithLifecycle()
    val eligibleWrappedYear by mainViewModel.eligibleWrappedYear.collectAsStateWithLifecycle()
    val newYearTracks by mainViewModel.newYearPlaylistTracks.collectAsStateWithLifecycle()
    val activeNewYear = mainViewModel.activeNewYear
    var showWrappedOverlay by rememberSaveable { mutableStateOf(false) }
    var showWrappedPrompt by rememberSaveable { mutableStateOf(false) }
    var showNewYearDialog by rememberSaveable { mutableStateOf(false) }

    val nowPlayingAsked by MainActivity.NowPlayingAsked.collectAsStateWithLifecycle()
    val pendingShareLink by com.aerouslabs.opentone.share.ShareLinkBus.pending.collectAsStateWithLifecycle()
    val pendingAlbumLink by com.aerouslabs.opentone.share.ShareLinkBus.pendingAlbum.collectAsStateWithLifecycle()
    var splashAnimDone by rememberSaveable { mutableStateOf(nowPlayingAsked || pendingShareLink != null || pendingAlbumLink != null) }
    val showBootSplash = !splashAnimDone || !settingsReady
    LaunchedEffect(nowPlayingAsked, pendingShareLink, pendingAlbumLink) {
        if (nowPlayingAsked || pendingShareLink != null || pendingAlbumLink != null) {
            splashAnimDone = true
        }
    }
    LaunchedEffect(settingsReady, onboarded, showBootSplash, eligibleWrappedYear, wrappedPopupYear, activeNewYear, newYearPopupYear) {
        if (!settingsReady || !onboarded || showBootSplash) return@LaunchedEffect
        val readyWrappedYear = eligibleWrappedYear
        if (activeNewYear != null && newYearPopupYear < activeNewYear) {
            showNewYearDialog = true
        } else if (readyWrappedYear != null && wrappedPopupYear < readyWrappedYear) {
            showWrappedPrompt = true
        }
    }
    LaunchedEffect(settingsReady, onboarded, pendingAlbumLink) {
        val album = pendingAlbumLink ?: return@LaunchedEffect
        if (settingsReady && onboarded) {
            splashAnimDone = true
            com.aerouslabs.opentone.share.ShareLinkBus.consumeAlbum()
            mainViewModel.importSharedAlbum(album) { localId ->
                navController.navigate(NavRoutes.detail(DetailKind.LOCAL_PLAYLIST, localId.toString()))
            }
        }
    }
    LaunchedEffect(nowPlayingAsked, playback.hasMedia) {
        if (nowPlayingAsked && playback.hasMedia) {
            splashAnimDone = true
            MainActivity.NowPlayingAsked.value = false
            navController.navigate(NavRoutes.NOW_PLAYING) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(settingsReady, onboarded, pendingShareLink) {
        val link = pendingShareLink ?: return@LaunchedEffect
        if (settingsReady && onboarded) {
            splashAnimDone = true
            com.aerouslabs.opentone.share.ShareLinkBus.consume()
            mainViewModel.openSharedSong(link)
            navController.navigate(NavRoutes.NOW_PLAYING) {
                launchSingleTop = true
            }
        }
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(NavRoutes.EXPLORE) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    OpenToneTheme(
        darkTheme = darkTheme,
        blackGlass = themeMode == ThemeMode.BLACK_GLASS,
    ) {
        CompositionLocalProvider(
            LocalReduceMotion provides reduceMotion,
            LocalHapticsEnabled provides hapticsEnabled,
        ) {
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (settingsReady) {
                if (!onboarded) {
                    OnboardingScreen(
                        onComplete = mainViewModel::completeOnboarding,
                    )
                } else {
                    Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        val easeOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = expandVertically(
                                animationSpec = tween(280, easing = easeOut),
                                expandFrom = Alignment.Top,
                            ) + fadeIn(tween(220, easing = easeOut)),
                            exit = shrinkVertically(
                                animationSpec = tween(240, easing = easeOut),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(160)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                            ) {
                                val activeLyric = remember(currentLyricsPair, positionMs, playback.current?.id) {
                                    val (id, lyr) = currentLyricsPair
                                    if (id != playback.current?.id?.value) null else {
                                        when (lyr) {
                                            is Lyrics.Synced -> lyr.lines.lastOrNull { it.startMs <= positionMs }?.text
                                            is Lyrics.Plain -> lyr.lines.firstOrNull()
                                            Lyrics.Instrumental -> "Instrumental ♪"
                                            null -> null
                                        }
                                    }
                                }
                                AnimatedVisibility(
                                    visible = floatingLyrics && playback.hasMedia && !activeLyric.isNullOrBlank(),
                                    enter = expandVertically(tween(260, easing = easeOut)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(200, easing = easeOut)) + fadeOut(tween(150)),
                                ) {
                                    Surface(
                                        onClick = {
                                            navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                                        },
                                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lyrics,
                                                contentDescription = "Live Lyrics",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = activeLyric.orEmpty(),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                val showMiniPlayer = playback.hasMedia && playback.current != null
                                val palette = LocalOpenTonePalette.current
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                    color = if (showMiniPlayer) palette.navyPanel else palette.surface,
                                    border = if (palette.isBlackGlass) {
                                        BorderStroke(1.dp, palette.outlineVariant)
                                    } else {
                                        null
                                    },
                                    shadowElevation = if (palette.isDark) 0.dp else 10.dp,
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AnimatedVisibility(
                                            visible = showMiniPlayer,
                                            enter = expandVertically(tween(260, easing = easeOut)) + fadeIn(tween(200)),
                                            exit = shrinkVertically(tween(200, easing = easeOut)) + fadeOut(tween(150)),
                                        ) {
                                            OpenToneMiniPlayer(
                                                playback = playback,
                                                isLiked = isCurrentLiked,
                                                onOpenNowPlaying = {
                                                    navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                                                },
                                                onToggleLike = mainViewModel::toggleCurrentLike,
                                                onTogglePlayPause = mainViewModel::togglePlayPause,
                                                onSkipNext = mainViewModel::skipNext,
                                                onSkipPrevious = mainViewModel::skipPrevious,
                                            )
                                        }
                                        OpenToneBottomBar(
                                            currentRoute = currentRoute,
                                            embeddedInDock = showMiniPlayer,
                                            onSelectHome = { navigateTab(NavRoutes.EXPLORE) },
                                            onSelectAlbums = { navigateTab(NavRoutes.ALBUMS) },
                                            onSelectSearch = { navigateTab(NavRoutes.SEARCH) },
                                            onSelectJournal = { navigateTab(NavRoutes.JOURNAL) },
                                            onSelectLibrary = { navigateTab(NavRoutes.LIBRARY) },
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    val navEaseOut = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }
                    val backTransitionMs = 300
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                            .clipToBounds(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = NavRoutes.EXPLORE,
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = {
                                slideInHorizontally(
                                    animationSpec = tween(backTransitionMs, easing = navEaseOut),
                                    initialOffsetX = { fullWidth -> (fullWidth * 0.22f).toInt() },
                                ) + fadeIn(tween(backTransitionMs, easing = navEaseOut))
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    animationSpec = tween(backTransitionMs, easing = navEaseOut),
                                    targetOffsetX = { fullWidth -> -(fullWidth * 0.16f).toInt() },
                                ) + fadeOut(tween(backTransitionMs, easing = navEaseOut), targetAlpha = 0.85f)
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    animationSpec = tween(backTransitionMs, easing = navEaseOut),
                                    initialOffsetX = { fullWidth -> -(fullWidth * 0.18f).toInt() },
                                ) + fadeIn(tween(backTransitionMs, easing = navEaseOut), initialAlpha = 0.80f)
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    animationSpec = tween(backTransitionMs, easing = navEaseOut),
                                    targetOffsetX = { fullWidth -> fullWidth },
                                ) + fadeOut(tween(backTransitionMs, easing = navEaseOut), targetAlpha = 0f)
                            },
                            predictivePopEnterTransition = {
                                slideInHorizontally(
                                    animationSpec = tween(backTransitionMs, easing = navEaseOut),
                                    initialOffsetX = { fullWidth -> -(fullWidth * 0.18f).toInt() },
                                ) + fadeIn(tween(backTransitionMs, easing = navEaseOut), initialAlpha = 0.80f)
                            },
                            predictivePopExitTransition = {
                                slideOutHorizontally(
                                    animationSpec = tween(backTransitionMs, easing = navEaseOut),
                                    targetOffsetX = { fullWidth -> fullWidth },
                                ) + fadeOut(tween(backTransitionMs, easing = navEaseOut), targetAlpha = 0f)
                            },
                        ) {
                            composable(NavRoutes.EXPLORE) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                ExploreScreen(
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                    onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                                    onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                                    onOpenAbout = { navController.navigate(NavRoutes.ABOUT) },
                                    onOpenJournal = { navigateTab(NavRoutes.JOURNAL) },
                                    onOpenAlbums = { navigateTab(NavRoutes.ALBUMS) },
                                    onOpenLibrary = { navigateTab(NavRoutes.LIBRARY) },
                                    wrappedYear = eligibleWrappedYear,
                                    onOpenWrapped = {
                                        if (eligibleWrappedYear != null && wrappedReport?.isEligible == true) {
                                            showWrappedOverlay = true
                                        }
                                    },
                                )
                                }
                            }
                            composable(NavRoutes.SEARCH) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                SearchScreen(
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                )
                                }
                            }
                            composable(route = NavRoutes.NOW_PLAYING) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                NowPlayingScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                                    onOpenQueue = { navigateTab(NavRoutes.QUEUE) },
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                )
                                }
                            }
                            composable(NavRoutes.LIBRARY) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                LibraryScreen(
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                    onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                                    onSearchArtist = { navigateTab(NavRoutes.SEARCH) },
                                    onOpenAlbums = { navController.navigate(NavRoutes.ALBUMS) },
                                )
                                }
                            }
                            composable(route = NavRoutes.ALBUMS) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                AlbumsScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                    onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                                    onOpenLibrary = { navigateTab(NavRoutes.LIBRARY) },
                                )
                                }
                            }
                            composable(NavRoutes.QUEUE) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                QueueScreen(
                                    onOpenNowPlaying = {
                                        navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                                    },
                                    onGoExplore = { navigateTab(NavRoutes.EXPLORE) },
                                )
                                }
                            }
                            composable(NavRoutes.JOURNAL) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                ListeningJournalScreen(
                                    onBack = { navController.popBackStack() },
                                    onGoDiscover = { navigateTab(NavRoutes.EXPLORE) },
                                    wrappedYear = eligibleWrappedYear,
                                    onOpenWrapped = {
                                        if (eligibleWrappedYear != null && wrappedReport?.isEligible == true) {
                                            showWrappedOverlay = true
                                        }
                                    },
                                )
                                }
                            }
                            composable(NavRoutes.EQUALIZER) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                EqualizerScreen(onBack = { navController.popBackStack() })
                                }
                            }
                            composable(NavRoutes.SETTINGS) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                OpenToneSettingsScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                                    onOpenAbout = { navController.navigate(NavRoutes.ABOUT) },
                                )
                                }
                            }
                            composable(NavRoutes.ABOUT) {
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                AboutScreen(onBack = { navController.popBackStack() })
                                }
                            }
                            composable(
                                route = NavRoutes.DETAIL,
                                arguments = listOf(
                                    navArgument("kind") { type = NavType.StringType },
                                    navArgument("id") { type = NavType.StringType },
                                ),
                            ) { entry ->
                                val kindName = entry.arguments?.getString("kind") ?: DetailKind.PLAYLIST.name
                                val rawId = Uri.decode(entry.arguments?.getString("id").orEmpty())
                                val kind = runCatching { DetailKind.valueOf(kindName) }.getOrDefault(DetailKind.PLAYLIST)
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                DetailScreen(
                                    kind = kind,
                                    rawId = rawId,
                                    onBack = { navController.popBackStack() },
                                    onOpenQueue = { navigateTab(NavRoutes.QUEUE) },
                                    playback = playback,
                                    isCurrentLiked = isCurrentLiked,
                                    onOpenNowPlaying = {
                                        navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                                    },
                                    onTogglePlayPause = mainViewModel::togglePlayPause,
                                    onToggleCurrentLike = mainViewModel::toggleCurrentLike,
                                    onSkipNext = mainViewModel::skipNext,
                                    onSkipPrevious = mainViewModel::skipPrevious,
                                )
                                }
                            }
                        }
                    }
                }
            }
            }

            AnimatedVisibility(
                visible = showBootSplash,
                exit = androidx.compose.animation.scaleOut(
                    targetScale = 1.07f,
                    animationSpec = tween(400, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
                ) + fadeOut(tween(400, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))),
            ) {
                BootSplashScreen(
                    reduceMotion = reduceMotion,
                    onFinished = { splashAnimDone = true },
                )
            }

            val promptWrappedYear = eligibleWrappedYear
            if (showWrappedPrompt && promptWrappedYear != null) {
                GlassDialog(
                    onDismissRequest = {
                        mainViewModel.markWrappedPopupShown(promptWrappedYear)
                        showWrappedPrompt = false
                    },
                    title = "Your Wrapped $promptWrappedYear is ready",
                    subtitle = "Explore your real listening stats, top artists, and habits.",
                    confirmButton = {
                        Button(
                            onClick = {
                                mainViewModel.markWrappedPopupShown(promptWrappedYear)
                                showWrappedPrompt = false
                                showWrappedOverlay = true
                            },
                            shape = CircleShape,
                        ) { Text("Open Wrapped") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            mainViewModel.markWrappedPopupShown(promptWrappedYear)
                            showWrappedPrompt = false
                        }) { Text("Later") }
                    },
                ) {
                    Text(
                        text = "Built purely from your on-device listening history. Incognito plays are excluded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showNewYearDialog && activeNewYear != null) {
                com.aerouslabs.opentone.ui.screens.NewYearPopupDialog(
                    year = activeNewYear,
                    playlistCount = newYearTracks.size,
                    onStartCelebration = {
                        mainViewModel.markNewYearPopupShown(activeNewYear)
                        showNewYearDialog = false
                        mainViewModel.startNewYearCelebration(activeNewYear)
                        navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                    },
                    onDismiss = {
                        mainViewModel.markNewYearPopupShown(activeNewYear)
                        showNewYearDialog = false
                    },
                )
            }

            AnimatedVisibility(
                visible = showWrappedOverlay && wrappedReport?.isEligible == true,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(220)),
            ) {
                wrappedReport?.takeIf { it.isEligible }?.let { rep ->
                    com.aerouslabs.opentone.ui.screens.WrappedStoryOverlay(
                        report = rep,
                        onClose = { showWrappedOverlay = false },
                    )
                }
            }
        }
            }
        }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun OpenToneMiniPlayer(
    playback: PlaybackState,
    isLiked: Boolean,
    onOpenNowPlaying: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
) {
    val track = playback.current ?: return
    val palette = LocalOpenTonePalette.current
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val loading = playback.status == PlaybackStatus.LOADING || playback.status == PlaybackStatus.BUFFERING
    val hasError = playback.status == PlaybackStatus.ERROR || !playback.error.isNullOrBlank()
    val buttonContainer = if (palette.isDark) palette.surfaceContainerHigh else palette.surface.copy(alpha = 0.14f)

    var accumX by remember { mutableStateOf(0f) }
    var accumY by remember { mutableStateOf(0f) }

    val artworkModifier = if (sharedScope != null && animScope != null) {
        with(sharedScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "player_artwork_${track.id.value}"),
                animatedVisibilityScope = animScope,
            )
        }
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(track.id.value) {
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumX += dragAmount.x
                        accumY += dragAmount.y
                    },
                    onDragEnd = {
                        if (accumY < -36f && abs(accumY) > abs(accumX)) {
                            if (hapticsEnabled) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onOpenNowPlaying()
                        } else if (abs(accumX) > 48f && abs(accumX) > abs(accumY)) {
                            if (hapticsEnabled) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            if (accumX < 0f) onSkipNext() else onSkipPrevious()
                        }
                        accumX = 0f
                        accumY = 0f
                    },
                    onDragCancel = {
                        accumX = 0f
                        accumY = 0f
                    },
                )
            }
            .clickable(onClick = onOpenNowPlaying)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                size = 44.dp,
                shape = CircleShape,
                modifier = artworkModifier,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title.ifBlank { "Untitled track" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.onNavyPanel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        loading && !playback.isPlaying -> "Loading stream…"
                        else -> track.artistLine.ifBlank { track.album?.title ?: "OpenTone" }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onNavyPanelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HeartBurstButton(
                liked = isLiked,
                onClick = onToggleLike,
                inactiveTint = palette.onNavyPanelMuted,
                activeTint = palette.primary,
            )

            Spacer(Modifier.width(2.dp))

            Surface(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(44.dp)
                    .bouncyPress(pressedScale = 0.92f),
                shape = RoundedCornerShape(14.dp),
                color = buttonContainer,
                border = BorderStroke(1.dp, palette.navyPanelBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MorphingPlayPauseIcon(
                        isPlaying = playback.isPlaying,
                        isLoading = loading,
                        tint = palette.onNavyPanel,
                        size = 22.dp,
                    )
                }
            }
        }

        AnimatedVisibility(visible = hasError && !playback.error.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = palette.error.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.error.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = playback.error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.onNavyPanel,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun OpenToneBottomBar(
    currentRoute: String?,
    embeddedInDock: Boolean,
    onSelectHome: () -> Unit,
    onSelectAlbums: () -> Unit,
    onSelectSearch: () -> Unit,
    onSelectJournal: () -> Unit,
    onSelectLibrary: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.surface,
        shadowElevation = if (embeddedInDock || palette.isDark) 0.dp else 10.dp,
        border = if (!embeddedInDock && palette.isDark) {
            BorderStroke(1.dp, palette.outlineVariant)
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavDockItem(
                label = "Home",
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                selected = currentRoute == NavRoutes.EXPLORE,
                onClick = onSelectHome,
                modifier = Modifier.weight(1f),
            )
            NavDockItem(
                label = "Albums",
                selectedIcon = Icons.Rounded.Album,
                unselectedIcon = Icons.Outlined.Album,
                selected = currentRoute == NavRoutes.ALBUMS,
                onClick = onSelectAlbums,
                modifier = Modifier.weight(1f),
            )
            NavDockItem(
                label = "Search",
                selectedIcon = Icons.Rounded.Search,
                unselectedIcon = Icons.Outlined.Search,
                selected = currentRoute == NavRoutes.SEARCH,
                onClick = onSelectSearch,
                modifier = Modifier.weight(1f),
            )
            NavDockItem(
                label = "Journal",
                selectedIcon = Icons.Rounded.AutoGraph,
                unselectedIcon = Icons.Outlined.AutoGraph,
                selected = currentRoute == NavRoutes.JOURNAL,
                onClick = onSelectJournal,
                modifier = Modifier.weight(1f),
            )
            NavDockItem(
                label = "Library",
                selectedIcon = Icons.Rounded.LibraryMusic,
                unselectedIcon = Icons.Outlined.LibraryMusic,
                selected = currentRoute == NavRoutes.LIBRARY,
                onClick = onSelectLibrary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavDockItem(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val activeAccent = if (palette.isDark) palette.primary else palette.secondary
    val tint by animateColorAsState(
        targetValue = if (selected) activeAccent else palette.onSurfaceVariant,
        animationSpec = Motion.snappy(),
        label = "navItemTint_$label",
    )
    val indicatorWidth by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = Motion.snappy(),
        label = "navItemIndicator_$label",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = Motion.snappy(),
        label = "navItemScale_$label",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncyPress(pressedScale = 0.92f, onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width((18f * indicatorWidth).dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(if (selected) palette.primary else Color.Transparent),
        )
    }
}
