package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.HeartBurstButton
import com.aerouslabs.opentone.core.designsystem.motion.LiveEqualizerBars
import com.aerouslabs.opentone.core.designsystem.motion.LocalHapticsEnabled
import com.aerouslabs.opentone.core.designsystem.motion.MorphingPlayPauseIcon
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneShimmerBox
import com.aerouslabs.opentone.core.designsystem.motion.rememberShouldAnimateLooping
import com.aerouslabs.opentone.core.designsystem.motion.sharedArtwork
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.PlaybackState
import com.aerouslabs.opentone.core.model.PlaybackStatus
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.DetailViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Album / Playlist / Artist Detail screen matching the v7.0 right mockup:
 * - Back, album title, overflow menu
 * - Large circular hero artwork (shared transition + gentle spin when playing) with centered white Play button
 * - Title, artist, optional real description, real metadata (song count, duration, like burst)
 * - "Play Album" & "Shuffle" buttons
 * - Numbered track list with durations, menus, swipe-to-queue/like with undo, "See All ->"
 * - Dark bottom action panel (Add to playlist, Queue, Favourite) stacked cleanly BELOW the mini-player so it never covers it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    kind: DetailKind,
    rawId: String,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit = {},
    playback: PlaybackState = PlaybackState(),
    isCurrentLiked: Boolean = false,
    onOpenNowPlaying: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onToggleCurrentLike: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var showAllTracks by rememberSaveable { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var trackMenuTarget by remember { mutableStateOf<Pair<Int, Track>?>(null) }
    var firstLoadStagger by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(kind, rawId) {
        viewModel.load(kind, rawId)
    }
    LaunchedEffect(state.tracks.isNotEmpty()) {
        if (state.tracks.isNotEmpty() && firstLoadStagger) {
            delay(500L)
            firstLoadStagger = false
        }
    }

    val isAlbumPlaying = remember(state.tracks, state.playingTrackId, state.isPlaying) {
        state.isPlaying && state.tracks.any { it.id.value == state.playingTrackId }
    }
    val shouldRotate = rememberShouldAnimateLooping(isAlbumPlaying && !reduceMotion)
    var heroAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldRotate) {
        if (!shouldRotate) return@LaunchedEffect
        var lastMs = 0L
        while (true) {
            withInfiniteAnimationFrameMillis { frameMs ->
                if (lastMs != 0L) {
                    heroAngle = (heroAngle + ((frameMs - lastMs) / 1000f) * 16f) % 360f
                }
                lastMs = frameMs
            }
        }
    }

    val headerParallax = remember(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0) -(listState.firstVisibleItemScrollOffset * 0.25f) else -90f
    }

    fun shareAlbum() {
        val shareText = viewModel.shareText()
        val albumLink = com.aerouslabs.opentone.share.ShareLink.buildAlbumUrl(
            title = state.title,
            tracks = state.tracks,
        )
        val payload = if (albumLink != null) "$shareText\n\nOpen album in OpenTone:\n$albumLink" else shareText
        val shareIntent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, payload)
        context.startActivity(Intent.createChooser(shareIntent, "Share ${state.title}"))
    }

    fun triggerSwipeQueue(track: Track) {
        viewModel.addToQueue(track)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = "Added \"${track.title}\" to queue",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) viewModel.undoAddToQueue(track)
        }
    }

    fun triggerSwipeLike(track: Track, wasLiked: Boolean) {
        viewModel.toggleLikeTrack(track)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = if (wasLiked) "Removed \"${track.title}\" from Liked" else "Saved \"${track.title}\" to Liked",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) viewModel.toggleLikeTrack(track)
        }
    }

    val showMiniPlayer = playback.hasMedia && playback.current != null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(color = palette.background, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground,
                        )
                    }
                    Text(
                        text = state.title.ifBlank { "Album" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )
                    IconButton(
                        onClick = { moreMenuOpen = true },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            tint = palette.onBackground,
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Live mini-player stacked cleanly ABOVE the Album Detail dark action panel so it is NEVER covered
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                AnimatedVisibility(visible = showMiniPlayer) {
                    DetailMiniPlayerStrip(
                        playback = playback,
                        isLiked = isCurrentLiked,
                        onOpenNowPlaying = onOpenNowPlaying,
                        onToggleLike = onToggleCurrentLike,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                    )
                }

                // Concept Dark Bottom Action Panel: Add to playlist | Queue | Favourite
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = if (showMiniPlayer) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = palette.darkPanel,
                    border = if (palette.isBlackGlass) BorderStroke(1.dp, palette.darkPanelBorder) else null,
                    shadowElevation = 10.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { showAddToPlaylist = true },
                            enabled = state.tracks.isNotEmpty(),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = "Add to playlist",
                                tint = palette.onDarkPanel,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                        IconButton(
                            onClick = onOpenQueue,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Queue",
                                tint = palette.onDarkPanel,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                        HeartBurstButton(
                            liked = state.isSaved,
                            onClick = viewModel::toggleSave,
                            inactiveTint = palette.onDarkPanel,
                            activeTint = palette.primary,
                            iconSize = 25.dp,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DriftingAmbientBlobs(intensity = 0.65f)

            PullToRefreshBox(
                isRefreshing = state.isLoading && state.tracks.isNotEmpty(),
                onRefresh = { viewModel.load(kind, rawId) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.isLoading && state.tracks.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            OpenToneShimmerBox(modifier = Modifier.size(220.dp), shape = CircleShape)
                            OpenToneShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(26.dp), shape = CircleShape)
                            OpenToneShimmerBox(modifier = Modifier.fillMaxWidth(0.35f).height(16.dp), shape = CircleShape)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OpenToneShimmerBox(modifier = Modifier.weight(1f).height(50.dp), shape = CircleShape)
                                OpenToneShimmerBox(modifier = Modifier.weight(1f).height(50.dp), shape = CircleShape)
                            }
                            repeat(4) {
                                OpenToneShimmerBox(modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp))
                            }
                        }
                    }
                    state.errorMessage != null && state.tracks.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            OpenToneEmptyState(
                                title = "Couldn't load details",
                                subtitle = state.errorMessage.orEmpty(),
                                actionLabel = "Retry",
                                onAction = { viewModel.load(kind, rawId) },
                            )
                        }
                    }
                    else -> {
                        val visibleTracks = remember(state.tracks, showAllTracks) {
                            if (showAllTracks || state.tracks.size <= 5) state.tracks else state.tracks.take(5)
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Centered Hero Artwork + Metadata + Play Album / Shuffle CTAs
                            item(key = "detail_hero") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { translationY = headerParallax * 0.4f },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier.size(230.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        TrackArtwork(
                                            artwork = state.artwork,
                                            contentDescription = state.title,
                                            size = 222.dp,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .sharedArtwork("detail_artwork_$rawId")
                                                .shadow(
                                                    elevation = if (palette.isDark) 8.dp else 16.dp,
                                                    shape = CircleShape,
                                                    ambientColor = palette.primary.copy(alpha = 0.25f),
                                                )
                                                .graphicsLayer { rotationZ = heroAngle },
                                        )
                                        Surface(
                                            onClick = { viewModel.playAll(0) },
                                            shape = RoundedCornerShape(18.dp),
                                            color = palette.surface,
                                            shadowElevation = 8.dp,
                                            border = BorderStroke(1.dp, palette.outlineVariant),
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .size(58.dp)
                                                .bouncyPress(pressedScale = 0.90f),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                MorphingPlayPauseIcon(
                                                    isPlaying = isAlbumPlaying,
                                                    isLoading = false,
                                                    tint = if (palette.isDark) palette.primary else palette.secondary,
                                                    size = 28.dp,
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(16.dp))

                                    Text(
                                        text = state.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = palette.onBackground,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val displayArtist = state.artistName ?: state.subtitle?.takeIf { !it.contains("songs", ignoreCase = true) }
                                    if (!displayArtist.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = displayArtist,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = palette.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    state.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    // Real metadata pills row: song count | total duration | Liked toggle
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        if (state.tracks.isNotEmpty()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    tint = palette.primary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "${state.tracks.size} Songs",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        state.totalDurationMs?.takeIf { it > 0L }?.let { totalMs ->
                                            val mins = (totalMs / 60_000L).toInt().coerceAtLeast(1)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = palette.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "$mins min",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .bouncyPress(pressedScale = 0.92f, onClick = viewModel::toggleSave)
                                                .padding(horizontal = 4.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (state.isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = if (state.isSaved) "Liked" else "Like album",
                                                tint = if (state.isSaved) palette.primary else palette.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (state.isSaved) "Liked" else "Like",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (state.isSaved) palette.primary else palette.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(16.dp))

                                    if (state.tracks.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Button(
                                                onClick = { viewModel.playAll(0) },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.darkPanel,
                                                    contentColor = palette.onDarkPanel,
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .bouncyPress(onClick = null),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (kind == DetailKind.ALBUM) "Play Album" else "Play All",
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }
                                            Surface(
                                                onClick = viewModel::shuffleAll,
                                                shape = CircleShape,
                                                color = palette.surface,
                                                border = BorderStroke(1.dp, palette.outlineVariant),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .bouncyPress(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Shuffle,
                                                        null,
                                                        tint = palette.onSurface,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "Shuffle",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = palette.onSurface,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (state.isDownloadingAny) {
                                        Spacer(Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            progress = { state.downloadProgress },
                                            color = palette.primary,
                                            trackColor = palette.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            if (state.tracks.isNotEmpty()) {
                                item(key = "tracks_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 14.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Tracks",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.onBackground,
                                        )
                                        if (state.tracks.size > 5) {
                                            TextButton(
                                                onClick = { showAllTracks = !showAllTracks },
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .bouncyPress(),
                                            ) {
                                                Text(
                                                    text = if (showAllTracks) "Show Less" else "See All",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.onSurfaceVariant,
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = palette.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(
                                    items = visibleTracks,
                                    key = { idx, t -> "det_num_${idx}_${t.id.value}" },
                                ) { idx, track ->
                                    val isCurrent = state.playingTrackId == track.id.value
                                    val isLiked = track.id.value in state.likedIds
                                    NumberedDetailTrackRow(
                                        number = idx + 1,
                                        track = track,
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && state.isPlaying,
                                        isLiked = isLiked,
                                        onPlay = { viewModel.playAll(idx) },
                                        onMenu = { trackMenuTarget = idx to track },
                                        onSwipeQueue = { triggerSwipeQueue(track) },
                                        onSwipeLike = { triggerSwipeLike(track, wasLiked = isLiked) },
                                        modifier = Modifier.staggeredEntrance(idx, firstLoadStagger),
                                    )
                                }
                            } else {
                                item(key = "tracks_empty") {
                                    OpenToneEmptyState(
                                        title = "No tracks found",
                                        subtitle = "This item doesn't have playable tracks right now.",
                                        modifier = Modifier.padding(top = 18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    GlassMenuSheet(
        visible = moreMenuOpen,
        onDismiss = { moreMenuOpen = false },
        title = state.title.ifBlank { "Details" },
        subtitle = state.artistName ?: state.subtitle,
        actions = buildList {
            if (state.tracks.isNotEmpty()) {
                add(GlassMenuAction("Play Album", Icons.Rounded.PlayArrow, onClick = { viewModel.playAll(0) }))
                add(GlassMenuAction("Shuffle", Icons.Rounded.Shuffle, onClick = viewModel::shuffleAll))
                add(GlassMenuAction("Add all to playlist", Icons.AutoMirrored.Rounded.PlaylistAdd, onClick = { showAddToPlaylist = true }))
                add(GlassMenuAction("Add all to queue", Icons.AutoMirrored.Rounded.QueueMusic, onClick = viewModel::queueAll))
                if (state.downloadableCount > 0) {
                    add(
                        GlassMenuAction(
                            label = if (state.isFullyDownloaded) "Remove offline copy" else "Keep offline",
                            icon = if (state.isFullyDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            onClick = viewModel::toggleDownloadPlaylist,
                        ),
                    )
                }
            }
            add(GlassMenuAction("Share album link", Icons.Rounded.Share, onClick = ::shareAlbum))
            val shareableAlbumUrl = com.aerouslabs.opentone.share.ShareLink.buildAlbumUrl(state.title, state.tracks)
            if (shareableAlbumUrl != null) {
                add(
                    GlassMenuAction(
                        label = "Submit to Community",
                        subtitle = "Send album link for curator approval",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            com.aerouslabs.opentone.share.CommunityRepository.openSubmissionSheet(
                                context = context,
                                albumTitle = state.title,
                                albumLink = shareableAlbumUrl,
                                trackCount = state.tracks.count { it.id.source != "local" }
                                    .coerceAtMost(com.aerouslabs.opentone.share.ShareLinkConfig.MAX_SHARED_ALBUM_SONGS),
                            )
                        },
                    ),
                )
            }
        },
    )

    val menuPair = trackMenuTarget
    GlassMenuSheet(
        visible = menuPair != null,
        onDismiss = { trackMenuTarget = null },
        title = menuPair?.second?.title.orEmpty(),
        subtitle = menuPair?.second?.artistLine,
        actions = if (menuPair == null) {
            emptyList()
        } else {
            val (idx, track) = menuPair
            val isLiked = track.id.value in state.likedIds
            buildList {
                add(GlassMenuAction("Play next", Icons.Rounded.PlayArrow, onClick = { viewModel.playNext(track) }))
                add(GlassMenuAction("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic, onClick = { triggerSwipeQueue(track) }))
                add(
                    GlassMenuAction(
                        label = if (isLiked) "Remove from liked" else "Like song",
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        onClick = { viewModel.toggleLikeTrack(track) },
                    ),
                )
                if (track.id.source != "local") {
                    add(
                        GlassMenuAction(
                            label = if (track.id.value in state.downloadedIds) "Remove offline copy" else "Keep offline",
                            icon = if (track.id.value in state.downloadedIds) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            onClick = { viewModel.toggleTrackDownload(track) },
                        ),
                    )
                }
                if (kind == DetailKind.LOCAL_PLAYLIST) {
                    add(
                        GlassMenuAction(
                            label = "Remove from playlist",
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = { viewModel.removeFromLocalPlaylist(idx) },
                        ),
                    )
                }
            }
        },
    )

    if (showAddToPlaylist) {
        GlassDialog(
            onDismissRequest = {
                showAddToPlaylist = false
                newPlaylistName = ""
            },
            title = "Add to playlist",
            subtitle = state.title,
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            viewModel.createPlaylistAndAddAll(newPlaylistName)
                            newPlaylistName = ""
                        }
                        showAddToPlaylist = false
                    },
                ) { Text(if (newPlaylistName.isNotBlank()) "Create & Add" else "Done") }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = palette.primary,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .size(48.dp)
                        .bouncyPress {
                            if (newPlaylistName.isNotBlank()) {
                                viewModel.createPlaylistAndAddAll(newPlaylistName)
                                newPlaylistName = ""
                                showAddToPlaylist = false
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = palette.onPrimary)
                    }
                }
            }
            if (state.playlists.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(state.playlists, key = { _, p -> p.id }) { _, pl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .bouncyPress {
                                    viewModel.addAllToPlaylist(pl.id)
                                    showAddToPlaylist = false
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(pl.title, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
                                Text("${pl.count}", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumberedDetailTrackRow(
    number: Int,
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onPlay: () -> Unit,
    onMenu: () -> Unit,
    onSwipeQueue: () -> Unit,
    onSwipeLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val activeTint = if (palette.isDark) palette.primary else palette.secondary
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeQueue()
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeLike()
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bg = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> palette.primaryContainer
                SwipeToDismissBoxValue.EndToStart -> palette.secondaryContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            Surface(shape = RoundedCornerShape(14.dp), color = bg, modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = align) {
                    if (dir == SwipeToDismissBoxValue.StartToEnd) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = palette.onPrimaryContainer)
                    } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                        Icon(
                            if (isLiked) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                            contentDescription = "Like",
                            tint = palette.onSecondaryContainer,
                        )
                    }
                }
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isCurrent) palette.primaryContainer.copy(alpha = 0.55f) else palette.background,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .bouncyPress(pressedScale = 0.97f, onClick = onPlay),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.width(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCurrent) {
                        LiveEqualizerBars(isPlaying = isPlaying, color = activeTint, modifier = Modifier.size(16.dp))
                    } else {
                        Text(
                            text = "$number",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isCurrent) activeTint else palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                track.durationMs?.takeIf { it > 0L }?.let { ms ->
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatDurationMs(ms),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onMenu,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .bouncyPress(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMiniPlayerStrip(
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
    val loading = playback.status == PlaybackStatus.LOADING || playback.status == PlaybackStatus.BUFFERING
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = palette.surfaceContainer,
        border = BorderStroke(1.dp, palette.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(track.id.value) {
                detectDragGestures(
                    onDragStart = { accumX = 0f; accumY = 0f },
                    onDrag = { change, drag ->
                        change.consume()
                        accumX += drag.x
                        accumY += drag.y
                    },
                    onDragEnd = {
                        if (accumY < -36f && abs(accumY) > abs(accumX)) onOpenNowPlaying()
                        else if (abs(accumX) > 48f && abs(accumX) > abs(accumY)) {
                            if (accumX < 0f) onSkipNext() else onSkipPrevious()
                        }
                        accumX = 0f; accumY = 0f
                    },
                )
            }
            .clickable(onClick = onOpenNowPlaying),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                size = 38.dp,
                shape = CircleShape,
                modifier = Modifier.sharedArtwork("player_artwork_${track.id.value}"),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artistLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HeartBurstButton(
                liked = isLiked,
                onClick = onToggleLike,
                inactiveTint = palette.onSurfaceVariant,
                activeTint = palette.primary,
                iconSize = 20.dp,
            )
            Surface(
                onClick = onTogglePlayPause,
                shape = RoundedCornerShape(12.dp),
                color = palette.primary,
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                    .size(40.dp)
                    .bouncyPress(pressedScale = 0.90f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MorphingPlayPauseIcon(
                        isPlaying = playback.isPlaying,
                        isLoading = loading,
                        tint = palette.onPrimary,
                        size = 20.dp,
                    )
                }
            }
        }
    }
}
