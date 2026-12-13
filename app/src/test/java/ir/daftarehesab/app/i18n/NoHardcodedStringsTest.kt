package ir.daftarehesab.app.i18n

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fails the build if user-visible text is written directly in Kotlin code instead of strings.xml. */
class NoHardcodedStringsTest {

    private val patterns = listOf(
        Regex("""Text\(\s*(text\s*=\s*)?""""),
        Regex("""contentDescription\s*=\s*""""),
        Regex("""label\s*=\s*\{\s*Text\(\s*""""),
    )

    @Test
    fun kotlinSourcesContainNoLiteralUiText() {
        val root = File("src/main/java")
        assertTrue("source dir not found: ${root.path}", root.exists())
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (patterns.any { it.containsMatchIn(line) }) "${file.name}:${index + 1}: ${line.trim()}" else null
                }
            }
            .toList()
        assertTrue("Hard-coded UI strings found:\n" + offenders.joinToString("\n"), offenders.isEmpty())
    }
}
