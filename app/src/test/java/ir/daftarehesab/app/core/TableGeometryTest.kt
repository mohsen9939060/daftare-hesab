package ir.daftarehesab.app.core

import ir.daftarehesab.app.export.InvoicePageSpec
import ir.daftarehesab.app.export.TableGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TableGeometryTest {

    private val fractions = floatArrayOf(0.25f, 0.5f, 0.25f)

    @Test
    fun leftToRightColumnsStartAtTheLeftEdge() {
        val cols = TableGeometry.columns(10f, 400f, fractions, rtl = false)
        assertEquals(10f, cols[0].left, 0.001f)
        assertEquals(110f, cols[0].right, 0.001f)
        assertEquals(110f, cols[1].left, 0.001f)
        assertEquals(310f, cols[1].right, 0.001f)
        assertEquals(410f, cols[2].right, 0.001f)
    }

    @Test
    fun rightToLeftColumnsStartAtTheRightEdge() {
        val cols = TableGeometry.columns(10f, 400f, fractions, rtl = true)
        assertEquals(410f, cols[0].right, 0.001f)
        assertEquals(310f, cols[0].left, 0.001f)
        assertEquals(310f, cols[1].right, 0.001f)
        assertEquals(110f, cols[1].left, 0.001f)
        assertEquals(10f, cols[2].left, 0.001f)
    }

    @Test
    fun columnsTileTheWholeWidthWithoutGaps() {
        for (rtl in listOf(false, true)) {
            val cols = TableGeometry.columns(28f, 364f, InvoicePageSpec.COLUMN_FRACTIONS, rtl)
            assertEquals(5, cols.size)
            assertEquals(364f, cols.sumOf { it.width.toDouble() }.toFloat(), 0.01f)
            val sorted = cols.sortedBy { it.left }
            assertEquals(28f, sorted.first().left, 0.01f)
            assertEquals(28f + 364f, sorted.last().right, 0.01f)
            sorted.zipWithNext().forEach { (a, b) -> assertEquals(a.right, b.left, 0.01f) }
        }
    }

    @Test
    fun fractionsAddUpToOne() {
        assertEquals(1f, InvoicePageSpec.COLUMN_FRACTIONS.sum(), 0.0001f)
        assertTrue(InvoicePageSpec.PAGE_WIDTH > 2 * InvoicePageSpec.MARGIN)
    }
}
