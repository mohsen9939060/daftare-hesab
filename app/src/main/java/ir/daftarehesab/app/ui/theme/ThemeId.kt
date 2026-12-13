package ir.daftarehesab.app.ui.theme

/**
 * Identifier of a built-in theme. [key] is what gets stored on disk, so never rename a key
 * after release (add a new entry instead).
 */
enum class ThemeId(val key: String) {
    PAPER("paper"),
    TURQUOISE("turquoise"),
    SAFFRON("saffron"),
    GRAPHITE("graphite"),
    CONTRAST("contrast");

    companion object {
        /** Theme used on first launch when the phone is in light mode. */
        val DEFAULT_LIGHT = PAPER

        /** Theme used on first launch when the phone is in dark mode. */
        val DEFAULT_DARK = GRAPHITE

        /** Returns the theme stored under [key], or null if the key is missing or unknown. */
        fun fromKey(key: String?): ThemeId? = ThemeId.entries.firstOrNull { it.key == key }
    }
}
