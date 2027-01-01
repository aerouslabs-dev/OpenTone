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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soft radial coral glow behind active nav pills, play buttons, focused cards, or artwork.
 */
fun Modifier.coralGlow(
    enabled: Boolean,
    color: Color,
    alpha: Float = 0.36f,
    spread: Dp = 18.dp,
): Modifier = if (!enabled) {
    this
} else {
    this.drawBehind {
        val r = (size.maxDimension / 2f) + spread.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.32f), Color.Transparent),
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
    }
}

/**
 * Shared real translucent glass panel WITHOUT shadowElevation on transparent surfaces
 * (eliminates Skia's inner shadow rectangle artifact).
 */
@Composable
fun OpenToneGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    glow: Boolean = false,
    glowColor: Color = LocalOpenTonePalette.current.primary,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val glassBrush = when {
        palette.isBlackGlass -> Brush.linearGradient(
            listOf(Color(0x99141418), Color(0x780C0C10)),
        )
        palette.isDark -> Brush.linearGradient(
            listOf(Color(0xB8211E20), Color(0x94161518)),
        )
        else -> Brush.linearGradient(
            listOf(Color(0xC8FFFFFF), Color(0x99FFF7F2)),
        )
    }
    val resolvedBorderColor = borderColor ?: when {
        glow -> glowColor.copy(alpha = 0.72f)
        palette.isBlackGlass -> Color.White.copy(alpha = 0.16f)
        palette.isDark -> Color.White.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.88f)
    }

    Box(
        modifier = modifier
            .coralGlow(enabled = glow, color = glowColor, alpha = 0.28f, spread = 16.dp)
            .clip(shape)
            .background(brush = glassBrush, shape = shape)
            .border(BorderStroke(1.dp, resolvedBorderColor), shape),
        content = content,
    )
}

/**
 * Animated editorial coral & charcoal wave backdrop with slowly moving waves, orbs, and vinyl.
 * Respects [reduceMotion] cleanly.
 */
@Composable
fun AnimatedWaveBackdrop(
    reduceMotion: Boolean,
    glowEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val phase = if (reduceMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "waveDrift")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wavePhase",
        )
        p
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val dx = sin(phase) * 18f
        val dy = cos(phase) * 14f

        // Base warm gradient wash so Black Glass shows depth behind translucent cards
        if (palette.isBlackGlass) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = if (glowEnabled) 0.22f else 0.12f),
                        Color(0xFF0A0607),
                        Color.Black,
                    ),
                    center = Offset(w * 0.24f + dx, h * 0.28f + dy),
                    radius = w * 0.78f,
                ),
            )
        }

        // Top-left layered coral & charcoal waves (kept compact so page headers always stay high-contrast)
        val softWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.34f + dx, 0f)
            cubicTo(w * 0.24f + dx, h * 0.11f + dy, w * 0.16f, h * 0.10f + dy, w * 0.10f, h * 0.19f)
            cubicTo(w * 0.05f, h * 0.26f, w * 0.025f, h * 0.31f, 0f, h * 0.36f + dy)
            close()
        }
        drawPath(softWave, palette.primary.copy(alpha = if (palette.isDark) 0.16f else 0.14f))

        val coralWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.21f + dx * 0.5f, 0f)
            cubicTo(w * 0.15f + dx * 0.4f, h * 0.08f, w * 0.09f, h * 0.08f + dy * 0.4f, w * 0.045f, h * 0.16f)
            cubicTo(w * 0.02f, h * 0.20f, w * 0.01f, h * 0.23f, 0f, h * 0.26f)
            close()
        }
        drawPath(coralWave, palette.primary.copy(alpha = if (palette.isDark) 0.28f else 0.62f))

        val darkWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.09f, 0f)
            cubicTo(w * 0.065f, h * 0.055f + dy * 0.3f, w * 0.04f, h * 0.075f, w * 0.02f, h * 0.11f)
            lineTo(0f, h * 0.14f)
            close()
        }
        drawPath(darkWave, (if (palette.isDark) Color(0xFF1F1F26) else Color(0xFF161618)).copy(alpha = 0.86f))

        // Bottom-right sweeping coral wave + floating vinyl silhouette
        val brWave = Path().apply {
            moveTo(w * 0.54f - dx, h)
            cubicTo(w * 0.66f, h * 0.80f - dy, w * 0.80f, h * 0.72f - dy * 0.5f, w, h * 0.66f)
            lineTo(w, h)
            close()
        }
        drawPath(brWave, palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.22f))

        val vinylCenter = Offset(w * 0.93f - dx * 0.4f, h * 0.90f - dy * 0.4f)
        val vinylRadius = (h * 0.22f).coerceAtLeast(124f)
        drawCircle(
            color = (if (palette.isDark) Color(0xFF1A1A21) else Color(0xFF161618)).copy(alpha = 0.26f),
            radius = vinylRadius,
            center = vinylCenter,
        )
        drawCircle(
            color = palette.primary.copy(alpha = 0.30f),
            radius = vinylRadius * 0.34f,
            center = vinylCenter,
        )
        drawCircle(
            color = palette.outlineVariant.copy(alpha = 0.45f),
            radius = vinylRadius * 0.72f,
            center = vinylCenter,
            style = Stroke(width = 1.4f),
        )

        // Subtle floating coral orbs
        if (glowEnabled) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primary.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(w * 0.16f - dx, h * 0.68f + dy),
                    radius = 22f,
                ),
                radius = 22f,
                center = Offset(w * 0.16f - dx, h * 0.68f + dy),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primary.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.86f + dx, h * 0.24f - dy),
                    radius = 26f,
                ),
                radius = 26f,
                center = Offset(w * 0.86f + dx, h * 0.24f - dy),
            )
        }
    }
}

/**
 * Thin, rounded interactive slider replacing thick Material sliders for seek & volume bars.
 */
@Composable
fun ThinRoundedSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trackHeight: Dp = 4.dp,
    thumbRadius: Dp = 6.dp,
    activeColor: Color = LocalOpenTonePalette.current.primary,
    inactiveColor: Color = LocalOpenTonePalette.current.waveInactive,
) {
    val clamped = value.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .height(20.dp)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    if (size.width > 0) {
                        onValueChange((pos.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onValueChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val totalW = maxWidth
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height / 2f
            val th = trackHeight.toPx()
            val tr = thumbRadius.toPx()
            val activeW = (size.width * clamped).coerceIn(0f, size.width)
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, cy - th / 2f),
                size = Size(size.width, th),
                cornerRadius = CornerRadius(th / 2f, th / 2f),
            )
            if (activeW > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - th / 2f),
                    size = Size(activeW, th),
                    cornerRadius = CornerRadius(th / 2f, th / 2f),
                )
            }
            drawCircle(
                color = Color.White,
                radius = tr + 1.5f,
                center = Offset(activeW.coerceIn(tr, (size.width - tr).coerceAtLeast(tr)), cy),
            )
            drawCircle(
                color = activeColor,
                radius = tr,
                center = Offset(activeW.coerceIn(tr, (size.width - tr).coerceAtLeast(tr)), cy),
            )
        }
        // Keep compiler happy about totalW reference
        if (totalW < 0.dp) Box(Modifier.size(0.dp).offset(0.dp))
    }
}
