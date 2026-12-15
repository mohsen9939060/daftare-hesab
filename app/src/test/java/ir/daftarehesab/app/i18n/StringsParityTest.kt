package ir.daftarehesab.app.i18n

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the translation files: every language must define exactly the same keys,
 * with the same format placeholders, and no empty values.
 */
class StringsParityTest {

    private val resDir = File("src/main/res")
    private val languageDirs = listOf("values", "values-en", "values-ckb")

    private fun load(dir: String): Map<String, String> {
        val file = File(resDir, "$dir/strings.xml")
        assertTrue("missing file: ${file.path}", file.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val translatable = node.attributes.getNamedItem("translatable")?.nodeValue
            if (translatable == "false") continue
            result[node.attributes.getNamedItem("name").nodeValue] = node.textContent
        }
        return result
    }

    @Test
    fun allLanguagesHaveTheSameKeys() {
        val base = load("values")
        languageDirs.drop(1).forEach { dir ->
            val other = load(dir)
            assertEquals("missing in $dir", emptySet<String>(), base.keys - other.keys)
            assertEquals("extra in $dir", emptySet<String>(), other.keys - base.keys)
        }
    }

    private fun arrays(dir: String): Map<String, List<String>> {
        val file = File(resDir, "$dir/strings.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string-array")
        val result = linkedMapOf<String, List<String>>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val items = node.childNodes
            val values = (0 until items.length).map { items.item(it) }.filter { it.nodeName == "item" }.map { it.textContent }
            result[node.attributes.getNamedItem("name").nodeValue] = values
        }
        return result
    }

    @Test
    fun arraysHaveTheSameNamesAndLengths() {
        val base = arrays("values")
        assertEquals(setOf("jalali_months", "weekday_names"), base.keys)
        assertEquals(12, base.getValue("jalali_months").size)
        assertEquals(7, base.getValue("weekday_names").size)
        languageDirs.drop(1).forEach { dir ->
            val other = arrays(dir)
            assertEquals("arrays in $dir", base.mapValues { it.value.size }, other.mapValues { it.value.size })
            other.forEach { (name, items) -> items.forEach { assertTrue("$dir/$name has an empty item", it.isNotBlank()) } }
        }
    }

    @Test
    fun noEmptyValues() {
        languageDirs.forEach { dir ->
            load(dir).forEach { (key, value) ->
                assertTrue("$dir/$key is empty", value.isNotBlank())
            }
        }
    }

    @Test
    fun reminderTemplatesContainBothPlaceholders() {
        languageDirs.forEach { dir ->
            val template = load(dir).getValue("reminder_default_template")
            assertTrue("$dir template misses {name}", template.contains("{name}"))
            assertTrue("$dir template misses {amount}", template.contains("{amount}"))
        }
    }

    @Test
    fun formatPlaceholdersMatchAcrossLanguages() {
        val placeholder = Regex("%\\d+\\$[sdf]")
        val base = load("values")
        languageDirs.drop(1).forEach { dir ->
            val other = load(dir)
            base.forEach { (key, value) ->
                val expected = placeholder.findAll(value).map { it.value }.sorted().toList()
                val actual = placeholder.findAll(other.getValue(key)).map { it.value }.sorted().toList()
                assertEquals("placeholders differ for $key in $dir", expected, actual)
            }
        }
    }
}
