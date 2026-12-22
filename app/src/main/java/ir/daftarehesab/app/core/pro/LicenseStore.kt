package ir.daftarehesab.app.core.pro

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import java.time.LocalDate

/**
 * Keeps the pasted license key on the phone and answers "what may this person do now?".
 * The key is checked again every time (a few milliseconds), never trusted from a stored flag.
 * Own preferences file, so a backup never carries a license to another phone (it is device-bound anyway).
 *
 * @param publicKeyBase64 the seller's public key from the build; blank means this build cannot check keys
 */
class LicenseStore(context: Context, private val publicKeyBase64: String) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    val isConfigured: Boolean get() = publicKeyBase64.isNotBlank()

    /** This phone's short code, shown on the license screen for the seller. */
    val deviceCode: String by lazy {
        val id = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        DeviceCode.fromAndroidId(id.ifEmpty { "unknown" })
    }

    /** The saved key text, or null. */
    fun savedKey(): String? = prefs.getString(KEY_LICENSE, null)

    /** Today, but never earlier than the latest day seen before, so a rolled-back clock cannot revive a subscription. */
    private fun today(): Long {
        val seen = prefs.getLong(KEY_LAST_DAY, 0L)
        val today = LicenseVerifier.effectiveToday(LocalDate.now().toEpochDay(), seen)
        if (today > seen) prefs.edit().putLong(KEY_LAST_DAY, today).apply()
        return today
    }

    /** What this person is entitled to right now. */
    fun evaluate(): LicenseState {
        val key = savedKey()
        if (key == null) {
            return LicenseState.FREE.copy(problem = if (isConfigured) null else LicenseProblem.NOT_CONFIGURED)
        }
        return when (val result = LicenseVerifier.verify(key, publicKeyBase64, deviceCode, today())) {
            is LicenseCheck.Valid -> LicenseState(Entitlements.of(result.license.tier), result.license, problem = null, hasKey = true)
            is LicenseCheck.Invalid -> LicenseState(Entitlements.FREE, result.license, result.problem, hasKey = true)
        }
    }

    /** Checks [key]; only a valid key is saved. */
    fun activate(key: String): LicenseCheck {
        val result = LicenseVerifier.verify(key, publicKeyBase64, deviceCode, today())
        if (result is LicenseCheck.Valid) {
            prefs.edit().putString(KEY_LICENSE, key.filter { !it.isWhitespace() }).commit()
        }
        return result
    }

    /** Forgets the key (the phone goes back to the free version). */
    fun remove() {
        prefs.edit().remove(KEY_LICENSE).commit()
    }

    private companion object {
        const val FILE_NAME = "daftar_license"
        const val KEY_LICENSE = "license_key"
        const val KEY_LAST_DAY = "last_seen_day"
    }
}
