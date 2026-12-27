package com.aerouslabs.opentone.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated boot / splash overlay shown on cold launch featuring the concentric
 * deep-navy and teal OPENTONE crescent mark, bold OPENTONE title, and MUSIC STREAMING subtitle.
 */
@Composable
fun BootSplashScreen(
    reduceMotion: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.86f) }
    val pathProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(if (reduceMotion) 0f else 14f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            logoAlpha.snapTo(1f)
            textAlpha.snapTo(1f)
            pathProgress.snapTo(1f)
            delay(200L)
            onFinished()
            return@LaunchedEffect
        }

        val gentleOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        launch {
            pathProgress.animateTo(1f, tween(durationMillis = 1_150, easing = FastOutSlowInEasing))
        }
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 680, easing = gentleOut))
        }
        launch {
            logoScale.animateTo(1f, tween(durationMillis = 820, easing = gentleOut))
        }
        delay(200L)
        launch {
            textAlpha.animateTo(1f, tween(durationMillis = 560, easing = gentleOut))
        }
        launch {
            textOffsetY.animateTo(0f, tween(durationMillis = 580, easing = gentleOut))
        }
        delay(820L)
        onFinished()
    }

    val palette = LocalOpenTonePalette.current
    val outerCrescent = if (palette.isDark) Color(0xFFEAF3FA) else Color(0xFF0B1A2E)
    val innerCrescent = if (palette.isDark) Color(0xFF2ED3C4) else Color(0xFF0CA396)
    val bgColor = MaterialTheme.colorScheme.background
    val titleColor = if (palette.isDark) Color(0xFFF0F5FA) else Color(0xFF0B1A2E)
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        // Curved path-reveal stroke (video_2 motion language) + soft radial aura in Navy/Teal
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fullCurve = Path().apply {
                moveTo(size.width * 0.92f, size.height * 0.08f)
                cubicTo(
                    size.width * 0.56f, size.height * 0.16f,
                    size.width * 0.12f, size.height * 0.34f,
                    size.width * 0.28f, size.height * 0.62f,
                )
                cubicTo(
                    size.width * 0.44f, size.height * 0.82f,
                    size.width * 0.82f, size.height * 0.84f,
                    size.width * 0.18f, size.height * 0.94f,
                )
            }
            val pm = PathMeasure()
            pm.setPath(fullCurve, false)
            val drawn = Path()
            val len = pm.length * pathProgress.value.coerceIn(0f, 1f)
            if (len > 1f) {
                pm.getSegment(0f, len, drawn, true)
                drawPath(
                    path = drawn,
                    color = innerCrescent.copy(alpha = 0.26f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                val tip = pm.getPosition(len)
                if (tip != Offset.Unspecified) {
                    drawCircle(
                        color = outerCrescent.copy(alpha = 0.85f),
                        radius = 4.5.dp.toPx(),
                        center = tip,
                    )
                }
            }
        }
        Canvas(
            modifier = Modifier
                .size(260.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value * 0.45f
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                },
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(innerCrescent.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension / 2f,
                ),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            OpenToneBrandLogo(
                navyColor = outerCrescent,
                tealColor = innerCrescent,
                modifier = Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
            )

            Spacer(Modifier.height(26.dp))

            Text(
                text = "OPENTONE",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp,
                ),
                color = titleColor,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                },
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "MUSIC STREAMING",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.8.sp,
                ),
                color = subtitleColor,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                },
            )
        }
    }
}

/**
 * Vector-exact Compose Canvas rendering of the concentric deep-navy and teal OPENTONE crescent mark.
 */
@Composable
fun OpenToneBrandLogo(
    navyColor: Color = Color(0xFF0B1A2E),
    tealColor: Color = Color(0xFF0CA396),
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val unit = minOf(sx, sy)

        // Outer left-facing deep-navy crescent via exact geometric CSG circle difference (no chord/arc seams).
        val outerCircle = Path().apply {
            addOval(Rect(center = Offset(11.75f * sx, 12.0f * sy), radius = 9.20f * unit))
        }
        val innerCutCircle = Path().apply {
            addOval(Rect(center = Offset(14.40f * sx, 12.0f * sy), radius = 7.35f * unit))
        }
        val outerPath = Path.combine(PathOperation.Difference, outerCircle, innerCutCircle)

        // Inner right-facing teal crescent centered cleanly inside the outer crescent aperture.
        val tealOuterCircle = Path().apply {
            addOval(Rect(center = Offset(12.85f * sx, 12.0f * sy), radius = 5.55f * unit))
        }
        val tealCutCircle = Path().apply {
            addOval(Rect(center = Offset(10.75f * sx, 12.0f * sy), radius = 4.45f * unit))
        }
        val tealPath = Path.combine(PathOperation.Difference, tealOuterCircle, tealCutCircle)

        drawPath(outerPath, color = navyColor)
        drawPath(tealPath, color = tealColor)
    }
}
