package ir.daftarehesab.app.export

import ir.daftarehesab.app.data.backup.BackupCustomer
import ir.daftarehesab.app.data.backup.BackupData
import ir.daftarehesab.app.data.backup.BackupInvoice
import ir.daftarehesab.app.data.backup.BackupInvoiceItem
import ir.daftarehesab.app.data.backup.BackupTransaction
import ir.daftarehesab.app.export.xlsx.Cell
import ir.daftarehesab.app.export.xlsx.ExcelExport
import ir.daftarehesab.app.export.xlsx.ExcelLabels
import ir.daftarehesab.app.export.xlsx.Sheet
import ir.daftarehesab.app.export.xlsx.XlsxWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XlsxWriterTest {

    private val labels = ExcelLabels(
        "Customers", "Transactions", "Invoices", "Name", "Phone", "Balance", "Last", "Promise", "Note",
        "Date", "Customer", "Type", "Amount", "Method", "No.", "Total", "Discount", "Debt",
        "Purchase", "Payment", "Cash", "Card", "Cheque", "Yes", "No",
    )

    private fun data() = BackupData(
        1L, "v",
        customers = listOf(BackupCustomer(1, "Ali <&>", "0912", null, 1, 20005), BackupCustomer(2, "=1+1", null, null, 1, null)),
        transactions = listOf(
            BackupTransaction(1, 1, "PURCHASE", 1_500_000, 20000, null, null, 1),
            BackupTransaction(2, 1, "PAYMENT", 500_000, 20001, "CARD", "n", 1),
        ),
        invoices = listOf(BackupInvoice(1, 1, 7, 20000, 50_000, null, 1, 1)),
        invoiceItems = listOf(BackupInvoiceItem(1, 1, 0, "item", 3, 500_000)),
        savedItems = emptyList(),
    )

    private fun entries(bytes: ByteArray): Map<String, String> {
        val out = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                out[e.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        return out
    }

    private fun write(sheets: List<Sheet>, rtl: Boolean = true): ByteArray =
        ByteArrayOutputStream().also { XlsxWriter.write(sheets, rtl, it) }.toByteArray()

    @Test
    fun everyPartOfTheFileIsWellFormedXml() {
        val parts = entries(write(ExcelExport.sheets(data(), labels)))
        assertEquals(
            setOf("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml",
                "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml", "xl/worksheets/sheet3.xml"),
            parts.keys,
        )
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        parts.forEach { (name, xml) -> builder.parse(ByteArrayInputStream(xml.toByteArray())).also { assertTrue(name, it.documentElement != null) } }
    }

    @Test
    fun balanceIsPurchasesMinusPayments_andTextIsNeverAFormula() {
        val sheet1 = entries(write(ExcelExport.sheets(data(), labels)))["xl/worksheets/sheet1.xml"]!!
        assertTrue(sheet1.contains("<v>1000000</v>")) // Ali: 1,500,000 - 500,000
        assertTrue(sheet1.contains("t=\"inlineStr\"") && !sheet1.contains("<f>"))
        assertTrue(sheet1.contains("Ali &lt;&amp;&gt;"))
        assertTrue(sheet1.contains("=1+1")) // kept as plain text
    }

    @Test
    fun invoiceTotalIsItemsMinusDiscount() {
        val sheet3 = entries(write(ExcelExport.sheets(data(), labels)))["xl/worksheets/sheet3.xml"]!!
        assertTrue(sheet3.contains("<v>1450000</v>")) // 3 x 500,000 - 50,000
    }

    @Test
    fun rightToLeftAndFrozenHeaderAreOptions() {
        val rtl = entries(write(ExcelExport.sheets(data(), labels), rtl = true))["xl/worksheets/sheet1.xml"]!!
        val ltr = entries(write(ExcelExport.sheets(data(), labels), rtl = false))["xl/worksheets/sheet1.xml"]!!
        assertTrue(rtl.contains("rightToLeft=\"1\"") && rtl.contains("state=\"frozen\""))
        assertTrue(!ltr.contains("rightToLeft"))
    }

    @Test
    fun sheetNamesAreMadeLegalAndUnique() {
        assertEquals(listOf("a b", "A B 2", "x".repeat(31), "Sheet4"), XlsxWriter.uniqueNames(listOf("a:b", "A:B", "x".repeat(40), "")))
    }

    @Test
    fun columnLettersCountLikeASpreadsheet() {
        assertEquals("A", XlsxWriter.columnLetters(0))
        assertEquals("Z", XlsxWriter.columnLetters(25))
        assertEquals("AA", XlsxWriter.columnLetters(26))
        assertEquals("ZZ", XlsxWriter.columnLetters(701))
        assertEquals("AAA", XlsxWriter.columnLetters(702))
    }

    @Test
    fun charactersXmlCannotHoldAreDropped() {
        assertEquals("a&lt;b&gt;&amp;c", XlsxWriter.xmlText("a<b>&\u0000\u0008c"))
        assertEquals("\uD83D\uDE00", XlsxWriter.xmlText("\uD83D\uDE00")) // emoji kept
        assertEquals("", XlsxWriter.xmlText("\uD83D")) // lone surrogate dropped
    }

    @Test
    fun dateTextIsAJalaliDayWithLatinDigits() {
        assertEquals("1403/07/13", ExcelExport.dateText(20000))
    }

    @Test
    fun aSingleSheetWithNumbersWorks() {
        val parts = entries(write(listOf(Sheet("S", listOf("h"), listOf(listOf(Cell.Num(5), null))))))
        assertTrue(parts["xl/worksheets/sheet1.xml"]!!.contains("<v>5</v>"))
    }
}
