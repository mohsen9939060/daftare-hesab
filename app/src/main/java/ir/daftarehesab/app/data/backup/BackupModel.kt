package ir.daftarehesab.app.data.backup

/**
 * A full copy of everything the person typed in, as plain values (no Room, no Android), so it can be
 * written to a file, read back, checked and tested anywhere. Ids are kept so every link between
 * tables (transaction -> customer, invoice -> purchase...) survives a restore.
 * Types and payment methods are the enum NAMES (never rename them).
 */
data class BackupCustomer(
    val id: Long, val name: String, val phone: String?, val note: String?,
    val createdAt: Long, val promiseDateEpochDay: Long?,
)

data class BackupTransaction(
    val id: Long, val customerId: Long, val type: String, val amount: Long,
    val dateEpochDay: Long, val paymentMethod: String?, val note: String?, val createdAt: Long,
)

data class BackupInvoice(
    val id: Long, val customerId: Long, val number: Int, val dateEpochDay: Long,
    val discount: Long, val note: String?, val transactionId: Long?, val createdAt: Long,
)

data class BackupInvoiceItem(
    val id: Long, val invoiceId: Long, val position: Int, val name: String,
    val quantity: Long, val unitPrice: Long,
)

data class BackupSavedItem(val id: Long, val name: String, val unitPrice: Long)

data class BackupData(
    /** When the backup was made (milliseconds since 1970 UTC). */
    val createdAtMillis: Long,
    val appVersion: String,
    val customers: List<BackupCustomer>,
    val transactions: List<BackupTransaction>,
    val invoices: List<BackupInvoice>,
    val invoiceItems: List<BackupInvoiceItem>,
    val savedItems: List<BackupSavedItem>,
    /** Business name/phone, country code and reminder texts. The app lock is never included. */
    val settings: Map<String, String> = emptyMap(),
    /** The business logo (PNG) as Base64, or null. */
    val logoPngBase64: String? = null,
) {
    /** Short counts for the "this backup contains..." line. */
    val counts: Counts get() = Counts(customers.size, transactions.size, invoices.size)

    data class Counts(val customers: Int, val transactions: Int, val invoices: Int)
}

/** Why a backup file was refused. */
enum class BackupProblem { NOT_A_BACKUP, TOO_NEW, DAMAGED, TOO_BIG }

class BackupException(val problem: BackupProblem, detail: String) : Exception(detail)
