package ir.daftarehesab.app.reminder

import android.content.Context
import android.content.res.Configuration
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.settings.SettingsStore
import java.util.Locale

/**
 * Background work has no activity, so it would otherwise use the phone's system language instead of
 * the app language the user picked. This builds a context (and digit style) in the app language.
 */
object LocalizedContext {

    fun language(context: Context): AppLanguage {
        val tag = SettingsStore(context).languageTag
        val saved = AppLanguage.entries.firstOrNull { it.tag == tag }
        return saved ?: AppLanguage.fromLocale(context.resources.configuration.locales[0])
    }

    fun of(context: Context, language: AppLanguage = language(context)): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(language.tag))
        return context.createConfigurationContext(config)
    }
}
