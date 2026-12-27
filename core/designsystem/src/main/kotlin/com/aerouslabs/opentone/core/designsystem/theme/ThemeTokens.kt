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
 * OpenTone Material 3 color tokens and elevation rules.
 * Light scheme uses an airy ice-lavender canvas; dark scheme uses an OLED-friendly deep charcoal
 * with lightened violet accents verified for >= 4.5:1 contrast.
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
    val isDark: Boolean,
    val isBlackGlass: Boolean = false,
)

/**
 * OpenTone Material 3 color tokens and elevation rules.
 * Aligned to the concentric deep-navy (#0B1A2E) and teal/sea-green (#0CA396) brand identity
 * with crisp neutral light surfaces and deep-navy/black-glass dark variants.
 */
object ThemeTokens {
    val Light = OpenTonePalette(
        primary = Color(0xFF0B9A8E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD2F1EE),
        onPrimaryContainer = Color(0xFF062E2B),
        secondary = Color(0xFF0B1A2E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDEE7F2),
        onSecondaryContainer = Color(0xFF0B1A2E),
        background = Color(0xFFF6F8FA),
        onBackground = Color(0xFF0B1A2E),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEAF0F5),
        surfaceContainerLow = Color(0xFFF9FBFC),
        surfaceContainer = Color(0xFFF0F4F8),
        surfaceContainerHigh = Color(0xFFE4ECF2),
        outline = Color(0xFFCCD6E0),
        outlineVariant = Color(0xFFE1E8F0),
        onSurface = Color(0xFF0B1A2E),
        onSurfaceVariant = Color(0xFF4B5E73),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        isDark = false,
    )

    val Dark = OpenTonePalette(
        primary = Color(0xFF2ED3C4),
        onPrimary = Color(0xFF042623),
        primaryContainer = Color(0xFF0D4442),
        onPrimaryContainer = Color(0xFFCFF7F2),
        secondary = Color(0xFF8FB3D9),
        onSecondary = Color(0xFF091829),
        secondaryContainer = Color(0xFF172B44),
        onSecondaryContainer = Color(0xFFD8E6F7),
        background = Color(0xFF08121E),
        onBackground = Color(0xFFF0F5FA),
        surface = Color(0xFF0D1B2A),
        surfaceVariant = Color(0xFF192B40),
        surfaceContainerLow = Color(0xFF0B1623),
        surfaceContainer = Color(0xFF112133),
        surfaceContainerHigh = Color(0xFF182C42),
        outline = Color(0xFF2C425C),
        outlineVariant = Color(0xFF1F3248),
        onSurface = Color(0xFFF0F5FA),
        onSurfaceVariant = Color(0xFF9FB2C7),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        isDark = true,
    )

    val BlackGlass = OpenTonePalette(
        primary = Color(0xFF2ED3C4),
        onPrimary = Color(0xFF042623),
        primaryContainer = Color(0xFF0B3534),
        onPrimaryContainer = Color(0xFFCFF7F2),
        secondary = Color(0xFF8FB3D9),
        onSecondary = Color(0xFF06101B),
        secondaryContainer = Color(0xFF0E1B2B),
        onSecondaryContainer = Color(0xFFD8E6F7),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF2F6FA),
        surface = Color(0xFF070C12),
        surfaceVariant = Color(0xFF101926),
        surfaceContainerLow = Color(0xFF05080D),
        surfaceContainer = Color(0xFF0B131E),
        surfaceContainerHigh = Color(0xFF121D2D),
        outline = Color(0xFF243347),
        outlineVariant = Color(0xFF182332),
        onSurface = Color(0xFFF2F6FA),
        onSurfaceVariant = Color(0xFF9BAEC2),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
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

    @OptIn(ExperimentalTextApi::class)
    private fun geometricWeight(weight: Int) = Font(
        resId = R.font.montserrat,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

    val GeometricSans: FontFamily = FontFamily(
        geometricWeight(400),
        geometricWeight(500),
        geometricWeight(600),
        geometricWeight(700),
        geometricWeight(800),
    )

    val Typography: Typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.3).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.2).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = GeometricSans,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.4.sp,
        ),
    )

    val Shapes: Shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(16.dp),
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
