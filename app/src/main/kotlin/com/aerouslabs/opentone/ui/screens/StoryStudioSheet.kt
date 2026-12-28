package com.aerouslabs.opentone.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.aerouslabs.opentone.BuildConfig
import com.aerouslabs.opentone.core.designsystem.R as DesignR
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.share.ShareCardPalette
import com.aerouslabs.opentone.share.ShareCardRenderer
import com.aerouslabs.opentone.share.ShareLink
import com.aerouslabs.opentone.share.ShareLinkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private enum class StoryLayoutMode(val label: String, val maxCards: Int) {
    SINGLE("Single", 1),
    FAN_TWO("Fan ×2", 2),
    FAN_THREE("Fan ×3", 3),
}

private enum class StoryCardStyle(val label: String) {
    BLACK("Black"),
    SMOKY_GREY("Smoky"),
    WHITE("White"),
    COVER_COLOR("Cover"),
}

private enum class StoryBackgroundMode(val label: String) {
    PLAIN("Plain"),
    BLURRED_COVER("Blurred"),
    CUSTOM_PHOTO("Photo"),
}

private data class StoryCardRenderItem(
    val track: Track,
    val artwork: Bitmap?,
    val palette: ShareCardPalette,
    val positionMs: Long,
)

/**
 * Full-screen **Story Studio** (`1080×1920` 9:16 live canvas) opened from the player Share menu:
 * - Mini-player cards with rounded cover, title, artist, progress line, and OpenTone controls
 * - Single card or fanned 2–3 card layouts picked from queue, favorites, or recents
 * - Styles: Black, Smoky Grey, White, Cover Color (AndroidX Palette)
 * - Drag, pinch-resize, and twist-rotate cards smoothly inside Story safe areas
 * - Backgrounds: Plain, Blurred Cover, or Custom Photo (Photo Picker)
 * - **Add to Instagram Story** via `com.instagram.share.ADD_TO_STORY` with Meta App ID
 *   `1497217462591046`, copies song link to clipboard with Link sticker reminder, gracefully handles
 *   Instagram not installed, plus Save Image & Share Elsewhere.
 */
@Composable
fun StoryStudioDialog(
    currentTrack: Track,
    positionMs: Long,
    extraTracksPool: List<Track>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val uiPalette = LocalOpenTonePalette.current
    val scope = rememberCoroutineScope()

    var layoutMode by remember { mutableStateOf(StoryLayoutMode.SINGLE) }
    var cardStyle by remember { mutableStateOf(StoryCardStyle.BLACK) }
    var bgMode by remember { mutableStateOf(StoryBackgroundMode.BLURRED_COVER) }
    var selectedIds by remember(currentTrack.id) { mutableStateOf(listOf(currentTrack.id.value)) }
    var customCardPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var customBgPhoto by remember { mutableStateOf<Bitmap?>(null) }

    // Interactive transform state (drag, scale, rotate)
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var cardScale by remember { mutableFloatStateOf(1f) }
    var cardRotation by remember { mutableFloatStateOf(0f) }

    var artworkCache by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var activeBaseUrl by remember { mutableStateOf(ShareLinkConfig.GITHUB_PAGES_BASE_URL) }

    val candidateTracks = remember(currentTrack, extraTracksPool) {
        (listOf(currentTrack) + extraTracksPool).distinctBy { it.id.value }.take(14)
    }
    val activeTracks = remember(layoutMode, selectedIds, candidateTracks) {
        val chosen = selectedIds.mapNotNull { id -> candidateTracks.firstOrNull { it.id.value == id } }
        val base = if (chosen.isNotEmpty()) chosen else listOf(currentTrack)
        val needed = layoutMode.maxCards
        val padded = (base + candidateTracks.filter { c -> base.none { it.id == c.id } }).take(needed)
        padded
    }

    val cardPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeSampledBitmap(context, uri, 900) }
                if (bmp != null) customCardPhoto = bmp
            }
        }
    }
    val bgPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeSampledBitmap(context, uri, 1080) }
                if (bmp != null) {
                    customBgPhoto = bmp
                    bgMode = StoryBackgroundMode.CUSTOM_PHOTO
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        activeBaseUrl = ShareLink.resolveActiveBaseUrl()
    }
    LaunchedEffect(activeTracks) {
        val missing = activeTracks.filter { it.id.value !in artworkCache }
        if (missing.isEmpty()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            val loader = SingletonImageLoader.get(context)
            buildMap {
                missing.forEach { t ->
                    val url = t.artwork.url(600) ?: t.artwork.sizes.lastOrNull()?.url ?: return@forEach
                    val bmp = runCatching {
                        val req = ImageRequest.Builder(context).data(url).size(600, 600).allowHardware(false).build()
                        loader.execute(req).image?.toBitmap()
                    }.getOrNull()
                    if (bmp != null) put(t.id.value, bmp)
                }
            }
        }
        if (loaded.isNotEmpty()) artworkCache = artworkCache + loaded
    }

    fun buildItems(): List<StoryCardRenderItem> = activeTracks.mapIndexed { idx, t ->
        val art = if (idx == 0 && customCardPhoto != null) customCardPhoto else artworkCache[t.id.value]
        val pal = ShareCardPalette.fromBitmap(art)
        StoryCardRenderItem(t, art, pal, if (idx == 0) positionMs else 0L)
    }

    LaunchedEffect(activeTracks, artworkCache, customCardPhoto, customBgPhoto, cardStyle, bgMode, offsetX, offsetY, cardScale, cardRotation) {
        val items = buildItems()
        previewBitmap = withContext(Dispatchers.Default) {
            renderStoryCanvas(
                context = context,
                items = items,
                cardStyle = cardStyle,
                bgMode = bgMode,
                customBg = customBgPhoto,
                offsetXRatio = offsetX,
                offsetYRatio = offsetY,
                scale = cardScale,
                rotationDeg = cardRotation,
                width = 540,
                height = 960,
                drawSafeGuides = true,
            )
        }
    }

    fun copyCurrentLinkAndHint(reason: String) {
        val url = ShareLink.buildUrl(currentTrack, startSeconds = null, baseUrl = activeBaseUrl)
        if (!url.isNullOrBlank()) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("OpenTone song link", url))
            Toast.makeText(context, "$reason — Link copied! Add it with Instagram's Link sticker.", Toast.LENGTH_LONG).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0E10))
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(48.dp, 48.dp).bouncyPress()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
                Text("Story Studio", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Surface(
                    onClick = {
                        offsetX = 0f; offsetY = 0f; cardScale = 1f; cardRotation = 0f
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp).bouncyPress(),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Reset", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            // Interactive 9:16 preview (drag, resize, rotate)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF1A1A1E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .aspectRatio(9f / 16f)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, rotate ->
                                offsetX = (offsetX + pan.x / size.width.coerceAtLeast(1)).coerceIn(-0.36f, 0.36f)
                                offsetY = (offsetY + pan.y / size.height.coerceAtLeast(1)).coerceIn(-0.36f, 0.36f)
                                cardScale = (cardScale * zoom).coerceIn(0.60f, 1.55f)
                                cardRotation = (cardRotation + rotate).coerceIn(-45f, 45f)
                            }
                        },
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Story Studio preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = uiPalette.primary)
                        }
                    }
                }
            }

            // Controls deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Layout + Style chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StoryLayoutMode.entries.forEach { m ->
                        val active = layoutMode == m
                        StoryChip(m.label, active) { layoutMode = m }
                    }
                    Spacer(Modifier.width(4.dp))
                    StoryCardStyle.entries.forEach { s ->
                        StoryChip(s.label, cardStyle == s) { cardStyle = s }
                    }
                }

                // Background + Photo buttons
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StoryBackgroundMode.entries.forEach { b ->
                        StoryChip("BG: ${b.label}", bgMode == b) {
                            if (b == StoryBackgroundMode.CUSTOM_PHOTO && customBgPhoto == null) {
                                bgPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                bgMode = b
                            }
                        }
                    }
                    StoryChip("Card Photo", customCardPhoto != null) {
                        cardPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }

                // Multi-card song selector when Fan ×2 or Fan ×3 is selected
                if (layoutMode.maxCards > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(candidateTracks, key = { "story_pick_${it.id.value}" }) { t ->
                            val picked = t.id.value in selectedIds
                            StoryChip(t.title.take(16), picked) {
                                selectedIds = if (picked && selectedIds.size > 1) {
                                    selectedIds - t.id.value
                                } else if (!picked) {
                                    (selectedIds + t.id.value).takeLast(layoutMode.maxCards)
                                } else {
                                    selectedIds
                                }
                            }
                        }
                    }
                }

                // Actions: Add to Instagram Story | Save | Share
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    renderStoryCanvas(
                                        context, buildItems(), cardStyle, bgMode, customBgPhoto,
                                        offsetX, offsetY, cardScale, cardRotation, 1080, 1920, false,
                                    )
                                }
                                val ok = withContext(Dispatchers.IO) {
                                    ShareCardRenderer.saveToGallery(context, bmp, "Story_${currentTrack.title}")
                                }
                                busy = false
                                Toast.makeText(context, if (ok) "Saved to Pictures/OpenTone" else "Could not save", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).bouncyPress(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Save image", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    renderStoryCanvas(
                                        context, buildItems(), cardStyle, bgMode, customBgPhoto,
                                        offsetX, offsetY, cardScale, cardRotation, 1080, 1920, false,
                                    )
                                }
                                val url = ShareLink.buildUrl(currentTrack, baseUrl = activeBaseUrl)
                                copyCurrentLinkAndHint("Opening share sheet")
                                withContext(Dispatchers.IO) {
                                    ShareCardRenderer.shareViaSheet(
                                        context, bmp, "Listen with me on OpenTone", currentTrack.title,
                                        currentTrack.artistLine, url, "opentone_story.png",
                                    )
                                }
                                busy = false
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).bouncyPress(),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share elsewhere", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    Button(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    renderStoryCanvas(
                                        context, buildItems(), cardStyle, bgMode, customBgPhoto,
                                        offsetX, offsetY, cardScale, cardRotation, 1080, 1920, false,
                                    )
                                }
                                val igLaunched = withContext(Dispatchers.IO) {
                                    launchInstagramStory(context, bmp)
                                }
                                busy = false
                                if (igLaunched) {
                                    copyCurrentLinkAndHint("Added to Instagram")
                                } else {
                                    copyCurrentLinkAndHint("Instagram not installed")
                                    Toast.makeText(context, "Instagram isn't installed. Use Share elsewhere instead.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6F61), contentColor = Color.White),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).bouncyPress(),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Story", maxLines = 1, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Color(0xFFFF6F61) else Color.White.copy(alpha = 0.12f),
        modifier = Modifier.defaultMinSize(minHeight = 36.dp).bouncyPress(pressedScale = 0.94f),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

private fun launchInstagramStory(context: Context, bitmap: Bitmap): Boolean = runCatching {
    val folder = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(folder, "opentone_ig_story.png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val bgUri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    val intent = Intent("com.instagram.share.ADD_TO_STORY").apply {
        setDataAndType(bgUri, "image/png")
        putExtra("source_application", BuildConfig.META_APP_ID)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        setPackage("com.instagram.android")
    }
    if (intent.resolveActivity(context.packageManager) == null) {
        return@runCatching false
    }
    context.grantUriPermission("com.instagram.android", bgUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(intent)
    true
}.getOrDefault(false)

private fun renderStoryCanvas(
    context: Context,
    items: List<StoryCardRenderItem>,
    cardStyle: StoryCardStyle,
    bgMode: StoryBackgroundMode,
    customBg: Bitmap?,
    offsetXRatio: Float,
    offsetYRatio: Float,
    scale: Float,
    rotationDeg: Float,
    width: Int,
    height: Int,
    drawSafeGuides: Boolean,
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val w = width.toFloat()
    val h = height.toFloat()
    val primary = items.firstOrNull() ?: return bmp

    // Background layer
    when {
        bgMode == StoryBackgroundMode.CUSTOM_PHOTO && customBg != null -> {
            drawCoverBitmap(c, customBg, RectF(0f, 0f, w, h))
            c.drawColor(AndroidColor.argb(65, 0, 0, 0))
        }
        bgMode == StoryBackgroundMode.BLURRED_COVER && primary.artwork != null -> {
            // Fast box-blur via downscale + bilinear upscale (smooth & memory-safe on all APIs)
            val tiny = Bitmap.createScaledBitmap(primary.artwork, 24, 42, true)
            drawCoverBitmap(c, tiny, RectF(0f, 0f, w, h))
            c.drawColor(AndroidColor.argb(95, 10, 10, 14))
        }
        else -> {
            c.drawRect(0f, 0f, w, h, Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h,
                    ColorUtils.blendARGB(0xFF141418.toInt(), primary.palette.accent, 0.22f),
                    0xFF0E0E10.toInt(),
                    Shader.TileMode.CLAMP,
                )
            })
        }
    }

    // Subtle Instagram Story safe-area margin guides during preview editing only
    if (drawSafeGuides) {
        val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(46, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        c.drawLine(0f, h * 0.14f, w, h * 0.14f, guide)
        c.drawLine(0f, h * 0.86f, w, h * 0.86f, guide)
    }

    val heading = runCatching { ResourcesCompat.getFont(context, DesignR.font.russo_one) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val body = runCatching { ResourcesCompat.getFont(context, DesignR.font.urbanist) }.getOrNull() ?: Typeface.SANS_SERIF
    val boldBody = Typeface.create(body, Typeface.BOLD)

    val cardW = w * 0.78f
    val cardH = cardW * 0.36f
    val centerX = w * 0.5f + offsetXRatio * w
    val centerY = h * 0.5f + offsetYRatio * h

    c.save()
    c.translate(centerX, centerY)
    c.rotate(rotationDeg)
    c.scale(scale, scale)

    when (items.size) {
        1 -> drawMiniPlayerStoryCard(c, items[0], 0f, 0f, cardW, cardH, 0f, cardStyle, heading, body, boldBody)
        2 -> {
            drawMiniPlayerStoryCard(c, items[1], -cardW * 0.06f, cardH * 0.54f, cardW * 0.94f, cardH * 0.94f, -6f, cardStyle, heading, body, boldBody)
            drawMiniPlayerStoryCard(c, items[0], cardW * 0.04f, -cardH * 0.48f, cardW, cardH, 3f, cardStyle, heading, body, boldBody)
        }
        else -> {
            drawMiniPlayerStoryCard(c, items[2], -cardW * 0.08f, cardH * 0.92f, cardW * 0.90f, cardH * 0.90f, -8f, cardStyle, heading, body, boldBody)
            drawMiniPlayerStoryCard(c, items[1], cardW * 0.08f, 0f, cardW * 0.94f, cardH * 0.94f, 5f, cardStyle, heading, body, boldBody)
            drawMiniPlayerStoryCard(c, items[0], -cardW * 0.02f, -cardH * 0.92f, cardW, cardH, -2f, cardStyle, heading, body, boldBody)
        }
    }
    c.restore()

    return bmp
}

private fun drawMiniPlayerStoryCard(
    c: Canvas,
    item: StoryCardRenderItem,
    cx: Float,
    cy: Float,
    cardW: Float,
    cardH: Float,
    rotDeg: Float,
    style: StoryCardStyle,
    heading: Typeface,
    body: Typeface,
    boldBody: Typeface,
) {
    val bg: Int
    val ink: Int
    val muted: Int
    val accent = item.palette.accent
    when (style) {
        StoryCardStyle.BLACK -> { bg = AndroidColor.argb(242, 18, 18, 22); ink = AndroidColor.WHITE; muted = AndroidColor.argb(175, 220, 220, 228) }
        StoryCardStyle.SMOKY_GREY -> { bg = AndroidColor.argb(228, 72, 74, 82); ink = AndroidColor.WHITE; muted = AndroidColor.argb(190, 232, 234, 240) }
        StoryCardStyle.WHITE -> { bg = AndroidColor.argb(246, 251, 249, 248); ink = 0xFF161618.toInt(); muted = 0xFF6B6D80.toInt() }
        StoryCardStyle.COVER_COLOR -> { bg = item.palette.accent; ink = item.palette.onAccent; muted = ColorUtils.setAlphaComponent(item.palette.onAccent, 200) }
    }

    c.save()
    c.translate(cx, cy)
    c.rotate(rotDeg)
    val rect = RectF(-cardW / 2f, -cardH / 2f, cardW / 2f, cardH / 2f)
    val r = cardH * 0.20f
    c.drawRoundRect(rect, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bg
        setShadowLayer(cardH * 0.14f, 0f, cardH * 0.05f, AndroidColor.argb(110, 0, 0, 0))
    })

    // Rounded album artwork
    val pad = cardH * 0.14f
    val artS = cardH - pad * 2f
    val artRect = RectF(rect.left + pad, rect.top + pad, rect.left + pad + artS, rect.top + pad + artS)
    if (item.artwork != null && !item.artwork.isRecycled) {
        val clip = Path().apply { addRoundRect(artRect, artS * 0.16f, artS * 0.16f, Path.Direction.CW) }
        c.save(); c.clipPath(clip); drawCoverBitmap(c, item.artwork, artRect); c.restore()
    } else {
        c.drawRoundRect(artRect, artS * 0.16f, artS * 0.16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
    }

    // Text + mini progress bar + OpenTone mark
    val tx = artRect.right + pad * 0.85f
    val maxTextW = rect.right - tx - pad * 1.1f
    val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = cardH * 0.155f; typeface = boldBody }
    val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = cardH * 0.112f; typeface = body }
    c.drawText(TextUtils.ellipsize(item.track.title, titleTp, maxTextW, TextUtils.TruncateAt.END).toString(), tx, rect.top + pad + titleTp.textSize * 1.05f, titleTp)
    c.drawText(TextUtils.ellipsize(item.track.artistLine, artistTp, maxTextW, TextUtils.TruncateAt.END).toString(), tx, rect.top + pad + titleTp.textSize * 2.0f, artistTp)

    // Progress line
    val dur = item.track.durationMs ?: 0L
    val frac = if (dur > 0L) (item.positionMs.toFloat() / dur.toFloat()).coerceIn(0.10f, 0.90f) else 0.34f
    val barY = rect.bottom - pad * 1.95f
    val barH = cardH * 0.025f
    c.drawRoundRect(RectF(tx, barY, tx + maxTextW, barY + barH), barH / 2f, barH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(ink, 60)
    })
    c.drawRoundRect(RectF(tx, barY, tx + maxTextW * frac, barY + barH), barH / 2f, barH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (style == StoryCardStyle.COVER_COLOR) ink else accent
    })

    // Subtle OpenTone crescent + time stamp row
    val bottomY = rect.bottom - pad * 0.65f
    val timeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = cardH * 0.088f; typeface = body }
    val sec = (item.positionMs.coerceAtLeast(0L) / 1000L)
    c.drawText("%d:%02d".format(sec / 60L, sec % 60L), tx, bottomY, timeTp)
    ShareCardRenderer.drawCrescentMark(c, rect.right - pad * 1.4f, bottomY - cardH * 0.032f, cardH * 0.14f, ink, if (style == StoryCardStyle.COVER_COLOR) ink else accent)
    c.restore()
}

private fun drawCoverBitmap(c: Canvas, bitmap: Bitmap, dst: RectF) {
    val safe = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
    val scale = maxOf(dst.width() / safe.width.toFloat(), dst.height() / safe.height.toFloat())
    val dx = dst.left + (dst.width() - safe.width * scale) * 0.5f
    val dy = dst.top + (dst.height() - safe.height * scale) * 0.5f
    val m = Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) }
    c.drawBitmap(safe, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
}

private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
    val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
    val curMax = maxOf(raw.width, raw.height).coerceAtLeast(1)
    if (curMax <= maxDim) raw else {
        val ratio = maxDim.toFloat() / curMax.toFloat()
        Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt().coerceAtLeast(1), (raw.height * ratio).toInt().coerceAtLeast(1), true)
    }
}.getOrNull()
