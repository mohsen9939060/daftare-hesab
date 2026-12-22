package ir.daftarehesab.app

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.locale.layoutDirection
import ir.daftarehesab.app.core.license.AppLicense
import ir.daftarehesab.app.core.license.LicenseStore
import ir.daftarehesab.app.core.security.AppLock
import ir.daftarehesab.app.core.security.LockStore
import ir.daftarehesab.app.core.settings.SettingsStore
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.backup.BackupFiles
import ir.daftarehesab.app.data.backup.BackupRepository
import ir.daftarehesab.app.data.db.AppDatabase
import ir.daftarehesab.app.reminder.PromiseScheduler
import ir.daftarehesab.app.ui.AppNavHost
import ir.daftarehesab.app.ui.lock.LockScreen
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.theme.Palettes
import ir.daftarehesab.app.ui.theme.ThemeId

/**
 * Single activity of the app. It extends AppCompatActivity (not ComponentActivity) because
 * AppCompat provides per-app language switching on Android 8-12. Screens live in [AppNavHost].
 */
class MainActivity : AppCompatActivity() {

    private lateinit var lockStore: LockStore
    private lateinit var licenseStore: LicenseStore

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val settings = SettingsStore(this)
        lockStore = LockStore(this)
        licenseStore = LicenseStore(this, BuildConfig.LICENSE_PUBLIC_KEY)
        AppLicense.refresh(licenseStore)
        // A fresh process starts locked when the lock is on; rotating or switching language does not lock.
        AppLock.start(lockStore.isEnabled)
        val database = AppDatabase.get(this)
        val repository = LedgerRepository(database)
        val invoiceRepository = InvoiceRepository(database)
        val backupFiles = BackupFiles(applicationContext, BackupRepository(database), settings, BuildConfig.VERSION_NAME)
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
                // While locked the app's own screens are not composed at all. Their rememberSaveable
                // state is kept by the holder, so unlocking returns to the same screen.
                val saveableHolder = rememberSaveableStateHolder()
                if (AppLock.locked && lockStore.isEnabled) {
                    LockScreen(
                        store = lockStore,
                        digitStyle = language.digitStyle,
                        onUnlocked = { AppLock.unlock() },
                    )
                } else {
                    saveableHolder.SaveableStateProvider("app") {
                        AppNavHost(
                            repository = repository,
                            invoiceRepository = invoiceRepository,
                            settings = settings,
                            lockStore = lockStore,
                            backupFiles = backupFiles,
                            licenseStore = licenseStore,
                            license = AppLicense.state,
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
        }
    }

    override fun onStart() {
        super.onStart()
        AppLicense.refresh(licenseStore) // a subscription may have ended while the app was away
        AppLock.onReturned(lockStore.isEnabled, lockStore.autoLockDelay, SystemClock.elapsedRealtime())
    }

    override fun onStop() {
        // A rotation or language change recreates the activity; that is not "leaving the app".
        if (!isChangingConfigurations) AppLock.onLeft(SystemClock.elapsedRealtime())
        super.onStop()
    }

    // With the lock on, hide the screen in the recent-apps overview (a blank card is shown instead).
    // The flag is only set while the app is not in front, so normal screenshots keep working.
    override fun onPause() {
        if (lockStore.isEnabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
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
