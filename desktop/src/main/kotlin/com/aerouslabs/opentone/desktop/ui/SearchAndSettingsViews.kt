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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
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
import com.aerouslabs.opentone.desktop.theme.DesktopThemeMode
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette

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
            // Top-left back arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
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

            // Trending Searches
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

            // Live search results when present
            if (ui.searchError != null) {
                Text(
                    ui.searchError,
                    color = palette.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 42.dp),
                )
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
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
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
    ABOUT("About", Icons.Rounded.Info),
}

@Composable
fun DesktopSettingsView(
    ui: DesktopUiState,
    playback: EnginePlaybackState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    var activeTab by remember { mutableStateOf(SettingsTab.APPEARANCE) }
    var draftName by remember(ui.localDisplayName) { mutableStateOf(ui.localDisplayName) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Left Settings Sidebar
        OpenToneGlassCard(
            modifier = Modifier.width(235.dp).fillMaxHeight(),
            shape = RoundedCornerShape(26.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                Text(
                    "Customize your OpenTone experience",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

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
                                activeTab = tab
                                if (tab == SettingsTab.ABOUT) {
                                    controller.navigate(DesktopScreen.ABOUT)
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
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

        // Right 2x2 Glass Grid (all working options, no fake Account/Email/Premium/Devices)
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Card 1: Local Profile
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Person, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Local Profile", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            LocalAvatarBadge(
                                displayName = ui.localDisplayName,
                                avatarId = ui.localAvatarIndex,
                                avatarPath = ui.localAvatarPath,
                                sizeDp = 64,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    ui.localDisplayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, null, tint = palette.primary, modifier = Modifier.size(14.dp))
                                        Text("Change Photo", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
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
                                onClick = {
                                    controller.updateLocalProfile(draftName, ui.localAvatarIndex, ui.localAvatarPath)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary,
                                ),
                                modifier = Modifier.desktopBouncyPress(),
                            ) { Text("Save") }
                        }
                    }
                }

                // Card 2: Appearance
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Palette, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Appearance", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DesktopThemeMode.entries.forEach { mode ->
                                val active = ui.themeMode == mode
                                val previewColors = when (mode) {
                                    DesktopThemeMode.LIGHT -> listOf(Color(0xFFFFF5EF), Color(0xFFFF5A36))
                                    DesktopThemeMode.DARK -> listOf(Color(0xFF17171A), Color(0xFFFF6F61))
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
                                        modifier = Modifier.fillMaxWidth().height(56.dp),
                                    ) {
                                        Box(
                                            Modifier.fillMaxSize().background(Brush.linearGradient(previewColors)),
                                        ) {
                                            if (active) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = palette.primary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(18.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) palette.primary else palette.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Reduce Motion", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Text("For a calmer experience", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                            }
                            Switch(
                                checked = ui.reduceMotion,
                                onCheckedChange = controller::setReduceMotion,
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Coral Glow", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Text("Soft halo behind active controls", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                            }
                            Switch(
                                checked = ui.glowEnabled,
                                onCheckedChange = controller::setGlowEnabled,
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Card 3: Playback
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Playback", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Default Volume", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Text("Applied at startup (${playback.volumePercent}%)", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                            }
                            Box(Modifier.width(150.dp)) {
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.surfaceContainer,
                                    contentColor = palette.onSurface,
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    when (ui.repeatMode) {
                                        1 -> "All"
                                        2 -> "One"
                                        else -> "Off"
                                    },
                                )
                            }
                        }
                    }
                }

                // Card 4: Audio
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Audio", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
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
                            Surface(
                                shape = CircleShape,
                                color = palette.surfaceContainer,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                            ) {
                                Text(
                                    text = playback.engineName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Equalizer", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Text("5-band DSP arrives in Phase 3", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                            }
                            Button(
                                onClick = { controller.navigate(DesktopScreen.EQUALIZER) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.surfaceContainer,
                                    contentColor = palette.onSurface,
                                ),
                            ) {
                                Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Equalizer")
                            }
                        }
                    }
                }
            }
        }
    }
}
