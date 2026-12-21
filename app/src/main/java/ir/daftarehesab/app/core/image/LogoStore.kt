package ir.daftarehesab.app.core.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Keeps the business logo as one small PNG inside the app's private storage. The picked photo is
 * rotated as its camera recorded (EXIF), shrunk (longest side 512 px) so invoices stay light, and
 * nothing else on the phone is touched.
 */
object LogoStore {

    private const val FILE_NAME = "business_logo.png"
    const val MAX_SIDE = 512
    private const val MAX_BACKUP_BYTES = 2_000_000L

    /** How a camera photo must be turned to look upright. [mirror] is applied after the rotation. */
    data class Orientation(val degrees: Int, val mirror: Boolean)

    /** Largest power-of-two shrink that still leaves the picture at least [maxSide] pixels on its longest side. */
    fun sampleSize(width: Int, height: Int, maxSide: Int = MAX_SIDE * 2): Int {
        var sample = 1
        while (max(width, height) / (sample * 2) >= maxSide) sample *= 2
        return sample
    }

    /** Translates the EXIF orientation number (1..8) into a rotation and an optional mirror. */
    fun orientationOf(exif: Int): Orientation = when (exif) {
        2 -> Orientation(0, mirror = true)
        3 -> Orientation(180, mirror = false)
        4 -> Orientation(180, mirror = true)
        5 -> Orientation(90, mirror = true)
        6 -> Orientation(90, mirror = false)
        7 -> Orientation(270, mirror = true)
        8 -> Orientation(270, mirror = false)
        else -> Orientation(0, mirror = false)
    }

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean = file(context).exists()

    fun load(context: Context): Bitmap? =
        if (exists(context)) BitmapFactory.decodeFile(file(context).absolutePath) else null

    /** The logo as Base64 text for a backup, or null when there is none. */
    fun exportBase64(context: Context): String? {
        val f = file(context)
        if (!f.exists() || f.length() > MAX_BACKUP_BYTES) return null
        return try {
            java.util.Base64.getEncoder().encodeToString(f.readBytes())
        } catch (e: IOException) {
            null
        }
    }

    /**
     * Puts a logo from a backup in place of the current one (null removes it). The bytes are checked to be
     * a real, reasonably sized picture first; a bad logo is simply skipped and never blocks a restore.
     */
    fun importBase64(context: Context, base64: String?): Boolean {
        if (base64.isNullOrEmpty()) {
            delete(context)
            return true
        }
        return try {
            val bytes = java.util.Base64.getDecoder().decode(base64)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth !in 1..MAX_SIDE * 4 || bounds.outHeight !in 1..MAX_SIDE * 4) return false
            val target = file(context)
            val temp = File(target.parentFile, "$FILE_NAME.tmp")
            temp.writeBytes(bytes)
            if (target.exists()) target.delete()
            temp.renameTo(target)
        } catch (e: IllegalArgumentException) {
            false
        } catch (e: IOException) {
            false
        }
    }

    fun delete(context: Context) {
        file(context).delete()
    }

    /** Copies the picked image into the app. Returns false if it cannot be read. Call off the main thread. */
    fun import(context: Context, uri: Uri): Boolean {
        return try {
            val resolver = context.contentResolver

            // Step 1: read only the size. With inJustDecodeBounds the decoder returns NO bitmap by design,
            // so its return value must not be used to judge success; the size in `bounds` is the result.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val sizeStream = resolver.openInputStream(uri) ?: return false
            sizeStream.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            // Step 2: read the camera's orientation (not every format has one).
            val exif = try {
                resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) } ?: 1
            } catch (e: IOException) {
                1
            }

            // Step 3: decode a reduced copy.
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return false

            // Step 4: turn it upright, then shrink to the logo size.
            val orientation = orientationOf(exif)
            val upright = if (orientation.degrees != 0 || orientation.mirror) {
                val matrix = Matrix()
                if (orientation.degrees != 0) matrix.postRotate(orientation.degrees.toFloat())
                if (orientation.mirror) matrix.postScale(-1f, 1f)
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } else {
                decoded
            }
            val scale = MAX_SIDE / max(upright.width, upright.height).toFloat()
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    upright,
                    (upright.width * scale).roundToInt().coerceAtLeast(1),
                    (upright.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                upright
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
        } catch (e: IllegalArgumentException) {
            false
        } catch (e: OutOfMemoryError) {
            false
        }
    }
}
