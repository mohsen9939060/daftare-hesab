package ir.daftarehesab.app.core.security

/** How long the app may stay in the background before it asks for the PIN again. */
enum class AutoLockDelay(val key: String, val millis: Long) {
    IMMEDIATELY("immediately", 0L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L);

    companion object {
        val DEFAULT = ONE_MINUTE
        fun fromKey(key: String?): AutoLockDelay = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Decides when the app must lock itself. Pure Kotlin. */
object AutoLockPolicy {

    /**
     * @param lockEnabled whether the person turned the lock on
     * @param delay the chosen grace time
     * @param leftAt the monotonic time the app went to the background, or null if it never did
     *               (a fresh process start counts as "never": it is locked by [startsLocked])
     * @param now the current time on the same monotonic clock
     */
    fun shouldLockOnReturn(lockEnabled: Boolean, delay: AutoLockDelay, leftAt: Long?, now: Long): Boolean {
        if (!lockEnabled || leftAt == null) return false
        val away = now - leftAt
        // A negative value means the clock restarted (reboot): lock to be safe.
        return away < 0L || away >= delay.millis
    }

    /** A fresh process always starts locked when the lock is on. */
    fun startsLocked(lockEnabled: Boolean): Boolean = lockEnabled
}
