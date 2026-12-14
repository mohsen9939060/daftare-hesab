package ir.daftarehesab.app.domain

import ir.daftarehesab.app.data.db.TransactionEntity

/** One line of a customer's statement: the transaction and the balance right after it. */
data class StatementRow(val transaction: TransactionEntity, val balanceAfter: Long)

object Statement {

    /**
     * Builds the statement: transactions are replayed oldest first (same day = insertion order) to
     * compute the running balance, and the result is returned newest first for display.
     * A positive balance means the customer owes money.
     */
    fun build(transactions: List<TransactionEntity>): List<StatementRow> {
        var running = 0L
        return transactions
            .sortedWith(compareBy<TransactionEntity> { it.dateEpochDay }.thenBy { it.id })
            .map { tx ->
                running += tx.type.signedAmount(tx.amount)
                StatementRow(tx, running)
            }
            .asReversed()
    }
}
