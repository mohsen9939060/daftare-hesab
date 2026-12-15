package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.data.db.CustomerWithBalance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTest {

    private fun customer(id: Long, balance: Long, promise: Long?) =
        CustomerWithBalance(id, "C$id", null, null, 0L, balance, null, promise)

    private val today = JalaliDate(1405, 9, 22).toEpochDay()

    // ---- template ----

    @Test
    fun templateFillsBothPlaceholders() {
        val text = ReminderTemplate.render("Hello {name}, you owe {amount}. {name}!", "Ali", "1,250,000 Toman")
        assertEquals("Hello Ali, you owe 1,250,000 Toman. Ali!", text)
    }

    @Test
    fun templateWithoutPlaceholdersIsKept() {
        assertEquals("Please pay.", ReminderTemplate.render(" Please pay. ", "Ali", "5"))
    }

    @Test
    fun blankSavedTemplateFallsBackToDefault() {
        assertEquals("default", ReminderTemplate.effective(null, "default"))
        assertEquals("default", ReminderTemplate.effective("   ", "default"))
        assertEquals("mine", ReminderTemplate.effective("mine", "default"))
    }

    @Test
    fun templateIsClamped() {
        assertEquals(ReminderTemplate.MAX_LENGTH, ReminderTemplate.clamp("x".repeat(900)).length)
    }

    // ---- promise validation ----

    @Test
    fun promiseMustBeTodayOrLater() {
        assertNull(LedgerValidator.validatePromise(null, today))
        assertNull(LedgerValidator.validatePromise(today, today))
        assertNull(LedgerValidator.validatePromise(today + 30, today))
        assertEquals(ValidationError.PROMISE_IN_PAST, LedgerValidator.validatePromise(today - 1, today))
        assertEquals(ValidationError.DATE_OUT_OF_RANGE, LedgerValidator.validatePromise(9_000_000, today))
    }

    // ---- who gets a notification ----

    private fun due(list: List<CustomerWithBalance>, hour: Int, notified: Set<Pair<Long, Long>> = emptySet()) =
        PromiseLogic.dueNow(list, today, hour) { id, day -> (id to day) in notified }.map { it.id }

    @Test
    fun onlyDebtorsWithADuePromiseAreNotified() {
        val list = listOf(
            customer(1, balance = 500, promise = today),
            customer(2, balance = 500, promise = today + 1),
            customer(3, balance = 0, promise = today),
            customer(4, balance = -10, promise = today),
            customer(5, balance = 500, promise = null),
            customer(6, balance = 500, promise = today - 2),
        )
        assertEquals(listOf(1L, 6L), due(list, hour = 10))
    }

    @Test
    fun nothingIsSentBeforeEightOClock() {
        val list = listOf(customer(1, balance = 500, promise = today))
        assertTrue(due(list, hour = 7).isEmpty())
        assertEquals(listOf(1L), due(list, hour = 8))
    }

    @Test
    fun aPromiseIsNotifiedOnlyOnce() {
        val list = listOf(customer(1, balance = 500, promise = today))
        assertTrue(due(list, hour = 12, notified = setOf(1L to today)).isEmpty())
        // A new promise date for the same customer is a new promise.
        val changed = listOf(customer(1, balance = 500, promise = today + 3))
        assertTrue(due(changed, hour = 12, notified = setOf(1L to today)).isEmpty())
        assertEquals(listOf(1L), PromiseLogic.dueNow(changed, today + 3, 12) { id, day -> (id to day) in setOf(1L to today) }.map { it.id })
    }
}
