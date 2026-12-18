package ir.daftarehesab.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.TransactionType

/** A person who buys on credit. Money is never stored here; the balance is derived from transactions. */
@Entity(tableName = "customers", indices = [Index(value = ["name"])])
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String? = null,
    val note: String? = null,
    /** Creation time, milliseconds since 1970-01-01 UTC. */
    val createdAt: Long,
    /** Day (Gregorian epoch day) the customer promised to pay, or null. Added in database version 2. */
    val promiseDateEpochDay: Long? = null,
)

/**
 * One ledger entry of a customer. [amount] is always positive whole Toman; [type] decides whether
 * it increases (purchase) or decreases (payment) the debt. Deleting a customer deletes its entries.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["dateEpochDay"])],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val type: TransactionType,
    val amount: Long,
    /** The day of the entry as Gregorian epoch day (days since 1970-01-01); shown as a Jalali date. */
    val dateEpochDay: Long,
    /** Only for payments. */
    val paymentMethod: PaymentMethod? = null,
    val note: String? = null,
    val createdAt: Long,
)

/** A customer together with the balance computed by the database (positive = customer owes). */
data class CustomerWithBalance(
    val id: Long,
    val name: String,
    val phone: String?,
    val note: String?,
    val createdAt: Long,
    val balance: Long,
    /** Epoch day of the newest transaction, or null if the customer has none. */
    val lastTransactionDay: Long?,
    /** Epoch day of the promised payment date, or null. */
    val promiseDateEpochDay: Long?,
)

/** Money recorded between two days: purchases (sales) and payments (receipts) with how many of each. */
data class PeriodTotals(
    val purchases: Long,
    val payments: Long,
    val purchaseCount: Int,
    val paymentCount: Int,
)

/** Payments of one method (cash, card, cheque) in a period. */
data class MethodTotal(val method: PaymentMethod?, val total: Long)

/** Sum of the purchases of one day (days without purchases are simply missing). */
data class DaySum(val day: Long, val total: Long)
