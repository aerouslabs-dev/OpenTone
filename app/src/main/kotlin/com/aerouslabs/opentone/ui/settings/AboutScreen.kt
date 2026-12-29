package com.aerouslabs.opentone.ui.settings

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import com.aerouslabs.opentone.BuildConfig
import com.aerouslabs.opentone.R
import com.aerouslabs.opentone.core.designsystem.motion.DriftingAmbientBlobs
import com.aerouslabs.opentone.core.designsystem.motion.logoScrollToTop
import com.aerouslabs.opentone.core.designsystem.theme.LocalOpenTonePalette
import com.aerouslabs.opentone.ui.screens.OpenToneBrandLogo
import com.aerouslabs.opentone.ui.screens.bouncyPress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalOpenTonePalette.current
    val (versionName, versionCode) = remember(context) {
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
        val name = info?.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        val code = info?.let { PackageInfoCompat.getLongVersionCode(it) } ?: BuildConfig.VERSION_CODE.toLong()
        name to code
    }
    val generation = remember(versionName) { deriveGeneration(versionName) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("About OpenTone") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.bouncyPress(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val scrollState = rememberScrollState()
            DriftingAmbientBlobs(intensity = 0.45f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            Spacer(Modifier.height(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(106.dp)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = if (palette.isDark) 0.18f else 0.24f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.surface,
                    border = BorderStroke(
                        1.25.dp,
                        palette.primary.copy(alpha = if (palette.isDark) 0.30f else 0.40f),
                    ),
                    shadowElevation = if (palette.isDark) 4.dp else 10.dp,
                    modifier = Modifier
                        .size(88.dp)
                        .logoScrollToTop(scrollState = scrollState),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        OpenToneBrandLogo(
                            navyColor = palette.logoOuter,
                            tealColor = palette.logoInner,
                            modifier = Modifier.size(62.dp),
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.wordmark),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Pure Audio · Sound Architecture",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AboutRow(label = "App", value = stringResource(R.string.app_name))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutRow(label = "Generation", value = generation)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutRow(label = "Version", value = "$versionName ($versionCode)")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutBadgeRow(label = "Channel", badge = BuildConfig.RELEASE_CHANNEL)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutRow(label = "Release Date", value = BuildConfig.RELEASE_DATE)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutRow(label = "Package ID", value = BuildConfig.APPLICATION_ID)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutRow(label = "Maintainer", value = stringResource(R.string.maintained_by_aerous_labs))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutRow(label = "Developer", value = stringResource(R.string.developed_by_ahnaf))
                }
            }

            Text(
                text = "${stringResource(R.string.maintained_by_aerous_labs)} · ${stringResource(R.string.developed_by_ahnaf)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (palette.isDark) palette.primary else palette.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
            Text(
                text = "Open-source music player licensed under GNU GPL v3.0.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 8.dp, end = 8.dp, bottom = 24.dp),
            )
        }
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AboutBadgeRow(label: String, badge: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Derives the OpenTone Generation strictly from the major semver segment of [versionName]
 * (e.g., "6.3.0" -> "6", "6.3.1" -> "6", "7.0.0" -> "7", "8.0.0" -> "8").
 */
internal fun deriveGeneration(versionName: String): String {
    val major = versionName.trim().substringBefore('.').takeWhile { it.isDigit() }
    return major.ifEmpty { "0" }
}
