package ir.daftarehesab.app.core.pro

/** What a person has bought. */
enum class LicenseTier { FREE, PRO }

/**
 * What each tier may do. This is the ONLY place that knows the limits; screens ask it.
 * Free: up to [FREE_MAX_CUSTOMERS] customers, today's report only, invoices carry the app's small badge,
 * no backup file and no Excel (restoring a backup is always allowed).
 */
data class Entitlements(
    val tier: LicenseTier,
    /** null = unlimited. */
    val maxCustomers: Int?,
    /** Weekly/monthly reports, the 12-month chart and the payment-method split. */
    val fullReports: Boolean,
    /** Saving a backup file and the Excel export. */
    val backupAndExcel: Boolean,
    val removeInvoiceBadge: Boolean,
) {
    /** True when one more customer may be added to [currentCount] existing ones. */
    fun canAddCustomer(currentCount: Int): Boolean = maxCustomers == null || currentCount < maxCustomers

    companion object {
        const val FREE_MAX_CUSTOMERS = 20

        val FREE = Entitlements(LicenseTier.FREE, FREE_MAX_CUSTOMERS, fullReports = false, backupAndExcel = false, removeInvoiceBadge = false)
        val PRO = Entitlements(LicenseTier.PRO, null, fullReports = true, backupAndExcel = true, removeInvoiceBadge = true)

        fun of(tier: LicenseTier): Entitlements = if (tier == LicenseTier.PRO) PRO else FREE
    }
}

/** The fields of a license key (all signed by the seller). */
data class License(
    /** A short label the seller chose (an order number or a name); shown to the person. */
    val id: String,
    val tier: LicenseTier,
    /** Normalised device code, or null when the key works on any device. */
    val deviceCode: String?,
    val issuedEpochDay: Long,
    /** Last valid day, or null for a lifetime license. */
    val expiresEpochDay: Long?,
)

enum class LicenseProblem {
    /** This build has no public key, so no key can be checked. */
    NOT_CONFIGURED,

    /** The text is not a license key (wrong shape, not Base64, unreadable fields). */
    MALFORMED,

    /** The signature does not match: the key was altered or made with another private key. */
    BAD_SIGNATURE,

    /** A genuine signature, but for another product or format version. */
    WRONG_PRODUCT,

    /** The key was issued for another phone. */
    WRONG_DEVICE,

    /** The subscription ended. */
    EXPIRED,
}

sealed interface LicenseCheck {
    data class Valid(val license: License) : LicenseCheck

    /** [license] is filled only for [LicenseProblem.EXPIRED] and [LicenseProblem.WRONG_DEVICE] (a genuine key). */
    data class Invalid(val problem: LicenseProblem, val license: License? = null) : LicenseCheck
}

/** The result shown to the rest of the app. */
data class LicenseState(
    val entitlements: Entitlements,
    val license: License?,
    val problem: LicenseProblem?,
    val hasKey: Boolean,
) {
    val isPro: Boolean get() = entitlements.tier == LicenseTier.PRO

    companion object {
        val FREE = LicenseState(Entitlements.FREE, license = null, problem = null, hasKey = false)
    }
}
