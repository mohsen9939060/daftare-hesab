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
 * Schema history: v1 = customers + transactions; v2 = customers.promiseDateEpochDay.
 * Any later schema change MUST come with a Room Migration (never destructive), because users
 * store real financial data here.
 */
@Database(
    entities = [CustomerEntity::class, TransactionEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao

    abstract fun transactionDao(): TransactionDao

    companion object {
        const val FILE_NAME = "daftar.db"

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
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }

        /** A throw-away database that lives in memory only (used by the self-test). */
        fun inMemory(context: Context): AppDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java).build()
    }
}
