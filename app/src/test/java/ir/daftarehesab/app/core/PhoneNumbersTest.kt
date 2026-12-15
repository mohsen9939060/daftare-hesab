package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.phone.PhoneNumbers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumbersTest {

    @Test
    fun internationalNumbersKeepTheirDigits() {
        assertEquals("989188868486", PhoneNumbers.toInternationalDigits("+989188868486", "98"))
        assertEquals("989188868486", PhoneNumbers.toInternationalDigits("+98 918 886 8486", "98"))
        assertEquals("989188868486", PhoneNumbers.toInternationalDigits("00989188868486", "98"))
        assertEquals("9647501234567", PhoneNumbers.toInternationalDigits("+964 750 123 4567", "98"))
    }

    @Test
    fun localNumbersGetTheCountryCode() {
        assertEquals("989188868486", PhoneNumbers.toInternationalDigits("09188868486", "98"))
        assertEquals("9647501234567", PhoneNumbers.toInternationalDigits("07501234567", "964"))
        assertEquals("989188868486", PhoneNumbers.toInternationalDigits("9188868486", "98"))
    }

    @Test
    fun numbersAlreadyStartingWithTheCountryCodeAreNotDoubled() {
        assertEquals("989188868486", PhoneNumbers.toInternationalDigits("989188868486", "98"))
    }

    @Test
    fun unusableNumbersGiveNull() {
        assertNull(PhoneNumbers.toInternationalDigits("", "98"))
        assertNull(PhoneNumbers.toInternationalDigits("abc", "98"))
        assertNull(PhoneNumbers.toInternationalDigits("123", "98"))
        assertNull(PhoneNumbers.toInternationalDigits("+" + "1".repeat(16), "98"))
    }

    @Test
    fun whatsAppLinkEncodesTheMessage() {
        val link = PhoneNumbers.whatsAppLink("+989188868486", "98", "Hello Ali, 1,250 Toman")
        assertEquals("https://wa.me/989188868486?text=Hello%20Ali%2C%201%2C250%20Toman", link)
    }

    @Test
    fun whatsAppLinkEncodesPersianText() {
        val link = PhoneNumbers.whatsAppLink("09188868486", "98", "\u0633\u0644\u0627\u0645")!!
        assertEquals("https://wa.me/989188868486?text=%D8%B3%D9%84%D8%A7%D9%85", link)
    }

    @Test
    fun whatsAppLinkIsNullForBadNumber() {
        assertNull(PhoneNumbers.whatsAppLink("12", "98", "hi"))
    }
}
