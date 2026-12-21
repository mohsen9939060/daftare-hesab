package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.security.AttemptState
import ir.daftarehesab.app.core.security.PinAttempts
import ir.daftarehesab.app.core.security.PinHasher
import ir.daftarehesab.app.core.security.PinLockout
import ir.daftarehesab.app.core.security.PinResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLockoutTest {

    @Test
    fun firstFourWrongPinsAreFree() {
        for (n in 0..4) assertEquals("after $n", 0L, PinLockout.waitMillis(n))
    }

    @Test
    fun waitsGrowEveryTwoWrongPins() {
        assertEquals(30_000L, PinLockout.waitMillis(5))
        assertEquals(30_000L, PinLockout.waitMillis(6))
        assertEquals(60_000L, PinLockout.waitMillis(7))
        assertEquals(60_000L, PinLockout.waitMillis(8))
        assertEquals(300_000L, PinLockout.waitMillis(9))
        assertEquals(900_000L, PinLockout.waitMillis(11))
        assertEquals(3_600_000L, PinLockout.waitMillis(13))
    }

    @Test
    fun waitNeverExceedsOneHour() {
        assertEquals(3_600_000L, PinLockout.waitMillis(15))
        assertEquals(3_600_000L, PinLockout.waitMillis(10_000))
    }

    @Test
    fun remainingCountsDownAndEnds() {
        assertEquals(30_000L, PinLockout.remainingMillis(5, lastFailureAt = 1_000L, now = 1_000L))
        assertEquals(20_000L, PinLockout.remainingMillis(5, 1_000L, 11_000L))
        assertEquals(0L, PinLockout.remainingMillis(5, 1_000L, 31_000L))
        assertEquals(0L, PinLockout.remainingMillis(5, 1_000L, 99_000L))
        assertEquals(0L, PinLockout.remainingMillis(3, 1_000L, 1_000L))
    }

    @Test
    fun clockGoingBackwardsAfterRestartKeepsTheFullWait() {
        // elapsedRealtime starts again after a reboot, so "now" is smaller than the stored time.
        assertEquals(30_000L, PinLockout.remainingMillis(5, lastFailureAt = 500_000L, now = 1_000L))
    }

    @Test
    fun attemptsFlowFromFreeTriesToWaitingAndBackToSuccess() {
        val stored = PinHasher.hash("2580")
        var state = AttemptState()
        var now = 10_000L

        // Four wrong PINs in a row: no waiting yet.
        repeat(4) {
            val (result, next) = PinAttempts.evaluate("0000", stored, state, now)
            assertEquals(PinResult.Wrong(0L), result)
            state = next
            now += 1_000L
        }
        // The fifth starts the 30 second wait.
        val (fifth, afterFifth) = PinAttempts.evaluate("0000", stored, state, now)
        assertEquals(PinResult.Wrong(30_000L), fifth)
        state = afterFifth

        // During the wait even the right PIN is refused and the counters do not change.
        val (during, unchanged) = PinAttempts.evaluate("2580", stored, state, now + 5_000L)
        assertTrue(during is PinResult.Waiting)
        assertEquals(25_000L, (during as PinResult.Waiting).remainingMillis)
        assertEquals(state, unchanged)

        // After the wait the right PIN works and clears the counters.
        val (after, cleared) = PinAttempts.evaluate("2580", stored, state, now + 31_000L)
        assertEquals(PinResult.Success, after)
        assertEquals(AttemptState(), cleared)
    }

    @Test
    fun aMissingHashNeverUnlocks() {
        val (result, _) = PinAttempts.evaluate("1234", null, AttemptState(), 0L)
        assertTrue(result is PinResult.Wrong)
    }
}
