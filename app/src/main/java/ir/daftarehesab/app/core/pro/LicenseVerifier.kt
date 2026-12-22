package ir.daftarehesab.app.core.pro

import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Checks a license key completely offline, with the seller's PUBLIC key (the private key never leaves the seller).
 *
 * A key looks like `PAYLOAD.SIGNATURE`, both Base64url:
 *  - PAYLOAD is the text `DH1|id|tier|device|issuedDay|expiryDay` (device `*` = any phone, expiry `0` = lifetime);
 *  - SIGNATURE is RSA-2048 / SHA-256 (PKCS#1 v1.5) over the PAYLOAD bytes.
 * Pure JVM code, covered by unit tests; the seller tool in `license/tools` makes the keys.
 */
object LicenseVerifier {

    const val PRODUCT = "DH1"
    private const val MAX_KEY_LENGTH = 2_000

    /**
     * @param key the text the person pasted (spaces and line breaks are ignored)
     * @param publicKeyBase64 the X.509 DER public key as Base64, from the build; blank = not configured
     * @param deviceCode this phone's code (see [DeviceCode])
     * @param todayEpochDay today's Gregorian epoch day (already protected against a rolled-back clock)
     */
    fun verify(key: String, publicKeyBase64: String, deviceCode: String, todayEpochDay: Long): LicenseCheck {
        val publicKey = parsePublicKey(publicKeyBase64) ?: return LicenseCheck.Invalid(LicenseProblem.NOT_CONFIGURED)

        val compact = key.filter { !it.isWhitespace() }
        if (compact.isEmpty() || compact.length > MAX_KEY_LENGTH) return LicenseCheck.Invalid(LicenseProblem.MALFORMED)
        val parts = compact.split('.')
        if (parts.size != 2) return LicenseCheck.Invalid(LicenseProblem.MALFORMED)
        val payload: ByteArray
        val signature: ByteArray
        try {
            payload = Base64.getUrlDecoder().decode(parts[0])
            signature = Base64.getUrlDecoder().decode(parts[1])
        } catch (e: IllegalArgumentException) {
            return LicenseCheck.Invalid(LicenseProblem.MALFORMED)
        }

        // Signature first: nothing in the payload is trusted before this passes.
        val genuine = try {
            Signature.getInstance("SHA256withRSA").run {
                initVerify(publicKey)
                update(payload)
                verify(signature)
            }
        } catch (e: java.security.GeneralSecurityException) {
            false
        }
        if (!genuine) return LicenseCheck.Invalid(LicenseProblem.BAD_SIGNATURE)

        val license = parsePayload(payload) ?: return LicenseCheck.Invalid(LicenseProblem.WRONG_PRODUCT)
        if (license.deviceCode != null && license.deviceCode != DeviceCode.normalize(deviceCode)) {
            return LicenseCheck.Invalid(LicenseProblem.WRONG_DEVICE, license)
        }
        val expires = license.expiresEpochDay
        if (expires != null && todayEpochDay > expires) return LicenseCheck.Invalid(LicenseProblem.EXPIRED, license)
        return LicenseCheck.Valid(license)
    }

    /** A clock turned back must not revive an expired subscription: never go earlier than the latest day seen. */
    fun effectiveToday(today: Long, lastSeen: Long): Long = maxOf(today, lastSeen)

    private fun parsePublicKey(base64: String): PublicKey? {
        val clean = base64.filter { !it.isWhitespace() }
        if (clean.isEmpty()) return null
        return try {
            val der = Base64.getDecoder().decode(clean)
            KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(der))
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: java.security.GeneralSecurityException) {
            null
        }
    }

    private fun parsePayload(payload: ByteArray): License? {
        val fields = payload.toString(Charsets.UTF_8).split('|')
        if (fields.size != 6 || fields[0] != PRODUCT) return null
        val id = fields[1]
        if (id.isEmpty() || id.length > 40) return null
        val tier = when (fields[2]) {
            "PRO" -> LicenseTier.PRO
            "FREE" -> LicenseTier.FREE
            else -> return null
        }
        val device = if (fields[3] == "*") null else DeviceCode.normalize(fields[3]).ifEmpty { return null }
        val issued = fields[4].toLongOrNull() ?: return null
        val expiry = fields[5].toLongOrNull() ?: return null
        return License(id, tier, device, issued, if (expiry == 0L) null else expiry)
    }
}
