package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.MoneyParser

/** Reasons a customer or transaction can be rejected before it reaches the database. */
enum class ValidationError {
    NAME_EMPTY,
    NAME_TOO_LONG,
    PHONE_INVALID,
    NOTE_TOO_LONG,
    AMOUNT_NOT_POSITIVE,
    AMOUNT_TOO_LARGE,
    PAYMENT_METHOD_NOT_ALLOWED,
    DATE_OUT_OF_RANGE,
    PROMISE_IN_PAST,
}

/** Thrown inside a failed [Result] by the repository when input is invalid. */
class ValidationException(val error: ValidationError) : Exception(error.name)

/** Pure input rules, shared by every screen so the rules live in one place. */
object LedgerValidator {

    const val MAX_NAME_LENGTH = 80
    const val MAX_NOTE_LENGTH = 500
    private const val MIN_PHONE_DIGITS = 5
    private const val MAX_PHONE_DIGITS = 15

    /** Trims and collapses runs of whitespace to single spaces. */
    fun normalizeName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    /**
     * Returns the phone as Latin digits with an optional leading "+", or null if [raw] is blank.
     * Spaces, dashes and parentheses are removed.
     */
    fun normalizePhone(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val latin = DigitMapper.toLatin(raw.trim())
        val plus = if (latin.startsWith("+")) "+" else ""
        return plus + latin.filter { it in '0'..'9' }
    }

    fun normalizeNote(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

    /** Returns the first problem with a customer, or null if it is acceptable. */
    fun validateCustomer(name: String, phone: String?, note: String?): ValidationError? {
        val cleanName = normalizeName(name)
        if (cleanName.isEmpty()) return ValidationError.NAME_EMPTY
        if (cleanName.length > MAX_NAME_LENGTH) return ValidationError.NAME_TOO_LONG
        val cleanPhone = normalizePhone(phone)
        if (cleanPhone != null) {
            val digitCount = cleanPhone.count { it in '0'..'9' }
            if (digitCount !in MIN_PHONE_DIGITS..MAX_PHONE_DIGITS) return ValidationError.PHONE_INVALID
        }
        if ((normalizeNote(note)?.length ?: 0) > MAX_NOTE_LENGTH) return ValidationError.NOTE_TOO_LONG
        return null
    }

    /** True when [epochDay] can be shown as a Persian date (inside the supported years). */
    fun isSupportedDay(epochDay: Long): Boolean = runCatching { JalaliDate.fromEpochDay(epochDay) }.isSuccess

    /** True when a note is short enough to store. */
    fun isNoteAllowed(note: String?): Boolean = (normalizeNote(note)?.length ?: 0) <= MAX_NOTE_LENGTH

    /** A payment promise may be cleared (null) or set to today or a later day inside the supported range. */
    fun validatePromise(epochDay: Long?, todayEpochDay: Long): ValidationError? {
        if (epochDay == null) return null
        if (runCatching { JalaliDate.fromEpochDay(epochDay) }.isFailure) return ValidationError.DATE_OUT_OF_RANGE
        if (epochDay < todayEpochDay) return ValidationError.PROMISE_IN_PAST
        return null
    }

    /** Returns the first problem with a transaction, or null if it is acceptable. */
    fun validateTransaction(
        type: TransactionType,
        amount: Long,
        method: PaymentMethod?,
        epochDay: Long,
        note: String?,
    ): ValidationError? {
        if (amount <= 0) return ValidationError.AMOUNT_NOT_POSITIVE
        if (amount > MoneyParser.MAX_AMOUNT) return ValidationError.AMOUNT_TOO_LARGE
        if (type == TransactionType.PURCHASE && method != null) return ValidationError.PAYMENT_METHOD_NOT_ALLOWED
        if (runCatching { JalaliDate.fromEpochDay(epochDay) }.isFailure) return ValidationError.DATE_OUT_OF_RANGE
        if ((normalizeNote(note)?.length ?: 0) > MAX_NOTE_LENGTH) return ValidationError.NOTE_TOO_LONG
        return null
    }
}
