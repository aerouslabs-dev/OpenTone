package com.aerouslabs.opentone.ui.settings

import org.junit.Test
import kotlin.test.assertEquals

class AboutGenerationTest {
    @Test
    fun derivesMajorGenerationAcrossMinorAndMajorReleases() {
        assertEquals("6", deriveGeneration("6.3.0"))
        assertEquals("6", deriveGeneration("6.3.1"))
        assertEquals("6", deriveGeneration("6.9.12"))
        assertEquals("7", deriveGeneration("7.0"))
        assertEquals("7", deriveGeneration("7.0.0"))
        assertEquals("8", deriveGeneration("8.0.0"))
        assertEquals("9", deriveGeneration("9.4.2"))
    }
}
