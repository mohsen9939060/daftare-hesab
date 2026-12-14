package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.date.JalaliDate
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Expected values were produced by the jdatetime reference library (see JalaliDate docs). */
class JalaliDateTest {

    @Test
    fun knownAnchorDatesFromEpochDay() {
        assertEquals(JalaliDate(1348, 10, 11), JalaliDate.fromEpochDay(0))        // 1970-01-01
        assertEquals(JalaliDate(1403, 1, 1), JalaliDate.fromEpochDay(19_802))     // 2024-03-20
        assertEquals(JalaliDate(1403, 12, 30), JalaliDate.fromEpochDay(20_167))   // 2025-03-20 (leap day)
        assertEquals(JalaliDate(1404, 1, 1), JalaliDate.fromEpochDay(20_168))     // 2025-03-21
        assertEquals(JalaliDate(1404, 12, 29), JalaliDate.fromEpochDay(20_532))   // 2026-03-20
        assertEquals(JalaliDate(1405, 1, 1), JalaliDate.fromEpochDay(20_533))     // 2026-03-21
        assertEquals(JalaliDate(1405, 9, 22), JalaliDate.fromEpochDay(20_800))    // 2026-12-13
        assertEquals(JalaliDate(1409, 1, 1), JalaliDate.fromEpochDay(21_994))     // 2030-03-21
    }

    @Test
    fun knownAnchorDatesToEpochDay() {
        assertEquals(0L, JalaliDate(1348, 10, 11).toEpochDay())
        assertEquals(20_800L, JalaliDate(1405, 9, 22).toEpochDay())
        assertEquals(20_533L, JalaliDate(1405, 1, 1).toEpochDay())
    }

    @Test
    fun convertsToGregorianLocalDate() {
        assertEquals(LocalDate.of(2026, 12, 13), JalaliDate(1405, 9, 22).toLocalDate())
        assertEquals(LocalDate.of(2025, 3, 21), JalaliDate(1404, 1, 1).toLocalDate())
        assertEquals(JalaliDate(1405, 9, 22), JalaliDate.fromLocalDate(LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun everyDayRoundTripsAndAdvancesByOne() {
        val start = JalaliDate(1380, 1, 1).toEpochDay()
        val end = JalaliDate(1450, 12, 29).toEpochDay()
        var previous = JalaliDate.fromEpochDay(start)
        for (day in start + 1..end) {
            val current = JalaliDate.fromEpochDay(day)
            assertEquals("round trip of epoch day $day", day, current.toEpochDay())
            assertTrue("dates must increase at epoch day $day", current > previous)
            val sameMonth = current.year == previous.year && current.month == previous.month
            if (sameMonth) {
                assertEquals(previous.day + 1, current.day)
            } else {
                assertEquals("month must end at its last day before $current", JalaliDate.daysInMonth(previous.year, previous.month), previous.day)
                assertEquals(1, current.day)
            }
            previous = current
        }
    }

    @Test
    fun leapYears() {
        listOf(1399, 1403, 1408, 1412).forEach { assertTrue("$it should be leap", JalaliDate.isLeapYear(it)) }
        listOf(1400, 1401, 1402, 1404, 1405).forEach { assertFalse("$it should not be leap", JalaliDate.isLeapYear(it)) }
    }

    @Test
    fun monthLengths() {
        assertEquals(31, JalaliDate.daysInMonth(1405, 1))
        assertEquals(31, JalaliDate.daysInMonth(1405, 6))
        assertEquals(30, JalaliDate.daysInMonth(1405, 7))
        assertEquals(30, JalaliDate.daysInMonth(1405, 11))
        assertEquals(29, JalaliDate.daysInMonth(1404, 12))
        assertEquals(30, JalaliDate.daysInMonth(1403, 12))
    }

    @Test
    fun invalidDatesAreRejected() {
        assertFalse(JalaliDate.isValid(1404, 12, 30))
        assertFalse(JalaliDate.isValid(1405, 13, 1))
        assertFalse(JalaliDate.isValid(1405, 7, 31))
        assertFalse(JalaliDate.isValid(1405, 1, 0))
        assertFalse(JalaliDate.isValid(1299, 1, 1))
        assertFalse(JalaliDate.isValid(1701, 1, 1))
        assertThrows(IllegalArgumentException::class.java) { JalaliDate(1405, 0, 1) }
        assertThrows(IllegalArgumentException::class.java) { JalaliDate.fromEpochDay(9_000_000) }
    }

    @Test
    fun weekdayIndexStartsOnSaturday() {
        assertEquals(5, JalaliDate.weekdayIndexOf(0))                 // 1970-01-01 was a Thursday
        assertEquals(1, JalaliDate(1405, 9, 22).weekdayIndex)         // 2026-12-13 is a Sunday
        assertEquals(0, JalaliDate(1405, 9, 21).weekdayIndex)         // Saturday
        assertEquals(6, JalaliDate(1405, 9, 20).weekdayIndex)         // Friday
    }

    @Test
    fun ordering() {
        assertTrue(JalaliDate(1405, 1, 1) < JalaliDate(1405, 1, 2))
        assertTrue(JalaliDate(1404, 12, 29) < JalaliDate(1405, 1, 1))
        assertTrue(JalaliDate(1405, 2, 1) > JalaliDate(1405, 1, 31))
    }
}
