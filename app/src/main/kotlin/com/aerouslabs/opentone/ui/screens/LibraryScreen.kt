package com.aerouslabs.opentone.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneEmptyState
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneMotionTokens
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneShimmerBox
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.LibraryTab
import com.aerouslabs.opentone.ui.viewmodel.LibraryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onOpenDetail: (DetailKind, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAlbums: () -> Unit = {},
    onSearchArtist: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var firstLoadStagger by rememberSaveable { mutableStateOf(true) }
    var showShimmer by remember { mutableStateOf(false) }
    var communityAlbums by remember { mutableStateOf<List<com.aerouslabs.opentone.share.CommunityAlbum>>(emptyList()) }

    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab == LibraryTab.ALBUMS && communityAlbums.isEmpty()) {
            communityAlbums = com.aerouslabs.opentone.share.CommunityRepository.fetchApprovedAlbums()
        }
    }

    LaunchedEffect(Unit) {
        delay(450L)
        firstLoadStagger = false
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPermissionResult(granted)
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
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.undoAddToQueue(track)
            }
        }
    }

    fun triggerSwipeLike(track: Track, wasLiked: Boolean) {
        viewModel.toggleLike(track)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val msg = if (wasLiked) "Removed \"${track.title}\" from Liked" else "Saved \"${track.title}\" to Liked"
            val res = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.toggleLike(track)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            // Curved coral wave header matching the v7.0 Library mockup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background),
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize(),
                ) {
                    val w = size.width
                    val h = size.height
                    val wave = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h - 18.dp.toPx())
                        cubicTo(
                            w * 0.72f, h + 4.dp.toPx(),
                            w * 0.28f, h - 28.dp.toPx(),
                            0f, h - 8.dp.toPx(),
                        )
                        close()
                    }
                    drawPath(wave, color = palette.headerContainer)
                    drawCircle(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.05f else 0.14f),
                        radius = w * 0.34f,
                        center = androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.18f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 10.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Library",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.onHeaderContainer,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { showCreatePlaylist = true },
                                shape = CircleShape,
                                color = palette.headerBadgeContainer,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .size(44.dp)
                                    .bouncyPress(),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "New playlist",
                                        tint = palette.onHeaderContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenSettings,
                                shape = CircleShape,
                                color = palette.headerBadgeContainer,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .size(44.dp)
                                    .bouncyPress(),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = "Settings",
                                        tint = palette.onHeaderContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Pill tabs: selected = near-black charcoal with white ink, unselected = soft white translucent
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(LibraryTab.entries, key = { it.name }) { tab ->
                            val selected = state.selectedTab == tab
                            val chipBg by animateColorAsState(
                                targetValue = if (selected) palette.darkPanel else palette.headerBadgeContainer,
                                animationSpec = OpenToneMotionTokens.tabSpring(),
                                label = "libTabBg_${tab.name}",
                            )
                            val chipFg by animateColorAsState(
                                targetValue = if (selected) palette.onDarkPanel else palette.onHeaderContainer,
                                animationSpec = OpenToneMotionTokens.tabSpring(),
                                label = "libTabFg_${tab.name}",
                            )
                            Surface(
                                onClick = { viewModel.selectTab(tab) },
                                shape = CircleShape,
                                color = chipBg,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                                    .bouncyPress(pressedScale = 0.96f),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = tab.label,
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
        },
    ) { padding ->
        val likedIdSet = remember(state.likedTracks) { state.likedTracks.map { it.id.value }.toSet() }
        val reduceMotion = LocalReduceMotion.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DriftingAmbientBlobs(intensity = 0.55f)
            AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val dir = if (forward) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(OpenToneMotionTokens.tabSpring()) { it / 10 * dir }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -it / 12 * dir })
                    }
                },
                label = "libraryTabSwitch",
                modifier = Modifier.fillMaxSize(),
            ) { activeTab ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showShimmer) {
                        items(4) {
                            OpenToneShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(68.dp),
                                shape = RoundedCornerShape(20.dp),
                            )
                        }
                    }

                    when (activeTab) {
                LibraryTab.PLAYLISTS -> {
                    item(key = "create_playlist_cta") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .bouncyPress(pressedScale = 0.97f) { showCreatePlaylist = true },
                            shape = RoundedCornerShape(20.dp),
                            color = palette.primaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.30f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = palette.onPrimaryContainer,
                                )
                                Text(
                                    text = "Create New Playlist",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (state.playlists.isEmpty()) {
                        item(key = "empty_playlists") {
                            OpenToneEmptyState(
                                title = "No playlists yet",
                                subtitle = "Tap above to create a playlist and organize your favorite songs.",
                                icon = Icons.Rounded.LibraryMusic,
                                actionLabel = "Create playlist",
                                onAction = { showCreatePlaylist = true },
                            )
                        }
                    } else {
                        itemsIndexed(state.playlists, key = { _, pl -> "lp:${pl.id}" }) { idx, pl ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .staggeredEntrance(idx, firstLoadStagger)
                                    .bouncyPress(pressedScale = 0.98f) {
                                        onOpenDetail(DetailKind.LOCAL_PLAYLIST, pl.id.toString())
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TrackArtwork(
                                        artwork = pl.preview.firstOrNull()?.artwork ?: Artwork.None,
                                        contentDescription = pl.title,
                                        size = 54.dp,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${pl.count} songs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                    var editingPlaylist by remember { mutableStateOf(false) }
                                    var renameDraft by remember(pl.id, pl.title) { mutableStateOf(pl.title) }
                                    IconButton(
                                        onClick = {
                                            renameDraft = pl.title
                                            editingPlaylist = true
                                        },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Rename playlist",
                                            tint = palette.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val albumLink = com.aerouslabs.opentone.share.ShareLink.buildAlbumUrl(pl.title, pl.preview)
                                            val body = buildString {
                                                append("Check out my OpenTone album \"${pl.title}\" (${pl.count} tracks)!")
                                                if (albumLink != null) append("\n\n$albumLink")
                                            }
                                            val share = Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(Intent.EXTRA_TEXT, body)
                                            context.startActivity(Intent.createChooser(share, "Share album"))
                                        },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share playlist",
                                            tint = if (palette.isDark) palette.primary else palette.secondary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deletePlaylist(pl.id) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete playlist",
                                            tint = palette.onSurfaceVariant,
                                        )
                                    }
                                    if (editingPlaylist) {
                                        GlassDialog(
                                            onDismissRequest = { editingPlaylist = false },
                                            title = "Rename playlist",
                                            subtitle = pl.title,
                                            confirmButton = {
                                                TextButton(
                                                    onClick = {
                                                        viewModel.renamePlaylist(pl.id, renameDraft)
                                                        editingPlaylist = false
                                                    },
                                                ) { Text("Save") }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { editingPlaylist = false }) { Text("Cancel") }
                                            },
                                        ) {
                                            OutlinedTextField(
                                                value = renameDraft,
                                                onValueChange = { renameDraft = it },
                                                label = { Text("Playlist name") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.ALBUMS -> {
                    item(key = "open_top_albums") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .bouncyPress(pressedScale = 0.97f, onClick = onOpenAlbums),
                            shape = RoundedCornerShape(20.dp),
                            color = palette.primaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.30f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Browse Top Albums",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Curated album showcase & popular tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onPrimaryContainer.copy(alpha = 0.80f),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (state.savedAlbums.isEmpty()) {
                        item(key = "empty_albums") {
                            OpenToneEmptyState(
                                title = "No saved albums yet",
                                subtitle = "Open Top Albums or save any album while exploring music.",
                                icon = Icons.Rounded.Album,
                                actionLabel = "Open Top Albums",
                                onAction = onOpenAlbums,
                            )
                        }
                    } else {
                        if (communityAlbums.isNotEmpty()) {
                            item(key = "community_albums_header") {
                                Text(
                                    text = "Community Albums",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onBackground,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(communityAlbums, key = { "comm_${it.id}_${it.title}" }) { comm ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncyPress(pressedScale = 0.97f) {
                                            val link = com.aerouslabs.opentone.share.ShareLink.buildAlbumUrlFromIds(comm.title, comm.songIds)
                                            if (link != null) {
                                                com.aerouslabs.opentone.share.ShareLink.parseIncoming(android.net.Uri.parse(link))
                                                    ?.let { inc ->
                                                        if (inc is com.aerouslabs.opentone.share.IncomingLink.Album) {
                                                            com.aerouslabs.opentone.share.ShareLinkBus.offerAlbum(inc.album)
                                                        }
                                                    }
                                            }
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TrackArtwork(
                                            artwork = comm.coverUrl?.let { Artwork.single(it) } ?: Artwork.None,
                                            contentDescription = comm.title,
                                            size = 54.dp,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(comm.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("By ${comm.creator} · ${comm.songIds.size} songs", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        itemsIndexed(state.savedAlbums, key = { _, album -> "lib_alb_${album.id.value}" }) { idx, album ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .staggeredEntrance(idx, firstLoadStagger)
                                    .bouncyPress(pressedScale = 0.98f) {
                                        onOpenDetail(DetailKind.ALBUM, album.id.value)
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TrackArtwork(
                                        artwork = album.artwork,
                                        contentDescription = album.title,
                                        size = 54.dp,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = album.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = album.artists.joinToString(", ") { it.name }.ifBlank { "Album" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.ARTISTS -> {
                    item(key = "add_fav_artist") {
                        var artistInput by remember { mutableStateOf("") }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = artistInput,
                                onValueChange = { artistInput = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Add favorite artist…") },
                                singleLine = true,
                                shape = CircleShape,
                            )
                            Button(
                                onClick = {
                                    viewModel.addFavoriteArtist(artistInput)
                                    artistInput = ""
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .bouncyPress(),
                            ) {
                                Text("Add")
                            }
                        }
                    }
                    val favs = state.favoriteArtistNames.sorted()
                    if (favs.isEmpty() && state.followedArtists.isEmpty()) {
                        item(key = "empty_artists") {
                            OpenToneEmptyState(
                                title = "No favorite artists yet",
                                subtitle = "Add your favorite artists above to personalize Home recommendations.",
                                icon = Icons.Rounded.Person,
                            )
                        }
                    } else {
                        items(favs, key = { "fav_art:$it" }) { artistName ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyPress(pressedScale = 0.97f) { onSearchArtist(artistName) },
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ArtistPortraitAvatar(
                                        name = artistName,
                                        imageUrl = null,
                                        size = 44.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artistName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Favorite artist · Tap to discover tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.removeFavoriteArtist(artistName) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove favorite artist",
                                            tint = palette.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        items(state.followedArtists, key = { "fol_art:${it.id.value}" }) { artist ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyPress(pressedScale = 0.97f) { onOpenDetail(DetailKind.ARTIST, artist.id.value) },
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TrackArtwork(
                                        artwork = artist.artwork,
                                        contentDescription = artist.name,
                                        size = 48.dp,
                                        shape = CircleShape,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.onSurface,
                                        )
                                        Text(
                                            text = "Saved Artist",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.LIKED -> {
                    if (state.likedTracks.isEmpty()) {
                        item(key = "empty_liked") {
                            OpenToneEmptyState(
                                title = "No liked songs",
                                subtitle = "Tap the heart in Now Playing or swipe left on any song to save it here.",
                                icon = Icons.Rounded.FavoriteBorder,
                            )
                        }
                    } else {
                        item(key = "play_liked") {
                            PlayAllHeader(count = state.likedTracks.size) {
                                viewModel.playTracks(state.likedTracks, 0)
                            }
                        }
                        itemsIndexed(state.likedTracks, key = { _, t -> "liked:${t.id.value}" }) { idx, track ->
                            val dlState = when (track.id.value) {
                                in state.downloadedIds -> TrackDownloadState.DOWNLOADED
                                in state.downloadingIds -> TrackDownloadState.DOWNLOADING
                                else -> TrackDownloadState.NONE
                            }
                            SwipeableTrackRow(
                                track = track,
                                isCurrent = state.playingTrackId == track.id.value,
                                isPlaying = state.isPlaying,
                                isLiked = true,
                                downloadState = dlState,
                                onPlayClick = { viewModel.playTracks(state.likedTracks, idx) },
                                onPlayNext = { viewModel.playNext(track) },
                                onAddToQueue = { viewModel.addToQueue(track) },
                                onToggleLike = { viewModel.toggleLike(track) },
                                onToggleDownload = if (track.id.source != "local") {
                                    { viewModel.toggleTrackDownload(track) }
                                } else {
                                    null
                                },
                                onSwipeQueue = { triggerSwipeQueue(track) },
                                onSwipeLike = { triggerSwipeLike(track, wasLiked = true) },
                                modifier = Modifier.staggeredEntrance(idx, firstLoadStagger),
                            )
                        }
                    }
                }
                LibraryTab.ON_DEVICE -> {
                    if (!state.hasLocalPermission) {
                        item(key = "perm_card") {
                            OpenToneEmptyState(
                                title = "Audio permission needed",
                                subtitle = "Allow OpenTone to read audio files stored on your device.",
                                icon = Icons.Rounded.LibraryMusic,
                                actionLabel = "Grant permission",
                                onAction = { permissionLauncher.launch(audioPermission) },
                            )
                        }
                    } else if (state.localTracks.isEmpty()) {
                        item(key = "empty_local") {
                            OpenToneEmptyState(
                                title = "No local audio files found",
                                subtitle = "Music placed in your Music or Downloads folders will appear here.",
                                icon = Icons.Rounded.LibraryMusic,
                            )
                        }
                    } else {
                        item(key = "play_local") {
                            PlayAllHeader(count = state.localTracks.size) {
                                viewModel.playTracks(state.localTracks, 0)
                            }
                        }
                        itemsIndexed(state.localTracks, key = { _, t -> "local:${t.id.value}" }) { idx, track ->
                            val isLiked = track.id.value in likedIdSet
                            SwipeableTrackRow(
                                track = track,
                                isCurrent = state.playingTrackId == track.id.value,
                                isPlaying = state.isPlaying,
                                isLiked = isLiked,
                                onPlayClick = { viewModel.playTracks(state.localTracks, idx) },
                                onPlayNext = { viewModel.playNext(track) },
                                onAddToQueue = { viewModel.addToQueue(track) },
                                onToggleLike = { viewModel.toggleLike(track) },
                                onSwipeQueue = { triggerSwipeQueue(track) },
                                onSwipeLike = { triggerSwipeLike(track, wasLiked = isLiked) },
                                modifier = Modifier.staggeredEntrance(idx, firstLoadStagger),
                            )
                        }
                    }
                }
                LibraryTab.DOWNLOADS -> {
                    val hasAnyOffline = state.keptTracks.isNotEmpty() || state.localTracks.isNotEmpty() || state.offlinePlaylists.isNotEmpty() || state.downloadingTracks.isNotEmpty()
                    if (!hasAnyOffline) {
                        item(key = "empty_kept") {
                            OpenToneEmptyState(
                                title = "No offline music yet",
                                subtitle = "Download any playlist or song to listen smoothly even offline.",
                                icon = Icons.Rounded.DownloadDone,
                            )
                        }
                    } else {
                        if (state.keptTracks.isNotEmpty() || state.localTracks.isNotEmpty()) {
                            item(key = "play_offline_header") {
                                PlayAllHeader(
                                    count = (state.keptTracks + state.localTracks).distinctBy { it.id }.size,
                                    actionLabel = "Play Offline",
                                    onPlayAll = viewModel::playOffline,
                                )
                            }
                        }

                        if (state.downloadingTracks.isNotEmpty()) {
                            item(key = "downloading_header") {
                                Text(
                                    text = "Downloading (${state.downloadingTracks.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onSurface,
                                )
                            }
                            items(state.downloadingTracks, key = { "dl:${it.track.id.value}" }) { entry ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TrackArtwork(
                                                artwork = entry.track.artwork,
                                                contentDescription = entry.track.title,
                                                size = 44.dp,
                                                shape = RoundedCornerShape(12.dp),
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.track.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = palette.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${(entry.progress * 100).toInt()}%",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (palette.isDark) palette.primary else palette.secondary,
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.toggleTrackDownload(entry.track) },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = palette.onSurfaceVariant)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { entry.progress.coerceIn(0f, 1f) },
                                            color = palette.primary,
                                            trackColor = palette.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        if (state.offlinePlaylists.isNotEmpty()) {
                            item(key = "offline_pl_header") {
                                Text(
                                    text = "Offline Playlists",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onSurface,
                                )
                            }
                            items(state.offlinePlaylists, key = { it.key }) { pl ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncyPress(pressedScale = 0.98f) { onOpenDetail(pl.kind, pl.rawId) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TrackArtwork(
                                            artwork = pl.artwork,
                                            contentDescription = pl.title,
                                            size = 52.dp,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DownloadDone,
                                                    contentDescription = null,
                                                    tint = if (palette.isDark) palette.primary else palette.secondary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "${pl.downloadedCount}/${pl.totalCount} tracks offline",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (pl.offlineTracks.isNotEmpty()) {
                                            IconButton(
                                                onClick = { viewModel.playTracks(pl.offlineTracks, 0) },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play offline playlist",
                                                    tint = if (palette.isDark) palette.primary else palette.secondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state.keptTracks.isNotEmpty()) {
                            item(key = "downloaded_songs_header") {
                                Text(
                                    text = "Downloaded Tracks (${state.keptTracks.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onSurface,
                                )
                            }
                            itemsIndexed(state.keptTracks, key = { _, t -> "kept:${t.id.value}" }) { idx, track ->
                                val isLiked = track.id.value in likedIdSet
                                SwipeableTrackRow(
                                    track = track,
                                    isCurrent = state.playingTrackId == track.id.value,
                                    isPlaying = state.isPlaying,
                                    isLiked = isLiked,
                                    downloadState = TrackDownloadState.DOWNLOADED,
                                    onPlayClick = { viewModel.playTracks(state.keptTracks, idx) },
                                    onPlayNext = { viewModel.playNext(track) },
                                    onAddToQueue = { viewModel.addToQueue(track) },
                                    onToggleLike = { viewModel.toggleLike(track) },
                                    onToggleDownload = { viewModel.toggleTrackDownload(track) },
                                    onSwipeQueue = { triggerSwipeQueue(track) },
                                    onSwipeLike = { triggerSwipeLike(track, wasLiked = isLiked) },
                                )
                            }
                        }
                    }
                }
                LibraryTab.HISTORY -> {
                    if (state.history.isEmpty()) {
                        item(key = "empty_hist") {
                            OpenToneEmptyState(
                                title = "No listening history yet",
                                subtitle = "Songs you listen to will be recorded here locally.",
                                icon = Icons.Rounded.History,
                            )
                        }
                    } else {
                        val tracks = state.history.map { it.track }
                        itemsIndexed(tracks, key = { idx, t -> "hist:$idx:${t.id.value}" }) { idx, track ->
                            val dlState = when (track.id.value) {
                                in state.downloadedIds -> TrackDownloadState.DOWNLOADED
                                in state.downloadingIds -> TrackDownloadState.DOWNLOADING
                                else -> TrackDownloadState.NONE
                            }
                            val isLiked = track.id.value in likedIdSet
                            SwipeableTrackRow(
                                track = track,
                                isCurrent = state.playingTrackId == track.id.value,
                                isPlaying = state.isPlaying,
                                isLiked = isLiked,
                                downloadState = dlState,
                                onPlayClick = { viewModel.playTracks(tracks, idx) },
                                onPlayNext = { viewModel.playNext(track) },
                                onAddToQueue = { viewModel.addToQueue(track) },
                                onToggleLike = { viewModel.toggleLike(track) },
                                onToggleDownload = if (track.id.source != "local") {
                                    { viewModel.toggleTrackDownload(track) }
                                } else {
                                    null
                                },
                                onSwipeQueue = { triggerSwipeQueue(track) },
                                onSwipeLike = { triggerSwipeLike(track, wasLiked = isLiked) },
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }

    if (showCreatePlaylist) {
        GlassDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = "New playlist",
            subtitle = "Organize your favorite tracks",
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    onClick = {
                        viewModel.createPlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreatePlaylist = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Cancel") }
            },
        ) {
            OutlinedTextField(
                value = newPlaylistName,
                onValueChange = { newPlaylistName = it },
                label = { Text("Playlist name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PlayAllHeader(
    count: Int,
    actionLabel: String = "Play all",
    onPlayAll: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$count songs",
            style = MaterialTheme.typography.labelLarge,
            color = palette.onSurfaceVariant,
        )
        Button(
            onClick = onPlayAll,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
            ),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .bouncyPress(),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel)
        }
    }
}
