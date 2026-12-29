package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneMotionTokens
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneShimmerBox
import com.aerouslabs.opentone.core.designsystem.motion.sharedArtwork
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Album
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.Playlist
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.ExploreViewModel
import com.aerouslabs.opentone.ui.viewmodel.LibraryViewModel
import kotlinx.coroutines.delay

private enum class TopAlbumsFilter(val label: String) {
    ALL("All"),
    POPULAR("Popular"),
    RECENT("Recent"),
    FAVORITES("Favorites"),
}

private data class TopAlbumRowItem(
    val id: String,
    val kind: DetailKind,
    val title: String,
    val artist: String,
    val artwork: Artwork,
    val songCount: Int? = null,
    val durationMinutes: Int? = null,
    val isFavorite: Boolean = false,
    val albumRef: Album? = null,
    val playlistRef: Playlist? = null,
)

/**
 * Top Albums screen modeled directly on the v7.0 concept:
 * - Curved coral header with Back button, "Top Albums", menu icon, and animated filter chips (All, Popular, Recent, Favorites)
 * - Vertical ranked album list (rounded artwork with white Play button, title, artist, real song count/duration when available, coral rank badge, 3-dot menu)
 * - Real data only: fields not supplied by a source are omitted cleanly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(
    onBack: () -> Unit,
    onOpenDetail: (DetailKind, String) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    modifier: Modifier = Modifier,
    exploreViewModel: ExploreViewModel = hiltViewModel(),
    libraryViewModel: LibraryViewModel = hiltViewModel(),
) {
    val explore by exploreViewModel.uiState.collectAsStateWithLifecycle()
    val library by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var selectedFilter by rememberSaveable { mutableStateOf(TopAlbumsFilter.ALL) }
    var menuSheetOpen by remember { mutableStateOf(false) }
    var activeItemMenu by remember { mutableStateOf<TopAlbumRowItem?>(null) }
    var firstLoadStagger by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(550L)
        firstLoadStagger = false
    }

    val savedAlbumIds = remember(library.savedAlbums) { library.savedAlbums.map { it.id.value }.toSet() }
    val videoChartRegex = remember {
        Regex("""\b(?:music\s*videos?|global\s*top\s*music\s*videos?|top\s*music\s*videos?|video\s*charts?|trending\s*videos?|official\s*videos?|shorts)\b""", RegexOption.IGNORE_CASE)
    }

    fun buildRowsFromEntities(entities: List<com.aerouslabs.opentone.core.model.MediaEntity>): List<TopAlbumRowItem> {
        return entities.mapNotNull { entity ->
            when (entity) {
                is Album -> {
                    val artist = entity.artists.joinToString(", ") { it.name }.ifBlank { entity.type ?: "" }
                    val text = "${entity.title} $artist"
                    if (videoChartRegex.containsMatchIn(text)) null else {
                        TopAlbumRowItem(
                            id = entity.id.value,
                            kind = DetailKind.ALBUM,
                            title = entity.title,
                            artist = artist,
                            artwork = entity.artwork,
                            songCount = null,
                            durationMinutes = null,
                            isFavorite = entity.id.value in savedAlbumIds,
                            albumRef = entity,
                        )
                    }
                }
                is Playlist -> {
                    val author = entity.author.orEmpty()
                    val text = "${entity.title} $author"
                    if (videoChartRegex.containsMatchIn(text)) null else {
                        TopAlbumRowItem(
                            id = entity.id.value,
                            kind = DetailKind.PLAYLIST,
                            title = entity.title,
                            artist = author.ifBlank { "Playlist" },
                            artwork = entity.artwork,
                            songCount = entity.trackCount?.takeIf { it > 0 },
                            durationMinutes = null,
                            isFavorite = false,
                            playlistRef = entity,
                        )
                    }
                }
                else -> null
            }
        }.distinctBy { "${it.kind.name}:${it.id}" }
    }

    val recentAlbumRows = remember(explore.recentHistory, savedAlbumIds) {
        val grouped = LinkedHashMap<String, MutableList<com.aerouslabs.opentone.core.model.Track>>()
        explore.recentHistory.forEach { played ->
            val albumId = played.track.album?.id?.value ?: return@forEach
            grouped.getOrPut(albumId) { mutableListOf() }.add(played.track)
        }
        grouped.entries.mapNotNull { (albumId, tracks) ->
            val first = tracks.firstOrNull() ?: return@mapNotNull null
            val ref = first.album ?: return@mapNotNull null
            val distinctTracks = tracks.distinctBy { it.id.value }
            val sumMin = distinctTracks.mapNotNull { it.durationMs }.takeIf { it.isNotEmpty() }?.let { d -> (d.sum() / 60_000L).toInt().coerceAtLeast(1) }
            TopAlbumRowItem(
                id = albumId,
                kind = DetailKind.ALBUM,
                title = ref.title,
                artist = first.artistLine,
                artwork = first.artwork,
                songCount = null,
                durationMinutes = sumMin,
                isFavorite = albumId in savedAlbumIds,
                albumRef = Album(
                    id = com.aerouslabs.opentone.core.model.MediaId(albumId),
                    title = ref.title,
                    artists = first.artists,
                    artwork = first.artwork,
                ),
            )
        }
    }

    val visibleRows = remember(selectedFilter, library.savedAlbums, explore.newAlbums, explore.popularPlaylists, recentAlbumRows, savedAlbumIds) {
        when (selectedFilter) {
            TopAlbumsFilter.ALL -> buildRowsFromEntities(library.savedAlbums + explore.newAlbums + explore.popularPlaylists)
            TopAlbumsFilter.POPULAR -> buildRowsFromEntities(explore.popularPlaylists + explore.newAlbums)
            TopAlbumsFilter.RECENT -> recentAlbumRows
            TopAlbumsFilter.FAVORITES -> buildRowsFromEntities(library.savedAlbums)
        }
    }

    val headerParallax = remember(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0) -(listState.firstVisibleItemScrollOffset * 0.22f) else -70f
    }

    fun shareItem(item: TopAlbumRowItem) {
        val share = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Listen to ${item.title}${if (item.artist.isNotBlank()) " by ${item.artist}" else ""} on OpenTone")
        context.startActivity(Intent.createChooser(share, "Share album"))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        DriftingAmbientBlobs(intensity = 0.85f)

        Column(modifier = Modifier.fillMaxSize()) {
            // Curved Coral Header matching the left mockup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = headerParallax * 0.25f },
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val wave = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h - 14.dp.toPx())
                        cubicTo(
                            w * 0.72f, h + 6.dp.toPx(),
                            w * 0.28f, h - 24.dp.toPx(),
                            0f, h - 6.dp.toPx(),
                        )
                        close()
                    }
                    drawPath(wave, color = palette.headerContainer)
                    drawCircle(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.06f else 0.14f),
                        radius = w * 0.30f,
                        center = Offset(w * 0.90f, h * 0.14f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 8.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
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
                                    tint = palette.onHeaderContainer,
                                )
                            }
                            Text(
                                text = "Top Albums",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.onHeaderContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = { menuSheetOpen = true },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Menu",
                                tint = palette.onHeaderContainer,
                            )
                        }
                    }

                    // Filter chips: All, Popular, Recent, Favorites (animated indicator transition)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(TopAlbumsFilter.entries, key = { it.name }) { filter ->
                            val selected = selectedFilter == filter
                            val chipBg by animateColorAsState(
                                targetValue = if (selected) palette.surface else Color.Transparent,
                                animationSpec = OpenToneMotionTokens.tabSpring(),
                                label = "albChipBg_${filter.name}",
                            )
                            val chipFg by animateColorAsState(
                                targetValue = if (selected) {
                                    if (palette.isDark) palette.onSurface else palette.secondary
                                } else {
                                    palette.onHeaderContainer.copy(alpha = 0.88f)
                                },
                                animationSpec = OpenToneMotionTokens.tabSpring(),
                                label = "albChipFg_${filter.name}",
                            )
                            Surface(
                                onClick = { selectedFilter = filter },
                                shape = CircleShape,
                                color = chipBg,
                                shadowElevation = if (selected) 3.dp else 0.dp,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 42.dp)
                                    .bouncyPress(pressedScale = 0.94f),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                ) {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        color = chipFg,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = explore.isLoading && visibleRows.isNotEmpty(),
                onRefresh = exploreViewModel::refresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = Triple(selectedFilter, explore.isLoading && visibleRows.isEmpty(), explore.errorMessage),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "albumsFilterContent",
                ) { (filter, isInitialLoading, errMsg) ->
                    when {
                        isInitialLoading -> {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 152.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(6) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        OpenToneShimmerBox(modifier = Modifier.size(80.dp), shape = RoundedCornerShape(18.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OpenToneShimmerBox(modifier = Modifier.fillMaxWidth(0.65f).height(18.dp), shape = CircleShape)
                                            OpenToneShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(14.dp), shape = CircleShape)
                                            OpenToneShimmerBox(modifier = Modifier.width(42.dp).height(20.dp), shape = CircleShape)
                                        }
                                    }
                                }
                            }
                        }
                        visibleRows.isEmpty() && !errMsg.isNullOrBlank() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OpenToneEmptyState(
                                    title = "Couldn't load albums",
                                    subtitle = errMsg,
                                    icon = Icons.Rounded.Album,
                                    actionLabel = "Retry",
                                    onAction = exploreViewModel::refresh,
                                )
                            }
                        }
                        visibleRows.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val (title, subtitle) = when (filter) {
                                    TopAlbumsFilter.RECENT -> "No recent albums yet" to "Albums from songs you play will appear here automatically."
                                    TopAlbumsFilter.FAVORITES -> "No favorite albums yet" to "Tap the heart inside any album to save it here."
                                    else -> "No albums available" to "Pull down or tap refresh to load albums."
                                }
                                OpenToneEmptyState(
                                    title = title,
                                    subtitle = subtitle,
                                    icon = Icons.Rounded.Album,
                                    actionLabel = if (filter == TopAlbumsFilter.ALL || filter == TopAlbumsFilter.POPULAR) "Refresh" else null,
                                    onAction = if (filter == TopAlbumsFilter.ALL || filter == TopAlbumsFilter.POPULAR) exploreViewModel::refresh else null,
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 156.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                itemsIndexed(
                                    items = visibleRows,
                                    key = { _, item -> "${filter.name}_${item.kind.name}_${item.id}" },
                                ) { idx, item ->
                                    TopAlbumVerticalRow(
                                        item = item,
                                        rank = idx + 1,
                                        onOpen = { onOpenDetail(item.kind, item.id) },
                                        onPlay = { exploreViewModel.playCollection(item.kind, item.id, shuffle = false) },
                                        onMenu = { activeItemMenu = item },
                                        modifier = Modifier.staggeredEntrance(idx, firstLoadStagger),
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
        visible = menuSheetOpen,
        onDismiss = { menuSheetOpen = false },
        title = "Top Albums",
        subtitle = "Curated real catalog & saved albums",
        actions = listOf(
            GlassMenuAction("Refresh albums", Icons.Rounded.Refresh, onClick = exploreViewModel::refresh),
            GlassMenuAction("Library", Icons.Rounded.LibraryMusic, onClick = onOpenLibrary),
            GlassMenuAction("Settings", Icons.Rounded.Settings, onClick = onOpenSettings),
        ),
    )

    val menuTarget = activeItemMenu
    GlassMenuSheet(
        visible = menuTarget != null,
        onDismiss = { activeItemMenu = null },
        title = menuTarget?.title.orEmpty(),
        subtitle = menuTarget?.artist?.takeIf { it.isNotBlank() },
        actions = if (menuTarget == null) {
            emptyList()
        } else {
            buildList {
                add(GlassMenuAction("Open album", Icons.Rounded.Album, onClick = { onOpenDetail(menuTarget.kind, menuTarget.id) }))
                add(GlassMenuAction("Play", Icons.Rounded.PlayArrow, onClick = { exploreViewModel.playCollection(menuTarget.kind, menuTarget.id, shuffle = false) }))
                add(GlassMenuAction("Shuffle", Icons.Rounded.Shuffle, onClick = { exploreViewModel.playCollection(menuTarget.kind, menuTarget.id, shuffle = true) }))
                add(GlassMenuAction("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic, onClick = { exploreViewModel.queueCollection(menuTarget.kind, menuTarget.id) }))
                menuTarget.albumRef?.let { alb ->
                    add(
                        GlassMenuAction(
                            label = if (menuTarget.isFavorite) "Remove from favorites" else "Add to favorites",
                            icon = if (menuTarget.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            onClick = { exploreViewModel.toggleSaveAlbum(alb, menuTarget.isFavorite) },
                        ),
                    )
                }
                add(GlassMenuAction("Share", Icons.Rounded.Share, onClick = { shareItem(menuTarget) }))
            }
        },
    )
}

@Composable
private fun TopAlbumVerticalRow(
    item: TopAlbumRowItem,
    rank: Int,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val metaLine = buildList {
        item.songCount?.let { add("$it songs") }
        item.durationMinutes?.let { add("$it min") }
    }.joinToString(" · ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.97f, onClick = onOpen)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Rounded artwork with overlapping white circular Play button
        Box(modifier = Modifier.size(84.dp)) {
            TrackArtwork(
                artwork = item.artwork,
                contentDescription = item.title,
                size = 84.dp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .sharedArtwork("detail_artwork_${item.id}")
                    .shadow(
                        elevation = if (palette.isDark) 4.dp else 8.dp,
                        shape = RoundedCornerShape(18.dp),
                    ),
            )
            Surface(
                onClick = onPlay,
                shape = CircleShape,
                color = palette.surface,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .size(30.dp)
                    .bouncyPress(pressedScale = 0.88f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play ${item.title}",
                        tint = if (palette.isDark) palette.primary else palette.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.artist.isNotBlank()) {
                Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (metaLine.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            // Coral rank badge (#1, #2, ...)
            Surface(
                shape = CircleShape,
                color = palette.primaryContainer,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }
        }

        IconButton(
            onClick = onMenu,
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .bouncyPress(),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options for ${item.title}",
                tint = palette.onSurfaceVariant,
            )
        }
    }
}
