package ir.daftarehesab.app

import android.app.Application
import android.os.Build
import ir.daftarehesab.app.core.diag.CrashReport
import ir.daftarehesab.app.core.diag.CrashStore
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

/** Process entry point. It only installs the crash recorder, so screens and workers are both covered. */
class DaftarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val store = CrashStore(filesDir)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Recording must never replace the original crash with a second one.
            runCatching {
                val environment = CrashReport.Environment(
                    appVersion = BuildConfig.VERSION_NAME,
                    androidRelease = Build.VERSION.RELEASE,
                    sdk = Build.VERSION.SDK_INT,
                    device = "${Build.MANUFACTURER} ${Build.MODEL}",
                    time = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString(),
                )
                store.save(CrashReport.build(environment, error))
            }
            // Let Android handle the crash as usual (close the app and show its dialog).
            previous?.uncaughtException(thread, error)
        }
    }
}
