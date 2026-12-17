package ir.daftarehesab.app.export

import android.graphics.Bitmap

/** One line of the totals block, for example "Amount due: 650,000 Toman". */
data class SummaryLine(val text: String, val emphasized: Boolean = false)

/**
 * Everything that is printed on an invoice, already translated and formatted (digits, dates, amounts)
 * in the language of the person. The renderer only draws it; it knows nothing about money or languages.
 *
 * @property isRtl true for Persian and Kurdish: columns run right to left and text is right aligned
 * @property headers the five table headers: number, item, quantity, unit price, total
 * @property rows one list of five texts per invoice line
 */
class InvoiceDocument(
    val isRtl: Boolean,
    val businessName: String,
    val businessPhone: String?,
    val logo: Bitmap?,
    val title: String,
    val numberLine: String,
    val dateLine: String,
    val customerLine: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summary: List<SummaryLine>,
    val note: String?,
    val badge: String?,
)

/** Page size and table proportions. Units are PDF points (1/72 inch); A5 = 148 x 210 mm. */
object InvoicePageSpec {
    const val PAGE_WIDTH = 420f
    const val PAGE_HEIGHT = 595f
    const val MARGIN = 28f

    /** Width of the five table columns as fractions of the content width (they add up to 1). */
    val COLUMN_FRACTIONS = floatArrayOf(0.08f, 0.36f, 0.12f, 0.22f, 0.22f)
}

/** Where each table column is drawn. Pure Kotlin so it can be unit-tested. */
object TableGeometry {

    /** A column from [left] to [right]. */
    data class Column(val left: Float, val right: Float) {
        val width: Float get() = right - left
    }

    /**
     * Splits the content area [contentLeft]..[contentLeft + contentWidth] into columns by [fractions].
     * Columns are listed in reading order: for [rtl] the first column is at the right edge.
     */
    fun columns(contentLeft: Float, contentWidth: Float, fractions: FloatArray, rtl: Boolean): List<Column> {
        val result = mutableListOf<Column>()
        var cursor = 0f
        for (fraction in fractions) {
            val start = cursor * contentWidth
            val end = (cursor + fraction) * contentWidth
            cursor += fraction
            result += if (rtl) {
                Column(contentLeft + contentWidth - end, contentLeft + contentWidth - start)
            } else {
                Column(contentLeft + start, contentLeft + end)
            }
        }
        return result
    }
}
