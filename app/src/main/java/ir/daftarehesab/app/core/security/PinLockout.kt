package ir.daftarehesab.app.core.security

/**
 * Slows down guessing: the first few wrong PINs are free, then every group of
 * [ATTEMPTS_PER_STEP] further wrong PINs adds a longer waiting time.
 * Pure Kotlin; times are milliseconds on any monotonic clock chosen by the caller.
 */
object PinLockout {

    const val FREE_ATTEMPTS = 4
    const val ATTEMPTS_PER_STEP = 2
    private val STEPS_SECONDS = longArrayOf(30, 60, 300, 900, 3600)

    /** How long the person must wait after [failedAttempts] wrong PINs in a row (0 = no wait). */
    fun waitMillis(failedAttempts: Int): Long {
        if (failedAttempts <= FREE_ATTEMPTS) return 0L
        val step = ((failedAttempts - FREE_ATTEMPTS - 1) / ATTEMPTS_PER_STEP).coerceAtMost(STEPS_SECONDS.lastIndex)
        return STEPS_SECONDS[step] * 1000L
    }

    /**
     * Milliseconds still to wait, given the moment of the last wrong PIN ([lastFailureAt]).
     * Returns 0 when the wait is over. If the clock went backwards (the phone was restarted, so the
     * monotonic clock began again), the full wait applies: restarting must not skip the waiting time.
     * The longest wait is one hour, so this can never lock the person out forever.
     */
    fun remainingMillis(failedAttempts: Int, lastFailureAt: Long, now: Long): Long {
        val wait = waitMillis(failedAttempts)
        if (wait == 0L) return 0L
        val elapsed = now - lastFailureAt
        if (elapsed < 0L) return wait
        return (wait - elapsed).coerceAtLeast(0L)
    }
}
