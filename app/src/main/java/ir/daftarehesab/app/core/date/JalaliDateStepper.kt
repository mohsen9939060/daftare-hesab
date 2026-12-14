package ir.daftarehesab.app.core.date

/** Rules for the "+" / "-" buttons of the date picker. Pure Kotlin so they can be unit-tested. */
object JalaliDateStepper {

    /** Moves the day by [delta] inside the current month, wrapping (31 + 1 -> 1). */
    fun stepDay(date: JalaliDate, delta: Int): JalaliDate {
        val length = JalaliDate.daysInMonth(date.year, date.month)
        return date.copy(day = Math.floorMod(date.day - 1 + delta, length) + 1)
    }

    /** Moves the month by [delta], wrapping (12 + 1 -> 1) and shortening the day when needed. */
    fun stepMonth(date: JalaliDate, delta: Int): JalaliDate =
        date.copyClamped(month = Math.floorMod(date.month - 1 + delta, 12) + 1)

    /** Moves the year by [delta], stopping at the supported range, and shortening the day when needed. */
    fun stepYear(date: JalaliDate, delta: Int): JalaliDate = date.copyClamped(year = date.year + delta)
}
