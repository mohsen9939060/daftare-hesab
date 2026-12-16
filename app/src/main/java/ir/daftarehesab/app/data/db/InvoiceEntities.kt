package ir.daftarehesab.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An invoice of one customer. The money is not stored: the total is always computed from the items
 * and [discount]. [transactionId] points to the "purchase" that was recorded in the customer's account
 * for this invoice (null = the invoice was made without recording a debt).
 * Deleting the customer deletes the invoice; deleting the linked purchase only clears the link.
 */
@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["transactionId"]),
        Index(value = ["number"], unique = true),
    ],
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    /** Running invoice number shown to the customer (1, 2, 3 ...). */
    val number: Int,
    val dateEpochDay: Long,
    /** Discount in Toman, 0 if none. */
    val discount: Long,
    val note: String? = null,
    val transactionId: Long? = null,
    val createdAt: Long,
)

/** One line of an invoice. [position] keeps the order the person typed them in. */
@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["invoiceId"])],
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val position: Int,
    val name: String,
    val quantity: Long,
    val unitPrice: Long,
)

/** A frequently used item with its usual price, for quick picking while writing an invoice. */
@Entity(tableName = "saved_items", indices = [Index(value = ["name"], unique = true)])
data class SavedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unitPrice: Long,
)

/** One row of the invoice list of a customer (total already computed by the database). */
data class InvoiceSummary(
    val id: Long,
    val number: Int,
    val dateEpochDay: Long,
    val total: Long,
    val registeredAsDebt: Boolean,
)
