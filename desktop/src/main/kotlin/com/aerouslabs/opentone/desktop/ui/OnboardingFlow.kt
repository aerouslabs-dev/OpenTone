package com.aerouslabs.opentone.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aerouslabs.opentone.desktop.theme.LocalOpenTonePalette
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

enum class OnboardingStage {
    SPLASH,
    WELCOME,
    PROFILE_SETUP,
}

data class PresetAvatar(
    val id: Int,
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val icon: ImageVector,
)

val DesktopPresetAvatars = listOf(
    PresetAvatar(0, "Vinyl", Color(0xFF2B2B32), Color(0xFF161618), Icons.Rounded.GraphicEq),
    PresetAvatar(1, "Coral", Color(0xFFFF8F7A), Color(0xFFFF5A36), Icons.Rounded.Headphones),
    PresetAvatar(2, "Melody", Color(0xFF3E3557), Color(0xFF1A1626), Icons.Rounded.MusicNote),
    PresetAvatar(3, "Pulse", Color(0xFF1E3A4C), Color(0xFF0E1D27), Icons.Rounded.Bolt),
    PresetAvatar(4, "Heart", Color(0xFF5A2029), Color(0xFF2A0F14), Icons.Rounded.Favorite),
    PresetAvatar(5, "Spark", Color(0xFF2C2C34), Color(0xFF111116), Icons.Rounded.AutoAwesome),
)

@Composable
fun LocalAvatarBadge(
    displayName: String,
    avatarId: Int,
    avatarPath: String?,
    modifier: Modifier = Modifier,
    sizeDp: Int = 36,
) {
    val palette = LocalOpenTonePalette.current
    val preset = DesktopPresetAvatars.getOrElse(avatarId) { DesktopPresetAvatars.first() }
    val validFile = remember(avatarPath) {
        avatarPath?.let(::File)?.takeIf { it.isFile }
    }

    Surface(
        modifier = modifier.size(sizeDp.dp),
        shape = CircleShape,
        color = palette.darkPanel,
        border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.7f)),
    ) {
        if (validFile != null) {
            AsyncImage(
                model = validFile,
                contentDescription = displayName.ifBlank { "Profile picture" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(preset.bgTop, preset.bgBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = preset.icon,
                    contentDescription = displayName.ifBlank { "Profile avatar" },
                    tint = Color.White,
                    modifier = Modifier.size((sizeDp * 0.48f).dp),
                )
            }
        }
    }
}

/**
 * Step 2A: First-launch animated Splash matching the splash design (orbiting ring, OPENTON≡, waveform, loading spinner).
 */
@Composable
fun DesktopSplashView(
    reduceMotion: Boolean,
    glowEnabled: Boolean,
    onSplashFinished: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            logoScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
            textAlpha.animateTo(1f, tween(550))
            kotlinx.coroutines.delay(1400L)
        } else {
            kotlinx.coroutines.delay(600L)
        }
        onSplashFinished()
    }

    val infinite = rememberInfiniteTransition(label = "splashLoop")
    val orbitDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "splashOrbit",
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "splashWave",
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            // Orbiting coral ring + glowing dot + logo
            Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.44f
                    drawCircle(
                        color = palette.primary.copy(alpha = 0.25f),
                        radius = r,
                        center = c,
                        style = Stroke(width = 1.5f),
                    )
                    rotate(if (reduceMotion) 35f else orbitDeg, pivot = c) {
                        drawArc(
                            color = palette.primary,
                            startAngle = -55f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2, r * 2),
                            style = Stroke(width = 3.5f),
                        )
                        val dotPos = Offset(c.x + r, c.y)
                        if (glowEnabled) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(palette.primary.copy(alpha = 0.7f), Color.Transparent),
                                    center = dotPos,
                                    radius = 16f,
                                ),
                                radius = 16f,
                                center = dotPos,
                            )
                        }
                        drawCircle(color = palette.primary, radius = 5.5f, center = dotPos)
                        drawCircle(color = Color.White, radius = 2.5f, center = dotPos)
                    }
                }
                OpenToneBrandLogo(
                    size = 76.dp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(textAlpha.value),
            ) {
                Text(
                    text = "OPENTONE",
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.width(300.dp),
                ) {
                    HorizontalDivider(Modifier.weight(1f), color = palette.outlineVariant)
                    Text(
                        text = "MUSIC · YOUR WAY",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceVariant,
                    )
                    HorizontalDivider(Modifier.weight(1f), color = palette.outlineVariant)
                }
            }

            // Animated coral waveform bars
            WaveformPulseStrip(
                reduceMotion = reduceMotion,
                phase = wavePhase,
                color = palette.primary,
                modifier = Modifier.width(280.dp).height(44.dp).alpha(textAlpha.value),
            )

            Text(
                text = "Loading your music world...",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceVariant,
                modifier = Modifier.alpha(textAlpha.value),
            )
        }
    }
}

/**
 * Step 2B: Welcome screen with logo scale-in, cards slide-in, waveform pulse, text fade-in, button glow, and Skip.
 */
@Composable
fun DesktopWelcomeView(
    reduceMotion: Boolean,
    glowEnabled: Boolean,
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { visible = true }

    val logoScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0.7f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "welcomeLogoScale",
    )
    val infinite = rememberInfiniteTransition(label = "welcomeWave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "welcomeWavePhase",
    )

    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Top showcase row: sliding left cards + centered logo + sliding right cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = if (reduceMotion) fadeIn(tween(1)) else fadeIn(tween(500)) + slideInHorizontally(tween(500)) { -it / 2 },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-28).dp), verticalAlignment = Alignment.CenterVertically) {
                        WelcomeTiltCard(Color(0xFF3E4A6B), Color(0xFF1A1D29), rotation = -8f, scale = 0.86f)
                        WelcomeTiltCard(Color(0xFFFF8F73), Color(0xFF28191D), rotation = -4f, scale = 1f)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OpenToneBrandLogo(
                        size = 76.dp,
                        modifier = Modifier
                            .coralGlow(enabled = glowEnabled, color = palette.primary, alpha = 0.25f, spread = 20.dp)
                            .graphicsLayer {
                                scaleX = logoScale
                                scaleY = logoScale
                            },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("OPENTONE", style = MaterialTheme.typography.headlineLarge, color = palette.onBackground)
                }

                AnimatedVisibility(
                    visible = visible,
                    enter = if (reduceMotion) fadeIn(tween(1)) else fadeIn(tween(500)) + slideInHorizontally(tween(500)) { it / 2 },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-28).dp), verticalAlignment = Alignment.CenterVertically) {
                        WelcomeTiltCard(Color(0xFFFF9A76), Color(0xFF47251D), rotation = 4f, scale = 1f)
                        WelcomeTiltCard(Color(0xFF292B36), Color(0xFF141418), rotation = 8f, scale = 0.86f)
                    }
                }
            }

            // Text fade-in
            AnimatedVisibility(visible = visible, enter = fadeIn(tween(if (reduceMotion) 1 else 650))) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            append("Welcome to ")
                            withStyle(SpanStyle(color = palette.primary)) { append("OpenTone") }
                            append(" Desktop")
                        },
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Your music. Your vibe. — Now on desktop.",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Waveform pulse
            WaveformPulseStrip(
                reduceMotion = reduceMotion,
                phase = wavePhase,
                color = palette.primary,
                modifier = Modifier.width(340.dp).height(42.dp),
            )

            // 4 Feature highlight cards (strictly real capabilities, zero fake features)
            OpenToneGlassCard(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    WelcomeFeaturePill(Icons.Rounded.MusicNote, "Discover\nNew Music")
                    WelcomeFeaturePill(Icons.Rounded.Favorite, "Build Your\nPlaylists")
                    WelcomeFeaturePill(Icons.Rounded.Bolt, "Enjoy Seamless\nExperience")
                    WelcomeFeaturePill(Icons.Rounded.AutoAwesome, "Synced Lyrics\n& EQ")
                }
            }

            // Glowing primary CTA + Skip
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onGetStarted,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = Color.White),
                    modifier = Modifier
                        .height(52.dp)
                        .coralGlow(enabled = glowEnabled, color = palette.primary, alpha = 0.45f, spread = 16.dp)
                        .desktopBouncyPress(),
                ) {
                    Text("Let's Get Started", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
                TextButton(onClick = onSkip, modifier = Modifier.desktopBouncyPress()) {
                    Text(
                        text = "Skip for now",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurfaceVariant,
                        textDecoration = TextDecoration.Underline,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeTiltCard(
    topColor: Color,
    bottomColor: Color,
    rotation: Float,
    scale: Float,
) {
    Surface(
        modifier = Modifier
            .size(width = 112.dp, height = 136.dp)
            .graphicsLayer {
                rotationZ = rotation
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
        shadowElevation = 12.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(topColor, bottomColor))),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(30.dp).align(Alignment.BottomEnd).offset((-10).dp, (-10).dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF161618), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun WelcomeFeaturePill(icon: ImageVector, label: String) {
    val palette = LocalOpenTonePalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = palette.surfaceContainer,
            border = BorderStroke(1.dp, palette.outlineVariant),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Step 2C: Local Profile Setup (Name + Picture only — zero accounts/email/cloud).
 */
@Composable
fun DesktopProfileSetupView(
    initialName: String,
    initialAvatarId: Int,
    initialAvatarPath: String?,
    glowEnabled: Boolean,
    onComplete: (name: String, avatarId: Int, avatarPath: String?) -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    var name by remember { mutableStateOf(initialName) }
    var selectedAvatarId by remember { mutableStateOf(initialAvatarId) }
    var customPath by remember { mutableStateOf(initialAvatarPath) }

    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        OpenToneGlassCard(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            glow = glowEnabled,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OpenToneBrandLogo(size = 28.dp)
                    Text("OPENTONE", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Let's Personalize Your Experience",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Choose a profile picture and set your local display name",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // Avatar preview + edit badge
                Box(contentAlignment = Alignment.BottomEnd) {
                    LocalAvatarBadge(
                        displayName = name,
                        avatarId = selectedAvatarId,
                        avatarPath = customPath,
                        sizeDp = 112,
                        modifier = Modifier.coralGlow(enabled = glowEnabled, color = palette.primary, alpha = 0.28f, spread = 16.dp),
                    )
                    Surface(
                        shape = CircleShape,
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(32.dp)
                            .desktopBouncyPress()
                            .clickable {
                                pickLocalAvatarFile()?.let { customPath = it }
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Pick Photo", tint = palette.onSurface, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                TextButton(
                    onClick = { pickLocalAvatarFile()?.let { customPath = it } },
                    modifier = Modifier.desktopBouncyPress(),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose Local Photo", color = palette.onSurface)
                }

                // Preset avatars
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    DesktopPresetAvatars.forEach { preset ->
                        val selected = customPath == null && selectedAvatarId == preset.id
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) palette.primary else palette.outlineVariant),
                            modifier = Modifier
                                .size(50.dp)
                                .coralGlow(enabled = selected && glowEnabled, color = palette.primary, alpha = 0.34f, spread = 8.dp)
                                .desktopBouncyPress()
                                .clickable {
                                    selectedAvatarId = preset.id
                                    customPath = null
                                },
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(preset.bgTop, preset.bgBottom))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(preset.icon, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                // Display Name field
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    label = { Text("Your Display Name") },
                    placeholder = { Text("Enter your name...") },
                    trailingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.onSurfaceVariant) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outlineVariant,
                        focusedContainerColor = palette.surfaceContainerLow,
                        unfocusedContainerColor = palette.surfaceContainerLow,
                    ),
                    modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
                )

                Text(
                    text = "Stored locally on this PC only — never uploaded anywhere.",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Button(
                    onClick = {
                        val finalName = name.trim().ifEmpty { "Listener" }
                        onComplete(finalName, selectedAvatarId, customPath)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = Color.White),
                    modifier = Modifier
                        .height(50.dp)
                        .coralGlow(enabled = glowEnabled, color = palette.primary, alpha = 0.45f, spread = 14.dp)
                        .desktopBouncyPress(),
                ) {
                    Text("Continue", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun WaveformPulseStrip(
    reduceMotion: Boolean,
    phase: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val heights = remember {
        listOf(0.22f, 0.42f, 0.30f, 0.68f, 0.46f, 0.92f, 1.0f, 0.78f, 0.56f, 0.36f, 0.64f, 0.38f, 0.24f)
    }
    Canvas(modifier = modifier) {
        val count = heights.size
        val step = size.width / (count * 2f - 1f)
        val barW = step.coerceAtMost(8f)
        heights.forEachIndexed { idx, base ->
            val pulse = if (reduceMotion) 1f else (0.55f + 0.45f * sin(phase + idx * 0.55f))
            val h = (size.height * base * pulse).coerceAtLeast(6f)
            val x = idx * (size.width / count) + (size.width / count - barW) / 2f
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = color.copy(alpha = 0.35f + 0.65f * base),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

internal fun pickLocalAvatarFile(): String? = runCatching {
    val dialog = FileDialog(null as Frame?, "Choose Profile Picture", FileDialog.LOAD)
    dialog.setFilenameFilter { _, fileName ->
        val lower = fileName.lowercase()
        lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")
    }
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val file = dialog.file ?: return null
    File(dir, file).absolutePath
}.getOrNull()
