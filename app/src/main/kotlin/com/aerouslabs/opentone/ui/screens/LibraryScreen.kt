package com.aerouslabs.opentone.ui.screens

import androidx.compose.material.icons.rounded.Edit

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.model.Artwork
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.LibraryTab
import com.aerouslabs.opentone.ui.viewmodel.LibraryViewModel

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
    val context = LocalContext.current
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                },
                actions = {
                    IconButton(onClick = { showCreatePlaylist = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New playlist")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "tabs") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryTab.entries, key = { it.name }) { tab ->
                        FilterChip(
                            selected = state.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            label = { Text(tab.label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }

            when (state.selectedTab) {
                LibraryTab.PLAYLISTS -> {
                    item(key = "create_playlist_cta") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyPress(pressedScale = 0.97f) { showCreatePlaylist = true },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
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
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Create New Playlist",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (state.playlists.isEmpty()) {
                        item(key = "empty_playlists") {
                            EmptyLibraryCard(
                                title = "No playlists yet",
                                body = "Tap above to create a playlist and add your favorite songs.",
                                actionLabel = "Create playlist",
                                onAction = { showCreatePlaylist = true },
                            )
                        }
                    } else {
                        items(state.playlists, key = { "lp:${it.id}" }) { pl ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDetail(DetailKind.LOCAL_PLAYLIST, pl.id.toString()) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                        size = 52.dp,
                                        shape = MaterialTheme.shapes.small,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${pl.count} songs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    var editingPlaylist by remember { mutableStateOf(false) }
                                    var renameDraft by remember(pl.id, pl.title) { mutableStateOf(pl.title) }
                                    IconButton(
                                        onClick = {
                                            renameDraft = pl.title
                                            editingPlaylist = true
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Rename playlist",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val share = Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Check out my OpenTone playlist \"${pl.title}\" (${pl.count} tracks)!",
                                                )
                                            context.startActivity(Intent.createChooser(share, "Share playlist"))
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share playlist",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete playlist",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                .bouncyPress(pressedScale = 0.97f, onClick = onOpenAlbums),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "Browse Top Albums",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Curated album showcase & popular tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    if (state.savedAlbums.isEmpty()) {
                        item(key = "empty_albums") {
                            EmptyLibraryCard(
                                title = "No saved albums yet",
                                body = "Open Top Albums or save any album while exploring music.",
                                actionLabel = "Open Top Albums",
                                onAction = onOpenAlbums,
                            )
                        }
                    } else {
                        items(state.savedAlbums, key = { "lib_alb_${it.id.value}" }) { album ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyPress(pressedScale = 0.98f) {
                                        onOpenDetail(DetailKind.ALBUM, album.id.value)
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = album.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = album.artists.joinToString(", ") { it.name }.ifBlank { "Album" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                modifier = Modifier.bouncyPress(),
                            ) {
                                Text("Add")
                            }
                        }
                    }
                    val favs = state.favoriteArtistNames.sorted()
                    if (favs.isEmpty() && state.followedArtists.isEmpty()) {
                        item(key = "empty_artists") {
                            EmptyLibraryCard(
                                title = "No favorite artists yet",
                                body = "Add your favorite artists above to bias Discover picks and music-only autoplay.",
                            )
                        }
                    } else {
                        items(favs, key = { "fav_art:$it" }) { artistName ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyPress(pressedScale = 0.97f) { onSearchArtist(artistName) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(44.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artistName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Favorite artist · Tap to discover tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { viewModel.removeFavoriteArtist(artistName) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove favorite artist",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                        )
                                        Text(
                                            text = "Saved Artist",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            EmptyLibraryCard(
                                title = "No liked songs",
                                body = "Tap the heart in Now Playing or any track menu to save songs here.",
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
                            OpenToneTrackRow(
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
                            )
                        }
                    }
                }
                LibraryTab.ON_DEVICE -> {
                    if (!state.hasLocalPermission) {
                        item(key = "perm_card") {
                            EmptyLibraryCard(
                                title = "Audio permission needed",
                                body = "Allow OpenTone to read audio files on your phone.",
                                actionLabel = "Grant permission",
                                onAction = { permissionLauncher.launch(audioPermission) },
                            )
                        }
                    } else if (state.localTracks.isEmpty()) {
                        item(key = "empty_local") {
                            EmptyLibraryCard(
                                title = "No local audio files found",
                                body = "Music placed in your Music or Downloads folders will appear here.",
                            )
                        }
                    } else {
                        item(key = "play_local") {
                            PlayAllHeader(count = state.localTracks.size) {
                                viewModel.playTracks(state.localTracks, 0)
                            }
                        }
                        itemsIndexed(state.localTracks, key = { _, t -> "local:${t.id.value}" }) { idx, track ->
                            OpenToneTrackRow(
                                track = track,
                                isCurrent = state.playingTrackId == track.id.value,
                                isPlaying = state.isPlaying,
                                onPlayClick = { viewModel.playTracks(state.localTracks, idx) },
                            )
                        }
                    }
                }
                LibraryTab.DOWNLOADS -> {
                    val hasAnyOffline = state.keptTracks.isNotEmpty() || state.localTracks.isNotEmpty() || state.offlinePlaylists.isNotEmpty() || state.downloadingTracks.isNotEmpty()
                    if (!hasAnyOffline) {
                        item(key = "empty_kept") {
                            EmptyLibraryCard(
                                title = "No offline music yet",
                                body = "Download any playlist or song to listen smoothly even without an internet connection.",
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
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            items(state.downloadingTracks, key = { "dl:${it.track.id.value}" }) { entry ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                                shape = CircleShape,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.track.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${(entry.progress * 100).toInt()}%",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            IconButton(onClick = { viewModel.toggleTrackDownload(entry.track) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Cancel download")
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { entry.progress.coerceIn(0f, 1f) },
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
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            items(state.offlinePlaylists, key = { it.key }) { pl ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenDetail(pl.kind, pl.rawId) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                            shape = MaterialTheme.shapes.small,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "${pl.downloadedCount}/${pl.totalCount} tracks offline",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (pl.offlineTracks.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.playTracks(pl.offlineTracks, 0) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play offline playlist",
                                                    tint = MaterialTheme.colorScheme.primary,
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
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            itemsIndexed(state.keptTracks, key = { _, t -> "kept:${t.id.value}" }) { idx, track ->
                                OpenToneTrackRow(
                                    track = track,
                                    isCurrent = state.playingTrackId == track.id.value,
                                    isPlaying = state.isPlaying,
                                    downloadState = TrackDownloadState.DOWNLOADED,
                                    onPlayClick = { viewModel.playTracks(state.keptTracks, idx) },
                                    onPlayNext = { viewModel.playNext(track) },
                                    onAddToQueue = { viewModel.addToQueue(track) },
                                    onToggleDownload = { viewModel.toggleTrackDownload(track) },
                                )
                            }
                        }
                    }
                }
                LibraryTab.HISTORY -> {
                    if (state.history.isEmpty()) {
                        item(key = "empty_hist") {
                            EmptyLibraryCard(
                                title = "No listening history yet",
                                body = "Songs you listen to will be recorded here locally.",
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
                            OpenToneTrackRow(
                                track = track,
                                isCurrent = state.playingTrackId == track.id.value,
                                isPlaying = state.isPlaying,
                                downloadState = dlState,
                                onPlayClick = { viewModel.playTracks(tracks, idx) },
                                onPlayNext = { viewModel.playNext(track) },
                                onAddToQueue = { viewModel.addToQueue(track) },
                                onToggleDownload = if (track.id.source != "local") {
                                    { viewModel.toggleTrackDownload(track) }
                                } else {
                                    null
                                },
                            )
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
                    onClick = {
                        viewModel.createPlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") }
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$count songs",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onPlayAll, shape = CircleShape) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel)
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction, shape = CircleShape) {
                    Text(actionLabel)
                }
            }
        }
    }
}
