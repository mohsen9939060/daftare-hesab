package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.format.MoneyParseError
import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InvoiceTest {

    private fun draft(key: Long, name: String, qty: String, price: String) = LineDraft(key, name, qty, price)

    private fun ok(result: DraftResult) = result as DraftResult.Ok

    private fun failed(result: DraftResult) = (result as DraftResult.Failed).error

    // ---- parseAllowZero ----

    @Test
    fun parseAllowZeroAcceptsZeroButNotNegativesOrJunk() {
        assertEquals(MoneyParseResult.Valid(0L), MoneyParser.parseAllowZero("0"))
        assertEquals(MoneyParseResult.Valid(0L), MoneyParser.parseAllowZero("\u06F0\u06F0"))
        assertEquals(MoneyParseResult.Valid(25L), MoneyParser.parseAllowZero("25"))
        assertEquals(MoneyParseResult.Invalid(MoneyParseError.INVALID_CHARACTERS), MoneyParser.parseAllowZero("-5"))
        assertEquals(MoneyParseResult.Invalid(MoneyParseError.EMPTY), MoneyParser.parseAllowZero(""))
    }

    // ---- math ----

    @Test
    fun subtotalAndTotal() {
        val lines = listOf(InvoiceLine("A", 3, 50_000), InvoiceLine("B", 1, 250_000))
        assertEquals(400_000L, InvoiceMath.subtotal(lines))
        assertEquals(350_000L, InvoiceMath.total(400_000, 50_000))
    }

    @Test
    fun validInvoiceHasNoProblem() {
        assertNull(InvoiceMath.validate(listOf(InvoiceLine("A", 2, 10)), 5))
        assertNull(InvoiceMath.validate(listOf(InvoiceLine("Free gift", 1, 0)), 0))
    }

    @Test
    fun invalidInvoicesAreReported() {
        fun err(lines: List<InvoiceLine>, discount: Long = 0) = InvoiceMath.validate(lines, discount)
        assertEquals(InvoiceError.ITEMS_EMPTY, err(emptyList())?.error)
        assertEquals(InvoiceError.TOO_MANY_ITEMS, err(List(101) { InvoiceLine("A", 1, 1) })?.error)
        assertEquals(InvoiceError.NAME_EMPTY, err(listOf(InvoiceLine(" ", 1, 1)))?.error)
        assertEquals(InvoiceError.NAME_TOO_LONG, err(listOf(InvoiceLine("x".repeat(81), 1, 1)))?.error)
        assertEquals(InvoiceError.QUANTITY_INVALID, err(listOf(InvoiceLine("A", 0, 1)))?.error)
        assertEquals(InvoiceError.QUANTITY_INVALID, err(listOf(InvoiceLine("A", 100_000, 1)))?.error)
        assertEquals(InvoiceError.PRICE_INVALID, err(listOf(InvoiceLine("A", 1, -1)))?.error)
        assertEquals(InvoiceError.PRICE_INVALID, err(listOf(InvoiceLine("A", 1, 1_000_000_000_000)))?.error)
        assertEquals(InvoiceError.LINE_TOO_LARGE, err(listOf(InvoiceLine("A", 99_999, 999_999_999_999)))?.error)
        assertEquals(InvoiceError.DISCOUNT_INVALID, err(listOf(InvoiceLine("A", 1, 100)), discount = 101)?.error)
        assertEquals(InvoiceError.DISCOUNT_INVALID, err(listOf(InvoiceLine("A", 1, 100)), discount = -1)?.error)
        assertNull(err(listOf(InvoiceLine("A", 1, 100)), discount = 100))
    }

    @Test
    fun totalOverTheLimitIsRejectedWithoutOverflow() {
        // One line is allowed (600 x 999,999,999,999 is about 6e14), but two of them pass the 15-digit total limit.
        val big = InvoiceLine("A", 600, 999_999_999_999L)
        val result = InvoiceMath.validate(listOf(big, big, big), 0)
        assertEquals(InvoiceError.TOTAL_TOO_LARGE, result?.error)
        assertEquals(1, result?.lineIndex)
    }

    // ---- draft parser ----

    @Test
    fun parsesTypedRowsWithAnyDigits() {
        val result = ok(
            InvoiceDraftParser.parse(
                listOf(
                    draft(1, " Cable  USB ", "\u06F2", "1,500"),
                    draft(2, "Case", "1", "\u0662\u0665\u0660\u066C\u0660\u0660\u0660"),
                ),
                discountText = "50.000",
            ),
        )
        assertEquals(listOf(InvoiceLine("Cable USB", 2, 1_500), InvoiceLine("Case", 1, 250_000)), result.lines)
        assertEquals(50_000L, result.discount)
    }

    @Test
    fun blankRowsAreIgnoredAndBlankDiscountIsZero() {
        val result = ok(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "10"), draft(2, "", "1", ""), draft(3, "  ", "5", " ")), ""))
        assertEquals(1, result.lines.size)
        assertEquals(0L, result.discount)
    }

    @Test
    fun priceMayBeZero() {
        val result = ok(InvoiceDraftParser.parse(listOf(draft(1, "Gift", "1", "0")), ""))
        assertEquals(0L, result.lines.single().unitPrice)
    }

    @Test
    fun errorsPointToTheTypedRow() {
        val drafts = listOf(draft(1, "A", "1", "10"), draft(2, "", "1", "15"), draft(3, "C", "x", "5"))
        val first = failed(InvoiceDraftParser.parse(drafts, ""))
        assertEquals(InvoiceError.NAME_EMPTY, first.error)
        assertEquals(1, first.lineIndex)

        val second = failed(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "10"), draft(2, "", "", ""), draft(3, "C", "x", "5")), ""))
        assertEquals(InvoiceError.QUANTITY_INVALID, second.error)
        assertEquals(2, second.lineIndex)
    }

    @Test
    fun badPriceAndDiscountAndEmptyInvoice() {
        assertEquals(InvoiceError.PRICE_INVALID, failed(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "abc")), "")).error)
        assertEquals(InvoiceError.PRICE_INVALID, failed(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "1000000000000")), "")).error)
        assertEquals(InvoiceError.DISCOUNT_INVALID, failed(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "10")), "x")).error)
        assertEquals(InvoiceError.DISCOUNT_INVALID, failed(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "10")), "11")).error)
        assertEquals(InvoiceError.ITEMS_EMPTY, failed(InvoiceDraftParser.parse(listOf(draft(1, "", "1", "")), "")).error)
    }

    @Test
    fun discountErrorHasNoRow() {
        val error = failed(InvoiceDraftParser.parse(listOf(draft(1, "A", "1", "10")), "99"))
        assertNull(error.lineIndex)
        assertTrue(error.error == InvoiceError.DISCOUNT_INVALID)
    }
}
