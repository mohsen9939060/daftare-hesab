package ir.daftarehesab.app.core.format

/** Why a typed amount was rejected. */
enum class MoneyParseError { EMPTY, INVALID_CHARACTERS, NOT_POSITIVE, TOO_LARGE }

/** Result of [MoneyParser.parse]. */
sealed interface MoneyParseResult {
    data class Valid(val amount: Long) : MoneyParseResult
    data class Invalid(val error: MoneyParseError) : MoneyParseResult
}

/**
 * Turns text typed by a person into a whole-Toman amount. Accepts Latin, Persian and Arabic-Indic
 * digits and ignores common separators (space, comma, Arabic comma/thousands separator).
 * Decimals are not supported; a dot is accepted only as a thousands separator ("1.250.000").
 */
object MoneyParser {

    /** Largest accepted amount (15 digits), far below Long.MAX_VALUE so sums cannot overflow. */
    const val MAX_AMOUNT: Long = 999_999_999_999_999L

    private val IGNORED = setOf(' ', '\u00A0', '\u200C', '\u200E', '\u200F', ',', '\u066C', '\u060C')
    private val DOT_GROUPS = Regex("""\d{1,3}(\.\d{3})+""")

    /** Like [parse], but zero is accepted (used for discounts and free items). Negative numbers are still rejected. */
    fun parseAllowZero(input: String): MoneyParseResult {
        val result = parse(input)
        return if (result is MoneyParseResult.Invalid && result.error == MoneyParseError.NOT_POSITIVE) {
            MoneyParseResult.Valid(0L)
        } else {
            result
        }
    }

    fun parse(input: String): MoneyParseResult {
        var text = DigitMapper.toLatin(input).replace('\u066B', '.').filterNot { it in IGNORED }
        if (text.isEmpty()) return MoneyParseResult.Invalid(MoneyParseError.EMPTY)

        if (text.contains('.')) {
            if (!DOT_GROUPS.matches(text)) return MoneyParseResult.Invalid(MoneyParseError.INVALID_CHARACTERS)
            text = text.replace(".", "")
        }
        if (!text.all { it in '0'..'9' }) return MoneyParseResult.Invalid(MoneyParseError.INVALID_CHARACTERS)

        val trimmed = text.trimStart('0')
        if (trimmed.isEmpty()) return MoneyParseResult.Invalid(MoneyParseError.NOT_POSITIVE)
        if (trimmed.length > 15) return MoneyParseResult.Invalid(MoneyParseError.TOO_LARGE)
        val value = trimmed.toLong()
        if (value > MAX_AMOUNT) return MoneyParseResult.Invalid(MoneyParseError.TOO_LARGE)
        return MoneyParseResult.Valid(value)
    }
}
