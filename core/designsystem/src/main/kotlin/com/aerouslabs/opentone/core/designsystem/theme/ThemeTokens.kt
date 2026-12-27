package com.aerouslabs.opentone.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerouslabs.opentone.core.designsystem.R

data class OpenTonePalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val outline: Color,
    val outlineVariant: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val error: Color,
    val onError: Color,
    // Semantic v7.0 slots (Coral #FF6F61 + Charcoal #161618 — zero teal, zero navy)
    val headerContainer: Color,
    val onHeaderContainer: Color,
    val headerSubtleText: Color,
    val headerBadgeContainer: Color,
    val darkPanel: Color,
    val onDarkPanel: Color,
    val onDarkPanelMuted: Color,
    val darkPanelBorder: Color,
    val logoOuter: Color,
    val logoInner: Color,
    val waveInactive: Color,
    val decorativeMuted: Color,
    val heatmapLevels: List<Color>,
    val isDark: Boolean,
    val isBlackGlass: Boolean = false,
) {
    // Compatibility aliases so screens migrating cleanly stay concise without teal/navy colors
    val navyPanel: Color get() = darkPanel
    val onNavyPanel: Color get() = onDarkPanel
    val onNavyPanelMuted: Color get() = onDarkPanelMuted
    val navyPanelBorder: Color get() = darkPanelBorder
}

object ThemeTokens {
    val HeadingDisplay: FontFamily = FontFamily(
        Font(R.font.russo_one, weight = FontWeight.Normal),
        Font(R.font.russo_one, weight = FontWeight.Bold),
        Font(R.font.russo_one, weight = FontWeight.ExtraBold),
    )

    val BodySans: FontFamily = FontFamily(
        Font(R.font.urbanist, weight = FontWeight.Normal),
        Font(R.font.urbanist, weight = FontWeight.Medium),
        Font(R.font.urbanist, weight = FontWeight.SemiBold),
        Font(R.font.urbanist, weight = FontWeight.Bold),
    )

    val BrandCoral = Color(0xFFFF6F61)
    val BrandCharcoal = Color(0xFF161618)
    val DecorativeMuted = Color(0xFFB9BBD1)
    val ReadableMutedLight = Color(0xFF6B6D80)

    /**
     * Light (Primary):
     * - Coral `#FF6F61` accent & curved headers (near-black `#161618` ink for WCAG AA >= 4.5:1)
     * - Near-black `#161618` headings, dark mini-player panel & icons
     * - Pure white `#FFFFFF` cards & rounded bottom nav over soft warm-neutral `#FBF9F8` ground
     * - `#B9BBD1` decorative only; `#6B6D80` for readable small text
     */
    val Light = OpenTonePalette(
        primary = BrandCoral,
        onPrimary = BrandCharcoal,
        primaryContainer = Color(0xFFFFE5E2),
        onPrimaryContainer = Color(0xFF5A1610),
        secondary = BrandCharcoal,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFECECF2),
        onSecondaryContainer = BrandCharcoal,
        background = Color(0xFFFBF9F8),
        onBackground = BrandCharcoal,
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF1EFF2),
        surfaceContainerLow = Color(0xFFF8F6F7),
        surfaceContainer = Color(0xFFF2F0F3),
        surfaceContainerHigh = Color(0xFFE7E5EB),
        outline = Color(0xFF8C8FA3),
        outlineVariant = Color(0xFFE5E5EE),
        onSurface = BrandCharcoal,
        onSurfaceVariant = ReadableMutedLight,
        error = Color(0xFFC62828),
        onError = Color(0xFFFFFFFF),
        headerContainer = BrandCoral,
        onHeaderContainer = BrandCharcoal,
        headerSubtleText = Color(0xFF2C1311),
        headerBadgeContainer = Color(0xFFFFFFFF).copy(alpha = 0.88f),
        darkPanel = BrandCharcoal,
        onDarkPanel = Color(0xFFFFFFFF),
        onDarkPanelMuted = Color(0xFFC4C6D6),
        darkPanelBorder = Color(0xFF2A2A2F),
        logoOuter = BrandCharcoal,
        logoInner = BrandCoral,
        waveInactive = Color(0xFFE5E5EE),
        decorativeMuted = DecorativeMuted,
        heatmapLevels = listOf(
            Color(0xFFECECF2),
            Color(0xFFFFD3CE),
            Color(0xFFFFABA3),
            Color(0xFFFF887D),
            Color(0xFFE34E40),
        ),
        isDark = false,
        isBlackGlass = false,
    )

    /**
     * Dark:
     * - Ground `#0F0F11`, Cards `#1C1C20`, Coral `#FF6F61` accent, Crisp light text `#F5F5F7`
     */
    val Dark = OpenTonePalette(
        primary = BrandCoral,
        onPrimary = BrandCharcoal,
        primaryContainer = Color(0xFF421C19),
        onPrimaryContainer = Color(0xFFFFD8D4),
        secondary = Color(0xFFE8E8EE),
        onSecondary = BrandCharcoal,
        secondaryContainer = Color(0xFF26262C),
        onSecondaryContainer = Color(0xFFF5F5F7),
        background = Color(0xFF0F0F11),
        onBackground = Color(0xFFF5F5F7),
        surface = Color(0xFF1C1C20),
        surfaceVariant = Color(0xFF25252B),
        surfaceContainerLow = Color(0xFF17171B),
        surfaceContainer = Color(0xFF1F1F24),
        surfaceContainerHigh = Color(0xFF2B2B32),
        outline = Color(0xFF565764),
        outlineVariant = Color(0xFF2E2E36),
        onSurface = Color(0xFFF5F5F7),
        onSurfaceVariant = Color(0xFFB1B3C4),
        error = Color(0xFFFF8A80),
        onError = Color(0xFF410E0B),
        headerContainer = Color(0xFF2A1614),
        onHeaderContainer = Color(0xFFF5F5F7),
        headerSubtleText = Color(0xFFFFC9C3),
        headerBadgeContainer = Color(0xFFFFFFFF).copy(alpha = 0.12f),
        darkPanel = Color(0xFF16161A),
        onDarkPanel = Color(0xFFF5F5F7),
        onDarkPanelMuted = Color(0xFFB1B3C4),
        darkPanelBorder = Color(0xFF2F2F37),
        logoOuter = Color(0xFFF5F5F7),
        logoInner = BrandCoral,
        waveInactive = Color(0xFF33333C),
        decorativeMuted = Color(0xFF5E6070),
        heatmapLevels = listOf(
            Color(0xFF232329),
            Color(0xFF4A201D),
            Color(0xFF7D2E28),
            Color(0xFFBC463C),
            BrandCoral,
        ),
        isDark = true,
        isBlackGlass = false,
    )

    /**
     * Black (AMOLED):
     * - True `#000000` background with distinctly elevated charcoal tonal steps + crisp borders
     */
    val BlackGlass = Dark.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF111114),
        surfaceVariant = Color(0xFF1A1A1F),
        surfaceContainerLow = Color(0xFF0A0A0D),
        surfaceContainer = Color(0xFF141418),
        surfaceContainerHigh = Color(0xFF222228),
        outline = Color(0xFF4B4C58),
        outlineVariant = Color(0xFF26262E),
        headerContainer = Color(0xFF1E0F0E),
        onHeaderContainer = Color(0xFFF5F5F7),
        headerSubtleText = Color(0xFFFFC9C3),
        headerBadgeContainer = Color(0xFFFFFFFF).copy(alpha = 0.10f),
        darkPanel = Color(0xFF0D0D10),
        onDarkPanel = Color(0xFFF5F5F7),
        onDarkPanelMuted = Color(0xFFB1B3C4),
        darkPanelBorder = Color(0xFF2A2A32),
        waveInactive = Color(0xFF2A2A32),
        heatmapLevels = listOf(
            Color(0xFF151519),
            Color(0xFF451C19),
            Color(0xFF772B25),
            Color(0xFFBC463C),
            BrandCoral,
        ),
        isDark = true,
        isBlackGlass = true,
    )

    val Typography = Typography(
        displayMedium = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 36.sp,
            lineHeight = 46.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 30.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.3).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 26.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.2).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 22.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.1).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 19.sp,
            lineHeight = 26.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        ),
    )

    val Shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
}

val LocalOpenTonePalette = staticCompositionLocalOf { ThemeTokens.Light }

@Composable
fun OpenToneTheme(
    darkTheme: Boolean = false,
    blackGlass: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = when {
        blackGlass -> ThemeTokens.BlackGlass
        darkTheme -> ThemeTokens.Dark
        else -> ThemeTokens.Light
    }
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            surfaceVariant = palette.surfaceVariant,
            surfaceContainerLow = palette.surfaceContainerLow,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.surfaceContainerHigh,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            onSurface = palette.onSurface,
            onSurfaceVariant = palette.onSurfaceVariant,
            error = palette.error,
            onError = palette.onError,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.onSecondaryContainer,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            surfaceVariant = palette.surfaceVariant,
            surfaceContainerLow = palette.surfaceContainerLow,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.surfaceContainerHigh,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            onSurface = palette.onSurface,
            onSurfaceVariant = palette.onSurfaceVariant,
            error = palette.error,
            onError = palette.onError,
        )
    }

    CompositionLocalProvider(LocalOpenTonePalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ThemeTokens.Typography,
            shapes = ThemeTokens.Shapes,
            content = content,
        )
    }
}
