package com.aerouslabs.opentone.ui.screens

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.core.designsystem.glass.LocalReduceMotion
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneMotionTokens
import com.aerouslabs.opentone.core.designsystem.motion.rememberShouldAnimateLooping
import com.aerouslabs.opentone.core.designsystem.motion.logoScrollToTop
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.ui.viewmodel.ArtistRegion
import com.aerouslabs.opentone.ui.viewmodel.CuratedArtistItem
import com.aerouslabs.opentone.ui.viewmodel.OnboardingViewModel
import com.aerouslabs.opentone.ui.viewmodel.isValidProfileName
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.sin

private val DefaultGenres = setOf("Pop", "Indie", "Lo-Fi", "Bollywood")

private enum class PresetAvatar(val label: String) {
    SUNSET("Sunset Horizon"),
    CLOUDS("Soft Coral Sky"),
    WAVE("Soundwave Pulse"),
    VINYL("Midnight Disc"),
}

/**
 * First-launch onboarding & profile setup in strict v7.0 order:
 * 0: Welcome (orbiting icon medallions + "OpenTone, Simplified" pill)
 * 1: What's Your Name? (starts empty, 1–30 trimmed chars incl. Bangla/emoji, Continue above keyboard)
 * 2: Choose Your Profile Picture (large preview, camera badge, 4 original bundled preset avatars, Android Photo Picker, Skip)
 * 3: Favorite Artists (curated India/Pakistan/Bangladesh + dynamic catalog artists with search)
 * Persists step + entered values after every step so closing midway resumes seamlessly.
 */
@Composable
fun OnboardingScreen(
    onComplete: (name: String, genres: Set<String>, artists: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val palette = LocalOpenTonePalette.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedStep by viewModel.savedStep.collectAsStateWithLifecycle()
    val savedName by viewModel.savedName.collectAsStateWithLifecycle()
    val savedAvatarPath by viewModel.savedAvatarPath.collectAsStateWithLifecycle()
    val savedArtists by viewModel.savedArtists.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(savedStep.coerceIn(0, 3)) }
    var name by rememberSaveable { mutableStateOf(savedName.orEmpty()) }
    var selectedArtists by rememberSaveable { mutableStateOf(savedArtists) }
    var selectedPreset by rememberSaveable { mutableStateOf<Int?>(null) }
    var activeRegion by rememberSaveable { mutableStateOf(ArtistRegion.ALL) }
    var customArtistQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(savedStep) {
        if (savedStep in 0..3 && step == 0 && savedStep > 0) step = savedStep
    }
    LaunchedEffect(savedName) {
        if (name.isEmpty() && !savedName.isNullOrBlank()) name = savedName.orEmpty()
    }
    LaunchedEffect(savedArtists) {
        if (selectedArtists.isEmpty() && savedArtists.isNotEmpty()) selectedArtists = savedArtists
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedPreset = null
            viewModel.persistAvatarUri(uri)
        }
    }
    fun launchPicker() {
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }

    fun goToStep(next: Int) {
        val clamped = next.coerceIn(0, 3)
        step = clamped
        viewModel.persistStep(clamped)
    }

    BackHandler(enabled = step > 0) {
        goToStep(step - 1)
    }

    val animateBlobs = rememberShouldAnimateLooping(true)
    val blobDrift = if (animateBlobs) {
        val inf = rememberInfiniteTransition(label = "onboardBlobs")
        inf.animateFloat(
            initialValue = -8f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "blobDrift",
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Soft coral blush blobs floating gently behind all onboarding steps (zero teal/navy)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val blobAlpha = if (palette.isDark) 0.14f else 0.22f
            drawCircle(
                color = palette.primary.copy(alpha = blobAlpha),
                radius = w * 0.36f,
                center = Offset(w * 0.94f, h * 0.04f + blobDrift),
            )
            drawCircle(
                color = palette.primary.copy(alpha = blobAlpha * 0.55f),
                radius = w * 0.24f,
                center = Offset(w * 0.02f, h * 0.28f - blobDrift * 0.6f),
            )
            drawCircle(
                color = palette.primary.copy(alpha = blobAlpha * 0.85f),
                radius = w * 0.42f,
                center = Offset(w * 0.10f, h * 0.96f - blobDrift * 0.7f),
            )
            drawCircle(
                color = palette.primary.copy(alpha = blobAlpha * 0.55f),
                radius = w * 0.26f,
                center = Offset(w * 0.96f, h * 0.78f + blobDrift * 0.5f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top bar: Back / brand mark on left + Skip on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { goToStep(step - 1) },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground,
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .logoScrollToTop(isAtTop = { true }, onScrollToTop = {}),
                    ) {
                        OpenToneBrandLogo(
                            navyColor = palette.logoOuter,
                            tealColor = palette.logoInner,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "OpenTone",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground,
                        )
                    }
                }

                when (step) {
                    0 -> Surface(
                        onClick = { goToStep(1) },
                        shape = CircleShape,
                        color = palette.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                            .bouncyPress(),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("Skip", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                        }
                    }
                    2 -> TextButton(
                        onClick = { goToStep(3) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Skip", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceVariant)
                    }
                    3 -> TextButton(
                        onClick = { onComplete(name.trim(), DefaultGenres, selectedArtists) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Skip", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceVariant)
                    }
                    else -> Spacer(Modifier.size(48.dp))
                }
            }

            // Sliding Step Content
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { if (forward) it / 3 else -it / 3 } +
                        fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 4 else it / 4 } +
                            fadeOut(tween(180)))
                },
                label = "onboardingStep",
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeOrbitStep(
                        onNext = { goToStep(1) },
                    )
                    1 -> NameSetupStep(
                        name = name,
                        onNameChange = { name = it },
                        onContinue = {
                            val trimmed = name.trim()
                            if (isValidProfileName(trimmed)) {
                                viewModel.persistName(trimmed)
                                goToStep(2)
                            }
                        },
                    )
                    2 -> ProfilePictureStep(
                        avatarPath = savedAvatarPath,
                        profileName = name,
                        selectedPresetIndex = selectedPreset,
                        onPickGallery = ::launchPicker,
                        onSelectPreset = { idx, preset ->
                            selectedPreset = idx
                            val bytes = renderPresetAvatarPng(preset)
                            viewModel.persistAvatarBytes(bytes)
                        },
                        onNext = { goToStep(3) },
                    )
                    else -> {
                        val combined = remember(uiState.customArtists, activeRegion) {
                            val base = viewModel.curatedArtists + uiState.customArtists
                            if (activeRegion == ArtistRegion.ALL) base else base.filter { it.region == activeRegion || it.region == ArtistRegion.ALL }
                        }
                        FavoriteArtistsStep(
                            artists = combined,
                            artistImages = uiState.artistImages,
                            selectedArtists = selectedArtists,
                            activeRegion = activeRegion,
                            customArtistQuery = customArtistQuery,
                            onQueryChange = { customArtistQuery = it },
                            onAddCustom = {
                                viewModel.addOrSearchArtist(customArtistQuery) { added ->
                                    val next = selectedArtists + added
                                    selectedArtists = next
                                    viewModel.persistArtists(next)
                                    customArtistQuery = ""
                                }
                            },
                            onRegionSelect = { activeRegion = it },
                            onToggleArtist = { artistName ->
                                val next = if (selectedArtists.any { it.equals(artistName, ignoreCase = true) }) {
                                    selectedArtists.filterNot { it.equals(artistName, ignoreCase = true) }.toSet()
                                } else {
                                    selectedArtists + artistName
                                }
                                selectedArtists = next
                                viewModel.persistArtists(next)
                            },
                            onFinish = { onComplete(name.trim(), DefaultGenres, selectedArtists) },
                        )
                    }
                }
            }

            // Sliding Page Dots indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { idx ->
                    val active = idx == step
                    val dotW by animateDpAsState(
                        targetValue = if (active) 22.dp else 8.dp,
                        animationSpec = OpenToneMotionTokens.tabSpring(),
                        label = "onboardDot_$idx",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (active) palette.primary else palette.outlineVariant,
                        animationSpec = tween(220),
                        label = "onboardDotColor_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(dotW)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeOrbitStep(
    onNext: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val animate = rememberShouldAnimateLooping(true)
    val drift = if (animate) {
        val inf = rememberInfiniteTransition(label = "welcomeOrbit")
        inf.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "orbitDrift",
        ).value
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.3f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.primary.copy(alpha = if (palette.isDark) 0.16f else 0.18f), Color.Transparent),
                        center = c,
                        radius = size.minDimension * 0.50f,
                    ),
                    center = c,
                    radius = size.minDimension * 0.50f,
                )
                drawCircle(
                    color = palette.primary.copy(alpha = 0.28f),
                    radius = size.minDimension * 0.42f,
                    center = c,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                drawCircle(
                    color = palette.onBackground.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.30f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            OrbitIconBubble(Icons.Rounded.Headphones, Modifier.align(Alignment.TopCenter).offset(y = (14 + drift).dp))
            OrbitIconBubble(Icons.Rounded.GraphicEq, Modifier.align(Alignment.CenterStart).offset(x = 12.dp, y = (-34 - drift * 0.5f).dp))
            OrbitIconBubble(Icons.Rounded.MusicNote, Modifier.align(Alignment.CenterEnd).offset(x = (-12).dp, y = (-34 + drift * 0.5f).dp))
            OrbitIconBubble(Icons.Rounded.Favorite, Modifier.align(Alignment.BottomStart).offset(x = 40.dp, y = (-26 + drift * 0.6f).dp))
            OrbitIconBubble(Icons.Rounded.Download, Modifier.align(Alignment.BottomEnd).offset(x = (-40).dp, y = (-26 - drift * 0.6f).dp))

            Surface(
                shape = CircleShape,
                color = palette.surface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier.graphicsLayer { translationY = drift * 0.25f },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "OpenTone, Simplified",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.onSurface,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Pure Sound,\nCrafted For You",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Made by Aerous Labs · Stream lossless audio, live synced lyrics, and mixes tailored to your taste.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(20.dp))

        OnboardingActionPill(label = "Next", enabled = true, onClick = onNext)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun OrbitIconBubble(icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    val palette = LocalOpenTonePalette.current
    Surface(
        shape = CircleShape,
        color = palette.surface,
        shadowElevation = if (palette.isDark) 2.dp else 8.dp,
        border = BorderStroke(1.dp, palette.outlineVariant),
        modifier = modifier.size(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun NameSetupStep(
    name: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val valid = isValidProfileName(name)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier.logoScrollToTop(scrollState = scrollState),
            contentAlignment = Alignment.Center,
        ) {
            OpenToneBrandLogo(
                navyColor = palette.logoOuter,
                tealColor = palette.logoInner,
                modifier = Modifier.size(54.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "OpenTone",
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
        )

        Spacer(Modifier.height(32.dp))

        Text(
            text = "What's Your Name?",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Let's personalize your experience.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { incoming ->
                if (incoming.codePointCount(0, incoming.length) <= 30) {
                    onNameChange(incoming)
                }
            },
            label = { Text("Your Name") },
            placeholder = { Text("Enter your name") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.onSurface)
            },
            trailingIcon = {
                if (name.isNotEmpty()) {
                    IconButton(
                        onClick = { onNameChange("") },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear name", tint = palette.onSurfaceVariant)
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (valid) onContinue() }),
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.primary,
                unfocusedBorderColor = palette.outlineVariant,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface,
                cursorColor = palette.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = "${name.trim().codePointCount(0, name.trim().length)} / 30",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End),
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(24.dp))

        OnboardingActionPill(
            label = "Continue",
            enabled = valid,
            onClick = onContinue,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ProfilePictureStep(
    avatarPath: String?,
    profileName: String,
    selectedPresetIndex: Int?,
    onPickGallery: () -> Unit,
    onSelectPreset: (Int, PresetAvatar) -> Unit,
    onNext: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val reduceMotion = LocalReduceMotion.current
    val previewScale by animateFloatAsState(
        targetValue = if (!reduceMotion && (avatarPath != null || selectedPresetIndex != null)) 1.04f else 1f,
        animationSpec = OpenToneMotionTokens.bounceSpring(),
        label = "avatarPop",
    )

    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.logoScrollToTop(scrollState = scrollState),
            contentAlignment = Alignment.Center,
        ) {
            OpenToneBrandLogo(
                navyColor = palette.logoOuter,
                tealColor = palette.logoInner,
                modifier = Modifier.size(46.dp),
            )
        }
        Spacer(Modifier.height(14.dp))

        Text(
            text = "Choose Your\nProfile Picture",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pick a picture that represents you.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))

        // Large circular preview flanked by 4 original preset avatars
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                PresetAvatarBubble(
                    preset = PresetAvatar.SUNSET,
                    selected = selectedPresetIndex == 0,
                    onClick = { onSelectPreset(0, PresetAvatar.SUNSET) },
                )
                PresetAvatarBubble(
                    preset = PresetAvatar.CLOUDS,
                    selected = selectedPresetIndex == 1,
                    onClick = { onSelectPreset(1, PresetAvatar.CLOUDS) },
                )
            }

            Box(
                modifier = Modifier
                    .size(136.dp)
                    .graphicsLayer {
                        scaleX = previewScale
                        scaleY = previewScale
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.primaryContainer,
                    border = BorderStroke(3.dp, palette.primary.copy(alpha = 0.45f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(128.dp)
                        .bouncyPress(onClick = onPickGallery),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        UserProfileAvatar(
                            avatarPath = avatarPath,
                            profileName = profileName,
                            incognitoMode = false,
                            size = 122.dp,
                        )
                    }
                }
                Surface(
                    onClick = onPickGallery,
                    shape = CircleShape,
                    color = palette.primary,
                    border = BorderStroke(2.5.dp, palette.background),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .size(40.dp)
                        .bouncyPress(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Choose photo from gallery",
                            tint = palette.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                PresetAvatarBubble(
                    preset = PresetAvatar.WAVE,
                    selected = selectedPresetIndex == 2,
                    onClick = { onSelectPreset(2, PresetAvatar.WAVE) },
                )
                PresetAvatarBubble(
                    preset = PresetAvatar.VINYL,
                    selected = selectedPresetIndex == 3,
                    onClick = { onSelectPreset(3, PresetAvatar.VINYL) },
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Surface(
            onClick = onPickGallery,
            shape = CircleShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outlineVariant),
            shadowElevation = if (palette.isDark) 0.dp else 4.dp,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .bouncyPress(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                Text(
                    text = "Choose from Gallery",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onSurface,
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(22.dp))

        OnboardingActionPill(label = "Next", enabled = true, onClick = onNext)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PresetAvatarBubble(
    preset: PresetAvatar,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.10f else 1f,
        animationSpec = OpenToneMotionTokens.bounceSpring(),
        label = "presetScale_${preset.name}",
    )

    Box(
        modifier = Modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .border(
                width = if (selected) 2.5.dp else 1.5.dp,
                color = if (selected) palette.primary else palette.surface,
                shape = CircleShape,
            )
            .bouncyPress(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (preset) {
                PresetAvatar.SUNSET -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFF8F85), Color(0xFFFFD6CF), Color(0xFF282026))))
                    drawCircle(Color(0xFFFFF1E6), radius = size.minDimension * 0.22f, center = Offset(size.width * 0.5f, size.height * 0.54f))
                    drawRect(Color(0xFF161618), topLeft = Offset(0f, size.height * 0.68f))
                }
                PresetAvatar.CLOUDS -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFFFF6F61), Color(0xFFFFB4AC), Color(0xFFF6F2F4))))
                    drawCircle(Color.White.copy(alpha = 0.72f), radius = size.minDimension * 0.28f, center = Offset(size.width * 0.32f, size.height * 0.68f))
                    drawCircle(Color.White.copy(alpha = 0.65f), radius = size.minDimension * 0.24f, center = Offset(size.width * 0.68f, size.height * 0.62f))
                }
                PresetAvatar.WAVE -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF161618), Color(0xFF421C19))))
                    val p = Path().apply {
                        moveTo(0f, size.height * 0.55f)
                        for (i in 0..8) {
                            val x = size.width * (i / 8f)
                            val y = size.height * (0.55f + 0.18f * sin(i * 1.1).toFloat())
                            lineTo(x, y)
                        }
                    }
                    drawPath(p, color = Color(0xFFFF6F61), style = Stroke(width = 3.5.dp.toPx()))
                }
                PresetAvatar.VINYL -> {
                    drawRect(Color(0xFF161618))
                    drawCircle(Color.White.copy(alpha = 0.14f), radius = size.minDimension * 0.38f, style = Stroke(1.5.dp.toPx()))
                    drawCircle(Color(0xFFFF6F61), radius = size.minDimension * 0.18f)
                    drawCircle(Color(0xFF161618), radius = size.minDimension * 0.06f)
                }
            }
        }
    }
}

private fun renderPresetAvatarPng(preset: PresetAvatar): ByteArray {
    val sz = 256
    val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    when (preset) {
        PresetAvatar.SUNSET -> {
            p.shader = LinearGradient(0f, 0f, 0f, sz.toFloat(), intArrayOf(0xFFFF8F85.toInt(), 0xFFFFD6CF.toInt(), 0xFF282026.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, sz.toFloat(), sz.toFloat(), p)
            p.shader = null
            p.color = 0xFFFFF1E6.toInt()
            c.drawCircle(sz * 0.5f, sz * 0.54f, sz * 0.22f, p)
            p.color = 0xFF161618.toInt()
            c.drawRect(0f, sz * 0.68f, sz.toFloat(), sz.toFloat(), p)
        }
        PresetAvatar.CLOUDS -> {
            p.shader = LinearGradient(0f, 0f, 0f, sz.toFloat(), intArrayOf(0xFFFF6F61.toInt(), 0xFFFFB4AC.toInt(), 0xFFF6F2F4.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, sz.toFloat(), sz.toFloat(), p)
            p.shader = null
            p.color = 0xB8FFFFFF.toInt()
            c.drawCircle(sz * 0.32f, sz * 0.68f, sz * 0.28f, p)
            c.drawCircle(sz * 0.68f, sz * 0.62f, sz * 0.24f, p)
        }
        PresetAvatar.WAVE -> {
            p.shader = LinearGradient(0f, 0f, sz.toFloat(), sz.toFloat(), 0xFF161618.toInt(), 0xFF421C19.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, sz.toFloat(), sz.toFloat(), p)
            p.shader = null
            p.color = 0xFFFF6F61.toInt()
            p.style = Paint.Style.STROKE
            p.strokeWidth = 14f
            p.strokeCap = Paint.Cap.ROUND
            val path = android.graphics.Path()
            path.moveTo(0f, sz * 0.55f)
            for (i in 1..24) {
                val x = sz * (i / 24f)
                val y = sz * (0.55f + 0.16f * sin(i / 24f * 2f * PI).toFloat())
                path.lineTo(x, y)
            }
            c.drawPath(path, p)
        }
        PresetAvatar.VINYL -> {
            c.drawColor(0xFF161618.toInt())
            p.shader = RadialGradient(sz / 2f, sz / 2f, sz * 0.5f, 0xFF282830.toInt(), 0xFF111114.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(sz / 2f, sz / 2f, sz * 0.5f, p)
            p.shader = null
            p.color = 0x30FFFFFF
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4f
            c.drawCircle(sz / 2f, sz / 2f, sz * 0.36f, p)
            p.style = Paint.Style.FILL
            p.color = 0xFFFF6F61.toInt()
            c.drawCircle(sz / 2f, sz / 2f, sz * 0.18f, p)
            p.color = 0xFF161618.toInt()
            c.drawCircle(sz / 2f, sz / 2f, sz * 0.06f, p)
        }
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
    bmp.recycle()
    return out.toByteArray()
}

@Composable
private fun FavoriteArtistsStep(
    artists: List<CuratedArtistItem>,
    artistImages: Map<String, String>,
    selectedArtists: Set<String>,
    activeRegion: ArtistRegion,
    customArtistQuery: String,
    onQueryChange: (String) -> Unit,
    onAddCustom: () -> Unit,
    onRegionSelect: (ArtistRegion) -> Unit,
    onToggleArtist: (String) -> Unit,
    onFinish: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = "Favorite Artists",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = "Pick artists you love to tune your Home feed & autoplay.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = customArtistQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Add any artist…") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = onAddCustom,
                shape = CircleShape,
                color = palette.primary,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(48.dp)
                    .bouncyPress(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add artist", tint = palette.onPrimary)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ArtistRegion.entries, key = { it.name }) { region ->
                val selected = activeRegion == region
                Surface(
                    onClick = { onRegionSelect(region) },
                    shape = CircleShape,
                    color = if (selected) palette.darkPanel else palette.surface,
                    border = BorderStroke(1.dp, if (selected) palette.darkPanel else palette.outlineVariant),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .bouncyPress(),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            text = region.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.onDarkPanel else palette.onSurface,
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(artists, key = { _, a -> a.name }) { _, artist ->
                val isSelected = selectedArtists.any { it.equals(artist.name, ignoreCase = true) }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .bouncyPress(pressedScale = 0.94f) { onToggleArtist(artist.name) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) palette.primary else palette.outlineVariant,
                                    shape = CircleShape,
                                )
                                .padding(3.dp),
                        ) {
                            ArtistPortraitAvatar(
                                name = artist.name,
                                imageUrl = artistImages[artist.name.lowercase()],
                                size = 72.dp,
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = CircleShape,
                                color = palette.primary,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(24.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = palette.onPrimary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = palette.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OnboardingActionPill(
            label = if (selectedArtists.isEmpty()) "Finish" else "Start Listening (${selectedArtists.size})",
            enabled = true,
            onClick = onFinish,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun OnboardingActionPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.darkPanel,
            contentColor = palette.onDarkPanel,
            disabledContainerColor = palette.surfaceContainerHigh,
            disabledContentColor = palette.onSurfaceVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .bouncyPress(onClick = null),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}
