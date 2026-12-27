package com.aerouslabs.opentone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Album
import com.aerouslabs.opentone.core.model.Playlist
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.ui.viewmodel.DetailKind
import com.aerouslabs.opentone.ui.viewmodel.ExploreViewModel
import com.aerouslabs.opentone.ui.viewmodel.LibraryViewModel

/**
 * Dedicated Albums destination modeled closely after the Top Albums + Popular Songs layout
 * (large peeking rounded-square album cards over subtle contour waves + frosted pill song rows).
 */
@Composable
fun AlbumsScreen(
    onBack: () -> Unit,
    onOpenDetail: (DetailKind, String) -> Unit,
    modifier: Modifier = Modifier,
    exploreViewModel: ExploreViewModel = hiltViewModel(),
    libraryViewModel: LibraryViewModel = hiltViewModel(),
) {
    val explore by exploreViewModel.uiState.collectAsStateWithLifecycle()
    val library by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current

    val combinedCollections = remember(library.savedAlbums, explore.newAlbums, explore.popularPlaylists) {
        val videoChartRegex = Regex("""\b(?:music\s*videos?|global\s*top\s*music\s*videos?|top\s*music\s*videos?|video\s*charts?|trending\s*videos?|official\s*videos?|shorts)\b""", RegexOption.IGNORE_CASE)
        (library.savedAlbums + explore.newAlbums + explore.popularPlaylists)
            .filter { entity ->
                val text = when (entity) {
                    is Album -> "${entity.title} ${entity.artists.joinToString { it.name }}"
                    is Playlist -> "${entity.title} ${entity.author.orEmpty()}"
                    else -> entity.title
                }
                !videoChartRegex.containsMatchIn(text)
            }
            .distinctBy {
                when (it) {
                    is Album -> "album:${it.id.value}"
                    is Playlist -> "pl:${it.id.value}"
                    else -> it.title
                }
            }
    }
    val songs = remember(explore.featuredTracks, explore.localTracks) {
        (explore.featuredTracks + explore.localTracks).distinctBy { it.id.value }.take(18)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Subtle 60Hz-static topographic contour backdrop matching image_c5562c.jpg
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = if (palette.isDark) Color.White.copy(alpha = 0.035f) else Color(0xFF0B1A2E).copy(alpha = 0.045f)
            for (i in 0..5) {
                val yBase = size.height * (0.14f + i * 0.14f)
                val p = Path().apply {
                    moveTo(-40f, yBase)
                    cubicTo(
                        size.width * 0.30f, yBase - 90f,
                        size.width * 0.65f, yBase + 110f,
                        size.width + 40f, yBase - 30f,
                    )
                }
                drawPath(p, color = stroke, style = Stroke(width = 1.4.dp.toPx()))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "albums_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(38.dp)
                                .bouncyPress(pressedScale = 0.90f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = palette.onBackground,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Top Albums",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                ),
                                color = palette.onBackground,
                            )
                            Text(
                                text = if (!explore.profileName.isNullOrBlank()) {
                                    "Curated for ${explore.profileName} · OpenTone"
                                } else {
                                    "Curated by OpenTone"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (combinedCollections.isNotEmpty()) {
                item(key = "albums_carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(combinedCollections, key = { "top_col_${it::class.simpleName}_${it.title}" }) { entity ->
                            val (kind, id) = when (entity) {
                                is Album -> DetailKind.ALBUM to entity.id.value
                                is Playlist -> DetailKind.PLAYLIST to entity.id.value
                                else -> DetailKind.ALBUM to ""
                            }
                            Surface(
                                shape = RoundedCornerShape(30.dp),
                                color = palette.surface,
                                shadowElevation = if (palette.isDark) 4.dp else 14.dp,
                                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .width(232.dp)
                                    .height(276.dp)
                                    .bouncyPress(pressedScale = 0.96f) {
                                        if (id.isNotBlank()) onOpenDetail(kind, id)
                                    },
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    TrackArtwork(
                                        artwork = entity.artwork,
                                        contentDescription = entity.title,
                                        size = 276.dp,
                                        shape = RoundedCornerShape(30.dp),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF0B1A2E).copy(alpha = 0.82f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(14.dp),
                                    ) {
                                        Text(
                                            text = entity.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "albums_empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = palette.primary)
                            Text(
                                text = "Albums will appear once your music feed finishes loading.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "popular_songs_header") {
                Text(
                    text = "Popular Songs",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.onBackground,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                )
            }

            itemsIndexed(songs, key = { _, t -> "alb_song_${t.id.value}" }) { _, track ->
                PopularPillTrackRow(
                    track = track,
                    isCurrent = explore.playingTrackId == track.id.value,
                    isPlaying = explore.isPlaying && explore.playingTrackId == track.id.value,
                    onClick = { exploreViewModel.onTrackPlayClick(track, songs) },
                )
            }
        }
    }
}

/**
 * Frosted pill track card matching Popular Songs in image_c5562c.jpg.
 */
@Composable
fun PopularPillTrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
) {
    val palette = LocalOpenTonePalette.current
    val pillBg = when {
        isCurrent -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
        palette.isBlackGlass -> Color.White.copy(alpha = 0.06f)
        palette.isDark -> Color(0xFF122334).copy(alpha = 0.88f)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val pillBorder = when {
        isCurrent -> palette.primary.copy(alpha = 0.45f)
        palette.isDark -> Color.White.copy(alpha = 0.09f)
        else -> Color(0xFF0B1A2E).copy(alpha = 0.06f)
    }

    Surface(
        shape = CircleShape,
        color = pillBg,
        border = BorderStroke(1.dp, pillBorder),
        shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .bouncyPress(pressedScale = 0.975f, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                size = 46.dp,
                shape = CircleShape,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isCurrent) palette.primary else palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artistLine.ifBlank { track.album?.title ?: "OpenTone" },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            val durationLabel = track.durationMs?.takeIf { it > 0L }?.let { ms ->
                val sec = (ms / 1000L).toInt()
                "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
            }
            if (isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = palette.primary,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            } else if (durationLabel != null) {
                Text(
                    text = durationLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onSurfaceVariant,
                )
            }
            if (onMoreClick != null) {
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Track options",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
