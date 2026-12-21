package ir.daftarehesab.app.core.security

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * In-memory lock state shared by every activity instance of this process.
 * It is a process-wide object on purpose: rotating the phone or switching the language recreates the
 * activity, and that must NOT lock the app, while a fresh process (app killed, phone restarted) always starts locked.
 */
object AppLock {

    /** True while the lock screen must cover the app. Compose reads this, so the UI follows it. */
    var locked: Boolean by mutableStateOf(false)
        private set

    private var started = false
    private var leftAt: Long? = null

    /** Called once per process from the first activity. */
    fun start(lockEnabled: Boolean) {
        if (started) return
        started = true
        locked = AutoLockPolicy.startsLocked(lockEnabled)
    }

    /** The app left the screen (not for a rotation). [now] is a monotonic time. */
    fun onLeft(now: Long) {
        leftAt = now
    }

    /** The app came back; locks it if it stayed away longer than the chosen delay. */
    fun onReturned(lockEnabled: Boolean, delay: AutoLockDelay, now: Long) {
        if (AutoLockPolicy.shouldLockOnReturn(lockEnabled, delay, leftAt, now)) locked = true
        leftAt = null
    }

    fun unlock() {
        locked = false
        leftAt = null
    }
}
