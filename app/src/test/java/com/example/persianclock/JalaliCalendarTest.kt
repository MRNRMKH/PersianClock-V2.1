package com.example.persianclock

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliCalendarTest {
    private fun j(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).let { JalaliCalendar.fromLocalDate(it) }

    @Test fun nowruzDates() {
        assertEquals(JalaliDate(1403, 1, 1), j(2024, 3, 20))
        assertEquals(JalaliDate(1404, 1, 1), j(2025, 3, 21))
        assertEquals(JalaliDate(1405, 1, 1), j(2026, 3, 21))
    }

    @Test fun knownDate() {
        assertEquals(JalaliDate(1405, 9, 26), j(2026, 12, 17))
    }

    @Test fun leapYears() {
        assertTrue(JalaliCalendar.isLeap(1403))
        assertFalse(JalaliCalendar.isLeap(1404))
        assertEquals(JalaliDate(1403, 12, 30), j(2025, 3, 20))
    }

    @Test fun roundTrip() {
        var d = LocalDate.of(1990, 1, 1)
        val end = LocalDate.of(2060, 1, 1)
        while (d.isBefore(end)) {
            val jd = JalaliCalendar.fromLocalDate(d)
            assertEquals(d, JalaliCalendar.toLocalDate(jd.year, jd.month, jd.day))
            d = d.plusDays(1)
        }
    }

    @Test fun weekdays() {
        assertEquals("پنجشنبه", JalaliCalendar.weekdayName(LocalDate.of(2026, 12, 17)))
        assertEquals("جمعه", JalaliCalendar.weekdayName(LocalDate.of(2026, 12, 18)))
        assertEquals("شنبه", JalaliCalendar.weekdayName(LocalDate.of(2026, 12, 19)))
    }
}

class OccasionsTest {
    @Test fun solarHolidays() {
        val d = JalaliCalendar.toLocalDate(1405, 11, 22)
        assertTrue(Occasions.forDate(d, 0).any { it.holiday })
        assertTrue(Occasions.isHoliday(LocalDate.of(2026, 12, 18), 0)) // جمعه
        assertFalse(Occasions.isHoliday(LocalDate.of(2026, 12, 17), 0) && Occasions.forDate(LocalDate.of(2026, 12, 17), 0).isEmpty())
    }

    @Test fun hijriWorks() {
        val h = Occasions.hijri(LocalDate.of(2026, 12, 17), 0)
        assertTrue(h != null && h.month in 1..12 && h.day in 1..30)
    }
}
