package com.aerouslabs.opentone.ui

import androidx.compose.ui.graphics.Color
import com.aerouslabs.opentone.core.designsystem.theme.ThemeTokens
import org.junit.Test
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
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
    fun lightTokensMatchNavyTealPaletteAndContrast() {
        assertEquals(Color(0xFF0FA396), ThemeTokens.Light.primary)
        assertEquals(Color(0xFF0C1A30), ThemeTokens.Light.secondary)
        assertEquals(Color(0xFFF7F9FA), ThemeTokens.Light.background)
        assertEquals(Color(0xFFFFFFFF), ThemeTokens.Light.surface)
        assertEquals(Color(0xFF5A6B80), ThemeTokens.Light.onSurfaceVariant)
        assertEquals(Color(0xFFDCE3E8), ThemeTokens.Light.outlineVariant)
        assertTrue(contrast(ThemeTokens.Light.onSurface, ThemeTokens.Light.background) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onSurface, ThemeTokens.Light.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onSurfaceVariant, ThemeTokens.Light.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onPrimary, ThemeTokens.Light.primary) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onHeaderContainer, ThemeTokens.Light.headerContainer) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onPrimaryContainer, ThemeTokens.Light.primaryContainer) >= 4.5)
        assertTrue(contrast(ThemeTokens.Light.onNavyPanel, ThemeTokens.Light.navyPanel) >= 4.5)
    }

    @Test
    fun darkAndAmoledTokensDifferentiateSurfacesAndHoldContrast() {
        assertEquals(Color(0xFF2DD4C4), ThemeTokens.Dark.primary)
        assertEquals(Color(0xFF08121E), ThemeTokens.Dark.background)
        assertEquals(Color(0xFF102033), ThemeTokens.Dark.surface)
        assertEquals(Color(0xFFF1F5F9), ThemeTokens.Dark.onSurface)
        assertTrue(contrast(ThemeTokens.Dark.onSurface, ThemeTokens.Dark.background) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onSurface, ThemeTokens.Dark.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onSurfaceVariant, ThemeTokens.Dark.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onPrimary, ThemeTokens.Dark.primary) >= 4.5)
        assertTrue(contrast(ThemeTokens.Dark.onHeaderContainer, ThemeTokens.Dark.headerContainer) >= 4.5)

        assertEquals(Color(0xFF000000), ThemeTokens.BlackGlass.background)
        assertNotEquals(ThemeTokens.BlackGlass.background, ThemeTokens.BlackGlass.surface)
        assertNotEquals(ThemeTokens.BlackGlass.surface, ThemeTokens.BlackGlass.surfaceContainer)
        assertTrue(contrast(ThemeTokens.BlackGlass.onSurface, ThemeTokens.BlackGlass.surface) >= 4.5)
        assertTrue(contrast(ThemeTokens.BlackGlass.onPrimary, ThemeTokens.BlackGlass.primary) >= 4.5)
    }

    @Test
    fun typographyUsesRussoOneHeadingsAndUrbanistBodyWithConceptShapes() {
        assertEquals(ThemeTokens.HeadingDisplay, ThemeTokens.Typography.headlineMedium.fontFamily)
        assertEquals(ThemeTokens.HeadingDisplay, ThemeTokens.Typography.titleLarge.fontFamily)
        assertEquals(ThemeTokens.BodySans, ThemeTokens.Typography.titleMedium.fontFamily)
        assertEquals(ThemeTokens.BodySans, ThemeTokens.Typography.bodyMedium.fontFamily)
        assertEquals(ThemeTokens.BodySans, ThemeTokens.Typography.labelLarge.fontFamily)
    }
}
