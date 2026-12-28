package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.motion.HeartBurstButton
import com.aerouslabs.opentone.core.designsystem.motion.LocalAnimatedVisibilityScope
import com.aerouslabs.opentone.core.designsystem.motion.LocalHapticsEnabled
import com.aerouslabs.opentone.core.designsystem.motion.LocalSharedTransitionScope
import com.aerouslabs.opentone.core.designsystem.motion.MorphingPlayPauseIcon
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneMotionTokens
import com.aerouslabs.opentone.core.designsystem.motion.rememberShouldAnimateLooping
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.model.PlaybackStatus
import com.aerouslabs.opentone.core.model.RepeatMode
import com.aerouslabs.opentone.player.SleepTimer
import com.aerouslabs.opentone.ui.common.GlAudioVisualizer
import com.aerouslabs.opentone.ui.common.rememberDynamicArtworkColors
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.NowPlayingViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenDetail: (DetailKind, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NowPlayingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    val context = LocalContext.current
    val track = state.playback.current

    var overflowOpen by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showStoryStudio by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    val dynColors = rememberDynamicArtworkColors(
        artworkUrl = track?.artwork?.url(300),
        enabled = state.dynamicArtTheme,
        fallbackPrimary = palette.primary,
        fallbackSecondary = palette.secondary,
        isDark = palette.isDark,
    )
    val accentColor = if (state.dynamicArtTheme && track != null) dynColors.primary else palette.primary

    var collapseDragY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { collapseDragY = 0f },
                    onDragEnd = {
                        if (collapseDragY > 110f) onBack()
                        collapseDragY = 0f
                    },
                    onDragCancel = { collapseDragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f || collapseDragY > 0f) {
                            collapseDragY = (collapseDragY + dragAmount).coerceAtLeast(0f)
                        }
                    },
                )
            },
    ) {
        // Gentle cover-art ambient glow + main player content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            if (track != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.34f),
                            radius = size.width * 0.72f,
                        ),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Concept Top Bar: Back chevron, centered "Now playing", overflow menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = palette.onBackground,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    Text(
                        text = "Now playing",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    IconButton(
                        onClick = { overflowOpen = true },
                        enabled = track != null,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Player menu",
                            tint = palette.onBackground,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                if (track == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.primaryContainer,
                                modifier = Modifier.size(80.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = palette.onPrimaryContainer,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Nothing playing",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.onBackground,
                            )
                            Text(
                                text = "Pick a song from Home or your Library to start listening.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onBack,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .bouncyPress(),
                            ) {
                                Text("Back to Home")
                            }
                        }
                    }
                    return@Column
                }

                AnimatedVisibility(
                    visible = state.playback.isBluetoothOutput,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.surface,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "Bluetooth audio output",
                                tint = accentColor,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Wireless Headphones",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.onSurface,
                            )
                        }
                    }
                }

                // Artwork Stage: circular rotating artwork with centered white play/pause & subtle side prev/next hints
                val swipeScope = rememberCoroutineScope()
                val swipeOffsetX = remember(track.id.value) { Animatable(0f) }
                val shouldRotate = rememberShouldAnimateLooping(state.playback.isPlaying && !reduceMotion)
                var discAngle by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(shouldRotate) {
                    if (!shouldRotate) return@LaunchedEffect
                    var lastTime = 0L
                    while (true) {
                        withInfiniteAnimationFrameMillis { frameMs ->
                            if (lastTime != 0L) {
                                val deltaSec = (frameMs - lastTime) / 1000f
                                // Slow rotation (~18 degrees/sec), holding exact angle on pause
                                discAngle = (discAngle + deltaSec * 18f) % 360f
                            }
                            lastTime = frameMs
                        }
                    }
                }

                val loading = state.playback.status == PlaybackStatus.LOADING || state.playback.status == PlaybackStatus.BUFFERING
                val sharedArtworkMod = if (sharedScope != null && animScope != null) {
                    with(sharedScope) {
                        Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState(key = "player_artwork_${track.id.value}"),
                            animatedVisibilityScope = animScope,
                        )
                    }
                } else {
                    Modifier
                }

                Spacer(Modifier.weight(0.35f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(242.dp)
                        .pointerInput(track.id.value) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val dx = swipeOffsetX.value
                                    swipeScope.launch {
                                        if (dx < -72f) {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            swipeOffsetX.animateTo(-180f, tween(140))
                                            viewModel.next()
                                        } else if (dx > 72f) {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            swipeOffsetX.animateTo(180f, tween(140))
                                            viewModel.previous()
                                        }
                                        swipeOffsetX.animateTo(0f, OpenToneMotionTokens.settleSpring())
                                    }
                                },
                                onDragCancel = {
                                    swipeScope.launch {
                                        swipeOffsetX.animateTo(0f, OpenToneMotionTokens.settleSpring())
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    swipeScope.launch {
                                        swipeOffsetX.snapTo((swipeOffsetX.value + dragAmount).coerceIn(-200f, 200f))
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Left edge faint Previous circle hint
                    Surface(
                        onClick = viewModel::previous,
                        shape = CircleShape,
                        color = palette.surfaceContainer,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (-22).dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .size(58.dp)
                            .bouncyPress(),
                    ) {
                        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.padding(end = 10.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Right edge faint Next circle hint
                    Surface(
                        onClick = viewModel::next,
                        shape = CircleShape,
                        color = palette.surfaceContainer,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 22.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .size(58.dp)
                            .bouncyPress(),
                    ) {
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(start = 10.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next track",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Main rotating round artwork + centered white play/pause button
                    val artworkUrl = track.artwork.url(600) ?: track.artwork.sizes.lastOrNull()?.url
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
                            .size(226.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(220.dp)
                                .then(sharedArtworkMod)
                                .shadow(
                                    elevation = if (palette.isDark) 10.dp else 18.dp,
                                    shape = CircleShape,
                                    ambientColor = accentColor.copy(alpha = 0.35f),
                                    spotColor = accentColor.copy(alpha = 0.35f),
                                )
                                .graphicsLayer {
                                    if (state.visualizerMode != 1) {
                                        rotationZ = discAngle
                                    }
                                },
                            shape = CircleShape,
                            color = palette.surfaceContainer,
                            border = BorderStroke(2.dp, accentColor.copy(alpha = 0.25f)),
                        ) {
                            if (state.visualizerMode == 1) {
                                GlAudioVisualizer(
                                    isPlaying = state.playback.isPlaying && !reduceMotion,
                                    primaryColor = dynColors.primary,
                                    secondaryColor = dynColors.secondary,
                                    backgroundColor = palette.navyPanel,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                var imgOk by remember(artworkUrl) { mutableStateOf(false) }
                                var imgErr by remember(artworkUrl) { mutableStateOf(false) }
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    if (artworkUrl != null && !imgErr) {
                                        AsyncImage(
                                            model = artworkUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            onState = { s ->
                                                when (s) {
                                                    is AsyncImagePainter.State.Success -> { imgOk = true; imgErr = false }
                                                    is AsyncImagePainter.State.Error -> { imgErr = true }
                                                    else -> Unit
                                                }
                                            },
                                        )
                                    }
                                    if (artworkUrl == null || imgErr || !imgOk) {
                                        Icon(
                                            Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = palette.onSurfaceVariant,
                                            modifier = Modifier.size(64.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Centered concept white rounded-square Play/Pause button
                        Surface(
                            onClick = viewModel::togglePlayPause,
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .size(58.dp)
                                .bouncyPress(pressedScale = 0.92f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MorphingPlayPauseIcon(
                                    isPlaying = state.playback.isPlaying,
                                    isLoading = loading,
                                    tint = if (palette.isDark) palette.primary else palette.secondary,
                                    size = 28.dp,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(0.30f))

                // Centered Russo One title & Urbanist artist
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimatedContent(
                        targetState = track.id.value to track.title.ifBlank { "Untitled track" },
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "npTitle",
                    ) { (_, title) ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Actionable multi-line error banner (never truncated with ellipsis)
                val errMsg = state.playback.error
                AnimatedVisibility(visible = !errMsg.isNullOrBlank()) {
                    Surface(
                        onClick = viewModel::togglePlayPause,
                        shape = RoundedCornerShape(14.dp),
                        color = palette.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.error.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = errMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.error,
                                maxLines = Int.MAX_VALUE,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.error,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Interactive Moving Waveform Seek Bar
                val durationMs = state.playback.durationMs.coerceAtLeast(1L)
                val liveFraction = (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                var isScrubbing by remember(track.id.value) { mutableStateOf(false) }
                var dragFraction by remember(track.id.value) { mutableFloatStateOf(liveFraction) }
                val shownFraction = if (isScrubbing) dragFraction else liveFraction
                val smoothFraction by animateFloatAsState(
                    targetValue = shownFraction,
                    animationSpec = if (isScrubbing) spring(stiffness = Spring.StiffnessHigh) else OpenToneMotionTokens.settleSpring(),
                    label = "waveformFraction",
                )
                val displayedPositionMs = if (isScrubbing) (dragFraction * durationMs).toLong() else state.positionMs

                WaveformSeekBar(
                    trackId = track.id.value,
                    fraction = smoothFraction,
                    isPlaying = state.playback.isPlaying,
                    activeColor = accentColor,
                    inactiveColor = palette.waveInactive,
                    onScrubStart = { frac ->
                        isScrubbing = true
                        dragFraction = frac
                    },
                    onScrubUpdate = { frac ->
                        isScrubbing = true
                        dragFraction = frac
                    },
                    onScrubFinish = { frac ->
                        viewModel.seekTo((frac * durationMs).toLong())
                        isScrubbing = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                )

                Spacer(Modifier.height(6.dp))

                // Centered elapsed | total timestamps matching concept
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatDurationMs(displayedPositionMs),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isScrubbing) accentColor else palette.onBackground,
                    )
                    Text(
                        text = "|",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                    Text(
                        text = formatDurationMs(state.playback.durationMs),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Accessible Secondary Utility Row (48.dp touch targets): Shuffle, Repeat, Offline, Sleep, EQ
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = viewModel::toggleShuffle,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.playback.shuffle) accentColor else palette.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = viewModel::cycleRepeat,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = if (state.playback.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat mode",
                            tint = if (state.playback.repeat == RepeatMode.OFF) palette.onSurfaceVariant else accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    if (track.id.source != "local") {
                        IconButton(
                            onClick = viewModel::toggleKeepOffline,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            when {
                                state.isDownloading -> CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = accentColor,
                                )
                                state.isKept -> Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = "Kept offline",
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Keep offline",
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    val timerActive = state.sleepRemainingMs != null || state.sleepAfterTrack
                    Surface(
                        onClick = { showSleepTimerSheet = true },
                        shape = CircleShape,
                        color = if (timerActive) accentColor.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (timerActive) 10.dp else 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Sleep Timer",
                                tint = if (timerActive) accentColor else palette.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                            if (state.sleepAfterTrack) {
                                Text("End", style = MaterialTheme.typography.labelSmall, color = accentColor)
                            } else {
                                state.sleepRemainingMs?.let { remMs ->
                                    Text(
                                        text = formatDurationMs(remMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accentColor,
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Equalizer",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = { showShareSheet = true },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share song card",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Compact Live Lyrics preview strip (tap or swipe up opens full synced sheet)
                val activeLine = remember(state.lyrics, state.positionMs) {
                    currentLyricPair(state.lyrics, state.positionMs)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -18f) viewModel.openLyrics()
                            }
                        }
                        .bouncyPress(pressedScale = 0.98f) { viewModel.openLyrics() },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        AnimatedContent(
                            targetState = activeLine.first ?: if (state.lyricsLoading) "Loading synced lyrics…" else state.whyThisSong,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                            modifier = Modifier.weight(1f),
                            label = "liveLyricStrip",
                        ) { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand Lyrics",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(Modifier.weight(0.25f))
            }
        }

        // Concept Anchored Navy Dock: Add to playlist | Queue | Favourite (HeartBurstButton)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = palette.navyPanel,
            border = if (palette.isBlackGlass) BorderStroke(1.dp, palette.navyPanelBorder) else null,
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { showAddToPlaylist = true },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .bouncyPress(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = palette.onNavyPanel,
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
                        tint = palette.onNavyPanel,
                        modifier = Modifier.size(25.dp),
                    )
                }

                HeartBurstButton(
                    liked = state.isLiked,
                    onClick = viewModel::toggleLike,
                    inactiveTint = palette.onNavyPanel,
                    activeTint = palette.primary,
                    iconSize = 25.dp,
                )
            }
        }
    }

    // Overflow Player Menu Sheet
    val moreActions = buildList {
        add(
            GlassMenuAction(
                label = if (state.visualizerMode == 1) "Show Album Artwork" else "Show OpenGL Visualizer",
                icon = Icons.Rounded.GraphicEq,
                onClick = viewModel::toggleVisualizerMode,
            ),
        )
        add(
            GlassMenuAction(
                label = if (state.floatingLyrics) "Hide Floating Lyrics" else "Show Floating Lyrics",
                icon = Icons.Rounded.Lyrics,
                onClick = viewModel::toggleFloatingLyrics,
            ),
        )
        add(
            GlassMenuAction(
                label = "Add to playlist",
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                onClick = { showAddToPlaylist = true },
            ),
        )
        track?.album?.id?.let { albumId ->
            add(
                GlassMenuAction(
                    label = "Go to album",
                    icon = Icons.Rounded.Album,
                    onClick = { onOpenDetail(DetailKind.ALBUM, albumId.value) },
                ),
            )
        }
        if (track != null) {
            add(
                GlassMenuAction(
                    label = "Share card & link",
                    icon = Icons.Rounded.Share,
                    onClick = { showShareSheet = true },
                ),
            )
            add(
                GlassMenuAction(
                    label = "Story Studio (Instagram)",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = { showStoryStudio = true },
                ),
            )
        }
    }
    GlassMenuSheet(
        visible = overflowOpen,
        onDismiss = { overflowOpen = false },
        title = track?.title.orEmpty(),
        subtitle = track?.let { it.artistLine.ifBlank { it.album?.title ?: "OpenTone" } },
        actions = moreActions,
    )

    if (showShareSheet && track != null) {
        ShareCardSheet(
            track = track,
            positionMs = state.positionMs,
            onDismiss = { showShareSheet = false },
            onOpenStoryStudio = { showStoryStudio = true },
        )
    }

    if (showStoryStudio && track != null) {
        StoryStudioDialog(
            currentTrack = track,
            positionMs = state.positionMs,
            extraTracksPool = state.playback.queue,
            lyrics = state.lyrics,
            onDismiss = { showStoryStudio = false },
        )
    }

    // Full Live Synced Lyrics & Why This Song Sheet
    if (state.showLyricsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeLyrics,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = palette.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Lyrics",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onSurface,
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = state.whyThisSong,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onPrimaryContainer,
                        )
                    }
                }

                when {
                    state.lyricsLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = palette.primary)
                        }
                    }
                    state.lyrics == null -> {
                        Text(
                            text = "No lyrics found for this track.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 24.dp),
                        )
                    }
                    state.lyrics is Lyrics.Synced -> {
                        val synced = (state.lyrics as Lyrics.Synced).lines
                        val activeIdx = remember(synced, state.positionMs) {
                            synced.indexOfLast { it.startMs <= state.positionMs }.coerceAtLeast(0)
                        }
                        val listState = rememberLazyListState()
                        LaunchedEffect(activeIdx) {
                            if (synced.isNotEmpty()) {
                                listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                            }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(synced, key = { i, l -> "${l.startMs}_$i" }) { idx, line ->
                                val isCurrent = idx == activeIdx
                                val lineScale by animateFloatAsState(
                                    targetValue = if (isCurrent && !reduceMotion) 1.04f else 0.98f,
                                    animationSpec = OpenToneMotionTokens.bounceSpring(),
                                    label = "lyrScale_$idx",
                                )
                                val activeLyricColor = if (palette.isDark) palette.primary else palette.secondary
                                val lineColor by animateColorAsState(
                                    targetValue = if (isCurrent) activeLyricColor else palette.onSurfaceVariant.copy(alpha = 0.65f),
                                    label = "lyrColor_$idx",
                                )
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = lineColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 40.dp)
                                        .graphicsLayer {
                                            scaleX = lineScale
                                            scaleY = lineScale
                                        }
                                        .clickable { viewModel.seekTo(line.startMs) },
                                )
                            }
                        }
                    }
                    else -> {
                        val lines = when (val lyrics = state.lyrics!!) {
                            is Lyrics.Plain -> lyrics.lines
                            Lyrics.Instrumental -> listOf("Instrumental")
                            is Lyrics.Synced -> lyrics.lines.map { it.text }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(lines) { _, line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Sleep Timer Sheet
    if (showSleepTimerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSleepTimerSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = palette.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Sleep Timer",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onSurface,
                )
                val remMs = state.sleepRemainingMs
                Text(
                    text = when {
                        state.sleepAfterTrack -> "Playback will stop after the current track."
                        remMs != null -> "Remaining: ${formatDurationMs(remMs)}"
                        else -> "Automatically pause playback after a duration."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SleepTimer.PRESETS.forEach { mins ->
                        Surface(
                            onClick = {
                                viewModel.startSleepTimer(mins)
                                showSleepTimerSheet = false
                            },
                            shape = CircleShape,
                            color = palette.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                Surface(
                    onClick = {
                        viewModel.startSleepAfterTrack()
                        showSleepTimerSheet = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .bouncyPress(),
                ) {
                    Text(
                        text = "Stop at end of current track",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                if (state.sleepRemainingMs != null || state.sleepAfterTrack) {
                    TextButton(
                        onClick = {
                            viewModel.cancelSleepTimer()
                            showSleepTimerSheet = false
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .align(Alignment.End),
                    ) {
                        Text("Turn off timer")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showAddToPlaylist) {
        GlassDialog(
            onDismissRequest = {
                showAddToPlaylist = false
                newPlaylistName = ""
            },
            title = "Add to playlist",
            subtitle = track?.let { "Choose a playlist for ${it.title}" } ?: "Choose a playlist",
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            viewModel.createPlaylistAndAdd(newPlaylistName)
                            newPlaylistName = ""
                        }
                        showAddToPlaylist = false
                    },
                ) { Text(if (newPlaylistName.isNotBlank()) "Create & Add" else "Close") }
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
                                viewModel.createPlaylistAndAdd(newPlaylistName)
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
            if (state.playlists.isEmpty()) {
                Text(
                    text = "Create your first playlist above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(state.playlists, key = { _, p -> p.id }) { _, pl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .bouncyPress(pressedScale = 0.97f) {
                                    viewModel.addToPlaylist(pl.id)
                                    showAddToPlaylist = false
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pl.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = palette.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${pl.count}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformSeekBar(
    trackId: String,
    fraction: Float,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onScrubStart: (Float) -> Unit,
    onScrubUpdate: (Float) -> Unit,
    onScrubFinish: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heights = remember(trackId) {
        val seed = trackId.hashCode()
        List(44) { idx ->
            val raw = abs(sin((idx + 1) * 0.61 + (seed % 97) * 0.13)).toFloat()
            val envelope = 0.35f + 0.65f * raw
            envelope.coerceIn(0.22f, 1f)
        }
    }
    val animateWave = rememberShouldAnimateLooping(isPlaying)
    val phase = if (animateWave) {
        val inf = rememberInfiniteTransition(label = "waveProgress")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), AnimRepeatMode.Restart),
            label = "wavePhase",
        ).value
    } else {
        0f
    }

    var localFraction by remember(trackId) { mutableFloatStateOf(fraction) }

    Box(
        modifier = modifier
            .height(52.dp)
            .pointerInput(trackId) {
                detectTapGestures { offset ->
                    val target = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onScrubStart(target)
                    onScrubFinish(target)
                }
            }
            .pointerInput(trackId) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        localFraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onScrubStart(localFraction)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        localFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onScrubUpdate(localFraction)
                    },
                    onDragEnd = { onScrubFinish(localFraction) },
                    onDragCancel = { onScrubFinish(localFraction) },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            val count = heights.size
            val barW = 3.2.dp.toPx()
            val step = (size.width - barW) / (count - 1).coerceAtLeast(1)
            val playedX = size.width * fraction.coerceIn(0f, 1f)

            heights.forEachIndexed { idx, base ->
                val x = idx * step
                val isPlayed = x <= playedX
                val motionFactor = if (isPlaying && isPlayed) {
                    0.82f + 0.18f * sin(phase + idx * 0.55f)
                } else {
                    1f
                }
                val h = (size.height * base * motionFactor).coerceAtLeast(6.dp.toPx())
                val y = (size.height - h) / 2f
                drawRoundRect(
                    color = if (isPlayed) activeColor else inactiveColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }
        }
    }
}

private fun currentLyricPair(lyrics: Lyrics?, positionMs: Long): Pair<String?, String?> {
    return when (lyrics) {
        is Lyrics.Synced -> {
            val lines = lyrics.lines
            if (lines.isEmpty()) return null to null
            val idx = lines.indexOfLast { it.startMs <= positionMs }.coerceAtLeast(0)
            lines[idx].text to lines.getOrNull(idx + 1)?.text
        }
        is Lyrics.Plain -> lyrics.lines.firstOrNull() to lyrics.lines.getOrNull(1)
        Lyrics.Instrumental -> "Instrumental ♪" to null
        null -> null to null
    }
}
