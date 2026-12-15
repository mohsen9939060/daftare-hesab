package ir.daftarehesab.app.core.phone

import java.net.URLEncoder

/** Phone-number helpers for messaging apps. Pure Kotlin so they can be unit-tested. */
object PhoneNumbers {

    private const val MIN_DIGITS = 8
    private const val MAX_DIGITS = 15

    /** Keeps digits only: "+98 (918) 886-8486" -> "989188868486". */
    private fun digitsOf(text: String): String = text.filter { it in '0'..'9' }

    /**
     * Turns a stored phone number into the international digits WhatsApp wants (no "+", no leading
     * zeros). Numbers that start with "+" or "00" are already international; numbers starting with a
     * single "0" are local and get [countryCode] (for example "98" for Iran, "964" for Iraq).
     * Returns null when the result does not look like a phone number.
     */
    fun toInternationalDigits(phone: String, countryCode: String): String? {
        val code = digitsOf(countryCode)
        val raw = phone.trim()
        val digits = digitsOf(raw)
        if (digits.isEmpty()) return null
        val international = when {
            raw.startsWith("+") -> digits
            digits.startsWith("00") -> digits.removePrefix("00")
            digits.startsWith("0") -> code + digits.removePrefix("0")
            code.isNotEmpty() && digits.startsWith(code) && digits.length >= code.length + 7 -> digits
            else -> code + digits
        }
        return international.takeIf { it.length in MIN_DIGITS..MAX_DIGITS }
    }

    /** The wa.me link that opens a WhatsApp chat with [text] pre-filled, or null for an unusable number. */
    fun whatsAppLink(phone: String, countryCode: String, text: String): String? {
        val number = toInternationalDigits(phone, countryCode) ?: return null
        val encoded = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        return "https://wa.me/$number?text=$encoded"
    }
}
