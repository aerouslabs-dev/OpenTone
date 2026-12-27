package com.aerouslabs.opentone.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerouslabs.opentone.core.designsystem.R

/**
 * Central OpenTone v6.4 (Gen 6) design palette.
 * All screen surfaces, panels, headers, waveforms, and badges read exclusively from these tokens.
 * Zero coral or orange tones anywhere in Light, Dark, or AMOLED Black schemes.
 */
@Immutable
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
    val headerContainer: Color,
    val onHeaderContainer: Color,
    val headerSubtleText: Color,
    val headerBadgeContainer: Color,
    val navyPanel: Color,
    val onNavyPanel: Color,
    val onNavyPanelMuted: Color,
    val navyPanelBorder: Color,
    val logoOuter: Color,
    val logoInner: Color,
    val waveInactive: Color,
    val heatmapLevels: List<Color>,
    val isDark: Boolean,
    val isBlackGlass: Boolean = false,
)

object ThemeTokens {
    val Light = OpenTonePalette(
        primary = Color(0xFF0FA396),
        onPrimary = Color(0xFF0C1A30),
        primaryContainer = Color(0xFFD2F1EE),
        onPrimaryContainer = Color(0xFF0C1A30),
        secondary = Color(0xFF0C1A30),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE3EAF2),
        onSecondaryContainer = Color(0xFF0C1A30),
        background = Color(0xFFF7F9FA),
        onBackground = Color(0xFF0C1A30),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEDF2F6),
        surfaceContainerLow = Color(0xFFFAFBFD),
        surfaceContainer = Color(0xFFF1F5F8),
        surfaceContainerHigh = Color(0xFFE6ECF1),
        outline = Color(0xFFC8D2DC),
        outlineVariant = Color(0xFFDCE3E8),
        onSurface = Color(0xFF0C1A30),
        onSurfaceVariant = Color(0xFF5A6B80),
        error = Color(0xFF9E1C28),
        onError = Color(0xFFFFFFFF),
        headerContainer = Color(0xFF0FA396),
        onHeaderContainer = Color(0xFF0C1A30),
        headerSubtleText = Color(0xFF0F2C38),
        headerBadgeContainer = Color(0xFFFFFFFF),
        navyPanel = Color(0xFF0C1A30),
        onNavyPanel = Color(0xFFF1F5F9),
        onNavyPanelMuted = Color(0xFFB3C4D8),
        navyPanelBorder = Color(0xFF1F3452),
        logoOuter = Color(0xFF0C1A30),
        logoInner = Color(0xFF0FA396),
        waveInactive = Color(0xFFDCE3E8),
        heatmapLevels = listOf(
            Color(0xFFEDF2F6),
            Color(0xFFADE5DF),
            Color(0xFF5CC8BE),
            Color(0xFF0FA396),
            Color(0xFF0C1A30),
        ),
        isDark = false,
    )

    val Dark = OpenTonePalette(
        primary = Color(0xFF2DD4C4),
        onPrimary = Color(0xFF08121E),
        primaryContainer = Color(0xFF0F4046),
        onPrimaryContainer = Color(0xFFE5FBF8),
        secondary = Color(0xFF94B4D8),
        onSecondary = Color(0xFF08121E),
        secondaryContainer = Color(0xFF172B44),
        onSecondaryContainer = Color(0xFFE4EEF9),
        background = Color(0xFF08121E),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF102033),
        surfaceVariant = Color(0xFF192D45),
        surfaceContainerLow = Color(0xFF0C1827),
        surfaceContainer = Color(0xFF13253B),
        surfaceContainerHigh = Color(0xFF1B314C),
        outline = Color(0xFF2E4763),
        outlineVariant = Color(0xFF1F344D),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFFA2B5CA),
        error = Color(0xFFE2959B),
        onError = Color(0xFF3E0A10),
        headerContainer = Color(0xFF0E4D4F),
        onHeaderContainer = Color(0xFFF1F5F9),
        headerSubtleText = Color(0xFFC2ECE8),
        headerBadgeContainer = Color(0xFF102033),
        navyPanel = Color(0xFF0C1A30),
        onNavyPanel = Color(0xFFF1F5F9),
        onNavyPanelMuted = Color(0xFFA8BBD0),
        navyPanelBorder = Color(0xFF223956),
        logoOuter = Color(0xFFE4EEF9),
        logoInner = Color(0xFF2DD4C4),
        waveInactive = Color(0xFF273E57),
        heatmapLevels = listOf(
            Color(0xFF16293E),
            Color(0xFF175559),
            Color(0xFF1D8885),
            Color(0xFF2DD4C4),
            Color(0xFF8EF4EA),
        ),
        isDark = true,
    )

    val BlackGlass = OpenTonePalette(
        primary = Color(0xFF2DD4C4),
        onPrimary = Color(0xFF041418),
        primaryContainer = Color(0xFF0B3236),
        onPrimaryContainer = Color(0xFFE5FBF8),
        secondary = Color(0xFF94B4D8),
        onSecondary = Color(0xFF050B12),
        secondaryContainer = Color(0xFF111D2D),
        onSecondaryContainer = Color(0xFFE4EEF9),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF0A111A),
        surfaceVariant = Color(0xFF131E2C),
        surfaceContainerLow = Color(0xFF060A10),
        surfaceContainer = Color(0xFF0E1723),
        surfaceContainerHigh = Color(0xFF162334),
        outline = Color(0xFF25374B),
        outlineVariant = Color(0xFF192636),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFFA2B5CA),
        error = Color(0xFFE2959B),
        onError = Color(0xFF3E0A10),
        headerContainer = Color(0xFF0A3A3D),
        onHeaderContainer = Color(0xFFF1F5F9),
        headerSubtleText = Color(0xFFC2ECE8),
        headerBadgeContainer = Color(0xFF0E1723),
        navyPanel = Color(0xFF08121E),
        onNavyPanel = Color(0xFFF1F5F9),
        onNavyPanelMuted = Color(0xFFA4B7CC),
        navyPanelBorder = Color(0xFF23364C),
        logoOuter = Color(0xFFE4EEF9),
        logoInner = Color(0xFF2DD4C4),
        waveInactive = Color(0xFF1E2D3D),
        heatmapLevels = listOf(
            Color(0xFF111B26),
            Color(0xFF14484B),
            Color(0xFF1A7C79),
            Color(0xFF2DD4C4),
            Color(0xFF8EF4EA),
        ),
        isDark = true,
        isBlackGlass = true,
    )

    fun lightColorScheme(): ColorScheme = with(Light) {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = surface,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceVariant,
            surfaceTint = primary,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
        )
    }

    fun darkColorScheme(): ColorScheme = with(Dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = background,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceVariant,
            surfaceTint = primary,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
        )
    }

    fun blackGlassColorScheme(): ColorScheme = with(BlackGlass) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = background,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceVariant,
            surfaceTint = primary,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError,
        )
    }

    val HeadingDisplay: FontFamily = FontFamily(
        Font(resId = R.font.russo_one, weight = FontWeight.Normal),
        Font(resId = R.font.russo_one, weight = FontWeight.Medium),
        Font(resId = R.font.russo_one, weight = FontWeight.SemiBold),
        Font(resId = R.font.russo_one, weight = FontWeight.Bold),
        Font(resId = R.font.russo_one, weight = FontWeight.ExtraBold),
    )

    @OptIn(ExperimentalTextApi::class)
    private fun urbanistWeight(weight: Int) = Font(
        resId = R.font.urbanist,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

    val BodySans: FontFamily = FontFamily(
        urbanistWeight(400),
        urbanistWeight(500),
        urbanistWeight(600),
        urbanistWeight(700),
        urbanistWeight(800),
    )

    // Backwards-compatible alias retained for callers importing ThemeTokens.GeometricSans
    val GeometricSans: FontFamily get() = BodySans

    val Typography: Typography = Typography(
        displayLarge = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 36.sp,
            lineHeight = 46.sp,
        ),
        displayMedium = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 32.sp,
            lineHeight = 42.sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 28.sp,
            lineHeight = 36.sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 25.sp,
            lineHeight = 33.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 21.sp,
            lineHeight = 29.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = HeadingDisplay,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = 25.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 23.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.25.sp,
        ),
    )

    val Shapes: Shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
}

val LocalOpenTonePalette = staticCompositionLocalOf { ThemeTokens.Light }

@Composable
fun OpenToneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    blackGlass: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = when {
        blackGlass -> ThemeTokens.BlackGlass
        darkTheme -> ThemeTokens.Dark
        else -> ThemeTokens.Light
    }
    val colorScheme = when {
        blackGlass -> ThemeTokens.blackGlassColorScheme()
        darkTheme -> ThemeTokens.darkColorScheme()
        else -> ThemeTokens.lightColorScheme()
    }
    CompositionLocalProvider(LocalOpenTonePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ThemeTokens.Typography,
            shapes = ThemeTokens.Shapes,
            content = content,
        )
    }
}
