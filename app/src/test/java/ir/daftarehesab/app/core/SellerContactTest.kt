package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.pro.SellerContact
import org.junit.Assert.assertEquals
import org.junit.Test

class SellerContactTest {

    @Test
    fun linkPointsAtTheSellerAndEncodesTheMessage() {
        assertEquals(
            "https://t.me/Mohsen8868486?text=code%3A%20AB%26C%2BD",
            SellerContact.telegramLink("code: AB&C+D"),
        )
    }
}
