package ir.daftarehesab.app.ui.theme

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HslTest {

    /** Compares two ARGB ints channel by channel, allowing +-1 for rounding. */
    private fun assertArgbNear(expected: Int, actual: Int) {
        for (shift in listOf(24, 16, 8, 0)) {
            val e = (expected shr shift) and 0xFF
            val a = (actual shr shift) and 0xFF
            assertTrue("channel@$shift expected $e but was $a", abs(e - a) <= 1)
        }
    }

    @Test
    fun primaryColorsConvertCorrectly() {
        assertArgbNear(0xFFFF0000.toInt(), hsl(0, 100, 50).toArgb())
        assertArgbNear(0xFF00FF00.toInt(), hsl(120, 100, 50).toArgb())
        assertArgbNear(0xFF0000FF.toInt(), hsl(240, 100, 50).toArgb())
    }

    @Test
    fun grayscaleAndExtremes() {
        assertEquals(0xFFFFFFFF.toInt(), hsl(0, 0, 100).toArgb())
        assertEquals(0xFF000000.toInt(), hsl(0, 0, 0).toArgb())
        assertArgbNear(0xFF808080.toInt(), hsl(200, 0, 50).toArgb())
    }

    @Test
    fun secondaryColors() {
        assertArgbNear(0xFFFFFF00.toInt(), hsl(60, 100, 50).toArgb())
        assertArgbNear(0xFF00FFFF.toInt(), hsl(180, 100, 50).toArgb())
        assertArgbNear(0xFFFF00FF.toInt(), hsl(300, 100, 50).toArgb())
        assertArgbNear(0xFF808000.toInt(), hsl(60, 100, 25).toArgb())
    }

    @Test
    fun hueWrapsAround() {
        assertEquals(hsl(0, 100, 50).toArgb(), hsl(360, 100, 50).toArgb())
        assertEquals(hsl(10, 60, 40).toArgb(), hsl(370, 60, 40).toArgb())
    }

    @Test
    fun alphaIsAlwaysOpaque() {
        assertEquals(0xFF, hsl(123, 45, 67).toArgb() ushr 24)
    }
}
