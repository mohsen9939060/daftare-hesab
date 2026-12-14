package ir.daftarehesab.app.ui.transactions

import androidx.annotation.StringRes
import ir.daftarehesab.app.R
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.TransactionType

@StringRes
fun TransactionType.labelRes(): Int = when (this) {
    TransactionType.PURCHASE -> R.string.tx_type_purchase
    TransactionType.PAYMENT -> R.string.tx_type_payment
}

@StringRes
fun PaymentMethod.labelRes(): Int = when (this) {
    PaymentMethod.CASH -> R.string.payment_cash
    PaymentMethod.CARD -> R.string.payment_card
    PaymentMethod.CHEQUE -> R.string.payment_cheque
}
