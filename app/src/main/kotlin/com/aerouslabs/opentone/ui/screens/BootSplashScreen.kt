package com.aerouslabs.opentone.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerouslabs.opentone.core.designsystem.motion.rememberShouldAnimateLooping
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Vector-only 3-second OpenTone v7.0 animated splash screen matching the coral/charcoal design sheet:
 * - 0.0–0.6s: corner vinyl waves slide in; soft circles fade in.
 * - 0.3–1.2s: two logo crescents rotate into place, rings ripple outward.
 * - 1.0–1.6s: wordmark (with play-in-O and 3-bar coral E) and tagline rise and fade in.
 * - 1.4–2.0s: "Your Music. Your Vibe." appears; curved coral underline draws itself.
 * - 1.8s+: equalizer bars bounce, headphone pill slides up, sparkles twinkle, loading ring spins.
 * - Last 0.3s: smooth fade into the next screen (handled by caller / AnimatedVisibility).
 */
@Composable
fun BootSplashScreen(
    reduceMotion: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val bgColor = palette.background
    val outerColor = palette.logoOuter
    val coral = palette.logoInner
    val softCoral = coral.copy(alpha = if (palette.isDark) 0.14f else 0.16f)
    val faintRing = if (palette.isDark) Color.White.copy(alpha = 0.09f) else palette.onBackground.copy(alpha = 0.08f)
    val subtleText = palette.onSurfaceVariant

    val wavesSlide = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val circlesAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val outerRot = remember { Animatable(if (reduceMotion) 0f else -135f) }
    val innerRot = remember { Animatable(if (reduceMotion) 0f else 155f) }
    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val rippleProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val wordmarkProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val vibeAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val underlineProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val bottomElementsProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(350L)
            onFinished()
            return@LaunchedEffect
        }
        val outCubic = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        // 0.0 - 0.6s: corner waves slide in; soft circles fade in
        launch { wavesSlide.animateTo(1f, tween(600, easing = outCubic)) }
        launch { circlesAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }

        // 0.3 - 1.2s: two logo crescents rotate into place, rings ripple outward
        launch {
            delay(300L)
            launch { logoAlpha.animateTo(1f, tween(400, easing = outCubic)) }
            launch { outerRot.animateTo(0f, tween(900, easing = outCubic)) }
            launch { innerRot.animateTo(0f, tween(900, easing = outCubic)) }
            launch { rippleProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        }

        // 1.0 - 1.6s: wordmark and tagline rise and fade in
        launch {
            delay(1000L)
            wordmarkProgress.animateTo(1f, tween(600, easing = outCubic))
        }

        // 1.4 - 2.0s: "Your Music. Your Vibe." appears; underline draws itself
        launch {
            delay(1400L)
            launch { vibeAlpha.animateTo(1f, tween(420, easing = outCubic)) }
            delay(120L)
            underlineProgress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }

        // 1.8s onward: equalizer bars, headphone pill, sparkles, loading ring
        launch {
            delay(1800L)
            bottomElementsProgress.animateTo(1f, tween(450, easing = outCubic))
        }

        delay(2700L)
        onFinished()
    }

    val animateLoops = rememberShouldAnimateLooping(!reduceMotion)
    val eqPhase: Float
    val spinnerAngle: Float
    val sparklePulse: Float
    if (animateLoops) {
        val loopTransition = rememberInfiniteTransition(label = "splashLoops")
        eqPhase = loopTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
            label = "splashEqPhase",
        ).value
        spinnerAngle = loopTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Restart),
            label = "splashSpinner",
        ).value
        sparklePulse = loopTransition.animateFloat(
            initialValue = 0.6f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "splashSparkle",
        ).value
    } else {
        eqPhase = 0f
        spinnerAngle = 0f
        sparklePulse = 1f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        // Background soft circles + corner vinyl waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cAlpha = circlesAlpha.value

            // Soft blush translucent circles
            if (cAlpha > 0.01f) {
                drawCircle(
                    color = softCoral.copy(alpha = softCoral.alpha * cAlpha),
                    radius = w * 0.34f,
                    center = Offset(w * 0.96f, h * 0.14f),
                )
                drawCircle(
                    color = softCoral.copy(alpha = softCoral.alpha * 0.72f * cAlpha),
                    radius = w * 0.25f,
                    center = Offset(w * 0.90f, h * 0.11f),
                )
                drawCircle(
                    color = softCoral.copy(alpha = softCoral.alpha * cAlpha),
                    radius = w * 0.36f,
                    center = Offset(w * 0.02f, h * 0.74f),
                )
                drawCircle(
                    color = softCoral.copy(alpha = softCoral.alpha * 0.65f * cAlpha),
                    radius = w * 0.30f,
                    center = Offset(w * 0.98f, h * 0.68f),
                )

                // Top-right twinkling 4-point sparkle
                val spScale = if (reduceMotion) 1f else sparklePulse
                drawSparkle(
                    center = Offset(w * 0.92f, h * 0.165f),
                    radius = 13.dp.toPx() * spScale,
                    color = coral.copy(alpha = 0.62f * cAlpha),
                )
            }

            // Corner waves sliding in from top-left and bottom-right
            val slideOff = (1f - wavesSlide.value) * w * 0.42f
            val topCoralWave = Path().apply {
                moveTo(-slideOff, 0f)
                lineTo(w * 0.52f - slideOff, 0f)
                cubicTo(
                    w * 0.40f - slideOff, h * 0.10f,
                    w * 0.22f - slideOff, h * 0.15f,
                    -slideOff, h * 0.20f,
                )
                close()
            }
            drawPath(topCoralWave, color = coral)

            val topVinyl = Path().apply {
                moveTo(-slideOff, 0f)
                lineTo(w * 0.38f - slideOff, 0f)
                cubicTo(
                    w * 0.28f - slideOff, h * 0.08f,
                    w * 0.16f - slideOff, h * 0.13f,
                    -slideOff, h * 0.16f,
                )
                close()
            }
            drawPath(topVinyl, color = if (palette.isDark) Color(0xFF1C1C20) else outerColor)
            // Subtle vinyl grooves on top-left corner
            for (g in 1..2) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = w * (0.20f + g * 0.045f),
                    center = Offset(-slideOff, 0f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            val botCoralWave = Path().apply {
                moveTo(w + slideOff, h)
                lineTo(w * 0.36f + slideOff, h)
                cubicTo(
                    w * 0.56f + slideOff, h * 0.90f,
                    w * 0.78f + slideOff, h * 0.85f,
                    w + slideOff, h * 0.80f,
                )
                close()
            }
            drawPath(botCoralWave, color = coral)

            val botVinyl = Path().apply {
                moveTo(w + slideOff, h)
                lineTo(w * 0.58f + slideOff, h)
                cubicTo(
                    w * 0.68f + slideOff, h * 0.91f,
                    w * 0.82f + slideOff, h * 0.87f,
                    w + slideOff, h * 0.835f,
                )
                close()
            }
            drawPath(botVinyl, color = if (palette.isDark) Color(0xFF1C1C20) else outerColor)
            for (g in 1..2) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = w * (0.23f + g * 0.045f),
                    center = Offset(w + slideOff, h),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        // Main centered brand stack
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Double-ring crescent mark with outward ripple rings
            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rp = rippleProgress.value
                    if (rp > 0.01f) {
                        for (i in 0..2) {
                            val t = (rp - i * 0.16f).coerceIn(0f, 1f)
                            if (t > 0.01f) {
                                val r = size.minDimension * (0.31f + i * 0.07f + t * 0.06f)
                                drawCircle(
                                    color = faintRing.copy(alpha = faintRing.alpha * t * (1f - i * 0.18f)),
                                    radius = r,
                                    style = Stroke(width = 1.2.dp.toPx()),
                                )
                            }
                        }
                    }
                }

                // Exact CSG double-crescent rotating independently into place
                Canvas(
                    modifier = Modifier
                        .size(126.dp)
                        .graphicsLayer { alpha = logoAlpha.value },
                ) {
                    val sx = size.width / 24f
                    val sy = size.height / 24f
                    val unit = minOf(sx, sy)
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    val outerCircle = Path().apply {
                        addOval(Rect(center = Offset(11.75f * sx, 12.0f * sy), radius = 9.20f * unit))
                    }
                    val innerCutCircle = Path().apply {
                        addOval(Rect(center = Offset(14.40f * sx, 12.0f * sy), radius = 7.35f * unit))
                    }
                    val outerPath = Path.combine(PathOperation.Difference, outerCircle, innerCutCircle)

                    val coralOuterCircle = Path().apply {
                        addOval(Rect(center = Offset(12.85f * sx, 12.0f * sy), radius = 5.55f * unit))
                    }
                    val coralCutCircle = Path().apply {
                        addOval(Rect(center = Offset(10.75f * sx, 12.0f * sy), radius = 4.45f * unit))
                    }
                    val coralPath = Path.combine(PathOperation.Difference, coralOuterCircle, coralCutCircle)

                    rotate(degrees = outerRot.value, pivot = Offset(cx, cy)) {
                        drawPath(outerPath, color = outerColor)
                    }
                    rotate(degrees = innerRot.value, pivot = Offset(cx, cy)) {
                        drawPath(coralPath, color = coral)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Wordmark OPENTONE (play-triangle inside O, 3-bar coral E) + tagline
            val wm = wordmarkProgress.value
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = wm
                    translationY = (1f - wm) * 18f
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Stylized O with play triangle inside
                    Canvas(modifier = Modifier.size(34.dp)) {
                        val r = size.minDimension * 0.40f
                        drawCircle(
                            color = outerColor,
                            radius = r,
                            style = Stroke(width = 5.2.dp.toPx()),
                        )
                        val tri = Path().apply {
                            moveTo(center.x - r * 0.22f, center.y - r * 0.34f)
                            lineTo(center.x + r * 0.38f, center.y)
                            lineTo(center.x - r * 0.22f, center.y + r * 0.34f)
                            close()
                        }
                        drawPath(tri, color = outerColor)
                    }
                    Text(
                        text = "PENTON",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            letterSpacing = 1.5.sp,
                        ),
                        color = outerColor,
                    )
                    Spacer(Modifier.width(1.dp))
                    // 3-bar coral equalizer E
                    Canvas(modifier = Modifier.size(width = 24.dp, height = 28.dp)) {
                        val barH = 5.5.dp.toPx()
                        val gap = (size.height - barH * 3f) / 2f
                        for (i in 0..2) {
                            val y = i * (barH + gap)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(coral, Color(0xFFD93F31)),
                                ),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(palette.outlineVariant),
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = subtleText)) { append("AN ") }
                            withStyle(SpanStyle(color = coral, fontWeight = FontWeight.Bold)) { append("OPEN") }
                            withStyle(SpanStyle(color = subtleText)) { append(" AUDIO EXPERIENCE") }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(palette.outlineVariant),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // "Your Music. Your Vibe." + self-drawing coral underline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = vibeAlpha.value
                },
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = outerColor, fontStyle = FontStyle.Italic)) { append("Your ") }
                        withStyle(SpanStyle(color = coral, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold)) { append("Music. ") }
                        withStyle(SpanStyle(color = outerColor, fontStyle = FontStyle.Italic)) { append("Your Vibe.") }
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Canvas(
                    modifier = Modifier
                        .width(120.dp)
                        .height(12.dp),
                ) {
                    val full = Path().apply {
                        moveTo(size.width * 0.05f, size.height * 0.72f)
                        quadraticTo(size.width * 0.48f, size.height * 0.05f, size.width * 0.95f, size.height * 0.35f)
                    }
                    val pm = PathMeasure()
                    pm.setPath(full, false)
                    val seg = Path()
                    val len = pm.length * underlineProgress.value.coerceIn(0f, 1f)
                    if (len > 1f) {
                        pm.getSegment(0f, len, seg, true)
                        drawPath(
                            path = seg,
                            color = coral,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Equalizer bars bouncing + headphone pill + loading ring
            val bottomAlpha = bottomElementsProgress.value
            val baseBars = remember {
                floatArrayOf(0.14f, 0.22f, 0.16f, 0.42f, 0.30f, 0.65f, 0.48f, 1.0f, 0.62f, 0.80f, 0.40f, 0.56f, 0.26f, 0.16f, 0.12f)
            }
            Canvas(
                modifier = Modifier
                    .width(188.dp)
                    .height(48.dp)
                    .graphicsLayer { alpha = bottomAlpha },
            ) {
                val count = baseBars.size
                val barW = 4.6.dp.toPx()
                val step = (size.width - barW) / (count - 1).coerceAtLeast(1)
                for (i in 0 until count) {
                    val wave = if (reduceMotion) 1f else (0.72f + 0.28f * ((sin(eqPhase + i * 0.72f) + 1f) * 0.5f))
                    val distFromCenter = kotlin.math.abs(i - (count - 1) / 2f) / ((count - 1) / 2f)
                    val h = (size.height * baseBars[i] * wave).coerceAtLeast(5.dp.toPx())
                    val x = i * step
                    val y = (size.height - h) / 2f
                    drawRoundRect(
                        color = coral.copy(alpha = (1f - distFromCenter * 0.65f).coerceIn(0.28f, 1f)),
                        topLeft = Offset(x, y),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, coral.copy(alpha = 0.35f)),
                modifier = Modifier.graphicsLayer {
                    alpha = bottomAlpha
                    translationY = (1f - bottomAlpha) * 20f
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = outerColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(palette.outlineVariant),
                    )
                    Text(
                        text = "Stream. Discover. Feel.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = outerColor,
                    )
                    Canvas(
                        modifier = Modifier.size(12.dp),
                    ) {
                        val spScale = if (reduceMotion) 1f else sparklePulse
                        drawSparkle(
                            center = center,
                            radius = size.minDimension * 0.55f * spScale,
                            color = coral,
                        )
                    }
                }
            }

            Spacer(Modifier.height(34.dp))

            // Circular spinning coral loading ring
            Canvas(
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer { alpha = bottomAlpha },
            ) {
                drawCircle(
                    color = coral.copy(alpha = 0.22f),
                    style = Stroke(width = 3.dp.toPx()),
                )
                rotate(degrees = if (reduceMotion) 0f else spinnerAngle) {
                    drawArc(
                        color = coral,
                        startAngle = -90f,
                        sweepAngle = 92f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Vector-exact Compose Canvas rendering of the concentric charcoal and coral OPENTONE crescent mark.
 */
@Composable
fun OpenToneBrandLogo(
    navyColor: Color = LocalOpenTonePalette.current.logoOuter,
    tealColor: Color = LocalOpenTonePalette.current.logoInner,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val unit = minOf(sx, sy)

        val outerCircle = Path().apply {
            addOval(Rect(center = Offset(11.75f * sx, 12.0f * sy), radius = 9.20f * unit))
        }
        val innerCutCircle = Path().apply {
            addOval(Rect(center = Offset(14.40f * sx, 12.0f * sy), radius = 7.35f * unit))
        }
        val outerPath = Path.combine(PathOperation.Difference, outerCircle, innerCutCircle)

        val innerOuterCircle = Path().apply {
            addOval(Rect(center = Offset(12.85f * sx, 12.0f * sy), radius = 5.55f * unit))
        }
        val innerCut = Path().apply {
            addOval(Rect(center = Offset(10.75f * sx, 12.0f * sy), radius = 4.45f * unit))
        }
        val innerPath = Path.combine(PathOperation.Difference, innerOuterCircle, innerCut)

        drawPath(outerPath, color = navyColor)
        drawPath(innerPath, color = tealColor)
    }
}
