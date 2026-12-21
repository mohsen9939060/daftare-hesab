package ir.daftarehesab.app.ui.diagnostics

import android.content.Context
import androidx.annotation.StringRes
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.security.PinHasher
import ir.daftarehesab.app.data.backup.BackupCodec
import ir.daftarehesab.app.data.backup.BackupCustomer
import ir.daftarehesab.app.data.backup.BackupData
import ir.daftarehesab.app.data.backup.BackupTransaction
import ir.daftarehesab.app.export.xlsx.Cell
import ir.daftarehesab.app.export.xlsx.Sheet
import ir.daftarehesab.app.export.xlsx.XlsxWriter
import ir.daftarehesab.app.core.security.PinLockout
import ir.daftarehesab.app.data.db.DaySum
import ir.daftarehesab.app.data.db.PeriodTotals
import kotlinx.coroutines.flow.first
import ir.daftarehesab.app.data.InvoiceInput
import ir.daftarehesab.app.data.InvoiceWithItems
import ir.daftarehesab.app.data.db.InvoiceEntity
import ir.daftarehesab.app.data.db.InvoiceItemEntity
import ir.daftarehesab.app.export.InvoiceDocumentBuilder
import ir.daftarehesab.app.export.InvoiceRenderer
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.domain.BalanceStatus
import ir.daftarehesab.app.domain.InvoiceError
import ir.daftarehesab.app.domain.InvoiceException
import ir.daftarehesab.app.domain.InvoiceLine
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.domain.ValidationError
import ir.daftarehesab.app.domain.ValidationException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Outcome of one self-test step. [detail] holds a technical message when the step failed. */
data class CheckResult(@StringRes val nameRes: Int, val passed: Boolean, val detail: String? = null)

/**
 * Exercises the database (and the PIN hashing) on the real phone: inserts, balance maths, cascade delete, Unicode text and
 * validation. Everything runs in a throw-away in-memory database, so the user's real data is never
 * touched; the only access to the real database is a read-only count.
 */
object DatabaseSelfTest {

    private val DAY = JalaliDate(1405, 9, 22).toEpochDay()

    suspend fun run(context: Context): List<CheckResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<CheckResult>()
        val db = AppDatabase.inMemory(context)
        try {
            val repo = LedgerRepository(db)

            results += step(R.string.check_customer_roundtrip) {
                val id = repo.addCustomer("  علی   رضایی ", "0912 345 6789", "note").getOrThrow()
                val saved = db.customerDao().getById(id)
                check(saved != null) { "customer not found" }
                check(saved.name == "علی رضایی") { "name was '${saved.name}'" }
                check(saved.phone == "09123456789") { "phone was '${saved.phone}'" }
            }

            results += step(R.string.check_balance) {
                val id = repo.addCustomer("Customer A").getOrThrow()
                repo.addTransaction(id, TransactionType.PURCHASE, 1_000_000, DAY).getOrThrow()
                repo.addTransaction(id, TransactionType.PURCHASE, 250_000, DAY + 1).getOrThrow()
                repo.addTransaction(id, TransactionType.PAYMENT, 300_000, DAY + 2, PaymentMethod.CASH).getOrThrow()
                val row = repo.customerWithBalance(id)
                check(row != null) { "balance row missing" }
                check(row.balance == 950_000L) { "balance was ${row.balance}" }
                check(BalanceStatus.of(row.balance) == BalanceStatus.DEBTOR) { "status is not DEBTOR" }
                check(row.lastTransactionDay == DAY + 2) { "last day was ${row.lastTransactionDay}" }
            }

            results += step(R.string.check_credit) {
                val id = repo.addCustomer("Customer B").getOrThrow()
                repo.addTransaction(id, TransactionType.PURCHASE, 200_000, DAY).getOrThrow()
                repo.addTransaction(id, TransactionType.PAYMENT, 250_000, DAY, PaymentMethod.CARD).getOrThrow()
                val row = repo.customerWithBalance(id)
                check(row != null) { "balance row missing" }
                check(row.balance == -50_000L) { "balance was ${row.balance}" }
                check(BalanceStatus.of(row.balance) == BalanceStatus.CREDITOR) { "status is not CREDITOR" }
            }

            results += step(R.string.check_update) {
                val id = repo.addCustomer("Old Name", "09120000000").getOrThrow()
                repo.updateCustomer(id, " New   Name ", "0935 111 2233", "hello").getOrThrow()
                val saved = db.customerDao().getById(id)
                check(saved != null) { "customer not found after update" }
                check(saved.name == "New Name") { "name was '${saved.name}'" }
                check(saved.phone == "09351112233") { "phone was '${saved.phone}'" }
                check(saved.note == "hello") { "note was '${saved.note}'" }
                val blank = repo.updateCustomer(id, "  ", null, null)
                check((blank.exceptionOrNull() as? ValidationException)?.error == ValidationError.NAME_EMPTY) {
                    "empty name was not rejected on update"
                }
                check(repo.updateCustomer(999_999, "X", null, null).isFailure) { "unknown id was not rejected" }
            }

            results += step(R.string.check_tx_edit_delete) {
                val id = repo.addCustomer("Customer E").getOrThrow()
                val tx = repo.addTransaction(id, TransactionType.PURCHASE, 100_000, DAY).getOrThrow()
                repo.updateTransaction(tx, TransactionType.PAYMENT, 40_000, DAY + 3, PaymentMethod.CHEQUE, " note ").getOrThrow()
                val saved = repo.getTransaction(tx)
                check(saved != null) { "transaction not found after update" }
                check(saved.type == TransactionType.PAYMENT && saved.amount == 40_000L) { "type/amount not updated" }
                check(saved.paymentMethod == PaymentMethod.CHEQUE && saved.dateEpochDay == DAY + 3) { "method/date not updated" }
                check(saved.note == "note") { "note was '${saved.note}'" }
                check(repo.customerWithBalance(id)?.balance == -40_000L) { "balance after edit was wrong" }
                repo.deleteTransaction(tx)
                check(repo.getTransaction(tx) == null) { "transaction was not deleted" }
                check(repo.customerWithBalance(id)?.balance == 0L) { "balance after delete was not zero" }
            }

            results += step(R.string.check_promise) {
                val id = repo.addCustomer("Customer F").getOrThrow()
                repo.addTransaction(id, TransactionType.PURCHASE, 70_000, DAY).getOrThrow()
                val today = LocalDate.now().toEpochDay()
                repo.setPromise(id, today + 2, today).getOrThrow()
                check(repo.customerWithBalance(id)?.promiseDateEpochDay == today + 2) { "promise day was not saved" }
                check(db.customerDao().getDuePromises(today + 5).any { it.id == id }) { "due promise was not found" }
                check(db.customerDao().getDuePromises(today).none { it.id == id }) { "future promise was reported as due" }
                val past = repo.setPromise(id, today - 1, today)
                check((past.exceptionOrNull() as? ValidationException)?.error == ValidationError.PROMISE_IN_PAST) {
                    "a promise in the past was not rejected"
                }
                repo.setPromise(id, null, today).getOrThrow()
                check(repo.customerWithBalance(id)?.promiseDateEpochDay == null) { "promise day was not cleared" }
                // Editing the customer must keep a promise that was set.
                repo.setPromise(id, today + 1, today).getOrThrow()
                repo.updateCustomer(id, "Customer F2", null, null).getOrThrow()
                check(repo.customerWithBalance(id)?.promiseDateEpochDay == today + 1) { "edit removed the promise day" }
            }

            results += step(R.string.check_invoice) {
                val invoices = InvoiceRepository(db)
                val id = repo.addCustomer("Customer G").getOrThrow()
                val lines = listOf(InvoiceLine("Cable", 2, 150_000), InvoiceLine("Case", 1, 400_000))
                val invoiceId = invoices.createInvoice(InvoiceInput(id, DAY, lines, 50_000, "n", true)) { "Invoice $it" }.getOrThrow()
                val saved = invoices.getInvoice(invoiceId)
                check(saved != null && saved.items.size == 2) { "invoice items were not saved" }
                check(saved.total == 650_000L) { "invoice total was ${saved.total}" }
                check(saved.invoice.number == 1) { "first invoice number was ${saved.invoice.number}" }
                check(repo.customerWithBalance(id)?.balance == 650_000L) { "debt was not recorded" }
                // edit: smaller discount and one item removed -> the recorded debt follows
                invoices.updateInvoice(invoiceId, InvoiceInput(id, DAY + 1, lines.take(1), 0, null, true)) { "Invoice $it" }.getOrThrow()
                check(repo.customerWithBalance(id)?.balance == 300_000L) { "debt did not follow the edit" }
                check(invoices.getInvoice(invoiceId)?.items?.size == 1) { "items were not replaced" }
                // second invoice gets the next number; without debt the balance stays
                val second = invoices.createInvoice(InvoiceInput(id, DAY, lines, 0, null, false)) { "Invoice $it" }.getOrThrow()
                check(invoices.getInvoice(second)?.invoice?.number == 2) { "second invoice number was wrong" }
                check(repo.customerWithBalance(id)?.balance == 300_000L) { "an invoice without debt changed the balance" }
                // invalid input is rejected
                val empty = invoices.createInvoice(InvoiceInput(id, DAY, emptyList(), 0, null, false)) { "x" }
                check((empty.exceptionOrNull() as? InvoiceException)?.error == InvoiceError.ITEMS_EMPTY) { "empty invoice was not rejected" }
                // deleting removes the invoice and its recorded debt
                invoices.deleteInvoice(invoiceId)
                check(invoices.getInvoice(invoiceId) == null) { "invoice was not deleted" }
                check(repo.customerWithBalance(id)?.balance == 0L) { "debt of the deleted invoice remained" }
            }

            results += step(R.string.check_saved_items) {
                val invoices = InvoiceRepository(db)
                val first = invoices.saveItem("  USB   cable ", 150_000).getOrThrow()
                val again = invoices.saveItem("USB cable", 175_000).getOrThrow()
                check(first == again) { "same name created a second saved item" }
                check(db.savedItemDao().getById(first)?.unitPrice == 175_000L) { "price was not updated" }
                val other = invoices.saveItem("Phone case", 0).getOrThrow()
                check(invoices.updateSavedItem(other, "USB cable", 10).isFailure) { "duplicate name was accepted" }
                invoices.deleteSavedItem(other)
                check(db.savedItemDao().getById(other) == null) { "saved item was not deleted" }
            }

            results += step(R.string.check_reports) {
                val id = repo.addCustomer("Customer H").getOrThrow()
                val d = JalaliDate(1405, 9, 10).toEpochDay()
                repo.addTransaction(id, TransactionType.PURCHASE, 1_000, d).getOrThrow()
                repo.addTransaction(id, TransactionType.PURCHASE, 500, d + 1).getOrThrow()
                repo.addTransaction(id, TransactionType.PAYMENT, 300, d + 1, PaymentMethod.CASH).getOrThrow()
                repo.addTransaction(id, TransactionType.PAYMENT, 200, d + 2, PaymentMethod.CARD).getOrThrow()
                val dao = db.transactionDao()
                val two = dao.observePeriodTotals(d, d + 1).first()
                check(two == PeriodTotals(1_500, 300, 2, 1)) { "two-day totals were $two" }
                val all = dao.observePeriodTotals(d, d + 5).first()
                check(all == PeriodTotals(1_500, 500, 2, 2)) { "six-day totals were $all" }
                val empty = dao.observePeriodTotals(d + 100, d + 101).first()
                check(empty == PeriodTotals(0, 0, 0, 0)) { "empty period was $empty" }
                val methods = dao.observePaymentsByMethod(d, d + 5).first().associate { it.method to it.total }
                check(methods == mapOf(PaymentMethod.CASH to 300L, PaymentMethod.CARD to 200L)) { "methods were $methods" }
                val days = dao.observePurchaseDaySums(d, d + 5).first().sortedBy { it.day }
                check(days == listOf(DaySum(d, 1_000), DaySum(d + 1, 500))) { "day sums were $days" }
            }

            results += step(R.string.check_cascade) {
                val id = repo.addCustomer("Customer C").getOrThrow()
                repo.addTransaction(id, TransactionType.PURCHASE, 10_000, DAY).getOrThrow()
                check(db.transactionDao().countForCustomer(id) == 1) { "transaction not stored" }
                repo.deleteCustomer(id)
                check(db.transactionDao().countForCustomer(id) == 0) { "transactions were not deleted with the customer" }
            }

            results += step(R.string.check_unicode) {
                val names = listOf("ڕێباز ئەحمەدی", "علی‌رضا کریمی", "Ali Rezaei")
                for (name in names) {
                    val id = repo.addCustomer(name).getOrThrow()
                    val saved = db.customerDao().getById(id)
                    check(saved?.name == name) { "'$name' came back as '${saved?.name}'" }
                }
            }

            results += step(R.string.check_validation) {
                val id = repo.addCustomer("Customer D").getOrThrow()
                val zero = repo.addTransaction(id, TransactionType.PURCHASE, 0, DAY)
                check((zero.exceptionOrNull() as? ValidationException)?.error == ValidationError.AMOUNT_NOT_POSITIVE) {
                    "zero amount was not rejected"
                }
                val badMethod = repo.addTransaction(id, TransactionType.PURCHASE, 5_000, DAY, PaymentMethod.CASH)
                check((badMethod.exceptionOrNull() as? ValidationException)?.error == ValidationError.PAYMENT_METHOD_NOT_ALLOWED) {
                    "payment method on a purchase was not rejected"
                }
                val noName = repo.addCustomer("   ")
                check((noName.exceptionOrNull() as? ValidationException)?.error == ValidationError.NAME_EMPTY) {
                    "empty name was not rejected"
                }
            }
        } finally {
            db.close()
        }

        results += step(R.string.check_export) {
            val sample = InvoiceWithItems(
                InvoiceEntity(id = 1, customerId = 1, number = 7, dateEpochDay = DAY, discount = 20_000, note = "n", transactionId = null, createdAt = 0),
                (1..30).map { InvoiceItemEntity(id = it.toLong(), invoiceId = 1, position = it, name = "Item $it", quantity = it.toLong(), unitPrice = 10_000L * it) },
            )
            val language = AppLanguage.fromLocale(context.resources.configuration.locales[0])
            val document = InvoiceDocumentBuilder.build(context, sample, "Customer", "Shop", "09120000000", null, language)
            val renderer = InvoiceRenderer(context, document)
            val bitmap = renderer.renderPng(1f)
            check(bitmap.width == 420 && bitmap.height > 300) { "image size was ${bitmap.width}x${bitmap.height}" }
            val png = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
            bitmap.recycle()
            check(png.size > 1000 && png[0] == 0x89.toByte() && png[1] == 'P'.code.toByte()) { "PNG data is not valid" }
            val pdf = ByteArrayOutputStream().also { renderer.renderPdf(it) }.toByteArray()
            check(pdf.size > 1000 && String(pdf, 0, 5, Charsets.ISO_8859_1) == "%PDF-") { "PDF data is not valid" }
        }

        // The PIN hash uses PBKDF2, which must exist on this phone's Android version.
        results += step(R.string.check_lock) {
            val stored = PinHasher.hash("2580")
            check(PinHasher.verify("2580", stored)) { "right PIN was rejected" }
            check(!PinHasher.verify("2581", stored)) { "wrong PIN was accepted" }
            check(PinLockout.waitMillis(PinLockout.FREE_ATTEMPTS + 1) > 0L) { "no waiting after wrong PINs" }
        }

        // Backup text must read back identically, and the Excel writer must produce a ZIP.
        results += step(R.string.check_backup) {
            val sample = BackupData(
                createdAtMillis = 1L, appVersion = "check",
                customers = listOf(BackupCustomer(1, "A \"B\"", null, null, 1L, null)),
                transactions = listOf(BackupTransaction(1, 1, "PURCHASE", 1000, 20000, null, null, 1L)),
                invoices = emptyList(), invoiceItems = emptyList(), savedItems = emptyList(),
            )
            check(BackupCodec.decode(BackupCodec.encode(sample)) == sample) { "backup did not read back identically" }
            val bytes = java.io.ByteArrayOutputStream().also {
                XlsxWriter.write(listOf(Sheet("S", listOf("h"), listOf(listOf(Cell.Num(5))))), false, it)
            }.toByteArray()
            check(bytes.size > 100 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) { "no ZIP produced" }
        }

        results += step(R.string.check_real_db) {
            val count = AppDatabase.get(context).customerDao().count()
            check(count >= 0) { "bad count $count" }
        }
        results
    }

    private suspend fun step(@StringRes nameRes: Int, block: suspend () -> Unit): CheckResult =
        try {
            block()
            CheckResult(nameRes, passed = true)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            CheckResult(nameRes, passed = false, detail = e.message ?: e.javaClass.simpleName)
        }
}
