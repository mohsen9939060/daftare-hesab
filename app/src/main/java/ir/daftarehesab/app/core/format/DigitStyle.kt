package ir.daftarehesab.app.core.format

/**
 * How digits and the thousands separator are written for a language.
 *
 * @property zero the character used for the digit 0 (the other digits follow it in Unicode)
 * @property thousandsSeparator the character placed between groups of three digits
 */
enum class DigitStyle(val zero: Char, val thousandsSeparator: Char) {
    /** 0123456789 and "," (English). */
    LATIN('0', ','),

    /** Extended Arabic-Indic digits (U+06F0..U+06F9), used for Persian, with the Arabic thousands separator. */
    PERSIAN('\u06F0', '\u066C'),

    /** Arabic-Indic digits (U+0660..U+0669), used for Kurdish Sorani, with the Arabic thousands separator. */
    ARABIC_INDIC('\u0660', '\u066C'),
}

/** Converts digits between Latin, Persian and Arabic-Indic forms. Pure Kotlin, safe for unit tests. */
object DigitMapper {

    /** Returns the numeric value (0..9) of [ch] in any supported digit form, or null if it is not a digit. */
    fun digitValue(ch: Char): Int? = when (ch) {
        in '0'..'9' -> ch - '0'
        in '\u0660'..'\u0669' -> ch - '\u0660'
        in '\u06F0'..'\u06F9' -> ch - '\u06F0'
        else -> null
    }

    /** Rewrites every digit of [text] in the digit form of [style]; other characters are kept. */
    fun localize(text: String, style: DigitStyle): String {
        val out = StringBuilder(text.length)
        for (ch in text) {
            val value = digitValue(ch)
            out.append(if (value == null) ch else style.zero + value)
        }
        return out.toString()
    }

    /** Rewrites every digit of [text] as a Latin digit; other characters are kept. */
    fun toLatin(text: String): String = localize(text, DigitStyle.LATIN)
}
