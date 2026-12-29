package com.aerouslabs.opentone.ui.screens

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.logoScrollToTop
import com.aerouslabs.opentone.core.designsystem.motion.rememberShouldAnimateLooping
import com.aerouslabs.opentone.core.designsystem.motion.staggeredEntrance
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.BuildConfig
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
    wrappedYear: Int? = null,
    onOpenWrapped: () -> Unit = {},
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
    var firstLoadStaggered by rememberSaveable { mutableStateOf(true) }
    val listState = rememberLazyListState()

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

    val popularTracks = remember(uiState.featuredTracks, uiState.localTracks, showAllPopular) {
        val pool = uiState.featuredTracks.ifEmpty { uiState.localTracks }
        if (showAllPopular) pool.take(12) else pool.take(5)
    }

    androidx.compose.runtime.LaunchedEffect(popularTracks.isNotEmpty()) {
        if (popularTracks.isNotEmpty() && firstLoadStaggered) {
            kotlinx.coroutines.delay(500L)
            firstLoadStaggered = false
        }
    }

    fun shareTrack(track: Track) {
        val share = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Listen to ${track.title} by ${track.artistLine} on OpenTone")
        context.startActivity(Intent.createChooser(share, "Share track"))
    }

    val headerParallax = remember(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0) -(listState.firstVisibleItemScrollOffset * 0.22f) else -120f
    }
    val logoScrollModifier = Modifier.logoScrollToTop(listState = listState)

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && recentVinylTracks.isNotEmpty(),
        onRefresh = viewModel::refresh,
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DriftingAmbientBlobs(intensity = 0.65f)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 160.dp),
            ) {
                // Teal rounded-bottom header + overlapping "Your recent Vinyls" cards matching the v6.4 concept
                item(key = "home_hero_header") {
                    HomeTealHeroSection(
                        profileName = uiState.profileName,
                        profileAvatarPath = uiState.profileAvatarPath,
                        incognitoMode = uiState.incognitoMode,
                        tracks = recentVinylTracks,
                        isLoading = uiState.isLoading,
                        playingTrackId = uiState.playingTrackId,
                        isPlaying = uiState.isPlaying,
                        reduceMotion = reduceMotion,
                        hasHistory = uiState.recentHistory.isNotEmpty(),
                        parallaxOffset = headerParallax,
                        logoModifier = logoScrollModifier,
                        onProfileClick = onOpenJournal,
                        onSettingsClick = onOpenSettings,
                        onMenuClick = { menuSheetOpen = true },
                        onJournalClick = onOpenJournal,
                        onTrackClick = { track -> viewModel.onTrackPlayClick(track, recentVinylTracks) },
                        onTrackLongMenu = { track -> activeMenuTrack = track },
                    )
                }

            // Seasonal OpenTone Wrapped Banner (5 Dec – 10 Jan inclusive only)
            if (wrappedYear != null) {
                item(key = "wrapped_banner") {
                    Surface(
                        onClick = onOpenWrapped,
                        shape = RoundedCornerShape(22.dp),
                        color = palette.darkPanel,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.50f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .bouncyPress(pressedScale = 0.96f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OpenToneBrandLogo(
                                navyColor = Color.White,
                                tealColor = palette.primary,
                                modifier = Modifier.size(34.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Your Wrapped $wrappedYear",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onDarkPanel,
                                )
                                Text(
                                    text = "Explore your real year in music",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onDarkPanel.copy(alpha = 0.78f),
                                )
                            }
                            Text(
                                text = "Open →",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary,
                            )
                        }
                    }
                }
            }

            // Favorite Artists circular row
            if (artistChips.isNotEmpty()) {
                item(key = "favorite_artists_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Favorite Artists",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { showArtistsInfoDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "About favorite artists",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                item(key = "favorite_artists_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(artistChips, key = { _, it -> "fav_artist_${it.name}" }) { idx, chip ->
                            Column(
                                modifier = Modifier
                                    .width(70.dp)
                                    .staggeredEntrance(index = idx, enabled = firstLoadStaggered)
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .bouncyPress(pressedScale = 0.92f) {
                                        val target = if (!chip.artistId.isNullOrBlank()) {
                                            "${chip.artistId}||${chip.name}"
                                        } else {
                                            "name:${chip.name}"
                                        }
                                        onOpenDetail(DetailKind.ARTIST, target)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.surface,
                                    shadowElevation = if (palette.isDark) 2.dp else 5.dp,
                                    border = BorderStroke(1.5.dp, palette.outlineVariant),
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(3.dp)) {
                                        ArtistPortraitAvatar(
                                            name = chip.name,
                                            imageUrl = chip.imageUrl,
                                            size = 58.dp,
                                        )
                                    }
                                }
                                Text(
                                    text = chip.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Popular Today clean song rows matching the concept rhythm
            if (popularTracks.isNotEmpty()) {
                item(key = "popular_today_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Popular Today",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (uiState.featuredTracks.size > 5) {
                            TextButton(
                                onClick = { showAllPopular = !showAllPopular },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Text(
                                    text = if (showAllPopular) "Show less" else "View all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (palette.isDark) palette.primary else palette.secondary,
                                )
                            }
                        }
                    }
                }

                itemsIndexed(popularTracks, key = { _, it -> "pop_row_${it.id.value}" }) { idx, track ->
                    val dlState = when {
                        track.id.value in uiState.downloadedIds -> TrackDownloadState.DOWNLOADED
                        track.id.value in uiState.downloadingIds -> TrackDownloadState.DOWNLOADING
                        else -> TrackDownloadState.NONE
                    }
                    OpenToneTrackRow(
                        track = track,
                        isCurrent = uiState.playingTrackId == track.id.value,
                        isPlaying = uiState.isPlaying && uiState.playingTrackId == track.id.value,
                        onPlayClick = { viewModel.onTrackPlayClick(track, popularTracks) },
                        isLiked = track.id.value in uiState.likedIds,
                        downloadState = dlState,
                        onAddToQueue = { viewModel.addToQueue(track) },
                        onPlayNext = { viewModel.playNext(track) },
                        onToggleLike = { viewModel.toggleLike(track) },
                        onToggleDownload = { viewModel.toggleDownload(track) },
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .staggeredEntrance(index = idx, enabled = firstLoadStaggered),
                    )
                }
            }

            // Shortcuts row
            item(key = "shortcuts_header") {
                Text(
                    text = "Shortcuts",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onBackground,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
                )
            }

            item(key = "shortcuts_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "sc_downloads") {
                        HomeShortcutCard(
                            title = "Downloads",
                            subtitle = if (uiState.downloadedIds.isEmpty()) "Save offline" else "${uiState.downloadedIds.size} saved",
                            icon = Icons.Rounded.LibraryMusic,
                            containerColor = palette.surface,
                            contentColor = palette.onSurface,
                            badgeColor = palette.primary,
                            badgeContentColor = palette.onPrimary,
                            onClick = onOpenLibrary,
                        )
                    }
                    item(key = "sc_journal") {
                        HomeShortcutCard(
                            title = "Journal",
                            subtitle = "Streak & heatmap",
                            icon = Icons.Rounded.History,
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                            badgeColor = palette.navyPanel,
                            badgeContentColor = palette.onNavyPanel,
                            onClick = onOpenJournal,
                        )
                    }
                    item(key = "sc_equalizer") {
                        HomeShortcutCard(
                            title = "Equalizer",
                            subtitle = "Bass & acoustics",
                            icon = Icons.Rounded.Equalizer,
                            containerColor = palette.navyPanel,
                            contentColor = palette.onNavyPanel,
                            badgeColor = palette.primary,
                            badgeContentColor = palette.onPrimary,
                            onClick = onOpenEqualizer,
                        )
                    }
                    item(key = "sc_private") {
                        HomeShortcutCard(
                            title = "Private Mode",
                            subtitle = if (uiState.incognitoMode) "Active now" else "Pause history",
                            icon = Icons.Rounded.VisibilityOff,
                            containerColor = if (uiState.incognitoMode) palette.primaryContainer else palette.surface,
                            contentColor = if (uiState.incognitoMode) palette.onPrimaryContainer else palette.onSurface,
                            badgeColor = palette.navyPanel,
                            badgeContentColor = palette.onNavyPanel,
                            onClick = viewModel::toggleIncognito,
                        )
                    }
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
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .size(48.dp)
                        .bouncyPress {
                            if (newPlaylistTitle.isNotBlank()) {
                                viewModel.createPlaylistAndAdd(newPlaylistTitle, targetTrack)
                                newPlaylistTitle = ""
                                playlistTargetTrack = null
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = palette.onPrimary)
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
                                .defaultMinSize(minHeight = 48.dp)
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
private fun HomeTealHeroSection(
    profileName: String?,
    profileAvatarPath: String?,
    incognitoMode: Boolean,
    tracks: List<Track>,
    isLoading: Boolean,
    playingTrackId: String?,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    hasHistory: Boolean,
    parallaxOffset: Float = 0f,
    logoModifier: Modifier = Modifier,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMenuClick: () -> Unit,
    onJournalClick: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackLongMenu: (Track) -> Unit,
) {
    val palette = LocalOpenTonePalette.current

    Box(modifier = Modifier.fillMaxWidth()) {
        // Teal rounded-bottom backdrop sitting behind top bar + upper half of Recent Vinyls cards
        Surface(
            color = palette.headerContainer,
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
                .padding(bottom = 76.dp)
                .graphicsLayer {
                    translationY = if (reduceMotion) 0f else parallaxOffset
                },
            shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        ) {}

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            HomeTopBar(
                profileName = profileName,
                profileAvatarPath = profileAvatarPath,
                incognitoMode = incognitoMode,
                logoModifier = logoModifier,
                onProfileClick = onProfileClick,
                onMenuClick = onMenuClick,
                onSettingsClick = onSettingsClick,
            )

            Spacer(Modifier.height(6.dp))

            // Vertical section label on left + overlapping "Your recent Vinyls" cards (NO stray strip below)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .width(44.dp)
                        .padding(start = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = if (hasHistory) onJournalClick else onMenuClick,
                        shape = CircleShape,
                        color = palette.headerBadgeContainer,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                            .size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Recent Vinyls",
                                tint = palette.onHeaderContainer,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }

                    VerticalSectionLabel(
                        text = "Your recent Vinyls",
                        color = palette.onHeaderContainer,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }

                if (tracks.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 4.dp, end = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(tracks, key = { "vinyl_card_${it.id.value}" }) { track ->
                            RecentVinylCard(
                                track = track,
                                isCurrent = playingTrackId == track.id.value,
                                isPlaying = isPlaying && playingTrackId == track.id.value,
                                reduceMotion = reduceMotion,
                                onClick = { onTrackClick(track) },
                                onLongClick = { onTrackLongMenu(track) },
                            )
                        }
                    }
                } else if (isLoading) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(210.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = palette.onHeaderContainer)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 20.dp)
                            .height(206.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Play any track to fill your recent Vinyls",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalSectionLabel(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(
            constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxHeight, maxHeight = constraints.maxWidth),
        )
        layout(placeable.height, placeable.width) {
            placeable.placeWithLayer(
                x = (placeable.height - placeable.width) / 2,
                y = (placeable.width - placeable.height) / 2,
            ) {
                rotationZ = -90f
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    profileName: String?,
    profileAvatarPath: String?,
    incognitoMode: Boolean,
    logoModifier: Modifier = Modifier,
    onProfileClick: () -> Unit,
    onMenuClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val badgeBg = palette.headerBadgeContainer

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .then(logoModifier),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.onHeaderContainer.copy(alpha = 0.2f)),
                    shadowElevation = if (palette.isDark) 2.dp else 4.dp,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        OpenToneBrandLogo(
                            navyColor = palette.logoOuter,
                            tealColor = palette.logoInner,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .bouncyPress(pressedScale = 0.96f, onClick = onProfileClick),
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
                        else -> "Hi, Listener"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onHeaderContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                onClick = onSettingsClick,
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(44.dp)
                    .bouncyPress(pressedScale = 0.92f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = palette.onHeaderContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Surface(
                onClick = onMenuClick,
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(44.dp)
                    .bouncyPress(pressedScale = 0.92f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Menu",
                        tint = palette.onHeaderContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentVinylCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val shouldAnimateSpin = rememberShouldAnimateLooping(isCurrent && isPlaying && !reduceMotion)
    val spinRotation = if (shouldAnimateSpin) {
        val inf = rememberInfiniteTransition(label = "vinylSpin_${track.id.value}")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "vinylAngle",
        ).value
    } else {
        0f
    }
    val playIconTint = if (palette.isDark) palette.primary else palette.secondary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.navyPanel,
        border = BorderStroke(
            width = if (isCurrent) 2.dp else 1.dp,
            color = if (isCurrent) palette.primary else palette.outlineVariant,
        ),
        shadowElevation = if (palette.isDark) 4.dp else 10.dp,
        modifier = Modifier
            .width(178.dp)
            .height(214.dp)
            .shadow(
                elevation = if (palette.isDark) 4.dp else 10.dp,
                shape = RoundedCornerShape(20.dp),
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TrackArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                size = 214.dp,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxSize(),
            )

            // Dark-navy bottom gradient scrim for legible white metadata
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.48f to Color.Transparent,
                            1.0f to palette.navyPanel.copy(alpha = 0.92f),
                        ),
                    ),
            )

            if (isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = palette.navyPanel.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, palette.primary),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(28.dp)
                        .graphicsLayer { rotationZ = spinRotation },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Active track",
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.onNavyPanel,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onNavyPanelMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Concept-style white/surface rounded-square play button with 48.dp touch target
                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .size(48.dp)
                        .bouncyPress(pressedScale = 0.90f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                            tint = playIconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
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
    badgeContentColor: Color,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, palette.outlineVariant),
        shadowElevation = if (palette.isDark) 2.dp else 5.dp,
        modifier = Modifier
            .width(128.dp)
            .height(96.dp)
            .bouncyPress(pressedScale = 0.94f, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start,
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = badgeContentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
