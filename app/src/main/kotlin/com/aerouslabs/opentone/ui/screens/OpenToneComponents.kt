package com.aerouslabs.opentone.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.size.Precision
import com.aerouslabs.opentone.core.designsystem.motion.LiveEqualizerBars
import com.aerouslabs.opentone.core.designsystem.motion.LocalHapticsEnabled
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneMotionTokens
import com.aerouslabs.opentone.core.designsystem.motion.opentonePress
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.designsystem.theme.Motion
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.Track

@Composable
fun TrackArtwork(
    artwork: Artwork,
    contentDescription: String?,
    size: Dp = 50.dp,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
) {
    val candidates = remember(artwork, size) {
        val list = buildList {
            artwork.url(480)?.let(::add)
            artwork.sizes.lastOrNull()?.url?.let(::add)
            artwork.sizes.firstOrNull()?.url?.let(::add)
        }.mapNotNull { raw ->
            when {
                raw.startsWith("https://") -> raw
                raw.startsWith("http://") -> "https://" + raw.removePrefix("http://")
                raw.startsWith("//") -> "https:$raw"
                else -> raw.takeIf { it.isNotBlank() }
            }
        }.distinct()
        list
    }
    var attempt by remember(candidates) { androidx.compose.runtime.mutableIntStateOf(0) }
    val url = candidates.getOrNull(attempt)
    var failed by remember(url) { mutableStateOf(false) }
    var loaded by remember(url) { mutableStateOf(false) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = remember(size, density) { with(density) { size.roundToPx().coerceIn(64, 512) } }
    val imageModel = remember(context, url, sizePx) {
        url?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(sizePx)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (imageModel != null && !failed) {
            AsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onState = { state ->
                    when (state) {
                        is AsyncImagePainter.State.Success -> {
                            loaded = true
                            failed = false
                        }
                        is AsyncImagePainter.State.Error -> {
                            if (attempt + 1 < candidates.size) {
                                attempt += 1
                                failed = false
                                loaded = false
                            } else {
                                failed = true
                            }
                        }
                        else -> Unit
                    }
                },
            )
        }
        if (url == null || failed || !loaded) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}

/**
 * Circular artist portrait with face-safe vertical crop (`BiasAlignment(0f, -0.35f)`)
 * and crisp navy/teal monogram initial fallback (no blank music-note tiles).
 */
@Composable
fun ArtistPortraitAvatar(
    name: String,
    imageUrl: String?,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = remember(size, density) { with(density) { size.roundToPx().coerceIn(72, 420) } }
    val normalized = remember(imageUrl) {
        imageUrl?.trim()?.let { raw ->
            when {
                raw.startsWith("https://") -> raw
                raw.startsWith("http://") -> "https://" + raw.removePrefix("http://")
                raw.startsWith("//") -> "https:$raw"
                else -> raw.takeIf { it.isNotBlank() }
            }
        }
    }
    var loaded by remember(normalized) { mutableStateOf(false) }
    var failed by remember(normalized) { mutableStateOf(false) }
    val model = remember(context, normalized, sizePx) {
        normalized?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(sizePx)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    val initials = remember(name) {
        name.trim()
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "♪" }
    }
    val palette = LocalOpenTonePalette.current
    val swatchIndex = remember(name) { (name.hashCode() and 0x7fffffff) % 3 }
    val fallbackGradient = when (swatchIndex) {
        0 -> Brush.linearGradient(listOf(palette.navyPanel, palette.primary))
        1 -> Brush.linearGradient(listOf(palette.secondary, palette.primaryContainer))
        else -> Brush.linearGradient(listOf(palette.surfaceContainerHigh, palette.navyPanel))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fallbackGradient),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null && !failed) {
            AsyncImage(
                model = model,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                modifier = Modifier.fillMaxSize(),
                onState = { st ->
                    when (st) {
                        is AsyncImagePainter.State.Success -> { loaded = true; failed = false }
                        is AsyncImagePainter.State.Error -> { failed = true }
                        else -> Unit
                    }
                },
            )
        }
        if (model == null || failed || !loaded) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

/**
 * User profile avatar (DP) with local app-storage image persistence, face-safe crop,
 * clean navy/teal initials fallback, and Private / Incognito Mode masking.
 */
@Composable
fun UserProfileAvatar(
    avatarPath: String?,
    profileName: String?,
    incognitoMode: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = remember(size, density) { with(density) { size.roundToPx().coerceIn(72, 512) } }
    val avatarFile = remember(avatarPath) {
        avatarPath?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.isFile }
    }
    var loaded by remember(avatarPath) { mutableStateOf(false) }
    var failed by remember(avatarPath) { mutableStateOf(false) }
    val model = remember(context, avatarFile, sizePx, incognitoMode) {
        if (incognitoMode || avatarFile == null) null else {
            ImageRequest.Builder(context)
                .data(avatarFile)
                .size(sizePx)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    val initials = remember(profileName) {
        profileName?.trim()
            ?.split(Regex("""\s+"""))
            ?.filter { it.isNotBlank() }
            ?.take(2)
            ?.mapNotNull { it.firstOrNull()?.uppercaseChar() }
            ?.joinToString("")
            .orEmpty()
    }
    val palette = LocalOpenTonePalette.current
    val bgBrush = if (incognitoMode) {
        Brush.linearGradient(listOf(palette.surfaceContainerHigh, palette.navyPanel))
    } else {
        Brush.linearGradient(listOf(palette.primary, palette.navyPanel))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgBrush)
            .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null && !failed) {
            AsyncImage(
                model = model,
                contentDescription = profileName ?: "Profile photo",
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                modifier = Modifier.fillMaxSize(),
                onState = { st ->
                    when (st) {
                        is AsyncImagePainter.State.Success -> { loaded = true; failed = false }
                        is AsyncImagePainter.State.Error -> { failed = true }
                        else -> Unit
                    }
                },
            )
        }
        if (incognitoMode) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = "Private session",
                tint = Color.White,
                modifier = Modifier.size(size * 0.46f),
            )
        } else if (model == null || failed || !loaded) {
            if (initials.isNotEmpty()) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Profile",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.50f),
                )
            }
        }
    }
}

enum class TrackDownloadState { NONE, DOWNLOADING, DOWNLOADED }

@Composable
fun OpenToneTrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    downloadState: TrackDownloadState = TrackDownloadState.NONE,
    onAddToQueue: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
) {
    val palette = LocalOpenTonePalette.current
    val activePlaying = isCurrent && isPlaying
    val activeTint = if (palette.isDark) palette.primary else palette.secondary
    val containerColor by animateColorAsState(
        targetValue = if (isCurrent) {
            palette.primaryContainer.copy(alpha = if (palette.isDark) 0.45f else 0.7f)
        } else {
            palette.surface
        },
        label = "rowContainer",
    )
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .bouncyPress(pressedScale = 0.97f, onClick = onPlayClick),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        tonalElevation = if (palette.isDark) 1.dp else 0.dp,
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrent) palette.primary.copy(alpha = 0.45f) else palette.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                size = 50.dp,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isCurrent) activeTint else palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (downloadState == TrackDownloadState.DOWNLOADED) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "Available offline",
                            tint = activeTint,
                            modifier = Modifier.size(14.dp),
                        )
                    } else if (downloadState == TrackDownloadState.DOWNLOADING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = activeTint,
                        )
                    }
                    Text(
                        text = track.artistLine.ifBlank { track.album?.title ?: "Unknown artist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = palette.primary.copy(alpha = 0.16f),
                    modifier = Modifier.padding(end = 6.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LiveEqualizerBars(
                            isPlaying = activePlaying,
                            color = activeTint,
                        )
                    }
                }
            }
            track.durationMs?.takeIf { it > 0L }?.let { ms ->
                Text(
                    text = formatDurationMs(ms),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
            if (onAddToQueue != null || onPlayNext != null || onToggleLike != null || onToggleDownload != null) {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = palette.onSurfaceVariant,
                    )
                }
                val menuActions = buildList {
                    onPlayNext?.let { action ->
                        add(GlassMenuAction("Play next", Icons.Rounded.PlayArrow, onClick = action))
                    }
                    onAddToQueue?.let { action ->
                        add(GlassMenuAction("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic, onClick = action))
                    }
                    onToggleLike?.let { action ->
                        add(
                            GlassMenuAction(
                                label = if (isLiked) "Remove from liked" else "Like song",
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                onClick = action,
                            ),
                        )
                    }
                    onToggleDownload?.let { action ->
                        add(
                            GlassMenuAction(
                                label = when (downloadState) {
                                    TrackDownloadState.DOWNLOADED -> "Remove offline copy"
                                    TrackDownloadState.DOWNLOADING -> "Cancel download"
                                    TrackDownloadState.NONE -> "Download offline"
                                },
                                icon = if (downloadState == TrackDownloadState.DOWNLOADED) {
                                    Icons.Rounded.DownloadDone
                                } else {
                                    Icons.Rounded.Download
                                },
                                onClick = action,
                            ),
                        )
                    }
                }
                GlassMenuSheet(
                    visible = menuOpen,
                    onDismiss = { menuOpen = false },
                    title = track.title,
                    subtitle = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
                    actions = menuActions,
                )
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

/**
 * Tactile press animation (`0.96f` scale + soft ripple + spring bounce back + optional light haptic
 * respecting [LocalHapticsEnabled]) backed by [OpenToneMotionTokens].
 */
fun Modifier.bouncyPress(
    pressedScale: Float = OpenToneMotionTokens.PressScale,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
): Modifier = opentonePress(
    pressedScale = pressedScale,
    enabled = enabled,
    haptic = true,
    onClick = onClick,
)

enum class MorphButtonStage { IDLE, LOADING, DONE }

/**
 * Tactile pill button with video_3-style in-button state morphing:
 * idle (deep navy) -> loading (spinner) -> done (teal checkmark).
 */
@Composable
fun MorphingActionButton(
    stage: MorphButtonStage,
    idleLabel: String,
    loadingLabel: String,
    doneLabel: String,
    idleIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val bgColor by animateColorAsState(
        targetValue = when (stage) {
            MorphButtonStage.DONE -> palette.primary
            MorphButtonStage.LOADING -> palette.navyPanel
            MorphButtonStage.IDLE -> palette.primary
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "morphBtnBg",
    )
    val contentTint = if (stage == MorphButtonStage.LOADING) palette.onNavyPanel else palette.onPrimary

    Surface(
        shape = CircleShape,
        color = bgColor,
        shadowElevation = if (palette.isDark) 0.dp else 3.dp,
        modifier = modifier
            .height(40.dp)
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            .bouncyPress(pressedScale = 0.92f, onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "morphBtnContent",
            ) { s ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    when (s) {
                        MorphButtonStage.IDLE -> {
                            Icon(idleIcon, contentDescription = null, tint = contentTint, modifier = Modifier.size(16.dp))
                            Text(
                                text = idleLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = contentTint,
                                maxLines = 1,
                            )
                        }
                        MorphButtonStage.LOADING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = contentTint,
                            )
                            Text(
                                text = loadingLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = contentTint,
                                maxLines = 1,
                            )
                        }
                        MorphButtonStage.DONE -> {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = contentTint, modifier = Modifier.size(16.dp))
                            Text(
                                text = doneLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = contentTint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

data class GlassMenuAction(
    val label: String,
    val icon: ImageVector? = null,
    val subtitle: String? = null,
    val tint: Color? = null,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassMenuSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    actions: List<GlassMenuAction>,
    title: String? = null,
    subtitle: String? = null,
    headerContent: (@Composable () -> Unit)? = null,
) {
    if (!visible) return
    val palette = LocalOpenTonePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = palette.surfaceContainerLow
    val itemBg = palette.surface
    val itemBorder = palette.outlineVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.onSurfaceVariant.copy(alpha = 0.28f)),
            )

            if (headerContent != null) {
                headerContent()
            } else if (!title.isNullOrBlank()) {
                Column(
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            actions.forEachIndexed { idx, action ->
                val accent = action.tint ?: palette.onSurface
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = itemBg,
                    border = BorderStroke(1.dp, itemBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = idx)
                        .bouncyPress(pressedScale = 0.97f) {
                            onDismiss()
                            action.onClick()
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (action.icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.11f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!action.subtitle.isNullOrBlank()) {
                                Text(
                                    text = action.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val dialogBg = palette.surfaceContainerLow
    val border = palette.outlineVariant

    val reduceMotion = com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val enterScale = remember { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0.92f) }
        val enterAlpha = remember { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0f) }
        androidx.compose.runtime.LaunchedEffect(reduceMotion) {
            if (reduceMotion) {
                enterAlpha.snapTo(1f)
                enterScale.snapTo(1f)
            } else {
                enterAlpha.animateTo(1f, androidx.compose.animation.core.tween(180))
            }
        }
        androidx.compose.runtime.LaunchedEffect(reduceMotion) {
            if (!reduceMotion) {
                enterScale.animateTo(1f, OpenToneMotionTokens.bounceSpring())
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                    alpha = enterAlpha.value
                },
            shape = RoundedCornerShape(26.dp),
            color = dialogBg,
            border = BorderStroke(1.dp, border),
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.onSurface,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }

                content()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissButton != null) {
                        dismissButton()
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    confirmButton()
                }
            }
        }
    }
}

/**
 * Wraps [OpenToneTrackRow] with non-destructive horizontal swipe actions:
 * - Swipe Start -> End: Add to Queue
 * - Swipe End -> Start: Toggle Like
 * Always snaps back immediately while providing visual feedback so items remain in the list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    downloadState: TrackDownloadState = TrackDownloadState.NONE,
    onAddToQueue: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
    onSwipeQueue: (() -> Unit)? = null,
    onSwipeLike: (() -> Unit)? = null,
) {
    val palette = LocalOpenTonePalette.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val enableStartToEnd = onSwipeQueue != null
    val enableEndToStart = onSwipeLike != null

    if (!enableStartToEnd && !enableEndToStart) {
        OpenToneTrackRow(
            track = track,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            onPlayClick = onPlayClick,
            modifier = modifier,
            isLiked = isLiked,
            downloadState = downloadState,
            onAddToQueue = onAddToQueue,
            onPlayNext = onPlayNext,
            onToggleLike = onToggleLike,
            onToggleDownload = onToggleDownload,
        )
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> if (onSwipeQueue != null) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeQueue()
                }
                SwipeToDismissBoxValue.EndToStart -> if (onSwipeLike != null) {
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
        enableDismissFromStartToEnd = enableStartToEnd,
        enableDismissFromEndToStart = enableEndToStart,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bg = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> palette.primaryContainer
                SwipeToDismissBoxValue.EndToStart -> palette.secondaryContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bg,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = align,
                ) {
                    when (dir) {
                        SwipeToDismissBoxValue.StartToEnd -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Queue",
                                tint = palette.onPrimaryContainer,
                            )
                            Text(
                                text = "Queue",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.onPrimaryContainer,
                            )
                        }
                        SwipeToDismissBoxValue.EndToStart -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isLiked) "Unlike" else "Like",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.onSecondaryContainer,
                            )
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                                contentDescription = "Like",
                                tint = palette.onSecondaryContainer,
                            )
                        }
                        SwipeToDismissBoxValue.Settled -> Unit
                    }
                }
            }
        },
    ) {
        OpenToneTrackRow(
            track = track,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            onPlayClick = onPlayClick,
            isLiked = isLiked,
            downloadState = downloadState,
            onAddToQueue = onAddToQueue,
            onPlayNext = onPlayNext,
            onToggleLike = onToggleLike,
            onToggleDownload = onToggleDownload,
        )
    }
}
