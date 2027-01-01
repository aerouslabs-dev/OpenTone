package com.aerouslabs.opentone.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.desktop.audio.EnginePlaybackState
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopScreen
import com.aerouslabs.opentone.desktop.state.DesktopUiState
import com.aerouslabs.opentone.desktop.theme.DesktopAccentColor
import com.aerouslabs.opentone.desktop.theme.DesktopThemeMode
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.desktop.theme.sanitizeDisplayText

private data class BrowseCategoryTile(
    val label: String,
    val query: String,
    val icon: ImageVector,
    val tint: Color,
)

private val TrendingChips = listOf(
    "Arijit Singh",
    "Atif Aslam",
    "Lofi Beats",
    "Bangla Hits",
    "Movie Songs",
    "K-pop",
)

private val CategoryTiles = listOf(
    BrowseCategoryTile("Songs", "Top Songs", Icons.Rounded.MusicNote, Color(0xFFFF6F61)),
    BrowseCategoryTile("Artists", "Popular Artists", Icons.Rounded.Person, Color(0xFF9B6BFF)),
    BrowseCategoryTile("Albums", "Top Albums", Icons.Rounded.Album, Color(0xFF3B9BFF)),
    BrowseCategoryTile("Playlists", "Featured Playlists", Icons.AutoMirrored.Rounded.QueueMusic, Color(0xFF2CC58E)),
    BrowseCategoryTile("Genres", "Pop Hits", Icons.Rounded.LibraryMusic, Color(0xFFF0559B)),
    BrowseCategoryTile("Moods", "Chill Vibes", Icons.Rounded.AutoAwesome, Color(0xFF7B61FF)),
    BrowseCategoryTile("Charts", "Global Top 50", Icons.Rounded.LocalFireDepartment, Color(0xFFFF9838)),
    BrowseCategoryTile("New Releases", "New Music", Icons.Rounded.GraphicEq, Color(0xFFEC4899)),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopSearchView(
    ui: DesktopUiState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    val searchFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val isTyping = ui.searchQuery.isNotBlank()

    androidx.compose.runtime.LaunchedEffect(ui.focusSearchTrigger) {
        runCatching { searchFocusRequester.requestFocus() }
    }

    // Live search debounce while typing
    androidx.compose.runtime.LaunchedEffect(ui.searchQuery) {
        val q = ui.searchQuery.trim()
        if (q.length >= 2) {
            kotlinx.coroutines.delay(320)
            controller.submitSearch(q)
        }
    }

    OpenToneGlassCard(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Header Row: "Replay onboarding" button wired to controller::replayOnboarding
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceContainer,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    modifier = Modifier.size(38.dp).desktopBouncyPress(),
                ) {
                    IconButton(onClick = { controller.navigate(DesktopScreen.HOME) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Centered heading: "Search OpenTone"
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("Search ")
                        withStyle(SpanStyle(color = palette.primary)) {
                            append("OpenTone")
                        }
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.onSurface,
                )
                Text(
                    text = "Find your favourite songs, artists, albums, playlists and more...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))

                // Large pill search input with coral border
                Surface(
                    shape = CircleShape,
                    color = palette.surface,
                    border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.65f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .width(660.dp)
                        .height(54.dp)
                        .coralGlow(enabled = ui.glowEnabled, color = palette.primary, alpha = 0.16f, spread = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        BasicTextField(
                            value = ui.searchQuery,
                            onValueChange = controller::updateSearchQuery,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.onSurface),
                            cursorBrush = SolidColor(palette.primary),
                            decorationBox = { inner ->
                                if (ui.searchQuery.isEmpty()) {
                                    Text(
                                        "Search songs, artists, albums, playlists...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                                        controller.submitSearch()
                                        true
                                    } else {
                                        false
                                    }
                                },
                        )
                        if (ui.searchLoading) {
                            CircularProgressIndicator(
                                color = palette.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // When empty show Trending + Categories; once typing starts show ONLY results
            if (!isTyping) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 42.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Trending Searches",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSurface,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TrendingChips.forEach { chip ->
                        Surface(
                            shape = CircleShape,
                            color = palette.surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            modifier = Modifier
                                .desktopBouncyPress()
                                .clip(CircleShape)
                                .clickable {
                                    controller.updateSearchQuery(chip)
                                    controller.submitSearch(chip)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = palette.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(chip, style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
                            }
                        }
                    }
                }
            }

            // Browse by Category (4x2 pastel glass cards)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 42.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Browse by Category", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                CategoryTiles.chunked(4).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        rowTiles.forEach { tile ->
                            val interaction = remember { MutableInteractionSource() }
                            val hovered by interaction.collectIsHoveredAsState()
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.surface.copy(alpha = if (hovered) 0.96f else 0.82f),
                                border = BorderStroke(
                                    1.dp,
                                    if (hovered) tile.tint.copy(alpha = 0.55f) else palette.outlineVariant,
                                ),
                                shadowElevation = if (hovered) 6.dp else 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(66.dp)
                                    .desktopBouncyPress(interaction)
                                    .hoverable(interaction)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(interactionSource = interaction, indication = null) {
                                        controller.updateSearchQuery(tile.query)
                                        controller.submitSearch(tile.query)
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    tile.tint.copy(alpha = 0.08f),
                                                    tile.tint.copy(alpha = 0.22f),
                                                ),
                                            ),
                                        )
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            tile.icon,
                                            contentDescription = null,
                                            tint = tile.tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            tile.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            } else {
                // Live search results ONLY when typing
                if (ui.searchError != null) {
                    Text(
                        ui.searchError,
                        color = palette.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 42.dp),
                    )
                } else if (ui.searchLoading && ui.searchResults.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.primary)
                    }
                } else if (ui.searchResults.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 42.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Results (${ui.searchResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onSurface,
                        )
                        ui.searchResults.forEach { track ->
                            SearchTrackRow(
                                track = track,
                                isCurrent = ui.currentTrack?.id == track.id,
                                onPlay = { controller.playTrack(track, ui.searchResults) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTrackRow(
    track: Track,
    isCurrent: Boolean,
    onPlay: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isCurrent -> palette.primaryContainer
            hovered -> palette.surfaceContainerHigh
            else -> palette.surface.copy(alpha = 0.85f)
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
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceContainer,
            ) {
                val art = track.artwork.url(120)
                if (art != null) {
                    AsyncImage(
                        model = art,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, tint = palette.primary)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = sanitizeDisplayText(track.title),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = sanitizeDisplayText(track.artists.joinToString(", ") { it.name }).ifBlank { "Unknown Artist" },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "Play",
                tint = if (isCurrent) palette.primary else palette.onSurfaceVariant,
            )
        }
    }
}

private enum class SettingsTab(val label: String, val icon: ImageVector) {
    PROFILE("Profile", Icons.Rounded.Person),
    APPEARANCE("Appearance", Icons.Rounded.Palette),
    PLAYBACK("Playback", Icons.Rounded.PlayArrow),
    AUDIO("Audio", Icons.Rounded.GraphicEq),
    STORAGE("Cache & Data", Icons.Rounded.Tune),
    ABOUT("About", Icons.Rounded.Info),
}

private fun formatMemberSince(isoDate: String): String {
    return runCatching {
        val date = java.time.LocalDate.parse(isoDate)
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)
        date.format(formatter)
    }.getOrDefault(isoDate.ifBlank { "Today" })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopSettingsView(
    ui: DesktopUiState,
    playback: EnginePlaybackState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    var activeTab by remember { mutableStateOf(SettingsTab.PROFILE) }
    var draftName by remember(ui.localDisplayName) { mutableStateOf(ui.localDisplayName) }
    val memberSinceLabel = remember(ui.firstLaunchDate) { formatMemberSince(ui.firstLaunchDate) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Left Settings Sidebar — every item works
        OpenToneGlassCard(
            modifier = Modifier.width(230.dp).fillMaxHeight(),
            shape = RoundedCornerShape(26.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
                Text(
                    "Customize your OpenTone experience",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))

                SettingsTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.primary else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .desktopBouncyPress()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (tab == SettingsTab.ABOUT) {
                                    controller.navigate(DesktopScreen.ABOUT)
                                } else {
                                    activeTab = tab
                                    if (tab == SettingsTab.AUDIO) controller.refreshOutputDevices()
                                    if (tab == SettingsTab.STORAGE) controller.refreshCacheSize()
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = null,
                                tint = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) palette.onPrimary else palette.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Right Content Area: every sidebar item opens its own dedicated screen
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (activeTab) {
                SettingsTab.PROFILE -> {
                    OpenToneGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Person, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                                    Text("Local Profile", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.surfaceContainer,
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                        modifier = Modifier
                                            .desktopBouncyPress()
                                            .clip(CircleShape)
                                            .clickable(onClick = controller::replayOnboarding),
                                    ) {
                                        Text(
                                            "Replay onboarding",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.error.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, palette.error.copy(alpha = 0.38f)),
                                        modifier = Modifier
                                            .desktopBouncyPress()
                                            .clip(CircleShape)
                                            .clickable(onClick = controller::logout),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                tint = palette.error,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                "Log out",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.error,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                "Stored locally on this PC only — no accounts or cloud upload.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceVariant,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                LocalAvatarBadge(
                                    displayName = ui.localDisplayName,
                                    avatarId = ui.localAvatarIndex,
                                    avatarPath = ui.localAvatarPath,
                                    sizeDp = 76,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        ui.localDisplayName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.onSurface,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.surfaceContainer,
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                        modifier = Modifier
                                            .desktopBouncyPress()
                                            .clip(CircleShape)
                                            .clickable {
                                                val chosen = pickLocalAvatarFile()
                                                if (chosen != null) {
                                                    controller.updateLocalProfile(draftName, ui.localAvatarIndex, chosen)
                                                }
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.CameraAlt, null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                            Text("Change Photo", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = draftName,
                                    onValueChange = { draftName = it },
                                    singleLine = true,
                                    label = { Text("Display Name") },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.primary,
                                        unfocusedBorderColor = palette.outlineVariant,
                                        focusedTextColor = palette.onSurface,
                                        unfocusedTextColor = palette.onSurface,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = { controller.updateLocalProfile(draftName, ui.localAvatarIndex, ui.localAvatarPath) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    modifier = Modifier.desktopBouncyPress(),
                                ) { Text("Save") }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surfaceContainer.copy(alpha = 0.55f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CalendarMonth, null, tint = palette.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Text("Member Since", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
                                }
                                Text(
                                    memberSinceLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.onSurface,
                                )
                            }
                        }
                    }
                }

                SettingsTab.APPEARANCE -> {
                    OpenToneGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Palette, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Appearance", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                                    Text("Make it yours", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                DesktopThemeMode.entries.forEach { mode ->
                                    val active = ui.themeMode == mode
                                    val previewColors = when (mode) {
                                        DesktopThemeMode.LIGHT -> listOf(Color(0xFFFFF5EF), Color(0xFFFF5A1F))
                                        DesktopThemeMode.DARK -> listOf(Color(0xFF17171A), palette.primary)
                                        DesktopThemeMode.BLACK_GLASS -> listOf(Color(0xFF000000), Color(0xFF28282E))
                                        DesktopThemeMode.SYSTEM -> listOf(Color(0xFFE7E2DE), Color(0xFF222226))
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .desktopBouncyPress()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { controller.setThemeMode(mode) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                if (active) 2.dp else 1.dp,
                                                if (active) palette.primary else palette.outlineVariant,
                                            ),
                                            modifier = Modifier.fillMaxWidth().height(64.dp),
                                        ) {
                                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(previewColors))) {
                                                if (active) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = palette.primary,
                                                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Text(mode.label, style = MaterialTheme.typography.labelLarge, color = if (active) palette.primary else palette.onSurface)
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    DesktopAccentColor.entries.forEach { accent ->
                                        val active = ui.accentColor == accent
                                        Surface(
                                            shape = CircleShape,
                                            color = accent.color,
                                            border = BorderStroke(if (active) 3.dp else 1.dp, if (active) palette.onSurface else Color.White.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .desktopBouncyPress()
                                                .clip(CircleShape)
                                                .clickable { controller.setAccentColor(accent) },
                                        ) {
                                            if (active) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.Check, accent.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsSwitchRow(
                                title = "Reduce Motion",
                                subtitle = "Disable drifting waves and heavy transitions",
                                checked = ui.reduceMotion,
                                onCheckedChange = controller::setReduceMotion,
                            )
                            SettingsSwitchRow(
                                title = "Accent Glow",
                                subtitle = "Soft halo behind active controls and playing cards",
                                checked = ui.glowEnabled,
                                onCheckedChange = controller::setGlowEnabled,
                            )
                        }
                    }
                }

                SettingsTab.PLAYBACK -> {
                    OpenToneGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Playback", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                                    Text("Control how you listen", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                }
                            }
                            SettingsSwitchRow(
                                title = "Autoplay",
                                subtitle = "Automatically advance to the next song when a track finishes",
                                checked = ui.autoplayEnabled,
                                onCheckedChange = controller::setAutoplayEnabled,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Crossfade", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Text(
                                        if (ui.crossfadeSeconds == 0) "Off" else "${ui.crossfadeSeconds}s transition",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                                Box(Modifier.width(180.dp)) {
                                    ThinRoundedSlider(
                                        value = ui.crossfadeSeconds / 10f,
                                        onValueChange = { controller.setCrossfadeSeconds((it * 10f).toInt()) },
                                        inactiveColor = palette.outlineVariant,
                                        activeColor = palette.primary,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Default Volume", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Text("Current volume: ${playback.volumePercent}%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                }
                                Box(Modifier.width(180.dp)) {
                                    ThinRoundedSlider(
                                        value = playback.volumePercent / 100f,
                                        onValueChange = { controller.setVolume((it * 100).toInt()) },
                                        inactiveColor = palette.outlineVariant,
                                        activeColor = palette.primary,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text("Repeat Mode", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Text("Cycle Off, All, or One", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                }
                                Button(
                                    onClick = controller::cycleRepeatMode,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                                ) {
                                    Text(when (ui.repeatMode) { 1 -> "All"; 2 -> "One"; else -> "Off" })
                                }
                            }
                        }
                    }
                }

                SettingsTab.AUDIO -> {
                    OpenToneGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.GraphicEq, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Audio", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                                    Text("Fine-tune your sound", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text("Audio Engine", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Text(
                                        if (playback.engineAvailable) "${playback.engineName} ready" else playback.errorMessage ?: "Unavailable",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (playback.engineAvailable) palette.onSurfaceVariant else palette.error,
                                    )
                                }
                                Surface(shape = CircleShape, color = palette.surfaceContainer, border = BorderStroke(1.dp, palette.outlineVariant)) {
                                    Text(playback.engineName, style = MaterialTheme.typography.labelLarge, color = palette.onSurface, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Audio Quality", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("High", "Medium", "Low").forEach { q ->
                                        val active = ui.audioQuality.equals(q, ignoreCase = true)
                                        Button(
                                            onClick = { controller.setAudioQuality(q) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (active) palette.primary else palette.surfaceContainer,
                                                contentColor = if (active) palette.onPrimary else palette.onSurface,
                                            ),
                                            modifier = Modifier.desktopBouncyPress(),
                                        ) { Text(q) }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Output Device", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Button(
                                        onClick = controller::refreshOutputDevices,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                                    ) { Text("Refresh") }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ui.outputDevices.forEach { dev ->
                                        val active = ui.outputDeviceId == dev.id
                                        Surface(
                                            shape = CircleShape,
                                            color = if (active) palette.primaryContainer else palette.surfaceContainer,
                                            border = BorderStroke(1.dp, if (active) palette.primary else palette.outlineVariant),
                                            modifier = Modifier
                                                .desktopBouncyPress()
                                                .clip(CircleShape)
                                                .clickable { controller.setOutputDevice(dev.id) },
                                        ) {
                                            Text(
                                                dev.description,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) palette.primary else palette.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text("5-Band Equalizer", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Text(
                                        if (ui.eqEnabled) "Active preset: ${ui.eqPreset}" else "Flat (bypassed)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = { controller.navigate(DesktopScreen.EQUALIZER) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                ) {
                                    Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Equalizer")
                                }
                            }
                        }
                    }
                }

                SettingsTab.STORAGE -> {
                    OpenToneGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Tune, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                                Text("Cache & Data", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val mb = ui.cacheSizeBytes / (1024.0 * 1024.0)
                                Column {
                                    Text("Lyrics & Temp Cache", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                    Text("${"%.2f".format(mb)} MB used on disk", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                }
                                Button(
                                    onClick = controller::clearCache,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.error),
                                    modifier = Modifier.desktopBouncyPress(),
                                ) { Text("Clear Cache") }
                            }
                            Text(
                                "Clearing cache never deletes your liked songs, playlists, local profile, or offline downloads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }

                SettingsTab.ABOUT -> Unit
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
        )
    }
}
