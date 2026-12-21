package ir.daftarehesab.app.core.security

/** What happened when a PIN was tried. */
sealed interface PinResult {
    /** The PIN was right. */
    data object Success : PinResult

    /** The PIN was wrong; [waitMillis] is the waiting time that now applies (0 = may retry at once). */
    data class Wrong(val waitMillis: Long) : PinResult

    /** Too many wrong PINs: the person must wait [remainingMillis] before trying again. */
    data class Waiting(val remainingMillis: Long) : PinResult
}

/** The counters kept between attempts. */
data class AttemptState(val failedAttempts: Int = 0, val lastFailureAt: Long = 0L)

/** Combines the hash check with the lockout rules. Pure Kotlin, covered by unit tests. */
object PinAttempts {

    /**
     * Tries [pin] against [storedHash]. While a waiting time is running the PIN is not even checked,
     * so guessing during the wait gives no information.
     * @return the result and the counters to store afterwards
     */
    fun evaluate(pin: String, storedHash: String?, state: AttemptState, now: Long): Pair<PinResult, AttemptState> {
        val remaining = PinLockout.remainingMillis(state.failedAttempts, state.lastFailureAt, now)
        if (remaining > 0L) return PinResult.Waiting(remaining) to state
        if (PinHasher.verify(pin, storedHash)) return PinResult.Success to AttemptState()
        val failed = (state.failedAttempts + 1).coerceAtMost(MAX_COUNTED)
        val next = AttemptState(failedAttempts = failed, lastFailureAt = now)
        return PinResult.Wrong(PinLockout.waitMillis(failed)) to next
    }

    /** Counting further adds nothing (the longest wait is already reached). */
    private const val MAX_COUNTED = 1_000
}
