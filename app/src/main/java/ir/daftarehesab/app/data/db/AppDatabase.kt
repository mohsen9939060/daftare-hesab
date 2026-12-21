package ir.daftarehesab.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The single on-device database. Data never leaves the phone.
 *
 * Schema history: v1 = customers + transactions; v2 = customers.promiseDateEpochDay;
 * v3 = invoices, invoice_items, saved_items.
 * Any later schema change MUST come with a Room Migration (never destructive), because users
 * store real financial data here.
 */
@Database(
    entities = [
        CustomerEntity::class,
        TransactionEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        SavedItemEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao

    abstract fun transactionDao(): TransactionDao

    abstract fun invoiceDao(): InvoiceDao

    abstract fun savedItemDao(): SavedItemDao

    abstract fun backupDao(): BackupDao

    companion object {
        const val FILE_NAME = "daftar.db"

        /**
         * v2 -> v3: three new tables. The SQL below must stay identical to what Room expects for the
         * entities in InvoiceEntities.kt (names, types, NOT NULL, keys, indices), otherwise the app
         * refuses to open the database after the update.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `invoices` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`customerId` INTEGER NOT NULL, " +
                        "`number` INTEGER NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`discount` INTEGER NOT NULL, " +
                        "`note` TEXT, " +
                        "`transactionId` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`customerId`) REFERENCES `customers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_customerId` ON `invoices` (`customerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_transactionId` ON `invoices` (`transactionId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_invoices_number` ON `invoices` (`number`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `invoice_items` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`invoiceId` INTEGER NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`quantity` INTEGER NOT NULL, " +
                        "`unitPrice` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`invoiceId`) REFERENCES `invoices`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoice_items_invoiceId` ON `invoice_items` (`invoiceId`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `saved_items` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`unitPrice` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_items_name` ON `saved_items` (`name`)")
            }
        }

        /** v1 -> v2: a nullable "promised payment day" on every customer; existing rows get NULL. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN promiseDateEpochDay INTEGER")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        /** The app-wide database, created on first use. */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    FILE_NAME,
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }

        /** A throw-away database that lives in memory only (used by the self-test). */
        fun inMemory(context: Context): AppDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java).build()
    }
}
