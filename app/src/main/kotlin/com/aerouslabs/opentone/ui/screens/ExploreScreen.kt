package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.BuildConfig
import com.aerouslabs.opentone.R
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.ExploreViewModel

private data class HomeArtistChip(
    val name: String,
    val artistId: String?,
    val imageUrl: String?,
    val sampleTrack: Track?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpenDetail: (DetailKind, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenAlbums: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current

    var menuSheetOpen by rememberSaveable { mutableStateOf(false) }
    var showAllPopular by rememberSaveable { mutableStateOf(false) }
    var showArtistsInfoDialog by rememberSaveable { mutableStateOf(false) }
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }
    var activeMenuTrack by remember { mutableStateOf<Track?>(null) }
    var newPlaylistTitle by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val rootBg = when {
        palette.isBlackGlass -> Color(0xFF000000)
        palette.isDark -> Color(0xFF08121E)
        else -> Color(0xFFF6F8FA)
    }

    // Recent vinyls drawn from user's listening history first, hydrated with featured/local fallback when empty
    val recentVinylTracks = remember(uiState.recentHistory, uiState.featuredTracks, uiState.localTracks) {
        val fromHistory = uiState.recentHistory
            .asSequence()
            .map { it.track }
            .distinctBy { it.id.value }
            .toList()
        val combined = if (fromHistory.isNotEmpty()) {
            fromHistory + uiState.featuredTracks.filter { ft -> fromHistory.none { it.id == ft.id } }
        } else {
            uiState.featuredTracks.ifEmpty { uiState.localTracks }
        }
        combined.take(10)
    }

    // Favorite Artists row: saved favorite artists + catalog artists with resolved artist portraits & crisp monogram initial fallbacks
    val artistChips = remember(
        uiState.favoriteArtists,
        uiState.artistImages,
        uiState.featuredTracks,
        uiState.recentHistory,
    ) {
        val catalogTracks = (uiState.recentHistory.map { it.track } + uiState.featuredTracks)
            .distinctBy { it.id.value }
        val byLower = linkedMapOf<String, HomeArtistChip>()

        fun addChip(name: String, artistId: String?, track: Track?) {
            val clean = name.trim()
            if (clean.isEmpty()) return
            val key = clean.lowercase()
            if (key in byLower) return
            // Only use real resolved artist portraits here so album posters don't disguise artists
            val img = uiState.artistImages[key]
            byLower[key] = HomeArtistChip(
                name = clean,
                artistId = artistId,
                imageUrl = img,
                sampleTrack = track ?: catalogTracks.firstOrNull { it.artistLine.contains(clean, ignoreCase = true) },
            )
        }

        uiState.favoriteArtists.forEach { fav ->
            val matchedTrack = catalogTracks.firstOrNull { t ->
                t.artists.any { it.name.equals(fav, ignoreCase = true) } || t.artistLine.contains(fav, ignoreCase = true)
            }
            val artistId = matchedTrack?.artists?.firstOrNull { it.name.contains(fav, ignoreCase = true) }?.id?.value
            addChip(fav, artistId, matchedTrack)
        }
        catalogTracks.forEach { t ->
            t.artists.forEach { art ->
                addChip(art.name, art.id?.value, t)
            }
        }
        byLower.values.take(12).toList()
    }

    val popularGridTracks = remember(uiState.featuredTracks, uiState.localTracks, showAllPopular) {
        val pool = uiState.featuredTracks.ifEmpty { uiState.localTracks }
        if (showAllPopular) pool.take(12) else pool.take(6)
    }
    val popularRows = remember(popularGridTracks) { popularGridTracks.chunked(3) }

    fun shareTrack(track: Track) {
        val share = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Listen to ${track.title} by ${track.artistLine} on OpenTone")
        context.startActivity(Intent.createChooser(share, "Share track"))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(rootBg),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 148.dp),
        ) {
            // Minimal header matching 1000010650.png: dark-adaptive brand mark + read-only DP on left, BOTH Settings gear & menu side-by-side on right
            item(key = "home_top_bar") {
                HomeTopBar(
                    profileName = uiState.profileName,
                    profileAvatarPath = uiState.profileAvatarPath,
                    incognitoMode = uiState.incognitoMode,
                    onProfileClick = onOpenJournal,
                    onMenuClick = { menuSheetOpen = true },
                    onSettingsClick = onOpenSettings,
                )
            }

            // Shelf 1: Your recent Vinyls matching 1000010650.png proportions & shelf ledge
            item(key = "recent_vinyls_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your recent Vinyls",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (uiState.recentHistory.isNotEmpty()) {
                        Text(
                            text = "Journal",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenJournal)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (recentVinylTracks.isNotEmpty()) {
                item(key = "recent_vinyls_shelf") {
                    RecentVinylsShelf(
                        tracks = recentVinylTracks,
                        playingTrackId = uiState.playingTrackId,
                        isPlaying = uiState.isPlaying,
                        reduceMotion = reduceMotion,
                        onTrackClick = { track -> viewModel.onTrackPlayClick(track, recentVinylTracks) },
                        onTrackLongMenu = { track -> activeMenuTrack = track },
                    )
                }
            } else if (uiState.isLoading) {
                item(key = "recent_vinyls_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = palette.primary)
                    }
                }
            }

            // Shelf 2: Favorite Artists circular row (replacing "What the world is listening")
            if (artistChips.isNotEmpty()) {
                item(key = "favorite_artists_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Favorite Artists",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            onClick = { showArtistsInfoDialog = true },
                            shape = CircleShape,
                            color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White,
                            border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.size(26.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About favorite artists",
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }

                item(key = "favorite_artists_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(artistChips, key = { "fav_artist_${it.name}" }) { chip ->
                            Column(
                                modifier = Modifier
                                    .width(68.dp)
                                    .bouncyPress(pressedScale = 0.92f) {
                                        val target = if (!chip.artistId.isNullOrBlank()) {
                                            "${chip.artistId}||${chip.name}"
                                        } else {
                                            "name:${chip.name}"
                                        }
                                        onOpenDetail(DetailKind.ARTIST, target)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (palette.isDark) Color(0xFF132234) else Color.White,
                                    shadowElevation = if (palette.isDark) 2.dp else 5.dp,
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.White,
                                    ),
                                    modifier = Modifier.size(62.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(3.dp)) {
                                        ArtistPortraitAvatar(
                                            name = chip.name,
                                            imageUrl = chip.imageUrl,
                                            size = 56.dp,
                                        )
                                    }
                                }
                                Text(
                                    text = chip.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Shelf 3: Compact Popular Today 3-column grid matching 1000010650.png
            if (popularRows.isNotEmpty()) {
                item(key = "popular_today_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Popular Today",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = palette.onBackground,
                        )
                        if (uiState.featuredTracks.size > 6) {
                            Text(
                                text = if (showAllPopular) "show less" else "view all",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showAllPopular = !showAllPopular }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                itemsIndexed(popularRows, key = { idx, row -> "pop_row_${idx}_${row.firstOrNull()?.id?.value.orEmpty()}" }) { _, rowTracks ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        for (col in 0 until 3) {
                            val track = rowTracks.getOrNull(col)
                            if (track != null) {
                                PopularTodayGridCard(
                                    track = track,
                                    isCurrent = uiState.playingTrackId == track.id.value,
                                    isPlaying = uiState.isPlaying && uiState.playingTrackId == track.id.value,
                                    onClick = { viewModel.onTrackPlayClick(track, popularGridTracks) },
                                    onLongClick = { activeMenuTrack = track },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Shelf 4: Compact Shortcuts row matching 1000010650.png proportions
            item(key = "shortcuts_header") {
                Text(
                    text = "Shortcuts",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = palette.onBackground,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
                )
            }

            item(key = "shortcuts_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    item(key = "sc_downloads") {
                        HomeShortcutCard(
                            title = "Downloads",
                            subtitle = if (uiState.downloadedIds.isEmpty()) "Save offline" else "${uiState.downloadedIds.size} saved",
                            icon = Icons.Rounded.LibraryMusic,
                            containerColor = palette.surface,
                            contentColor = palette.onSurface,
                            badgeColor = Color(0xFF0CA396),
                            onClick = onOpenLibrary,
                        )
                    }
                    item(key = "sc_journal") {
                        HomeShortcutCard(
                            title = "Journal",
                            subtitle = "Streak & heatmap",
                            icon = Icons.Rounded.History,
                            containerColor = Color(0xFF0CA396),
                            contentColor = Color.White,
                            badgeColor = Color(0xFF0B1A2E),
                            onClick = onOpenJournal,
                        )
                    }
                    item(key = "sc_equalizer") {
                        HomeShortcutCard(
                            title = "Equalizer",
                            subtitle = "Bass & acoustics",
                            icon = Icons.Rounded.Equalizer,
                            containerColor = Color(0xFF0B1A2E),
                            contentColor = Color.White,
                            badgeColor = Color(0xFF0CA396),
                            onClick = onOpenEqualizer,
                        )
                    }
                    item(key = "sc_private") {
                        HomeShortcutCard(
                            title = "Private Mode",
                            subtitle = if (uiState.incognitoMode) "Active now" else "Pause history",
                            icon = Icons.Rounded.VisibilityOff,
                            containerColor = if (uiState.incognitoMode) Color(0xFF143547) else palette.surface,
                            contentColor = if (uiState.incognitoMode) Color.White else palette.onSurface,
                            badgeColor = if (uiState.incognitoMode) Color(0xFF2ED3C4) else Color(0xFF0B1A2E),
                            onClick = viewModel::toggleIncognito,
                        )
                    }
                }
            }
        }
    }

    GlassMenuSheet(
        visible = menuSheetOpen,
        onDismiss = { menuSheetOpen = false },
        title = when {
            uiState.incognitoMode -> "Private Session"
            !uiState.profileName.isNullOrBlank() -> "Welcome back, ${uiState.profileName}"
            else -> "OpenTone ${BuildConfig.VERSION_NAME}"
        },
        subtitle = if (uiState.incognitoMode) {
            "Listening history & personal stats paused"
        } else {
            "Channel: ${BuildConfig.RELEASE_CHANNEL} · Aerous Labs"
        },
        actions = listOf(
            GlassMenuAction(
                label = if (uiState.incognitoMode) "Turn off Private Mode" else "Turn on Private Mode",
                subtitle = if (uiState.incognitoMode) "Resume saving listening history & recs" else "Pause journal & recommendation history",
                icon = Icons.Rounded.VisibilityOff,
                tint = if (uiState.incognitoMode) palette.primary else null,
                onClick = viewModel::toggleIncognito,
            ),
            GlassMenuAction(
                label = "Albums",
                subtitle = "Curated album shelf & popular tracks",
                icon = Icons.Rounded.Album,
                onClick = onOpenAlbums,
            ),
            GlassMenuAction(
                label = "Listening Journal",
                subtitle = "Activity heatmap & recent plays",
                icon = Icons.Rounded.History,
                onClick = onOpenJournal,
            ),
            GlassMenuAction(
                label = "Refresh Feed",
                subtitle = "Reload vinyls & popular songs",
                icon = Icons.Rounded.Refresh,
                onClick = viewModel::refresh,
            ),
            GlassMenuAction(
                label = "Equalizer",
                subtitle = "Bass boost & sound profile",
                icon = Icons.Rounded.Equalizer,
                onClick = onOpenEqualizer,
            ),
            GlassMenuAction(
                label = "Settings & Profile DP",
                subtitle = "Appearance, profile photo, lyrics & audio",
                icon = Icons.Rounded.Settings,
                onClick = onOpenSettings,
            ),
            GlassMenuAction(
                label = "About OpenTone",
                subtitle = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.RELEASE_CHANNEL}",
                icon = Icons.Rounded.Info,
                onClick = onOpenAbout,
            ),
        ),
    )

    val menuTrack = activeMenuTrack
    val menuTrackLiked = menuTrack != null && menuTrack.id.value in uiState.likedIds
    val menuTrackDownloaded = menuTrack != null && menuTrack.id.value in uiState.downloadedIds
    val menuTrackDownloading = menuTrack != null && menuTrack.id.value in uiState.downloadingIds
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
                GlassMenuAction("Add to playlist", Icons.AutoMirrored.Rounded.PlaylistAdd, onClick = { playlistTargetTrack = menuTrack }),
                GlassMenuAction(
                    label = if (menuTrackLiked) "Remove from liked" else "Like song",
                    icon = if (menuTrackLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    onClick = { viewModel.toggleLike(menuTrack) },
                ),
                GlassMenuAction(
                    label = when {
                        menuTrackDownloaded -> "Remove offline copy"
                        menuTrackDownloading -> "Cancel download"
                        else -> "Keep offline"
                    },
                    icon = if (menuTrackDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    onClick = { viewModel.toggleDownload(menuTrack) },
                ),
                GlassMenuAction("Share song", Icons.Rounded.Share, onClick = { shareTrack(menuTrack) }),
            )
        },
    )

    if (showArtistsInfoDialog) {
        GlassDialog(
            onDismissRequest = { showArtistsInfoDialog = false },
            title = "Favorite Artists",
            subtitle = "Tailored portraits from your saved artists and active catalog picks.",
            confirmButton = {
                TextButton(onClick = { showArtistsInfoDialog = false }) { Text("Got it") }
            },
        ) {
            Text(
                text = "Tap any artist circle to explore their music, or manage preferences inside Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceVariant,
            )
        }
    }

    val targetTrack = playlistTargetTrack
    if (targetTrack != null) {
        GlassDialog(
            onDismissRequest = {
                playlistTargetTrack = null
                newPlaylistTitle = ""
            },
            title = "Add to playlist",
            subtitle = targetTrack.title,
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistTitle.isNotBlank()) {
                        viewModel.createPlaylistAndAdd(newPlaylistTitle, targetTrack)
                        newPlaylistTitle = ""
                    }
                    playlistTargetTrack = null
                }) { Text(if (newPlaylistTitle.isNotBlank()) "Create & Add" else "Done") }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newPlaylistTitle,
                    onValueChange = { newPlaylistTitle = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = palette.primary,
                    modifier = Modifier
                        .size(44.dp)
                        .bouncyPress {
                            if (newPlaylistTitle.isNotBlank()) {
                                viewModel.createPlaylistAndAdd(newPlaylistTitle, targetTrack)
                                newPlaylistTitle = ""
                                playlistTargetTrack = null
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = Color.White)
                    }
                }
            }

            if (uiState.playlists.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(uiState.playlists, key = { it.id }) { pl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyPress(pressedScale = 0.97f) {
                                    viewModel.addTrackToPlaylist(pl.id, targetTrack)
                                    playlistTargetTrack = null
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pl.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
private fun HomeTopBar(
    profileName: String?,
    profileAvatarPath: String?,
    incognitoMode: Boolean,
    onProfileClick: () -> Unit,
    onMenuClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val pillBg = if (palette.isDark) Color(0xFF132234) else Color.White
    val pillBorder = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF0B1A2E).copy(alpha = 0.08f)
    val logoSurfaceBg = if (palette.isDark) Color(0xFF0E1D2D) else Color(0xFFF3F8FB)
    val logoRimColor = if (palette.isDark) Color(0xFF2ED3C4).copy(alpha = 0.24f) else Color(0xFF0CA396).copy(alpha = 0.28f)
    val logoOuterNavy = if (palette.isDark) Color(0xFFDCEAF6) else Color(0xFF0B1A2E)
    val logoInnerTeal = if (palette.isDark) Color(0xFF2ED3C4) else Color(0xFF0CA396)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Dark-adaptive brand mark + read-only user DP avatar & greeting (zero DP picker triggers, no Search, no Quick Mix)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = logoSurfaceBg,
                border = BorderStroke(1.dp, logoRimColor),
                shadowElevation = if (palette.isDark) 2.dp else 4.dp,
                modifier = Modifier
                    .size(36.dp)
                    .bouncyPress(pressedScale = 0.92f, onClick = onMenuClick),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    OpenToneBrandLogo(
                        navyColor = logoOuterNavy,
                        tealColor = logoInnerTeal,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.bouncyPress(pressedScale = 0.96f, onClick = onProfileClick),
            ) {
                UserProfileAvatar(
                    avatarPath = profileAvatarPath,
                    profileName = profileName,
                    incognitoMode = incognitoMode,
                    size = 34.dp,
                )
                Text(
                    text = when {
                        incognitoMode -> "Private Session"
                        !profileName.isNullOrBlank() -> "Hi, $profileName"
                        else -> "OpenTone"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (incognitoMode) palette.primary else palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Direct Settings gear and Overflow Menu side-by-side
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onSettingsClick,
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                shadowElevation = if (palette.isDark) 2.dp else 5.dp,
                modifier = Modifier
                    .size(38.dp)
                    .bouncyPress(pressedScale = 0.92f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = palette.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Surface(
                onClick = onMenuClick,
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                shadowElevation = if (palette.isDark) 2.dp else 5.dp,
                modifier = Modifier
                    .size(38.dp)
                    .bouncyPress(pressedScale = 0.92f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Menu",
                        tint = palette.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentVinylsShelf(
    tracks: List<Track>,
    playingTrackId: String?,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    onTrackClick: (Track) -> Unit,
    onTrackLongMenu: (Track) -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val shelfBg = when {
        palette.isBlackGlass -> Color(0xFF0D111A)
        palette.isDark -> Color(0xFF102030)
        else -> Color.White
    }
    val shelfRim = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0B1A2E).copy(alpha = 0.08f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Standing vinyl sleeves seated cleanly onto the white/elevated shelf ledge matching 1000010650.png
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = shelfBg,
                shadowElevation = if (palette.isDark) 2.dp else 10.dp,
                border = BorderStroke(0.75.dp, shelfRim),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .align(Alignment.BottomCenter),
            ) {}

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                items(tracks, key = { "vinyl_${it.id.value}" }) { track ->
                    val isCurrent = playingTrackId == track.id.value
                    val vinylSpin = if (isCurrent && isPlaying && !reduceMotion) {
                        val inf = rememberInfiniteTransition(label = "shelfSpin_${track.id.value}")
                        inf.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
                            label = "spin",
                        ).value
                    } else {
                        0f
                    }
                    val peekOffsetDp by animateFloatAsState(
                        targetValue = if (isCurrent && isPlaying) 44f else 34f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                        label = "vinylPeek_${track.id.value}",
                    )

                    Column(
                        modifier = Modifier
                            .width(160.dp)
                            .combinedClickable(
                                onClick = { onTrackClick(track) },
                                onLongClick = { onTrackLongMenu(track) },
                            ),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(160.dp)
                                .height(120.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .size(108.dp)
                                    .offset(x = peekOffsetDp.dp)
                                    .graphicsLayer { rotationZ = vinylSpin },
                            ) {
                                drawCircle(color = Color(0xFF0B1A2E))
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.10f),
                                    radius = size.minDimension * 0.42f,
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                                drawCircle(
                                    color = Color(0xFF0CA396).copy(alpha = 0.45f),
                                    radius = size.minDimension * 0.30f,
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                                drawCircle(color = Color(0xFF0CA396), radius = 14.dp.toPx())
                                drawCircle(color = Color(0xFF0B1A2E), radius = 4.dp.toPx())
                            }

                            Box(
                                modifier = Modifier
                                    .size(118.dp)
                                    .shadow(
                                        elevation = if (palette.isDark) 6.dp else 12.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        clip = false,
                                    ),
                            ) {
                                TrackArtwork(
                                    artwork = track.artwork,
                                    contentDescription = track.title,
                                    size = 118.dp,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                if (isCurrent) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF0CA396),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isCurrent) Color(0xFF0CA396) else palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PopularTodayGridCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    Column(
        modifier = modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surface,
            shadowElevation = if (palette.isDark) 2.dp else 6.dp,
            border = if (isCurrent) {
                BorderStroke(1.8.dp, Color(0xFF0CA396))
            } else {
                BorderStroke(0.75.dp, palette.outlineVariant.copy(alpha = 0.42f))
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                TrackArtwork(
                    artwork = track.artwork,
                    contentDescription = track.title,
                    size = 112.dp,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxSize(),
                )
                if (isCurrent) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0CA396),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = track.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isCurrent) Color(0xFF0CA396) else palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    badgeColor: Color,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (palette.isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF0B1A2E).copy(alpha = 0.06f),
        ),
        shadowElevation = if (palette.isDark) 2.dp else 5.dp,
        modifier = Modifier
            .width(120.dp)
            .height(92.dp)
            .bouncyPress(pressedScale = 0.94f, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start,
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
