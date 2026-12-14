package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.MoneyParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LedgerTest {

    private val today = JalaliDate(1405, 9, 22).toEpochDay()

    @Test
    fun signedAmountMatchesTheSqlBalanceRule() {
        assertEquals(500L, TransactionType.PURCHASE.signedAmount(500))
        assertEquals(-500L, TransactionType.PAYMENT.signedAmount(500))
    }

    @Test
    fun balanceStatus() {
        assertEquals(BalanceStatus.DEBTOR, BalanceStatus.of(1))
        assertEquals(BalanceStatus.CREDITOR, BalanceStatus.of(-1))
        assertEquals(BalanceStatus.SETTLED, BalanceStatus.of(0))
    }

    @Test
    fun namesAreNormalizedAndValidated() {
        assertEquals("Ali Rezaei", LedgerValidator.normalizeName("  Ali    Rezaei \n"))
        assertNull(LedgerValidator.validateCustomer("Ali", null, null))
        assertEquals(ValidationError.NAME_EMPTY, LedgerValidator.validateCustomer("   ", null, null))
        assertEquals(ValidationError.NAME_TOO_LONG, LedgerValidator.validateCustomer("x".repeat(81), null, null))
        assertNull(LedgerValidator.validateCustomer("x".repeat(80), null, null))
    }

    @Test
    fun phonesAreNormalizedToLatinDigits() {
        assertEquals("09123456789", LedgerValidator.normalizePhone("0912 345-6789"))
        assertEquals("09123456789", LedgerValidator.normalizePhone("\u06F0\u06F9\u06F1\u06F2\u06F3\u06F4\u06F5\u06F6\u06F7\u06F8\u06F9"))
        assertEquals("+989123456789", LedgerValidator.normalizePhone("+98 (912) 345 6789"))
        assertEquals("+989188868486", LedgerValidator.normalizePhone("+98 918 886 8486"))
        assertEquals("+989188868486", LedgerValidator.normalizePhone("+98\u00A0918\u00A0886\u00A08486"))
        assertNull(LedgerValidator.normalizePhone("   "))
        assertNull(LedgerValidator.normalizePhone(null))
    }

    @Test
    fun phoneLengthIsChecked() {
        assertNull(LedgerValidator.validateCustomer("Ali", "", null))
        assertNull(LedgerValidator.validateCustomer("Ali", "09123456789", null))
        assertEquals(ValidationError.PHONE_INVALID, LedgerValidator.validateCustomer("Ali", "1234", null))
        assertEquals(ValidationError.PHONE_INVALID, LedgerValidator.validateCustomer("Ali", "1".repeat(16), null))
        assertEquals(ValidationError.NOTE_TOO_LONG, LedgerValidator.validateCustomer("Ali", null, "n".repeat(501)))
    }

    @Test
    fun transactionRules() {
        val purchase = TransactionType.PURCHASE
        val payment = TransactionType.PAYMENT
        assertNull(LedgerValidator.validateTransaction(purchase, 1, null, today, null))
        assertNull(LedgerValidator.validateTransaction(payment, 1, PaymentMethod.CHEQUE, today, null))
        assertNull(LedgerValidator.validateTransaction(payment, MoneyParser.MAX_AMOUNT, null, today, null))
        assertEquals(ValidationError.AMOUNT_NOT_POSITIVE, LedgerValidator.validateTransaction(purchase, 0, null, today, null))
        assertEquals(ValidationError.AMOUNT_NOT_POSITIVE, LedgerValidator.validateTransaction(purchase, -5, null, today, null))
        assertEquals(ValidationError.AMOUNT_TOO_LARGE, LedgerValidator.validateTransaction(purchase, MoneyParser.MAX_AMOUNT + 1, null, today, null))
        assertEquals(ValidationError.PAYMENT_METHOD_NOT_ALLOWED, LedgerValidator.validateTransaction(purchase, 10, PaymentMethod.CASH, today, null))
        assertEquals(ValidationError.DATE_OUT_OF_RANGE, LedgerValidator.validateTransaction(purchase, 10, null, 9_000_000, null))
        assertEquals(ValidationError.NOTE_TOO_LONG, LedgerValidator.validateTransaction(purchase, 10, null, today, "n".repeat(501)))
    }
}
