package ir.daftarehesab.app.data.backup

import android.content.Context
import android.net.Uri
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.image.LogoStore
import ir.daftarehesab.app.core.settings.SettingsStore
import ir.daftarehesab.app.export.xlsx.ExcelExport
import ir.daftarehesab.app.export.xlsx.ExcelLabels
import ir.daftarehesab.app.export.xlsx.XlsxWriter
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The file side of backup, restore and Excel export: where the person chose to save or open a file
 * (Android's file picker), nothing else on the phone is touched. All work runs off the main thread.
 * Errors: [BackupException] (file refused), [IOException] / [SecurityException] (file not readable or writable).
 */
class BackupFiles(
    private val context: Context,
    private val repository: BackupRepository,
    private val settings: SettingsStore,
    private val appVersion: String,
) {

    /** A suggested file name like "DaftareHesab-1405-09-30.json". */
    fun suggestedName(extension: String): String =
        "DaftareHesab-" + ExcelExport.dateText(JalaliDate.today().toEpochDay()).replace('/', '-') + "." + extension

    private suspend fun snapshot(): BackupData = repository.snapshot(
        appVersion = appVersion,
        settings = settings.backupValues(),
        logoPngBase64 = LogoStore.exportBase64(context),
    )

    /** Writes a backup to [uri]. The text is decoded again first, so a faulty backup is never saved. */
    suspend fun saveBackup(uri: Uri) = withContext(Dispatchers.IO) {
        val text = BackupCodec.encode(snapshot())
        BackupCodec.decode(text) // self-check: refuse to write something that could not be restored
        writeBytes(uri, text.toByteArray(Charsets.UTF_8))
    }

    /** Writes the Excel file to [uri]. */
    suspend fun saveExcel(uri: Uri, labels: ExcelLabels, rightToLeft: Boolean) = withContext(Dispatchers.IO) {
        val sheets = ExcelExport.sheets(snapshot(), labels)
        val bytes = ByteArrayOutputStream().also { XlsxWriter.write(sheets, rightToLeft, it) }.toByteArray()
        writeBytes(uri, bytes)
    }

    /** Reads and fully checks the backup at [uri]; the database is not touched. */
    suspend fun readBackup(uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("cannot open")
        val bytes = input.use { stream ->
            val limit = BackupCodec.MAX_FILE_BYTES
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                out.write(buffer, 0, n)
                if (out.size() > limit) throw BackupException(BackupProblem.TOO_BIG, "file")
            }
            out.toByteArray()
        }
        var text = bytes.toString(Charsets.UTF_8)
        if (text.startsWith("\uFEFF")) text = text.substring(1)
        BackupCodec.decode(text)
    }

    /** Replaces all data with [data] (already checked by [readBackup]), then the settings and logo. */
    suspend fun restore(data: BackupData) = withContext(Dispatchers.IO) {
        repository.replaceAll(data)
        settings.restoreValues(data.settings)
        LogoStore.importBase64(context, data.logoPngBase64)
    }

    private fun writeBytes(uri: Uri, bytes: ByteArray) {
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("cannot open")
        output.use { it.write(bytes) }
    }
}
