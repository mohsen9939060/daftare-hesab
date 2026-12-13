package ir.daftarehesab.app.ui.theme

import kotlin.math.pow

/** WCAG 2.x contrast helpers. Used by unit tests to guard readability of every theme. */
object Contrast {

    /** Relative luminance of an opaque ARGB color. */
    fun luminance(argb: Int): Double {
        val r = linear((argb shr 16) and 0xFF)
        val g = linear((argb shr 8) and 0xFF)
        val b = linear(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /** Contrast ratio between two colors, from 1.0 (identical) to 21.0 (black on white). */
    fun ratio(a: Hsl, b: Hsl): Double {
        val la = luminance(a.toArgb())
        val lb = luminance(b.toArgb())
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun linear(channel: Int): Double {
        val c = channel / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
}
