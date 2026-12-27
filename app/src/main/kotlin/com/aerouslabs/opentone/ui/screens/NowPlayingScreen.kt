package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Restored Concept Now Playing screen (1000010670.jpg + 1000010672.jpg + 1000010673.png):
 * - Clean top bar: < | Current Track + timestamps | Heart
 * - Full-screen cover-art color wash + animated flowing silk/ribbon waves behind artwork
 * - Large circular artwork framed by an interactive scalloped wave progress halo (zero overlapping dark rings)
 * - Horizontal left/right swipe on the disc skips previous/next without conflicting with outer ring seek
 * - Centered Title + Artist below artwork, Transport row, Secondary utility row, and Expandable Lyrics card
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val track = state.playback.current

    var overflowOpen by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    val dynColors = rememberDynamicArtworkColors(
        artworkUrl = track?.artwork?.url(300),
        enabled = state.dynamicArtTheme,
        fallbackPrimary = Color(0xFF0CA396),
        fallbackSecondary = Color(0xFF0B1A2E),
        isDark = palette.isDark,
    )

    val baseBg = when {
        palette.isBlackGlass -> Color(0xFF030407)
        palette.isDark -> Color(0xFF090C12)
        else -> Color(0xFFF6F8FA)
    }
    val onBgColor = if (palette.isDark) Color(0xFFF7FAFC) else Color(0xFF0B1A2E)
    val mutedColor = if (palette.isDark) Color(0xFFD0DAE5).copy(alpha = 0.72f) else Color(0xFF566370)
    val surfaceCard = when {
        palette.isDark -> Color(0xFF10131A).copy(alpha = 0.76f)
        else -> Color.White.copy(alpha = 0.90f)
    }
    val cardBorder = BorderStroke(
        width = 1.dp,
        color = if (state.dynamicArtTheme && track != null) {
            dynColors.primary.copy(alpha = if (palette.isDark) 0.42f else 0.24f)
        } else if (palette.isDark) {
            Color.White.copy(alpha = 0.12f)
        } else {
            Color(0xFF0B1A2E).copy(alpha = 0.09f)
        },
    )

    val washTop = if (state.dynamicArtTheme && track != null) {
        dynColors.primary.copy(alpha = if (palette.isDark) 0.42f else 0.18f)
    } else {
        baseBg
    }
    val washMid = if (state.dynamicArtTheme && track != null) {
        dynColors.secondary.copy(alpha = if (palette.isDark) 0.28f else 0.11f)
    } else {
        baseBg
    }

    val silkPhase = if (state.playback.isPlaying && !reduceMotion) {
        val inf = rememberInfiniteTransition(label = "silkWaves")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7_500, easing = LinearEasing),
                repeatMode = AnimRepeatMode.Restart,
            ),
            label = "silkPhase",
        ).value
    } else {
        0.8f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg),
    ) {
        // Rich Full-Screen Cover-Art Color Wash + Flowing Silk Wave Layers (matching 1000010673.png)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to washTop,
                    0.46f to washMid,
                    0.85f to baseBg,
                    1.0f to baseBg,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        dynColors.primary.copy(alpha = if (palette.isDark) 0.34f else 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.38f),
                    radius = size.width * 0.92f,
                ),
            )

            // 4 luminous weaving silk ribbon waves flanking both sides of the scalloped disc
            val w = size.width
            val stageY = size.height * 0.42f
            val silkColors = listOf(
                dynColors.primary.copy(alpha = if (palette.isDark) 0.34f else 0.19f),
                dynColors.secondary.copy(alpha = if (palette.isDark) 0.26f else 0.15f),
                dynColors.primary.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                dynColors.secondary.copy(alpha = if (palette.isDark) 0.16f else 0.09f),
            )
            val offsetsY = listOf(-56.dp.toPx(), -14.dp.toPx(), 28.dp.toPx(), 68.dp.toPx())
            val widths = listOf(46.dp.toPx(), 32.dp.toPx(), 52.dp.toPx(), 24.dp.toPx())

            for (i in 0..3) {
                val base = stageY + offsetsY[i]
                val amp = (24f + i * 8f).dp.toPx()
                val p = silkPhase + i * 1.15f
                val ribbon = Path().apply {
                    moveTo(-w * 0.15f, base + sin(p) * amp)
                    cubicTo(
                        w * 0.22f, base - cos(p * 0.9f) * amp * 1.25f,
                        w * 0.56f, base + sin(p + 1.4f) * amp * 1.35f,
                        w * 1.15f, base - sin(p + 0.7f) * amp,
                    )
                }
                drawPath(
                    path = ribbon,
                    color = silkColors[i],
                    style = Stroke(width = widths[i], cap = StrokeCap.Round),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Row: < Back left + Menu right (matching 1000010676_2.jpg)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .bouncyPress(pressedScale = 0.94f, onClick = onBack)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = onBgColor,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = onBgColor,
                    )
                }

                IconButton(
                    onClick = { overflowOpen = true },
                    enabled = track != null,
                    modifier = Modifier
                        .size(42.dp)
                        .bouncyPress(pressedScale = 0.90f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Player menu",
                        tint = onBgColor,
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(80.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }
                        Text(
                            text = "Nothing playing",
                            style = MaterialTheme.typography.titleLarge,
                            color = onBgColor,
                        )
                        Text(
                            text = "Pick a song from Home or your Library to start listening.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mutedColor,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onBack,
                            shape = CircleShape,
                            modifier = Modifier.bouncyPress(),
                        ) {
                            Text("Back to Home")
                        }
                    }
                }
                return@Column
            }

            val durationMs = state.playback.durationMs.coerceAtLeast(1L)
            val liveFraction = (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            var isScrubbing by remember(track.id.value) { mutableStateOf(false) }
            var dragFraction by remember(track.id.value) { mutableFloatStateOf(liveFraction) }
            val displayedFraction = if (isScrubbing) dragFraction else liveFraction
            val smoothFraction by animateFloatAsState(
                targetValue = displayedFraction,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "scallopProgress",
            )
            val displayedPositionMs = if (isScrubbing) (dragFraction * durationMs).toLong() else state.positionMs

            val pulsePhase = if (state.playback.isPlaying && !reduceMotion) {
                val inf = rememberInfiniteTransition(label = "twsPulse")
                inf.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                        repeatMode = AnimRepeatMode.Reverse,
                    ),
                    label = "pulseVal",
                ).value
            } else {
                0f
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Left-aligned Artist + bold Track Title + right-aligned Favorite Heart (1000010676_2.jpg)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = mutedColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        AnimatedContent(
                            targetState = track.id.value to track.title.ifBlank { "Untitled track" },
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "npHeaderTitle",
                        ) { (_, title) ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = onBgColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val heartScale by animateFloatAsState(
                        targetValue = if (state.isLiked) 1.18f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                        label = "heartScale",
                    )
                    val heartColor by animateColorAsState(
                        targetValue = if (state.isLiked) Color(0xFFFF4F6D) else onBgColor,
                        label = "heartColor",
                    )
                    IconButton(
                        onClick = viewModel::toggleLike,
                        modifier = Modifier
                            .size(42.dp)
                            .bouncyPress(pressedScale = 0.85f),
                    ) {
                        Icon(
                            imageVector = if (state.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = heartColor,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = heartScale
                                    scaleY = heartScale
                                },
                        )
                    }
                }

                // Optional TWS Bluetooth headphone indicator
                AnimatedVisibility(
                    visible = state.playback.isBluetoothOutput,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                ) {
                    Surface(
                        shape = CircleShape,
                        color = surfaceCard,
                        border = BorderStroke(1.dp, dynColors.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "Bluetooth headphones",
                                tint = dynColors.primary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer {
                                        val s = 1f + pulsePhase * 0.12f
                                        scaleX = s
                                        scaleY = s
                                    },
                            )
                            Text(
                                text = state.playback.outputDevice ?: "TWS Headphone Mode",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = onBgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Large Scalloped Artwork + Interactive Wave Halo (1000010670.jpg / 1000010673.png)
                // Zero double-border clipping or overlapping dark rings; outer ring scrubs position, inner circle swipes prev/next.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val density = LocalDensity.current
                    val outerRingTouchMinPx = with(density) { 104.dp.toPx() }
                    val artworkSize = 216.dp
                    val stageSize = 294.dp

                    val artScale by animateFloatAsState(
                        targetValue = if (state.playback.isPlaying) 1f else 0.96f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
                        label = "artScale",
                    )
                    val swipeOffsetX = remember(track.id.value) { Animatable(0f) }
                    val swipeScope = rememberCoroutineScope()
                    val dragScale = 1f - (abs(swipeOffsetX.value) / 240f).coerceIn(0f, 1f) * 0.04f

                    Box(
                        modifier = Modifier
                            .size(stageSize)
                            .pointerInput(track.id.value, durationMs) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = down.position.x - cx
                                    val dy = down.position.y - cy
                                    if (hypot(dx, dy) >= outerRingTouchMinPx) {
                                        down.consume()
                                        fun angleFrac(x: Float, y: Float): Float {
                                            var deg = Math.toDegrees(atan2((y - cy).toDouble(), (x - cx).toDouble())).toFloat() + 90f
                                            if (deg < 0f) deg += 360f
                                            return (deg / 360f).coerceIn(0f, 1f)
                                        }
                                        isScrubbing = true
                                        dragFraction = angleFrac(down.position.x, down.position.y)
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                viewModel.seekTo((dragFraction * durationMs).toLong())
                                                isScrubbing = false
                                                break
                                            }
                                            change.consume()
                                            dragFraction = angleFrac(change.position.x, change.position.y)
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val activeStroke = if (palette.isDark) Color.White else onBgColor
                        val glowStroke = dynColors.primary
                        val inactiveStroke = onBgColor.copy(alpha = if (palette.isDark) 0.24f else 0.16f)
                        val innerRimStroke = onBgColor.copy(alpha = if (palette.isDark) 0.16f else 0.10f)

                        // Layered Scalloped Wave Ring + Inner Hairline + Glow Progress + Scrub Thumb
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = artScale * dragScale
                                    scaleY = artScale * dragScale
                                    translationX = swipeOffsetX.value * 0.25f
                                },
                        ) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val baseR = 127.dp.toPx()
                            val amp = 7.5.dp.toPx()
                            val lobes = 8
                            val totalSteps = 240

                            fun scallopPoint(fraction: Float): Offset {
                                val theta = (fraction * 2f * PI - PI / 2f).toFloat()
                                val r = baseR + sin(theta * lobes) * amp
                                return Offset(cx + r * cos(theta), cy + r * sin(theta))
                            }

                            // Clean inner circular halo rim with spacious margin around 216dp artwork
                            drawCircle(
                                color = innerRimStroke,
                                radius = 117.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx()),
                            )

                            // Full 8-lobe scalloped outer wave ring
                            val fullPath = Path()
                            for (i in 0..totalSteps) {
                                val p = scallopPoint(i.toFloat() / totalSteps)
                                if (i == 0) fullPath.moveTo(p.x, p.y) else fullPath.lineTo(p.x, p.y)
                            }
                            fullPath.close()
                            drawPath(
                                path = fullPath,
                                color = inactiveStroke,
                                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                            )

                            // Active progress arc following the exact scalloped wave contour
                            val prog = smoothFraction.coerceIn(0f, 1f)
                            val progSteps = (prog * totalSteps).toInt().coerceAtLeast(1)
                            if (prog > 0.002f) {
                                val progPath = Path()
                                for (i in 0..progSteps) {
                                    val p = scallopPoint(i.toFloat() / totalSteps)
                                    if (i == 0) progPath.moveTo(p.x, p.y) else progPath.lineTo(p.x, p.y)
                                }
                                drawPath(
                                    path = progPath,
                                    color = glowStroke.copy(alpha = if (palette.isDark) 0.45f else 0.28f),
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                                )
                                drawPath(
                                    path = progPath,
                                    color = activeStroke,
                                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }

                            // Crisp circular scrub knob sitting directly on the scalloped wave ring
                            val thumb = scallopPoint(prog)
                            drawCircle(
                                color = glowStroke.copy(alpha = 0.42f),
                                radius = if (isScrubbing) 11.dp.toPx() else 8.5.dp.toPx(),
                                center = thumb,
                            )
                            drawCircle(
                                color = activeStroke,
                                radius = if (isScrubbing) 7.5.dp.toPx() else 5.8.dp.toPx(),
                                center = thumb,
                            )
                        }

                        // Large Central Circular Artwork (keyed by track id so never stale; horizontal swipe skips tracks)
                        val artworkUrl = remember(track.id.value, track.artwork) { track.artwork.url(1080) }
                        Surface(
                            modifier = Modifier
                                .size(artworkSize)
                                .graphicsLayer {
                                    translationX = swipeOffsetX.value * 0.85f
                                    rotationZ = swipeOffsetX.value * 0.028f
                                    scaleX = artScale * dragScale
                                    scaleY = artScale * dragScale
                                }
                                .shadow(
                                    elevation = if (palette.isDark) 18.dp else 20.dp,
                                    shape = CircleShape,
                                    ambientColor = dynColors.primary,
                                    spotColor = dynColors.primary,
                                    clip = false,
                                )
                                .pointerInput(track.id.value) {
                                    val skipThreshold = 110f
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val delta = swipeOffsetX.value
                                            when {
                                                delta <= -skipThreshold -> {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    viewModel.next()
                                                }
                                                delta >= skipThreshold -> {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    viewModel.previous()
                                                }
                                            }
                                            swipeScope.launch {
                                                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                                            }
                                        },
                                        onDragCancel = {
                                            swipeScope.launch {
                                                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            swipeScope.launch {
                                                swipeOffsetX.snapTo((swipeOffsetX.value + dragAmount).coerceIn(-210f, 210f))
                                            }
                                        },
                                    )
                                },
                            shape = CircleShape,
                            color = if (palette.isDark) Color(0xFF0E141E) else Color(0xFFE7ECF2),
                        ) {
                            if (state.visualizerMode == 1) {
                                GlAudioVisualizer(
                                    isPlaying = state.playback.isPlaying && !reduceMotion,
                                    primaryColor = dynColors.primary,
                                    secondaryColor = dynColors.secondary,
                                    backgroundColor = Color(0xFF0B1A2E),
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
                                        Icon(Icons.Rounded.MusicNote, null, tint = mutedColor, modifier = Modifier.size(56.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Clean disc area below scalloped halo: subtle elapsed | duration timestamp ONLY (no duplicate title/artist)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                ) {
                    Text(
                        text = formatDurationMs(displayedPositionMs),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isScrubbing) dynColors.primary else onBgColor,
                    )
                    Text(
                        text = "|",
                        style = MaterialTheme.typography.labelLarge,
                        color = mutedColor.copy(alpha = 0.50f),
                    )
                    Text(
                        text = formatDurationMs(state.playback.durationMs),
                        style = MaterialTheme.typography.labelLarge,
                        color = mutedColor,
                    )
                }

                state.playback.error?.let { err ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Transport Row: Repeat, |<, Large Ringed Play/Pause, >|, Shuffle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = viewModel::cycleRepeat,
                        modifier = Modifier.bouncyPress(),
                    ) {
                        Icon(
                            imageVector = if (state.playback.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat mode",
                            tint = if (state.playback.repeat == RepeatMode.OFF) onBgColor.copy(alpha = 0.72f) else dynColors.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Surface(
                        onClick = viewModel::previous,
                        shape = CircleShape,
                        color = surfaceCard,
                        border = cardBorder,
                        modifier = Modifier
                            .size(46.dp)
                            .bouncyPress(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = onBgColor,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }

                    val playSurfaceColor = if (palette.isDark) Color(0xFF0A0D14) else Color(0xFF0B1A2E)
                    val playBorderColor = if (palette.isDark) dynColors.primary.copy(alpha = 0.78f) else dynColors.primary.copy(alpha = 0.40f)
                    Surface(
                        onClick = viewModel::togglePlayPause,
                        modifier = Modifier
                            .size(66.dp)
                            .bouncyPress(pressedScale = 0.90f),
                        shape = CircleShape,
                        color = playSurfaceColor,
                        border = BorderStroke(1.8.dp, playBorderColor),
                        shadowElevation = if (palette.isDark) 6.dp else 10.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.playback.status == PlaybackStatus.LOADING || state.playback.status == PlaybackStatus.BUFFERING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.playback.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = viewModel::next,
                        shape = CircleShape,
                        color = surfaceCard,
                        border = cardBorder,
                        modifier = Modifier
                            .size(46.dp)
                            .bouncyPress(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = onBgColor,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = viewModel::toggleShuffle,
                        modifier = Modifier.bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.playback.shuffle) dynColors.primary else onBgColor.copy(alpha = 0.72f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Secondary Action Icons Row: Keep Offline, Sleep Timer, Equalizer, Queue, More
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (track.id.source != "local") {
                        IconButton(
                            onClick = viewModel::toggleKeepOffline,
                            modifier = Modifier
                                .size(38.dp)
                                .bouncyPress(),
                        ) {
                            when {
                                state.isDownloading -> CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = dynColors.primary,
                                )
                                state.isKept -> Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = "Keep offline (saved)",
                                    tint = dynColors.primary,
                                    modifier = Modifier.size(21.dp),
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Keep offline",
                                    tint = mutedColor,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }

                    val timerActive = state.sleepRemainingMs != null || state.sleepAfterTrack
                    Surface(
                        onClick = { showSleepTimerSheet = true },
                        shape = CircleShape,
                        color = if (timerActive) dynColors.primary.copy(alpha = 0.22f) else Color.Transparent,
                        modifier = Modifier.bouncyPress(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (timerActive) 10.dp else 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Sleep Timer",
                                tint = if (timerActive) dynColors.primary else mutedColor,
                                modifier = Modifier.size(19.dp),
                            )
                            if (state.sleepAfterTrack) {
                                Text("End", style = MaterialTheme.typography.labelSmall, color = dynColors.primary)
                            } else {
                                state.sleepRemainingMs?.let { remMs ->
                                    Text(
                                        text = formatDurationMs(remMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = dynColors.primary,
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier
                            .size(38.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Equalizer",
                            tint = mutedColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    IconButton(
                        onClick = onOpenQueue,
                        modifier = Modifier
                            .size(38.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Queue",
                            tint = mutedColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    IconButton(
                        onClick = { overflowOpen = true },
                        modifier = Modifier
                            .size(38.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            tint = mutedColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Interactive Lyrics Card at bottom (live real-time synced preview; tap or swipe up opens full Lyrics sheet)
                val activeLine = remember(state.lyrics, state.positionMs) {
                    currentLyricPair(state.lyrics, state.positionMs)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -18f) viewModel.openLyrics()
                            }
                        }
                        .bouncyPress(pressedScale = 0.98f) { viewModel.openLyrics() },
                    shape = RoundedCornerShape(20.dp),
                    color = if (palette.isDark) {
                        dynColors.primary.copy(alpha = 0.12f)
                    } else {
                        surfaceCard
                    },
                    border = cardBorder,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = onBgColor,
                            )
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Expand Lyrics",
                                tint = mutedColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        AnimatedContent(
                            targetState = activeLine,
                            transitionSpec = {
                                (fadeIn(tween(240)) + slideInVertically { it / 3 }) togetherWith
                                    (fadeOut(tween(170)) + slideOutVertically { -it / 3 })
                            },
                            label = "liveLyricLine",
                        ) { (currentText, nextText) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = currentText ?: if (state.lyricsLoading) "Loading synced lyrics…" else state.whyThisSong,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = onBgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (nextText != null) {
                                    Text(
                                        text = nextText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mutedColor,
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
                    label = "Share",
                    icon = Icons.Rounded.Share,
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artistLine} (via OpenTone)")
                        context.startActivity(Intent.createChooser(share, "Share track"))
                    },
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

    // Full Live Synced Lyrics & Why This Song Sheet
    if (state.showLyricsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeLyrics,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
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
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f),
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
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = state.whyThisSong,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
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
                            CircularProgressIndicator()
                        }
                    }
                    state.lyrics == null -> {
                        Text(
                            text = "No lyrics found for this track.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    targetValue = if (isCurrent) 1.04f else 0.96f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                                    label = "lyrScale_$idx",
                                )
                                val lineColor by animateColorAsState(
                                    targetValue = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    },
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
                                    color = MaterialTheme.colorScheme.onSurface,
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
            containerColor = MaterialTheme.colorScheme.surface,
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
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                val remMs = state.sleepRemainingMs
                Text(
                    text = when {
                        state.sleepAfterTrack -> "Playback will stop after the current track."
                        remMs != null -> "Remaining: ${formatDurationMs(remMs)}"
                        else -> "Automatically pause playback after a duration."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .bouncyPress(),
                        ) {
                            Text(
                                text = "${mins}m",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        viewModel.startSleepAfterTrack()
                        showSleepTimerSheet = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyPress(),
                ) {
                    Text(
                        text = "Stop at end of current track",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                if (state.sleepRemainingMs != null || state.sleepAfterTrack) {
                    TextButton(
                        onClick = {
                            viewModel.cancelSleepTimer()
                            showSleepTimerSheet = false
                        },
                        modifier = Modifier.align(Alignment.End),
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
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(44.dp)
                        .bouncyPress {
                            if (newPlaylistName.isNotBlank()) {
                                viewModel.createPlaylistAndAdd(newPlaylistName)
                                newPlaylistName = ""
                                showAddToPlaylist = false
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = Color.White)
                    }
                }
            }
            if (state.playlists.isEmpty()) {
                Text(
                    text = "Create your first playlist above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(state.playlists, key = { _, p -> p.id }) { _, pl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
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
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${pl.count}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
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
