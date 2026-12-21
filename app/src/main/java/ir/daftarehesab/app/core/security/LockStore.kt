package ir.daftarehesab.app.core.security

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock

/**
 * Keeps the app-lock settings on the device: the salted PIN hash, the fingerprint switch, the
 * auto-lock delay and the wrong-PIN counters. The PIN itself is never stored.
 * Kept apart from [ir.daftarehesab.app.core.settings.SettingsStore] so a future backup never copies it by accident.
 */
class LockStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** True when a PIN is set, i.e. the lock is on. */
    val isEnabled: Boolean
        get() = prefs.getString(KEY_PIN_HASH, null) != null

    /** Turns the lock on (or changes the PIN) and clears the wrong-PIN counters. */
    fun savePin(pin: String) {
        prefs.edit()
            .putString(KEY_PIN_HASH, PinHasher.hash(pin))
            .remove(KEY_FAILED)
            .remove(KEY_LAST_FAILURE)
            .commit()
    }

    /** Turns the lock off and forgets everything about it. */
    fun clear() {
        prefs.edit().clear().commit()
    }

    /** Whether the person chose to unlock with the phone's biometrics (the PIN always works too). */
    var biometricEnabled: Boolean
        get() = isEnabled && prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()
        }

    var autoLockDelay: AutoLockDelay
        get() = AutoLockDelay.fromKey(prefs.getString(KEY_DELAY, null))
        set(value) {
            prefs.edit().putString(KEY_DELAY, value.key).apply()
        }

    /**
     * Checks [pin], updates the wrong-PIN counters, and reports the outcome.
     * Written with `commit()` so killing the app cannot undo a counted failure.
     */
    fun attempt(pin: String, now: Long = SystemClock.elapsedRealtime()): PinResult {
        val state = AttemptState(prefs.getInt(KEY_FAILED, 0), prefs.getLong(KEY_LAST_FAILURE, 0L))
        val (result, next) = PinAttempts.evaluate(pin, prefs.getString(KEY_PIN_HASH, null), state, now)
        if (next != state) {
            prefs.edit().putInt(KEY_FAILED, next.failedAttempts).putLong(KEY_LAST_FAILURE, next.lastFailureAt).commit()
        }
        return result
    }

    /** Milliseconds the person still has to wait before another try (0 = may try now). */
    fun remainingWaitMillis(now: Long = SystemClock.elapsedRealtime()): Long =
        PinLockout.remainingMillis(prefs.getInt(KEY_FAILED, 0), prefs.getLong(KEY_LAST_FAILURE, 0L), now)

    private companion object {
        const val FILE_NAME = "daftar_lock"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_BIOMETRIC = "biometric"
        const val KEY_DELAY = "auto_lock_delay"
        const val KEY_FAILED = "failed_attempts"
        const val KEY_LAST_FAILURE = "last_failure_at"
    }
}
