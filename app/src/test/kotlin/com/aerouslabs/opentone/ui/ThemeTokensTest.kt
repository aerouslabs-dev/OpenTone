package com.aerouslabs.opentone.ui

import androidx.compose.ui.graphics.Color
import com.aerouslabs.opentone.core.designsystem.theme.ThemeTokens
import kotlin.math.pow
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeTokensTest {
    private fun luminance(c: Color): Double {
        fun ch(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    private fun contrast(fg: Color, bg: Color): Double {
        val l1 = luminance(fg)
        val l2 = luminance(bg)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun lightTokensMatchExactSeedAndContrast() {
        assertEquals(Color(0xFF7C3AED), ThemeTokens.Light.primary)
        assertEquals(Color(0xFFF5F6FA), ThemeTokens.Light.background)
        assertEquals(Color(0xFF1B1B23), ThemeTokens.Light.onSurface)
        assertTrue(contrast(ThemeTokens.Light.onSurface, ThemeTokens.Light.background) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onSurface, ThemeTokens.Light.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onSurfaceVariant, ThemeTokens.Light.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onPrimary, ThemeTokens.Light.primary) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onPrimaryContainer, ThemeTokens.Light.primaryContainer) >= 4.5)
    }

    @Test
    fun darkTokensMatchExactSeedAndContrast() {
        assertEquals(Color(0xFFB9A3FF), ThemeTokens.Dark.primary)
        assertEquals(Color(0xFF121016), ThemeTokens.Dark.background)
        assertEquals(Color(0xFF1A1820), ThemeTokens.Dark.surface)
        assertEquals(Color(0xFFECEAF5), ThemeTokens.Dark.onSurface)
        assertTrue(contrast(ThemeTokens.Dark.onSurface, ThemeTokens.Dark.background) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onSurface, ThemeTokens.Dark.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onSurfaceVariant, ThemeTokens.Dark.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onPrimary, ThemeTokens.Dark.primary) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onPrimaryContainer, ThemeTokens.Dark.primaryContainer) >= 4.5)
    }
}
