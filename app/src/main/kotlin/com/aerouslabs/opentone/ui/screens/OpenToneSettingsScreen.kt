package com.aerouslabs.opentone.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.BuildConfig
import com.aerouslabs.opentone.R
import com.aerouslabs.opentone.core.data.ThemeMode
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.ui.account.SignInActivity
import com.aerouslabs.opentone.ui.common.Colophon
import com.aerouslabs.opentone.ui.viewmodel.SettingsViewModel

@Composable
fun OpenToneSettingsScreen(
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalOpenTonePalette.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var searchQuery by remember { mutableStateOf("") }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var audioGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
    }
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        audioGranted = granted || ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
    }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsGranted = granted || Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportAll(uri)
    }
    val safAvatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.setProfileAvatar(uri)
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.setProfileAvatar(uri)
    }
    fun launchAvatarPicker() {
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }.onFailure {
            runCatching { safAvatarLauncher.launch(arrayOf("image/*")) }
        }
    }

    LaunchedEffect(state.statusNote) {
        val note = state.statusNote ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(note)
        viewModel.clearNote()
    }

    val q = searchQuery.trim()
    fun matches(vararg keys: String): Boolean = q.isEmpty() || keys.any { it.contains(q, ignoreCase = true) }

    val cardBorder = if (palette.isBlackGlass) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    } else {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Bold Settings Header + Search Bar (matching 1000009743.png)
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(38.dp)
                                .bouncyPress(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search settings",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Profile Card (matching Elena Rossi card in 1000009743.png)
            if (matches("profile", "name", "artists", "genres")) {
                item(key = "profile_card") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyPress(pressedScale = 0.97f) { showEditProfileDialog = true },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .bouncyPress(pressedScale = 0.92f) { launchAvatarPicker() },
                            ) {
                                UserProfileAvatar(
                                    avatarPath = state.profileAvatarPath,
                                    profileName = state.profileName,
                                    incognitoMode = state.incognitoMode,
                                    size = 52.dp,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF0CA396),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.BottomEnd),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = "Change profile picture",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.incognitoMode) {
                                        "Private Session Active"
                                    } else {
                                        state.profileName?.takeIf { it.isNotBlank() } ?: "OpenTone Listener"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = if (state.incognitoMode) {
                                    "Profile avatar hidden while Incognito is on"
                                } else {
                                    buildList {
                                        if (state.favoriteGenres.isNotEmpty()) add("${state.favoriteGenres.size} genres")
                                        if (state.favoriteArtists.isNotEmpty()) add("${state.favoriteArtists.size} favorite artists")
                                    }.joinToString(" · ").ifEmpty { "Tap photo to change DP · tap row for name" }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Visual Appearance Picker modeled on Theme Picker UI_Appearance Settings Design.jpg
            if (matches("appearance", "theme", "light", "dark", "black", "glass", "auto", "mode", "accent")) {
                item(key = "appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "APPEARANCE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = cardBorder,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                // Live mini schedule/track preview strip matching reference card
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (palette.isDark) Color(0xFF0E1D2D) else Color(0xFFF3F7FA),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF0B1A2E),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(
                                                    text = "LIVE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF2ED3C4),
                                                )
                                                Text(
                                                    text = BuildConfig.VERSION_NAME,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.verticalGradient(listOf(Color(0xFF0CA396), Color(0xFF0B1A2E))),
                                                ),
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "Now Playing · OpenTone",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = when (state.themeMode) {
                                                    ThemeMode.LIGHT -> "Mode: Light"
                                                    ThemeMode.DARK -> "Mode: Dark"
                                                    ThemeMode.BLACK_GLASS -> "Mode: Black Glass"
                                                    ThemeMode.SYSTEM -> "Mode: Automatic"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                // Unified 4-Mode Appearance Selector (no duplicate Mist Light / Navy Dusk presets)
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "THEME MODE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        AppearancePreviewOption(
                                            label = "Automatic",
                                            mode = ThemeMode.SYSTEM,
                                            selected = state.themeMode == ThemeMode.SYSTEM,
                                            onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        AppearancePreviewOption(
                                            label = "Light",
                                            mode = ThemeMode.LIGHT,
                                            selected = state.themeMode == ThemeMode.LIGHT,
                                            onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        AppearancePreviewOption(
                                            label = "Dark",
                                            mode = ThemeMode.DARK,
                                            selected = state.themeMode == ThemeMode.DARK,
                                            onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        AppearancePreviewOption(
                                            label = "Black",
                                            mode = ThemeMode.BLACK_GLASS,
                                            selected = state.themeMode == ThemeMode.BLACK_GLASS,
                                            onClick = { viewModel.setThemeMode(ThemeMode.BLACK_GLASS) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                SettingsRowDivider()
                                SettingsBadgeToggleRow(
                                    icon = Icons.Rounded.ColorLens,
                                    badgeColor = Color(0xFF0CA396),
                                    title = "Dynamic Album Art UI",
                                    subtitle = "Adapt player & visualizer palette to active cover art",
                                    checked = state.dynamicArtTheme,
                                    onCheckedChange = viewModel::setDynamicArtTheme,
                                )
                                SettingsRowDivider()
                                SettingsBadgeToggleRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    badgeColor = Color(0xFF0B1A2E),
                                    title = "Private / Incognito Mode",
                                    subtitle = "Pause listening journal, history & recommendations",
                                    checked = state.incognitoMode,
                                    onCheckedChange = viewModel::setIncognitoMode,
                                )
                            }
                        }
                    }
                }
            }

            // Audio & DSP Card with Colored Icon Badges & Pill Switches
            if (matches("audio", "dsp", "bass", "equalizer", "automix", "usb", "dac", "crossfade", "replaygain")) {
                item(key = "audio") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.Equalizer,
                                badgeColor = Color(0xFF6366F1),
                                title = "Equalizer",
                                trailing = state.eqActiveName,
                                onClick = onOpenEqualizer,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.Speaker,
                                badgeColor = Color(0xFFEF4444),
                                title = "Rich Bass Boost",
                                subtitle = "Warm sub-bass punch without distortion",
                                checked = state.richBass,
                                onCheckedChange = viewModel::setRichBass,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.GraphicEq,
                                badgeColor = Color(0xFFEC4899),
                                title = "Automix",
                                subtitle = "Beat-matched transitions",
                                checked = state.automix,
                                onCheckedChange = viewModel::setAutomix,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.Usb,
                                badgeColor = Color(0xFF10B981),
                                title = "Bit-perfect USB DAC",
                                subtitle = "Android 14+ lossless output",
                                checked = state.bitPerfect,
                                onCheckedChange = viewModel::setBitPerfect,
                            )
                            SettingsRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text("Crossfade", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0, 3, 6, 10).forEach { sec ->
                                        FilterChip(
                                            selected = state.crossfadeSeconds == sec,
                                            onClick = { viewModel.setCrossfade(sec) },
                                            label = { Text(if (sec == 0) "Off" else "${sec}s") },
                                            shape = CircleShape,
                                            modifier = Modifier.bouncyPress(),
                                        )
                                    }
                                }
                            }
                            SettingsRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text("ReplayGain", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Off", 1 to "Track", 2 to "Album").forEach { (mode, label) ->
                                        FilterChip(
                                            selected = state.replayGainMode == mode,
                                            onClick = { viewModel.setReplayGain(mode) },
                                            label = { Text(label) },
                                            shape = CircleShape,
                                            modifier = Modifier.bouncyPress(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Streaming, Lyrics & Feel
            if (matches("streaming", "data", "lyrics", "haptics", "account", "youtube")) {
                item(key = "playback_prefs") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.DataSaverOn,
                                badgeColor = Color(0xFF0EA5E9),
                                title = "Data Saver Streaming",
                                subtitle = "Lower bitrate on metered networks",
                                checked = state.efficientStreaming,
                                onCheckedChange = viewModel::setEfficient,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.Lyrics,
                                badgeColor = Color(0xFFF59E0B),
                                title = "Synced Lyrics",
                                subtitle = "Fetch real-time word & line lyrics",
                                checked = state.timedLyrics,
                                onCheckedChange = viewModel::setTimedLyrics,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.Lock,
                                badgeColor = Color(0xFF7C3AED),
                                title = "Lockscreen Live Lyrics",
                                subtitle = "Show real-time synced lines on lockscreen controls",
                                checked = state.lockscreenLyrics,
                                onCheckedChange = viewModel::setLockscreenLyrics,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                badgeColor = Color(0xFFEC4899),
                                title = "Floating Live Lyrics",
                                subtitle = "Show floating live lyrics bar across tabs",
                                checked = state.floatingLyrics,
                                onCheckedChange = viewModel::setFloatingLyrics,
                            )
                            SettingsRowDivider()
                            SettingsBadgeToggleRow(
                                icon = Icons.Rounded.Vibration,
                                badgeColor = Color(0xFF8B5CF6),
                                title = "Tactile Haptics",
                                checked = state.haptics,
                                onCheckedChange = viewModel::setHaptics,
                            )
                            SettingsRowDivider()
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.AccountCircle,
                                badgeColor = Color(0xFF2563EB),
                                title = "YouTube Music Account",
                                trailing = if (state.isSignedIn) "Sign out" else "Sign in",
                                onClick = {
                                    if (state.isSignedIn) {
                                        viewModel.signOut()
                                    } else {
                                        context.startActivity(Intent(context, SignInActivity::class.java))
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Permissions & Data
            if (matches("permission", "audio", "notification", "backup", "history", "clear")) {
                item(key = "permissions_data") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.AudioFile,
                                badgeColor = Color(0xFF14B8A6),
                                title = "Local Audio Access",
                                trailing = if (audioGranted) "Granted" else "Grant",
                                onClick = { if (!audioGranted) audioPermLauncher.launch(audioPermission) },
                            )
                            if (Build.VERSION.SDK_INT >= 33) {
                                SettingsRowDivider()
                                SettingsBadgeNavRow(
                                    icon = Icons.Rounded.Notifications,
                                    badgeColor = Color(0xFFF97316),
                                    title = "Playback Notifications",
                                    trailing = if (notificationsGranted) "Granted" else "Grant",
                                    onClick = {
                                        if (!notificationsGranted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                )
                            }
                            SettingsRowDivider()
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.Security,
                                badgeColor = Color(0xFF64748B),
                                title = "System App Settings",
                                trailing = "",
                                onClick = {
                                    val intent = Intent(
                                        AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    )
                                    context.startActivity(intent)
                                },
                            )
                            SettingsRowDivider()
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.Backup,
                                badgeColor = Color(0xFF22C55E),
                                title = "Export Library Backup",
                                trailing = "JSON",
                                onClick = { exportLauncher.launch(viewModel.suggestedBackupName()) },
                            )
                            SettingsRowDivider()
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.DeleteOutline,
                                badgeColor = Color(0xFFEF4444),
                                title = "Clear Listening History",
                                trailing = "",
                                onClick = viewModel::clearHistory,
                            )
                            SettingsRowDivider()
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.AutoGraph,
                                badgeColor = Color(0xFFEC4899),
                                title = "Clear Search History",
                                trailing = "",
                                onClick = viewModel::clearSearches,
                            )
                        }
                    }
                }
            }

            // About OpenTone
            if (matches("about", "version", "stable", "aerous")) {
                item(key = "about_footer") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsBadgeNavRow(
                                icon = Icons.Rounded.Info,
                                badgeColor = Color(0xFF7C3AED),
                                title = "About OpenTone",
                                trailing = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.RELEASE_CHANNEL}",
                                onClick = onOpenAbout,
                            )
                        }
                    }
                }
            }

            item(key = "colophon") {
                Colophon()
            }
        }
    }

    if (showEditProfileDialog) {
        var draftName by remember(state.profileName) { mutableStateOf(state.profileName.orEmpty()) }
        GlassDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = "Your Profile",
            subtitle = "Update your OpenTone photo & display name",
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        viewModel.setProfileName(draftName)
                        showEditProfileDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserProfileAvatar(
                    avatarPath = state.profileAvatarPath,
                    profileName = draftName.ifBlank { state.profileName },
                    incognitoMode = state.incognitoMode,
                    size = 78.dp,
                    modifier = Modifier.bouncyPress(pressedScale = 0.94f) { launchAvatarPicker() },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { launchAvatarPicker() },
                        label = { Text(if (state.profileAvatarPath != null) "Change photo" else "Pick photo") },
                        leadingIcon = {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                    )
                    if (state.profileAvatarPath != null) {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.setProfileAvatar(null) },
                            label = { Text("Remove") },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                label = { Text("Display name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AppearancePreviewOption(
    label: String,
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val checkBg by animateColorAsState(
        targetValue = if (selected) Color(0xFF0F766E) else Color.Transparent,
        label = "appCheck_$label",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .bouncyPress(pressedScale = 0.94f, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when (mode) {
                        ThemeMode.LIGHT -> Brush.horizontalGradient(listOf(Color(0xFFF6F7FA), Color(0xFFF6F7FA)))
                        ThemeMode.DARK -> Brush.horizontalGradient(listOf(Color(0xFF1A1822), Color(0xFF1A1822)))
                        ThemeMode.BLACK_GLASS -> Brush.horizontalGradient(listOf(Color(0xFF000000), Color(0xFF0B0B14)))
                        ThemeMode.SYSTEM -> Brush.horizontalGradient(
                            0.0f to Color(0xFFF6F7FA),
                            0.49f to Color(0xFFF6F7FA),
                            0.50f to Color(0xFF14131A),
                            1.0f to Color(0xFF14131A),
                        )
                    },
                ),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .height(14.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(4.dp),
                color = when (mode) {
                    ThemeMode.LIGHT -> Color(0xFFE59838)
                    ThemeMode.DARK -> Color(0xFF7B571B)
                    ThemeMode.BLACK_GLASS -> Color(0xFF6D28D9)
                    ThemeMode.SYSTEM -> Color(0xFFC8832E)
                },
            ) {}
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Surface(
            modifier = Modifier.size(20.dp),
            shape = CircleShape,
            color = checkBg,
            border = if (!selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
        ) {
            if (selected) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsBadgeToggleRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(icon = icon, color = badgeColor)
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        ModernPillSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsBadgeNavRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    trailing: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(icon = icon, color = badgeColor)
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
        )
        if (trailing.isNotEmpty()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    color: Color,
) {
    Surface(
        modifier = Modifier.size(32.dp),
        shape = RoundedCornerShape(9.dp),
        color = color,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ModernPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF22C55E) else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pillThumb",
    )
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 2.dp,
        ) {}
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp),
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}
