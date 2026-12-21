package ir.daftarehesab.app.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Turns a PIN into a salted hash so the PIN itself is never stored.
 * Pure JVM code (no Android classes), so it is covered by unit tests.
 *
 * Stored form: iterations, salt and hash (hex), separated by a dollar sign.
 */
object PinHasher {

    const val PIN_LENGTH = 4
    private const val ITERATIONS = 60_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SEPARATOR = "$"

    /** True when [pin] is exactly [PIN_LENGTH] Latin digits. */
    fun isValidPin(pin: String): Boolean = pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    /** Hashes [pin] with a fresh random salt. [pin] must pass [isValidPin]. */
    fun hash(pin: String, random: SecureRandom = SecureRandom()): String {
        require(isValidPin(pin)) { "PIN must be $PIN_LENGTH digits" }
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        return listOf(ITERATIONS.toString(), salt.toHex(), derive(pin, salt, ITERATIONS).toHex()).joinToString(SEPARATOR)
    }

    /** True when [pin] matches [stored]. A malformed [stored] value never matches. */
    fun verify(pin: String, stored: String?): Boolean {
        if (stored == null || !isValidPin(pin)) return false
        val parts = stored.split(SEPARATOR)
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        if (iterations < 1_000 || iterations > 1_000_000) return false
        val salt = parts[1].fromHexOrNull() ?: return false
        val expected = parts[2].fromHexOrNull() ?: return false
        val actual = derive(pin, salt, iterations)
        // Constant-time comparison.
        return MessageDigest.isEqual(expected, actual)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray =
        SecretKeyFactory.getInstance(ALGORITHM)
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS))
            .encoded

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHexOrNull(): ByteArray? {
        if (isEmpty() || length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { i -> substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        } catch (e: NumberFormatException) {
            null
        }
    }
}
