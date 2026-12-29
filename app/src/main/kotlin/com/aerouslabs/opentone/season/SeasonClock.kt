package com.aerouslabs.opentone.season

import java.time.LocalDate

/**
 * Injectable date/clock source so seasonal windows (Wrapped & New Year) stay 100% deterministic
 * under unit tests across boundary dates (4 Dec, 5 Dec, 31 Dec, 1 Jan, 10 Jan, 11 Jan).
 */
fun interface SeasonClock {
    fun today(): LocalDate

    companion object {
        val System: SeasonClock = SeasonClock { LocalDate.now() }
    }
}

object SeasonRules {
    /**
     * Returns the Wrapped season year (the year that is ending) ONLY from **5 December** through
     * **10 January** inclusive, using the device's local date:
     * - `5 Dec 2026` .. `31 Dec 2026` -> `2026`
     * - `1 Jan 2027` .. `10 Jan 2027` -> `2026`
     * - `11 Jan` .. `4 Dec` -> `null` (hidden)
     */
    fun activeWrappedYear(date: LocalDate): Int? {
        val month = date.monthValue
        val day = date.dayOfMonth
        return when {
            month == 12 && day >= 5 -> date.year
            month == 1 && day <= 10 -> date.year - 1
            else -> null
        }
    }

    /**
     * Returns the New Year celebration year ONLY from **1 January** through **10 January**
     * inclusive (`1 Jan 2027` .. `10 Jan 2027` -> `2027`), otherwise `null`.
     */
    fun activeNewYear(date: LocalDate): Int? {
        return if (date.monthValue == 1 && date.dayOfMonth <= 10) date.year else null
    }
}
