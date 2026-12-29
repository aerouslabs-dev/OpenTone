package com.aerouslabs.opentone.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.aerouslabs.opentone.BuildConfig
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.core.lyrics.Lyrics
import com.aerouslabs.opentone.core.model.Track
import com.aerouslabs.opentone.share.ShareCardPalette
import com.aerouslabs.opentone.share.ShareCardRenderer
import com.aerouslabs.opentone.share.ShareLink
import com.aerouslabs.opentone.share.ShareLinkConfig
import com.aerouslabs.opentone.share.StoryBgMode
import com.aerouslabs.opentone.share.StoryCardForm
import com.aerouslabs.opentone.share.StoryCardRenderItem
import com.aerouslabs.opentone.share.StoryCardTheme
import com.aerouslabs.opentone.share.StoryCropAspect
import com.aerouslabs.opentone.share.StoryFontChoice
import com.aerouslabs.opentone.share.StoryLayoutMode
import com.aerouslabs.opentone.share.StoryPhotoFilter
import com.aerouslabs.opentone.share.StoryPresetStore
import com.aerouslabs.opentone.share.StorySticker
import com.aerouslabs.opentone.share.StoryStudioRenderer
import com.aerouslabs.opentone.share.StoryStudioState
import com.aerouslabs.opentone.share.StoryTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

private val STORY_SWATCHES = listOf(
    Color(0xFFFF6F61),
    Color(0xFF161618),
    Color(0xFFFFFFFF),
    Color(0xFFFCE9E3),
    Color(0xFF3E4049),
    Color(0xFFD4A373),
    Color(0xFF7B61FF),
    Color(0xFF2B6CB0),
    Color(0xFF2F855A),
    Color(0xFFB83280),
)

private val STORY_EMOJI_CHOICES = listOf("🎧", "❤️", "✨", "🔥", "🎵", "🌙", "💫", "🥹", "🎶", "💿")

private data class PendingCropTarget(
    val target: String, // "card" | "bg"
    val bitmap: Bitmap,
    val aspect: StoryCropAspect,
)

/**
 * Clean minimalist **Story Studio** rebuilt in the photo-editor reference style:
 * - Top bar: `<` back, Undo, Redo, `Export` (status bar icons automatically match light/dark theme!)
 * - Middle: ONLY the large centered 9:16 canvas (zero floating chips; guides show only while dragging)
 * - Bottom: one clean row of icon tools (`Layout`, `Card`, `Photo`, `Background`, `Text`)
 * - Tool panel: one compact panel with `X` (cancel), tool name, and `✓` (apply); sliders shown `0–100`
 * - Export sheet: `Add to Story`, `Save`, `Share`
 * - Real interactive Crop screen (`StoryCropDialog`) before applying any picked photo
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryStudioDialog(
    currentTrack: Track,
    positionMs: Long,
    extraTracksPool: List<Track>,
    lyrics: Lyrics? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appPalette = LocalOpenTonePalette.current
    val isDark = appPalette.isDark
    val scope = rememberCoroutineScope()

    val studioBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFFCF6F2)
    val barBg = if (isDark) Color(0xFF17171B) else Color(0xFFFFFFFF)
    val chipBg = if (isDark) Color(0xFF24242B) else Color(0xFFF6EFEA)
    val ink = if (isDark) Color(0xFFF5F5F7) else Color(0xFF161618)
    val muted = if (isDark) Color(0xFFA3A6B4) else Color(0xFF6B6568)
    val coral = Color(0xFFFF6F61)
    val coralSoft = if (isDark) Color(0xFF3A2220) else Color(0xFFFFEAE6)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.11f) else Color(0xFF161618).copy(alpha = 0.08f)

    // Snapshot playback position once (or on first non-zero tick) so music ticks never cause flicker.
    var snapshotPosMs by remember(currentTrack.id.value) { mutableLongStateOf(positionMs) }
    LaunchedEffect(positionMs) {
        if (snapshotPosMs <= 0L && positionMs > 0L) snapshotPosMs = positionMs
    }

    var state by remember(currentTrack.id.value) { mutableStateOf(StoryStudioState()) }
    var draftBeforeTool by remember(currentTrack.id.value) { mutableStateOf<StoryStudioState?>(null) }
    var activeTool by remember { mutableStateOf<StoryTab?>(null) }
    val undoStack = remember(currentTrack.id.value) { mutableStateListOf<StoryStudioState>() }
    val redoStack = remember(currentTrack.id.value) { mutableStateListOf<StoryStudioState>() }

    // Guides appear strictly while dragging the card
    var isDragging by remember { mutableStateOf(false) }
    var snapCenterX by remember { mutableStateOf(false) }
    var snapCenterY by remember { mutableStateOf(false) }

    var selectedIds by remember(currentTrack.id.value) { mutableStateOf(listOf(currentTrack.id.value)) }
    var customCardPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var customBgPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCrop by remember { mutableStateOf<PendingCropTarget?>(null) }
    var artworkCache by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var paletteCache by remember { mutableStateOf<Map<String, ShareCardPalette>>(emptyMap()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var activeBaseUrl by remember { mutableStateOf(ShareLinkConfig.GITHUB_PAGES_BASE_URL) }

    var showExportSheet by remember { mutableStateOf(false) }
    var showLyricsPicker by remember { mutableStateOf(false) }
    var showStickerDialog by remember { mutableStateOf(false) }
    var showPresetSaveDialog by remember { mutableStateOf(false) }
    var customColorTarget by remember { mutableStateOf<String?>(null) }
    var savedPresets by remember { mutableStateOf(StoryPresetStore.load(context)) }

    val availableLyricLines = remember(lyrics) {
        when (lyrics) {
            is Lyrics.Synced -> lyrics.lines.map { it.text }.filter { it.isNotBlank() }
            is Lyrics.Plain -> lyrics.lines.filter { it.isNotBlank() }
            else -> emptyList()
        }
    }

    fun pushUndo(prev: StoryStudioState) {
        if (prev == state) return
        undoStack.add(prev)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun openTool(tab: StoryTab) {
        if (activeTool == null) {
            draftBeforeTool = state
        }
        activeTool = tab
    }

    fun cancelTool() {
        draftBeforeTool?.let { state = it }
        draftBeforeTool = null
        activeTool = null
    }

    fun applyTool() {
        draftBeforeTool?.let { prev -> pushUndo(prev) }
        draftBeforeTool = null
        activeTool = null
    }

    val candidateTracks = remember(currentTrack, extraTracksPool) {
        (listOf(currentTrack) + extraTracksPool).distinctBy { it.id.value }.take(14)
    }
    val activeTracks = remember(state.layoutMode, selectedIds, candidateTracks) {
        val chosen = selectedIds.mapNotNull { id -> candidateTracks.firstOrNull { it.id.value == id } }
        val base = if (chosen.isNotEmpty()) chosen else listOf(currentTrack)
        (base + candidateTracks.filter { c -> base.none { it.id == c.id } }).take(state.layoutMode.maxCards)
    }

    // Photo pickers ALWAYS open the real interactive Crop screen — never silent auto-crop!
    val cardPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) { StoryStudioRenderer.decodeHighResPhoto(context, uri, 1920) }
                if (raw != null) {
                    pendingCrop = PendingCropTarget("card", raw, StoryCropAspect.SQUARE)
                }
            }
        }
    }
    val bgPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) { StoryStudioRenderer.decodeHighResPhoto(context, uri, 1920) }
                if (raw != null) {
                    pendingCrop = PendingCropTarget("bg", raw, StoryCropAspect.NINE_SIXTEEN)
                }
            }
        }
    }

    LaunchedEffect(Unit) { activeBaseUrl = ShareLink.resolveActiveBaseUrl() }
    LaunchedEffect(activeTracks) {
        val missing = activeTracks.filter { it.id.value !in artworkCache }
        if (missing.isEmpty()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            val loader = SingletonImageLoader.get(context)
            buildMap {
                missing.forEach { t ->
                    val url = t.artwork.url(1080) ?: t.artwork.sizes.lastOrNull()?.url ?: return@forEach
                    val bmp = runCatching {
                        val req = ImageRequest.Builder(context).data(url).size(1080, 1080).allowHardware(false).build()
                        loader.execute(req).image?.toBitmap()
                    }.getOrNull()
                    if (bmp != null) put(t.id.value, bmp)
                }
            }
        }
        if (loaded.isNotEmpty()) {
            artworkCache = artworkCache + loaded
            val newPals = withContext(Dispatchers.Default) {
                loaded.mapValues { (id, bmp) ->
                    if (id == currentTrack.id.value && customCardPhoto != null) {
                        paletteCache[id] ?: ShareCardPalette.fromBitmap(customCardPhoto)
                    } else {
                        ShareCardPalette.fromBitmap(bmp)
                    }
                }
            }
            paletteCache = paletteCache + newPals
        }
    }

    fun buildItems(): List<StoryCardRenderItem> = activeTracks.mapIndexed { idx, t ->
        val art = if (idx == 0 && customCardPhoto != null) customCardPhoto else artworkCache[t.id.value]
        val pal = paletteCache[t.id.value] ?: ShareCardPalette.defaultCoral()
        val url = if (t.id.source == "local") null else ShareLink.buildUrl(t, baseUrl = activeBaseUrl)
        StoryCardRenderItem(t, art, pal, if (idx == 0) snapshotPosMs else 0L, url)
    }

    // Crisp 720×1280 preview render (exact parity with 1080×1920 export, zero flicker)
    LaunchedEffect(activeTracks, artworkCache, paletteCache, customCardPhoto, customBgPhoto, state, snapshotPosMs, isDark, activeBaseUrl) {
        val items = buildItems()
        previewBitmap = withContext(Dispatchers.Default) {
            StoryStudioRenderer.render(
                context = context,
                items = items,
                state = state,
                customBg = customBgPhoto,
                width = 720,
                height = 1280,
                isLightUi = !isDark,
            )
        }
    }

    fun copyLinkWithHint(prefix: String) {
        val url = if (currentTrack.id.source == "local") null else ShareLink.buildUrl(currentTrack, baseUrl = activeBaseUrl)
        if (!url.isNullOrBlank()) {
            val text = ShareCardRenderer.buildShareText("Listen with me on OpenTone", currentTrack.title, currentTrack.artistLine, url)
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("OpenTone story link", text))
            Toast.makeText(context, "$prefix — Link copied, paste it after sending", Toast.LENGTH_LONG).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // Fix invisible status bar icons inside full-screen Compose Dialog window
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(studioBg)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // 1. Clean Photo-Editor Top Bar: Back | Undo | Redo | Export
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(48.dp, 48.dp).bouncyPress()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ink)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    enabled = undoStack.isNotEmpty(),
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(state)
                            state = undoStack.removeAt(undoStack.lastIndex)
                        }
                    },
                    modifier = Modifier.defaultMinSize(48.dp, 48.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) ink else muted.copy(alpha = 0.35f),
                    )
                }
                IconButton(
                    enabled = redoStack.isNotEmpty(),
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(state)
                            state = redoStack.removeAt(redoStack.lastIndex)
                        }
                    },
                    modifier = Modifier.defaultMinSize(48.dp, 48.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) ink else muted.copy(alpha = 0.35f),
                    )
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    onClick = { showExportSheet = true },
                    shape = CircleShape,
                    color = coral,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .defaultMinSize(minHeight = 40.dp)
                        .bouncyPress(),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("Export", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }

            // 2. Middle: ONLY the large centered 9:16 canvas (ZERO floating chips; guides appear ONLY while dragging)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isDark) Color(0xFF1A1A1F) else Color(0xFFF3E6E0))
                        .border(1.dp, borderCol, RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val anyDown = event.changes.any { it.pressed }
                                    if (!anyDown && isDragging) {
                                        isDragging = false
                                        snapCenterX = false
                                        snapCenterY = false
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, rotate ->
                                if (!isDragging) isDragging = true
                                var nx = (state.offsetX + pan.x / size.width.coerceAtLeast(1)).coerceIn(-0.34f, 0.34f)
                                var ny = (state.offsetY + pan.y / size.height.coerceAtLeast(1)).coerceIn(-0.34f, 0.34f)
                                snapCenterX = abs(nx) < 0.024f
                                snapCenterY = abs(ny) < 0.024f
                                if (snapCenterX) nx = 0f
                                if (snapCenterY) ny = 0f
                                val ns = (state.cardScale * zoom).coerceIn(0.55f, 1.50f)
                                val nr = (state.cardRotation + rotate).coerceIn(-45f, 45f)
                                state = state.copy(offsetX = nx, offsetY = ny, cardScale = ns, cardRotation = nr)
                            }
                        },
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Story Studio 9:16 preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = coral)
                        }
                    }

                    // Guides appear strictly while dragging — NEVER at rest, NEVER exported!
                    if (isDragging) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                            val safeCol = Color.White.copy(alpha = 0.42f)
                            drawLine(safeCol, Offset(0f, size.height * 0.14f), Offset(size.width, size.height * 0.14f), 1.2f, pathEffect = dash)
                            drawLine(safeCol, Offset(0f, size.height * 0.86f), Offset(size.width, size.height * 0.86f), 1.2f, pathEffect = dash)
                            if (snapCenterX) {
                                drawLine(coral, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2.2f)
                            }
                            if (snapCenterY) {
                                drawLine(coral, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.2f)
                            }
                        }
                    }
                }
            }

            // 3. Bottom Area: EITHER the single icon tool row OR the active compact tool panel (X | Title | ✓)
            Surface(
                color = barBg,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = if (isDark) 0.dp else 10.dp,
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = activeTool,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "storyToolPanel",
                ) { tool ->
                    if (tool == null) {
                        // Single clean row of 5 icon tools matching photo editor reference
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ToolBarIcon(Icons.Rounded.GridView, "Layout", ink, muted) { openTool(StoryTab.LAYOUT) }
                            ToolBarIcon(Icons.Rounded.Style, "Card", ink, muted) { openTool(StoryTab.CARD) }
                            ToolBarIcon(Icons.Rounded.PhotoLibrary, "Photo", ink, muted) { openTool(StoryTab.PHOTO) }
                            ToolBarIcon(Icons.Rounded.Image, "Background", ink, muted) { openTool(StoryTab.BACKGROUND) }
                            ToolBarIcon(Icons.Rounded.TextFields, "Text", ink, muted) { openTool(StoryTab.TEXT) }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Compact tool controls area
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                when (tool) {
                                    StoryTab.LAYOUT -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StoryLayoutMode.entries.forEach { lm ->
                                                OptionChip(
                                                    label = lm.label,
                                                    selected = state.layoutMode == lm,
                                                    coral = coral, coralSoft = coralSoft, chipBg = chipBg, ink = ink, borderCol = borderCol,
                                                    modifier = Modifier.weight(1f),
                                                ) { state = state.copy(layoutMode = lm) }
                                            }
                                        }
                                        if (state.layoutMode.maxCards > 1) {
                                            Text(
                                                text = "Songs (pick up to ${state.layoutMode.maxCards})",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ink,
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                items(candidateTracks, key = { "fan_${it.id.value}" }) { t ->
                                                    val picked = t.id.value in selectedIds
                                                    OptionChip(
                                                        label = t.title.take(18),
                                                        selected = picked,
                                                        coral = coral, coralSoft = coralSoft, chipBg = chipBg, ink = ink, borderCol = borderCol,
                                                    ) {
                                                        selectedIds = if (picked && selectedIds.size > 1) {
                                                            selectedIds - t.id.value
                                                        } else if (!picked) {
                                                            (selectedIds + t.id.value).takeLast(state.layoutMode.maxCards)
                                                        } else selectedIds
                                                    }
                                                }
                                            }
                                            PercentSlider("Spread", state.fanSpread, coral, ink, muted) {
                                                state = state.copy(fanSpread = it)
                                            }
                                        }
                                    }

                                    StoryTab.CARD -> {
                                        // Separate Card Type choice (Tall default vs Compact)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StoryCardForm.entries.forEach { form ->
                                                OptionChip(
                                                    label = form.label,
                                                    selected = state.cardForm == form,
                                                    coral = coral, coralSoft = coralSoft, chipBg = chipBg, ink = ink, borderCol = borderCol,
                                                    modifier = Modifier.weight(1f),
                                                ) { state = state.copy(cardForm = form) }
                                            }
                                        }
                                        // Card Theme swatches
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StoryCardTheme.entries.forEach { th ->
                                                OptionChip(th.label, state.cardTheme == th, coral, coralSoft, chipBg, ink, borderCol) {
                                                    state = state.copy(cardTheme = th)
                                                    if (th == StoryCardTheme.CUSTOM) customColorTarget = "card"
                                                }
                                            }
                                        }
                                        // Show/Hide toggles — HIDE Controls, Volume, and QR Code when Compact is selected!
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OptionChip("Progress", state.showProgress, coral, coralSoft, chipBg, ink, borderCol) { state = state.copy(showProgress = !state.showProgress) }
                                            OptionChip("Time", state.showTime, coral, coralSoft, chipBg, ink, borderCol) { state = state.copy(showTime = !state.showTime) }
                                            OptionChip("Logo", state.showLogo, coral, coralSoft, chipBg, ink, borderCol) { state = state.copy(showLogo = !state.showLogo) }
                                            if (state.cardForm == StoryCardForm.TALL) {
                                                OptionChip("Controls", state.showControls, coral, coralSoft, chipBg, ink, borderCol) { state = state.copy(showControls = !state.showControls) }
                                                OptionChip("Volume", state.showVolume, coral, coralSoft, chipBg, ink, borderCol) { state = state.copy(showVolume = !state.showVolume) }
                                                OptionChip("QR Code", state.showQrCode, coral, coralSoft, chipBg, ink, borderCol) { state = state.copy(showQrCode = !state.showQrCode) }
                                            }
                                        }
                                        PercentSlider("Size", (state.cardScale - 0.55f) / 0.95f, coral, ink, muted) {
                                            state = state.copy(cardScale = 0.55f + it * 0.95f)
                                        }
                                        DegreeSlider("Rotation", state.cardRotation, -45f..45f, coral, ink, muted) {
                                            state = state.copy(cardRotation = it)
                                        }
                                        PercentSlider("Corners", (state.cornerRadiusDp - 4f) / 40f, coral, ink, muted) {
                                            state = state.copy(cornerRadiusDp = 4f + it * 40f)
                                        }
                                        PercentSlider("Opacity", (state.cardOpacity - 0.45f) / 0.55f, coral, ink, muted) {
                                            state = state.copy(cardOpacity = 0.45f + it * 0.55f)
                                        }
                                        PercentSlider("Shadow", state.shadowAmount, coral, ink, muted) {
                                            state = state.copy(shadowAmount = it)
                                        }
                                        PercentSlider("Border", state.borderWidthDp / 6f, coral, ink, muted) {
                                            state = state.copy(borderWidthDp = it * 6f)
                                        }
                                        // Saved style presets
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("Presets", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ink)
                                            TextButton(onClick = { showPresetSaveDialog = true }, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) {
                                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = coral, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Save style", color = coral, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                        }
                                        if (savedPresets.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                savedPresets.forEach { preset ->
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = chipBg,
                                                        border = BorderStroke(1.dp, borderCol),
                                                        modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier
                                                                .clickable { state = preset.state.copy(caption = state.caption, stickers = state.stickers) }
                                                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                                        ) {
                                                            Text(preset.name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ink)
                                                            IconButton(
                                                                onClick = { savedPresets = StoryPresetStore.delete(context, preset.name) },
                                                                modifier = Modifier.size(28.dp),
                                                            ) {
                                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete preset", tint = muted, modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    StoryTab.PHOTO -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OptionChip(
                                                label = "Replace photo",
                                                selected = false,
                                                coral = coral, coralSoft = coralSoft, chipBg = chipBg, ink = ink, borderCol = borderCol,
                                                modifier = Modifier.weight(1f),
                                            ) { cardPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                            OptionChip(
                                                label = "Crop",
                                                selected = false,
                                                coral = coral, coralSoft = coralSoft, chipBg = chipBg, ink = ink, borderCol = borderCol,
                                                icon = Icons.Rounded.Crop,
                                                modifier = Modifier.weight(0.75f),
                                            ) {
                                                val src = customCardPhoto ?: artworkCache[currentTrack.id.value]
                                                if (src != null) {
                                                    pendingCrop = PendingCropTarget("card", src, StoryCropAspect.SQUARE)
                                                } else {
                                                    cardPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StoryPhotoFilter.entries.forEach { f ->
                                                OptionChip(f.label, state.photoFilter == f, coral, coralSoft, chipBg, ink, borderCol) {
                                                    state = state.copy(photoFilter = f)
                                                }
                                            }
                                        }
                                    }

                                    StoryTab.BACKGROUND -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StoryBgMode.entries.forEach { bg ->
                                                OptionChip(bg.label, state.bgMode == bg, coral, coralSoft, chipBg, ink, borderCol) {
                                                    if (bg == StoryBgMode.PHOTO && customBgPhoto == null) {
                                                        bgPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                    } else {
                                                        state = state.copy(bgMode = bg)
                                                    }
                                                }
                                            }
                                            if (state.bgMode == StoryBgMode.PHOTO) {
                                                OptionChip("Pick", false, coral, coralSoft, chipBg, ink, borderCol) {
                                                    bgPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                }
                                                customBgPhoto?.let { existing ->
                                                    OptionChip("Crop", false, coral, coralSoft, chipBg, ink, borderCol, icon = Icons.Rounded.Crop) {
                                                        pendingCrop = PendingCropTarget("bg", existing, StoryCropAspect.NINE_SIXTEEN)
                                                    }
                                                }
                                            }
                                        }
                                        // Hide color swatches unless Solid mode is selected!
                                        if (state.bgMode == StoryBgMode.SOLID) {
                                            StudioColorRow(STORY_SWATCHES, Color(state.customBgColor), coral, onPick = {
                                                state = state.copy(customBgColor = it.toArgb())
                                            }, onCustom = { customColorTarget = "bg" })
                                        }
                                        PercentSlider("Dim", state.bgDim, coral, ink, muted) {
                                            state = state.copy(bgDim = it)
                                        }
                                        // Hide Blur slider unless Blurred or Photo background is active!
                                        if (state.bgMode == StoryBgMode.BLURRED || state.bgMode == StoryBgMode.PHOTO) {
                                            PercentSlider("Blur", state.bgBlur, coral, ink, muted) {
                                                state = state.copy(bgBlur = it)
                                            }
                                        }
                                    }

                                    StoryTab.TEXT -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OptionChip("+ Text", false, coral, coralSoft, chipBg, ink, borderCol) { showStickerDialog = true }
                                            if (availableLyricLines.isNotEmpty()) {
                                                OptionChip("+ Lyrics", false, coral, coralSoft, chipBg, ink, borderCol, icon = Icons.Rounded.Lyrics) { showLyricsPicker = true }
                                            }
                                            STORY_EMOJI_CHOICES.forEach { em ->
                                                OptionChip(em, false, coral, coralSoft, chipBg, ink, borderCol) {
                                                    val st = StorySticker(
                                                        id = System.nanoTime(),
                                                        text = em,
                                                        isEmoji = true,
                                                        colorArgb = 0xFFFFFFFF.toInt(),
                                                        offsetX = ((state.stickers.size % 3) - 1) * 0.16f,
                                                        offsetY = -0.34f + (state.stickers.size % 2) * 0.08f,
                                                    )
                                                    state = state.copy(stickers = state.stickers + st)
                                                }
                                            }
                                        }
                                        OutlinedTextField(
                                            value = state.caption,
                                            onValueChange = { state = state.copy(caption = it.take(120)) },
                                            label = { Text("Caption (Bangla supported)") },
                                            singleLine = false,
                                            maxLines = 2,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StoryFontChoice.entries.forEach { font ->
                                                OptionChip(font.label, state.captionFont == font, coral, coralSoft, chipBg, ink, borderCol) {
                                                    state = state.copy(captionFont = font)
                                                }
                                            }
                                        }
                                        StudioColorRow(STORY_SWATCHES, Color(state.captionColor), coral, onPick = {
                                            state = state.copy(captionColor = it.toArgb())
                                        }, onCustom = { customColorTarget = "text" })
                                        if (state.stickers.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                state.stickers.forEach { st ->
                                                    Surface(shape = CircleShape, color = coralSoft) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                        ) {
                                                            Text(st.text.take(14), style = MaterialTheme.typography.labelSmall, color = ink, maxLines = 1)
                                                            IconButton(
                                                                onClick = { state = state.copy(stickers = state.stickers.filterNot { it.id == st.id }) },
                                                                modifier = Modifier.size(26.dp),
                                                            ) {
                                                                Icon(Icons.Rounded.Close, contentDescription = "Remove sticker", tint = ink, modifier = Modifier.size(14.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Reference-style panel commit bar: X | Tool Name | ✓
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(borderCol),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = ::cancelTool, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = ink)
                                }
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ink,
                                )
                                IconButton(onClick = ::applyTool, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Apply", tint = coral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Export bottom sheet: Add to Story | Save | Share
    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = barBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Export Story", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = ink)
                Text("1080 × 1920 silent PNG · no editor guides included", style = MaterialTheme.typography.bodySmall, color = muted)
                Spacer(Modifier.height(2.dp))
                ExportRowButton(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Add to Story",
                    subtitle = "Opens Instagram Stories & copies song link",
                    bg = coral,
                    fg = Color.White,
                    enabled = !busy,
                ) {
                    busy = true
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) {
                            StoryStudioRenderer.render(context, buildItems(), state, customBgPhoto, 1080, 1920, !isDark)
                        }
                        val ok = withContext(Dispatchers.IO) { launchInstagramStory(context, bmp) }
                        busy = false
                        showExportSheet = false
                        copyLinkWithHint(if (ok) "Added to Instagram" else "Instagram not installed")
                    }
                }
                ExportRowButton(
                    icon = Icons.Rounded.Download,
                    title = "Save",
                    subtitle = "Save high-resolution PNG to Pictures/OpenTone",
                    bg = chipBg,
                    fg = ink,
                    enabled = !busy,
                ) {
                    busy = true
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) {
                            StoryStudioRenderer.render(context, buildItems(), state, customBgPhoto, 1080, 1920, !isDark)
                        }
                        val ok = withContext(Dispatchers.IO) {
                            ShareCardRenderer.saveToGallery(context, bmp, "Story_${currentTrack.title}")
                        }
                        busy = false
                        showExportSheet = false
                        Toast.makeText(context, if (ok) "Saved to Pictures/OpenTone" else "Could not save", Toast.LENGTH_SHORT).show()
                    }
                }
                ExportRowButton(
                    icon = Icons.Rounded.Share,
                    title = "Share",
                    subtitle = "Send via Android share sheet & copy link",
                    bg = chipBg,
                    fg = ink,
                    enabled = !busy,
                ) {
                    busy = true
                    scope.launch {
                        copyLinkWithHint("Opening share sheet")
                        val bmp = withContext(Dispatchers.Default) {
                            StoryStudioRenderer.render(context, buildItems(), state, customBgPhoto, 1080, 1920, !isDark)
                        }
                        val url = if (currentTrack.id.source == "local") null else ShareLink.buildUrl(currentTrack, baseUrl = activeBaseUrl)
                        withContext(Dispatchers.IO) {
                            ShareCardRenderer.shareViaSheet(
                                context, bmp, "Listen with me on OpenTone", currentTrack.title,
                                currentTrack.artistLine, url, "opentone_story.png",
                            )
                        }
                        busy = false
                        showExportSheet = false
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // Real interactive Crop screen (NEVER auto-crops without letting user adjust!)
    pendingCrop?.let { req ->
        StoryCropDialog(
            sourceBitmap = req.bitmap,
            initialAspect = req.aspect,
            isDark = isDark,
            onCancel = { pendingCrop = null },
            onApply = { cropped ->
                pendingCrop = null
                if (req.target == "card") {
                    customCardPhoto = cropped
                    scope.launch {
                        val pal = withContext(Dispatchers.Default) { ShareCardPalette.fromBitmap(cropped) }
                        paletteCache = paletteCache + (currentTrack.id.value to pal)
                    }
                } else {
                    customBgPhoto = cropped
                    state = state.copy(bgMode = StoryBgMode.PHOTO)
                }
            },
        )
    }

    // Add Lyrics sticker picker
    if (showLyricsPicker && availableLyricLines.isNotEmpty()) {
        val chosenLines = remember { mutableStateListOf<Int>() }
        GlassDialog(
            onDismissRequest = { showLyricsPicker = false },
            title = "Add Lyrics",
            subtitle = "Pick up to 3 lines (silent image sticker).",
            confirmButton = {
                Button(
                    onClick = {
                        val text = chosenLines.sorted().mapNotNull { availableLyricLines.getOrNull(it) }.joinToString("\n")
                        if (text.isNotBlank()) {
                            state = state.copy(
                                stickers = state.stickers + StorySticker(
                                    id = System.nanoTime(),
                                    text = text,
                                    isEmoji = false,
                                    colorArgb = if (isDark) 0xFFFFFFFF.toInt() else 0xFF161618.toInt(),
                                    font = state.captionFont,
                                    offsetY = -0.34f,
                                ),
                            )
                        }
                        showLyricsPicker = false
                    },
                    shape = CircleShape,
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showLyricsPicker = false }) { Text("Cancel") } },
        ) {
            LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(availableLyricLines.indices.toList()) { idx ->
                    val picked = idx in chosenLines
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (picked) coralSoft else chipBg,
                        border = BorderStroke(1.dp, if (picked) coral else borderCol),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).clickable {
                            if (picked) chosenLines.remove(idx)
                            else if (chosenLines.size < 3) chosenLines.add(idx)
                        },
                    ) {
                        Text(
                            text = availableLyricLines[idx],
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal),
                            color = ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }

    // Add text sticker dialog
    if (showStickerDialog) {
        var stickerText by remember { mutableStateOf("") }
        GlassDialog(
            onDismissRequest = { showStickerDialog = false },
            title = "Add text sticker",
            subtitle = "Supports English and Bangla.",
            confirmButton = {
                Button(
                    onClick = {
                        if (stickerText.isNotBlank()) {
                            state = state.copy(
                                stickers = state.stickers + StorySticker(
                                    id = System.nanoTime(),
                                    text = stickerText.trim(),
                                    isEmoji = false,
                                    colorArgb = state.captionColor,
                                    font = state.captionFont,
                                    offsetY = -0.34f,
                                ),
                            )
                        }
                        showStickerDialog = false
                    },
                    shape = CircleShape,
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showStickerDialog = false }) { Text("Cancel") } },
        ) {
            OutlinedTextField(
                value = stickerText,
                onValueChange = { stickerText = it.take(80) },
                label = { Text("Sticker text") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Save style preset dialog
    if (showPresetSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        GlassDialog(
            onDismissRequest = { showPresetSaveDialog = false },
            title = "Save style preset",
            subtitle = "Save current card, colors, filter & toggles.",
            confirmButton = {
                Button(
                    onClick = {
                        savedPresets = StoryPresetStore.save(context, presetName.ifBlank { "My Style" }, state)
                        showPresetSaveDialog = false
                        Toast.makeText(context, "Preset saved", Toast.LENGTH_SHORT).show()
                    },
                    shape = CircleShape,
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showPresetSaveDialog = false }) { Text("Cancel") } },
        ) {
            OutlinedTextField(
                value = presetName,
                onValueChange = { presetName = it.take(24) },
                label = { Text("Preset name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Custom RGB color picker
    customColorTarget?.let { target ->
        val initial = when (target) {
            "card" -> Color(state.customCardColor)
            "bg" -> Color(state.customBgColor)
            else -> Color(state.captionColor)
        }
        var r by remember(target) { mutableStateOf(initial.red) }
        var g by remember(target) { mutableStateOf(initial.green) }
        var b by remember(target) { mutableStateOf(initial.blue) }
        val picked = Color(r, g, b, 1f)
        GlassDialog(
            onDismissRequest = { customColorTarget = null },
            title = "Custom color",
            subtitle = "Adjust RGB channels (0–100).",
            confirmButton = {
                Button(
                    onClick = {
                        val argb = picked.toArgb()
                        when (target) {
                            "card" -> state = state.copy(cardTheme = StoryCardTheme.CUSTOM, customCardColor = argb)
                            "bg" -> state = state.copy(bgMode = StoryBgMode.SOLID, customBgColor = argb)
                            else -> state = state.copy(captionColor = argb)
                        }
                        customColorTarget = null
                    },
                    shape = CircleShape,
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { customColorTarget = null }) { Text("Cancel") } },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(picked)
                    .border(1.dp, borderCol, RoundedCornerShape(12.dp)),
            )
            PercentSlider("Red", r, Color(0xFFE53935), ink, muted) { r = it }
            PercentSlider("Green", g, Color(0xFF43A047), ink, muted) { g = it }
            PercentSlider("Blue", b, Color(0xFF1E88E5), ink, muted) { b = it }
        }
    }
}

@Composable
private fun ToolBarIcon(
    icon: ImageVector,
    label: String,
    ink: Color,
    muted: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = muted,
            maxLines = 1,
        )
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    coral: Color,
    coralSoft: Color,
    chipBg: Color,
    ink: Color,
    borderCol: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) coralSoft else chipBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) coral else borderCol),
        modifier = modifier.defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (selected) coral else ink, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold),
                color = if (selected) coral else ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PercentSlider(
    label: String,
    value01: Float,
    coral: Color,
    ink: Color,
    muted: Color,
    onChange: (Float) -> Unit,
) {
    val clamped = value01.coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = ink)
            Text("${(clamped * 100f).roundToInt()}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = muted)
        }
        Slider(
            value = clamped,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = coral,
                activeTrackColor = coral,
                inactiveTrackColor = coral.copy(alpha = 0.22f),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DegreeSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    coral: Color,
    ink: Color,
    muted: Color,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = ink)
            Text("${value.roundToInt()}°", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = muted)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = coral,
                activeTrackColor = coral,
                inactiveTrackColor = coral.copy(alpha = 0.22f),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StudioColorRow(
    swatches: List<Color>,
    selected: Color,
    coral: Color,
    onPick: (Color) -> Unit,
    onCustom: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        swatches.forEach { c ->
            val isSel = c.toArgb() == selected.toArgb()
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) coral else Color.Gray.copy(alpha = 0.35f), CircleShape)
                    .clickable { onPick(c) },
            )
        }
        Surface(
            onClick = onCustom,
            shape = CircleShape,
            color = coral.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, coral.copy(alpha = 0.5f)),
            modifier = Modifier.defaultMinSize(minHeight = 36.dp),
        ) {
            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = coral, modifier = Modifier.size(14.dp))
                Text("Custom", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = coral)
            }
        }
    }
}

@Composable
private fun ExportRowButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bg: Color,
    fg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        enabled = enabled,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.78f))
            }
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
