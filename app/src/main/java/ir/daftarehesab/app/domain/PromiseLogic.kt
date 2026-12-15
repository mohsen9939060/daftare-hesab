package ir.daftarehesab.app.domain

import ir.daftarehesab.app.data.db.CustomerWithBalance

/** Decides which customers should get a "payment promise" notification right now. */
object PromiseLogic {

    /** Notifications are held back until this local hour so they never arrive at night. */
    const val EARLIEST_HOUR = 8

    /**
     * A customer is due when: a promise date is set and it is today or earlier, the customer still
     * owes money, it is at least [EARLIEST_HOUR] o'clock, and this promise was not notified before.
     * (A promise from a day the phone was off is still delivered once on the next run.)
     */
    fun dueNow(
        customers: List<CustomerWithBalance>,
        todayEpochDay: Long,
        hourOfDay: Int,
        alreadyNotified: (customerId: Long, promiseDay: Long) -> Boolean,
    ): List<CustomerWithBalance> {
        if (hourOfDay < EARLIEST_HOUR) return emptyList()
        return customers.filter { c ->
            val day = c.promiseDateEpochDay
            day != null && day <= todayEpochDay && c.balance > 0 && !alreadyNotified(c.id, day)
        }
    }
}
