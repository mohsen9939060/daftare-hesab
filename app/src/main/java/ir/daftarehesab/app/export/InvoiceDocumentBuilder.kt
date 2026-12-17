package ir.daftarehesab.app.export

import android.content.Context
import android.graphics.Bitmap
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.data.InvoiceWithItems
import ir.daftarehesab.app.domain.InvoiceMath
import ir.daftarehesab.app.ui.format.DateText

/** Turns a saved invoice into the translated, formatted [InvoiceDocument] that gets drawn. */
object InvoiceDocumentBuilder {

    /**
     * @param context must use the language of [language] (an activity context does)
     * @param showBadge the small "made with Daftar-e Hesab" line; the free version shows it, the pro version will not
     */
    fun build(
        context: Context,
        data: InvoiceWithItems,
        customerName: String,
        businessName: String,
        businessPhone: String,
        logo: Bitmap?,
        language: AppLanguage,
        showBadge: Boolean = true,
    ): InvoiceDocument {
        val res = context.resources
        val digits = language.digitStyle
        fun money(amount: Long) = MoneyFormatter.format(amount, digits)
        fun withUnit(amount: Long) = res.getString(R.string.money_with_unit, money(amount))
        fun number(value: Long) = DigitMapper.localize(value.toString(), digits)

        val lines = data.lines
        val subtotal = InvoiceMath.subtotal(lines)
        val discount = data.invoice.discount
        val total = InvoiceMath.total(subtotal, discount)

        val summary = buildList {
            add(SummaryLine(res.getString(R.string.invoice_subtotal, withUnit(subtotal))))
            if (discount > 0) add(SummaryLine(res.getString(R.string.invoice_discount_line, withUnit(discount))))
            add(SummaryLine(res.getString(R.string.invoice_total, withUnit(total)), emphasized = true))
        }

        val date = runCatching { JalaliDate.fromEpochDay(data.invoice.dateEpochDay) }.getOrNull()
        return InvoiceDocument(
            isRtl = language.isRtl,
            businessName = businessName.trim(),
            businessPhone = businessPhone.trim().takeIf { it.isNotEmpty() }
                ?.let { res.getString(R.string.invoice_doc_phone, DigitMapper.localize(it, digits)) },
            logo = logo,
            title = res.getString(R.string.invoice_doc_title),
            numberLine = res.getString(R.string.invoice_doc_number, number(data.invoice.number.toLong())),
            dateLine = date?.let { res.getString(R.string.invoice_doc_date, DateText.long(res, it, digits)) }.orEmpty(),
            customerLine = res.getString(R.string.invoice_customer, customerName),
            headers = listOf(
                res.getString(R.string.col_row),
                res.getString(R.string.col_item),
                res.getString(R.string.col_qty),
                res.getString(R.string.col_price),
                res.getString(R.string.col_total),
            ),
            rows = lines.mapIndexed { index, line ->
                listOf(number(index + 1L), line.name, number(line.quantity), money(line.unitPrice), money(line.total))
            },
            summary = summary,
            note = data.invoice.note?.takeIf { it.isNotBlank() }?.let { res.getString(R.string.invoice_doc_note, it) },
            badge = if (showBadge) res.getString(R.string.invoice_badge) else null,
        )
    }
}
