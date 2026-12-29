package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.graphics.graphicsLayer
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.LiveEqualizerBars
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneShimmerBox
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Album
import com.aerouslabs.opentone.core.model.Artist
import com.aerouslabs.opentone.core.model.Link
import com.aerouslabs.opentone.core.model.MediaEntity
import com.aerouslabs.opentone.core.model.Playlist
import com.aerouslabs.opentone.core.model.Podcast
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.ExploreViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenDetail: (DetailKind, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var activeMenuTrack by remember { mutableStateOf<Track?>(null) }
    var firstLoadStaggered by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (firstLoadStaggered) {
            kotlinx.coroutines.delay(500L)
            firstLoadStaggered = false
        }
    }
    val listState = rememberLazyListState()
    val headerParallax = remember(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0) -(listState.firstVisibleItemScrollOffset * 0.2f) else -70f
    }

    val quickQueries = remember(uiState.favoriteArtists, uiState.favoriteGenres) {
        (uiState.favoriteArtists.take(4) + uiState.favoriteGenres.take(4) + listOf(
            "Top Hits",
            "Lo-Fi Chill",
            "Arijit Singh",
            "Atif Aslam",
            "Synthwave",
        )).distinct().take(10)
    }

    fun shareTrack(track: Track) {
        val share = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Listen to ${track.title} by ${track.artistLine} on OpenTone")
        context.startActivity(Intent.createChooser(share, "Share track"))
    }

    PullToRefreshBox(
        isRefreshing = uiState.isSearching && uiState.searchQuery.isNotBlank(),
        onRefresh = {
            if (uiState.searchQuery.isNotBlank()) viewModel.onSearchQueryChange(uiState.searchQuery)
            else viewModel.refresh()
        },
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DriftingAmbientBlobs(intensity = 0.6f)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = 148.dp),
            ) {
            item(key = "search_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationY = headerParallax }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.onBackground,
                    )
                    Surface(
                        shape = CircleShape,
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (uiState.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Songs, artists, albums, or playlists",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = {
                                        if (!uiState.isSearchActive) viewModel.setSearchActive(true)
                                        viewModel.onSearchQueryChange(it)
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.onSurface),
                                    cursorBrush = SolidColor(palette.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (uiState.searchQuery.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.surfaceVariant,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .bouncyPress(pressedScale = 0.88f) {
                                            viewModel.onSearchQueryChange("")
                                            focusManager.clearFocus()
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = palette.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.searchQuery.isBlank()) {
                item(key = "quick_prompts") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Explore Searches",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onBackground,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickQueries.forEach { suggestion ->
                                Surface(
                                    shape = CircleShape,
                                    color = palette.surfaceContainer,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier.bouncyPress(pressedScale = 0.94f) {
                                        viewModel.setSearchActive(true)
                                        viewModel.onSearchQueryChange(suggestion)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.recentHistory.isNotEmpty()) {
                    item(key = "recent_listened_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Recently Played",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.onBackground,
                            )
                        }
                    }
                    itemsIndexed(uiState.recentHistory.distinctBy { it.track.id }.take(10), key = { _, entry -> "rec_${entry.track.id.value}" }) { idx, entry ->
                        val track = entry.track
                        SearchResultRow(
                            track = track,
                            isCurrent = uiState.playingTrackId == track.id.value,
                            isPlaying = uiState.isPlaying && uiState.playingTrackId == track.id.value,
                            isDownloaded = track.id.value in uiState.downloadedIds,
                            onClick = { viewModel.onTrackPlayClick(track, uiState.recentHistory.map { it.track }) },
                            onMoreClick = { activeMenuTrack = track },
                            modifier = Modifier.staggeredEntrance(index = idx, enabled = firstLoadStaggered),
                        )
                    }
                }
            } else {
                if (uiState.isSearching && uiState.searchTracks.isEmpty()) {
                    items(4) {
                        OpenToneShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .height(64.dp),
                            shape = RoundedCornerShape(20.dp),
                        )
                    }
                }

                if (uiState.searchCollections.isNotEmpty()) {
                    item(key = "collections_title") {
                        Text(
                            text = "Albums & Playlists",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                    item(key = "collections_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.searchCollections, key = { "${it::class.simpleName}:${it.title}" }) { entity ->
                                SearchCollectionCard(
                                    entity = entity,
                                    onClick = {
                                        when (entity) {
                                            is Album -> onOpenDetail(DetailKind.ALBUM, entity.id.value)
                                            is Playlist -> onOpenDetail(DetailKind.PLAYLIST, entity.id.value)
                                            is Artist -> onOpenDetail(DetailKind.ARTIST, entity.id.value)
                                            is Track, is Podcast, is Link -> Unit
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (!uiState.isSearching && uiState.searchTracks.isEmpty() && uiState.searchCollections.isEmpty()) {
                    item(key = "search_empty") {
                        OpenToneEmptyState(
                            title = "No matching music",
                            subtitle = "Try another song title, artist, or album keyword.",
                            icon = Icons.Rounded.Search,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    item(key = "tracks_header") {
                        Text(
                            text = if (uiState.searchTracks.isEmpty()) "No matching tracks" else "Songs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }

                    itemsIndexed(uiState.searchTracks, key = { _, it -> "tab_search_${it.id.value}" }) { idx, track ->
                        SearchResultRow(
                            track = track,
                            isCurrent = uiState.playingTrackId == track.id.value,
                            isPlaying = uiState.isPlaying && uiState.playingTrackId == track.id.value,
                            isDownloaded = track.id.value in uiState.downloadedIds,
                            onClick = { viewModel.onTrackPlayClick(track, uiState.searchTracks) },
                            onMoreClick = { activeMenuTrack = track },
                            modifier = Modifier.staggeredEntrance(index = idx, enabled = firstLoadStaggered),
                        )
                    }
                }
            }
        }
        }
    }

    val menuTrack = activeMenuTrack
    val liked = menuTrack != null && menuTrack.id.value in uiState.likedIds
    val downloaded = menuTrack != null && menuTrack.id.value in uiState.downloadedIds
    val downloading = menuTrack != null && menuTrack.id.value in uiState.downloadingIds
    GlassMenuSheet(
        visible = menuTrack != null,
        onDismiss = { activeMenuTrack = null },
        title = menuTrack?.title.orEmpty(),
        subtitle = menuTrack?.let { it.artistLine.ifBlank { it.album?.title ?: "OpenTone" } },
        actions = if (menuTrack == null) {
            emptyList()
        } else {
            listOf(
                GlassMenuAction("Play next", Icons.Rounded.PlayArrow, onClick = { viewModel.playNext(menuTrack) }),
                GlassMenuAction("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic, onClick = { viewModel.addToQueue(menuTrack) }),
                GlassMenuAction(
                    label = if (liked) "Remove from liked" else "Like song",
                    icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    onClick = { viewModel.toggleLike(menuTrack) },
                ),
                GlassMenuAction(
                    label = when {
                        downloaded -> "Remove offline copy"
                        downloading -> "Cancel download"
                        else -> "Keep offline"
                    },
                    icon = if (downloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    onClick = { viewModel.toggleDownload(menuTrack) },
                ),
                GlassMenuAction("Share song", Icons.Rounded.Share, onClick = { shareTrack(menuTrack) }),
            )
        },
    )
}

@Composable
private fun SearchResultRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val activeTint = if (palette.isDark) palette.primary else palette.secondary
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isCurrent) palette.primaryContainer.copy(alpha = 0.65f) else palette.surface,
        border = BorderStroke(1.dp, if (isCurrent) palette.primary.copy(alpha = 0.45f) else palette.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .bouncyPress(pressedScale = 0.96f, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                size = 50.dp,
                shape = RoundedCornerShape(14.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    if (isDownloaded) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "Offline",
                            tint = activeTint,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isCurrent) {
                Surface(shape = CircleShape, color = palette.primary.copy(alpha = 0.16f)) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        LiveEqualizerBars(isPlaying = isPlaying, color = activeTint)
                    }
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "More options",
                    tint = palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SearchCollectionCard(
    entity: MediaEntity,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val (title, subtitle, artwork) = when (entity) {
        is Album -> Triple(entity.title, entity.artists.joinToString(", ") { it.name }.ifBlank { "Album" }, entity.artwork)
        is Playlist -> Triple(entity.title, entity.author ?: "Playlist", entity.artwork)
        is Artist -> Triple(entity.name, "Artist", entity.artwork)
        is Track -> Triple(entity.title, entity.artistLine, entity.artwork)
        is Podcast -> Triple(entity.title, entity.author ?: "Mix", entity.artwork)
        is Link -> Triple(entity.title, entity.subtitle ?: "Discover", entity.artwork)
    }
    Column(
        modifier = Modifier
            .width(126.dp)
            .bouncyPress(pressedScale = 0.96f, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TrackArtwork(
            artwork = artwork,
            contentDescription = title,
            size = 126.dp,
            shape = RoundedCornerShape(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
