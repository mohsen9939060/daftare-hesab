package ir.daftarehesab.app

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.locale.layoutDirection
import ir.daftarehesab.app.core.settings.SettingsStore
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.reminder.PromiseScheduler
import ir.daftarehesab.app.ui.AppNavHost
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.theme.Palettes
import ir.daftarehesab.app.ui.theme.ThemeId

/**
 * Single activity of the app. It extends AppCompatActivity (not ComponentActivity) because
 * AppCompat provides per-app language switching on Android 8-12. Screens live in [AppNavHost].
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val settings = SettingsStore(this)
        val database = AppDatabase.get(this)
        val repository = LedgerRepository(database)
        val invoiceRepository = InvoiceRepository(database)
        val initialTheme = settings.themeId ?: defaultThemeForSystem()
        // The language is applied by AppCompat before onCreate, so resources already match it.
        val language = AppLanguage.fromLocale(resources.configuration.locales[0])

        // Background notifications must speak the language the person chose, so remember it.
        settings.languageTag = language.tag
        PromiseScheduler.schedule(applicationContext)
        val openCustomerId = intent?.getLongExtra(EXTRA_CUSTOMER_ID, -1L)?.takeIf { it > 0 }

        // Avoid a white flash before Compose draws the first frame.
        window.setBackgroundDrawable(ColorDrawable(Palettes.of(initialTheme).background.toArgb()))

        setContent {
            var themeId by remember { mutableStateOf(initialTheme) }
            DaftarTheme(themeId = themeId, layoutDirection = language.layoutDirection) {
                AppNavHost(
                    repository = repository,
                    invoiceRepository = invoiceRepository,
                    settings = settings,
                    initialCustomerId = openCustomerId,
                    selectedTheme = themeId,
                    onThemeSelected = { picked ->
                        themeId = picked
                        settings.themeId = picked
                        window.setBackgroundDrawable(ColorDrawable(Palettes.of(picked).background.toArgb()))
                    },
                    language = language,
                    onLanguageSelected = { picked ->
                        if (picked != language) AppLanguage.apply(picked)
                    },
                    versionName = BuildConfig.VERSION_NAME,
                )
            }
        }
    }

    companion object {
        /** Intent extra used by notifications to open a customer's page. */
        const val EXTRA_CUSTOMER_ID = "ir.daftarehesab.app.CUSTOMER_ID"
    }

    /** First launch: follow the phone's light/dark mode until the user chooses a theme. */
    private fun defaultThemeForSystem(): ThemeId {
        val nightBits = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightBits == Configuration.UI_MODE_NIGHT_YES) ThemeId.DEFAULT_DARK else ThemeId.DEFAULT_LIGHT
    }
}
