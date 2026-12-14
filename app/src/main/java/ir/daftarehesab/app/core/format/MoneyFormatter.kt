package ir.daftarehesab.app.core.format

/** Formats amounts (whole Toman) with grouped thousands in the digit style of a language. */
object MoneyFormatter {

    /**
     * Formats [amount], for example 1250000 becomes "1,250,000" (LATIN) or "۱٬۲۵۰٬۰۰۰" (PERSIAN).
     * A negative amount gets a leading "-". Screens normally show the absolute value plus a
     * debtor/creditor label instead of a sign.
     */
    fun format(amount: Long, style: DigitStyle): String {
        val raw = amount.toString()
        val negative = raw.startsWith("-")
        val digits = if (negative) raw.substring(1) else raw
        val grouped = digits.reversed()
            .chunked(3)
            .joinToString(separator = style.thousandsSeparator.toString())
            .reversed()
        val text = DigitMapper.localize(grouped, style)
        return if (negative) "-$text" else text
    }
}
