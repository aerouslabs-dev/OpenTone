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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aerouslabs.opentone.BuildConfig
import com.aerouslabs.opentone.core.data.ThemeMode
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.OpenToneSpringSwitch
import com.aerouslabs.opentone.core.designsystem.motion.logoScrollToTop
import com.aerouslabs.opentone.core.designsystem.motion.isSystemReducedMotionActive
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
    val systemReducedMotion = remember(context) { isSystemReducedMotionActive(context) }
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
        }
    }

    LaunchedEffect(state.statusNote) {
        val note = state.statusNote ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(note)
        viewModel.clearNote()
    }

    val q = searchQuery.trim()
    fun matches(vararg keys: String): Boolean = q.isEmpty() || keys.any { it.contains(q, ignoreCase = true) }

    val cardBorder = BorderStroke(1.dp, palette.outlineVariant)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Pinned top bar outside LazyColumn so scrolling never slides content beneath the status bar
        topBar = {
            Surface(
                color = palette.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.onBackground,
                            )
                        }
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.onBackground,
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bouncyPress { showEditProfileDialog = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            UserProfileAvatar(
                                avatarPath = state.profileAvatarPath,
                                profileName = state.profileName,
                                incognitoMode = state.incognitoMode,
                                size = 36.dp,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        border = cardBorder,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search settings",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.onSurface),
                                    cursorBrush = SolidColor(palette.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val settingsListState = rememberLazyListState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            DriftingAmbientBlobs(intensity = 0.45f)
            LazyColumn(
                state = settingsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            // Profile Card matching Settings mockup (large avatar + coral edit badge + Edit Profile pill)
            if (matches("profile", "name", "avatar", "photo", "artists", "genres")) {
                item(key = "profile_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surface,
                        border = cardBorder,
                        shadowElevation = if (palette.isDark) 0.dp else 3.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .bouncyPress(pressedScale = 0.94f) { launchAvatarPicker() },
                            ) {
                                UserProfileAvatar(
                                    avatarPath = state.profileAvatarPath,
                                    profileName = state.profileName,
                                    incognitoMode = state.incognitoMode,
                                    size = 76.dp,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = palette.primary,
                                    border = BorderStroke(2.dp, palette.surface),
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.BottomEnd),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = "Change profile picture",
                                            tint = palette.onPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (state.incognitoMode) {
                                        "Private Session"
                                    } else {
                                        state.profileName?.takeIf { it.isNotBlank() } ?: "Listener"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = if (state.incognitoMode) {
                                    "Profile hidden in Private Mode"
                                } else {
                                    buildList {
                                        if (state.favoriteGenres.isNotEmpty()) add("${state.favoriteGenres.size} genres")
                                        if (state.favoriteArtists.isNotEmpty()) add("${state.favoriteArtists.size} artists")
                                    }.joinToString(" · ").ifEmpty { "Personalize your profile" }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    onClick = { showEditProfileDialog = true },
                                    shape = CircleShape,
                                    color = palette.surfaceContainer,
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .bouncyPress(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = null,
                                            tint = palette.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Edit Profile",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preferences (Audio & DSP)
            if (matches("audio", "dsp", "bass", "equalizer", "automix", "usb", "dac", "crossfade", "replaygain")) {
                item(key = "preferences_header") {
                    SectionLabel("PREFERENCES")
                }
                item(key = "audio") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = cardBorder,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsNavRow(
                                icon = Icons.Rounded.Equalizer,
                                title = "Equalizer",
                                trailing = state.eqActiveName,
                                onClick = onOpenEqualizer,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.Speaker,
                                title = "Rich Bass Boost",
                                subtitle = "Warm sub-bass punch without distortion",
                                checked = state.richBass,
                                onCheckedChange = viewModel::setRichBass,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Automix",
                                subtitle = "Beat-matched transitions",
                                checked = state.automix,
                                onCheckedChange = viewModel::setAutomix,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.Usb,
                                title = "Bit-perfect USB DAC",
                                subtitle = "Android 14+ lossless output",
                                checked = state.bitPerfect,
                                onCheckedChange = viewModel::setBitPerfect,
                            )
                            SettingsRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text("Crossfade", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0, 3, 6, 10).forEach { sec ->
                                        FilterChip(
                                            selected = state.crossfadeSeconds == sec,
                                            onClick = { viewModel.setCrossfade(sec) },
                                            label = { Text(if (sec == 0) "Off" else "${sec}s") },
                                            shape = CircleShape,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.primary,
                                                selectedLabelColor = palette.onPrimary,
                                            ),
                                            modifier = Modifier.bouncyPress(),
                                        )
                                    }
                                }
                            }
                            SettingsRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text("ReplayGain", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Off", 1 to "Track", 2 to "Album").forEach { (mode, label) ->
                                        FilterChip(
                                            selected = state.replayGainMode == mode,
                                            onClick = { viewModel.setReplayGain(mode) },
                                            label = { Text(label) },
                                            shape = CircleShape,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.primary,
                                                selectedLabelColor = palette.onPrimary,
                                            ),
                                            modifier = Modifier.bouncyPress(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Appearance
            if (matches("appearance", "theme", "light", "dark", "black", "glass", "auto", "mode", "accent", "animation", "motion", "reduce")) {
                item(key = "appearance_header") {
                    SectionLabel("APPEARANCE")
                }
                item(key = "appearance") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = cardBorder,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Theme Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.onSurface,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AppearancePreviewOption(
                                        label = "Auto",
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
                            SettingsToggleRow(
                                icon = Icons.Rounded.ColorLens,
                                title = "Dynamic Album Art UI",
                                subtitle = "Adapt player & visualizer palette to active cover art",
                                checked = state.dynamicArtTheme,
                                onCheckedChange = viewModel::setDynamicArtTheme,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.MotionPhotosOff,
                                title = "Remove animations",
                                subtitle = if (systemReducedMotion) {
                                    "Active from system reduced-motion or Battery Saver"
                                } else {
                                    "Disable looping and non-essential motion across the app"
                                },
                                checked = state.reduceMotion || systemReducedMotion,
                                enabled = !systemReducedMotion,
                                onCheckedChange = viewModel::setReduceMotion,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.VisibilityOff,
                                title = "Private / Incognito Mode",
                                subtitle = "Pause listening journal, history & recommendations",
                                checked = state.incognitoMode,
                                onCheckedChange = viewModel::setIncognitoMode,
                            )
                        }
                    }
                }
            }

            // App Settings (Streaming, Lyrics, Haptics, Permissions, Data)
            if (matches("streaming", "data", "lyrics", "haptics", "account", "youtube", "permission", "notification", "backup", "history", "clear")) {
                item(key = "app_settings_header") {
                    SectionLabel("APP SETTINGS")
                }
                item(key = "playback_prefs") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = cardBorder,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.DataSaverOn,
                                title = "Data Saver Streaming",
                                subtitle = "Lower bitrate on metered networks",
                                checked = state.efficientStreaming,
                                onCheckedChange = viewModel::setEfficient,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.Lyrics,
                                title = "Synced Lyrics",
                                subtitle = "Fetch real-time word & line lyrics",
                                checked = state.timedLyrics,
                                onCheckedChange = viewModel::setTimedLyrics,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.Lock,
                                title = "Lockscreen Live Lyrics",
                                subtitle = "Show real-time synced lines on lockscreen controls",
                                checked = state.lockscreenLyrics,
                                onCheckedChange = viewModel::setLockscreenLyrics,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                title = "Floating Live Lyrics",
                                subtitle = "Show floating live lyrics bar across tabs",
                                checked = state.floatingLyrics,
                                onCheckedChange = viewModel::setFloatingLyrics,
                            )
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.Vibration,
                                title = "Tactile Haptics",
                                checked = state.haptics,
                                onCheckedChange = viewModel::setHaptics,
                            )
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Rounded.AccountCircle,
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
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Rounded.AudioFile,
                                title = "Local Audio Access",
                                trailing = if (audioGranted) "Granted" else "Grant",
                                onClick = { if (!audioGranted) audioPermLauncher.launch(audioPermission) },
                            )
                            if (Build.VERSION.SDK_INT >= 33) {
                                SettingsRowDivider()
                                SettingsNavRow(
                                    icon = Icons.Rounded.Notifications,
                                    title = "Playback Notifications",
                                    trailing = if (notificationsGranted) "Granted" else "Grant",
                                    onClick = {
                                        if (!notificationsGranted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                )
                            }
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Rounded.Security,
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
                            SettingsNavRow(
                                icon = Icons.Rounded.Backup,
                                title = "Export Library Backup",
                                trailing = "JSON",
                                onClick = { exportLauncher.launch(viewModel.suggestedBackupName()) },
                            )
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Rounded.DeleteOutline,
                                title = "Clear Listening History",
                                trailing = "",
                                onClick = viewModel::clearHistory,
                            )
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Rounded.AutoGraph,
                                title = "Clear Search History",
                                trailing = "",
                                onClick = viewModel::clearSearches,
                            )
                        }
                    }
                }
            }

            // About
            if (matches("about", "version", "stable", "aerous")) {
                item(key = "about_header") {
                    SectionLabel("ABOUT")
                }
                item(key = "about_footer") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = cardBorder,
                    ) {
                        SettingsNavRow(
                            icon = Icons.Rounded.Info,
                            title = "About OpenTone",
                            trailing = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.RELEASE_CHANNEL}",
                            onClick = onOpenAbout,
                        )
                    }
                }
            }

            item(key = "colophon") {
                Box(modifier = Modifier.navigationBarsPadding()) {
                    Colophon(logoModifier = Modifier.logoScrollToTop(listState = settingsListState))
                }
            }
        }
        }
    }

    if (showEditProfileDialog) {
        var draftName by remember(state.profileName) { mutableStateOf(state.profileName.orEmpty()) }
        GlassDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = "Edit Profile",
            subtitle = "Update your display name or photo",
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    onClick = {
                        viewModel.setProfileName(draftName.trim().take(30))
                        showEditProfileDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditProfileDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Cancel") }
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
                    size = 82.dp,
                    modifier = Modifier.bouncyPress(pressedScale = 0.94f) { launchAvatarPicker() },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    if (!state.profileName.isNullOrBlank() || state.profileAvatarPath != null) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                viewModel.setProfileName("")
                                viewModel.setProfileAvatar(null)
                                draftName = ""
                            },
                            label = { Text("Reset") },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = draftName,
                onValueChange = { if (it.length <= 30) draftName = it },
                label = { Text("Display name") },
                placeholder = { Text("Enter your name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalOpenTonePalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = palette.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun AppearancePreviewOption(
    label: String,
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOpenTonePalette.current
    val checkBg by animateColorAsState(
        targetValue = if (selected) palette.primary else Color.Transparent,
        label = "appCheck_$label",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .bouncyPress(pressedScale = 0.94f, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when (mode) {
                        ThemeMode.LIGHT -> Brush.horizontalGradient(listOf(Color(0xFFFBF9F8), Color(0xFFFFFFFF)))
                        ThemeMode.DARK -> Brush.horizontalGradient(listOf(Color(0xFF0F0F11), Color(0xFF1C1C20)))
                        ThemeMode.BLACK_GLASS -> Brush.horizontalGradient(listOf(Color(0xFF000000), Color(0xFF141418)))
                        ThemeMode.SYSTEM -> Brush.horizontalGradient(
                            0.0f to Color(0xFFFBF9F8),
                            0.49f to Color(0xFFFBF9F8),
                            0.50f to Color(0xFF0F0F11),
                            1.0f to Color(0xFF0F0F11),
                        )
                    },
                ),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .height(12.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(4.dp),
                color = palette.primary,
            ) {}
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = palette.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Surface(
            modifier = Modifier.size(20.dp),
            shape = CircleShape,
            color = checkBg,
            border = if (!selected) BorderStroke(1.5.dp, palette.outline) else null,
        ) {
            if (selected) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = palette.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val palette = LocalOpenTonePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) palette.onSurface else palette.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) palette.onSurface else palette.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        OpenToneSpringSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    trailing: String,
    onClick: () -> Unit,
) {
    val palette = LocalOpenTonePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .bouncyPress(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailing.isNotEmpty()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    val palette = LocalOpenTonePalette.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp),
        thickness = 0.75.dp,
        color = palette.outlineVariant,
    )
}
