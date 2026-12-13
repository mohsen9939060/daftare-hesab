package ir.daftarehesab.app.ui.theme

import androidx.annotation.StringRes
import ir.daftarehesab.app.R

/** Maps a theme to its translated display name (kept out of [ThemeId] so tests need no Android R). */
@StringRes
fun ThemeId.labelRes(): Int = when (this) {
    ThemeId.PAPER -> R.string.theme_paper
    ThemeId.TURQUOISE -> R.string.theme_turquoise
    ThemeId.SAFFRON -> R.string.theme_saffron
    ThemeId.GRAPHITE -> R.string.theme_graphite
    ThemeId.CONTRAST -> R.string.theme_contrast
}
