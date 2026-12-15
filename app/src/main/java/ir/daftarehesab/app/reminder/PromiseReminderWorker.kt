package ir.daftarehesab.app.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.domain.PromiseLogic
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException

/**
 * Runs every few hours in the background: finds customers whose promised payment day has come and
 * who still owe money, and posts one notification for each (never twice for the same promise).
 */
class PromiseReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val now = LocalDateTime.now()
            val today = now.toLocalDate().toEpochDay()
            val store = ReminderStore(applicationContext)
            val candidates = AppDatabase.get(applicationContext).customerDao().getDuePromises(today)
            val due = PromiseLogic.dueNow(candidates, today, now.hour, store::isNotified)
            for (customer in due) {
                val day = customer.promiseDateEpochDay ?: continue
                if (PromiseNotifier.notify(applicationContext, customer)) store.markNotified(customer.id, day)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
