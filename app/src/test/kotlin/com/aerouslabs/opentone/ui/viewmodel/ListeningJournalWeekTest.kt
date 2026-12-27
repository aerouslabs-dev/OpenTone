package com.aerouslabs.opentone.ui.viewmodel

import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListeningJournalWeekTest {
    @Test
    fun mondayFirstLocalePlacesTodayAtCorrectWeekdayColumn() {
        // Wednesday, December 23, 2026
        val wednesday = LocalDate.of(2026, 12, 23)
        val weeks = computeCalendarHeatmapWeeks(
            playsByDay = mapOf(wednesday to 4, wednesday.minusDays(2) to 2),
            minsByDay = mapOf(wednesday to 14, wednesday.minusDays(2) to 6),
            today = wednesday,
            locale = Locale.UK,
            weeksCount = 12,
        )
        assertEquals(12, weeks.size)
        val currentWeek = weeks.last()
        assertEquals(7, currentWeek.size)
        assertEquals(DayOfWeek.MONDAY, currentWeek.first().date.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 21), currentWeek[0].date)
        assertEquals(2, currentWeek[0].plays)
        assertEquals(wednesday, currentWeek[2].date)
        assertTrue(currentWeek[2].isToday)
        assertEquals(4, currentWeek[2].plays)
        assertFalse(currentWeek[2].isFuture)
        assertTrue(currentWeek[3].isFuture)
        assertEquals(0, currentWeek[3].plays)
    }

    @Test
    fun sundayFirstLocaleStartsWeekOnSunday() {
        val wednesday = LocalDate.of(2026, 12, 23)
        val weeks = computeCalendarHeatmapWeeks(
            playsByDay = emptyMap(),
            minsByDay = emptyMap(),
            today = wednesday,
            locale = Locale.US,
            weeksCount = 4,
        )
        assertEquals(4, weeks.size)
        val currentWeek = weeks.last()
        assertEquals(DayOfWeek.SUNDAY, currentWeek.first().date.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 20), currentWeek.first().date)
        assertEquals(wednesday, currentWeek[3].date)
        assertTrue(currentWeek[3].isToday)
    }
}
