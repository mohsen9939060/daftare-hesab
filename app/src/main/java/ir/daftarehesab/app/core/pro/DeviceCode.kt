package ir.daftarehesab.app.core.pro

import java.security.MessageDigest

/**
 * A short code that names this phone, like "K3F9X-72QMA". The person sends it to the seller, who
 * issues a key for exactly that code, so one key cannot be copied to other phones.
 * It is derived from the Android ID by hashing; the ID itself is never shown or sent.
 */
object DeviceCode {

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val LENGTH = 10

    fun fromAndroidId(androidId: String): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(("daftare-hesab|" + androidId).toByteArray(Charsets.UTF_8))
        val sb = StringBuilder()
        var buffer = 0
        var bits = 0
        var index = 0
        while (sb.length < LENGTH) {
            buffer = (buffer shl 8) or (hash[index++].toInt() and 0xFF)
            bits += 8
            while (bits >= 5 && sb.length < LENGTH) {
                bits -= 5
                sb.append(ALPHABET[(buffer shr bits) and 31])
            }
            buffer = buffer and ((1 shl bits) - 1)
        }
        return display(sb.toString())
    }

    /** Upper case letters and digits only, so "k3f9x 72qma" equals "K3F9X-72QMA". */
    fun normalize(code: String): String = code.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

    /** "K3F9X72QMA" -> "K3F9X-72QMA". */
    fun display(normalized: String): String =
        if (normalized.length > 5) normalized.take(5) + "-" + normalized.drop(5) else normalized
}
