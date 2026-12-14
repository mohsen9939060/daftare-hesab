package ir.daftarehesab.app.domain

import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.data.db.CustomerWithBalance
import java.text.Collator
import java.util.Locale

/** How the customer list is ordered. */
enum class SortOrder {
    /** Biggest debt first; customers who owe nothing or are in credit come last. */
    HIGHEST_DEBT,

    /** Newest transaction first; customers without transactions come last. */
    LAST_TRANSACTION,

    /** Alphabetical by name. */
    NAME,
}

/**
 * Makes text comparable for searching, so people can find "علیرضا" when typing "علی رضا", find a
 * Kurdish name typed on a Persian keyboard, or find a phone number typed with any kind of digits.
 */
object SearchNormalizer {

    private val LETTER_MAP = mapOf(
        '\u064A' to '\u06CC', // Arabic yeh -> Persian yeh
        '\u0649' to '\u06CC', // alef maksura -> Persian yeh
        '\u0643' to '\u06A9', // Arabic kaf -> Persian keheh
        '\u06D5' to '\u0647', // Kurdish ae -> heh
        '\u06C6' to '\u0648', // Kurdish o -> waw
        '\u06CE' to '\u06CC', // Kurdish e with small v -> yeh
        '\u0695' to '\u0631', // Kurdish rr -> reh
        '\u06B5' to '\u0644', // Kurdish ll -> lam
    )

    private val WHITESPACE = Regex("\\s+")

    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        for (ch in DigitMapper.toLatin(text)) {
            val skip = ch == '\u200C' || ch == '\u0640' || ch in '\u064B'..'\u065F' || ch == '\u0670'
            if (!skip) out.append(LETTER_MAP[ch] ?: ch)
        }
        return out.toString().lowercase(Locale.ROOT).trim().replace(WHITESPACE, " ")
    }
}

/** Pure search and ordering rules of the customer list. */
object CustomerListLogic {

    /** True when every word of [query] appears in the customer's name or phone number. */
    fun matches(customer: CustomerWithBalance, query: String): Boolean {
        val tokens = SearchNormalizer.normalize(query).split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val haystack = SearchNormalizer.normalize(customer.name) + " " + SearchNormalizer.normalize(customer.phone.orEmpty())
        return tokens.all { haystack.contains(it) }
    }

    /** Filters by [query] and orders by [order]; ties are broken by name and then by id so the order is stable. */
    fun filterAndSort(
        customers: List<CustomerWithBalance>,
        query: String,
        order: SortOrder,
        locale: Locale = Locale.getDefault(),
    ): List<CustomerWithBalance> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        val byName = Comparator<CustomerWithBalance> { a, b ->
            collator.compare(SearchNormalizer.normalize(a.name), SearchNormalizer.normalize(b.name))
        }
        val comparator: Comparator<CustomerWithBalance> = when (order) {
            SortOrder.HIGHEST_DEBT -> compareByDescending<CustomerWithBalance> { it.balance }.then(byName)
            SortOrder.LAST_TRANSACTION ->
                compareByDescending<CustomerWithBalance> { it.lastTransactionDay ?: Long.MIN_VALUE }.then(byName)
            SortOrder.NAME -> byName
        }
        return customers.filter { matches(it, query) }.sortedWith(comparator.thenBy { it.id })
    }
}
