package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.data.db.DaySum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportsTest {

    private val sunday = JalaliDate(1405, 9, 22) // 2026-12-13, a Sunday

    private fun customer(id: Long, name: String, balance: Long) =
        CustomerWithBalance(id, name, null, null, 0L, balance, null, null)

    // ---- ranges ----

    @Test
    fun dayRangeIsOneDay() {
        val r = ReportPeriods.range(PeriodKind.DAY, sunday)
        assertEquals(sunday.toEpochDay(), r.from)
        assertEquals(sunday.toEpochDay(), r.to)
    }

    @Test
    fun weekRunsFromSaturdayToFriday() {
        val r = ReportPeriods.range(PeriodKind.WEEK, sunday)
        assertEquals(JalaliDate(1405, 9, 21), JalaliDate.fromEpochDay(r.from))
        assertEquals(JalaliDate(1405, 9, 27), JalaliDate.fromEpochDay(r.to))
        assertEquals(0, JalaliDate.fromEpochDay(r.from).weekdayIndex)
        assertEquals(6, JalaliDate.fromEpochDay(r.to).weekdayIndex)
        // Any day of that week gives the same range; a Saturday is the first day itself.
        assertEquals(r, ReportPeriods.range(PeriodKind.WEEK, JalaliDate(1405, 9, 21)))
        assertEquals(r, ReportPeriods.range(PeriodKind.WEEK, JalaliDate(1405, 9, 27)))
    }

    @Test
    fun weekCanCrossAMonthBoundary() {
        val r = ReportPeriods.range(PeriodKind.WEEK, JalaliDate(1405, 9, 30))
        assertEquals(7, r.to - r.from + 1)
        val first = JalaliDate.fromEpochDay(r.from)
        val last = JalaliDate.fromEpochDay(r.to)
        assertTrue(first.month != last.month || first.year != last.year)
    }

    @Test
    fun monthRangeCoversTheWholeMonth() {
        val azar = ReportPeriods.range(PeriodKind.MONTH, sunday)
        assertEquals(JalaliDate(1405, 9, 1), JalaliDate.fromEpochDay(azar.from))
        assertEquals(JalaliDate(1405, 9, 30), JalaliDate.fromEpochDay(azar.to))
        val esfandLeap = ReportPeriods.range(PeriodKind.MONTH, JalaliDate(1403, 12, 5))
        assertEquals(JalaliDate(1403, 12, 30), JalaliDate.fromEpochDay(esfandLeap.to))
        val esfand = ReportPeriods.range(PeriodKind.MONTH, JalaliDate(1404, 12, 5))
        assertEquals(JalaliDate(1404, 12, 29), JalaliDate.fromEpochDay(esfand.to))
        val farvardin = ReportPeriods.range(PeriodKind.MONTH, JalaliDate(1405, 1, 15))
        assertEquals(31, farvardin.to - farvardin.from + 1)
    }

    // ---- shifting ----

    @Test
    fun shiftMovesByDayWeekAndMonth() {
        assertEquals(JalaliDate(1405, 9, 21), ReportPeriods.shift(PeriodKind.DAY, sunday, -1))
        assertEquals(JalaliDate(1405, 9, 29), ReportPeriods.shift(PeriodKind.WEEK, sunday, 1))
        assertEquals(JalaliDate(1405, 10, 22), ReportPeriods.shift(PeriodKind.MONTH, sunday, 1))
    }

    @Test
    fun addMonthsHandlesYearsAndShortMonths() {
        assertEquals(JalaliDate(1406, 1, 15), ReportPeriods.addMonths(JalaliDate(1405, 12, 15), 1))
        assertEquals(JalaliDate(1404, 12, 15), ReportPeriods.addMonths(JalaliDate(1405, 1, 15), -1))
        assertEquals(JalaliDate(1403, 12, 15), ReportPeriods.addMonths(JalaliDate(1405, 1, 15), -13))
        assertEquals(JalaliDate(1405, 7, 30), ReportPeriods.addMonths(JalaliDate(1405, 1, 31), 6))
        assertEquals(JalaliDate(1404, 12, 29), ReportPeriods.addMonths(JalaliDate(1403, 12, 30), 12))
        assertEquals(sunday, ReportPeriods.addMonths(sunday, 0))
    }

    @Test
    fun shiftStopsAtTheEndOfTheCalendar() {
        val last = JalaliDate(JalaliDate.MAX_YEAR, 12, 1)
        assertEquals(last, ReportPeriods.shift(PeriodKind.MONTH, last, 5))
        val edge = JalaliDate(JalaliDate.MAX_YEAR, 12, JalaliDate.daysInMonth(JalaliDate.MAX_YEAR, 12))
        assertEquals(edge, ReportPeriods.shift(PeriodKind.DAY, edge, 1))
        assertEquals(edge, ReportPeriods.shift(PeriodKind.WEEK, edge, 1))
        val first = JalaliDate(JalaliDate.MIN_YEAR, 1, 1)
        assertEquals(first, ReportPeriods.shift(PeriodKind.MONTH, first, -1))
    }

    // ---- chart series ----

    @Test
    fun chartRangeCoversTwelveWholeMonths() {
        val r = ReportPeriods.chartRange(sunday, 12)
        assertEquals(JalaliDate(1404, 10, 1), JalaliDate.fromEpochDay(r.from))
        assertEquals(JalaliDate(1405, 9, 30), JalaliDate.fromEpochDay(r.to))
    }

    @Test
    fun monthlySeriesGroupsDaysIntoMonths() {
        val sums = listOf(
            DaySum(JalaliDate(1405, 9, 1).toEpochDay(), 100),
            DaySum(JalaliDate(1405, 9, 30).toEpochDay(), 50),
            DaySum(JalaliDate(1405, 8, 15).toEpochDay(), 700),
            DaySum(JalaliDate(1404, 10, 1).toEpochDay(), 9),
            DaySum(JalaliDate(1404, 9, 30).toEpochDay(), 12345), // before the window, ignored
            DaySum(JalaliDate(1405, 10, 1).toEpochDay(), 777), // after the window, ignored
        )
        val series = ReportMath.monthlySeries(sums, sunday, 12)
        assertEquals(12, series.size)
        assertEquals(MonthPoint(1404, 10, 9), series.first())
        assertEquals(MonthPoint(1405, 9, 150), series.last())
        assertEquals(700L, series.first { it.month == 8 && it.year == 1405 }.total)
        assertEquals(9L + 700 + 150, series.sumOf { it.total })
        // oldest first, consecutive months
        series.zipWithNext().forEach { (a, b) ->
            assertEquals(ReportPeriods.addMonths(JalaliDate(a.year, a.month, 1), 1).let { it.year to it.month }, b.year to b.month)
        }
    }

    @Test
    fun emptySeriesHasZeros() {
        val series = ReportMath.monthlySeries(emptyList(), sunday, 12)
        assertEquals(12, series.size)
        assertTrue(series.all { it.total == 0L })
    }

    @Test
    fun barFractions() {
        assertEquals(listOf(0f, 0f), ChartMath.barFractions(listOf(0, 0)))
        assertEquals(emptyList<Float>(), ChartMath.barFractions(emptyList()))
        val f = ChartMath.barFractions(listOf(0, 50, 100, 1))
        assertEquals(0f, f[0], 0f)
        assertEquals(0.5f, f[1], 0.0001f)
        assertEquals(1f, f[2], 0f)
        assertEquals(0.03f, f[3], 0.0001f)
    }

    // ---- receivables ----

    @Test
    fun receivablesSummary() {
        val list = listOf(customer(1, "A", 500), customer(2, "B", -200), customer(3, "C", 0), customer(4, "D", 1_000), customer(5, "E", -50))
        val s = ReportMath.receivables(list)
        assertEquals(1_500L, s.totalOwed)
        assertEquals(2, s.debtorCount)
        assertEquals(250L, s.totalCredit)
        assertEquals(ReceivablesSummary(0, 0, 0), ReportMath.receivables(emptyList()))
    }

    @Test
    fun topDebtorsAreSortedAndLimited() {
        val list = (1..15).map { customer(it.toLong(), "C$it", it * 100L) } + customer(99, "Zero", 0) + customer(98, "Credit", -5)
        val top = ReportMath.topDebtors(list, 10)
        assertEquals(10, top.size)
        assertEquals(1_500L, top.first().balance)
        assertEquals(600L, top.last().balance)
        assertTrue(top.none { it.balance <= 0 })
    }

    @Test
    fun topDebtorsTiesUseNameThenId() {
        val top = ReportMath.topDebtors(listOf(customer(3, "b", 10), customer(1, "b", 10), customer(2, "a", 10)))
        assertEquals(listOf(2L, 1L, 3L), top.map { it.id })
    }
}
