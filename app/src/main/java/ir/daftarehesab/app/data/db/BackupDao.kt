package ir.daftarehesab.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/**
 * Whole-table reads and writes used only by backup / restore. Rows keep their ids so that every
 * link between tables survives. Deleting goes child-first (items, invoices, transactions, customers).
 */
@Dao
interface BackupDao {

    @Query("SELECT * FROM customers ORDER BY id")
    suspend fun customers(): List<CustomerEntity>

    @Query("SELECT * FROM transactions ORDER BY id")
    suspend fun transactions(): List<TransactionEntity>

    @Query("SELECT * FROM invoices ORDER BY id")
    suspend fun invoices(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_items ORDER BY id")
    suspend fun invoiceItems(): List<InvoiceItemEntity>

    @Query("SELECT * FROM saved_items ORDER BY id")
    suspend fun savedItems(): List<SavedItemEntity>

    @Insert
    suspend fun insertCustomers(rows: List<CustomerEntity>)

    @Insert
    suspend fun insertTransactions(rows: List<TransactionEntity>)

    @Insert
    suspend fun insertInvoices(rows: List<InvoiceEntity>)

    @Insert
    suspend fun insertInvoiceItems(rows: List<InvoiceItemEntity>)

    @Insert
    suspend fun insertSavedItems(rows: List<SavedItemEntity>)

    @Query("DELETE FROM invoice_items")
    suspend fun clearInvoiceItems()

    @Query("DELETE FROM invoices")
    suspend fun clearInvoices()

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Query("DELETE FROM saved_items")
    suspend fun clearSavedItems()
}
