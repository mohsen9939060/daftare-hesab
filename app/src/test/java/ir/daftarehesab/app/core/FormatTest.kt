package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.core.format.MoneyParseError
import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {

    private val persian123 = "\u06F1\u06F2\u06F3"
    private val arabic123 = "\u0661\u0662\u0663"

    // ---- DigitMapper ----

    @Test
    fun digitValueRecognisesAllThreeForms() {
        assertEquals(7, DigitMapper.digitValue('7'))
        assertEquals(7, DigitMapper.digitValue('\u0667'))
        assertEquals(7, DigitMapper.digitValue('\u06F7'))
        assertNull(DigitMapper.digitValue('a'))
        assertNull(DigitMapper.digitValue('\u066C'))
    }

    @Test
    fun localizeConvertsBetweenForms() {
        assertEquals(persian123, DigitMapper.localize("123", DigitStyle.PERSIAN))
        assertEquals(arabic123, DigitMapper.localize("123", DigitStyle.ARABIC_INDIC))
        assertEquals("123", DigitMapper.localize(persian123, DigitStyle.LATIN))
        assertEquals("123", DigitMapper.toLatin(arabic123))
        assertEquals("a-1/2 b", DigitMapper.toLatin("a-\u06F1/\u06F2 b"))
    }

    // ---- MoneyFormatter ----

    @Test
    fun formatsGroupsOfThree() {
        assertEquals("0", MoneyFormatter.format(0, DigitStyle.LATIN))
        assertEquals("999", MoneyFormatter.format(999, DigitStyle.LATIN))
        assertEquals("1,000", MoneyFormatter.format(1_000, DigitStyle.LATIN))
        assertEquals("12,345", MoneyFormatter.format(12_345, DigitStyle.LATIN))
        assertEquals("1,250,000", MoneyFormatter.format(1_250_000, DigitStyle.LATIN))
        assertEquals("999,999,999,999,999", MoneyFormatter.format(999_999_999_999_999L, DigitStyle.LATIN))
    }

    @Test
    fun formatsInPersianAndArabicIndicDigits() {
        assertEquals("\u06F1\u066C\u06F2\u06F5\u06F0\u066C\u06F0\u06F0\u06F0", MoneyFormatter.format(1_250_000, DigitStyle.PERSIAN))
        assertEquals("\u0663\u0660\u0660\u066C\u0660\u0660\u0660", MoneyFormatter.format(300_000, DigitStyle.ARABIC_INDIC))
    }

    @Test
    fun negativeAmountsKeepTheirSign() {
        assertEquals("-1,250", MoneyFormatter.format(-1_250, DigitStyle.LATIN))
        assertEquals("-50,000", MoneyFormatter.format(-50_000, DigitStyle.LATIN))
        assertEquals("-9,223,372,036,854,775,808", MoneyFormatter.format(Long.MIN_VALUE, DigitStyle.LATIN))
    }

    // ---- MoneyParser ----

    private fun valid(text: String): Long = (MoneyParser.parse(text) as MoneyParseResult.Valid).amount

    private fun error(text: String): MoneyParseError = (MoneyParser.parse(text) as MoneyParseResult.Invalid).error

    @Test
    fun parsesPlainAndGroupedNumbers() {
        assertEquals(1250000L, valid("1250000"))
        assertEquals(1250000L, valid("1,250,000"))
        assertEquals(1250000L, valid(" 1 250 000 "))
        assertEquals(1250000L, valid("1.250.000"))
        assertEquals(5L, valid("005"))
    }

    @Test
    fun parsesPersianAndArabicDigitsAndSeparators() {
        assertEquals(123L, valid(persian123))
        assertEquals(123L, valid(arabic123))
        assertEquals(1250000L, valid("\u06F1\u066C\u06F2\u06F5\u06F0\u066C\u06F0\u06F0\u06F0"))
        assertEquals(1250000L, valid("\u0661\u060C\u0662\u0665\u0660\u060C\u0660\u0660\u0660"))
        assertEquals(1250000L, valid("1\u200C250\u00A0000"))
    }

    @Test
    fun rejectsBadInput() {
        assertEquals(MoneyParseError.EMPTY, error(""))
        assertEquals(MoneyParseError.EMPTY, error("  , "))
        assertEquals(MoneyParseError.INVALID_CHARACTERS, error("12a"))
        assertEquals(MoneyParseError.INVALID_CHARACTERS, error("-500"))
        assertEquals(MoneyParseError.INVALID_CHARACTERS, error("12.5"))
        assertEquals(MoneyParseError.INVALID_CHARACTERS, error("1.25"))
        assertEquals(MoneyParseError.NOT_POSITIVE, error("0"))
        assertEquals(MoneyParseError.NOT_POSITIVE, error("000"))
    }

    @Test
    fun rejectsTooLargeAmounts() {
        assertEquals(MoneyParser.MAX_AMOUNT, valid("999999999999999"))
        assertEquals(MoneyParseError.TOO_LARGE, error("1000000000000000"))
        assertEquals(MoneyParseError.TOO_LARGE, error("99999999999999999999999"))
    }

    @Test
    fun formatThenParseRoundTrips() {
        for (style in DigitStyle.entries) {
            for (amount in listOf(1L, 10L, 999L, 1_000L, 123_456L, 1_250_000L, MoneyParser.MAX_AMOUNT)) {
                assertEquals(amount, valid(MoneyFormatter.format(amount, style)))
            }
        }
    }
}
