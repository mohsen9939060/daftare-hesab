package ir.daftarehesab.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Insert
    suspend fun insert(invoice: InvoiceEntity): Long

    @Update
    suspend fun update(invoice: InvoiceEntity)

    @Delete
    suspend fun delete(invoice: InvoiceEntity)

    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getById(id: Long): InvoiceEntity?

    @Query("SELECT COUNT(*) FROM invoices")
    suspend fun count(): Int

    /** The number for the next new invoice (highest used number + 1, starting at 1). */
    @Query("SELECT COALESCE(MAX(number), 0) + 1 FROM invoices")
    suspend fun nextNumber(): Int

    @Insert
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItems(invoiceId: Long)

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY position")
    suspend fun getItems(invoiceId: Long): List<InvoiceItemEntity>

    @Query(
        "SELECT i.id AS id, i.number AS number, i.dateEpochDay AS dateEpochDay, " +
            "COALESCE((SELECT SUM(it.quantity * it.unitPrice) FROM invoice_items it WHERE it.invoiceId = i.id), 0) - i.discount AS total, " +
            "CASE WHEN i.transactionId IS NULL THEN 0 ELSE 1 END AS registeredAsDebt " +
            "FROM invoices i WHERE i.customerId = :customerId ORDER BY i.dateEpochDay DESC, i.id DESC",
    )
    fun observeSummaries(customerId: Long): Flow<List<InvoiceSummary>>
}

@Dao
interface SavedItemDao {
    @Insert
    suspend fun insert(item: SavedItemEntity): Long

    @Update
    suspend fun update(item: SavedItemEntity)

    @Delete
    suspend fun delete(item: SavedItemEntity)

    @Query("SELECT * FROM saved_items WHERE id = :id")
    suspend fun getById(id: Long): SavedItemEntity?

    @Query("SELECT * FROM saved_items WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): SavedItemEntity?

    @Query("SELECT * FROM saved_items ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<SavedItemEntity>>
}
