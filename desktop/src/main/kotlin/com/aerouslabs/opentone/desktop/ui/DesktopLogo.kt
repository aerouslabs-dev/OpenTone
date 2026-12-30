package com.aerouslabs.opentone.desktop.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette

private val outerPathData = "M18.85,6.15 A9.20,9.20 0 1,0 18.85,17.85 A7.35,7.35 0 1,1 18.85,6.15 Z"
private val innerPathData = "M9.18,7.84 A5.55,5.55 0 1,1 9.18,16.16 A4.45,4.45 0 1,0 9.18,7.84 Z"

/**
 * Exact OpenTone double-crescent emblem copied from app/src/main/res/drawable/ic_opentone_logo.xml.
 */
@Composable
fun OpenToneBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    outerColor: Color = LocalOpenTonePalette.current.logoOuter,
    innerColor: Color = LocalOpenTonePalette.current.logoInner,
) {
    val outerPath = remember { PathParser().parsePathString(outerPathData).toPath() }
    val innerPath = remember { PathParser().parsePathString(innerPathData).toPath() }

    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(scaleX = sx, scaleY = sy, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path = outerPath, color = outerColor)
            drawPath(path = innerPath, color = innerColor)
        }
    }
}

fun Modifier.desktopBouncyPress(
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val hovered by src.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.96f
            hovered -> 1.02f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "desktopPressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
