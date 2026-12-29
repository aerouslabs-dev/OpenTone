package com.aerouslabs.opentone.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Exact vector-only OpenTone 7.1.0 animated splash screen (minimum 3.5s, timer starts once visible):
 * - 0.0–0.7s: top and bottom layered waves flow in from corners; dot patterns fade in.
 * - 0.4–1.4s: two logo crescents rotate into place with a soft bounce.
 * - 0.8s+: concentric rings ripple outward and the glowing dot orbits the logo.
 * - 1.2–1.9s: OPENTONE wordmark and tagline rise and fade in.
 * - 1.7s+: equalizer bars bounce, side lines extend, headphone pill slides up, sparkle twinkles.
 * - Throughout: music notes and peach/coral orbs float gently, light sweeps along the wave ridges.
 * - Final 0.4s: smooth zoom and fade handled by the caller's AnimatedVisibility exit.
 *
 * Contains NO extra elements beyond the reference image (no loading spinner, no extra slogan line).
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
    val deepCoral = Color(0xFFE04520)
    val warmPeach = Color(0xFFFFB89E)
    val waveTintLight = if (palette.isDark) coral.copy(alpha = 0.08f) else Color(0xFFF6E3DA)
    val waveTintMid = if (palette.isDark) coral.copy(alpha = 0.14f) else Color(0xFFF7D5C7)
    val faintRing = if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF161618).copy(alpha = 0.09f)
    val subtleText = palette.onSurfaceVariant

    val wavesSlide = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val dotsAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val outerRot = remember { Animatable(if (reduceMotion) 0f else -150f) }
    val innerRot = remember { Animatable(if (reduceMotion) 0f else 175f) }
    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val ringProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val wordmarkProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val eqSideLines = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val pillProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        // Start the 3.5s minimum timer only once the first visible frame renders.
        withFrameNanos { }

        if (reduceMotion) {
            delay(3_500L)
            onFinished()
            return@LaunchedEffect
        }

        val easeOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        // 0.0–0.7s: top and bottom waves flow in from corners; dot patterns fade in.
        launch { wavesSlide.animateTo(1f, tween(700, easing = easeOut)) }
        launch { dotsAlpha.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }

        // 0.4–1.4s: two logo crescents rotate into place with a soft bounce.
        launch {
            delay(400L)
            launch { logoAlpha.animateTo(1f, tween(360, easing = easeOut)) }
            launch {
                outerRot.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.62f,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
            launch {
                innerRot.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.60f,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
        }

        // 0.8s+: concentric rings ripple outward.
        launch {
            delay(800L)
            ringProgress.animateTo(1f, tween(800, easing = easeOut))
        }

        // 1.2–1.9s: wordmark and tagline rise and fade in.
        launch {
            delay(1_200L)
            wordmarkProgress.animateTo(1f, tween(700, easing = easeOut))
        }

        // 1.7s+: equalizer bars bounce, side lines extend, headphone pill slides up.
        launch {
            delay(1_700L)
            launch { eqSideLines.animateTo(1f, tween(650, easing = easeOut)) }
            launch { pillProgress.animateTo(1f, tween(620, easing = easeOut)) }
        }

        // Never shorter than 3.5 seconds from first visible frame.
        delay(3_500L)
        onFinished()
    }

    val animateLoops = rememberShouldAnimateLooping(!reduceMotion)
    val eqPhase: Float
    val orbitDeg: Float
    val floatPhase: Float
    val sweepT: Float
    val sparklePulse: Float
    if (animateLoops) {
        val loops = rememberInfiniteTransition(label = "splash71Loops")
        eqPhase = loops.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1_150, easing = LinearEasing), RepeatMode.Restart),
            label = "eqPhase",
        ).value
        orbitDeg = loops.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(3_800, easing = LinearEasing), RepeatMode.Restart),
            label = "orbitDeg",
        ).value
        floatPhase = loops.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(4_200, easing = LinearEasing), RepeatMode.Restart),
            label = "floatPhase",
        ).value
        sweepT = loops.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(tween(3_400, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "sweepT",
        ).value
        sparklePulse = loops.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sparklePulse",
        ).value
    } else {
        eqPhase = 0f
        orbitDeg = 318f // Matches reference image top-right dot position when static.
        floatPhase = 0f
        sweepT = 0.35f
        sparklePulse = 1f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        // Background layered waves, corner vinyl arcs, halftone dots, floating orbs & music notes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val slide = (1f - wavesSlide.value) * w * 0.48f
            val dAlpha = dotsAlpha.value

            // Halftone dot circular fields (top-right & mid-left)
            if (dAlpha > 0.01f) {
                drawHalftoneDisc(
                    center = Offset(w * 0.94f, h * 0.09f),
                    radius = w * 0.16f,
                    spacing = 12.dp.toPx(),
                    dotColor = coral.copy(alpha = (if (palette.isDark) 0.16f else 0.22f) * dAlpha),
                )
                drawHalftoneDisc(
                    center = Offset(w * 0.01f, h * 0.60f),
                    radius = w * 0.17f,
                    spacing = 12.dp.toPx(),
                    dotColor = coral.copy(alpha = (if (palette.isDark) 0.15f else 0.20f) * dAlpha),
                )
            }

            // Soft layered wave ribbons (top-left)
            val topSoftOuter = Path().apply {
                moveTo(-slide, 0f)
                lineTo(w * 0.78f - slide, 0f)
                cubicTo(
                    w * 0.62f - slide, h * 0.16f,
                    w * 0.24f - slide, h * 0.25f,
                    -slide, h * 0.34f,
                )
                close()
            }
            drawPath(topSoftOuter, color = waveTintLight)

            val topSoftMid = Path().apply {
                moveTo(-slide, 0f)
                lineTo(w * 0.64f - slide, 0f)
                cubicTo(
                    w * 0.48f - slide, h * 0.13f,
                    w * 0.20f - slide, h * 0.20f,
                    -slide, h * 0.27f,
                )
                close()
            }
            drawPath(topSoftMid, color = waveTintMid)

            val topCoralWave = Path().apply {
                moveTo(-slide, 0f)
                lineTo(w * 0.50f - slide, 0f)
                cubicTo(
                    w * 0.39f - slide, h * 0.11f,
                    w * 0.19f - slide, h * 0.15f,
                    -slide, h * 0.195f,
                )
                close()
            }
            drawPath(
                topCoralWave,
                brush = Brush.linearGradient(
                    colors = listOf(coral, deepCoral, warmPeach.copy(alpha = 0.85f)),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.5f, h * 0.2f),
                ),
            )

            // Subtle light sweep tracing along the top coral wave ridge
            val topRidge = Path().apply {
                moveTo(-slide, h * 0.195f)
                cubicTo(
                    w * 0.19f - slide, h * 0.15f,
                    w * 0.39f - slide, h * 0.11f,
                    w * 0.50f - slide, 0f,
                )
            }
            drawPath(
                topRidge,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.85f * wavesSlide.value),
                        Color.Transparent,
                    ),
                    start = Offset(w * (sweepT - 0.18f), h * 0.20f),
                    end = Offset(w * (sweepT + 0.18f), 0f),
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            val topVinyl = Path().apply {
                moveTo(-slide, 0f)
                lineTo(w * 0.39f - slide, 0f)
                cubicTo(
                    w * 0.29f - slide, h * 0.085f,
                    w * 0.16f - slide, h * 0.125f,
                    -slide, h * 0.155f,
                )
                close()
            }
            drawPath(topVinyl, color = if (palette.isDark) Color(0xFF16161A) else outerColor)
            for (g in 1..2) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = w * (0.21f + g * 0.048f),
                    center = Offset(-slide, 0f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            if (dAlpha > 0.01f) {
                drawHalftoneDisc(
                    center = Offset(w * 0.12f - slide, h * 0.055f),
                    radius = w * 0.10f,
                    spacing = 10.dp.toPx(),
                    dotColor = coral.copy(alpha = 0.65f * dAlpha),
                )
            }

            // Soft layered wave ribbons (bottom-right)
            val botSoftOuter = Path().apply {
                moveTo(w + slide, h)
                lineTo(w * 0.02f + slide, h)
                cubicTo(
                    w * 0.24f + slide, h * 0.84f,
                    w * 0.72f + slide, h * 0.74f,
                    w + slide, h * 0.66f,
                )
                close()
            }
            drawPath(botSoftOuter, color = waveTintLight)

            val botSoftMid = Path().apply {
                moveTo(w + slide, h)
                lineTo(w * 0.20f + slide, h)
                cubicTo(
                    w * 0.42f + slide, h * 0.86f,
                    w * 0.76f + slide, h * 0.79f,
                    w + slide, h * 0.73f,
                )
                close()
            }
            drawPath(botSoftMid, color = waveTintMid)

            val botCoralWave = Path().apply {
                moveTo(w + slide, h)
                lineTo(w * 0.34f + slide, h)
                cubicTo(
                    w * 0.54f + slide, h * 0.90f,
                    w * 0.78f + slide, h * 0.85f,
                    w + slide, h * 0.79f,
                )
                close()
            }
            drawPath(
                botCoralWave,
                brush = Brush.linearGradient(
                    colors = listOf(warmPeach.copy(alpha = 0.75f), coral, deepCoral),
                    start = Offset(w * 0.35f, h),
                    end = Offset(w, h * 0.8f),
                ),
            )

            // Light sweep tracing along the bottom coral wave ridge
            val botRidge = Path().apply {
                moveTo(w * 0.34f + slide, h)
                cubicTo(
                    w * 0.54f + slide, h * 0.90f,
                    w * 0.78f + slide, h * 0.85f,
                    w + slide, h * 0.79f,
                )
            }
            drawPath(
                botRidge,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.88f * wavesSlide.value),
                        Color.Transparent,
                    ),
                    start = Offset(w * (sweepT - 0.16f), h),
                    end = Offset(w * (sweepT + 0.16f), h * 0.79f),
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            val botVinyl = Path().apply {
                moveTo(w + slide, h)
                lineTo(w * 0.57f + slide, h)
                cubicTo(
                    w * 0.67f + slide, h * 0.91f,
                    w * 0.82f + slide, h * 0.86f,
                    w + slide, h * 0.825f,
                )
                close()
            }
            drawPath(botVinyl, color = if (palette.isDark) Color(0xFF16161A) else outerColor)
            for (g in 1..2) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = w * (0.24f + g * 0.048f),
                    center = Offset(w + slide, h),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            if (dAlpha > 0.01f) {
                drawHalftoneDisc(
                    center = Offset(w * 0.88f + slide, h * 0.93f),
                    radius = w * 0.10f,
                    spacing = 10.dp.toPx(),
                    dotColor = coral.copy(alpha = 0.68f * dAlpha),
                )
            }

            // Floating glowing orbs (exact reference placement)
            val orbAlpha = dAlpha
            if (orbAlpha > 0.01f) {
                drawGlowingOrb(
                    center = Offset(w * 0.81f + sin(floatPhase * 0.9f) * 6.dp.toPx(), h * 0.17f + cos(floatPhase) * 8.dp.toPx()),
                    radius = 7.dp.toPx(),
                    coral = coral,
                    alpha = orbAlpha,
                )
                drawGlowingOrb(
                    center = Offset(w * 0.145f + cos(floatPhase * 0.8f) * 7.dp.toPx(), h * 0.265f + sin(floatPhase) * 9.dp.toPx()),
                    radius = 10.5.dp.toPx(),
                    coral = coral,
                    alpha = orbAlpha,
                )
                drawGlowingOrb(
                    center = Offset(w * 0.105f + sin(floatPhase * 0.7f) * 6.dp.toPx(), h * 0.775f + cos(floatPhase * 1.1f) * 8.dp.toPx()),
                    radius = 10.dp.toPx(),
                    coral = coral,
                    alpha = orbAlpha,
                )

                // Floating vector music notes (2 beamed + 1 single, matching reference image)
                drawBeamedNote(
                    center = Offset(w * 0.75f + sin(floatPhase) * 5.dp.toPx(), h * 0.24f + cos(floatPhase * 0.9f) * 9.dp.toPx()),
                    sizePx = 25.dp.toPx(),
                    tiltDeg = -10f + sin(floatPhase) * 4f,
                    color = coral.copy(alpha = 0.82f * orbAlpha),
                )
                drawSingleNote(
                    center = Offset(w * 0.865f + cos(floatPhase) * 4.dp.toPx(), h * 0.345f + sin(floatPhase * 1.1f) * 8.dp.toPx()),
                    sizePx = 22.dp.toPx(),
                    tiltDeg = 14f + cos(floatPhase) * 4f,
                    color = coral.copy(alpha = 0.76f * orbAlpha),
                )
                drawBeamedNote(
                    center = Offset(w * 0.13f + cos(floatPhase * 0.9f) * 5.dp.toPx(), h * 0.42f + sin(floatPhase) * 8.dp.toPx()),
                    sizePx = 19.dp.toPx(),
                    tiltDeg = -14f + sin(floatPhase * 0.8f) * 3f,
                    color = coral.copy(alpha = 0.75f * orbAlpha),
                )
            }
        }

        // Main centered brand stack (exact elements from reference image ONLY)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Double-ring crescent emblem + ripple rings + orbiting glowing dot
            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rp = ringProgress.value
                    val rInner = size.minDimension * 0.39f
                    val rOuter = size.minDimension * 0.485f
                    if (rp > 0.01f) {
                        drawCircle(
                            color = faintRing.copy(alpha = faintRing.alpha * rp),
                            radius = rOuter * (0.94f + 0.06f * rp),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        drawCircle(
                            color = coral.copy(alpha = 0.30f * rp),
                            radius = rInner * (0.94f + 0.06f * rp),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        // Highlight arc trailing the orbiting dot
                        drawArc(
                            color = coral.copy(alpha = 0.72f * rp),
                            startAngle = orbitDeg - 52f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = Offset(center.x - rInner, center.y - rInner),
                            size = Size(rInner * 2f, rInner * 2f),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                        )
                        val rad = Math.toRadians(orbitDeg.toDouble())
                        val dotX = center.x + (cos(rad) * rInner).toFloat()
                        val dotY = center.y + (sin(rad) * rInner).toFloat()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, coral, Color.Transparent),
                                center = Offset(dotX, dotY),
                                radius = 11.dp.toPx(),
                            ),
                            radius = 11.dp.toPx(),
                            center = Offset(dotX, dotY),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.8.dp.toPx(),
                            center = Offset(dotX, dotY),
                        )
                    }
                }

                // Exact CSG double-crescent rotating independently with soft bounce
                Canvas(
                    modifier = Modifier
                        .size(116.dp)
                        .graphicsLayer { alpha = logoAlpha.value },
                ) {
                    val sx = size.width / 24f
                    val sy = size.height / 24f
                    val unit = minOf(sx, sy)
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Subtle ground glow beneath mark
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(coral.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(cx, cy + 8.dp.toPx()),
                            radius = size.minDimension * 0.56f,
                        ),
                        radius = size.minDimension * 0.56f,
                        center = Offset(cx, cy + 8.dp.toPx()),
                    )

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

            Spacer(Modifier.height(4.dp))

            // Wordmark OPENTONE + tagline
            val wm = wordmarkProgress.value
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = wm
                    translationY = (1f - wm) * 20f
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
                    // 3-bar coral gradient equalizer E
                    Canvas(modifier = Modifier.size(width = 24.dp, height = 28.dp)) {
                        val barH = 5.5.dp.toPx()
                        val gap = (size.height - barH * 3f) / 2f
                        for (i in 0..2) {
                            val y = i * (barH + gap)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(coral, deepCoral),
                                ),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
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
                            letterSpacing = 1.7.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.dp)
                            .background(palette.outlineVariant),
                    )
                }
            }

            Spacer(Modifier.height(42.dp))

            // Symmetric equalizer waveform flanked by extending horizontal lines + coral end dots
            val sideLineT = eqSideLines.value
            val baseBars = remember {
                floatArrayOf(0.14f, 0.24f, 0.44f, 0.30f, 0.66f, 0.50f, 1.0f, 0.72f, 0.88f, 0.46f, 0.62f, 0.28f, 0.16f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer { alpha = sideLineT },
            ) {
                Canvas(
                    modifier = Modifier
                        .width(56.dp)
                        .height(12.dp),
                ) {
                    val len = size.width * 0.78f * sideLineT
                    val startX = size.width - len - 6.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, coral.copy(alpha = 0.75f))),
                        start = Offset(startX, center.y),
                        end = Offset(size.width - 8.dp.toPx(), center.y),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = coral,
                        radius = 2.6.dp.toPx(),
                        center = Offset(size.width - 4.dp.toPx(), center.y),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Canvas(
                    modifier = Modifier
                        .width(156.dp)
                        .height(54.dp),
                ) {
                    val count = baseBars.size
                    val barW = 4.6.dp.toPx()
                    val step = (size.width - barW) / (count - 1).coerceAtLeast(1)
                    for (i in 0 until count) {
                        val wave = if (reduceMotion) {
                            1f
                        } else {
                            (0.66f + 0.34f * ((sin(eqPhase + i * 0.68f) + 1f) * 0.5f))
                        }
                        val distFromCenter = abs(i - (count - 1) / 2f) / ((count - 1) / 2f)
                        val h = (size.height * baseBars[i] * wave).coerceAtLeast(5.dp.toPx())
                        val x = i * step
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = coral.copy(alpha = (1f - distFromCenter * 0.62f).coerceIn(0.30f, 1f)),
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Canvas(
                    modifier = Modifier
                        .width(56.dp)
                        .height(12.dp),
                ) {
                    val len = size.width * 0.78f * sideLineT
                    drawCircle(
                        color = coral,
                        radius = 2.6.dp.toPx(),
                        center = Offset(4.dp.toPx(), center.y),
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(coral.copy(alpha = 0.75f), Color.Transparent)),
                        start = Offset(8.dp.toPx(), center.y),
                        end = Offset(8.dp.toPx() + len, center.y),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Headphone pill badge: 🎧 | Stream. Discover. Feel. ✦
            val pT = pillProgress.value
            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = if (palette.isDark) 0.78f else 0.90f),
                border = BorderStroke(1.dp, coral.copy(alpha = 0.36f)),
                modifier = Modifier.graphicsLayer {
                    alpha = pT
                    translationY = (1f - pT) * 26f
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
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
                            fontSize = 13.sp,
                        ),
                        color = outerColor,
                    )
                    Canvas(modifier = Modifier.size(13.dp)) {
                        drawSparkle(
                            center = center,
                            radius = size.minDimension * 0.56f * sparklePulse,
                            color = coral,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHalftoneDisc(
    center: Offset,
    radius: Float,
    spacing: Float,
    dotColor: Color,
) {
    val count = (radius / spacing).toInt()
    for (gx in -count..count) {
        for (gy in -count..count) {
            val dx = gx * spacing
            val dy = gy * spacing
            val d = hypot(dx, dy)
            if (d <= radius) {
                val factor = (1f - d / radius).coerceIn(0.25f, 1f)
                drawCircle(
                    color = dotColor.copy(alpha = dotColor.alpha * factor),
                    radius = (1.8.dp.toPx() * factor).coerceAtLeast(0.9.dp.toPx()),
                    center = Offset(center.x + dx, center.y + dy),
                )
            }
        }
    }
}

private fun DrawScope.drawGlowingOrb(
    center: Offset,
    radius: Float,
    coral: Color,
    alpha: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f * alpha),
                Color(0xFFFFB29B).copy(alpha = 0.85f * alpha),
                coral.copy(alpha = 0.72f * alpha),
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.15f,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawSingleNote(
    center: Offset,
    sizePx: Float,
    tiltDeg: Float,
    color: Color,
) {
    rotate(tiltDeg, pivot = center) {
        val headR = sizePx * 0.22f
        val headCenter = Offset(center.x - sizePx * 0.14f, center.y + sizePx * 0.22f)
        drawOval(
            color = color,
            topLeft = Offset(headCenter.x - headR * 1.15f, headCenter.y - headR * 0.85f),
            size = Size(headR * 2.3f, headR * 1.7f),
        )
        val stemX = headCenter.x + headR * 0.95f
        val stemTop = center.y - sizePx * 0.42f
        drawLine(
            color = color,
            start = Offset(stemX, headCenter.y),
            end = Offset(stemX, stemTop),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        val flag = Path().apply {
            moveTo(stemX, stemTop)
            cubicTo(
                stemX + sizePx * 0.34f, stemTop + sizePx * 0.10f,
                stemX + sizePx * 0.34f, stemTop + sizePx * 0.36f,
                stemX + sizePx * 0.12f, stemTop + sizePx * 0.42f,
            )
        }
        drawPath(flag, color = color, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawBeamedNote(
    center: Offset,
    sizePx: Float,
    tiltDeg: Float,
    color: Color,
) {
    rotate(tiltDeg, pivot = center) {
        val headR = sizePx * 0.18f
        val leftHead = Offset(center.x - sizePx * 0.28f, center.y + sizePx * 0.28f)
        val rightHead = Offset(center.x + sizePx * 0.22f, center.y + sizePx * 0.18f)
        drawOval(
            color = color,
            topLeft = Offset(leftHead.x - headR * 1.15f, leftHead.y - headR * 0.85f),
            size = Size(headR * 2.3f, headR * 1.7f),
        )
        drawOval(
            color = color,
            topLeft = Offset(rightHead.x - headR * 1.15f, rightHead.y - headR * 0.85f),
            size = Size(headR * 2.3f, headR * 1.7f),
        )
        val stroke = 2.3.dp.toPx()
        val lStemX = leftHead.x + headR * 0.9f
        val rStemX = rightHead.x + headR * 0.9f
        val lTopY = center.y - sizePx * 0.28f
        val rTopY = center.y - sizePx * 0.38f
        drawLine(color, Offset(lStemX, leftHead.y), Offset(lStemX, lTopY), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(rStemX, rightHead.y), Offset(rStemX, rTopY), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(lStemX, lTopY), Offset(rStemX, rTopY), strokeWidth = stroke * 1.9f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSparkle(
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
