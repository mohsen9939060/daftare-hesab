package ir.daftarehesab.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

internal const val CUSTOMER_WITH_BALANCE_SELECT = """
SELECT c.id AS id, c.name AS name, c.phone AS phone, c.note AS note, c.createdAt AS createdAt,
  COALESCE(SUM(CASE t.type WHEN 'PURCHASE' THEN t.amount WHEN 'PAYMENT' THEN -t.amount ELSE 0 END), 0) AS balance,
  MAX(t.dateEpochDay) AS lastTransactionDay,
  c.promiseDateEpochDay AS promiseDateEpochDay
FROM customers c LEFT JOIN transactions t ON t.customerId = c.id
"""

@Dao
interface CustomerDao {
    @Insert
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: Long): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun count(): Int

    @Query("UPDATE customers SET promiseDateEpochDay = :day WHERE id = :id")
    suspend fun setPromiseDay(id: Long, day: Long?)

    /** Customers whose promised payment day is [todayEpochDay] or earlier (the caller filters by balance). */
    @Query(CUSTOMER_WITH_BALANCE_SELECT + "WHERE c.promiseDateEpochDay IS NOT NULL AND c.promiseDateEpochDay <= :todayEpochDay GROUP BY c.id")
    suspend fun getDuePromises(todayEpochDay: Long): List<CustomerWithBalance>

    @Query(CUSTOMER_WITH_BALANCE_SELECT + "WHERE c.id = :id GROUP BY c.id")
    suspend fun getWithBalance(id: Long): CustomerWithBalance?

    /** Emits again whenever the customer or any of its transactions change; emits null if it was deleted. */
    @Query(CUSTOMER_WITH_BALANCE_SELECT + "WHERE c.id = :id GROUP BY c.id")
    fun observeWithBalance(id: Long): Flow<CustomerWithBalance?>

    @Query(CUSTOMER_WITH_BALANCE_SELECT + "GROUP BY c.id ORDER BY c.name COLLATE NOCASE")
    fun observeAllWithBalance(): Flow<List<CustomerWithBalance>>
}

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE customerId = :customerId")
    suspend fun countForCustomer(customerId: Long): Int

    /** Newest first; entries of the same day are ordered by insertion. */
    @Query("SELECT * FROM transactions WHERE customerId = :customerId ORDER BY dateEpochDay DESC, id DESC")
    fun observeForCustomer(customerId: Long): Flow<List<TransactionEntity>>
}
