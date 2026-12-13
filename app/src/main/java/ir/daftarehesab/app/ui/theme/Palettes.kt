package ir.daftarehesab.app.ui.theme

/**
 * The five built-in palettes. This file (plus [ColorTokens]) is the ONLY place where colors are
 * defined. To restyle the app, edit the hsl(hue, saturation%, lightness%) values below.
 *
 * Contrast of every important text/background pair is verified by PalettesTest.
 */
object Palettes {

    /** Returns the palette that belongs to [id]. */
    fun of(id: ThemeId): ColorTokens = when (id) {
        ThemeId.PAPER -> paper
        ThemeId.TURQUOISE -> turquoise
        ThemeId.SAFFRON -> saffron
        ThemeId.GRAPHITE -> graphite
        ThemeId.CONTRAST -> contrast
    }

    /** All palettes in display order. */
    val all: List<ColorTokens> get() = ThemeId.entries.map { of(it) }

    /** Light 1 - warm ledger paper with ink-blue accent (the traditional "daftar" feel). */
    private val paper = ColorTokens(
        isDark = false,
        background = hsl(40, 38, 95),
        surface = hsl(42, 45, 98),
        surfaceVariant = hsl(40, 30, 91),
        outline = hsl(38, 18, 46),
        divider = hsl(38, 18, 84),
        onBackground = hsl(25, 30, 14),
        onSurfaceVariant = hsl(25, 12, 34),
        primary = hsl(222, 62, 34),
        onPrimary = hsl(0, 0, 100),
        primaryContainer = hsl(222, 60, 90),
        onPrimaryContainer = hsl(222, 62, 20),
        debt = hsl(2, 70, 38),
        debtContainer = hsl(2, 75, 93),
        credit = hsl(150, 75, 22),
        creditContainer = hsl(150, 55, 90),
    )

    /** Light 2 - cool, clean, turquoise accent. */
    private val turquoise = ColorTokens(
        isDark = false,
        background = hsl(180, 30, 96),
        surface = hsl(0, 0, 100),
        surfaceVariant = hsl(180, 25, 91),
        outline = hsl(185, 15, 46),
        divider = hsl(185, 15, 84),
        onBackground = hsl(195, 45, 12),
        onSurfaceVariant = hsl(195, 18, 32),
        primary = hsl(182, 95, 22),
        onPrimary = hsl(0, 0, 100),
        primaryContainer = hsl(180, 60, 88),
        onPrimaryContainer = hsl(185, 95, 14),
        debt = hsl(354, 72, 40),
        debtContainer = hsl(354, 80, 94),
        credit = hsl(145, 80, 22),
        creditContainer = hsl(145, 55, 90),
    )

    /** Light 3 - warm saffron/amber accent. */
    private val saffron = ColorTokens(
        isDark = false,
        background = hsl(45, 70, 95),
        surface = hsl(48, 80, 98),
        surfaceVariant = hsl(44, 55, 89),
        outline = hsl(40, 25, 44),
        divider = hsl(40, 25, 80),
        onBackground = hsl(30, 40, 12),
        onSurfaceVariant = hsl(30, 18, 30),
        primary = hsl(30, 95, 26),
        onPrimary = hsl(0, 0, 100),
        primaryContainer = hsl(42, 92, 84),
        onPrimaryContainer = hsl(30, 95, 14),
        debt = hsl(4, 75, 38),
        debtContainer = hsl(4, 80, 93),
        credit = hsl(150, 80, 21),
        creditContainer = hsl(150, 55, 89),
    )

    /** Dark - calm dark gray (not pure black) that is easy on the eyes. */
    private val graphite = ColorTokens(
        isDark = true,
        background = hsl(220, 8, 13),
        surface = hsl(220, 8, 17),
        surfaceVariant = hsl(220, 8, 22),
        outline = hsl(220, 8, 54),
        divider = hsl(220, 8, 26),
        onBackground = hsl(40, 12, 90),
        onSurfaceVariant = hsl(40, 8, 70),
        primary = hsl(36, 70, 68),
        onPrimary = hsl(30, 30, 10),
        primaryContainer = hsl(36, 30, 26),
        onPrimaryContainer = hsl(36, 70, 85),
        debt = hsl(5, 85, 72),
        debtContainer = hsl(5, 40, 24),
        credit = hsl(150, 55, 62),
        creditContainer = hsl(150, 30, 21),
    )

    /** Custom - high contrast for bright shops and low-vision users (near 21:1 text). */
    private val contrast = ColorTokens(
        isDark = false,
        background = hsl(0, 0, 100),
        surface = hsl(0, 0, 100),
        surfaceVariant = hsl(0, 0, 94),
        outline = hsl(0, 0, 25),
        divider = hsl(0, 0, 60),
        onBackground = hsl(0, 0, 4),
        onSurfaceVariant = hsl(0, 0, 20),
        primary = hsl(225, 100, 26),
        onPrimary = hsl(0, 0, 100),
        primaryContainer = hsl(225, 100, 92),
        onPrimaryContainer = hsl(225, 100, 16),
        debt = hsl(0, 100, 32),
        debtContainer = hsl(0, 100, 94),
        credit = hsl(140, 100, 17),
        creditContainer = hsl(140, 70, 90),
    )

}
