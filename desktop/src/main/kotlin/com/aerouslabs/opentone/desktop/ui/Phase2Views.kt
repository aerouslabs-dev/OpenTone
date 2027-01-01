package com.aerouslabs.opentone.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.desktop.state.DesktopLyricsState
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopUiState
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.desktop.theme.sanitizeDisplayText
import javax.swing.JFileChooser

private enum class LibraryTab(val label: String) {
    LIKED("Liked Songs"),
    PLAYLISTS("Playlists"),
    DOWNLOADS("Downloads"),
    LOCAL("Local Files"),
}

@Composable
fun DesktopLibraryView(
    ui: DesktopUiState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    var tab by remember { mutableStateOf(LibraryTab.LIKED) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var renamingPlaylistId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var addSongForPlaylistId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header + Tab Pills inside glass surfaces so title is never clipped/camouflaged
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpenToneGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text("Library", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                    Text(
                        "${ui.likedTracks.size} liked · ${ui.playlists.size} playlists · ${ui.downloads.size} downloads · ${ui.localTracks.size} local",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
            OpenToneGlassCard(shape = CircleShape) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LibraryTab.entries.forEach { t ->
                        val active = tab == t
                        Surface(
                            shape = CircleShape,
                            color = if (active) palette.primary else Color.Transparent,
                            modifier = Modifier
                                .desktopBouncyPress()
                                .clip(CircleShape)
                                .clickable { tab = t },
                        ) {
                            Text(
                                text = t.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) palette.onPrimary else palette.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        OpenToneGlassCard(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
        ) {
            when (tab) {
                LibraryTab.LIKED -> {
                    val tracks = remember(ui.likedTracks) { ui.likedTracks.map { it.toTrack() } }
                    if (tracks.isEmpty()) {
                        EmptyLibraryState(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = "No Liked Songs Yet",
                            subtitle = "Tap the heart icon on Now Playing to save your favorite tracks.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Liked Songs (${tracks.size})", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                                    Button(
                                        onClick = { controller.playTrack(tracks.first(), tracks) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Play All")
                                    }
                                }
                            }
                            items(tracks, key = { it.id.value }) { track ->
                                LibraryTrackRow(
                                    track = track,
                                    isCurrent = ui.currentTrack?.id == track.id,
                                    isLiked = true,
                                    onPlay = { controller.playTrack(track, tracks) },
                                    onToggleLike = { controller.toggleLike(track) },
                                )
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    val selected = ui.playlists.firstOrNull { it.id == selectedPlaylistId }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                singleLine = true,
                                placeholder = { Text("New playlist name...") },
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.primary,
                                    unfocusedBorderColor = palette.outlineVariant,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    if (newPlaylistName.isNotBlank()) {
                                        controller.createPlaylist(newPlaylistName)
                                        newPlaylistName = ""
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                modifier = Modifier.desktopBouncyPress(),
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create")
                            }
                        }

                        if (ui.playlists.isEmpty()) {
                            EmptyLibraryState(
                                icon = Icons.Rounded.LibraryMusic,
                                title = "No Playlists Yet",
                                subtitle = "Create a local playlist above and add songs from Now Playing or Queue.",
                            )
                        } else {
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                LazyColumn(
                                    modifier = Modifier.weight(0.42f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(ui.playlists, key = { it.id }) { pl ->
                                        val isSel = selected?.id == pl.id
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSel) palette.primaryContainer else palette.surfaceContainer,
                                            border = BorderStroke(1.dp, if (isSel) palette.primary else palette.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .desktopBouncyPress()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { selectedPlaylistId = pl.id },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${pl.tracks.size} songs", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        renamingPlaylistId = pl.id
                                                        renameDraft = pl.name
                                                    },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(Icons.Rounded.Edit, "Rename", tint = palette.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(onClick = { controller.deletePlaylist(pl.id) }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = palette.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.surfaceContainerLow,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
                                ) {
                                    if (selected == null) {
                                        EmptyLibraryState(
                                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                            title = "Select a Playlist",
                                            subtitle = "Pick a playlist on the left to view or play its tracks.",
                                        )
                                    } else {
                                        val plTracks = selected.tracks.map { it.toTrack() }
                                        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(selected.name, style = MaterialTheme.typography.titleMedium, color = palette.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { addSongForPlaylistId = selected.id },
                                                        shape = CircleShape,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                                                    ) {
                                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Add Song")
                                                    }
                                                    if (plTracks.isNotEmpty()) {
                                                        Button(
                                                            onClick = { controller.playTrack(plTracks.first(), plTracks) },
                                                            shape = CircleShape,
                                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                                        ) { Text("Play") }
                                                    }
                                                }
                                            }
                                            if (plTracks.isEmpty()) {
                                                EmptyLibraryState(Icons.Rounded.MusicNote, "Empty Playlist", "Click Add Song above to add tracks from Liked, Queue, Downloads, or Local Files.")
                                            } else {
                                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    items(plTracks, key = { it.id.value }) { track ->
                                                        LibraryTrackRow(
                                                            track = track,
                                                            isCurrent = ui.currentTrack?.id == track.id,
                                                            isLiked = ui.likedTracks.any { it.id == track.id.value },
                                                            onPlay = { controller.playTrack(track, plTracks) },
                                                            onToggleLike = { controller.toggleLike(track) },
                                                            onRemove = { controller.removeTrackFromPlaylist(selected.id, track.id.value) },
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

                LibraryTab.DOWNLOADS -> DesktopDownloadsSection(ui, controller)

                LibraryTab.LOCAL -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Local Music Folders", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                                Text(
                                    if (ui.localFolders.isEmpty()) "Add a folder containing MP3, FLAC, WAV, OGG, or M4A files."
                                    else "${ui.localFolders.size} folder(s) · ${ui.localTracks.size} tracks found",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val dir = pickLocalMusicFolder()
                                        if (dir != null) controller.addLocalFolder(dir)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    modifier = Modifier.desktopBouncyPress(),
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Folder")
                                }
                                IconButton(onClick = controller::rescanLocalFolders) {
                                    Icon(Icons.Rounded.Refresh, "Rescan", tint = palette.onSurface)
                                }
                            }
                        }

                        if (ui.localTracks.isEmpty()) {
                            EmptyLibraryState(
                                icon = Icons.Rounded.FolderOpen,
                                title = "No Local Tracks Found",
                                subtitle = "Click Add Folder to scan your PC music library.",
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ui.localTracks, key = { it.id.value }) { track ->
                                    LibraryTrackRow(
                                        track = track,
                                        isCurrent = ui.currentTrack?.id == track.id,
                                        isLiked = ui.likedTracks.any { it.id == track.id.value },
                                        onPlay = { controller.playTrack(track, ui.localTracks) },
                                        onToggleLike = { controller.toggleLike(track) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Rename Playlist Dialog
    if (renamingPlaylistId != null) {
        val targetId = renamingPlaylistId!!
        AlertDialog(
            onDismissRequest = { renamingPlaylistId = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Playlist name") },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.renamePlaylist(targetId, renameDraft)
                        renamingPlaylistId = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingPlaylistId = null }) { Text("Cancel") }
            },
        )
    }

    // Add Song to Playlist Dialog
    if (addSongForPlaylistId != null) {
        val targetId = addSongForPlaylistId!!
        val candidates = remember(ui.currentTrack, ui.queue, ui.likedTracks, ui.downloads, ui.localTracks) {
            buildList {
                ui.currentTrack?.let(::add)
                addAll(ui.queue)
                addAll(ui.likedTracks.map { it.toTrack() })
                addAll(ui.downloads.map { it.toTrack() })
                addAll(ui.localTracks)
            }.distinctBy { it.id.value }
        }
        AlertDialog(
            onDismissRequest = { addSongForPlaylistId = null },
            title = { Text("Add Songs to Playlist") },
            text = {
                if (candidates.isEmpty()) {
                    Text("No songs available yet. Play or like a song first.")
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.id.value }) { track ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        controller.addTrackToPlaylist(targetId, track)
                                        addSongForPlaylistId = null
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sanitizeDisplayText(track.title), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(sanitizeDisplayText(track.artists.joinToString(", ") { it.name }).ifBlank { "Unknown Artist" }, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, maxLines = 1)
                                    }
                                    Icon(Icons.Rounded.Add, "Add", tint = palette.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addSongForPlaylistId = null }) { Text("Done") }
            },
        )
    }
}

@Composable
fun DesktopQueueView(
    ui: DesktopUiState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OpenToneGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text("Queue", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                    Text("${ui.queue.size} track(s) in queue", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                }
            }
            if (ui.queue.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = controller::shuffleQueue,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                    Button(
                        onClick = controller::clearQueue,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.error),
                    ) { Text("Clear") }
                }
            }
        }

        OpenToneGlassCard(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
        ) {
            if (ui.queue.isEmpty()) {
                EmptyLibraryState(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = "Queue Is Empty",
                    subtitle = "Play any song or album from Home, Search, or Library to build your Up Next queue.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(ui.queue, key = { idx, t -> "${idx}_${t.id.value}" }) { idx, track ->
                        val isCurrent = idx == ui.currentIndex
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) palette.primaryContainer else palette.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isCurrent) palette.primary else palette.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .desktopBouncyPress()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { controller.playTrack(track, ui.queue) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isCurrent) palette.primary else palette.onSurfaceVariant,
                                    modifier = Modifier.width(24.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, maxLines = 1)
                                }
                                IconButton(onClick = { controller.moveQueueItem(idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move Up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { controller.moveQueueItem(idx, idx + 1) }, enabled = idx < ui.queue.lastIndex, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move Down", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { controller.removeFromQueue(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, "Remove", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopLyricsPanelContent(
    lyricsState: DesktopLyricsState,
    positionMs: Long,
    syncEnabled: Boolean,
    trackTitle: String,
    onSeekMs: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val listState = rememberLazyListState()

    when (lyricsState) {
        DesktopLyricsState.Idle, DesktopLyricsState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = palette.primary, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    Text("Fetching lyrics for $trackTitle...", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
                }
            }
        }

        is DesktopLyricsState.Found -> {
            when (val lyrics = lyricsState.lyrics) {
                is Lyrics.Synced -> {
                    val activeIndex = remember(lyrics.lines, positionMs) {
                        lyrics.lines.indexOfLast { it.startMs <= positionMs + 150L }.coerceAtLeast(0)
                    }
                    LaunchedEffect(activeIndex, syncEnabled) {
                        if (syncEnabled && activeIndex in lyrics.lines.indices) {
                            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                        }
                    }
                    Column(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            itemsIndexed(lyrics.lines) { idx, line ->
                                val active = idx == activeIndex
                                Text(
                                    text = line.text.ifBlank { "♪" },
                                    style = if (active) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyLarge,
                                    color = if (active) palette.primary else palette.onSurfaceVariant.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSeekMs(line.startMs) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (lyricsState.creditName.isNotBlank()) {
                            HorizontalDivider(color = palette.outlineVariant)
                            Text(
                                text = "Source: ${lyricsState.creditName}" + if (lyrics.estimated) " (estimated timing)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }

                is Lyrics.Plain -> {
                    Column(Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(lyrics.lines) { line ->
                                Text(line.ifBlank { " " }, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                            }
                        }
                        if (lyricsState.creditName.isNotBlank()) {
                            HorizontalDivider(color = palette.outlineVariant)
                            Text("Source: ${lyricsState.creditName}", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }

                Lyrics.Instrumental -> {
                    EmptyLibraryState(Icons.Rounded.Lyrics, "Instrumental", "This track is marked as instrumental.")
                }
            }
        }

        is DesktopLyricsState.Unavailable -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Lyrics, null, tint = palette.onSurfaceVariant, modifier = Modifier.size(34.dp))
                    Text(lyricsState.message, style = MaterialTheme.typography.bodyLarge, color = palette.onSurfaceVariant, textAlign = TextAlign.Center)
                    Button(
                        onClick = onRetry,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                    ) { Text("Retry") }
                }
            }
        }
    }
}

@Composable
private fun LibraryTrackRow(
    track: Track,
    isCurrent: Boolean,
    isLiked: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    val palette = LocalOpenTonePalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isCurrent -> palette.primaryContainer
            hovered -> palette.surfaceContainerHigh
            else -> palette.surfaceContainerLow
        },
        border = BorderStroke(1.dp, if (isCurrent) palette.primary else palette.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .desktopBouncyPress(interaction)
            .hoverable(interaction)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onPlay),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceContainer, modifier = Modifier.size(42.dp)) {
                val art = track.artwork.url(120)
                if (art != null) {
                    AsyncImage(model = art, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, tint = palette.primary)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(sanitizeDisplayText(track.title), style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sanitizeDisplayText(track.artists.joinToString(", ") { it.name }).ifBlank { "Unknown Artist" }, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, maxLines = 1)
            }
            IconButton(onClick = onToggleLike, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) palette.primary else palette.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove from playlist", tint = palette.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    val palette = LocalOpenTonePalette.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(shape = CircleShape, color = palette.surfaceContainer, modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = palette.primary, modifier = Modifier.size(26.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

private fun pickLocalMusicFolder(): String? = runCatching {
    val chooser = JFileChooser().apply {
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        dialogTitle = "Select Music Folder"
    }
    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
        chooser.selectedFile?.absolutePath
    } else {
        null
    }
}.getOrNull()
