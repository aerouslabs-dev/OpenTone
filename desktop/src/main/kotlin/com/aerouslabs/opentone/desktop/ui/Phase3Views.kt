package com.aerouslabs.opentone.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aerouslabs.opentone.desktop.audio.EnginePlaybackState
import com.aerouslabs.opentone.desktop.audio.computeSafeEqPreampDb
import com.aerouslabs.opentone.desktop.state.DesktopPlayerController
import com.aerouslabs.opentone.desktop.state.DesktopUiState
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.desktop.theme.sanitizeDisplayText

val EqPresets: Map<String, List<Float>> = linkedMapOf(
    "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
    "Bass Boost" to listOf(6f, 3.5f, 0f, 0.5f, 1f),
    "Vocal" to listOf(-2f, 0f, 4.5f, 3.5f, 1f),
    "Rock" to listOf(4f, 2f, -1f, 3f, 4.5f),
    "Electronic" to listOf(5f, 2f, 0f, 2.5f, 5f),
    "Late Night" to listOf(2f, 1f, 2f, 0f, -2f),
)

private val EqBandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopEqualizerView(
    ui: DesktopUiState,
    playback: EnginePlaybackState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    val preampDb = computeSafeEqPreampDb(ui.eqBands)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header inside subtle glass pill for crisp readability across themes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OpenToneGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text("Equalizer", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                    Text(
                        "5-band DSP over ${playback.engineName} · Preamp ${if (preampDb >= 0f) "+" else ""}${"%.1f".format(preampDb)} dB (anti-clip)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    if (ui.eqEnabled) "Enabled" else "Bypassed",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ui.eqEnabled) palette.primary else palette.onSurfaceVariant,
                )
                Switch(
                    checked = ui.eqEnabled,
                    onCheckedChange = controller::setEqEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.primary),
                )
                Button(
                    onClick = { controller.selectEqPreset("Flat") },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer, contentColor = palette.onSurface),
                    modifier = Modifier.desktopBouncyPress(),
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
            }
        }

        // Presets Row
        OpenToneGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Presets", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EqPresets.keys.forEach { preset ->
                        val active = ui.eqPreset == preset
                        Surface(
                            shape = CircleShape,
                            color = if (active) palette.primary else palette.surfaceContainer,
                            border = BorderStroke(1.dp, if (active) palette.primary else palette.outlineVariant),
                            modifier = Modifier
                                .desktopBouncyPress()
                                .clip(CircleShape)
                                .clickable { controller.selectEqPreset(preset) },
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) palette.onPrimary else palette.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // 5-Band Custom Vertical Faders Card (never collapsed!)
        OpenToneGlassCard(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EqBandLabels.forEachIndexed { idx, label ->
                    val gain = ui.eqBands.getOrElse(idx) { 0f }
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${if (gain >= 0f) "+" else ""}${"%.1f".format(gain)} dB",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (ui.eqEnabled) palette.primary else palette.onSurfaceVariant,
                        )
                        VerticalEqFader(
                            valueDb = gain,
                            enabled = ui.eqEnabled,
                            activeColor = palette.primary,
                            trackColor = palette.waveInactive,
                            tickColor = palette.onSurfaceVariant.copy(alpha = 0.35f),
                            onValueChange = { controller.setEqBand(idx, it) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp)
                                .width(48.dp),
                        )
                        Surface(
                            shape = CircleShape,
                            color = palette.surfaceContainer,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEqFader(
    valueDb: Float,
    enabled: Boolean,
    activeColor: Color,
    trackColor: Color,
    tickColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val rangeMin = -12f
    val rangeMax = 12f
    val frac = ((valueDb - rangeMin) / (rangeMax - rangeMin)).coerceIn(0f, 1f)
    val tint = if (enabled) activeColor else tickColor

    Box(
        modifier = modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val yFrac = (1f - (offset.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                    currentOnChange(rangeMin + yFrac * (rangeMax - rangeMin))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val yFrac = (1f - (change.position.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                    currentOnChange(rangeMin + yFrac * (rangeMax - rangeMin))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val padY = 14.dp.toPx()
            val topY = padY
            val bottomY = (size.height - padY).coerceAtLeast(topY + 10f)
            val usableH = bottomY - topY
            val trackW = 8.dp.toPx()
            val centerY = topY + usableH * 0.5f
            val thumbY = bottomY - frac * usableH

            // Background rail
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(cx - trackW / 2f, topY),
                size = Size(trackW, usableH),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
            )

            // Center 0 dB tick lines
            val tickW = 14.dp.toPx()
            drawLine(
                color = tickColor,
                start = Offset(cx - tickW, centerY),
                end = Offset(cx - trackW / 2f - 3.dp.toPx(), centerY),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawLine(
                color = tickColor,
                start = Offset(cx + trackW / 2f + 3.dp.toPx(), centerY),
                end = Offset(cx + tickW, centerY),
                strokeWidth = 1.5.dp.toPx(),
            )

            // Active fill from 0 dB center to thumb
            val fillTop = minOf(centerY, thumbY)
            val fillH = kotlin.math.abs(thumbY - centerY).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx - trackW / 2f, fillTop),
                size = Size(trackW, fillH),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
            )

            // Thumb glow + core
            if (enabled) {
                drawCircle(
                    color = tint.copy(alpha = 0.25f),
                    radius = 16.dp.toPx(),
                    center = Offset(cx, thumbY),
                )
            }
            drawCircle(
                color = tint,
                radius = 10.dp.toPx(),
                center = Offset(cx, thumbY),
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = Offset(cx, thumbY),
            )
        }
    }
}

@Composable
fun DesktopDownloadsSection(
    ui: DesktopUiState,
    controller: DesktopPlayerController,
) {
    val palette = LocalOpenTonePalette.current
    if (ui.downloads.isEmpty() && ui.downloadProgress.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Surface(shape = CircleShape, color = palette.surfaceContainer, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DownloadDone, null, tint = palette.primary, modifier = Modifier.size(26.dp))
                    }
                }
                Text("No Offline Downloads Yet", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Text(
                    "Click the Download icon on Now Playing to save songs for offline playback.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(ui.downloads, key = { it.trackId }) { entry ->
            val track = entry.toTrack()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopBouncyPress()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        val all = ui.downloads.map { it.toTrack() }
                        controller.playTrack(track, all)
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceContainer, modifier = Modifier.size(42.dp)) {
                        if (entry.artworkUrl != null) {
                            AsyncImage(model = entry.artworkUrl, contentDescription = entry.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MusicNote, null, tint = palette.primary)
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(sanitizeDisplayText(entry.title), style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sanitizeDisplayText(entry.artist), style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceVariant, maxLines = 1)
                    }
                    IconButton(onClick = { controller.deleteDownload(entry.trackId) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete Download", tint = palette.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
