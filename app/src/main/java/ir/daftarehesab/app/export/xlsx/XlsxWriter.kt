package ir.daftarehesab.app.export.xlsx

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One spreadsheet cell: text or a whole number (shown with thousands separators). */
sealed interface Cell {
    data class Text(val value: String) : Cell
    data class Num(val value: Long) : Cell
}

class Sheet(
    val name: String,
    val headers: List<String>,
    val rows: List<List<Cell?>>,
    /** Column widths in characters; missing = 16. */
    val widths: List<Int> = emptyList(),
)

/**
 * Writes a minimal .xlsx (a ZIP of XML files) with only java.util.zip: no library, no network.
 * Text is stored as inline strings, so Excel never treats it as a formula (a customer named
 * "=1+1" stays plain text). Row 1 is a bold, frozen header.
 */
object XlsxWriter {

    private const val STYLE_NORMAL = 0
    private const val STYLE_HEADER = 1
    private const val STYLE_NUMBER = 2

    fun write(sheets: List<Sheet>, rightToLeft: Boolean, out: OutputStream) {
        require(sheets.isNotEmpty()) { "At least one sheet is needed" }
        val names = uniqueNames(sheets.map { it.name })
        ZipOutputStream(out).use { zip ->
            fun entry(path: String, body: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(body.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", contentTypes(sheets.size))
            entry("_rels/.rels", ROOT_RELS)
            entry("xl/workbook.xml", workbook(names))
            entry("xl/_rels/workbook.xml.rels", workbookRels(sheets.size))
            entry("xl/styles.xml", STYLES)
            sheets.forEachIndexed { i, sheet -> entry("xl/worksheets/sheet${i + 1}.xml", worksheet(sheet, rightToLeft)) }
        }
    }

    /** Excel sheet names: at most 31 characters, none of []:*?/\ , no duplicates (case-insensitive). */
    fun uniqueNames(raw: List<String>): List<String> {
        val used = mutableSetOf<String>()
        return raw.mapIndexed { i, name ->
            var clean = name.map { if (it in "[]:*?/\\") ' ' else it }.joinToString("").trim().trim('\'').take(31)
            if (clean.isEmpty()) clean = "Sheet${i + 1}"
            var candidate = clean
            var n = 2
            while (!used.add(candidate.lowercase())) {
                val suffix = " $n"
                candidate = clean.take(31 - suffix.length) + suffix
                n++
            }
            candidate
        }
    }

    fun columnLetters(index: Int): String {
        var n = index
        val sb = StringBuilder()
        do {
            sb.append('A' + (n % 26))
            n = n / 26 - 1
        } while (n >= 0)
        return sb.reverse().toString()
    }

    /** Removes characters XML 1.0 cannot hold and escapes the five special ones. */
    fun xmlText(s: String): String {
        val sb = StringBuilder(s.length + 8)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '&' -> sb.append("&amp;")
                c == '<' -> sb.append("&lt;")
                c == '>' -> sb.append("&gt;")
                c == '"' -> sb.append("&quot;")
                c == '\'' -> sb.append("&apos;")
                c == '\t' || c == '\n' || c == '\r' -> sb.append(c)
                c < ' ' || c == '\uFFFE' || c == '\uFFFF' -> Unit
                Character.isHighSurrogate(c) && i + 1 < s.length && Character.isLowSurrogate(s[i + 1]) -> {
                    sb.append(c).append(s[i + 1]); i++
                }
                Character.isSurrogate(c) -> Unit
                else -> sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    private fun worksheet(sheet: Sheet, rtl: Boolean): String {
        val cols = sheet.headers.size
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        val lastRow = sheet.rows.size + 1
        sb.append("""<dimension ref="A1:${columnLetters(cols - 1)}$lastRow"/>""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"${if (rtl) """ rightToLeft="1"""" else ""}>""")
        sb.append("""<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("""<sheetFormatPr defaultRowHeight="15"/>""")
        sb.append("<cols>")
        for (c in 0 until cols) {
            val w = sheet.widths.getOrNull(c) ?: 16
            sb.append("""<col min="${c + 1}" max="${c + 1}" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols><sheetData>")
        sb.append("""<row r="1">""")
        sheet.headers.forEachIndexed { c, h -> sb.append(textCell(c, 1, h, STYLE_HEADER)) }
        sb.append("</row>")
        sheet.rows.forEachIndexed { r, row ->
            val rowNumber = r + 2
            sb.append("""<row r="$rowNumber">""")
            row.take(cols).forEachIndexed { c, cell ->
                when (cell) {
                    is Cell.Text -> sb.append(textCell(c, rowNumber, cell.value, STYLE_NORMAL))
                    is Cell.Num -> sb.append("""<c r="${columnLetters(c)}$rowNumber" s="$STYLE_NUMBER"><v>${cell.value}</v></c>""")
                    null -> Unit
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun textCell(col: Int, row: Int, value: String, style: Int): String =
        """<c r="${columnLetters(col)}$row" s="$style" t="inlineStr"><is><t xml:space="preserve">${xmlText(value)}</t></is></c>"""

    private fun contentTypes(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private const val ROOT_RELS =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

    private fun workbook(names: List<String>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
        names.forEachIndexed { i, n -> append("""<sheet name="${xmlText(n)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>""") }
        append("</sheets></workbook>")
    }

    private fun workbookRels(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    // Styles: 0 normal, 1 bold header on a light fill, 2 number with thousands separators (numFmtId 3 = #,##0).
    private const val STYLES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE8E8E8"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""
}
