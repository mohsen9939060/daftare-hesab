package ir.daftarehesab.app.core.date

import java.time.LocalDate
import java.time.ZoneId

/**
 * A date in the Persian (Jalali / Solar Hijri) calendar. Pure Kotlin so it can be unit-tested on the JVM.
 *
 * Dates are stored in the database as Gregorian "epoch days" (days since 1970-01-01) and converted
 * for display. Supported years are [MIN_YEAR]..[MAX_YEAR]. The conversion uses the 33-year arithmetic
 * algorithm of jalaali-js, cross-checked against the jdatetime library for 1901-2160 (Gregorian).
 *
 * @property month 1..12 (1 = Farvardin)
 */
data class JalaliDate(val year: Int, val month: Int, val day: Int) : Comparable<JalaliDate> {

    init {
        require(isValid(year, month, day)) { "Invalid Jalali date: $year/$month/$day" }
    }

    /** Days since 1970-01-01 (Gregorian) for this date. */
    fun toEpochDay(): Long = (JalaliAlgorithm.toJdn(year, month, day) - JDN_AT_EPOCH).toLong()

    /** The same day as a Gregorian [LocalDate]. */
    fun toLocalDate(): LocalDate = LocalDate.ofEpochDay(toEpochDay())

    /** The date [days] days later (or earlier, if negative). */
    fun plusDays(days: Long): JalaliDate = fromEpochDay(toEpochDay() + days)

    /**
     * A copy with the given fields, where the year and month are forced into range and the day is
     * reduced to the last day of the month if needed (1404/12/30 does not exist, so it becomes 1404/12/29).
     */
    fun copyClamped(year: Int = this.year, month: Int = this.month, day: Int = this.day): JalaliDate {
        val y = year.coerceIn(MIN_YEAR, MAX_YEAR)
        val m = month.coerceIn(1, 12)
        return JalaliDate(y, m, day.coerceIn(1, daysInMonth(y, m)))
    }

    /** Day of week with Saturday = 0, Sunday = 1, ... Friday = 6. */
    val weekdayIndex: Int get() = weekdayIndexOf(toEpochDay())

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)

    companion object {
        const val MIN_YEAR = 1300
        const val MAX_YEAR = 1700

        /** Julian Day Number of 1970-01-01. */
        private const val JDN_AT_EPOCH = 2_440_588

        /** Guard that keeps epoch days inside Int arithmetic of the algorithm. */
        private const val EPOCH_DAY_LIMIT = 2_000_000L

        fun isLeapYear(year: Int): Boolean = JalaliAlgorithm.cal(year).leap == 0

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeapYear(year)) 30 else 29
            else -> throw IllegalArgumentException("Invalid month: $month")
        }

        fun isValid(year: Int, month: Int, day: Int): Boolean =
            year in MIN_YEAR..MAX_YEAR && month in 1..12 && day in 1..daysInMonth(year, month)

        /** Converts days since 1970-01-01 to a Jalali date; throws IllegalArgumentException if out of range. */
        fun fromEpochDay(epochDay: Long): JalaliDate {
            require(epochDay in -EPOCH_DAY_LIMIT..EPOCH_DAY_LIMIT) { "Epoch day out of range: $epochDay" }
            val (y, m, d) = JalaliAlgorithm.fromJdn(epochDay.toInt() + JDN_AT_EPOCH)
            return JalaliDate(y, m, d)
        }

        fun fromLocalDate(date: LocalDate): JalaliDate = fromEpochDay(date.toEpochDay())

        /** Today's date in the phone's time zone. */
        fun today(zone: ZoneId = ZoneId.systemDefault()): JalaliDate = fromLocalDate(LocalDate.now(zone))

        /** Saturday = 0 ... Friday = 6 for the given epoch day (1970-01-01 was a Thursday). */
        fun weekdayIndexOf(epochDay: Long): Int = Math.floorMod(epochDay + 5, 7L).toInt()
    }
}

/** Integer arithmetic of the 33-year Jalali cycle. Kotlin's Int `/` and `%` truncate like the JS original. */
private object JalaliAlgorithm {

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
    )

    class Cal(val leap: Int, val gy: Int, val march: Int)

    fun cal(jy: Int): Cal {
        val gy = jy + 621
        require(jy >= BREAKS[0] && jy < BREAKS[BREAKS.size - 1]) { "Jalali year out of range: $jy" }
        var leapJ = -14
        var jp = BREAKS[0]
        var jump = 0
        for (i in 1 until BREAKS.size) {
            val jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += jump / 33 * 8 + (jump % 33) / 4
            jp = jm
        }
        var n = jy - jp
        leapJ += n / 33 * 8 + (n % 33 + 3) / 4
        if (jump % 33 == 4 && jump - n == 4) leapJ += 1
        val leapG = gy / 4 - (gy / 100 + 1) * 3 / 4 - 150
        val march = 20 + leapJ - leapG
        if (jump - n < 6) n = n - jump + (jump + 4) / 33 * 33
        var leap = ((n + 1) % 33 - 1) % 4
        if (leap == -1) leap = 4
        return Cal(leap, gy, march)
    }

    private fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
        var d = (gy + (gm - 8) / 6 + 100100) * 1461 / 4 + (153 * ((gm + 9) % 12) + 2) / 5 + gd - 34840408
        d = d - (gy + 100100 + (gm - 8) / 6) / 100 * 3 / 4 + 752
        return d
    }

    private fun jdnToGregorianYear(jdn: Int): Int {
        var j = 4 * jdn + 139361631
        j += (4 * jdn + 183187720) / 146097 * 3 / 4 * 4 - 3908
        val i = (j % 1461) / 4 * 5 + 308
        val gm = (i / 153) % 12 + 1
        return j / 1461 - 100100 + (8 - gm) / 6
    }

    fun toJdn(jy: Int, jm: Int, jd: Int): Int {
        val r = cal(jy)
        return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31 - jm / 7 * (jm - 7) + jd - 1
    }

    fun fromJdn(jdn: Int): Triple<Int, Int, Int> {
        var jy = jdnToGregorianYear(jdn) - 621
        val r = cal(jy)
        val jdn1f = gregorianToJdn(jy + 621, 3, r.march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) return Triple(jy, 1 + k / 31, k % 31 + 1)
            k -= 186
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        return Triple(jy, 7 + k / 30, k % 30 + 1)
    }
}
