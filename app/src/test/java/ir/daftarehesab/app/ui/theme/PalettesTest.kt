package ir.daftarehesab.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PalettesTest {

    @Test
    fun exactlyFiveThemesWithOneDark() {
        assertEquals(5, ThemeId.entries.size)
        assertEquals(5, Palettes.all.size)
        assertEquals("exactly one dark theme", 1, Palettes.all.count { it.isDark })
        assertEquals("four light themes (3 light + 1 custom high-contrast)", 4, Palettes.all.count { !it.isDark })
    }

    @Test
    fun themeKeysAreUniqueAndRoundTrip() {
        val keys = ThemeId.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        ThemeId.entries.forEach { assertEquals(it, ThemeId.fromKey(it.key)) }
    }

    @Test
    fun unknownOrMissingKeyGivesNull() {
        assertNull(ThemeId.fromKey(null))
        assertNull(ThemeId.fromKey("does-not-exist"))
        assertNotNull(ThemeId.fromKey("graphite"))
    }

    @Test
    fun everyThemeIsReadable() {
        ThemeId.entries.forEach { id ->
            val p = Palettes.of(id)
            fun check(name: String, fg: Hsl, bg: Hsl, min: Double) {
                val ratio = Contrast.ratio(fg, bg)
                assertTrue("$id: $name contrast ${"%.2f".format(ratio)} < $min", ratio >= min)
            }
            check("text on background", p.onBackground, p.background, 7.0)
            check("text on surface", p.onBackground, p.surface, 7.0)
            check("secondary text on background", p.onSurfaceVariant, p.background, 4.5)
            check("secondary text on variant", p.onSurfaceVariant, p.surfaceVariant, 4.5)
            check("button label", p.onPrimary, p.primary, 4.5)
            check("container label", p.onPrimaryContainer, p.primaryContainer, 4.5)
            check("primary on background", p.primary, p.background, 4.5)
            check("debt on surface", p.debt, p.surface, 4.5)
            check("debt on background", p.debt, p.background, 4.5)
            check("debt on its container", p.debt, p.debtContainer, 4.5)
            check("credit on surface", p.credit, p.surface, 4.5)
            check("credit on background", p.credit, p.background, 4.5)
            check("credit on its container", p.credit, p.creditContainer, 4.5)
            check("outline on background", p.outline, p.background, 3.0)
            check("outline on surface", p.outline, p.surface, 3.0)
            check("outline on variant", p.outline, p.surfaceVariant, 3.0)
        }
    }

    @Test
    fun debtAndCreditAreVisiblyDifferent() {
        Palettes.all.forEach { p ->
            assertTrue(p.debt.toArgb() != p.credit.toArgb())
            assertTrue("debt/credit hues must differ", kotlin.math.abs(p.debt.hue - p.credit.hue) > 60.0)
        }
    }
}
