package com.aerouslabs.opentone.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.aerouslabs.opentone.share.StoryCropAspect
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Real interactive Crop screen matching the photo editor reference:
 * - Pinch zoom, pan, straight rotation dial (`-45°..+45°`), 90° rotate step, Flip H/V
 * - Aspect ratios: `Free`, `Original`, `1:1`, `3:4`, `9:16`
 * - Crisp corner-handle crop frame with darkened exterior mask
 * - Bottom bar: `X` cancel | `Crop` | `✓` apply (outputs high-res cropped [Bitmap])
 */
@Composable
fun StoryCropDialog(
    sourceBitmap: Bitmap,
    initialAspect: StoryCropAspect = StoryCropAspect.FREE,
    isDark: Boolean,
    onCancel: () -> Unit,
    onApply: (Bitmap) -> Unit,
) {
    val bg = if (isDark) Color(0xFF0F0F12) else Color(0xFFFCF6F2)
    val panel = if (isDark) Color(0xFF1A1A1F) else Color(0xFFFFFFFF)
    val ink = if (isDark) Color(0xFFF5F5F7) else Color(0xFF161618)
    val muted = if (isDark) Color(0xFFA2A5B5) else Color(0xFF6B6568)
    val coral = Color(0xFFFF6F61)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF161618).copy(alpha = 0.10f)

    var aspect by remember { mutableStateOf(initialAspect) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var quarterTurns by remember { mutableStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
    val origRatio = remember(sourceBitmap) { sourceBitmap.width.toFloat() / sourceBitmap.height.coerceAtLeast(1).toFloat() }
    val effectiveOrigRatio = if (quarterTurns % 2 == 0) origRatio else 1f / origRatio.coerceAtLeast(0.01f)
    val targetRatio = when (aspect) {
        StoryCropAspect.FREE -> effectiveOrigRatio
        StoryCropAspect.ORIGINAL -> effectiveOrigRatio
        else -> aspect.ratio ?: effectiveOrigRatio
    }

    fun computeCropRect(w: Float, h: Float): Rect {
        val pad = 36f
        val maxW = (w - pad * 2f).coerceAtLeast(80f)
        val maxH = (h - pad * 2f).coerceAtLeast(80f)
        val cw: Float
        val ch: Float
        if (maxW / maxH > targetRatio) {
            ch = maxH
            cw = ch * targetRatio
        } else {
            cw = maxW
            ch = cw / targetRatio
        }
        return Rect(
            left = (w - cw) / 2f,
            top = (h - ch) / 2f,
            right = (w + cw) / 2f,
            bottom = (h + ch) / 2f,
        )
    }

    fun renderCroppedResult(): Bitmap {
        val cw = canvasSize.width.toFloat().coerceAtLeast(1f)
        val ch = canvasSize.height.toFloat().coerceAtLeast(1f)
        val cropRect = computeCropRect(cw, ch)
        val outMax = 1600f
        val outW: Int
        val outH: Int
        if (cropRect.width >= cropRect.height) {
            outW = outMax.toInt()
            outH = (outMax * (cropRect.height / cropRect.width)).roundToInt().coerceAtLeast(64)
        } else {
            outH = outMax.toInt()
            outW = (outMax * (cropRect.width / cropRect.height)).roundToInt().coerceAtLeast(64)
        }
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val scaleOut = outW / cropRect.width
        val baseFit = max(cropRect.width / sourceBitmap.width.toFloat(), cropRect.height / sourceBitmap.height.toFloat())
        val totalScale = baseFit * zoom * scaleOut

        val m = Matrix().apply {
            postTranslate(-sourceBitmap.width / 2f, -sourceBitmap.height / 2f)
            postScale(if (flipH) -totalScale else totalScale, if (flipV) -totalScale else totalScale)
            postRotate(quarterTurns * 90f + rotationDeg)
            postTranslate(outW / 2f + panX * scaleOut, outH / 2f + panY * scaleOut)
        }
        c.drawColor(android.graphics.Color.BLACK)
        c.drawBitmap(sourceBitmap, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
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
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar: Rotate 90, Flip H, Flip V, Reset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Adjust photo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ink, modifier = Modifier.padding(start = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { quarterTurns = (quarterTurns + 1) % 4 }, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90°", tint = ink)
                    }
                    IconButton(onClick = { flipH = !flipH }, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                        Icon(Icons.Rounded.Flip, contentDescription = "Flip horizontal", tint = if (flipH) coral else ink)
                    }
                    IconButton(onClick = { flipV = !flipV }, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Flip vertical", tint = if (flipV) coral else ink)
                    }
                    Surface(
                        onClick = {
                            zoom = 1f; panX = 0f; panY = 0f; rotationDeg = 0f; quarterTurns = 0; flipH = false; flipV = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = panel,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.align(Alignment.CenterVertically),
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            // Interactive crop stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, gestureRot ->
                            zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            panX = (panX + pan.x).coerceIn(-600f, 600f)
                            panY = (panY + pan.y).coerceIn(-600f, 600f)
                            rotationDeg = (rotationDeg + gestureRot).coerceIn(-45f, 45f)
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cropRect = computeCropRect(size.width, size.height)
                    val baseFit = max(cropRect.width / sourceBitmap.width.toFloat(), cropRect.height / sourceBitmap.height.toFloat())
                    val totalScale = baseFit * zoom

                    // Draw transformed bitmap
                    val drawW = sourceBitmap.width * totalScale
                    val drawH = sourceBitmap.height * totalScale
                    val cx = size.width / 2f + panX
                    val cy = size.height / 2f + panY

                    drawContext.canvas.save()
                    drawContext.canvas.translate(cx, cy)
                    drawContext.canvas.rotate(quarterTurns * 90f + rotationDeg)
                    drawContext.canvas.scale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset((-drawW / 2f).roundToInt(), (-drawH / 2f).roundToInt()),
                        dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                    )
                    drawContext.canvas.restore()

                    // Dimmed mask outside crop frame
                    val maskPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, size.width, size.height))
                        addRect(cropRect)
                    }
                    drawPath(maskPath, color = Color.Black.copy(alpha = 0.56f))

                    // Rule-of-thirds faint grid inside crop frame
                    val gridCol = Color.White.copy(alpha = 0.35f)
                    for (i in 1..2) {
                        val gx = cropRect.left + cropRect.width * i / 3f
                        val gy = cropRect.top + cropRect.height * i / 3f
                        drawLine(gridCol, Offset(gx, cropRect.top), Offset(gx, cropRect.bottom), strokeWidth = 1f)
                        drawLine(gridCol, Offset(cropRect.left, gy), Offset(cropRect.right, gy), strokeWidth = 1f)
                    }

                    // Crisp outline + coral corner handles (matching photo editor reference)
                    drawRect(color = Color.White.copy(alpha = 0.75f), topLeft = cropRect.topLeft, size = cropRect.size, style = Stroke(1.5f))
                    val hLen = 22.dp.toPx()
                    val hStroke = 3.5.dp.toPx()
                    // Top-left
                    drawLine(coral, cropRect.topLeft, cropRect.topLeft + Offset(hLen, 0f), strokeWidth = hStroke, cap = StrokeCap.Round)
                    drawLine(coral, cropRect.topLeft, cropRect.topLeft + Offset(0f, hLen), strokeWidth = hStroke, cap = StrokeCap.Round)
                    // Top-right
                    val tr = Offset(cropRect.right, cropRect.top)
                    drawLine(coral, tr, tr + Offset(-hLen, 0f), strokeWidth = hStroke, cap = StrokeCap.Round)
                    drawLine(coral, tr, tr + Offset(0f, hLen), strokeWidth = hStroke, cap = StrokeCap.Round)
                    // Bottom-left
                    val bl = Offset(cropRect.left, cropRect.bottom)
                    drawLine(coral, bl, bl + Offset(hLen, 0f), strokeWidth = hStroke, cap = StrokeCap.Round)
                    drawLine(coral, bl, bl + Offset(0f, -hLen), strokeWidth = hStroke, cap = StrokeCap.Round)
                    // Bottom-right
                    val br = cropRect.bottomRight
                    drawLine(coral, br, br + Offset(-hLen, 0f), strokeWidth = hStroke, cap = StrokeCap.Round)
                    drawLine(coral, br, br + Offset(0f, -hLen), strokeWidth = hStroke, cap = StrokeCap.Round)
                }
            }

            // Bottom Crop Controls panel (matching middle & right reference phones)
            Surface(color = panel, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), border = BorderStroke(1.dp, borderCol)) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    // Angle badge + smooth straight rotation slider (-45° .. +45°)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = bg, border = BorderStroke(1.dp, borderCol)) {
                            Text(
                                text = "${rotationDeg.roundToInt()}°",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ink,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        Slider(
                            value = rotationDeg,
                            onValueChange = { rotationDeg = it },
                            valueRange = -45f..45f,
                            colors = SliderDefaults.colors(thumbColor = coral, activeTrackColor = coral, inactiveTrackColor = coral.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Aspect ratio row: Free, Original, 1:1, 3:4, 9:16
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StoryCropAspect.entries.forEach { a ->
                            val selected = aspect == a
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) coral else bg,
                                border = BorderStroke(1.dp, if (selected) coral else borderCol),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 60.dp, minHeight = 44.dp)
                                    .clickable { aspect = a; panX = 0f; panY = 0f },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    Text(
                                        text = a.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else ink,
                                    )
                                }
                            }
                        }
                    }

                    // Reference-style bottom commit bar: X | Crop | ✓
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onCancel, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel crop", tint = ink)
                        }
                        Text("Crop", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ink)
                        IconButton(onClick = { onApply(renderCroppedResult()) }, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                            Icon(Icons.Rounded.Check, contentDescription = "Apply crop", tint = coral)
                        }
                    }
                }
            }
        }
    }
}
