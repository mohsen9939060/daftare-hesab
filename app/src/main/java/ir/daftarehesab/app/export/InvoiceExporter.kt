package ir.daftarehesab.app.export

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/**
 * Writes invoices into the app's cache folder and hands them to other apps (WhatsApp, Telegram,
 * messages, mail, "save to files"...) through the system share sheet. The files are shared with a
 * temporary permission through [FileProvider]; the app needs no storage permission.
 */
object InvoiceExporter {

    private const val FOLDER = "invoices"
    private const val PNG_SCALE = 3f
    private const val MAX_AGE_MILLIS = 24L * 60 * 60 * 1000

    enum class Kind(val extension: String, val mime: String) {
        PNG("png", "image/png"),
        PDF("pdf", "application/pdf"),
    }

    /** Creates the file for [document]; returns null if it could not be written. Call off the main thread. */
    fun export(context: Context, document: InvoiceDocument, kind: Kind, invoiceNumber: Int): File? {
        return try {
            val folder = File(context.cacheDir, FOLDER).apply { mkdirs() }
            cleanOld(folder)
            val file = File(folder, "invoice-$invoiceNumber.${kind.extension}")
            val renderer = InvoiceRenderer(context, document)
            when (kind) {
                Kind.PNG -> {
                    val bitmap = renderer.renderPng(PNG_SCALE)
                    try {
                        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    } finally {
                        bitmap.recycle()
                    }
                }
                Kind.PDF -> file.outputStream().use { renderer.renderPdf(it) }
            }
            file.takeIf { it.length() > 0 }
        } catch (e: IOException) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** Opens the share sheet for [file]. Returns false if no app can receive it. */
    fun share(context: Context, file: File, kind: Kind, chooserTitle: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND)
                .setType(kind.mime)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri(file.name, uri)
            context.startActivity(Intent.createChooser(send, chooserTitle))
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /** Removes exported invoices older than a day so the cache does not grow. */
    private fun cleanOld(folder: File) {
        val limit = System.currentTimeMillis() - MAX_AGE_MILLIS
        folder.listFiles()?.filter { it.lastModified() < limit }?.forEach { it.delete() }
    }
}
