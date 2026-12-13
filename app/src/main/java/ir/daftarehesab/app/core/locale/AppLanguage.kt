package ir.daftarehesab.app.core.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Languages the app ships with. [tag] is the BCP-47 language tag.
 * Persian and Kurdish Sorani are right-to-left, English is left-to-right.
 */
enum class AppLanguage(val tag: String, val isRtl: Boolean) {
    FA("fa", isRtl = true),
    EN("en", isRtl = false),
    CKB("ckb", isRtl = true);

    companion object {
        /** Resources in `values/` are Persian, so Persian is the fallback for unknown locales. */
        val DEFAULT = FA

        /** Finds the supported language for [locale]; unsupported locales fall back to [DEFAULT]. */
        fun fromLocale(locale: Locale?): AppLanguage =
            AppLanguage.entries.firstOrNull { it.tag.equals(locale?.language, ignoreCase = true) } ?: DEFAULT

        /**
         * Switches the app language. AppCompat stores the choice, recreates the activity, and
         * (on Android 13+) syncs it with the system per-app language settings.
         */
        fun apply(language: AppLanguage) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }
}
