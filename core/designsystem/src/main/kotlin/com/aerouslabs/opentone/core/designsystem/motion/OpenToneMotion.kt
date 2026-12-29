package com.aerouslabs.opentone.core.designsystem.motion

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.foundation.layout.fillMaxSize

val LocalHapticsEnabled = staticCompositionLocalOf { true }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<androidx.compose.animation.AnimatedVisibilityScope?> { null }

object OpenToneMotionTokens {
    const val PressScale = 0.96f
    const val TransitionDurationMs = 280
    const val TabTransitionMs = 240
    const val SplashDurationMs = 880L

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.56f,
        stiffness = 520f,
    )

    fun <T> bounceSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> settleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> tabSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 460f,
    )
}

/**
 * Evaluates effective reduced motion: honours user Reduce Motion preference, Android system
 * "Remove animations" (ANIMATOR_DURATION_SCALE == 0), and active Battery Saver mode.
 */
@Composable
fun rememberEffectiveReduceMotion(userPrefReduceMotion: Boolean): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var systemReduced by remember { mutableStateOf(isSystemMotionReduced(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                systemReduced = isSystemMotionReduced(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    return userPrefReduceMotion || systemReduced
}

private fun isSystemMotionReduced(context: Context): Boolean = isSystemReducedMotionActive(context)

/**
 * Returns true if Android system "Remove animations" (ANIMATOR_DURATION_SCALE == 0)
 * or Battery Saver mode is currently active.
 */
fun isSystemReducedMotionActive(context: Context): Boolean {
    val scaleDisabled = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)
    val powerSaver = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }.getOrDefault(false)
    return scaleDisabled || powerSaver
}

/**
 * Shared element artwork transition modifier wired safely against [LocalSharedTransitionScope]
 * and [LocalAnimatedVisibilityScope]; no-op when reduced motion is active or outside a NavHost.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedArtwork(key: String): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    if (reduceMotion || sharedScope == null || animScope == null) {
        this
    } else {
        with(sharedScope) {
            this@composed.sharedElement(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = animScope,
                boundsTransform = { _, _ -> OpenToneMotionTokens.settleSpring() },
            )
        }
    }
}

/**
 * Soft drifting coral ambient shapes rendered behind screens; pauses automatically when
 * off-screen, backgrounded, in Battery Saver, or when "Remove animations" is enabled.
 */
@Composable
fun DriftingAmbientBlobs(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val palette = LocalOpenTonePalette.current
    val shouldAnimate = rememberShouldAnimateLooping(true)
    val phase = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "ambientBlobs")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ambientPhase",
        ).value
    } else {
        0f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseAlpha = (if (palette.isDark) 0.08f else 0.11f) * intensity
        val dx1 = sin(phase) * w * 0.045f
        val dy1 = cos(phase * 0.9f) * h * 0.025f
        val dx2 = cos(phase * 0.8f) * w * 0.04f
        val dy2 = sin(phase) * h * 0.03f

        drawCircle(
            color = palette.primary.copy(alpha = baseAlpha),
            radius = w * 0.38f,
            center = Offset(w * 0.92f + dx1, h * 0.14f + dy1),
        )
        drawCircle(
            color = palette.primary.copy(alpha = baseAlpha * 0.72f),
            radius = w * 0.32f,
            center = Offset(w * 0.06f + dx2, h * 0.78f + dy2),
        )
        drawCircle(
            color = palette.decorativeMuted.copy(alpha = baseAlpha * 0.55f),
            radius = w * 0.22f,
            center = Offset(w * 0.82f - dx2, h * 0.62f - dy1),
        )
    }
}

/**
 * Returns true only when an infinite looping animation is actively visible on a foregrounded screen
 * with animations enabled (stops off-screen, in background, and under battery saver / remove animations).
 */
@Composable
fun rememberShouldAnimateLooping(active: Boolean = true): Boolean {
    val reduceMotion = LocalReduceMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> started = true
                Lifecycle.Event.ON_STOP -> started = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return active && !reduceMotion && started
}

/**
 * Standard OpenTone press feedback: scales to [pressedScale] (default `0.96f`), adds subtle alpha
 * dimming, bounces back on release with spring physics, and fires light haptic feedback when enabled.
 *
 * When [onClick] is null (paired with `Surface(onClick)`, `Button`, `IconButton`, `Row.clickable`,
 * etc.), it observes raw press down/up on [PointerEventPass.Initial] without consuming events so
 * EVERY clickable container gets crisp press-bounce without breaking ripples or scrolls.
 */
fun Modifier.opentonePress(
    pressedScale: Float = OpenToneMotionTokens.PressScale,
    enabled: Boolean = true,
    haptic: Boolean = true,
    onClick: (() -> Unit)? = null,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val interactionPressed by interaction.collectIsPressedAsState()
    var pointerPressed by remember { mutableStateOf(false) }
    val isPressed = if (onClick != null) interactionPressed else pointerPressed

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = OpenToneMotionTokens.pressSpring(),
        label = "otPressScale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) 0.90f else 1f,
        animationSpec = tween(durationMillis = if (isPressed) 80 else 160),
        label = "otPressAlpha",
    )

    val pointerObserver = if (onClick == null && enabled && !reduceMotion) {
        Modifier.pointerInput(enabled, reduceMotion, haptic, hapticsEnabled) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                val startPos = down.position
                pointerPressed = true
                if (haptic && hapticsEnabled) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val active = event.changes.any { it.pressed }
                        val movedTooFar = event.changes.any {
                            val d = it.position - startPos
                            hypot(d.x, d.y) > slop * 1.4f
                        }
                        if (!active || movedTooFar) break
                    }
                } finally {
                    pointerPressed = false
                }
            }
        }
    } else {
        Modifier
    }

    this
        .then(pointerObserver)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    onClick = {
                        if (haptic && hapticsEnabled) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onClick()
                    },
                )
            } else {
                Modifier
            },
        )
}

/**
 * Animated heart button with spring pop + radiating teal particle burst when toggled ON.
 */
@Composable
fun HeartBurstButton(
    liked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inactiveTint: Color = LocalOpenTonePalette.current.onSurface,
    activeTint: Color = LocalOpenTonePalette.current.primary,
    iconSize: Dp = 22.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    var burstToken by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(burstToken) {
        if (burstToken > 0 && !reduceMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            burstProgress.snapTo(0f)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (liked && !reduceMotion) 1.15f else 1f,
        animationSpec = OpenToneMotionTokens.bounceSpring(),
        label = "heartBurstScale",
    )
    val tint by animateColorAsState(
        targetValue = if (liked) activeTint else inactiveTint,
        animationSpec = tween(220),
        label = "heartBurstTint",
    )

    Box(
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        val p = burstProgress.value
        if (p > 0.01f && !reduceMotion) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val radius = size.minDimension * 0.44f * p
                val alpha = (1f - p).coerceIn(0f, 1f)
                val dotCount = 8
                for (i in 0 until dotCount) {
                    val angle = (2f * PI / dotCount * i).toFloat()
                    val cx = center.x + cos(angle) * radius
                    val cy = center.y + sin(angle) * radius
                    drawCircle(
                        color = activeTint.copy(alpha = alpha * 0.85f),
                        radius = (2.6.dp.toPx() * (1f - p * 0.4f)),
                        center = Offset(cx, cy),
                    )
                }
            }
        }
        IconButton(
            onClick = {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                if (!liked) burstToken++
                onClick()
            },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (liked) "Remove from favorites" else "Add to favorites",
                tint = tint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

/**
 * Play/Pause icon with smooth scale/fade morph and loading spinner fallback.
 */
@Composable
fun MorphingPlayPauseIcon(
    isPlaying: Boolean,
    isLoading: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    if (isLoading && !isPlaying) {
        CircularProgressIndicator(
            modifier = modifier.size((size.value * 0.78f).dp),
            strokeWidth = 2.2.dp,
            color = tint,
        )
    } else if (reduceMotion) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = tint,
            modifier = modifier.size(size),
        )
    } else {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(initialScale = 0.72f, animationSpec = OpenToneMotionTokens.pressSpring()) + fadeIn(tween(150))) togetherWith
                    (scaleOut(targetScale = 0.72f, animationSpec = tween(120)) + fadeOut(tween(120)))
            },
            label = "morphPlayPause",
        ) { playing ->
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                tint = tint,
                modifier = modifier.size(size),
            )
        }
    }
}

/**
 * Spring-thumb pill switch colored in OpenTone teal/navy palette tokens (zero coral/orange).
 */
@Composable
fun OpenToneSpringSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalOpenTonePalette.current
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.primary else palette.surfaceContainerHigh,
        animationSpec = tween(220),
        label = "springSwitchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) palette.onPrimary else palette.onSurfaceVariant,
        animationSpec = tween(220),
        label = "springSwitchThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (reduceMotion) tween(0) else OpenToneMotionTokens.bounceSpring(),
        label = "springSwitchOffset",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                shape = CircleShape,
                color = thumbColor,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                    .size(22.dp),
            ) {}
        }
    }
}

/**
 * 3-bar live equalizer bars for the active track row; automatically stops animating when paused,
 * off-screen, backgrounded, or under Reduce Motion / Battery Saver.
 */
@Composable
fun LiveEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val shouldAnimate = rememberShouldAnimateLooping(isPlaying)
    val phase = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "eqBars")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "eqBarsPhase",
        ).value
    } else {
        0.7f
    }
    Canvas(modifier = modifier.size(18.dp)) {
        val barW = 3.dp.toPx()
        val gap = (size.width - barW * 3f) / 2f
        val bases = floatArrayOf(0.48f, 0.86f, 0.62f)
        for (i in 0..2) {
            val amp = if (isPlaying) {
                (0.38f + 0.62f * ((sin(phase + i * 1.6f) + 1f) * 0.5f))
            } else {
                bases[i]
            }
            val h = (size.height * amp).coerceAtLeast(3.dp.toPx())
            val x = i * (barW + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

/**
 * Smooth shimmer placeholder block that honors Reduce Motion / Battery Saver.
 */
@Composable
fun OpenToneShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val palette = LocalOpenTonePalette.current
    val animate = rememberShouldAnimateLooping(true)
    val shimmerFraction = if (animate) {
        val inf = rememberInfiniteTransition(label = "shimmer")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "shimmerT",
        ).value
    } else {
        0.4f
    }
    val base = palette.surfaceContainer
    val highlight = palette.surfaceContainerHigh
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        base,
                        highlight.copy(alpha = 0.55f + 0.35f * shimmerFraction),
                        base,
                    ),
                ),
            ),
    )
}

/**
 * Animated empty state with gently breathing emblem + crisp typography and optional CTA.
 */
@Composable
fun OpenToneEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = LocalOpenTonePalette.current
    val animate = rememberShouldAnimateLooping(true)
    val floatY = if (animate) {
        val inf = rememberInfiniteTransition(label = "emptyFloat")
        inf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "emptyFloatY",
        ).value
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = palette.primaryContainer,
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer { translationY = floatY },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .opentonePress(onClick = null),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/**
 * Journal streak flame icon with subtle organic flicker when streak > 0 and foregrounded.
 */
@Composable
fun FlameFlickerIcon(
    active: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val shouldAnimate = rememberShouldAnimateLooping(active)
    val flicker = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "flameFlicker")
        inf.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(tween(680, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flameScale",
        ).value
    } else {
        1f
    }
    Icon(
        imageVector = Icons.Rounded.LocalFireDepartment,
        contentDescription = "Listening streak",
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = flicker
                scaleY = 1f + (flicker - 1f) * 1.25f
            },
    )
}

/**
 * Smoothly counts an integer stat from 0 to [target] on initial display; snaps cleanly under Reduce Motion.
 */
@Composable
fun AnimatedCountText(
    target: Int,
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = LocalOpenTonePalette.current.onSurface,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduceMotion) target.toFloat() else 0f) }
    LaunchedEffect(target, reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(target.toFloat())
        } else {
            anim.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            )
        }
    }
    Text(
        text = "${anim.value.roundToInt()}$suffix",
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/**
 * Staggered first-load entrance for list items; no-op once [firstLoadDone] or under Reduce Motion.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    enabled: Boolean = true,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val alpha = remember { Animatable(if (!enabled || reduceMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (!enabled || reduceMotion) 0f else 18f) }

    LaunchedEffect(enabled, reduceMotion) {
        if (!enabled || reduceMotion) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
        } else {
            val delayMs = (index.coerceAtMost(8) * 38).toLong()
            kotlinx.coroutines.delay(delayMs)
            launch { alpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
            launch { offsetY.animateTo(0f, OpenToneMotionTokens.bounceSpring()) }
        }
    }

    graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
    }
}

/**
 * Reusable OpenTone logo tap behavior for any scrollable screen:
 * - Never navigates, reloads data, or alters playback.
 * - If scrolled down, expands any collapsed header via [onExpandHeader] and smoothly scrolls to top.
 * - If already at the top, runs a small crisp logo bounce (honoring [LocalReduceMotion]).
 * - Includes press-scale feedback, light haptic (respecting [LocalHapticsEnabled]),
 *   and a minimum `48.dp × 48.dp` accessible touch area.
 */
fun Modifier.logoScrollToTop(
    isAtTop: () -> Boolean,
    onScrollToTop: suspend () -> Unit,
    onExpandHeader: (() -> Unit)? = null,
    contentDescriptionLabel: String = "OpenTone logo, scroll to top",
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val bounceScale = remember { Animatable(1f) }
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.91f else 1f,
        animationSpec = OpenToneMotionTokens.pressSpring(),
        label = "logoPressScale",
    )

    this
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .semantics { contentDescription = contentDescriptionLabel }
        .graphicsLayer {
            val s = pressScale * bounceScale.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            interactionSource = interaction,
            indication = ripple(bounded = false),
            role = Role.Button,
            onClick = {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onExpandHeader?.invoke()
                if (isAtTop()) {
                    if (!reduceMotion) {
                        scope.launch {
                            bounceScale.snapTo(1f)
                            bounceScale.animateTo(1.14f, tween(90, easing = FastOutSlowInEasing))
                            bounceScale.animateTo(1f, OpenToneMotionTokens.bounceSpring())
                        }
                    }
                } else {
                    scope.launch {
                        if (reduceMotion) {
                            onScrollToTop()
                        } else {
                            launch {
                                bounceScale.snapTo(1f)
                                bounceScale.animateTo(1.08f, tween(80, easing = FastOutSlowInEasing))
                                bounceScale.animateTo(1f, OpenToneMotionTokens.bounceSpring())
                            }
                            onScrollToTop()
                        }
                    }
                }
            },
        )
}

/** Convenience [logoScrollToTop] overload for screens backed by a [LazyListState]. */
fun Modifier.logoScrollToTop(
    listState: LazyListState,
    onExpandHeader: (() -> Unit)? = null,
): Modifier = logoScrollToTop(
    isAtTop = { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 },
    onScrollToTop = { listState.animateScrollToItem(0) },
    onExpandHeader = onExpandHeader,
)

/** Convenience [logoScrollToTop] overload for screens backed by a [ScrollState]. */
fun Modifier.logoScrollToTop(
    scrollState: ScrollState,
    onExpandHeader: (() -> Unit)? = null,
): Modifier = logoScrollToTop(
    isAtTop = { scrollState.value == 0 },
    onScrollToTop = { scrollState.animateScrollTo(0) },
    onExpandHeader = onExpandHeader,
)
