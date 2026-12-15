package ir.daftarehesab.app.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Keeps the background check alive. The check is approximate by design (Android decides the exact
 * moment, and some phone brands delay background work to save battery), so notifications arrive
 * on the promised day but not at an exact minute.
 */
object PromiseScheduler {

    private const val PERIODIC_NAME = "payment-promise-check"
    private const val NOW_NAME = "payment-promise-check-now"

    /** Called at every app start; KEEP means an already scheduled check is left alone. */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<PromiseReminderWorker>(3, TimeUnit.HOURS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Runs one check right away (used after the user sets a promise for today). */
    fun runNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NOW_NAME,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<PromiseReminderWorker>().build(),
        )
    }
}
