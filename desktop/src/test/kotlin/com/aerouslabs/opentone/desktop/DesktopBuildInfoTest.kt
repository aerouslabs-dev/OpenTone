package com.aerouslabs.opentone.desktop

import androidx.compose.ui.graphics.Color
import com.aerouslabs.opentone.desktop.audio.MpvAudioEngine
import com.aerouslabs.opentone.desktop.theme.DesktopThemeTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopBuildInfoTest {
    @Test
    fun buildInfoMatchesSingleSourceOfTruth() {
        assertEquals("OpenTone Desktop", DesktopBuildInfo.APP_NAME)
        assertEquals("2.0.0", DesktopBuildInfo.VERSION_NAME)
        assertEquals(2, DesktopBuildInfo.GENERATION)
        assertEquals("v2.0 \u00b7 Gen 2", DesktopBuildInfo.SHORT_VERSION)
        assertEquals("Maintained & made by Aerous Labs", DesktopBuildInfo.MAINTAINER)
        assertEquals("Developed by Ahnaf Islam Rafi", DesktopBuildInfo.DEVELOPER)
    }

    @Test
    fun themeTokensMatchAndroidBrandColors() {
        assertEquals(Color(0xFFFF5A1F), DesktopThemeTokens.BrandCoral)
        assertEquals(Color(0xFF121215), DesktopThemeTokens.BrandCharcoal)
        assertFalse(DesktopThemeTokens.Light.isDark)
        assertTrue(DesktopThemeTokens.Dark.isDark)
        assertTrue(DesktopThemeTokens.BlackGlass.isBlackGlass)
        assertEquals(Color(0xFF000000), DesktopThemeTokens.BlackGlass.background)
    }

    @Test
    fun mpvEngineHandlesMissingNativeLibraryGracefully() {
        val engine = MpvAudioEngine()
        try {
            val state = engine.state.value
            assertEquals("libmpv", state.engineName)
            if (!state.engineAvailable) {
                assertTrue(!state.errorMessage.isNullOrBlank())
            }
        } finally {
            engine.close()
        }
    }
}
