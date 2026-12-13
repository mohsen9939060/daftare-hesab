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

    private companion object {
        const val FILE_NAME = "daftar_settings"
        const val KEY_THEME = "theme_id"
    }
}
