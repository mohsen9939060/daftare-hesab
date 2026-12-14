package ir.daftarehesab.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The single on-device database. Data never leaves the phone.
 *
 * Schema version 1. Any later schema change MUST come with a Room Migration (never destructive),
 * because users will store real financial data here.
 */
@Database(
    entities = [CustomerEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao

    abstract fun transactionDao(): TransactionDao

    companion object {
        const val FILE_NAME = "daftar.db"

        @Volatile
        private var instance: AppDatabase? = null

        /** The app-wide database, created on first use. */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    FILE_NAME,
                ).build().also { instance = it }
            }

        /** A throw-away database that lives in memory only (used by the self-test). */
        fun inMemory(context: Context): AppDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java).build()
    }
}
