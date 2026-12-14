package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.date.JalaliDateStepper
import org.junit.Assert.assertEquals
import org.junit.Test

class JalaliDateStepperTest {

    @Test
    fun dayWrapsInsideTheMonth() {
        assertEquals(JalaliDate(1405, 1, 1), JalaliDateStepper.stepDay(JalaliDate(1405, 1, 31), 1))
        assertEquals(JalaliDate(1405, 1, 31), JalaliDateStepper.stepDay(JalaliDate(1405, 1, 1), -1))
        assertEquals(JalaliDate(1405, 9, 23), JalaliDateStepper.stepDay(JalaliDate(1405, 9, 22), 1))
        assertEquals(JalaliDate(1404, 12, 1), JalaliDateStepper.stepDay(JalaliDate(1404, 12, 29), 1))
        assertEquals(JalaliDate(1403, 12, 1), JalaliDateStepper.stepDay(JalaliDate(1403, 12, 30), 1))
    }

    @Test
    fun monthWrapsAndShortensTheDay() {
        assertEquals(JalaliDate(1405, 1, 15), JalaliDateStepper.stepMonth(JalaliDate(1405, 12, 15), 1))
        assertEquals(JalaliDate(1405, 12, 15), JalaliDateStepper.stepMonth(JalaliDate(1405, 1, 15), -1))
        assertEquals(JalaliDate(1405, 7, 30), JalaliDateStepper.stepMonth(JalaliDate(1405, 6, 31), 1))
        assertEquals(JalaliDate(1404, 12, 29), JalaliDateStepper.stepMonth(JalaliDate(1404, 11, 30), 1))
    }

    @Test
    fun yearStopsAtTheLimitsAndShortensTheDay() {
        assertEquals(JalaliDate(1404, 12, 29), JalaliDateStepper.stepYear(JalaliDate(1403, 12, 30), 1))
        assertEquals(JalaliDate(1403, 12, 30), JalaliDateStepper.stepYear(JalaliDate(1403, 12, 30), 0))
        assertEquals(JalaliDate(JalaliDate.MAX_YEAR, 5, 5), JalaliDateStepper.stepYear(JalaliDate(JalaliDate.MAX_YEAR, 5, 5), 1))
        assertEquals(JalaliDate(JalaliDate.MIN_YEAR, 5, 5), JalaliDateStepper.stepYear(JalaliDate(JalaliDate.MIN_YEAR, 5, 5), -1))
    }

    @Test
    fun plusDaysAndClamp() {
        assertEquals(JalaliDate(1405, 9, 21), JalaliDate(1405, 9, 22).plusDays(-1))
        assertEquals(JalaliDate(1405, 10, 1), JalaliDate(1405, 9, 30).plusDays(1))
        assertEquals(JalaliDate(1405, 1, 1), JalaliDate(1404, 12, 29).plusDays(1))
        assertEquals(JalaliDate(1404, 12, 29), JalaliDate(1403, 12, 30).copyClamped(year = 1404))
        assertEquals(JalaliDate(1405, 12, 1), JalaliDate(1405, 1, 1).copyClamped(month = 99, day = 0).copyClamped(day = 1))
    }
}
