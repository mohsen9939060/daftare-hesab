package ir.daftarehesab.app.core.diag

import java.io.File

/**
 * Keeps only the most recent crash report, in the app's private storage. It never leaves the phone
 * unless the person shares it. Every function is safe to call when storage fails.
 */
class CrashStore(directory: File) {

    private val file = File(directory, FILE_NAME)

    fun save(report: String) {
        runCatching { file.writeText(report) }
    }

    /** The saved report, or null when there is none or it cannot be read. */
    fun read(): String? = runCatching { file.takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() } }.getOrNull()

    fun clear() {
        runCatching { file.delete() }
    }

    private companion object {
        const val FILE_NAME = "last_crash.txt"
    }
}
