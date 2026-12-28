package com.aerouslabs.opentone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.LocalHapticsEnabled
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.RepeatMode
import com.aerouslabs.opentone.ui.viewmodel.QueueViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    onOpenNowPlaying: () -> Unit,
    onGoExplore: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QueueViewModel = hiltViewModel(),
) {
    val pb by viewModel.playbackState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val rowStepPx = with(LocalDensity.current) { 78.dp.toPx() }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var firstLoadStaggered by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (firstLoadStaggered) {
            kotlinx.coroutines.delay(500L)
            firstLoadStaggered = false
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.onBackground,
                    )
                },
                actions = {
                    IconButton(
                        onClick = viewModel::toggleShuffle,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (pb.shuffle) palette.primary else palette.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = viewModel::cycleRepeat,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = if (pb.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (pb.repeat == RepeatMode.OFF) palette.onSurfaceVariant else palette.primary,
                        )
                    }
                    if (pb.upcoming.isNotEmpty()) {
                        TextButton(
                            onClick = viewModel::clearUpcoming,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.ClearAll, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.background,
                ),
            )
        },
    ) { padding ->
        if (pb.queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                OpenToneEmptyState(
                    title = "Queue is empty",
                    subtitle = "Play any track or playlist to build your up-next queue.",
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    actionLabel = "Explore music",
                    onAction = onGoExplore,
                )
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DriftingAmbientBlobs(intensity = 0.55f)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            pb.current?.let { now ->
                item(key = "now_header") {
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                item(key = "now_item") {
                    OpenToneTrackRow(
                        track = now,
                        isCurrent = true,
                        isPlaying = pb.isPlaying,
                        onPlayClick = viewModel::togglePlayPause,
                        modifier = Modifier.clickable(onClick = onOpenNowPlaying),
                    )
                }
            }

            if (pb.upcoming.isNotEmpty()) {
                item(key = "upcoming_header") {
                    Text(
                        text = "Up Next (${pb.upcoming.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                itemsIndexed(pb.queue, key = { idx, t -> "q:${t.id.value}:$idx" }) { idx, track ->
                    if (idx > pb.index) {
                        val isDragging = draggingIndex == idx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .staggeredEntrance(index = (idx - pb.index - 1).coerceAtLeast(0), enabled = firstLoadStaggered)
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = dragDeltaY
                                        scaleX = 1.02f
                                        scaleY = 1.02f
                                    }
                                }
                                .bouncyPress(pressedScale = 0.985f) { viewModel.skipTo(idx) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDragging) palette.surfaceContainerHigh else palette.surface,
                            shadowElevation = if (isDragging) 8.dp else 2.dp,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isDragging) palette.primary else palette.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .pointerInput(idx, pb.index, pb.queue.size) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    draggingIndex = idx
                                                    dragDeltaY = 0f
                                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragDeltaY += dragAmount
                                                    val steps = (dragDeltaY / rowStepPx).roundToInt()
                                                    if (steps != 0) {
                                                        val targetIdx = (draggingIndex + steps)
                                                            .coerceIn(pb.index + 1, pb.queue.lastIndex)
                                                        if (targetIdx != draggingIndex) {
                                                            viewModel.moveItem(draggingIndex, targetIdx)
                                                            dragDeltaY -= (targetIdx - draggingIndex) * rowStepPx
                                                            draggingIndex = targetIdx
                                                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggingIndex = -1
                                                    dragDeltaY = 0f
                                                },
                                                onDragCancel = {
                                                    draggingIndex = -1
                                                    dragDeltaY = 0f
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder",
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                TrackArtwork(
                                    artwork = track.artwork,
                                    contentDescription = track.title,
                                    size = 46.dp,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = track.artistLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (idx > pb.index + 1) {
                                    IconButton(
                                        onClick = { viewModel.moveItem(idx, idx - 1) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < pb.queue.lastIndex) {
                                    IconButton(
                                        onClick = { viewModel.moveItem(idx, idx + 1) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.removeItem(idx) },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
