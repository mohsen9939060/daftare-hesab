package ir.daftarehesab.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import ir.daftarehesab.app.R
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws an [InvoiceDocument] with Android's own text engine, so Persian/Kurdish letters join correctly
 * and right-to-left text and numbers are laid out properly. The same drawing code produces a PNG
 * (one tall page) and a PDF (A5 pages). Call from a background thread.
 */
class InvoiceRenderer(context: Context, private val doc: InvoiceDocument) {

    private val regularFace: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
    private val boldFace: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
    private val direction = if (doc.isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR

    /** A single image as wide as an A5 page and as tall as the content needs. [scale] 3 = about 216 dpi. */
    fun renderPng(scale: Float): Bitmap {
        val height = Painter(Canvas(), pageHeight = null, newPage = null).paint()
        val bitmap = Bitmap.createBitmap(
            (InvoicePageSpec.PAGE_WIDTH * scale).roundToInt(),
            (height * scale).roundToInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        Painter(canvas, pageHeight = null, newPage = null).paint()
        return bitmap
    }

    /** A PDF made of A5 pages; long invoices continue on the next page with the table header repeated. */
    fun renderPdf(out: OutputStream) {
        val pdf = PdfDocument()
        try {
            var number = 1
            fun newInfo() = PdfDocument.PageInfo.Builder(
                InvoicePageSpec.PAGE_WIDTH.roundToInt(),
                InvoicePageSpec.PAGE_HEIGHT.roundToInt(),
                number,
            ).create()

            var page = pdf.startPage(newInfo())
            Painter(
                page.canvas,
                pageHeight = InvoicePageSpec.PAGE_HEIGHT,
                newPage = {
                    pdf.finishPage(page)
                    number++
                    page = pdf.startPage(newInfo())
                    page.canvas
                },
            ).paint()
            pdf.finishPage(page)
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    private fun textPaint(sizePt: Float, bold: Boolean = false, color: Int = INK): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (bold) boldFace else regularFace
            textSize = sizePt
            this.color = color
        }

    private fun layout(text: String, paint: TextPaint, width: Float, align: Layout.Alignment): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.roundToInt().coerceAtLeast(1))
            .setAlignment(align)
            .setTextDirection(direction)
            .setLineSpacing(0f, 1.2f)
            .setIncludePad(false)
            .build()

    /** One drawing pass. [pageHeight] == null means one endless page; [newPage] switches to the next PDF page. */
    private inner class Painter(
        private var canvas: Canvas,
        private val pageHeight: Float?,
        private val newPage: (() -> Canvas)?,
    ) {
        private var y = InvoicePageSpec.MARGIN
        private val left = InvoicePageSpec.MARGIN
        private val width = InvoicePageSpec.PAGE_WIDTH - 2 * InvoicePageSpec.MARGIN
        private val right = left + width
        private val columns = TableGeometry.columns(left, width, InvoicePageSpec.COLUMN_FRACTIONS, doc.isRtl)
        private val linePaint = Paint().apply { color = RULE; strokeWidth = 0.6f }
        private val fillPaint = Paint().apply { color = HEADER_FILL }

        /** Draws everything and returns the total height used. */
        fun paint(): Float {
            canvas.drawColor(Color.WHITE)
            drawBusiness()
            drawTitleBlock()
            drawTableHeader()
            doc.rows.forEach { drawRow(it) }
            y += 10f
            drawSummary()
            drawNote()
            drawBadge()
            return y + InvoicePageSpec.MARGIN
        }

        private fun ensureSpace(needed: Float, repeatTableHeader: Boolean = false) {
            val limit = pageHeight ?: return
            if (y + needed <= limit - InvoicePageSpec.MARGIN) return
            val next = newPage ?: return
            canvas = next()
            canvas.drawColor(Color.WHITE)
            y = InvoicePageSpec.MARGIN
            if (repeatTableHeader) drawTableHeader()
        }

        private fun draw(layout: StaticLayout, x: Float, top: Float) {
            canvas.save()
            canvas.translate(x, top)
            layout.draw(canvas)
            canvas.restore()
        }

        private fun rule() {
            canvas.drawLine(left, y, right, y, linePaint)
        }

        private fun drawBusiness() {
            val logoSize = 48f
            val gap = 10f
            val logo = doc.logo
            val textWidth = if (logo != null) width - logoSize - gap else width
            val textLeft = if (logo != null && !doc.isRtl) left + logoSize + gap else left

            val name = doc.businessName.takeIf { it.isNotBlank() }
                ?.let { layout(it, textPaint(14f, bold = true, color = ACCENT), textWidth, Layout.Alignment.ALIGN_NORMAL) }
            val phone = doc.businessPhone?.takeIf { it.isNotBlank() }
                ?.let { layout(it, textPaint(10f, color = MUTED), textWidth, Layout.Alignment.ALIGN_NORMAL) }
            val textHeight = (name?.height ?: 0) + (phone?.height ?: 0) + if (name != null && phone != null) 2f else 0f
            val blockHeight = max(textHeight, if (logo != null) logoSize else 0f)
            if (blockHeight > 0f) {
                if (logo != null) {
                    val logoLeft = if (doc.isRtl) right - logoSize else left
                    canvas.drawBitmap(logo, null, RectF(logoLeft, y, logoLeft + logoSize, y + logoSize), Paint(Paint.FILTER_BITMAP_FLAG))
                }
                var textTop = y + (blockHeight - textHeight) / 2f
                name?.let { draw(it, textLeft, textTop); textTop += it.height + 2f }
                phone?.let { draw(it, textLeft, textTop) }
                y += blockHeight + 10f
                rule()
                y += 12f
            }
        }

        private fun drawTitleBlock() {
            val title = layout(doc.title, textPaint(18f, bold = true, color = ACCENT), width, Layout.Alignment.ALIGN_NORMAL)
            draw(title, left, y)
            y += title.height + 6f
            for (line in listOf(doc.numberLine, doc.dateLine, doc.customerLine)) {
                if (line.isBlank()) continue
                val l = layout(line, textPaint(10.5f), width, Layout.Alignment.ALIGN_NORMAL)
                draw(l, left, y)
                y += l.height + 3f
            }
            y += 10f
        }

        private fun drawTableHeader() {
            val paint = textPaint(9f, bold = true, color = ACCENT)
            val layouts = doc.headers.mapIndexed { i, text ->
                layout(text, paint, columns[i].width - 2 * CELL_PAD, Layout.Alignment.ALIGN_CENTER)
            }
            val rowHeight = (layouts.maxOfOrNull { it.height } ?: 0) + 2 * CELL_PAD
            canvas.drawRect(left, y, right, y + rowHeight, fillPaint)
            layouts.forEachIndexed { i, l -> draw(l, columns[i].left + CELL_PAD, y + CELL_PAD) }
            y += rowHeight
        }

        private fun drawRow(cells: List<String>) {
            val paint = textPaint(9.5f)
            val layouts = cells.mapIndexed { i, text ->
                val align = if (i == 1) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
                layout(text, paint, columns[i].width - 2 * CELL_PAD, align)
            }
            val rowHeight = (layouts.maxOfOrNull { it.height } ?: 0) + 2 * CELL_PAD
            ensureSpace(rowHeight, repeatTableHeader = true)
            layouts.forEachIndexed { i, l -> draw(l, columns[i].left + CELL_PAD, y + CELL_PAD) }
            y += rowHeight
            canvas.drawLine(left, y, right, y, linePaint)
        }

        private fun drawSummary() {
            for (line in doc.summary) {
                val paint = if (line.emphasized) textPaint(13f, bold = true, color = ACCENT) else textPaint(10.5f)
                val l = layout(line.text, paint, width, Layout.Alignment.ALIGN_OPPOSITE)
                ensureSpace(l.height + 4f)
                draw(l, left, y)
                y += l.height + 4f
            }
        }

        private fun drawNote() {
            val note = doc.note?.takeIf { it.isNotBlank() } ?: return
            y += 8f
            val l = layout(note, textPaint(9.5f, color = MUTED), width, Layout.Alignment.ALIGN_NORMAL)
            ensureSpace(l.height.toFloat())
            draw(l, left, y)
            y += l.height
        }

        private fun drawBadge() {
            val badge = doc.badge?.takeIf { it.isNotBlank() } ?: return
            y += 16f
            val l = layout(badge, textPaint(8f, color = MUTED), width, Layout.Alignment.ALIGN_CENTER)
            ensureSpace(l.height.toFloat())
            draw(l, left, y)
            y += l.height
        }
    }

    private companion object {
        const val CELL_PAD = 4f
        val INK = Color.parseColor("#202124")
        val MUTED = Color.parseColor("#6B7280")
        val RULE = Color.parseColor("#D0D5DB")
        val ACCENT = Color.parseColor("#0E5C63")
        val HEADER_FILL = Color.parseColor("#E3EEEF")
    }
}
