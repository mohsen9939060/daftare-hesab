package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.data.db.DaySum

/** The length of a report period. Weeks run Saturday to Friday, months are Persian-calendar months. */
enum class PeriodKind { DAY, WEEK, MONTH }

/** A range of days as Gregorian epoch days, both ends included. */
data class DayRange(val from: Long, val to: Long)

/** Sales of one Persian month (for the chart). */
data class MonthPoint(val year: Int, val month: Int, val total: Long)

/** Receivables of the whole shop: what customers owe, how many owe, and what the shop owes customers. */
data class ReceivablesSummary(val totalOwed: Long, val debtorCount: Int, val totalCredit: Long)

/** Period arithmetic of the reports. Pure Kotlin so it can be unit-tested. */
object ReportPeriods {

    /** The days of the period of [kind] that contains [anchor]. */
    fun range(kind: PeriodKind, anchor: JalaliDate): DayRange {
        val day = anchor.toEpochDay()
        return when (kind) {
            PeriodKind.DAY -> DayRange(day, day)
            PeriodKind.WEEK -> {
                val start = day - anchor.weekdayIndex
                DayRange(start, start + 6)
            }
            PeriodKind.MONTH -> monthRange(anchor.year, anchor.month)
        }
    }

    fun monthRange(year: Int, month: Int): DayRange = DayRange(
        JalaliDate(year, month, 1).toEpochDay(),
        JalaliDate(year, month, JalaliDate.daysInMonth(year, month)).toEpochDay(),
    )

    /** Moves [anchor] by [delta] periods (negative = earlier). Stays put when the calendar range ends. */
    fun shift(kind: PeriodKind, anchor: JalaliDate, delta: Int): JalaliDate = runCatching {
        when (kind) {
            PeriodKind.DAY -> anchor.plusDays(delta.toLong())
            PeriodKind.WEEK -> anchor.plusDays(7L * delta)
            PeriodKind.MONTH -> addMonths(anchor, delta)
        }
    }.getOrDefault(anchor)

    /** Adds [months] calendar months (year changes included); the day is shortened if the month is shorter. Returns [date] unchanged if the result would leave the supported years. */
    fun addMonths(date: JalaliDate, months: Int): JalaliDate {
        val total = date.year * 12 + (date.month - 1) + months
        val year = Math.floorDiv(total, 12)
        if (year !in JalaliDate.MIN_YEAR..JalaliDate.MAX_YEAR) return date
        return date.copyClamped(year = year, month = Math.floorMod(total, 12) + 1)
    }

    /** First and last day covered by a chart of [count] months that ends with the month of [endAnchor]. */
    fun chartRange(endAnchor: JalaliDate, count: Int): DayRange {
        val first = addMonths(endAnchor, -(count - 1))
        return DayRange(monthRange(first.year, first.month).from, monthRange(endAnchor.year, endAnchor.month).to)
    }
}

object ReportMath {

    /** Sales per month for the [count] months ending with the month of [endAnchor], oldest first. */
    fun monthlySeries(daySums: List<DaySum>, endAnchor: JalaliDate, count: Int = 12): List<MonthPoint> {
        val months = (count - 1 downTo 0).map { ReportPeriods.addMonths(endAnchor, -it) }
        val totals = LinkedHashMap<Pair<Int, Int>, Long>()
        months.forEach { totals[it.year to it.month] = 0L }
        for (sum in daySums) {
            val date = runCatching { JalaliDate.fromEpochDay(sum.day) }.getOrNull() ?: continue
            val key = date.year to date.month
            if (key in totals) totals[key] = totals.getValue(key) + sum.total
        }
        return totals.map { (key, total) -> MonthPoint(key.first, key.second, total) }
    }

    /** Total owed by customers, number of debtors, and the credit customers hold with the shop. */
    fun receivables(customers: List<CustomerWithBalance>): ReceivablesSummary {
        var owed = 0L
        var credit = 0L
        var debtors = 0
        for (c in customers) {
            if (c.balance > 0) {
                owed += c.balance
                debtors++
            } else if (c.balance < 0) {
                credit += -c.balance
            }
        }
        return ReceivablesSummary(owed, debtors, credit)
    }

    /** The customers who owe the most (only those who owe anything), biggest first; ties by name, then id. */
    fun topDebtors(customers: List<CustomerWithBalance>, limit: Int = 10): List<CustomerWithBalance> =
        customers.filter { it.balance > 0 }
            .sortedWith(compareByDescending<CustomerWithBalance> { it.balance }.thenBy { it.name.lowercase() }.thenBy { it.id })
            .take(limit)
}

object ChartMath {

    /** Bar heights from 0 to 1 relative to the biggest value; any positive value gets at least a thin bar. */
    fun barFractions(values: List<Long>, minVisible: Float = 0.03f): List<Float> {
        val max = values.maxOrNull() ?: 0L
        if (max <= 0L) return values.map { 0f }
        return values.map { v ->
            if (v <= 0L) 0f else (v.toFloat() / max.toFloat()).coerceAtLeast(minVisible)
        }
    }
}
