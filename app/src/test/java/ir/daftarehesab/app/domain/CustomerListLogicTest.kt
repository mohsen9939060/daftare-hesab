package ir.daftarehesab.app.domain

import ir.daftarehesab.app.data.db.CustomerWithBalance
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerListLogicTest {

    private fun customer(id: Long, name: String, balance: Long = 0, last: Long? = null, phone: String? = null) =
        CustomerWithBalance(id, name, phone, null, 0L, balance, last, null)

    private fun names(list: List<CustomerWithBalance>) = list.map { it.name }

    // ---- SearchNormalizer ----

    @Test
    fun normalizerIgnoresZwnjSpacesCaseAndDiacritics() {
        assertEquals(SearchNormalizer.normalize("علی\u200Cرضا"), SearchNormalizer.normalize("علیرضا"))
        assertEquals("ali rezaei", SearchNormalizer.normalize("  ALI    Rezaei "))
        assertEquals(SearchNormalizer.normalize("مُحَمَّد"), SearchNormalizer.normalize("محمد"))
    }

    @Test
    fun normalizerUnifiesArabicAndPersianLetters() {
        assertEquals(SearchNormalizer.normalize("علي"), SearchNormalizer.normalize("علی"))
        assertEquals(SearchNormalizer.normalize("كريم"), SearchNormalizer.normalize("کریم"))
    }

    @Test
    fun normalizerLetsKurdishNamesMatchPersianKeyboardInput() {
        assertEquals(SearchNormalizer.normalize("ڕێباز"), SearchNormalizer.normalize("ریباز"))
        assertEquals(SearchNormalizer.normalize("ئەحمەد"), SearchNormalizer.normalize("ئهحمهد"))
    }

    @Test
    fun normalizerConvertsDigitsToLatin() {
        assertEquals("09123456789", SearchNormalizer.normalize("\u06F0\u06F9\u06F1\u06F2\u06F3\u06F4\u06F5\u06F6\u06F7\u06F8\u06F9"))
        assertEquals("0912", SearchNormalizer.normalize("\u0660\u0669\u0661\u0662"))
    }

    // ---- matching ----

    @Test
    fun emptyQueryMatchesEverybody() {
        assertTrue(CustomerListLogic.matches(customer(1, "Ali"), ""))
        assertTrue(CustomerListLogic.matches(customer(1, "Ali"), "   "))
    }

    @Test
    fun searchesNameWordsInAnyOrder() {
        val c = customer(1, "علی رضایی")
        assertTrue(CustomerListLogic.matches(c, "علی"))
        assertTrue(CustomerListLogic.matches(c, "رضایی علی"))
        assertTrue(CustomerListLogic.matches(c, "علیرضا".take(3)))
        assertFalse(CustomerListLogic.matches(c, "مریم"))
    }

    @Test
    fun searchesPhoneWithAnyDigits() {
        val c = customer(1, "Ali", phone = "09123456789")
        assertTrue(CustomerListLogic.matches(c, "0912"))
        assertTrue(CustomerListLogic.matches(c, "\u06F0\u06F9\u06F1\u06F2"))
        assertTrue(CustomerListLogic.matches(c, "3456"))
        assertFalse(CustomerListLogic.matches(c, "0935"))
        assertFalse(CustomerListLogic.matches(customer(2, "Bob"), "0912"))
    }

    // ---- sorting ----

    @Test
    fun highestDebtFirstThenSettledThenCredit() {
        val list = listOf(
            customer(1, "A", balance = 500),
            customer(2, "B", balance = -100),
            customer(3, "C", balance = 0),
            customer(4, "D", balance = 900),
        )
        val sorted = CustomerListLogic.filterAndSort(list, "", SortOrder.HIGHEST_DEBT, Locale.ENGLISH)
        assertEquals(listOf("D", "A", "C", "B"), names(sorted))
    }

    @Test
    fun lastTransactionNewestFirstAndNoTransactionLast() {
        val list = listOf(
            customer(1, "A", last = 100),
            customer(2, "B", last = null),
            customer(3, "C", last = 300),
            customer(4, "D", last = 200),
        )
        val sorted = CustomerListLogic.filterAndSort(list, "", SortOrder.LAST_TRANSACTION, Locale.ENGLISH)
        assertEquals(listOf("C", "D", "A", "B"), names(sorted))
    }

    @Test
    fun nameOrderIgnoresCase() {
        val list = listOf(customer(1, "bob"), customer(2, "Alice"), customer(3, "carol"))
        val sorted = CustomerListLogic.filterAndSort(list, "", SortOrder.NAME, Locale.ENGLISH)
        assertEquals(listOf("Alice", "bob", "carol"), names(sorted))
    }

    @Test
    fun equalKeysAreOrderedByNameThenId() {
        val list = listOf(
            customer(3, "Same", balance = 10),
            customer(1, "Same", balance = 10),
            customer(2, "Aaa", balance = 10),
        )
        val sorted = CustomerListLogic.filterAndSort(list, "", SortOrder.HIGHEST_DEBT, Locale.ENGLISH)
        assertEquals(listOf(2L, 1L, 3L), sorted.map { it.id })
    }

    @Test
    fun filterAndSortCombine() {
        val list = listOf(
            customer(1, "Ali Karimi", balance = 100),
            customer(2, "Ali Rezaei", balance = 900),
            customer(3, "Maryam", balance = 5000),
        )
        val sorted = CustomerListLogic.filterAndSort(list, "ali", SortOrder.HIGHEST_DEBT, Locale.ENGLISH)
        assertEquals(listOf("Ali Rezaei", "Ali Karimi"), names(sorted))
    }
}
