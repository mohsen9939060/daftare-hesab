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
import ir.daftarehesab.app.ui.diagnostics.DiagnosticsScreen
import ir.daftarehesab.app.ui.home.HomeScreen
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.theme.Palettes
import ir.daftarehesab.app.ui.theme.ThemeId

/** The screens of the app (a navigation library is added when there are more of them). */
private enum class Screen { HOME, DIAGNOSTICS }

/**
 * Single activity of the app. It extends AppCompatActivity (not ComponentActivity) because
 * AppCompat provides per-app language switching on Android 8-12.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val settings = SettingsStore(this)
        val initialTheme = settings.themeId ?: defaultThemeForSystem()
        // The language is applied by AppCompat before onCreate, so resources already match it.
        val language = AppLanguage.fromLocale(resources.configuration.locales[0])

        // Avoid a white flash before Compose draws the first frame.
        window.setBackgroundDrawable(ColorDrawable(Palettes.of(initialTheme).background.toArgb()))

        setContent {
            var themeId by remember { mutableStateOf(initialTheme) }
            var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
            DaftarTheme(themeId = themeId, layoutDirection = language.layoutDirection) {
                when (screen) {
                    Screen.HOME -> HomeScreen(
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
                    )
                    Screen.DIAGNOSTICS -> DiagnosticsScreen(
                        digitStyle = language.digitStyle,
                        onBack = { screen = Screen.HOME },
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
