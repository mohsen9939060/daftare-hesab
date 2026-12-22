package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.license.DeviceCode
import ir.daftarehesab.app.core.license.Entitlements
import ir.daftarehesab.app.core.license.LicenseCheck
import ir.daftarehesab.app.core.license.LicenseProblem
import ir.daftarehesab.app.core.license.LicenseTier
import ir.daftarehesab.app.core.license.LicenseVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The keys below were made by the seller tool (license/tools/dh_license.py) with a throw-away key pair whose
 * private half was deleted, so these tests prove the Python tool and the app agree byte for byte.
 */
class LicenseVerifierTest {

    private val today = 20_000L
    private val device = "F5VVR-A6Y7N"

    private val PUBLIC_KEY =
        "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAjZqdMrvVVginimhGhN9SiaX0PzsPpxMSR1UeKhYLT3L6ZSoLD+TaLAKb" +
        "FQVa/GbKAg5tH/66v4xuGAC0SmN59nXPdUvuHXSg78rwt2TjqRemHaZeYN2hQ/cBAiijMpuhLt+1tkjvGa/5FPGtN3aNNUlopB+3" +
        "9/1G3eDKQUQtwNKt36FGkxRInTUAMe2l1WIRzLezlDsF7st411pS0kiKEiv1fWYoH47fng+G8vC4oi09lKpesZvla90o1YGZdlJE" +
        "hGLzCclHJsQDHbJ7RATdn9WxO/8XkLJXBKYKvWblZCyEIZj2b59Iamq95+p2U8kq9Uq8D66+x/PJYf1yAmjPnQIDAQAB"
    private val BOUND =
        "REgxfG9yZGVyLTF8UFJPfEY1VlZSQTZZN058MjAwMDB8MA.jS03H33POIjSPGtZKIMjesFtYbLDtjwJDR0c8c4eY1FmCfjc8RPwB" +
        "wzu77yPgd6RgUxx0D_ExqvtvSEG9BwXtgSrlbmlwaCLbo2lqnZVXj_mlaYQ5Sj2DNKXG4JCs0ve8ki9LQEMGox3bUE6us-G2jX7q" +
        "I2lesa_0qFcsVdFSYG98wHpBIePw4lom-c8BKrvSq4WaAIMBF9M2bLe6TQVWpJ1P3qVBSakRCQ2MJdNM-Ai7b9hytv1G-x0mNDNw" +
        "Fw1ZDKOAVgaaDq8fZmhxESJisq1RPzvBKVXnKDXpcGQ8wKWSJ7Uxn-_j7Sao3pNI6cNnTIuED6cZMn3b3E3ab6tfg"
    private val ANY =
        "REgxfGdpZnR8UFJPfCp8MjAwMDB8MA.avigemvV4wNsxScDSH98kFRJzcbGGYUlpzY6Duc-yIWTK5ockCUyr7fzWyJkQdndLTJ99" +
        "e36m9A0kzZ4WDSfAWStgwxRvuyXi1ihmR0DsnW9BeW5awYGseLy73cBBth9_RH5yfadKPfkPlrn5Kty7SK8Lvt6owRGxGSc7isws" +
        "yeRuGm1CeR2PLC5gZKcn9piuOQcb0UV4vAgS_2T8LIf3iNjsjT9sD-7YK-LTUDvmR-icFovqkJHWLavXWFmg-yZsWeMP1CfPxn0G" +
        "5gcBrFBTpkQn65dj2AiDmsJxgdzb91UdtAwmKJpHbcmYXeYkKIWMzGzPq5RJxfZWxcgSBx0CA"
    private val SUB =
        "REgxfHN1YnxQUk98RjVWVlJBNlk3TnwyMDAwMHwyMDAzMA.AzmI6prH9iUbPeExRO-WGOyUrxX7tK1vikdgrrmkRQoiO5gsMF44F" +
        "XjbAATLE6PQKyjRP_VO9EZXvZmTJc3v2br_4Ww5KHVtHLNwokTOLrAQfJxIqNbbodyfjkjNxyAHQHw2FjIeDDH1_10dSiOGGQk61" +
        "ku-7GGUTg8-yKL6hF-5XjDSOSFNUoQyOE_wdBEBzFuJh3UxXxMoONQpntDM8GX6aba-6wv-DSHSglGlvkSBDOxu2fCM5RGEf3tU1" +
        "ae7UE0EvGpmsTfzi8qMrGswyoKdxq3Cj04GQk9k0wc0O9jSgycKPnVQUuJLhRSbyzNCA-9rRJ_JfgtDKg2XKlE4lg"
    private val ENDS_TODAY =
        "REgxfHN1YnxQUk98RjVWVlJBNlk3TnwxOTk3MHwyMDAwMA.hIuhEQvCtAsWYKS8IKZYdLVO7PsYUF9fSWbAd-h6uHcM_lpHXECsX" +
        "LaA9h6ZL7QTDyO4C0KuyfqAPZno6NKzyieiuyxhurw6Q8fRprJOFNKyED1w32iuc2Cc8kYgxKHkD-jugLlCNVnhZwmOY4PrrMBEy" +
        "8-4-ynOnhP5qD2Z3hX9q3nQ-fHrw26WkG_jFZkrttM-I7rfhJ8bfGFGfdjjJ9U33gVoCFxQaRopWUnEb3sS3nMcOeMjsuKUxXseq" +
        "fN0g-BKaWGse4-19k1tb7msnJnKRwiggHSV5mjLJA4H4jk-WrRlD7qk1CbTHBEUwRVMWJj0gCKmi43t4-wVCi_9Hg"
    private val EXPIRED =
        "REgxfHN1YnxQUk98RjVWVlJBNlk3TnwxOTk2MHwxOTk5OQ.aazcnCaGm53CBuGkplZqGIVmhJSZi4XAGzI5gBYNaRlYfM-c1AHbM" +
        "AAtCj29pMOx2EHgqfnIHT92jnALjlR-vykUPuq4lrZ8HftotMHNUge2gwPF6hR2_Oi1HljnV466bOAE6MXOlJefI0QBmYFqD6WUW" +
        "GE75um0Yqs2iG2yDi-kndlXx1yKTQoj-921nP2H7fgM4NnliuwBWovAXTIA1aQbME4Z6xRKtrrKMs62pIfst7I61Uc67awvOX76D" +
        "k8sJ8uMAk8YQEIAwA7mdtq77PXjG2Pz1FSZzvbUHL49CZSNBq_yd1m4BzdsjBWknwknB0CEB1FFM6J20dScJ5gWbg"
    private val OTHER_DEVICE =
        "REgxfG9yZGVyLTJ8UFJPfFFDSjNRR0JUU098MjAwMDB8MA.Ei6Evma-GlRSFLiMM9eaS-i4hH8LPQK9kNosHG8CqGqeryn0xnxq1" +
        "RhHA9BvJf6YMH9Wuosbo2zUHm5EFqktAllUvbV0Daiyjxrmqr_l1GPgpZuyT1NF51mU7f162wfrkK-TzoTMvY0RN0_ejTMLL8LY0" +
        "uEbVMaQzDOkAK6iBFydzJC-zArrd8GDg5aUJ8Piqd5gKtv-dDYe3Wdnm0Xmcf99gKhVzitDfuwqL4yFJMogb7cAoBJBKA2x_oHN9" +
        "2RP1g20bMVRUS6t3I_JfCjMGa2HAmaP64S2NJhQOPQFV_aRASlAQ4HGSItIiE6Y48RTyvEPzOpT-GhmbQKmOVkLUw"
    private val FREE =
        "REgxfGZyZWV8RlJFRXwqfDIwMDAwfDA.evdOUeAtlt9IwbZFyVZ208BgrSx9183J_25bRFWyOIb3wYuQk6DKY7HVBq0Q4OKzaBkJ" +
        "AcMO6VsFvbC4Askg4Gswa9zpMiWg2NPigCSlFz0LKiKUFYltHSgmUxRT4hR1_aYF3C5rMr8mJiz9Ss49tkTCGXOs22hZDwXLksKq" +
        "FVlePLU5BkK61dU68OufQI-XNIdSH7V_mjUV9AEeX_GMnj_OTRLleYDCuxGg8ehsOFGMV56XfvgSle0SxHKUcwv1xJwjwQgrUIWP" +
        "JKqNtVQ6q1ZQsdKZt6t75ESLDd-9OzYwo-Xt6X7g_DyvGTPuOyhkx5nW_jCH4rchXGTxRiFfHg"
    private val FOREIGN =
        "REgxfG9yZGVyLTF8UFJPfEY1VlZSQTZZN058MjAwMDB8MA.Kq5IjfFMANFqk79Dladi-BYnryAEGWLkpqf32i9gfrwIuIovcZHyd" +
        "nDTF3Ubs_TOOrqEa7h4oIqjX5ZoNpR9vOGlwi7pgreCD9dz4LLngw-0LzjjjJX481OULmpHezu9vtyhddXmvA8LyJucFA5MBbDZw" +
        "PyZ0GRoSlamoKZB2LdeEoaO2-UYUJMr9DMt85O8eAufshioIAuLJh80hcf7IdGdkReJvVqPfGIbet_4FLMA0V3m55PzpQePNgi0-" +
        "g-o3j_HiIBHLYLXQ4bV-mrzMDviGpOqNVC6EyLJG1UvJ5YaOIKKpRu3vWGDKrbWeaZ-_irMhqZS_R8MfnvIdq_CbQ"
    private val WRONG_PRODUCT =
        "WFg5fGlkfFBST3wqfDF8MA.gytZ2rXNwgBWuFum2sVh2V2j5-qKa3fe6ZZiOhha_6YSlpXec8NxgFsWRMpJLrnNcuvdQSMAqsB0A" +
        "V2SO55XNZC_6Lcionlx_f3eoD0he5gjzTsYvi8ZVcSY-uJY8IwJmmDPaSl7ArJY1RykS0NS66s3GXq4ucanENJ1GWbx-GKL6qHA9" +
        "4RM7atVchspbNWiXZMpvH1X4kwb4UrHluUSku-rmJO9D6YnctcWukjjzR0478A6iQUKiplFmenh0YlpXBYUmbqZki035M7ruY_ph" +
        "vR1ZmDOfEMPzUZFjuLa7birdypIG9tkdwTUC9PvIUMMnWI-gjk52tZIeSomikhz7g"
    private val BAD_FIELDS =
        "REgxfGlkfFBST3wqfHh8MA.C8hR9CYLC6URqP011u0geZSjr3EY5H45UlZOnFPW4G4gFAqtpdSUL_ELG6KfHd1mgR94tXz76xNSH" +
        "JZ2LU4IjP8U11z0-0cLEp2sbq2KSPyxPVHy6twyYDmn_qslXFisgMADWnWByrHAARt7fKOSSQFjWVVr6R9bn5xzvmDNNWBea1efM" +
        "mzj_GU-_1Zinx6AKLV5CUvNKyhc8Ob6Jov0WvhmjwkhDFnWYyYbsLEHqIC8ZN-BQnwi7qDBXBrH8oKpgVTbYyMxBF4eSaxCjvXdM" +
        "Y0KczOlUyemQ-vun9exgth0h-Zt8SoWHOYXVwIVIMRpDpxgx3pDXPhMcmI4fU58Fg"
    private val TAMPERED =
        "REgxfG9yZGVyLTl8UFJPfEY1VlZSQTZZN058MjAwMDB8MA.jS03H33POIjSPGtZKIMjesFtYbLDtjwJDR0c8c4eY1FmCfjc8RPwB" +
        "wzu77yPgd6RgUxx0D_ExqvtvSEG9BwXtgSrlbmlwaCLbo2lqnZVXj_mlaYQ5Sj2DNKXG4JCs0ve8ki9LQEMGox3bUE6us-G2jX7q" +
        "I2lesa_0qFcsVdFSYG98wHpBIePw4lom-c8BKrvSq4WaAIMBF9M2bLe6TQVWpJ1P3qVBSakRCQ2MJdNM-Ai7b9hytv1G-x0mNDNw" +
        "Fw1ZDKOAVgaaDq8fZmhxESJisq1RPzvBKVXnKDXpcGQ8wKWSJ7Uxn-_j7Sao3pNI6cNnTIuED6cZMn3b3E3ab6tfg"
    private fun check(key: String, dev: String = device, day: Long = today, pub: String = PUBLIC_KEY) =
        LicenseVerifier.verify(key, pub, dev, day)

    private fun problem(c: LicenseCheck) = (c as LicenseCheck.Invalid).problem

    @Test
    fun aKeyForThisPhoneIsAccepted() {
        val result = check(BOUND) as LicenseCheck.Valid
        assertEquals(LicenseTier.PRO, result.license.tier)
        assertEquals("order-1", result.license.id)
        assertEquals("F5VVRA6Y7N", result.license.deviceCode)
        assertNull(result.license.expiresEpochDay)
    }

    @Test
    fun deviceCodeTypedWithSpacesAndLowerCaseStillMatches() {
        assertTrue(check(BOUND, dev = "f5vvr a6y7n") is LicenseCheck.Valid)
    }

    @Test
    fun anyDeviceKeyWorksEverywhere() {
        assertTrue(check(ANY, dev = "ZZZZZ-ZZZZZ") is LicenseCheck.Valid)
    }

    @Test
    fun aKeyForAnotherPhoneIsRefusedButStillReportsItsOwner() {
        val result = check(OTHER_DEVICE) as LicenseCheck.Invalid
        assertEquals(LicenseProblem.WRONG_DEVICE, result.problem)
        assertEquals("order-2", result.license?.id)
    }

    @Test
    fun subscriptionLastsThroughItsLastDay() {
        assertTrue(check(SUB, day = today + 30) is LicenseCheck.Valid)
        assertTrue(check(ENDS_TODAY, day = today) is LicenseCheck.Valid)
    }

    @Test
    fun subscriptionEndsTheDayAfter() {
        assertEquals(LicenseProblem.EXPIRED, problem(check(SUB, day = today + 31)))
        assertEquals(LicenseProblem.EXPIRED, problem(check(EXPIRED)))
        assertEquals(today - 1, ((check(EXPIRED) as LicenseCheck.Invalid).license)?.expiresEpochDay)
    }

    @Test
    fun anAlteredKeyOrAForeignSignatureIsRefused() {
        assertEquals(LicenseProblem.BAD_SIGNATURE, problem(check(TAMPERED)))
        assertEquals(LicenseProblem.BAD_SIGNATURE, problem(check(FOREIGN)))
        val flipped = BOUND.dropLast(3) + (if (BOUND.endsWith("AAA")) "BBB" else "AAA")
        assertEquals(LicenseProblem.BAD_SIGNATURE, problem(check(flipped)))
    }

    @Test
    fun aGenuineSignatureOverNonsenseFieldsIsNotAProKey() {
        assertEquals(LicenseProblem.WRONG_PRODUCT, problem(check(WRONG_PRODUCT)))
        assertEquals(LicenseProblem.WRONG_PRODUCT, problem(check(BAD_FIELDS)))
    }

    @Test
    fun textThatIsNotAKeyIsMalformed() {
        listOf("", "   ", "hello world", "!!!!.????", BOUND.substringBefore("."), BOUND + ".extra").forEach {
            assertEquals(it, LicenseProblem.MALFORMED, problem(check(it)))
        }
        assertEquals(LicenseProblem.MALFORMED, problem(check("A".repeat(2_001))))
    }

    @Test
    fun aKeyPastedWithLineBreaksFromAChatStillWorks() {
        val wrapped = BOUND.chunked(60).joinToString("\n  ")
        assertTrue(check(wrapped) is LicenseCheck.Valid)
    }

    @Test
    fun withoutAPublicKeyNothingCanBeChecked() {
        assertEquals(LicenseProblem.NOT_CONFIGURED, problem(check(BOUND, pub = "")))
        assertEquals(LicenseProblem.NOT_CONFIGURED, problem(check(BOUND, pub = "not a key")))
    }

    @Test
    fun aRolledBackClockNeverGoesBeforeTheLatestDaySeen() {
        assertEquals(150L, LicenseVerifier.effectiveToday(100, 150))
        assertEquals(200L, LicenseVerifier.effectiveToday(200, 150))
    }

    @Test
    fun deviceCodesAreStableShortAndDifferPerPhone() {
        val a = DeviceCode.fromAndroidId("abc123")
        assertEquals("F5VVR-A6Y7N", a) // the Python tool was given exactly this code in the interop test
        assertEquals(a, DeviceCode.fromAndroidId("abc123"))
        assertTrue(a != DeviceCode.fromAndroidId("abc124"))
        assertTrue(Regex("[A-Z2-7]{5}-[A-Z2-7]{5}").matches(a))
        assertEquals("K3F9X72QMA", DeviceCode.normalize("k3f9x 72-qma"))
    }

    @Test
    fun freeAndProLimits() {
        val free = Entitlements.FREE
        assertTrue(free.canAddCustomer(0) && free.canAddCustomer(19))
        assertFalse(free.canAddCustomer(20))
        assertFalse(free.canAddCustomer(500)) // existing customers (e.g. from a restore) stay, new ones are blocked
        assertFalse(free.fullReports || free.backupAndExcel || free.removeInvoiceBadge)
        val pro = Entitlements.PRO
        assertTrue(pro.canAddCustomer(100_000))
        assertTrue(pro.fullReports && pro.backupAndExcel && pro.removeInvoiceBadge)
        assertEquals(pro, Entitlements.of(LicenseTier.PRO))
        assertEquals(free, Entitlements.of(LicenseTier.FREE))
    }
}
