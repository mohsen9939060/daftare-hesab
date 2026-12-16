package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser

/** One line of an invoice: [quantity] pieces of [name] at [unitPrice] Toman each. */
data class InvoiceLine(val name: String, val quantity: Long, val unitPrice: Long) {
    val total: Long get() = quantity * unitPrice
}

/** Everything wrong an invoice can be. */
enum class InvoiceError {
    ITEMS_EMPTY,
    TOO_MANY_ITEMS,
    NAME_EMPTY,
    NAME_TOO_LONG,
    QUANTITY_INVALID,
    PRICE_INVALID,
    LINE_TOO_LARGE,
    TOTAL_TOO_LARGE,
    DISCOUNT_INVALID,
    TOTAL_NOT_POSITIVE_FOR_DEBT,
}

/** Thrown inside a failed [Result]; [lineIndex] is the row (0-based) the problem belongs to, if any. */
class InvoiceException(val error: InvoiceError, val lineIndex: Int? = null) : Exception(error.name)

/** The money rules of an invoice. Pure Kotlin so they can be unit-tested. */
object InvoiceMath {

    const val MAX_ITEMS = 100
    const val MAX_NAME_LENGTH = 80
    const val MAX_QUANTITY = 99_999L

    /** 12 digits; with MAX_QUANTITY the product stays far below Long.MAX_VALUE. */
    const val MAX_UNIT_PRICE = 999_999_999_999L

    /** Sum of all line totals. Call only on lines that passed [validate]. */
    fun subtotal(lines: List<InvoiceLine>): Long = lines.sumOf { it.total }

    /** The amount to pay: subtotal minus discount. */
    fun total(subtotal: Long, discount: Long): Long = subtotal - discount

    /**
     * Checks lines and discount. Returns null when everything is fine, otherwise the first problem
     * and the row it belongs to. All amounts are kept below [MoneyParser.MAX_AMOUNT] so sums cannot overflow.
     */
    fun validate(lines: List<InvoiceLine>, discount: Long): InvoiceException? {
        if (lines.isEmpty()) return InvoiceException(InvoiceError.ITEMS_EMPTY)
        if (lines.size > MAX_ITEMS) return InvoiceException(InvoiceError.TOO_MANY_ITEMS)
        var sum = 0L
        lines.forEachIndexed { index, line ->
            if (line.name.isBlank()) return InvoiceException(InvoiceError.NAME_EMPTY, index)
            if (line.name.length > MAX_NAME_LENGTH) return InvoiceException(InvoiceError.NAME_TOO_LONG, index)
            if (line.quantity !in 1..MAX_QUANTITY) return InvoiceException(InvoiceError.QUANTITY_INVALID, index)
            if (line.unitPrice !in 0..MAX_UNIT_PRICE) return InvoiceException(InvoiceError.PRICE_INVALID, index)
            if (line.total > MoneyParser.MAX_AMOUNT) return InvoiceException(InvoiceError.LINE_TOO_LARGE, index)
            sum += line.total
            if (sum > MoneyParser.MAX_AMOUNT) return InvoiceException(InvoiceError.TOTAL_TOO_LARGE, index)
        }
        if (discount < 0 || discount > sum) return InvoiceException(InvoiceError.DISCOUNT_INVALID)
        return null
    }
}

/** A row as the person typed it: text only, so half-written rows can be kept while editing. */
data class LineDraft(val key: Long, val name: String, val quantity: String, val unitPrice: String) {
    /** A row with no name and no price is treated as empty and ignored. */
    val isBlank: Boolean get() = name.isBlank() && unitPrice.isBlank()
}

/** Result of turning typed rows into real invoice lines. */
sealed interface DraftResult {
    data class Ok(val lines: List<InvoiceLine>, val discount: Long) : DraftResult
    data class Failed(val error: InvoiceException) : DraftResult
}

object InvoiceDraftParser {

    /** Parses and validates the typed rows and the typed discount (blank = 0). */
    fun parse(drafts: List<LineDraft>, discountText: String): DraftResult {
        val lines = mutableListOf<InvoiceLine>()
        val rowOfLine = mutableListOf<Int>()
        drafts.forEachIndexed { index, draft ->
            if (draft.isBlank) return@forEachIndexed
            val quantity = (MoneyParser.parse(draft.quantity) as? MoneyParseResult.Valid)?.amount
            val price = (MoneyParser.parseAllowZero(draft.unitPrice) as? MoneyParseResult.Valid)?.amount
            val name = LedgerValidator.normalizeName(draft.name)
            // Name problems are reported before number problems, to match the order of the fields.
            if (name.isEmpty()) return DraftResult.Failed(InvoiceException(InvoiceError.NAME_EMPTY, index))
            if (name.length > InvoiceMath.MAX_NAME_LENGTH) return DraftResult.Failed(InvoiceException(InvoiceError.NAME_TOO_LONG, index))
            if (quantity == null || quantity !in 1..InvoiceMath.MAX_QUANTITY) {
                return DraftResult.Failed(InvoiceException(InvoiceError.QUANTITY_INVALID, index))
            }
            if (price == null || price > InvoiceMath.MAX_UNIT_PRICE) {
                return DraftResult.Failed(InvoiceException(InvoiceError.PRICE_INVALID, index))
            }
            lines += InvoiceLine(name, quantity, price)
            rowOfLine += index
        }

        val discount = when (val d = if (discountText.isBlank()) MoneyParseResult.Valid(0L) else MoneyParser.parseAllowZero(discountText)) {
            is MoneyParseResult.Valid -> d.amount
            is MoneyParseResult.Invalid -> return DraftResult.Failed(InvoiceException(InvoiceError.DISCOUNT_INVALID))
        }

        InvoiceMath.validate(lines, discount)?.let { problem ->
            val row = problem.lineIndex?.let { rowOfLine.getOrNull(it) }
            return DraftResult.Failed(InvoiceException(problem.error, row))
        }
        return DraftResult.Ok(lines, discount)
    }
}
