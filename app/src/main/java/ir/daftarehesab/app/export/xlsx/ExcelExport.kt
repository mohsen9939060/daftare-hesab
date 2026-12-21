package ir.daftarehesab.app.export.xlsx

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.data.backup.BackupData

/** Every visible word of the spreadsheet, in the language of the app (supplied by the caller). */
data class ExcelLabels(
    val sheetCustomers: String, val sheetTransactions: String, val sheetInvoices: String,
    val colName: String, val colPhone: String, val colBalance: String, val colLastDate: String,
    val colPromiseDate: String, val colNote: String,
    val colDate: String, val colCustomer: String, val colType: String, val colAmount: String, val colMethod: String,
    val colNumber: String, val colTotal: String, val colDiscount: String, val colDebt: String,
    val typePurchase: String, val typePayment: String,
    val methodCash: String, val methodCard: String, val methodCheque: String,
    val yes: String, val no: String,
)

/** Builds the three sheets from a backup snapshot: customers (with balance), transactions, invoices. */
object ExcelExport {

    /** yyyy/mm/dd (Jalali, Latin digits so any spreadsheet program sorts and reads it). */
    fun dateText(epochDay: Long): String = try {
        val d = JalaliDate.fromEpochDay(epochDay)
        "%04d/%02d/%02d".format(d.year, d.month, d.day)
    } catch (e: IllegalArgumentException) {
        epochDay.toString()
    }

    fun sheets(data: BackupData, l: ExcelLabels): List<Sheet> {
        val nameOf = data.customers.associate { it.id to it.name }
        val byCustomer = data.transactions.groupBy { it.customerId }

        val customerRows = data.customers.sortedBy { it.name.lowercase() }.map { c ->
            val tx = byCustomer[c.id].orEmpty()
            val balance = tx.sumOf { if (it.type == "PURCHASE") it.amount else -it.amount }
            listOf<Cell?>(
                Cell.Text(c.name),
                c.phone?.let { Cell.Text(it) },
                Cell.Num(balance),
                tx.maxOfOrNull { it.dateEpochDay }?.let { Cell.Text(dateText(it)) },
                c.promiseDateEpochDay?.let { Cell.Text(dateText(it)) },
                c.note?.let { Cell.Text(it) },
            )
        }

        val transactionRows = data.transactions.sortedWith(compareBy({ it.dateEpochDay }, { it.id })).map { t ->
            listOf<Cell?>(
                Cell.Text(dateText(t.dateEpochDay)),
                Cell.Text(nameOf[t.customerId].orEmpty()),
                Cell.Text(if (t.type == "PURCHASE") l.typePurchase else l.typePayment),
                Cell.Num(t.amount),
                when (t.paymentMethod) {
                    "CASH" -> Cell.Text(l.methodCash)
                    "CARD" -> Cell.Text(l.methodCard)
                    "CHEQUE" -> Cell.Text(l.methodCheque)
                    else -> null
                },
                t.note?.let { Cell.Text(it) },
            )
        }

        val subtotals = data.invoiceItems.groupBy { it.invoiceId }.mapValues { (_, items) -> items.sumOf { it.quantity * it.unitPrice } }
        val invoiceRows = data.invoices.sortedBy { it.number }.map { inv ->
            listOf<Cell?>(
                Cell.Num(inv.number.toLong()),
                Cell.Text(dateText(inv.dateEpochDay)),
                Cell.Text(nameOf[inv.customerId].orEmpty()),
                Cell.Num((subtotals[inv.id] ?: 0L) - inv.discount),
                Cell.Num(inv.discount),
                Cell.Text(if (inv.transactionId != null) l.yes else l.no),
                inv.note?.let { Cell.Text(it) },
            )
        }

        return listOf(
            Sheet(l.sheetCustomers, listOf(l.colName, l.colPhone, l.colBalance, l.colLastDate, l.colPromiseDate, l.colNote),
                customerRows, listOf(26, 18, 18, 14, 14, 40)),
            Sheet(l.sheetTransactions, listOf(l.colDate, l.colCustomer, l.colType, l.colAmount, l.colMethod, l.colNote),
                transactionRows, listOf(14, 26, 14, 18, 12, 40)),
            Sheet(l.sheetInvoices, listOf(l.colNumber, l.colDate, l.colCustomer, l.colTotal, l.colDiscount, l.colDebt, l.colNote),
                invoiceRows, listOf(10, 14, 26, 18, 14, 14, 40)),
        )
    }
}
