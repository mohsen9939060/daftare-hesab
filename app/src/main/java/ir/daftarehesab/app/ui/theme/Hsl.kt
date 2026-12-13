package ir.daftarehesab.app.ui.theme

import kotlin.math.abs
import kotlin.math.floor

/**
 * A color expressed as hue / saturation / lightness. Pure Kotlin (no Compose or Android
 * dependency) so it can be unit-tested on the JVM.
 *
 * @property hue degrees, 0..360
 * @property saturation fraction, 0..1
 * @property lightness fraction, 0..1
 */
data class Hsl(val hue: Double, val saturation: Double, val lightness: Double) {

    /** Converts to an opaque ARGB integer (0xFFRRGGBB). */
    fun toArgb(): Int {
        val chroma = (1.0 - abs(2.0 * lightness - 1.0)) * saturation
        val sector = ((hue % 360.0) + 360.0) % 360.0 / 60.0
        val x = chroma * (1.0 - abs(sector % 2.0 - 1.0))
        val (r1, g1, b1) = when (sector.toInt()) {
            0 -> Triple(chroma, x, 0.0)
            1 -> Triple(x, chroma, 0.0)
            2 -> Triple(0.0, chroma, x)
            3 -> Triple(0.0, x, chroma)
            4 -> Triple(x, 0.0, chroma)
            else -> Triple(chroma, 0.0, x)
        }
        val m = lightness - chroma / 2.0
        val r = channel(r1 + m)
        val g = channel(g1 + m)
        val b = channel(b1 + m)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun channel(value: Double): Int =
        floor(value * 255.0 + 0.5).toInt().coerceIn(0, 255)
}

/** Short constructor using CSS-like units: hue in degrees, saturation and lightness in percent. */
fun hsl(hue: Int, saturationPercent: Int, lightnessPercent: Int): Hsl =
    Hsl(hue.toDouble(), saturationPercent / 100.0, lightnessPercent / 100.0)
