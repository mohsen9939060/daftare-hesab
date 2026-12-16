package ir.daftarehesab.app.data

import androidx.room.withTransaction
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.data.db.InvoiceEntity
import ir.daftarehesab.app.data.db.InvoiceItemEntity
import ir.daftarehesab.app.data.db.InvoiceSummary
import ir.daftarehesab.app.data.db.SavedItemEntity
import ir.daftarehesab.app.data.db.TransactionEntity
import ir.daftarehesab.app.domain.InvoiceError
import ir.daftarehesab.app.domain.InvoiceException
import ir.daftarehesab.app.domain.InvoiceLine
import ir.daftarehesab.app.domain.InvoiceMath
import ir.daftarehesab.app.domain.LedgerValidator
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.domain.ValidationError
import ir.daftarehesab.app.domain.ValidationException
import kotlinx.coroutines.flow.Flow

/** What the person entered for an invoice. [registerAsDebt] = also record a purchase of the total in the account. */
data class InvoiceInput(
    val customerId: Long,
    val dateEpochDay: Long,
    val lines: List<InvoiceLine>,
    val discount: Long,
    val note: String?,
    val registerAsDebt: Boolean,
)

/** Another saved item already has this name. */
class DuplicateItemNameException(val name: String) : Exception("duplicate item name: $name")

data class InvoiceWithItems(val invoice: InvoiceEntity, val items: List<InvoiceItemEntity>) {
    val lines: List<InvoiceLine> get() = items.map { InvoiceLine(it.name, it.quantity, it.unitPrice) }
    val total: Long get() = InvoiceMath.total(InvoiceMath.subtotal(lines), invoice.discount)
}

/**
 * Creates, changes and deletes invoices (and the saved items list). Every change that touches several
 * tables (invoice + items + the debt it records) runs in one database transaction, so a failure
 * never leaves half an invoice behind. Invalid input yields `Result.failure` with an
 * [InvoiceException] or [ValidationException]; unexpected database errors are thrown.
 */
class InvoiceRepository(
    private val db: AppDatabase,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {

    /**
     * @param debtNote builds the text stored on the recorded purchase from the invoice number
     *   (for example "Invoice no. 7"); it is given by the screen so it is in the person's language
     */
    suspend fun createInvoice(input: InvoiceInput, debtNote: (Int) -> String): Result<Long> {
        problemWith(input)?.let { return Result.failure(it) }
        val lines = cleanLines(input.lines)
        val total = InvoiceMath.total(InvoiceMath.subtotal(lines), input.discount)
        if (input.registerAsDebt && total <= 0) {
            return Result.failure(InvoiceException(InvoiceError.TOTAL_NOT_POSITIVE_FOR_DEBT))
        }

        val id = db.withTransaction {
            val number = db.invoiceDao().nextNumber()
            val transactionId = if (input.registerAsDebt) {
                db.transactionDao().insert(debtOf(input.customerId, total, input.dateEpochDay, debtNote(number)))
            } else {
                null
            }
            val invoiceId = db.invoiceDao().insert(
                InvoiceEntity(
                    customerId = input.customerId,
                    number = number,
                    dateEpochDay = input.dateEpochDay,
                    discount = input.discount,
                    note = LedgerValidator.normalizeNote(input.note),
                    transactionId = transactionId,
                    createdAt = nowMillis(),
                ),
            )
            db.invoiceDao().insertItems(itemsOf(invoiceId, lines))
            invoiceId
        }
        return Result.success(id)
    }

    /** Replaces the content of an invoice. The recorded debt is kept in step: changed, created, or removed. */
    suspend fun updateInvoice(id: Long, input: InvoiceInput, debtNote: (Int) -> String): Result<Unit> {
        problemWith(input)?.let { return Result.failure(it) }
        val lines = cleanLines(input.lines)
        val total = InvoiceMath.total(InvoiceMath.subtotal(lines), input.discount)
        if (input.registerAsDebt && total <= 0) {
            return Result.failure(InvoiceException(InvoiceError.TOTAL_NOT_POSITIVE_FOR_DEBT))
        }
        val existing = db.invoiceDao().getById(id)
            ?: return Result.failure(NoSuchElementException("invoice $id not found"))

        db.withTransaction {
            val txDao = db.transactionDao()
            val linked = existing.transactionId?.let { txDao.getById(it) }
            var transactionId: Long? = null
            if (input.registerAsDebt) {
                if (linked != null) {
                    txDao.update(linked.copy(amount = total, dateEpochDay = input.dateEpochDay))
                    transactionId = linked.id
                } else {
                    transactionId = txDao.insert(debtOf(existing.customerId, total, input.dateEpochDay, debtNote(existing.number)))
                }
            } else if (linked != null) {
                txDao.delete(linked)
            }
            db.invoiceDao().update(
                existing.copy(
                    dateEpochDay = input.dateEpochDay,
                    discount = input.discount,
                    note = LedgerValidator.normalizeNote(input.note),
                    transactionId = transactionId,
                ),
            )
            db.invoiceDao().deleteItems(id)
            db.invoiceDao().insertItems(itemsOf(id, lines))
        }
        return Result.success(Unit)
    }

    /** Deletes the invoice, its items and the purchase it recorded in the customer's account (if any). */
    suspend fun deleteInvoice(id: Long) {
        db.withTransaction {
            val invoice = db.invoiceDao().getById(id) ?: return@withTransaction
            invoice.transactionId?.let { txId -> db.transactionDao().getById(txId)?.let { db.transactionDao().delete(it) } }
            db.invoiceDao().delete(invoice)
        }
    }

    suspend fun getInvoice(id: Long): InvoiceWithItems? {
        val invoice = db.invoiceDao().getById(id) ?: return null
        return InvoiceWithItems(invoice, db.invoiceDao().getItems(id))
    }

    fun observeInvoices(customerId: Long): Flow<List<InvoiceSummary>> = db.invoiceDao().observeSummaries(customerId)

    // ---- saved items ----

    fun observeSavedItems(): Flow<List<SavedItemEntity>> = db.savedItemDao().observeAll()

    /** Adds an item, or updates the price if an item with the same name already exists. */
    suspend fun saveItem(name: String, unitPrice: Long): Result<Long> {
        checkSavedItem(name, unitPrice)?.let { return Result.failure(it) }
        val clean = LedgerValidator.normalizeName(name)
        val existing = db.savedItemDao().findByName(clean)
        if (existing != null) {
            db.savedItemDao().update(existing.copy(unitPrice = unitPrice))
            return Result.success(existing.id)
        }
        return Result.success(db.savedItemDao().insert(SavedItemEntity(name = clean, unitPrice = unitPrice)))
    }

    /** Changes name and price of an item; fails with [DuplicateItemNameException] if another item already has that name. */
    suspend fun updateSavedItem(id: Long, name: String, unitPrice: Long): Result<Unit> {
        checkSavedItem(name, unitPrice)?.let { return Result.failure(it) }
        val existing = db.savedItemDao().getById(id) ?: return Result.failure(NoSuchElementException("item $id not found"))
        val clean = LedgerValidator.normalizeName(name)
        val sameName = db.savedItemDao().findByName(clean)
        if (sameName != null && sameName.id != id) return Result.failure(DuplicateItemNameException(clean))
        db.savedItemDao().update(existing.copy(name = clean, unitPrice = unitPrice))
        return Result.success(Unit)
    }

    suspend fun deleteSavedItem(id: Long) {
        db.savedItemDao().getById(id)?.let { db.savedItemDao().delete(it) }
    }

    // ---- helpers ----

    private fun problemWith(input: InvoiceInput): Exception? {
        InvoiceMath.validate(cleanLines(input.lines), input.discount)?.let { return it }
        if (!LedgerValidator.isSupportedDay(input.dateEpochDay)) return ValidationException(ValidationError.DATE_OUT_OF_RANGE)
        if (!LedgerValidator.isNoteAllowed(input.note)) return ValidationException(ValidationError.NOTE_TOO_LONG)
        return null
    }

    private fun checkSavedItem(name: String, unitPrice: Long): InvoiceException? {
        val clean = LedgerValidator.normalizeName(name)
        if (clean.isEmpty()) return InvoiceException(InvoiceError.NAME_EMPTY)
        if (clean.length > InvoiceMath.MAX_NAME_LENGTH) return InvoiceException(InvoiceError.NAME_TOO_LONG)
        if (unitPrice !in 0..InvoiceMath.MAX_UNIT_PRICE) return InvoiceException(InvoiceError.PRICE_INVALID)
        return null
    }

    private fun cleanLines(lines: List<InvoiceLine>): List<InvoiceLine> =
        lines.map { it.copy(name = LedgerValidator.normalizeName(it.name)) }

    private fun itemsOf(invoiceId: Long, lines: List<InvoiceLine>): List<InvoiceItemEntity> =
        lines.mapIndexed { index, line ->
            InvoiceItemEntity(
                invoiceId = invoiceId,
                position = index,
                name = line.name,
                quantity = line.quantity,
                unitPrice = line.unitPrice,
            )
        }

    private fun debtOf(customerId: Long, total: Long, dateEpochDay: Long, note: String) = TransactionEntity(
        customerId = customerId,
        type = TransactionType.PURCHASE,
        amount = total,
        dateEpochDay = dateEpochDay,
        paymentMethod = null,
        note = note,
        createdAt = nowMillis(),
    )
}
