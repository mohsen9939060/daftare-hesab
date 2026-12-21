package ir.daftarehesab.app.core

import ir.daftarehesab.app.core.json.JsonException
import ir.daftarehesab.app.core.json.MiniJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MiniJsonTest {

    @Test
    fun textSurvivesQuotesBackslashesControlCharactersAndEmoji() {
        val tricky = mapOf("s" to "a\u0001\"\\\n\t\u2028 \uD83D\uDE00 علی")
        assertEquals(tricky, MiniJson.parse(MiniJson.write(tricky)))
    }

    @Test
    fun numbersBooleansNullAndNesting() {
        assertEquals(listOf(1L, -2L, 3.5, 1000.0, true, null), MiniJson.parse("[1,-2,3.5,1e3,true,null]"))
        assertEquals(mapOf("a" to listOf(mapOf("b" to 1L))), MiniJson.parse(" { \"a\" : [ { \"b\" : 1 } ] } "))
    }

    @Test
    fun brokenTextIsRefused() {
        listOf("", "{", "[1,]", "{\"a\":}", "\"abc", "tru", "[1 2]", "{} x", "{\"a\":1,}", "[\"\u0001\"]").forEach {
            assertThrows(it, JsonException::class.java) { MiniJson.parse(it) }
        }
    }

    @Test
    fun absurdNestingIsRefusedInsteadOfCrashing() {
        assertThrows(JsonException::class.java) { MiniJson.parse("[".repeat(1000) + "]".repeat(1000)) }
    }
}
