package com.aerouslabs.opentone.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneSpringSwitch
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.share.ShareCardMessages
import com.aerouslabs.opentone.share.ShareCardPalette
import com.aerouslabs.opentone.share.ShareCardRenderer
import com.aerouslabs.opentone.share.ShareCardTemplate
import com.aerouslabs.opentone.share.ShareLink
import com.aerouslabs.opentone.share.ShareLinkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * OpenTone 7.1.1 Share Card sheet:
 * - Exact 7 card templates including Light Plaque QR (real scannable QR code), Dark Plaque,
 *   Minimal Editorial, and 4 wave/poster designs
 * - User can replace cover art with their own cropped photo via Android Photo Picker
 * - Dynamic cover-art palette via AndroidX Palette (coral fallback)
 * - 23 deduplicated messages + custom text
 * - Cached 2s primary Worker check with transparent fallback to GitHub Pages
 * - Direct launcher for **Story Studio** (9:16 Instagram Story composer)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardSheet(
    track: Track,
    positionMs: Long,
    onDismiss: () -> Unit,
    onOpenStoryStudio: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val palette = LocalOpenTonePalette.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTemplate by remember { mutableStateOf(ShareCardTemplate.FLOATING_STATUS) }
    var selectedMessage by remember { mutableStateOf(ShareCardMessages.presets.first()) }
    var useCustomMessage by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    var includeTimestamp by remember { mutableStateOf(false) }
    var activeBaseUrl by remember { mutableStateOf(ShareLinkConfig.GITHUB_PAGES_BASE_URL) }

    var artworkBitmap by remember(track.id) { mutableStateOf<Bitmap?>(null) }
    var customPhotoBitmap by remember(track.id) { mutableStateOf<Bitmap?>(null) }
    var cardPalette by remember(track.id) { mutableStateOf(ShareCardPalette.defaultCoral()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var savedDone by remember { mutableStateOf(false) }

    val effectiveArt = customPhotoBitmap ?: artworkBitmap
    val isLocalTrack = track.id.source == "local"
    val startSeconds = remember(positionMs) { (positionMs / 1000L).coerceAtLeast(0L) }
    val shareUrl = remember(track, includeTimestamp, startSeconds, isLocalTrack, activeBaseUrl) {
        if (isLocalTrack) null else ShareLink.buildUrl(
            track = track,
            startSeconds = if (includeTimestamp && startSeconds > 0L) startSeconds else null,
            baseUrl = activeBaseUrl,
        )
    }
    val effectiveMessage = if (useCustomMessage && customText.isNotBlank()) customText.trim() else selectedMessage

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val cropped = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                            centerCropSquare(raw, 960)
                        }
                    }.getOrNull()
                }
                if (cropped != null) {
                    customPhotoBitmap = cropped
                    cardPalette = withContext(Dispatchers.Default) { ShareCardPalette.fromBitmap(cropped) }
                }
            }
        }
    }

    LaunchedEffect(track.id) {
        activeBaseUrl = ShareLink.resolveActiveBaseUrl()
        val url = track.artwork.url(720) ?: track.artwork.sizes.lastOrNull()?.url
        if (!url.isNullOrBlank()) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val loader = SingletonImageLoader.get(context)
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .size(720, 720)
                        .allowHardware(false)
                        .build()
                    loader.execute(req).image?.toBitmap()
                }.getOrNull()
            }
            artworkBitmap = loaded
            if (customPhotoBitmap == null) {
                cardPalette = withContext(Dispatchers.Default) { ShareCardPalette.fromBitmap(loaded) }
            }
        }
    }

    LaunchedEffect(selectedTemplate, effectiveMessage, effectiveArt, cardPalette, shareUrl, positionMs, track.durationMs) {
        previewBitmap = withContext(Dispatchers.Default) {
            ShareCardRenderer.render(
                context = context,
                template = selectedTemplate,
                title = track.title,
                artist = track.artistLine,
                message = effectiveMessage,
                artwork = effectiveArt,
                palette = cardPalette,
                seedKey = track.id.value,
                linkUrl = shareUrl,
                positionMs = positionMs,
                durationMs = track.durationMs ?: 0L,
                width = 540,
                height = 675,
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share card",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.onSurface,
                    )
                    Text(
                        text = "${track.title} · ${track.artistLine}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.onSurface)
                }
            }

            // Live preview
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 10.dp,
                    color = palette.surface,
                    modifier = Modifier.fillMaxWidth(0.74f).aspectRatio(4f / 5f),
                ) {
                    AnimatedContent(
                        targetState = previewBitmap,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "shareCardPreview",
                    ) { bmp ->
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Share card preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 5f), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = palette.primary)
                            }
                        }
                    }
                }
            }

            // Quick utility pills: Replace Photo | Story Studio
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = CircleShape,
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).bouncyPress(pressedScale = 0.95f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color(cardPalette.accent), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (customPhotoBitmap != null) "Change photo" else "Use my photo",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                if (customPhotoBitmap != null) {
                    Surface(
                        onClick = {
                            customPhotoBitmap = null
                            scope.launch {
                                cardPalette = withContext(Dispatchers.Default) { ShareCardPalette.fromBitmap(artworkBitmap) }
                            }
                        },
                        shape = CircleShape,
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp).bouncyPress(pressedScale = 0.92f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset cover", tint = palette.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (onOpenStoryStudio != null) {
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenStoryStudio()
                        },
                        shape = CircleShape,
                        color = palette.darkPanel,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).bouncyPress(pressedScale = 0.95f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(cardPalette.accent), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Story Studio",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.onDarkPanel,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 7 Selectable Template Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Card style (7 templates)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ShareCardTemplate.entries, key = { it.name }) { tmpl ->
                        val selected = selectedTemplate == tmpl
                        Surface(
                            onClick = { selectedTemplate = tmpl },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color(cardPalette.accent) else palette.surface,
                            border = BorderStroke(1.2.dp, if (selected) Color(cardPalette.accent) else palette.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).bouncyPress(pressedScale = 0.94f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = tmpl.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color(cardPalette.onAccent) else palette.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = tmpl.shortHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(cardPalette.onAccent).copy(alpha = 0.85f) else palette.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Message Presets + Custom Text
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose your vibe",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = { useCustomMessage = true },
                        shape = CircleShape,
                        color = if (useCustomMessage) Color(cardPalette.accent) else palette.surface,
                        border = BorderStroke(1.dp, if (useCustomMessage) Color(cardPalette.accent) else palette.outlineVariant),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp).bouncyPress(pressedScale = 0.94f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = if (useCustomMessage) Color(cardPalette.onAccent) else palette.primary, modifier = Modifier.size(16.dp))
                            Text("Custom", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (useCustomMessage) Color(cardPalette.onAccent) else palette.onSurface)
                        }
                    }
                    ShareCardMessages.presets.forEach { preset ->
                        val active = !useCustomMessage && selectedMessage == preset
                        Surface(
                            onClick = { useCustomMessage = false; selectedMessage = preset },
                            shape = CircleShape,
                            color = if (active) Color(cardPalette.accent) else palette.surface,
                            border = BorderStroke(1.dp, if (active) Color(cardPalette.accent) else palette.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp).bouncyPress(pressedScale = 0.94f),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(preset, style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium), color = if (active) Color(cardPalette.onAccent) else palette.onSurface, maxLines = 1)
                            }
                        }
                    }
                }
                if (useCustomMessage) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it.take(64) },
                        label = { Text("Your custom message") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    )
                }
            }

            if (shareUrl != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "Start at current time (${formatDurationMs(startSeconds * 1000L)})",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            OpenToneSpringSwitch(checked = includeTimestamp, onCheckedChange = { includeTimestamp = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.surfaceContainer).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(cardPalette.accent), modifier = Modifier.size(16.dp))
                            Text(shareUrl, style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Surface(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("OpenTone song link", shareUrl))
                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                },
                                shape = CircleShape,
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.outlineVariant),
                                modifier = Modifier.bouncyPress(pressedScale = 0.92f),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", tint = palette.onSurface, modifier = Modifier.size(13.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) {
                                ShareCardRenderer.render(
                                    context, selectedTemplate, track.title, track.artistLine,
                                    effectiveMessage, effectiveArt, cardPalette, track.id.value,
                                    shareUrl, positionMs, track.durationMs ?: 0L,
                                )
                            }
                            val ok = withContext(Dispatchers.IO) { ShareCardRenderer.saveToGallery(context, bmp, track.title) }
                            busy = false
                            savedDone = ok
                            Toast.makeText(context, if (ok) "Saved to Pictures/OpenTone" else "Could not save image", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).bouncyPress(pressedScale = 0.96f),
                ) {
                    Icon(if (savedDone) Icons.Rounded.Check else Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (savedDone) "Saved" else "Save image")
                }

                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) {
                                ShareCardRenderer.render(
                                    context, selectedTemplate, track.title, track.artistLine,
                                    effectiveMessage, effectiveArt, cardPalette, track.id.value,
                                    shareUrl, positionMs, track.durationMs ?: 0L,
                                )
                            }
                            withContext(Dispatchers.IO) {
                                ShareCardRenderer.shareViaSheet(context, bmp, effectiveMessage, track.title, track.artistLine, shareUrl)
                            }
                            busy = false
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(cardPalette.accent), contentColor = Color(cardPalette.onAccent)),
                    modifier = Modifier.weight(1.25f).defaultMinSize(minHeight = 48.dp).bouncyPress(pressedScale = 0.96f),
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(cardPalette.onAccent))
                    } else {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

private fun centerCropSquare(src: Bitmap, targetPx: Int): Bitmap {
    val side = minOf(src.width, src.height)
    val x = (src.width - side) / 2
    val y = (src.height - side) / 2
    val square = Bitmap.createBitmap(src, x, y, side, side)
    return if (side == targetPx) square else Bitmap.createScaledBitmap(square, targetPx, targetPx, true)
}
