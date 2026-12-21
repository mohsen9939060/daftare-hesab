package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.security.AutoLockDelay
import ir.daftarehesab.app.core.security.AutoLockPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLockPolicyTest {

    private val minute = 60_000L

    @Test
    fun neverLocksWhenTheLockIsOff() {
        assertFalse(AutoLockPolicy.shouldLockOnReturn(false, AutoLockDelay.IMMEDIATELY, leftAt = 0L, now = 10 * minute))
        assertFalse(AutoLockPolicy.startsLocked(false))
    }

    @Test
    fun freshProcessStartsLockedWhenOn() {
        assertTrue(AutoLockPolicy.startsLocked(true))
    }

    @Test
    fun neverLeftMeansNoRelock() {
        // First start, or a rotation (which does not count as leaving).
        assertFalse(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.IMMEDIATELY, leftAt = null, now = 5L))
    }

    @Test
    fun immediatelyLocksOnAnyReturn() {
        assertTrue(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.IMMEDIATELY, leftAt = 1_000L, now = 1_000L))
    }

    @Test
    fun oneMinuteGraceTime() {
        assertFalse(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.ONE_MINUTE, 0L, minute - 1))
        assertTrue(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.ONE_MINUTE, 0L, minute))
    }

    @Test
    fun fiveMinuteGraceTime() {
        assertFalse(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.FIVE_MINUTES, 0L, 4 * minute))
        assertTrue(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.FIVE_MINUTES, 0L, 5 * minute))
    }

    @Test
    fun clockGoingBackwardsLocksToBeSafe() {
        assertTrue(AutoLockPolicy.shouldLockOnReturn(true, AutoLockDelay.FIVE_MINUTES, leftAt = 900_000L, now = 1_000L))
    }

    @Test
    fun delayKeysRoundTripAndUnknownFallsBackToDefault() {
        AutoLockDelay.entries.forEach { assertEquals(it, AutoLockDelay.fromKey(it.key)) }
        assertEquals(AutoLockDelay.DEFAULT, AutoLockDelay.fromKey(null))
        assertEquals(AutoLockDelay.DEFAULT, AutoLockDelay.fromKey("nonsense"))
        assertEquals(AutoLockDelay.ONE_MINUTE, AutoLockDelay.DEFAULT)
    }
}
