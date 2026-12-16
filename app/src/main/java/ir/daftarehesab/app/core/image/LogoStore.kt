package ir.daftarehesab.app.core.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Keeps the business logo as one small PNG inside the app's private storage. The picked photo is
 * shrunk (longest side 512 px) so invoices stay light, and nothing else on the phone is touched.
 */
object LogoStore {

    private const val FILE_NAME = "business_logo.png"
    private const val MAX_SIDE = 512

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = file(context).exists()

    fun load(context: Context): Bitmap? =
        if (exists(context)) BitmapFactory.decodeFile(file(context).absolutePath) else null

    fun delete(context: Context) {
        file(context).delete()
    }

    /** Copies the picked image into the app. Returns false if it cannot be read. Call off the main thread. */
    fun import(context: Context, uri: Uri): Boolean {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return false
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE * 2) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return false

            val scale = MAX_SIDE / max(decoded.width, decoded.height).toFloat()
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).roundToInt().coerceAtLeast(1),
                    (decoded.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }

            val target = file(context)
            val temp = File(target.parentFile, "$FILE_NAME.tmp")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (target.exists()) target.delete()
            temp.renameTo(target)
        } catch (e: IOException) {
            false
        } catch (e: SecurityException) {
            false
        } catch (e: OutOfMemoryError) {
            false
        }
    }
}
