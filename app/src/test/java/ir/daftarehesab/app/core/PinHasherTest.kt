package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.security.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun onlyFourLatinDigitsAreValid() {
        assertTrue(PinHasher.isValidPin("0000"))
        assertTrue(PinHasher.isValidPin("1234"))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("12345"))
        assertFalse(PinHasher.isValidPin("12a4"))
        assertFalse(PinHasher.isValidPin("۱۲۳۴")) // Persian digits are converted by the pad, never stored
        assertFalse(PinHasher.isValidPin(""))
    }

    @Test
    fun rightPinVerifiesAndWrongPinDoesNot() {
        val stored = PinHasher.hash("4821")
        assertTrue(PinHasher.verify("4821", stored))
        assertFalse(PinHasher.verify("4822", stored))
        assertFalse(PinHasher.verify("0000", stored))
    }

    @Test
    fun samePinGetsADifferentSaltEveryTime() {
        assertNotEquals(PinHasher.hash("1111"), PinHasher.hash("1111"))
    }

    @Test
    fun malformedStoredValuesNeverMatch() {
        assertFalse(PinHasher.verify("1234", null))
        assertFalse(PinHasher.verify("1234", ""))
        assertFalse(PinHasher.verify("1234", "garbage"))
        assertFalse(PinHasher.verify("1234", "60000\$zz\$zz"))
        assertFalse(PinHasher.verify("1234", "60000\$abc\$def")) // odd-length hex
        assertFalse(PinHasher.verify("1234", "1\$00\$00")) // iteration count too low
        assertFalse(PinHasher.verify("12", PinHasher.hash("1234")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun hashingAnInvalidPinIsRejected() {
        PinHasher.hash("12")
    }

    @Test
    fun storedFormatHasThreeParts() {
        val parts = PinHasher.hash("1234").split("\$")
        assertEquals(3, parts.size)
        assertTrue(parts[0].toInt() >= 1_000)
    }
}
