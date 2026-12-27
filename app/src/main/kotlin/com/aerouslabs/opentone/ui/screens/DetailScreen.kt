package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneShimmerBox
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.DetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    kind: DetailKind,
    rawId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val headerParallax = remember(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0) -(listState.firstVisibleItemScrollOffset * 0.25f) else -90f
    }

    LaunchedEffect(kind, rawId) {
        viewModel.load(kind, rawId)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.onBackground)
                    }
                },
                title = {
                    Text(
                        text = state.title.ifBlank { "Details" },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (state.tracks.isNotEmpty() || state.title.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, viewModel.shareText())
                                context.startActivity(Intent.createChooser(shareIntent, "Share ${state.title}"))
                            },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = palette.onBackground)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.background,
                ),
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.tracks.isNotEmpty(),
            onRefresh = { viewModel.load(kind, rawId) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.isLoading && state.tracks.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            OpenToneShimmerBox(modifier = Modifier.size(96.dp), shape = RoundedCornerShape(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                OpenToneShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(24.dp), shape = CircleShape)
                                OpenToneShimmerBox(modifier = Modifier.fillMaxWidth(0.5f).height(16.dp), shape = CircleShape)
                            }
                        }
                        repeat(5) {
                            OpenToneShimmerBox(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(20.dp))
                        }
                    }
                }
                state.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OpenToneEmptyState(
                            title = "Could not load details",
                            subtitle = state.errorMessage.orEmpty(),
                            actionLabel = "Retry",
                            onAction = { viewModel.load(kind, rawId) },
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { translationY = headerParallax },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TrackArtwork(
                                        artwork = state.artwork,
                                        contentDescription = state.title,
                                        size = 96.dp,
                                        shape = RoundedCornerShape(20.dp),
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = palette.onBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        state.subtitle?.let { sub ->
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        if (state.tracks.isNotEmpty()) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Button(
                                                    onClick = { viewModel.playAll(0) },
                                                    shape = CircleShape,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.primary,
                                                        contentColor = palette.onPrimary,
                                                    ),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .bouncyPress(),
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Play all")
                                                }
                                                if (state.downloadableCount > 0) {
                                                    val dlStage = when {
                                                        state.isDownloadingAny -> MorphButtonStage.LOADING
                                                        state.isFullyDownloaded -> MorphButtonStage.DONE
                                                        else -> MorphButtonStage.IDLE
                                                    }
                                                    MorphingActionButton(
                                                        stage = dlStage,
                                                        idleLabel = if (state.keptCount > 0) "Download (${state.keptCount}/${state.downloadableCount})" else "Download",
                                                        loadingLabel = "${(state.downloadProgress * 100).toInt()}%",
                                                        doneLabel = "Offline",
                                                        idleIcon = Icons.Rounded.Download,
                                                        onClick = viewModel::toggleDownloadPlaylist,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (state.isDownloadingAny) {
                                    LinearProgressIndicator(
                                        progress = { state.downloadProgress },
                                        color = palette.primary,
                                        trackColor = palette.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                    )
                                }
                            }
                        }

                        itemsIndexed(state.tracks, key = { idx, t -> "det:$idx:${t.id.value}" }) { idx, track ->
                            val dlState = when (track.id.value) {
                                in state.downloadedIds -> TrackDownloadState.DOWNLOADED
                                in state.downloadingIds -> TrackDownloadState.DOWNLOADING
                                else -> TrackDownloadState.NONE
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OpenToneTrackRow(
                                    track = track,
                                    isCurrent = state.playingTrackId == track.id.value,
                                    isPlaying = state.isPlaying,
                                    downloadState = dlState,
                                    onPlayClick = { viewModel.playAll(idx) },
                                    onPlayNext = { viewModel.playNext(track) },
                                    onAddToQueue = { viewModel.addToQueue(track) },
                                    onToggleDownload = if (track.id.source != "local") {
                                        { viewModel.toggleTrackDownload(track) }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                if (kind == DetailKind.LOCAL_PLAYLIST) {
                                    IconButton(
                                        onClick = { viewModel.removeFromLocalPlaylist(idx) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove from playlist",
                                            tint = palette.onSurfaceVariant,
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
}
