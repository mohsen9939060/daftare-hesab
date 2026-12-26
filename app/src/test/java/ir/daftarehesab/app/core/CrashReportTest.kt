package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.diag.CrashReport
import ir.daftarehesab.app.core.diag.CrashStore
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportTest {

    private val environment = CrashReport.Environment("1.2.3", "14", 34, "Maker Model", "2026-12-26T10:00+03:30")

    @Test
    fun reportKeepsTypesAndCausesButDropsMessages() {
        val error = IllegalStateException("customer Ali owes 5000", IllegalArgumentException("09181234567"))
        val report = CrashReport.build(environment, error)
        assertTrue(report.contains("Daftare Hesab 1.2.3"))
        assertTrue(report.contains("java.lang.IllegalStateException"))
        assertTrue(report.contains("Caused by: java.lang.IllegalArgumentException"))
        assertFalse(report.contains("Ali"))
        assertFalse(report.contains("09181234567"))
    }

    @Test
    fun circularCausesDoNotLoopForever() {
        val first = RuntimeException()
        val second = RuntimeException(first)
        first.initCause(second)
        val report = CrashReport.build(environment, first)
        assertEquals(4, Regex("Caused by:").findAll(report).count())
    }

    @Test
    fun storeSavesReadsAndClears() {
        val directory: File = Files.createTempDirectory("crash").toFile()
        val store = CrashStore(directory)
        assertNull(store.read())
        store.save("report")
        assertEquals("report", store.read())
        store.clear()
        assertNull(store.read())
        directory.deleteRecursively()
    }
}
