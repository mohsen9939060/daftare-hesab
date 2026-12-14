package ir.daftarehesab.app.core.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import ir.daftarehesab.app.core.format.DigitStyle
import java.util.Locale

/**
 * Languages the app ships with. [tag] is the BCP-47 language tag.
 * Persian and Kurdish Sorani are right-to-left, English is left-to-right.
 * [digitStyle] decides how numbers are written (Persian digits, Arabic-Indic digits, or Latin).
 */
enum class AppLanguage(val tag: String, val isRtl: Boolean, val digitStyle: DigitStyle) {
    FA("fa", isRtl = true, digitStyle = DigitStyle.PERSIAN),
    EN("en", isRtl = false, digitStyle = DigitStyle.LATIN),
    CKB("ckb", isRtl = true, digitStyle = DigitStyle.ARABIC_INDIC);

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
