package com.aerouslabs.opentone.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.sin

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

@Composable
fun OpenToneAppShell(
    onDarkThemeChanged: (Boolean) -> Unit = {},
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val settingsReady by mainViewModel.settingsReady.collectAsStateWithLifecycle()
    val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
    val onboarded by mainViewModel.onboarded.collectAsStateWithLifecycle()
    val reduceMotion by mainViewModel.reduceMotion.collectAsStateWithLifecycle()
    val floatingLyrics by mainViewModel.floatingLyrics.collectAsStateWithLifecycle()
    val playback by mainViewModel.playbackState.collectAsStateWithLifecycle()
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

    val nowPlayingAsked by MainActivity.NowPlayingAsked.collectAsStateWithLifecycle()
    var splashAnimDone by rememberSaveable { mutableStateOf(nowPlayingAsked) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2_200L)
        splashAnimDone = true
    }
    val showBootSplash = !splashAnimDone || !settingsReady
    LaunchedEffect(nowPlayingAsked, playback.hasMedia) {
        if (nowPlayingAsked && playback.hasMedia) {
            splashAnimDone = true
            MainActivity.NowPlayingAsked.value = false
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
                        if (showBottomBar) {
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
                                    enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) + fadeIn(),
                                    exit = shrinkVertically() + fadeOut(),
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
                                AnimatedVisibility(
                                    visible = playback.hasMedia && playback.current != null,
                                    enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                                    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                                ) {
                                    OpenToneMiniPlayer(
                                        playback = playback,
                                        reduceMotion = reduceMotion,
                                        onOpenNowPlaying = {
                                            navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                                        },
                                        onTogglePlayPause = mainViewModel::togglePlayPause,
                                    )
                                }
                                OpenToneBottomBar(
                                    currentRoute = currentRoute,
                                    onSelectHome = { navigateTab(NavRoutes.EXPLORE) },
                                    onSelectAlbums = { navigateTab(NavRoutes.ALBUMS) },
                                    onSelectSearch = { navigateTab(NavRoutes.SEARCH) },
                                    onSelectJournal = { navigateTab(NavRoutes.JOURNAL) },
                                    onSelectLibrary = { navigateTab(NavRoutes.LIBRARY) },
                                )
                            }
                        }
                    },
                ) { innerPadding ->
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
                            enterTransition = { fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)) },
                            exitTransition = { fadeOut(tween(160)) },
                            popEnterTransition = { fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)) },
                            popExitTransition = { fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180)) },
                        ) {
                            composable(NavRoutes.EXPLORE) {
                                ExploreScreen(
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                    onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                                    onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                                    onOpenAbout = { navController.navigate(NavRoutes.ABOUT) },
                                    onOpenJournal = { navigateTab(NavRoutes.JOURNAL) },
                                    onOpenAlbums = { navigateTab(NavRoutes.ALBUMS) },
                                    onOpenLibrary = { navigateTab(NavRoutes.LIBRARY) },
                                )
                            }
                            composable(NavRoutes.SEARCH) {
                                SearchScreen(
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                )
                            }
                            composable(
                                route = NavRoutes.NOW_PLAYING,
                                enterTransition = { slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 3 } + fadeIn() },
                                exitTransition = { slideOutVertically(tween(220)) { it / 3 } + fadeOut() },
                                popEnterTransition = { fadeIn(tween(200)) },
                                popExitTransition = { slideOutVertically(tween(220)) { it / 3 } + fadeOut() },
                            ) {
                                NowPlayingScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                                    onOpenQueue = { navigateTab(NavRoutes.QUEUE) },
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                )
                            }
                            composable(NavRoutes.LIBRARY) {
                                LibraryScreen(
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                    onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                                    onSearchArtist = { navigateTab(NavRoutes.SEARCH) },
                                    onOpenAlbums = { navController.navigate(NavRoutes.ALBUMS) },
                                )
                            }
                            composable(
                                route = NavRoutes.ALBUMS,
                                enterTransition = { fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)) },
                                exitTransition = { fadeOut(tween(180)) },
                                popEnterTransition = { fadeIn(tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220)) },
                                popExitTransition = { fadeOut(tween(200)) + scaleOut(targetScale = 0.96f, animationSpec = tween(200)) },
                            ) {
                                AlbumsScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenDetail = { kind, id -> navController.navigate(NavRoutes.detail(kind, id)) },
                                )
                            }
                            composable(NavRoutes.QUEUE) {
                                QueueScreen(
                                    onOpenNowPlaying = {
                                        navController.navigate(NavRoutes.NOW_PLAYING) { launchSingleTop = true }
                                    },
                                    onGoExplore = { navigateTab(NavRoutes.EXPLORE) },
                                )
                            }
                            composable(NavRoutes.JOURNAL) {
                                ListeningJournalScreen(
                                    onBack = { navController.popBackStack() },
                                    onGoDiscover = { navigateTab(NavRoutes.EXPLORE) },
                                )
                            }
                            composable(NavRoutes.EQUALIZER) {
                                EqualizerScreen(onBack = { navController.popBackStack() })
                            }
                            composable(NavRoutes.SETTINGS) {
                                OpenToneSettingsScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                                    onOpenAbout = { navController.navigate(NavRoutes.ABOUT) },
                                )
                            }
                            composable(NavRoutes.ABOUT) {
                                AboutScreen(onBack = { navController.popBackStack() })
                            }
                            composable(
                                route = NavRoutes.DETAIL,
                                arguments = listOf(
                                    navArgument("kind") { type = NavType.StringType },
                                    navArgument("id") { type = NavType.StringType },
                                ),
                                enterTransition = {
                                    slideInVertically(
                                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                                    ) { it / 5 } + scaleIn(initialScale = 0.94f, animationSpec = tween(220)) + fadeIn(tween(200))
                                },
                                exitTransition = { fadeOut(tween(150)) },
                                popEnterTransition = { fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = tween(180)) },
                                popExitTransition = {
                                    slideOutVertically(tween(220)) { it / 5 } + scaleOut(targetScale = 0.94f, animationSpec = tween(200)) + fadeOut(tween(180))
                                },
                            ) { entry ->
                                val kindName = entry.arguments?.getString("kind") ?: DetailKind.PLAYLIST.name
                                val rawId = Uri.decode(entry.arguments?.getString("id").orEmpty())
                                val kind = runCatching { DetailKind.valueOf(kindName) }.getOrDefault(DetailKind.PLAYLIST)
                                DetailScreen(
                                    kind = kind,
                                    rawId = rawId,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                    }
                }
            }
            }

            AnimatedVisibility(
                visible = showBootSplash,
                exit = fadeOut(tween(420, easing = FastOutSlowInEasing)),
            ) {
                BootSplashScreen(
                    reduceMotion = reduceMotion,
                    onFinished = { splashAnimDone = true },
                )
            }
        }
    }
}

@Composable
private fun OpenToneMiniPlayer(
    playback: PlaybackState,
    reduceMotion: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
) {
    val track = playback.current ?: return
    val palette = LocalOpenTonePalette.current
    val loading = playback.status == PlaybackStatus.LOADING || playback.status == PlaybackStatus.BUFFERING
    val hasError = playback.status == PlaybackStatus.ERROR
    val stripBg = if (palette.isDark) Color(0xFF102438) else Color(0xFF0B1A2E)
    val playAccent = if (palette.isDark) MaterialTheme.colorScheme.primary else Color(0xFF0CA396)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .bouncyPress(pressedScale = 0.975f, onClick = onOpenNowPlaying),
        shape = RoundedCornerShape(24.dp),
        color = stripBg,
        shadowElevation = if (palette.isDark) 4.dp else 10.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = Color(0xFF2ED3C4).copy(alpha = 0.22f),
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtwork(
                    artwork = track.artwork,
                    contentDescription = track.title,
                    size = 42.dp,
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = track.title.ifBlank { "Untitled track" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            hasError -> playback.error ?: "Couldn't play — tap to retry"
                            loading -> "Loading stream…"
                            else -> "By: ${track.artistLine.ifBlank { track.album?.title ?: "OpenTone" }}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasError) Color(0xFFFF8A8A) else Color(0xFFB4D3DB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))

                MiniWaveformVisualizer(
                    isPlaying = playback.isPlaying && !reduceMotion,
                    activeColor = Color(0xFF2ED3C4),
                    inactiveColor = Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.size(width = 66.dp, height = 22.dp),
                )

                Spacer(Modifier.width(10.dp))

                Surface(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(38.dp)
                        .bouncyPress(pressedScale = 0.88f),
                    shape = CircleShape,
                    color = playAccent,
                    shadowElevation = 2.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (loading && !playback.isPlaying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWaveformVisualizer(
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    val heights = remember {
        listOf(0.35f, 0.70f, 0.45f, 0.92f, 0.55f, 0.80f, 0.40f, 0.88f, 0.52f, 0.72f, 0.38f, 0.65f, 0.42f, 0.58f)
    }
    val phase = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "miniWave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), AnimRepeatMode.Restart),
            label = "wavePhase",
        ).value
    } else {
        0f
    }
    Canvas(modifier = modifier) {
        val count = heights.size
        val barW = 2.2.dp.toPx()
        val step = (size.width - barW) / (count - 1).coerceAtLeast(1)
        heights.forEachIndexed { idx, base ->
            val mod = if (isPlaying) 0.72f + 0.28f * sin(phase + idx * 0.85f) else 1f
            val h = (size.height * base * mod).coerceAtLeast(4.dp.toPx())
            val x = idx * step
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = if (idx < count * 0.65f) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@Composable
fun OpenToneBottomBar(
    currentRoute: String?,
    onSelectHome: () -> Unit,
    onSelectAlbums: () -> Unit,
    onSelectSearch: () -> Unit,
    onSelectJournal: () -> Unit,
    onSelectLibrary: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val isSearchSelected = currentRoute == NavRoutes.SEARCH
    val barBg = when {
        palette.isBlackGlass -> Color(0xFF0A0D14)
        palette.isDark -> Color(0xFF0F1D2C)
        else -> Color.White
    }
    val barBorder = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF0B1A2E).copy(alpha = 0.06f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Elevated floating dock inspired by 1000010650.png
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            color = barBg,
            border = BorderStroke(1.dp, barBorder),
            shadowElevation = if (palette.isDark) 4.dp else 14.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NotchedNavItem(
                        label = "Home",
                        selectedIcon = Icons.Rounded.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        selected = currentRoute == NavRoutes.EXPLORE,
                        isDark = palette.isDark,
                        onClick = onSelectHome,
                    )
                    NotchedNavItem(
                        label = "Albums",
                        selectedIcon = Icons.Rounded.Album,
                        unselectedIcon = Icons.Outlined.Album,
                        selected = currentRoute == NavRoutes.ALBUMS,
                        isDark = palette.isDark,
                        onClick = onSelectAlbums,
                    )
                }

                // Spacer reserving horizontal room for the centered floating Search button
                Spacer(modifier = Modifier.width(72.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NotchedNavItem(
                        label = "Journal",
                        selectedIcon = Icons.Rounded.AutoGraph,
                        unselectedIcon = Icons.Outlined.AutoGraph,
                        selected = currentRoute == NavRoutes.JOURNAL,
                        isDark = palette.isDark,
                        onClick = onSelectJournal,
                    )
                    NotchedNavItem(
                        label = "Library",
                        selectedIcon = Icons.Rounded.LibraryMusic,
                        unselectedIcon = Icons.Outlined.LibraryMusic,
                        selected = currentRoute == NavRoutes.LIBRARY,
                        isDark = palette.isDark,
                        onClick = onSelectLibrary,
                    )
                }
            }
        }

        // Theme-adaptive elevated circular Search button: crisp light orb in Dark/Black modes, deep navy in Light mode
        val orbScale by animateFloatAsState(
            targetValue = if (isSearchSelected) 1.08f else 1f,
            animationSpec = Motion.snappy(),
            label = "searchOrbScale",
        )
        val orbBg by animateColorAsState(
            targetValue = when {
                isSearchSelected && palette.isDark -> Color(0xFF2ED3C4)
                isSearchSelected -> Color(0xFF0CA396)
                palette.isDark -> Color(0xFFF5F8FA)
                else -> Color(0xFF0B1A2E)
            },
            animationSpec = Motion.snappy(),
            label = "searchOrbBg",
        )
        val orbIconTint by animateColorAsState(
            targetValue = if (palette.isDark) Color(0xFF0B1A2E) else Color.White,
            animationSpec = Motion.snappy(),
            label = "searchOrbIconTint",
        )
        Surface(
            onClick = onSelectSearch,
            shape = CircleShape,
            color = orbBg,
            border = BorderStroke(
                width = 3.dp,
                color = when {
                    palette.isBlackGlass -> Color(0xFF000000)
                    palette.isDark -> Color(0xFF08121E)
                    else -> Color(0xFFF6F8FA)
                },
            ),
            shadowElevation = if (palette.isDark) 8.dp else 14.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 2.dp)
                .size(58.dp)
                .graphicsLayer {
                    scaleX = orbScale
                    scaleY = orbScale
                }
                .bouncyPress(pressedScale = 0.88f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isSearchSelected) Icons.Rounded.Search else Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = orbIconTint,
                    modifier = Modifier.size(25.dp),
                )
            }
        }
    }
}

@Composable
private fun NotchedNavItem(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = when {
            selected && isDark -> Color(0xFF2ED3C4)
            selected -> Color(0xFF0CA396)
            isDark -> Color.White.copy(alpha = 0.56f)
            else -> Color(0xFF0B1A2E).copy(alpha = 0.54f)
        },
        animationSpec = Motion.snappy(),
        label = "navItemTint_$label",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = Motion.snappy(),
        label = "navItemScale_$label",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(width = 58.dp, height = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncyPress(pressedScale = 0.90f, onClick = onClick),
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
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
