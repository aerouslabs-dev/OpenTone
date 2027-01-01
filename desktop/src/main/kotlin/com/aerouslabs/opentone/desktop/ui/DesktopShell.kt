package com.aerouslabs.opentone.desktop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.aerouslabs.opentone.core.model.MediaEntity
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.desktop.DesktopBuildInfo
import com.aerouslabs.opentone.desktop.audio.EnginePlaybackState
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopScreen
import com.aerouslabs.opentone.desktop.state.DesktopUiState
import com.aerouslabs.opentone.desktop.state.DesktopUpdateState
import com.aerouslabs.opentone.desktop.theme.DesktopThemeMode
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.desktop.theme.OpenToneDesktopTheme
import com.aerouslabs.opentone.desktop.theme.sanitizeDisplayText
import kotlin.math.abs

@Composable
fun DesktopAppRoot(controller: DesktopPlayerController) {
    val ui by controller.uiState.collectAsState()
    val playback by controller.playbackState.collectAsState()

    OpenToneDesktopTheme(mode = ui.themeMode, accent = ui.accentColor) {
        val palette = LocalOpenTonePalette.current
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        ev.isCtrlPressed && ev.key == Key.F -> {
                            controller.focusSearch()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.DirectionRight -> {
                            controller.nextTrack()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.DirectionLeft -> {
                            controller.previousTrack()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.DirectionUp -> {
                            controller.adjustVolume(+5)
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.DirectionDown -> {
                            controller.adjustVolume(-5)
                            true
                        }
                        ev.key == Key.Spacebar && ui.screen != DesktopScreen.SEARCH -> {
                            controller.togglePlayPause()
                            true
                        }
                        ev.key == Key.M && !ev.isCtrlPressed && ui.screen != DesktopScreen.SEARCH -> {
                            controller.toggleMute()
                            true
                        }
                        ev.key == Key.MediaPlayPause || ev.key == Key.MediaPlay || ev.key == Key.MediaPause -> {
                            controller.togglePlayPause()
                            true
                        }
                        ev.key == Key.MediaNext -> {
                            controller.nextTrack()
                            true
                        }
                        ev.key == Key.MediaPrevious -> {
                            controller.previousTrack()
                            true
                        }
                        else -> false
                    }
                },
            color = palette.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Animated editorial coral waves + vinyl accent backdrop
                AnimatedWaveBackdrop(
                    reduceMotion = ui.reduceMotion,
                    glowEnabled = ui.glowEnabled,
                )

                val showBottomPlayer = !ui.showOnboarding && ui.screen != DesktopScreen.NOW_PLAYING
                val bottomInset = if (showBottomPlayer) 104.dp else 20.dp

                if (ui.showOnboarding) {
                    AnimatedContent(
                        targetState = ui.onboardingStage,
                        transitionSpec = {
                            if (ui.reduceMotion) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else {
                                (fadeIn(tween(340)) + scaleIn(tween(340), initialScale = 0.98f)) togetherWith
                                    fadeOut(tween(240))
                            }
                        },
                        label = "desktopOnboardingTransition",
                        modifier = Modifier.fillMaxSize(),
                    ) { stage ->
                        when (stage) {
                            OnboardingStage.SPLASH -> DesktopSplashView(
                                reduceMotion = ui.reduceMotion,
                                glowEnabled = ui.glowEnabled,
                                onSplashFinished = controller::advanceSplashToWelcome,
                            )
                            OnboardingStage.WELCOME -> DesktopWelcomeView(
                                reduceMotion = ui.reduceMotion,
                                glowEnabled = ui.glowEnabled,
                                onGetStarted = controller::goToProfileSetup,
                                onSkip = controller::skipOnboarding,
                            )
                            OnboardingStage.PROFILE_SETUP -> DesktopProfileSetupView(
                                initialName = ui.localDisplayName,
                                initialAvatarId = ui.localAvatarIndex,
                                initialAvatarPath = ui.localAvatarPath,
                                glowEnabled = ui.glowEnabled,
                                onComplete = controller::completeOnboarding,
                            )
                        }
                    }
                } else {
                    // Main screen content (padded at top & bottom so nothing hides behind floating pills)
                    AnimatedContent(
                        targetState = ui.screen,
                        transitionSpec = {
                            if (ui.reduceMotion) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else {
                                (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 28 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 28 })
                            }
                        },
                        label = "desktopScreenTransition",
                        modifier = Modifier.fillMaxSize(),
                    ) { screen ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 98.dp, bottom = bottomInset, start = 28.dp, end = 28.dp),
                        ) {
                            when (screen) {
                                DesktopScreen.HOME -> HomeScreen(ui, controller)
                                DesktopScreen.SEARCH -> DesktopSearchView(ui, controller)
                                DesktopScreen.NOW_PLAYING -> NowPlayingScreen(ui, playback, controller)
                                DesktopScreen.SETTINGS -> DesktopSettingsView(ui, playback, controller)
                                DesktopScreen.WRAPPED -> DesktopWrappedView(ui, ui.wrappedSummary, controller)
                                DesktopScreen.ABOUT -> AboutScreen(ui.updateState, playback, onCheckUpdates = { controller.checkForUpdates(silent = false) })
                                DesktopScreen.LIBRARY -> DesktopLibraryView(ui, controller)
                                DesktopScreen.QUEUE -> DesktopQueueView(ui, controller)
                                DesktopScreen.EQUALIZER -> DesktopEqualizerView(ui, playback, controller)
                            }
                        }
                    }

                    // 1. Floating Pill Top Navbar (consistent on all screens, with real search bar)
                    FloatingTopNavbar(
                        currentScreen = ui.screen,
                        themeMode = ui.themeMode,
                        glowEnabled = ui.glowEnabled,
                        showWrapped = ui.wrappedSummary.isEligible,
                        searchQuery = ui.searchQuery,
                        focusSearchTrigger = ui.focusSearchTrigger,
                        localName = ui.localDisplayName,
                        localAvatarId = ui.localAvatarIndex,
                        localAvatarPath = ui.localAvatarPath,
                        onSearchQueryChange = controller::updateSearchQuery,
                        onSubmitSearch = {
                            controller.navigate(DesktopScreen.SEARCH)
                            controller.submitSearch()
                        },
                        onSelectScreen = controller::navigate,
                        onCycleTheme = controller::cycleThemeMode,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp, start = 24.dp, end = 24.dp),
                    )

                    // 2. Centered Floating Pill Player (hidden on Now Playing)
                    if (showBottomPlayer) {
                        FloatingPillPlayer(
                            ui = ui,
                            playback = playback,
                            onTogglePlayPause = controller::togglePlayPause,
                            onToggleLike = { ui.currentTrack?.let(controller::toggleLike) },
                            onToggleShuffle = controller::toggleShuffle,
                            onCycleRepeat = controller::cycleRepeatMode,
                            onPrev = controller::previousTrack,
                            onNext = controller::nextTrack,
                            onSeek = controller::seekToMs,
                            onVolume = controller::setVolume,
                            onOpenQueue = { controller.navigate(DesktopScreen.QUEUE) },
                            onOpenNowPlaying = { controller.navigate(DesktopScreen.NOW_PLAYING) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp, start = 28.dp, end = 28.dp),
                        )
                    }
                }

                // Stage 3: Startup Update Available Popup
                if (ui.showUpdatePopup) {
                    val uState = ui.updateState
                    if (uState is DesktopUpdateState.Available ||
                        uState is DesktopUpdateState.Downloading ||
                        uState is DesktopUpdateState.ReadyToInstall ||
                        uState is DesktopUpdateState.Error
                    ) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = controller::dismissUpdatePopup,
                            title = {
                                Text(
                                    when (uState) {
                                        is DesktopUpdateState.Available -> "Update Available: ${uState.info.tagName}"
                                        is DesktopUpdateState.Downloading -> "Downloading Update ${uState.info.version}"
                                        is DesktopUpdateState.ReadyToInstall -> "Ready to Install ${uState.info.version}"
                                        is DesktopUpdateState.Error -> "Update Error"
                                    },
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    when (uState) {
                                        is DesktopUpdateState.Available -> {
                                            Text(
                                                uState.info.releaseNotes.ifBlank { "A newer version of OpenTone Desktop is available." },
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        }
                                        is DesktopUpdateState.Downloading -> {
                                            androidx.compose.material3.LinearProgressIndicator(
                                                progress = { uState.progress },
                                                color = palette.primary,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Text("${(uState.progress * 100).toInt()}% downloaded — SHA-256 will be verified automatically.")
                                        }
                                        is DesktopUpdateState.ReadyToInstall -> {
                                            Text("SHA-256 verified: ${uState.verifiedSha256.take(16)}…")
                                            Text("Click Install to launch the installer.")
                                        }
                                        is DesktopUpdateState.Error -> Text(uState.message, color = palette.error)
                                    }
                                }
                            },
                            confirmButton = {
                                when (uState) {
                                    is DesktopUpdateState.Available -> Button(
                                        onClick = { controller.downloadUpdate(uState.info) },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    ) { Text("Download") }
                                    is DesktopUpdateState.ReadyToInstall -> Button(
                                        onClick = { controller.installDownloadedUpdate(uState.file) },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    ) { Text("Install") }
                                    else -> Unit
                                }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(onClick = controller::dismissUpdatePopup) {
                                    Text("Later")
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingTopNavbar(
    currentScreen: DesktopScreen,
    themeMode: DesktopThemeMode,
    glowEnabled: Boolean,
    showWrapped: Boolean,
    searchQuery: String,
    focusSearchTrigger: Int,
    localName: String,
    localAvatarId: Int,
    localAvatarPath: String?,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectScreen: (DesktopScreen) -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val navSearchFocus = remember { FocusRequester() }

    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            navSearchFocus.requestFocus()
        }
    }

    // Three separate floating glass pills matching the mockup
    Row(
        modifier = modifier
            .widthIn(max = 1240.dp)
            .fillMaxWidth()
            .height(58.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Pill 1: Logo + OPENTONE + v2.0 · Gen 2
        OpenToneGlassCard(shape = CircleShape, modifier = Modifier.height(54.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable { onSelectScreen(DesktopScreen.HOME) }
                    .padding(horizontal = 16.dp),
            ) {
                OpenToneBrandLogo(size = 28.dp)
                Text(
                    text = "OPENTONE",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = palette.primaryContainer,
                ) {
                    Text(
                        text = DesktopBuildInfo.SHORT_VERSION,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        // Pill 2: Center primary navigation tabs
        OpenToneGlassCard(shape = CircleShape, modifier = Modifier.height(54.dp)) {
            Row(
                modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TopNavPill("Home", currentScreen == DesktopScreen.HOME, glowEnabled) { onSelectScreen(DesktopScreen.HOME) }
                TopNavPill("Now Playing", currentScreen == DesktopScreen.NOW_PLAYING, glowEnabled) { onSelectScreen(DesktopScreen.NOW_PLAYING) }
                TopNavPill("Library", currentScreen == DesktopScreen.LIBRARY, glowEnabled) { onSelectScreen(DesktopScreen.LIBRARY) }
                TopNavPill("Queue", currentScreen == DesktopScreen.QUEUE, glowEnabled) { onSelectScreen(DesktopScreen.QUEUE) }
                TopNavPill("Equalizer", currentScreen == DesktopScreen.EQUALIZER, glowEnabled) { onSelectScreen(DesktopScreen.EQUALIZER) }
                if (showWrapped) {
                    TopNavPill("Wrapped", currentScreen == DesktopScreen.WRAPPED, glowEnabled) { onSelectScreen(DesktopScreen.WRAPPED) }
                }
            }
        }

        // Pill 3: Search trigger + Theme, Settings, About, Local Profile
        OpenToneGlassCard(shape = CircleShape, modifier = Modifier.height(54.dp)) {
            Row(
                modifier = Modifier.fillMaxHeight().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Clicking search opens the Search page with input focused
                Surface(
                    modifier = Modifier
                        .widthIn(min = 156.dp, max = 210.dp)
                        .height(36.dp)
                        .clip(CircleShape)
                        .clickable { onSelectScreen(DesktopScreen.SEARCH) },
                    shape = CircleShape,
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (searchQuery.isBlank()) "Search songs, artists..." else searchQuery,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (searchQuery.isBlank()) palette.onSurfaceVariant else palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                NavIconAction(
                    icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Theme: ${themeMode.label}",
                    active = false,
                    onClick = onCycleTheme,
                )
                NavIconAction(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    active = currentScreen == DesktopScreen.SETTINGS,
                    onClick = { onSelectScreen(DesktopScreen.SETTINGS) },
                )
                NavIconAction(
                    icon = Icons.Rounded.Info,
                    contentDescription = "About",
                    active = currentScreen == DesktopScreen.ABOUT,
                    onClick = { onSelectScreen(DesktopScreen.ABOUT) },
                )
                LocalAvatarBadge(
                    displayName = localName,
                    avatarId = localAvatarId,
                    avatarPath = localAvatarPath,
                    sizeDp = 36,
                )
            }
        }
    }
}

@Composable
private fun TopNavPill(
    label: String,
    selected: Boolean,
    glowEnabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    val bg = when {
        selected -> palette.primaryContainer
        hovered -> palette.surfaceContainerHigh
        else -> Color.Transparent
    }
    val fg = when {
        selected -> palette.onPrimaryContainer
        hovered -> palette.onSurface
        else -> palette.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .coralGlow(enabled = selected && glowEnabled, color = palette.primary, alpha = 0.34f, spread = 10.dp)
            .desktopBouncyPress(interaction)
            .hoverable(interaction)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = CircleShape,
        color = bg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun NavIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Surface(
        modifier = Modifier
            .size(38.dp)
            .desktopBouncyPress(interaction)
            .hoverable(interaction)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = CircleShape,
        color = when {
            active -> palette.primaryContainer
            hovered -> palette.surfaceContainerHigh
            else -> palette.surfaceContainerLow
        },
        border = BorderStroke(1.dp, if (active) palette.primary else palette.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) palette.primary else palette.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun FloatingPillPlayer(
    ui: DesktopUiState,
    playback: EnginePlaybackState,
    onTogglePlayPause: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolume: (Int) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val track = ui.currentTrack
    val isLiked = track != null && ui.likedTracks.any { it.id == track.id.value }
    val dur = playback.durationMs.coerceAtLeast(track?.durationMs ?: 1L).coerceAtLeast(1L)

    OpenToneGlassCard(
        modifier = modifier
            .widthIn(max = 1220.dp)
            .fillMaxWidth()
            .height(74.dp)
            .clip(CircleShape)
            .clickable(onClick = onOpenNowPlaying),
        shape = CircleShape,
        glow = ui.glowEnabled && playback.isPlaying,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left: Artwork + animated equalizer bars + Title/Artist + Like
            Row(
                modifier = Modifier.widthIn(min = 210.dp, max = 300.dp).weight(0.30f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceContainerHigh),
                ) {
                    val art = track?.artwork?.url(120)
                    if (art != null) {
                        AsyncImage(
                            model = art,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
                // Mini equalizer bars
                MiniEqBars(playing = playback.isPlaying && !ui.reduceMotion, color = palette.primary)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track?.title?.let(::sanitizeDisplayText) ?: "Ready to Play",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            ui.resolvingStream -> "Resolving stream..."
                            ui.playbackError != null -> ui.playbackError
                            !playback.engineAvailable && track != null -> playback.errorMessage ?: "Audio unavailable"
                            track != null -> sanitizeDisplayText(track.artists.joinToString(", ") { it.name }).ifBlank { "OpenTone" }
                            else -> "Tap to open Now Playing"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ui.playbackError != null || (!playback.engineAvailable && track != null)) palette.primary else palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.size(30.dp).desktopBouncyPress()) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) palette.primary else palette.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Center: Shuffle, Prev, Play, Next, Repeat + Thin rounded seek bar
            Column(
                modifier = Modifier.weight(0.48f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(28.dp).desktopBouncyPress()) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (ui.shuffleEnabled) palette.primary else palette.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(onClick = onPrev, modifier = Modifier.size(30.dp).desktopBouncyPress()) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = palette.onSurface, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .coralGlow(enabled = ui.glowEnabled, color = palette.primary, alpha = 0.50f, spread = 12.dp)
                            .desktopBouncyPress()
                            .clip(CircleShape)
                            .background(palette.darkPanel)
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = palette.onDarkPanel,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(30.dp).desktopBouncyPress()) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = palette.onSurface, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(28.dp).desktopBouncyPress()) {
                        Icon(
                            if (ui.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (ui.repeatMode > 0) palette.primary else palette.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(formatMs(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                    ThinRoundedSlider(
                        value = (playback.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { f -> onSeek((f * dur).toLong()) },
                        modifier = Modifier.weight(1f),
                    )
                    Text(formatMs(dur), style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                }
            }

            // Right: Thin volume slider + Queue & Fullscreen icons
            Row(
                modifier = Modifier.width(204.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Volume",
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                ThinRoundedSlider(
                    value = playback.volumePercent / 100f,
                    onValueChange = { f -> onVolume((f * 100).toInt()) },
                    modifier = Modifier.weight(1f),
                    thumbRadius = 5.dp,
                )
                IconButton(onClick = onOpenQueue, modifier = Modifier.size(28.dp).desktopBouncyPress()) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = palette.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onOpenNowPlaying, modifier = Modifier.size(28.dp).desktopBouncyPress()) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = "Open Now Playing", tint = palette.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniEqBars(playing: Boolean, color: Color) {
    val heights = listOf(0.45f, 0.9f, 0.6f, 0.8f)
    val inf = if (playing) rememberInfiniteTransition(label = "miniEq") else null
    val phase = inf?.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase",
    )?.value ?: 0f
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(18.dp),
    ) {
        heights.forEachIndexed { idx, base ->
            val factor = if (playing) (0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase + idx * 1.1f))) else base * 0.65f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16 * factor).dp.coerceAtLeast(4.dp))
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun HomeScreen(ui: DesktopUiState, controller: DesktopPlayerController) {
    val palette = LocalOpenTonePalette.current
    val allEntities = remember(ui.homeSections) { ui.homeSections.flatMap { it.items } }
    val featuredItems = remember(allEntities) { allEntities.take(7) }
    val popularItems = remember(ui.homeSections) {
        val sec = ui.homeSections.drop(1).firstOrNull() ?: ui.homeSections.firstOrNull()
        (sec?.items ?: emptyList()).take(10)
    }
    val trackList = remember(ui.homeSections) {
        ui.homeSections.flatMap { it.items }.filterIsInstance<Track>().distinctBy { it.id }.take(12)
    }

    var heroIndex by remember(featuredItems) { mutableIntStateOf(0) }

    when {
        ui.homeLoading && ui.homeSections.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.primary)
            }
        }
        ui.homeError != null && ui.homeSections.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(ui.homeError, style = MaterialTheme.typography.bodyLarge, color = palette.error)
                        Button(
                            onClick = controller::loadHome,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        ) { Text("Retry") }
                    }
                }
            }
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                // 1. Hero with 3D-style carousel of featured albums
                item {
                    HeroCarouselSection(
                        items = featuredItems,
                        activeIndex = heroIndex,
                        onSelectIndex = { heroIndex = it },
                        onRefresh = controller::loadHome,
                        onOpenItem = { entity ->
                            if (entity is Track) {
                                controller.playTrack(entity, trackList.ifEmpty { listOf(entity) })
                            } else {
                                controller.updateSearchQuery(entity.title)
                                controller.focusSearch()
                                controller.submitSearch(entity.title)
                            }
                        },
                    )
                }

                // 2. "Popular" horizontal cards with orange dot + Refresh pill
                if (popularItems.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary),
                                    )
                                    Text("Popular", style = MaterialTheme.typography.titleLarge, color = palette.onBackground)
                                }
                                OpenToneGlassCard(
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .desktopBouncyPress()
                                        .clip(CircleShape)
                                        .clickable(onClick = controller::loadHome),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = palette.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                        Text("Refresh", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                items(popularItems) { entity ->
                                    MediaEntityCard(
                                        entity = entity,
                                        onClick = {
                                            if (entity is Track) {
                                                controller.playTrack(entity, trackList.ifEmpty { listOf(entity) })
                                            } else {
                                                controller.updateSearchQuery(entity.title)
                                                controller.focusSearch()
                                                controller.submitSearch(entity.title)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Two-column track list
                if (trackList.isNotEmpty()) {
                    item {
                        Text("Quick Picks", style = MaterialTheme.typography.titleLarge, color = palette.onBackground)
                    }
                    val pairs = trackList.chunked(2)
                    items(pairs) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                TrackRow(
                                    track = pair[0],
                                    isCurrent = ui.currentTrack?.id == pair[0].id,
                                    onPlay = { controller.playTrack(pair[0], trackList) },
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                if (pair.size > 1) {
                                    TrackRow(
                                        track = pair[1],
                                        isCurrent = ui.currentTrack?.id == pair[1].id,
                                        onPlay = { controller.playTrack(pair[1], trackList) },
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
private fun HeroCarouselSection(
    items: List<MediaEntity>,
    activeIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenItem: (MediaEntity) -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    OpenToneGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Left Hero Text Column (matches mockup)
            Column(
                modifier = Modifier.width(240.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "AN OPEN AUDIO EXPERIENCE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primary,
                )
                Text(
                    text = "Stream.\nDiscover. Feel.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.onSurface,
                )
                // Signature orange brush curve under headline
                Canvas(modifier = Modifier.width(96.dp).height(14.dp)) {
                    val p = Path().apply {
                        moveTo(2f, size.height * 0.75f)
                        quadraticTo(size.width * 0.45f, -size.height * 0.15f, size.width - 2f, size.height * 0.55f)
                    }
                    drawPath(p, palette.primary, style = Stroke(width = 3.2.dp.toPx()))
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = palette.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .size(36.dp)
                            .desktopBouncyPress()
                            .clip(CircleShape)
                            .clickable { if (items.isNotEmpty()) onSelectIndex((activeIndex - 1 + items.size) % items.size) },
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .size(36.dp)
                            .desktopBouncyPress()
                            .clip(CircleShape)
                            .clickable { if (items.isNotEmpty()) onSelectIndex((activeIndex + 1) % items.size) },
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Right Large 3D Carousel with center play button & pagination dots
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (items.isNotEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(234.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val count = items.size
                        val offsets = listOf(-2, -1, 1, 2, 0)
                        offsets.forEach { rel ->
                            if (count > abs(rel)) {
                                val idx = ((activeIndex + rel) % count + count) % count
                                val entity = items[idx]
                                val isCenter = rel == 0
                                val targetOffsetX by animateDpAsState(
                                    targetValue = (rel * 150).dp,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "carouselOffsetX",
                                )
                                val targetScale by animateFloatAsState(
                                    targetValue = when (abs(rel)) {
                                        0 -> 1f
                                        1 -> 0.84f
                                        else -> 0.70f
                                    },
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "carouselScale",
                                )
                                val cardInteraction = remember { MutableInteractionSource() }
                                val displaySubtitle = sanitizeDisplayText(
                                    when (entity) {
                                        is Track -> entity.subtitle?.takeIf { it.isNotBlank() }
                                            ?: entity.artists.joinToString(", ") { it.name }
                                        else -> entity.subtitle ?: ""
                                    },
                                )

                                Box(
                                    modifier = Modifier
                                        .offset(x = targetOffsetX)
                                        .zIndex(if (isCenter) 3f else (2 - abs(rel)).toFloat())
                                        .graphicsLayer {
                                            scaleX = targetScale
                                            scaleY = targetScale
                                            rotationY = rel * -10f
                                        }
                                        .coralGlow(enabled = isCenter, color = palette.primary, alpha = 0.42f, spread = 16.dp)
                                        .size(width = 200.dp, height = 222.dp)
                                        .desktopBouncyPress(cardInteraction)
                                        .hoverable(cardInteraction)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(if (palette.isDark) Color(0xFF1E1B1D) else Color(0xFF282022))
                                        .border(
                                            BorderStroke(
                                                width = if (isCenter) 2.dp else 1.dp,
                                                color = if (isCenter) palette.primary else Color.White.copy(alpha = 0.65f),
                                            ),
                                            RoundedCornerShape(24.dp),
                                        )
                                        .clickable(interactionSource = cardInteraction, indication = null) {
                                            if (isCenter) onOpenItem(entity) else onSelectIndex(idx)
                                        },
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        val url = entity.artwork.url(480)
                                        if (url != null) {
                                            AsyncImage(
                                                model = url,
                                                contentDescription = entity.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(
                                                                if (isCenter) palette.primary.copy(alpha = 0.82f) else Color(0xFF4A3D39),
                                                                if (isCenter) Color(0xFF1B1518) else Color(0xFF221E20),
                                                            ),
                                                        ),
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(44.dp),
                                                )
                                            }
                                        }

                                        // Subtle dim on inactive side cards (keeps cards solid/opaque, no bleed-through!)
                                        if (!isCenter) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = if (abs(rel) == 1) 0.18f else 0.36f)),
                                            )
                                        }

                                        // Bottom scrim + title/artist on center card
                                        if (isCenter) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(86.dp)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                                                        ),
                                                    ),
                                            )
                                            // Centered Play button
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.94f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play",
                                                    tint = palette.darkPanel,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(14.dp),
                                            ) {
                                                Text(
                                                    text = sanitizeDisplayText(entity.title),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (displaySubtitle.isNotBlank()) {
                                                    Text(
                                                        text = displaySubtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.84f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pagination Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.forEachIndexed { idx, _ ->
                            val selected = idx == activeIndex
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 18.dp else 7.dp, 7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) palette.primary else palette.onSurfaceVariant.copy(alpha = 0.35f))
                                    .clickable { onSelectIndex(idx) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaEntityCard(entity: MediaEntity, onClick: () -> Unit) {
    val palette = LocalOpenTonePalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    OpenToneGlassCard(
        modifier = Modifier
            .width(178.dp)
            .desktopBouncyPress(interaction)
            .hoverable(interaction)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        glow = hovered,
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceContainer),
            ) {
                val url = entity.artwork.url(320)
                if (url != null) {
                    AsyncImage(
                        model = url,
                        contentDescription = entity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(36.dp).align(Alignment.Center),
                    )
                }
                // Corner Play Button matching mockup
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color(0xFF121215), modifier = Modifier.size(16.dp))
                }
            }
            Column(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                Text(
                    text = sanitizeDisplayText(entity.title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val cardSub = sanitizeDisplayText(
                    when (entity) {
                        is Track -> entity.subtitle?.takeIf { it.isNotBlank() }
                            ?: entity.artists.joinToString(", ") { it.name }
                        else -> entity.subtitle ?: ""
                    },
                )
                Text(
                    text = cardSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchScreen(ui: DesktopUiState, controller: DesktopPlayerController) {
    val palette = LocalOpenTonePalette.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(ui.focusSearchTrigger) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Search", style = MaterialTheme.typography.headlineLarge, color = palette.onBackground)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = ui.searchQuery,
                onValueChange = controller::updateSearchQuery,
                placeholder = { Text("Search songs, artists, or moods...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.primary) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.outlineVariant,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                            controller.submitSearch()
                            true
                        } else {
                            false
                        }
                    },
            )
            Button(
                onClick = { controller.submitSearch() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                modifier = Modifier.height(52.dp).desktopBouncyPress(),
            ) {
                Text("Search", fontWeight = FontWeight.Bold)
            }
        }

        if (ui.searchLoading) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.primary)
            }
        } else if (ui.searchError != null) {
            Text(ui.searchError, color = palette.error, style = MaterialTheme.typography.bodyLarge)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(ui.searchResults, key = { it.id.value }) { track ->
                    val isCurrent = ui.currentTrack?.id == track.id
                    TrackRow(
                        track = track,
                        isCurrent = isCurrent,
                        onPlay = { controller.playTrack(track, ui.searchResults) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackRow(track: Track, isCurrent: Boolean, onPlay: () -> Unit) {
    val palette = LocalOpenTonePalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .desktopBouncyPress(interaction)
            .hoverable(interaction)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onPlay),
        color = when {
            isCurrent -> palette.primaryContainer.copy(alpha = 0.65f)
            hovered -> palette.surfaceContainerHigh
            else -> palette.surface.copy(alpha = 0.92f)
        },
        border = BorderStroke(1.dp, if (isCurrent) palette.primary else palette.outlineVariant),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(palette.surfaceContainer),
            ) {
                val art = track.artwork.url(120)
                if (art != null) {
                    AsyncImage(model = art, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    track.artists.joinToString(", ") { it.name }.ifBlank { track.subtitle ?: "" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatMs(track.durationMs ?: 0L),
                style = MaterialTheme.typography.labelMedium,
                color = palette.onSurfaceVariant,
            )
            Surface(
                shape = CircleShape,
                color = palette.primary,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = palette.onPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun NowPlayingScreen(
    ui: DesktopUiState,
    playback: EnginePlaybackState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    val track = ui.currentTrack
    if (track == null) {
        ComingSoonScreen("Now Playing", "Pick any song from Home or Search to see the spinning vinyl & lyrics view.")
        return
    }

    val spinTransition = rememberInfiniteTransition(label = "vinylSpin")
    val vinylAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vinylAngle",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surface),
    ) {
        // Blurred artwork background
        val bgArt = track.artwork.url(600)
        if (bgArt != null) {
            AsyncImage(
                model = bgArt,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .alpha(if (palette.isDark) 0.28f else 0.22f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            palette.surface.copy(alpha = 0.72f),
                            palette.surface.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(28.dp)) {
            val compact = maxWidth < 880.dp
            val vinylSize = if (compact) 180.dp else 224.dp
            val artSize = if (compact) 210.dp else 248.dp

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Spinning vinyl peeking behind large rounded artwork + transport controls
                Column(
                    modifier = Modifier.weight(1.1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier.width(artSize + 100.dp).height(artSize),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        // Spinning vinyl record peeking out to the right
                        Surface(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(vinylSize)
                                .graphicsLayer {
                                    rotationZ = if (playback.isPlaying) vinylAngle else 0f
                                },
                            shape = CircleShape,
                            color = Color(0xFF141417),
                            border = BorderStroke(2.dp, palette.primary.copy(alpha = 0.45f)),
                            shadowElevation = 12.dp,
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                listOf(0.86f, 0.72f, 0.58f).forEach { f ->
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.08f),
                                        radius = (size.minDimension / 2f) * f,
                                        center = c,
                                        style = Stroke(1.5f),
                                    )
                                }
                                drawCircle(color = palette.primary, radius = size.minDimension * 0.18f, center = c)
                                drawCircle(color = Color(0xFF141417), radius = size.minDimension * 0.06f, center = c)
                            }
                        }

                        // Large rounded artwork card
                        Surface(
                            modifier = Modifier.size(artSize),
                            shape = RoundedCornerShape(26.dp),
                            color = palette.surfaceContainer,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 16.dp,
                        ) {
                            val art = track.artwork.url(600)
                            if (art != null) {
                                AsyncImage(model = art, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.onSurfaceVariant, modifier = Modifier.size(56.dp))
                                }
                            }
                        }
                    }

                    val isLiked = ui.likedTracks.any { it.id == track.id.value }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = sanitizeDisplayText(track.title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = sanitizeDisplayText(track.artists.joinToString(", ") { it.name }),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { controller.toggleLike(track) },
                            modifier = Modifier.desktopBouncyPress(),
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isLiked) "Unlike" else "Like",
                                tint = if (isLiked) palette.primary else palette.onSurfaceVariant,
                            )
                        }
                        val isDownloaded = ui.downloads.any { it.trackId == track.id.value }
                        val dlProgress = ui.downloadProgress[track.id.value]
                        IconButton(
                            onClick = { if (!isDownloaded && dlProgress == null) controller.downloadTrack(track) },
                            modifier = Modifier.desktopBouncyPress(),
                        ) {
                            if (dlProgress != null) {
                                CircularProgressIndicator(
                                    progress = { dlProgress },
                                    color = palette.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    contentDescription = if (isDownloaded) "Downloaded" else "Download",
                                    tint = if (isDownloaded) palette.primary else palette.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    val dur = playback.durationMs.coerceAtLeast(track.durationMs ?: 1L).coerceAtLeast(1L)
                    Column(
                        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThinRoundedSlider(
                            value = (playback.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac -> controller.seekToMs((frac * dur).toLong()) },
                            inactiveColor = palette.waveInactive,
                            activeColor = palette.primary,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatMs(playback.positionMs), style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
                            Text(formatMs(dur), style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = controller::toggleShuffle, modifier = Modifier.desktopBouncyPress()) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                modifier = Modifier.size(22.dp),
                                tint = if (ui.shuffleEnabled) palette.primary else palette.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = controller::previousTrack, modifier = Modifier.desktopBouncyPress()) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(28.dp), tint = palette.onSurface)
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.darkPanel,
                            border = BorderStroke(2.dp, palette.primary),
                            modifier = Modifier
                                .size(60.dp)
                                .coralGlow(enabled = ui.glowEnabled, color = palette.primary, alpha = 0.42f, spread = 14.dp)
                                .desktopBouncyPress()
                                .clickable(onClick = controller::togglePlayPause),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or Pause",
                                    tint = palette.onDarkPanel,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        IconButton(onClick = controller::nextTrack, modifier = Modifier.desktopBouncyPress()) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(28.dp), tint = palette.onSurface)
                        }
                        IconButton(onClick = controller::cycleRepeatMode, modifier = Modifier.desktopBouncyPress()) {
                            Icon(
                                if (ui.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                modifier = Modifier.size(22.dp),
                                tint = if (ui.repeatMode > 0) palette.primary else palette.onSurfaceVariant,
                            )
                        }
                    }

                    if (!playback.engineAvailable || ui.playbackError != null) {
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryContainer,
                        ) {
                            Text(
                                text = ui.playbackError ?: playback.errorMessage ?: "Audio unavailable",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Right: Lyrics glass panel
                Surface(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceContainerLow.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = palette.primary)
                                Text("Lyrics", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Sync", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceVariant)
                                Switch(
                                    checked = ui.lyricsSyncEnabled,
                                    onCheckedChange = { controller.toggleLyricsSync() },
                                    colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(2.dp)
                                .background(palette.primary, CircleShape),
                        )
                        HorizontalDivider(color = palette.outlineVariant)
                        Box(Modifier.fillMaxSize()) {
                            DesktopLyricsPanelContent(
                                lyricsState = ui.lyricsState,
                                positionMs = playback.positionMs,
                                syncEnabled = ui.lyricsSyncEnabled,
                                trackTitle = track.title,
                                onSeekMs = controller::seekToMs,
                                onRetry = controller::retryLyrics,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(ui: DesktopUiState, controller: DesktopPlayerController) {
    val palette = LocalOpenTonePalette.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = palette.onBackground)

        Surface(
            color = palette.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DesktopThemeMode.entries.forEach { mode ->
                        val active = ui.themeMode == mode
                        Button(
                            onClick = { controller.setThemeMode(mode) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) palette.primary else palette.surfaceContainer,
                                contentColor = if (active) palette.onPrimary else palette.onSurface,
                            ),
                            shape = CircleShape,
                            modifier = Modifier.desktopBouncyPress(),
                        ) { Text(mode.label) }
                    }
                }
            }
        }

        Surface(
            color = palette.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keyboard Shortcuts", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Text("Space — Play / Pause", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
                Text("Ctrl + F — Focus Search", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
                Text("Ctrl + Left / Right — Previous / Next Track", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
                Text("Ctrl + Up / Down — Volume ±5%", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AboutScreen(
    updateState: DesktopUpdateState,
    playback: EnginePlaybackState,
    onCheckUpdates: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().browse(java.net.URI(url))
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Left: Brand Hero Glass Card
        OpenToneGlassCard(
            modifier = Modifier.weight(0.9f),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceContainer,
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(96.dp)
                        .coralGlow(enabled = true, color = palette.primary, alpha = 0.28f, spread = 16.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        OpenToneBrandLogo(size = 64.dp)
                    }
                }
                Text(
                    text = DesktopBuildInfo.APP_NAME,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.onSurface,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = CircleShape,
                    color = palette.primaryContainer,
                ) {
                    Text(
                        text = "${DesktopBuildInfo.SHORT_VERSION} · ${DesktopBuildInfo.CHANNEL}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }
                Text(
                    text = "Pure Audio · Sound Architecture",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurfaceVariant,
                )
                HorizontalDivider(color = palette.outlineVariant)
                Text(
                    text = DesktopBuildInfo.MAINTAINER,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onSurface,
                )
                Text(
                    text = DesktopBuildInfo.DEVELOPER,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Website" to "https://opentoneofficial.netlify.app",
                        "GitHub" to "https://github.com/aerouslabs-dev/OpenTone",
                        "Aerous Labs" to "https://aerouslabs.netlify.app",
                    ).forEach { (label, url) ->
                        Surface(
                            shape = CircleShape,
                            color = palette.surfaceContainer,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .desktopBouncyPress()
                                .clip(CircleShape)
                                .clickable { openUrl(url) },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Right: Build Details + Shortcuts
        Column(
            modifier = Modifier.weight(1.1f),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            OpenToneGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Release & Engine", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                    HorizontalDivider(color = palette.outlineVariant)
                    AboutRow("Version", DesktopBuildInfo.SHORT_VERSION)
                    AboutRow("Full Version", "${DesktopBuildInfo.VERSION_NAME} (${DesktopBuildInfo.CHANNEL})")
                    AboutRow("Generation", DesktopBuildInfo.GENERATION.toString())
                    AboutRow("Package ID", "com.aerouslabs.opentone")
                    AboutRow(
                        "Audio Engine",
                        if (playback.engineAvailable) "${playback.engineName} (Ready)" else playback.errorMessage ?: "Unavailable",
                    )
                    AboutRow("License", "GPL-3.0")
                    HorizontalDivider(color = palette.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val updateText = when (updateState) {
                            DesktopUpdateState.Idle -> "Check GitHub for desktop-v* updates"
                            DesktopUpdateState.Checking -> "Checking GitHub Releases..."
                            DesktopUpdateState.UpToDate -> "You are on the latest version"
                            is DesktopUpdateState.Available -> "Update available: ${updateState.info.tagName}"
                            is DesktopUpdateState.Downloading -> "Downloading ${updateState.info.version} (${(updateState.progress * 100).toInt()}%)..."
                            is DesktopUpdateState.ReadyToInstall -> "Verified SHA-256 · Ready to install ${updateState.info.version}"
                            is DesktopUpdateState.Error -> updateState.message
                        }
                        Text(
                            text = updateText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateState is DesktopUpdateState.Available) palette.primary else palette.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (updateState is DesktopUpdateState.Available) {
                                Button(
                                    onClick = { openUrl(updateState.info.releaseUrl) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                ) { Text("Download ${updateState.info.version}") }
                            }
                            Button(
                                onClick = onCheckUpdates,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                            ) { Text("Check for Updates") }
                        }
                    }
                }
            }

            OpenToneGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Keyboard Shortcuts", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                    HorizontalDivider(color = palette.outlineVariant)
                    AboutRow("Play / Pause", "Space")
                    AboutRow("Focus Search", "Ctrl + F")
                    AboutRow("Previous / Next Track", "Ctrl + Left / Right")
                    AboutRow("Volume ±5%", "Ctrl + Up / Down")
                }
            }
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    val palette = LocalOpenTonePalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
    }
}

@Composable
private fun ComingSoonScreen(title: String, detail: String) {
    val palette = LocalOpenTonePalette.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            color = palette.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.outlineVariant),
        ) {
            Column(
                Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
