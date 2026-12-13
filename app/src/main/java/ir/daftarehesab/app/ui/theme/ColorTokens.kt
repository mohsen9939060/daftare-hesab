package ir.daftarehesab.app.ui.theme

/**
 * Semantic color roles of one theme. Screens never use raw colors; they ask the theme for a
 * role (for example "debt") so a whole palette can be swapped without touching any screen.
 */
data class ColorTokens(
    val isDark: Boolean,
    /** Screen background. */
    val background: Hsl,
    /** Cards and sheets. */
    val surface: Hsl,
    /** Subtle fills (chips, input backgrounds). */
    val surfaceVariant: Hsl,
    /** Borders of interactive controls (>= 3:1 against its surroundings). */
    val outline: Hsl,
    /** Decorative separators only. */
    val divider: Hsl,
    /** Main text color. */
    val onBackground: Hsl,
    /** Secondary text color. */
    val onSurfaceVariant: Hsl,
    val primary: Hsl,
    val onPrimary: Hsl,
    val primaryContainer: Hsl,
    val onPrimaryContainer: Hsl,
    /** Customer owes money (red family). */
    val debt: Hsl,
    val debtContainer: Hsl,
    /** Customer has credit (green family). */
    val credit: Hsl,
    val creditContainer: Hsl,
)
