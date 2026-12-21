package ir.daftarehesab.app.data

import ir.daftarehesab.app.data.backup.BackupCodec
import ir.daftarehesab.app.data.backup.BackupCustomer
import ir.daftarehesab.app.data.backup.BackupData
import ir.daftarehesab.app.data.backup.BackupException
import ir.daftarehesab.app.data.backup.BackupInvoice
import ir.daftarehesab.app.data.backup.BackupInvoiceItem
import ir.daftarehesab.app.data.backup.BackupProblem
import ir.daftarehesab.app.data.backup.BackupSavedItem
import ir.daftarehesab.app.data.backup.BackupTransaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun sample() = BackupData(
        createdAtMillis = 1_700_000_000_000L, appVersion = "0.10.0",
        customers = listOf(
            BackupCustomer(1, "علی \"رضایی\" \\ <&>", "+989121234567", "یادداشت\nدو خطی 😀", 10, 20000),
            BackupCustomer(2, "=1+1", null, null, 11, null),
        ),
        transactions = listOf(
            BackupTransaction(1, 1, "PURCHASE", 1_500_000, 20000, null, null, 12),
            BackupTransaction(2, 1, "PAYMENT", 500_000, 20001, "CARD", "x", 13),
            BackupTransaction(3, 2, "PURCHASE", 999_999_999_999_999L, 20002, null, null, 14),
        ),
        invoices = listOf(BackupInvoice(1, 1, 7, 20000, 50_000, null, 1, 15)),
        invoiceItems = listOf(BackupInvoiceItem(1, 1, 0, "کالا", 3, 500_000)),
        savedItems = listOf(BackupSavedItem(1, "چای", 20_000)),
        settings = mapOf("business_name" to "فروشگاه", "country_code" to "98"),
        logoPngBase64 = "iVBORw0KGgo=",
    )

    private fun refusedWith(text: String): BackupProblem =
        try {
            BackupCodec.decode(text)
            error("the file was accepted")
        } catch (e: BackupException) {
            e.problem
        }

    @Test
    fun everythingSurvivesAWriteAndRead() {
        val data = sample()
        assertEquals(data, BackupCodec.decode(BackupCodec.encode(data)))
        assertEquals(BackupData.Counts(2, 3, 1), data.counts)
    }

    @Test
    fun anEmptyDatabaseCanBeBackedUpToo() {
        val empty = BackupData(1L, "v", emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(empty, BackupCodec.decode(BackupCodec.encode(empty)))
    }

    @Test
    fun filesThatAreNotBackupsAreRefused() {
        assertEquals(BackupProblem.NOT_A_BACKUP, refusedWith("hello"))
        assertEquals(BackupProblem.NOT_A_BACKUP, refusedWith("[1,2]"))
        assertEquals(BackupProblem.NOT_A_BACKUP, refusedWith("{\"a\":1}"))
        val text = BackupCodec.encode(sample())
        assertEquals(BackupProblem.NOT_A_BACKUP, refusedWith(text.take(text.length / 2)))
        assertEquals(BackupProblem.NOT_A_BACKUP, refusedWith(text + "x"))
    }

    @Test
    fun aNewerFormatIsRefusedWithItsOwnReason() {
        val text = BackupCodec.encode(sample()).replace("\"formatVersion\":1", "\"formatVersion\":2")
        assertEquals(BackupProblem.TOO_NEW, refusedWith(text))
    }

    @Test
    fun brokenLinksAndBadValuesAreRefusedAsDamaged() {
        val text = BackupCodec.encode(sample())
        listOf(
            text.replace("\"customerId\":2", "\"customerId\":99"),
            text.replace("\"PAYMENT\"", "\"GIFT\""),
            text.replace("\"amount\":500000", "\"amount\":0"),
            text.replace("\"amount\":500000", "\"amount\":1000000000000000"),
            text.replace("\"id\":2,\"name\":\"=1+1\"", "\"id\":1,\"name\":\"=1+1\""),
            text.replace("\"transactionId\":1", "\"transactionId\":55"),
            text.replace("\"id\":1,\"name\":\"علی", "\"id\":1.5,\"name\":\"علی"),
        ).forEachIndexed { i, bad -> assertEquals("case $i", BackupProblem.DAMAGED, refusedWith(bad)) }
    }

    @Test
    fun duplicateInvoiceNumbersAndSavedItemNamesAreRefused() {
        val data = sample()
        val twoInvoices = data.copy(invoices = data.invoices + BackupInvoice(2, 1, 7, 20000, 0, null, null, 1))
        assertEquals(BackupProblem.DAMAGED, refusedWith(BackupCodec.encode(twoInvoices)))
        val twoNames = data.copy(savedItems = data.savedItems + BackupSavedItem(2, "چای", 1))
        assertEquals(BackupProblem.DAMAGED, refusedWith(BackupCodec.encode(twoNames)))
    }

    @Test
    fun anOverlyLargeLogoIsRefused() {
        val big = sample().copy(logoPngBase64 = "A".repeat(3_000_001))
        assertEquals(BackupProblem.TOO_BIG, refusedWith(BackupCodec.encode(big)))
    }

    @Test
    fun unknownExtraFieldsAreIgnoredSoOlderAppsCanReadSlightlyNewerFiles() {
        val text = BackupCodec.encode(sample()).replace("\"format\":", "\"future\":[1,2],\"format\":")
        assertTrue(BackupCodec.decode(text).customers.size == 2)
    }
}
