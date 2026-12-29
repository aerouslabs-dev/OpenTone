package com.aerouslabs.opentone.ui.viewmodel

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingProfileValidationTest {
    @Test
    fun rejectsEmptyOrWhitespaceNames() {
        assertFalse(isValidProfileName(""))
        assertFalse(isValidProfileName("   "))
        assertFalse(isValidProfileName("\t\n "))
    }

    @Test
    fun acceptsLatinBanglaAndEmojiWithinThirtyCodePoints() {
        assertTrue(isValidProfileName("A"))
        assertTrue(isValidProfileName("  Listener  "))
        assertTrue(isValidProfileName("সঙ্গীত প্রেমী"))
        assertTrue(isValidProfileName("Music 🎧🎵"))
        assertTrue(isValidProfileName("a".repeat(30)))
    }

    @Test
    fun rejectsNamesLongerThanThirtyCodePoints() {
        assertFalse(isValidProfileName("a".repeat(31)))
        assertFalse(isValidProfileName("🎵".repeat(31)))
    }
}
