package ir.daftarehesab.app.data.backup

import androidx.room.withTransaction
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.data.db.CustomerEntity
import ir.daftarehesab.app.data.db.InvoiceEntity
import ir.daftarehesab.app.data.db.InvoiceItemEntity
import ir.daftarehesab.app.data.db.SavedItemEntity
import ir.daftarehesab.app.data.db.TransactionEntity
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.TransactionType

/** Reads the whole database into a [BackupData] snapshot, and replaces the whole database from one. */
class BackupRepository(private val db: AppDatabase) {

    private val dao get() = db.backupDao()

    /** One consistent snapshot (all tables read inside one transaction). */
    suspend fun snapshot(
        appVersion: String,
        settings: Map<String, String>,
        logoPngBase64: String?,
        nowMillis: Long = System.currentTimeMillis(),
    ): BackupData = db.withTransaction {
        BackupData(
            createdAtMillis = nowMillis,
            appVersion = appVersion,
            customers = dao.customers().map {
                BackupCustomer(it.id, it.name, it.phone, it.note, it.createdAt, it.promiseDateEpochDay)
            },
            transactions = dao.transactions().map {
                BackupTransaction(it.id, it.customerId, it.type.name, it.amount, it.dateEpochDay, it.paymentMethod?.name, it.note, it.createdAt)
            },
            invoices = dao.invoices().map {
                BackupInvoice(it.id, it.customerId, it.number, it.dateEpochDay, it.discount, it.note, it.transactionId, it.createdAt)
            },
            invoiceItems = dao.invoiceItems().map {
                BackupInvoiceItem(it.id, it.invoiceId, it.position, it.name, it.quantity, it.unitPrice)
            },
            savedItems = dao.savedItems().map { BackupSavedItem(it.id, it.name, it.unitPrice) },
            settings = settings,
            logoPngBase64 = logoPngBase64,
        )
    }

    /**
     * Deletes everything and inserts [data] in ONE transaction: if anything fails, the old data is
     * still there afterwards. [data] must come from [BackupCodec.decode], which has already checked it.
     */
    suspend fun replaceAll(data: BackupData) {
        db.withTransaction {
            dao.clearInvoiceItems()
            dao.clearInvoices()
            dao.clearTransactions()
            dao.clearCustomers()
            dao.clearSavedItems()
            dao.insertCustomers(data.customers.map {
                CustomerEntity(it.id, it.name, it.phone, it.note, it.createdAt, it.promiseDateEpochDay)
            })
            dao.insertTransactions(data.transactions.map {
                TransactionEntity(
                    it.id, it.customerId, TransactionType.valueOf(it.type), it.amount, it.dateEpochDay,
                    it.paymentMethod?.let { m -> PaymentMethod.valueOf(m) }, it.note, it.createdAt,
                )
            })
            dao.insertInvoices(data.invoices.map {
                InvoiceEntity(it.id, it.customerId, it.number, it.dateEpochDay, it.discount, it.note, it.transactionId, it.createdAt)
            })
            dao.insertInvoiceItems(data.invoiceItems.map {
                InvoiceItemEntity(it.id, it.invoiceId, it.position, it.name, it.quantity, it.unitPrice)
            })
            dao.insertSavedItems(data.savedItems.map { SavedItemEntity(it.id, it.name, it.unitPrice) })
        }
    }
}
