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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.locale.layoutDirection
import ir.daftarehesab.app.core.settings.SettingsStore
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.domain.SortOrder
import ir.daftarehesab.app.ui.customers.CustomerFormScreen
import ir.daftarehesab.app.ui.customers.CustomersScreen
import ir.daftarehesab.app.ui.diagnostics.DiagnosticsScreen
import ir.daftarehesab.app.ui.settings.SettingsScreen
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.theme.Palettes
import ir.daftarehesab.app.ui.theme.ThemeId

/** The screens of the app. Back goes: form -> customers, settings -> customers, diagnostics -> settings. */
private enum class Screen { CUSTOMERS, CUSTOMER_FORM, SETTINGS, DIAGNOSTICS }

/**
 * Single activity of the app. It extends AppCompatActivity (not ComponentActivity) because
 * AppCompat provides per-app language switching on Android 8-12.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val settings = SettingsStore(this)
        val repository = LedgerRepository(AppDatabase.get(this))
        val initialTheme = settings.themeId ?: defaultThemeForSystem()
        // The language is applied by AppCompat before onCreate, so resources already match it.
        val language = AppLanguage.fromLocale(resources.configuration.locales[0])

        // Avoid a white flash before Compose draws the first frame.
        window.setBackgroundDrawable(ColorDrawable(Palettes.of(initialTheme).background.toArgb()))

        setContent {
            var themeId by remember { mutableStateOf(initialTheme) }
            var screen by rememberSaveable { mutableStateOf(Screen.CUSTOMERS) }
            var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
            var query by rememberSaveable { mutableStateOf("") }
            var sortOrder by rememberSaveable { mutableStateOf(SortOrder.HIGHEST_DEBT) }
            DaftarTheme(themeId = themeId, layoutDirection = language.layoutDirection) {
                when (screen) {
                    Screen.CUSTOMERS -> CustomersScreen(
                        repository = repository,
                        digitStyle = language.digitStyle,
                        query = query,
                        onQueryChange = { query = it },
                        sortOrder = sortOrder,
                        onSortChange = { sortOrder = it },
                        onAddCustomer = {
                            editingId = null
                            screen = Screen.CUSTOMER_FORM
                        },
                        onOpenCustomer = { id ->
                            editingId = id
                            screen = Screen.CUSTOMER_FORM
                        },
                        onOpenSettings = { screen = Screen.SETTINGS },
                    )
                    Screen.CUSTOMER_FORM -> CustomerFormScreen(
                        repository = repository,
                        customerId = editingId,
                        onDone = { screen = Screen.CUSTOMERS },
                        onBack = { screen = Screen.CUSTOMERS },
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        selectedTheme = themeId,
                        onThemeSelected = { picked ->
                            themeId = picked
                            settings.themeId = picked
                            window.setBackgroundDrawable(
                                ColorDrawable(Palettes.of(picked).background.toArgb()),
                            )
                        },
                        selectedLanguage = language,
                        onLanguageSelected = { picked ->
                            if (picked != language) AppLanguage.apply(picked)
                        },
                        versionName = BuildConfig.VERSION_NAME,
                        onOpenDiagnostics = { screen = Screen.DIAGNOSTICS },
                        onBack = { screen = Screen.CUSTOMERS },
                    )
                    Screen.DIAGNOSTICS -> DiagnosticsScreen(
                        digitStyle = language.digitStyle,
                        onBack = { screen = Screen.SETTINGS },
                    )
                }
            }
        }
    }

    /** First launch: follow the phone's light/dark mode until the user chooses a theme. */
    private fun defaultThemeForSystem(): ThemeId {
        val nightBits = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightBits == Configuration.UI_MODE_NIGHT_YES) ThemeId.DEFAULT_DARK else ThemeId.DEFAULT_LIGHT
    }
}
