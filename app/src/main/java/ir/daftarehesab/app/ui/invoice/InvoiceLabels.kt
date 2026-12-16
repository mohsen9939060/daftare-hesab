package ir.daftarehesab.app.ui.invoice

import androidx.annotation.StringRes
import ir.daftarehesab.app.R
import ir.daftarehesab.app.domain.InvoiceError

/** The message shown for each kind of invoice problem. */
@StringRes
fun InvoiceError.messageRes(): Int = when (this) {
    InvoiceError.ITEMS_EMPTY -> R.string.invoice_error_items_empty
    InvoiceError.TOO_MANY_ITEMS -> R.string.invoice_error_too_many
    InvoiceError.NAME_EMPTY -> R.string.invoice_error_name_empty
    InvoiceError.NAME_TOO_LONG -> R.string.invoice_error_name_too_long
    InvoiceError.QUANTITY_INVALID -> R.string.invoice_error_quantity
    InvoiceError.PRICE_INVALID -> R.string.invoice_error_price
    InvoiceError.LINE_TOO_LARGE -> R.string.invoice_error_line_too_large
    InvoiceError.TOTAL_TOO_LARGE -> R.string.invoice_error_total_too_large
    InvoiceError.DISCOUNT_INVALID -> R.string.invoice_error_discount
    InvoiceError.TOTAL_NOT_POSITIVE_FOR_DEBT -> R.string.invoice_error_debt_total
}
