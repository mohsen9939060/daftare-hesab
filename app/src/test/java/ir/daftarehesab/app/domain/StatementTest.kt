package ir.daftarehesab.app.domain

import ir.daftarehesab.app.data.db.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatementTest {

    private fun tx(id: Long, type: TransactionType, amount: Long, day: Long) =
        TransactionEntity(id = id, customerId = 1, type = type, amount = amount, dateEpochDay = day, createdAt = 0)

    @Test
    fun emptyStatement() {
        assertTrue(Statement.build(emptyList()).isEmpty())
    }

    @Test
    fun runningBalanceIsComputedOldestFirstAndShownNewestFirst() {
        val rows = Statement.build(
            listOf(
                tx(1, TransactionType.PURCHASE, 1_000_000, day = 100),
                tx(2, TransactionType.PURCHASE, 250_000, day = 101),
                tx(3, TransactionType.PAYMENT, 300_000, day = 102),
            ),
        )
        assertEquals(listOf(3L, 2L, 1L), rows.map { it.transaction.id })
        assertEquals(listOf(950_000L, 1_250_000L, 1_000_000L), rows.map { it.balanceAfter })
    }

    @Test
    fun inputOrderDoesNotMatter() {
        val a = tx(1, TransactionType.PURCHASE, 100, day = 5)
        val b = tx(2, TransactionType.PAYMENT, 40, day = 6)
        val c = tx(3, TransactionType.PURCHASE, 10, day = 7)
        assertEquals(Statement.build(listOf(a, b, c)), Statement.build(listOf(c, a, b)))
    }

    @Test
    fun sameDayEntriesFollowInsertionOrder() {
        val rows = Statement.build(
            listOf(
                tx(2, TransactionType.PAYMENT, 500, day = 10),
                tx(1, TransactionType.PURCHASE, 500, day = 10),
            ),
        )
        assertEquals(listOf(2L, 1L), rows.map { it.transaction.id })
        assertEquals(listOf(0L, 500L), rows.map { it.balanceAfter })
    }

    @Test
    fun overpaymentGivesNegativeBalance() {
        val rows = Statement.build(
            listOf(
                tx(1, TransactionType.PURCHASE, 200_000, day = 1),
                tx(2, TransactionType.PAYMENT, 250_000, day = 2),
            ),
        )
        assertEquals(-50_000L, rows.first().balanceAfter)
        assertEquals(BalanceStatus.CREDITOR, BalanceStatus.of(rows.first().balanceAfter))
    }
}
