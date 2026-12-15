package ir.daftarehesab.app.reminder

import android.content.Context

/** Remembers which payment promises were already announced, so each one produces only one notification. */
class ReminderStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("daftar_reminders", Context.MODE_PRIVATE)

    fun isNotified(customerId: Long, promiseDay: Long): Boolean = prefs.getBoolean(key(customerId, promiseDay), false)

    fun markNotified(customerId: Long, promiseDay: Long) {
        prefs.edit().putBoolean(key(customerId, promiseDay), true).apply()
    }

    private fun key(customerId: Long, promiseDay: Long) = "notified_${customerId}_$promiseDay"
}
