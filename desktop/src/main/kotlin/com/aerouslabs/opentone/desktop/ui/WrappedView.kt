package com.aerouslabs.opentone.desktop.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aerouslabs.opentone.desktop.DesktopBuildInfo
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopScreen
import com.aerouslabs.opentone.desktop.state.DesktopUiState
import com.aerouslabs.opentone.desktop.state.WrappedSummary
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette

@Composable
fun DesktopWrappedView(
    ui: DesktopUiState,
    wrapped: WrappedSummary,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    val spinTransition = rememberInfiniteTransition(label = "wrappedVinyl")
    val vinylAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "wrappedVinylAngle",
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Hero Column
        Column(
            modifier = Modifier.weight(0.95f).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, palette.outlineVariant),
            ) {
                Text(
                    text = "— OPENTONE WRAPPED —",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            Text(
                text = buildAnnotatedString {
                    append("Your\n")
                    withStyle(SpanStyle(color = palette.primary)) {
                        append("Wrapped\n")
                    }
                    append("${wrapped.year}")
                },
                style = MaterialTheme.typography.displayLarge,
                color = palette.onBackground,
            )
            Text(
                text = "A year of music, memories and moods.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.onSurfaceVariant,
            )

            // Vinyl Disc with OpenTone emblem
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF141417),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(164.dp)
                        .graphicsLayer {
                            rotationZ = if (ui.reduceMotion) 0f else vinylAngle
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            listOf(0.88f, 0.74f, 0.60f).forEach { r ->
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.09f),
                                    radius = (size.minDimension / 2f) * r,
                                    center = c,
                                    style = Stroke(1.5f),
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.surface,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                OpenToneBrandLogo(size = 38.dp)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { controller.navigate(DesktopScreen.HOME) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.darkPanel,
                    contentColor = palette.onDarkPanel,
                ),
                modifier = Modifier
                    .height(50.dp)
                    .desktopBouncyPress()
                    .coralGlow(enabled = ui.glowEnabled, color = palette.primary, alpha = 0.25f, spread = 12.dp),
            ) {
                Icon(Icons.Rounded.GraphicEq, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Explore Your Wrapped", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
            }

            Text(
                text = "OpenTone — More Than Music",
                style = MaterialTheme.typography.labelMedium,
                color = palette.onSurfaceVariant,
            )
        }

        // Right 2x2 Bento Grid
        Column(
            modifier = Modifier.weight(1.35f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Artists
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.GraphicEq, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                Text("Your Top Artists", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                            }
                        }
                        if (wrapped.topArtists.isEmpty()) {
                            Text("Play more songs to rank your top artists.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                        } else {
                            wrapped.topArtists.forEachIndexed { idx, artist ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceVariant)
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.darkPanel,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                artist.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.primary,
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(artist.name, style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${"%.1f".format(artist.sharePercent)}% of listening", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Songs
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.MusicNote, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Your Top Songs", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        }
                        if (wrapped.topSongs.isEmpty()) {
                            Text("Play more songs to rank your top tracks.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                        } else {
                            wrapped.topSongs.forEachIndexed { idx, song ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceVariant)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.surfaceContainer,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        if (song.artworkUrl != null) {
                                            AsyncImage(
                                                model = song.artworkUrl,
                                                contentDescription = song.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.MusicNote, null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(song.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(song.artist, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(
                                        onClick = { controller.submitSearch("${song.title} ${song.artist}"); controller.navigate(DesktopScreen.SEARCH) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = palette.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Dark Listening Stats Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.darkPanel,
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Headphones, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Your Listening Stats", style = MaterialTheme.typography.titleMedium, color = palette.onDarkPanel)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.14f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(12.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(listOf(palette.primary, Color(0xFFFF8F5A), palette.primary)),
                                        startAngle = -90f,
                                        sweepAngle = 270f,
                                        useCenter = false,
                                        style = Stroke(12.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${wrapped.totalMinutes}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.onDarkPanel,
                                    )
                                    Text("minutes", style = MaterialTheme.typography.labelSmall, color = palette.onDarkPanel.copy(alpha = 0.7f))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                WrappedStatItem(Icons.Rounded.LocalFireDepartment, palette.primary, "Listening Streak", "${wrapped.listeningStreakDays} days")
                                WrappedStatItem(Icons.Rounded.Star, palette.primary, "Total Songs", "${wrapped.totalSongsPlayed}")
                            }
                        }
                    }
                }

                // About OpenTone Summary Card
                OpenToneGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OpenToneBrandLogo(size = 34.dp)
                            Column {
                                Text("About OpenTone", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                                Text("Pure Audio · Sound Architecture", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        WrappedMetaRow("App Version", DesktopBuildInfo.SHORT_VERSION)
                        WrappedMetaRow("Package ID", "com.aerouslabs.opentone")
                        WrappedMetaRow("Maintainer", "Maintained by Aerous Labs")
                        WrappedMetaRow("Developer", "Developed by Ahnaf Islam Rafi")
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedStatItem(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, label: String, value: String) {
    val palette = LocalOpenTonePalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.onDarkPanel.copy(alpha = 0.7f))
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.onDarkPanel)
        }
    }
}

@Composable
private fun WrappedMetaRow(label: String, value: String) {
    val palette = LocalOpenTonePalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = palette.onSurface)
    }
}
