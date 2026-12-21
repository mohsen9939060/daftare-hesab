package ir.daftarehesab.app.core.settings

import android.content.Context
import android.content.SharedPreferences
import ir.daftarehesab.app.ui.theme.ThemeId

/**
 * Tiny key-value store for user preferences, kept on the device only.
 * (The app language is stored by AppCompat itself, see [ir.daftarehesab.app.core.locale.AppLanguage].)
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** The theme the user picked, or null if they never picked one. */
    var themeId: ThemeId?
        get() = ThemeId.fromKey(prefs.getString(KEY_THEME, null))
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_THEME) else putString(KEY_THEME, value.key)
            }.apply()
        }

    /**
     * The user's own reminder message for one language (with {name} and {amount}), or null to use that
     * language's default text. Each language keeps its own text, so editing the English message never
     * changes the Persian or Kurdish one.
     */
    fun reminderTemplate(languageTag: String): String? =
        prefs.getString(KEY_REMINDER_TEMPLATE_PREFIX + languageTag, null)

    /** Saves the message for [languageTag]; null or blank removes it (the default text is used again). */
    fun setReminderTemplate(languageTag: String, value: String?) {
        prefs.edit().apply {
            if (value.isNullOrBlank()) remove(KEY_REMINDER_TEMPLATE_PREFIX + languageTag)
            else putString(KEY_REMINDER_TEMPLATE_PREFIX + languageTag, value)
        }.apply()
    }

    /** Business name printed on invoices. */
    var businessName: String
        get() = prefs.getString(KEY_BUSINESS_NAME, null).orEmpty()
        set(value) {
            prefs.edit().putString(KEY_BUSINESS_NAME, value.take(MAX_BUSINESS_TEXT)).apply()
        }

    /** Business phone number printed on invoices. */
    var businessPhone: String
        get() = prefs.getString(KEY_BUSINESS_PHONE, null).orEmpty()
        set(value) {
            prefs.edit().putString(KEY_BUSINESS_PHONE, value.take(MAX_BUSINESS_TEXT)).apply()
        }

    /** Country calling code (digits, without "+") added to local numbers that start with 0, for WhatsApp. */
    var countryCode: String
        get() = prefs.getString(KEY_COUNTRY_CODE, null) ?: DEFAULT_COUNTRY_CODE
        set(value) {
            val digits = value.filter { it in '0'..'9' }.take(4)
            prefs.edit().putString(KEY_COUNTRY_CODE, digits.ifEmpty { DEFAULT_COUNTRY_CODE }).apply()
        }

    /** Language tag last used by the app, so background work (notifications) can speak the same language. */
    var languageTag: String?
        get() = prefs.getString(KEY_LANGUAGE_TAG, null)
        set(value) {
            prefs.edit().apply { if (value == null) remove(KEY_LANGUAGE_TAG) else putString(KEY_LANGUAGE_TAG, value) }.apply()
        }

    /**
     * Everything a backup keeps from these settings: business name/phone, country code and the
     * reminder texts. (Theme and language are per-phone choices and stay out; the app lock is in its own file.)
     */
    fun backupValues(): Map<String, String> {
        val out = linkedMapOf<String, String>()
        prefs.getString(KEY_BUSINESS_NAME, null)?.let { out[KEY_BUSINESS_NAME] = it }
        prefs.getString(KEY_BUSINESS_PHONE, null)?.let { out[KEY_BUSINESS_PHONE] = it }
        prefs.getString(KEY_COUNTRY_CODE, null)?.let { out[KEY_COUNTRY_CODE] = it }
        for ((key, value) in prefs.all) {
            if (key.startsWith(KEY_REMINDER_TEMPLATE_PREFIX) && value is String) out[key] = value
        }
        return out
    }

    /** Replaces those settings with [values] from a backup. Unknown keys and odd values are ignored. */
    fun restoreValues(values: Map<String, String>) {
        val editor = prefs.edit()
        editor.remove(KEY_BUSINESS_NAME).remove(KEY_BUSINESS_PHONE).remove(KEY_COUNTRY_CODE)
        prefs.all.keys.filter { it.startsWith(KEY_REMINDER_TEMPLATE_PREFIX) }.forEach { editor.remove(it) }
        values[KEY_BUSINESS_NAME]?.let { editor.putString(KEY_BUSINESS_NAME, it.take(MAX_BUSINESS_TEXT)) }
        values[KEY_BUSINESS_PHONE]?.let { editor.putString(KEY_BUSINESS_PHONE, it.take(MAX_BUSINESS_TEXT)) }
        values[KEY_COUNTRY_CODE]?.let { code ->
            val digits = code.filter { it in '0'..'9' }.take(4)
            if (digits.isNotEmpty()) editor.putString(KEY_COUNTRY_CODE, digits)
        }
        for ((key, value) in values) {
            if (!key.startsWith(KEY_REMINDER_TEMPLATE_PREFIX)) continue
            val tag = key.removePrefix(KEY_REMINDER_TEMPLATE_PREFIX)
            if (tag.length in 2..12 && tag.all { it.isLetter() || it == '-' } && value.isNotBlank()) {
                editor.putString(key, value.take(MAX_TEMPLATE_TEXT))
            }
        }
        editor.commit()
    }

    companion object {
        const val DEFAULT_COUNTRY_CODE = "98"
        const val MAX_BUSINESS_TEXT = 80
        private const val MAX_TEMPLATE_TEXT = 1_000
        private const val KEY_BUSINESS_NAME = "business_name"
        private const val KEY_BUSINESS_PHONE = "business_phone"
        private const val FILE_NAME = "daftar_settings"
        private const val KEY_THEME = "theme_id"
        private const val KEY_REMINDER_TEMPLATE_PREFIX = "reminder_template_"
        private const val KEY_COUNTRY_CODE = "country_code"
        private const val KEY_LANGUAGE_TAG = "language_tag"
    }
}
