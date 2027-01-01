package com.aerouslabs.opentone.desktop.theme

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class DesktopThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    BLACK_GLASS("Black Glass"),
    SYSTEM("System"),
}

enum class DesktopAccentColor(val label: String, val color: Color, val lightContainer: Color, val darkContainer: Color) {
    ORANGE("Orange", Color(0xFFFF5A1F), Color(0xFFFFE6DA), Color(0xFF471B0E)),
    CORAL("Coral", Color(0xFFFF6F61), Color(0xFFFFE5E2), Color(0xFF471C19)),
    ROSE("Rose", Color(0xFFF43F5E), Color(0xFFFFE4E8), Color(0xFF4A1520)),
    VIOLET("Violet", Color(0xFF8B5CF6), Color(0xFFEDE9FE), Color(0xFF2D1D54)),
    BLUE("Blue", Color(0xFF3B82F6), Color(0xFFDBEAFE), Color(0xFF172B4D)),
    EMERALD("Emerald", Color(0xFF10B981), Color(0xFFD1FAE5), Color(0xFF0F3527)),
    AMBER("Amber", Color(0xFFF59E0B), Color(0xFFFEF3C7), Color(0xFF422C0A)),
}

/**
 * Strips invisible/control/tofu formatting characters (e.g. zero-width spaces, bidi marks,
 * object replacement glyphs) that show up as broken boxes in custom fonts.
 */
fun sanitizeDisplayText(raw: String): String {
    if (raw.isEmpty()) return raw
    val sb = StringBuilder(raw.length)
    var i = 0
    while (i < raw.length) {
        val cp = raw.codePointAt(i)
        val charCount = Character.charCount(cp)
        when {
            cp == 0x00A0 || cp == 0x2007 || cp == 0x202F || cp == 0x2000 || cp == 0x2001 || cp == 0x2002 || cp == 0x2003 -> sb.append(' ')
            cp in 0x200B..0x200F -> Unit // zero-width / directional marks
            cp in 0x202A..0x202E -> Unit // bidi embeddings/overrides
            cp in 0x2060..0x206F -> Unit // word joiner / invisible math operators
            cp == 0xFEFF || cp == 0xFFFC || cp == 0xFFFD || cp == 0x00AD -> Unit // BOM / replacement / soft hyphen
            Character.getType(cp) == Character.FORMAT.toInt() -> Unit
            Character.getType(cp) == Character.CONTROL.toInt() && cp != '\n'.code && cp != '\t'.code -> Unit
            else -> sb.appendCodePoint(cp)
        }
        i += charCount
    }
    return sb.toString().replace(Regex("\\s{2,}"), " ").trim()
}

fun detectWindowsDarkTheme(): Boolean {
    val os = System.getProperty("os.name").orEmpty()
    if (!os.contains("Windows", ignoreCase = true)) return false
    return runCatching {
        val proc = ProcessBuilder(
            "reg", "query",
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "/v", "AppsUseLightTheme",
        ).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        proc.waitFor()
        // 0x0 means Dark mode, 0x1 means Light mode
        out.contains("0x0")
    }.getOrDefault(false)
}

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
)

val LocalOpenTonePalette = staticCompositionLocalOf { DesktopThemeTokens.Light }

/**
 * Copied directly from core:designsystem ThemeTokens.kt (v7.0 Coral #FF6F61 + Charcoal #161618)
 * so Desktop matches Android without modifying any Android module.
 */
object DesktopThemeTokens {
    val HeadingDisplay: FontFamily = FontFamily(
        Font("font/russo_one.ttf", weight = FontWeight.Normal),
        Font("font/russo_one.ttf", weight = FontWeight.Bold),
        Font("font/russo_one.ttf", weight = FontWeight.ExtraBold),
    )

    val BodySans: FontFamily = FontFamily(
        Font("font/urbanist.ttf", weight = FontWeight.Normal),
        Font("font/urbanist.ttf", weight = FontWeight.Medium),
        Font("font/urbanist.ttf", weight = FontWeight.SemiBold),
        Font("font/urbanist.ttf", weight = FontWeight.Bold),
    )

    val BrandCoral = Color(0xFFFF5A1F)
    val BrandCharcoal = Color(0xFF121215)
    val DecorativeMuted = Color(0xFFB9BBD1)
    val ReadableMutedLight = Color(0xFF6B6260)

    val Light = OpenTonePalette(
        primary = BrandCoral,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFE3D4),
        onPrimaryContainer = Color(0xFF4A1606),
        secondary = BrandCharcoal,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFECE6E2),
        onSecondaryContainer = BrandCharcoal,
        background = Color(0xFFFFF3EC),
        onBackground = BrandCharcoal,
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF6EBE4),
        surfaceContainerLow = Color(0xFFFFF7F2),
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
            fontSize = 20.sp,
            lineHeight = 28.sp,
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
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = 14.sp,
        ),
    )

    val Shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
}

@Composable
fun OpenToneDesktopTheme(
    mode: DesktopThemeMode = DesktopThemeMode.LIGHT,
    accent: DesktopAccentColor = DesktopAccentColor.ORANGE,
    content: @Composable () -> Unit,
) {
    val basePalette = when (mode) {
        DesktopThemeMode.LIGHT -> DesktopThemeTokens.Light
        DesktopThemeMode.DARK -> DesktopThemeTokens.Dark
        DesktopThemeMode.BLACK_GLASS -> DesktopThemeTokens.BlackGlass
        DesktopThemeMode.SYSTEM -> if (detectWindowsDarkTheme()) DesktopThemeTokens.Dark else DesktopThemeTokens.Light
    }
    val palette = if (accent == DesktopAccentColor.ORANGE) {
        basePalette
    } else {
        basePalette.copy(
            primary = accent.color,
            primaryContainer = if (basePalette.isDark) accent.darkContainer else accent.lightContainer,
            onPrimaryContainer = if (basePalette.isDark) Color(0xFFFFFFFF) else Color(0xFF161618),
            logoInner = accent.color,
        )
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
            typography = DesktopThemeTokens.Typography,
            shapes = DesktopThemeTokens.Shapes,
            content = content,
        )
    }
}
