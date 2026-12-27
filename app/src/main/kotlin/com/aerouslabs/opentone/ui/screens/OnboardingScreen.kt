package com.aerouslabs.opentone.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.aerouslabs.opentone.core.designsystem.theme.Motion
import com.aerouslabs.opentone.ui.viewmodel.ArtistRegion
import com.aerouslabs.opentone.ui.viewmodel.CuratedArtistItem
import com.aerouslabs.opentone.ui.viewmodel.OnboardingViewModel
import java.util.Locale

private val DefaultGenres = setOf("Pop", "Indie", "Lo-Fi", "Bollywood")

/**
 * 3-step onboarding modeled directly on image_c5681a.jpg in OpenTone's deep-navy & teal palette:
 * Step 0: Floating orbit medallions + centered pill hero
 * Step 1: Live framed card cluster + User Name capture
 * Step 2: Dynamic catalog-backed artist capsules + face-safe portraits
 */
@Composable
fun OnboardingScreen(
    onComplete: (name: String, genres: Set<String>, artists: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var selectedArtists by rememberSaveable { mutableStateOf(setOf<String>()) }
    var activeRegion by rememberSaveable { mutableStateOf(ArtistRegion.ALL) }
    var customArtistQuery by rememberSaveable { mutableStateOf("") }

    val canvasBg = Color(0xFFF6F8FA)
    val ink = Color(0xFF0B1A2E)
    val teal = Color(0xFF0CA396)
    val muted = Color(0xFF516376)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Full-width 3-segment top progress track + optional back & Skip (image_c5681a.jpg)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(3) { idx ->
                    val fillColor by animateColorAsState(
                        targetValue = if (idx <= step) ink else Color(0xFFD9E1E8),
                        animationSpec = Motion.snappy(),
                        label = "seg_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(fillColor),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (step > 0) {
                    Surface(
                        onClick = { step -= 1 },
                        modifier = Modifier
                            .size(38.dp)
                            .bouncyPress(),
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE1E7ED)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = ink,
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OpenToneBrandLogo(
                            navyColor = ink,
                            tealColor = teal,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "OpenTone",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = ink,
                        )
                    }
                }

                TextButton(
                    onClick = { onComplete(name, DefaultGenres, selectedArtists) },
                    modifier = Modifier.bouncyPress(),
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = muted,
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(160)))
                    }
                },
                label = "onboardingStepContent",
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeOrbitStep(
                        artistImages = uiState.artistImages,
                        ink = ink,
                        teal = teal,
                        muted = muted,
                        onNext = { step = 1 },
                    )
                    1 -> UserNameClusterStep(
                        name = name,
                        onNameChange = { name = it },
                        artistImages = uiState.artistImages,
                        ink = ink,
                        teal = teal,
                        muted = muted,
                        onNext = { step = 2 },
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
                                    selectedArtists = selectedArtists + added
                                    customArtistQuery = ""
                                }
                            },
                            onRegionSelect = { activeRegion = it },
                            onToggleArtist = { artistName ->
                                selectedArtists = if (selectedArtists.any { it.equals(artistName, ignoreCase = true) }) {
                                    selectedArtists.filterNot { it.equals(artistName, ignoreCase = true) }.toSet()
                                } else {
                                    selectedArtists + artistName
                                }
                            },
                            ink = ink,
                            teal = teal,
                            muted = muted,
                            onFinish = { onComplete(name, DefaultGenres, selectedArtists) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeOrbitStep(
    artistImages: Map<String, String>,
    ink: Color,
    teal: Color,
    muted: Color,
    onNext: () -> Unit,
) {
    val floatAnim = rememberInfiniteTransition(label = "welcomeOrbit")
    val drift by floatAnim.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftY",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Soft radial ambient glow + orbit rings matching image_c5681a.jpg panel 1
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFD2F1EE).copy(alpha = 0.72f), Color.Transparent),
                        center = c,
                        radius = size.minDimension * 0.52f,
                    ),
                    center = c,
                    radius = size.minDimension * 0.52f,
                )
                drawCircle(
                    color = ink.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.34f,
                    center = c,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                drawCircle(
                    color = teal.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.45f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Orbiting circular portraits (face-safe alignment)
            PortraitCircle(
                imageUrl = artistImages["arijit singh"],
                size = 76.dp,
                gradient = listOf(ink, teal),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = (-32).dp, y = (16 + drift).dp),
            )
            PortraitCircle(
                imageUrl = artistImages["shreya ghoshal"],
                size = 54.dp,
                gradient = listOf(Color(0xFF0E7490), Color(0xFF22D3EE)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 64.dp, y = (-72 - drift * 0.6f).dp),
            )
            PortraitCircle(
                imageUrl = artistImages["atif aslam"],
                size = 52.dp,
                gradient = listOf(Color(0xFF0F766E), teal),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = (58 + drift * 0.5f).dp),
            )
            PortraitCircle(
                imageUrl = artistImages["pritam"],
                size = 58.dp,
                gradient = listOf(Color(0xFF1E3A5F), Color(0xFF38BDF8)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 12.dp, y = (-34 - drift * 0.5f).dp),
            )
            PortraitCircle(
                imageUrl = artistImages["tahsan"],
                size = 64.dp,
                gradient = listOf(Color(0xFF0B1A2E), Color(0xFF0CA396)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-18).dp, y = (-26 + drift * 0.7f).dp),
            )

            // Centered pill badge ("OpenTone, Simplified") matching panel 1 of image_c5681a.jpg
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, Color(0xFFE6EDF2)),
                modifier = Modifier.graphicsLayer { translationY = drift * 0.3f },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "OpenTone, Simplified",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ink,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Pure Sound,\nCrafted For You",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                lineHeight = 35.sp,
            ),
            color = ink,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Made by Aerous Labs · Stream lossless audio, live synced lyrics, and mixes tailored to your taste.",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(24.dp))

        OnboardingPillCta(label = "Next", ink = ink, onClick = onNext)
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun UserNameClusterStep(
    name: String,
    onNameChange: (String) -> Unit,
    artistImages: Map<String, String>,
    ink: Color,
    teal: Color,
    muted: Color,
    onNext: () -> Unit,
) {
    val greeting = if (name.isBlank()) "Welcome back, Listener" else "Welcome back, ${name.trim()}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Framed mini-preview stack matching panel 2 of image_c5681a.jpg
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.72f),
            border = BorderStroke(1.5.dp, Color(0xFFDCE4EC)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, Color(0xFFE7EEF4)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = teal, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Personalized mixes & Listening Journal",
                                style = MaterialTheme.typography.labelSmall,
                                color = muted,
                            )
                        }
                        Surface(shape = CircleShape, color = Color(0xFFD2F1EE)) {
                            Text(
                                text = "Live",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ink,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFFE7EEF4)),
                    modifier = Modifier.fillMaxWidth(0.92f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Synced Lyrics & Dynamic Colors",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ink,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(shape = CircleShape, color = teal.copy(alpha = 0.16f)) {
                            Text(
                                text = "Hi-Res",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = teal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("arijit singh", "atif aslam", "shreya ghoshal", "pritam").forEachIndexed { i, k ->
                        PortraitCircle(
                            imageUrl = artistImages[k],
                            size = if (i == 1 || i == 2) 48.dp else 38.dp,
                            gradient = listOf(ink, teal),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "What Should We\nCall You?",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                lineHeight = 33.sp,
            ),
            color = ink,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Used for your home greeting and Listening Journal milestones.",
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter your name (e.g. Rafi)") },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = muted) },
            singleLine = true,
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = ink,
                unfocusedBorderColor = Color(0xFFD6E0E8),
                focusedTextColor = ink,
                unfocusedTextColor = ink,
            ),
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(22.dp))

        OnboardingPillCta(label = "Next", ink = ink, onClick = onNext)
        Spacer(Modifier.height(14.dp))
    }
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
    ink: Color,
    teal: Color,
    muted: Color,
    onFinish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Stay Connected to\nYour Artists",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 30.sp,
            ),
            color = ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Pick artists from curated icons & live catalog picks",
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = customArtistQuery,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search or add any artist…") },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = ink,
                    unfocusedBorderColor = Color(0xFFD6E0E8),
                    focusedTextColor = ink,
                    unfocusedTextColor = ink,
                ),
            )
            Surface(
                onClick = onAddCustom,
                shape = CircleShape,
                color = ink,
                modifier = Modifier
                    .size(48.dp)
                    .bouncyPress(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add artist", tint = Color.White)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(ArtistRegion.entries) { region ->
                val selected = region == activeRegion
                Surface(
                    onClick = { onRegionSelect(region) },
                    shape = CircleShape,
                    color = if (selected) ink else Color.White,
                    border = BorderStroke(1.dp, if (selected) ink else Color(0xFFDCE4EC)),
                    modifier = Modifier.bouncyPress(pressedScale = 0.94f),
                ) {
                    Text(
                        text = region.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) Color.White else ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(artists, key = { _, a -> "${a.region}_${a.name}" }) { idx, artist ->
                val isSelected = selectedArtists.any { it.equals(artist.name, ignoreCase = true) }
                val imageUrl = artistImages[artist.name.lowercase(Locale.ROOT)]
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1f,
                    animationSpec = Motion.snappy(),
                    label = "artGridScale_$idx",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .bouncyPress(pressedScale = 0.93f) { onToggleArtist(artist.name) },
                ) {
                    // Rounded stadium capsule card matching panel 3 of image_c5681a.jpg with face-safe crop
                    ArtistCapsuleCard(
                        artist = artist,
                        imageUrl = imageUrl,
                        selected = isSelected,
                        ink = ink,
                        teal = teal,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OnboardingPillCta(
            label = if (selectedArtists.isEmpty()) "Get Started" else "Get Started (${selectedArtists.size})",
            ink = ink,
            onClick = onFinish,
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun OnboardingPillCta(
    label: String,
    ink: Color,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .width(210.dp)
            .height(52.dp)
            .bouncyPress(),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = Color.White),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        )
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun PortraitCircle(
    imageUrl: String?,
    size: Dp,
    gradient: List<Color>,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        shadowElevation = 6.dp,
        border = BorderStroke(2.dp, Color.White),
        modifier = modifier.size(size),
    ) {
        PortraitImageBox(imageUrl = imageUrl, contentDescription = null, gradient = gradient)
    }
}

@Composable
private fun ArtistCapsuleCard(
    artist: CuratedArtistItem,
    imageUrl: String?,
    selected: Boolean,
    ink: Color,
    teal: Color,
) {
    val grad = listOf(Color(artist.accentHexA), Color(artist.accentHexB))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            border = BorderStroke(
                width = if (selected) 2.5.dp else 1.5.dp,
                color = if (selected) teal else Color.White,
            ),
            shadowElevation = if (selected) 8.dp else 3.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            PortraitImageBox(imageUrl = imageUrl, contentDescription = artist.name, gradient = grad)
        }
        if (selected) {
            Surface(
                modifier = Modifier
                    .size(26.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = 6.dp),
                shape = CircleShape,
                color = ink,
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitImageBox(
    imageUrl: String?,
    contentDescription: String?,
    gradient: List<Color>,
) {
    var ok by remember(imageUrl) { mutableStateOf(false) }
    var err by remember(imageUrl) { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        if (!imageUrl.isNullOrBlank() && !err) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                modifier = Modifier.fillMaxSize(),
                onState = { st ->
                    when (st) {
                        is AsyncImagePainter.State.Success -> { ok = true; err = false }
                        is AsyncImagePainter.State.Error -> { err = true }
                        else -> Unit
                    }
                },
            )
        }
        if (imageUrl.isNullOrBlank() || err || !ok) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
