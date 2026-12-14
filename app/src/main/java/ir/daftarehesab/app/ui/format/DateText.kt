package ir.daftarehesab.app.ui.format

import android.content.res.Resources
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import java.time.LocalDate

/** Turns dates into translated text (month and weekday names come from the string resources). */
object DateText {

    /** Example: "22 Azar 1405" (or "۲۲ آذر ۱۴۰۵"); with [withWeekday] a weekday name is put in front. */
    fun long(resources: Resources, date: JalaliDate, style: DigitStyle, withWeekday: Boolean = false): String {
        val months = resources.getStringArray(R.array.jalali_months)
        val day = DigitMapper.localize(date.day.toString(), style)
        val year = DigitMapper.localize(date.year.toString(), style)
        val text = resources.getString(R.string.date_long_format, day, months[date.month - 1], year)
        if (!withWeekday) return text
        val weekday = resources.getStringArray(R.array.weekday_names)[date.weekdayIndex]
        return resources.getString(R.string.date_with_weekday_format, weekday, text)
    }

    /** Example: "1405/09/22" in the digits of [style]. */
    fun numeric(date: JalaliDate, style: DigitStyle): String =
        DigitMapper.localize("%04d/%02d/%02d".format(date.year, date.month, date.day), style)

    /** Example: "2026-12-13" in the digits of [style]. */
    fun iso(date: LocalDate, style: DigitStyle): String = DigitMapper.localize(date.toString(), style)
}
