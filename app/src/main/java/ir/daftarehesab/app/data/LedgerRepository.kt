package ir.daftarehesab.app.data

import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.data.db.CustomerEntity
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.data.db.DaySum
import ir.daftarehesab.app.data.db.MethodTotal
import ir.daftarehesab.app.data.db.PeriodTotals
import ir.daftarehesab.app.data.db.TransactionEntity
import ir.daftarehesab.app.domain.LedgerValidator
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.domain.ValidationException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/**
 * The only entry point screens use to change ledger data. It validates input first, so an invalid
 * value never reaches the database. Invalid input yields `Result.failure(ValidationException)`;
 * unexpected database errors are thrown to the caller.
 */
class LedgerRepository(
    private val db: AppDatabase,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {

    suspend fun addCustomer(name: String, phone: String? = null, note: String? = null): Result<Long> {
        LedgerValidator.validateCustomer(name, phone, note)?.let {
            return Result.failure(ValidationException(it))
        }
        val entity = CustomerEntity(
            name = LedgerValidator.normalizeName(name),
            phone = LedgerValidator.normalizePhone(phone),
            note = LedgerValidator.normalizeNote(note),
            createdAt = nowMillis(),
        )
        return Result.success(db.customerDao().insert(entity))
    }

    suspend fun getCustomer(id: Long): CustomerEntity? = db.customerDao().getById(id)

    /** How many customers exist (the free version stops adding new ones at its limit). */
    suspend fun customerCount(): Int = db.customerDao().count()

    /** Changes name, phone and note of a customer; the creation time is kept. */
    suspend fun updateCustomer(id: Long, name: String, phone: String?, note: String?): Result<Unit> {
        LedgerValidator.validateCustomer(name, phone, note)?.let {
            return Result.failure(ValidationException(it))
        }
        val existing = db.customerDao().getById(id)
            ?: return Result.failure(NoSuchElementException("customer $id not found"))
        db.customerDao().update(
            existing.copy(
                name = LedgerValidator.normalizeName(name),
                phone = LedgerValidator.normalizePhone(phone),
                note = LedgerValidator.normalizeNote(note),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Long,
        dateEpochDay: Long,
        method: PaymentMethod? = null,
        note: String? = null,
    ): Result<Long> {
        LedgerValidator.validateTransaction(type, amount, method, dateEpochDay, note)?.let {
            return Result.failure(ValidationException(it))
        }
        val entity = TransactionEntity(
            customerId = customerId,
            type = type,
            amount = amount,
            dateEpochDay = dateEpochDay,
            paymentMethod = if (type == TransactionType.PAYMENT) method ?: PaymentMethod.CASH else null,
            note = LedgerValidator.normalizeNote(note),
            createdAt = nowMillis(),
        )
        return Result.success(db.transactionDao().insert(entity))
    }

    /** Sets (or clears, with null) the day the customer promised to pay. It may not be in the past. */
    suspend fun setPromise(
        customerId: Long,
        epochDay: Long?,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): Result<Unit> {
        LedgerValidator.validatePromise(epochDay, todayEpochDay)?.let {
            return Result.failure(ValidationException(it))
        }
        db.customerDao().setPromiseDay(customerId, epochDay)
        return Result.success(Unit)
    }

    suspend fun getTransaction(id: Long): TransactionEntity? = db.transactionDao().getById(id)

    /**
     * Changes an existing transaction (type, amount, date, payment method, note). The customer it
     * belongs to and its creation time are kept. A payment without a method becomes CASH.
     */
    suspend fun updateTransaction(
        id: Long,
        type: TransactionType,
        amount: Long,
        dateEpochDay: Long,
        method: PaymentMethod? = null,
        note: String? = null,
    ): Result<Unit> {
        LedgerValidator.validateTransaction(type, amount, method, dateEpochDay, note)?.let {
            return Result.failure(ValidationException(it))
        }
        val existing = db.transactionDao().getById(id)
            ?: return Result.failure(NoSuchElementException("transaction $id not found"))
        db.transactionDao().update(
            existing.copy(
                type = type,
                amount = amount,
                dateEpochDay = dateEpochDay,
                paymentMethod = if (type == TransactionType.PAYMENT) method ?: PaymentMethod.CASH else null,
                note = LedgerValidator.normalizeNote(note),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun deleteTransaction(id: Long) {
        db.transactionDao().getById(id)?.let { db.transactionDao().delete(it) }
    }

    // ---- reports ----

    fun observePeriodTotals(fromDay: Long, toDay: Long): Flow<PeriodTotals> =
        db.transactionDao().observePeriodTotals(fromDay, toDay)

    fun observePaymentsByMethod(fromDay: Long, toDay: Long): Flow<List<MethodTotal>> =
        db.transactionDao().observePaymentsByMethod(fromDay, toDay)

    fun observePurchaseDaySums(fromDay: Long, toDay: Long): Flow<List<DaySum>> =
        db.transactionDao().observePurchaseDaySums(fromDay, toDay)

    fun observeCustomer(id: Long): Flow<CustomerWithBalance?> = db.customerDao().observeWithBalance(id)

    fun observeTransactions(customerId: Long): Flow<List<TransactionEntity>> =
        db.transactionDao().observeForCustomer(customerId)

    suspend fun customerWithBalance(id: Long): CustomerWithBalance? = db.customerDao().getWithBalance(id)

    fun observeCustomers(): Flow<List<CustomerWithBalance>> = db.customerDao().observeAllWithBalance()

    suspend fun deleteCustomer(id: Long) {
        db.customerDao().getById(id)?.let { db.customerDao().delete(it) }
    }
}
