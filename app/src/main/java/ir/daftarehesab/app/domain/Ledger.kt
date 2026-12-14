package ir.daftarehesab.app.domain

/** Kind of ledger entry. Stored by name in the database, so never rename a value. */
enum class TransactionType {
    /** The customer bought something on credit: the debt grows. */
    PURCHASE,

    /** The customer paid: the debt shrinks. */
    PAYMENT;

    /** The effect on the customer's balance: +amount for a purchase, -amount for a payment. */
    fun signedAmount(amount: Long): Long = if (this == PURCHASE) amount else -amount
}

/** How a payment was made. Stored by name in the database, so never rename a value. */
enum class PaymentMethod { CASH, CARD, CHEQUE }

/** Who owes whom, derived from a balance (positive balance = the customer owes the shop). */
enum class BalanceStatus {
    DEBTOR,
    CREDITOR,
    SETTLED;

    companion object {
        fun of(balance: Long): BalanceStatus = when {
            balance > 0 -> DEBTOR
            balance < 0 -> CREDITOR
            else -> SETTLED
        }
    }
}
