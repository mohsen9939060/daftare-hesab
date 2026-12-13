package ir.daftarehesab.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.view.WindowCompat

/** Converts a pure-Kotlin [Hsl] into a Compose [Color]. */
fun Hsl.toColor(): Color = Color(toArgb())

/** Colors that Material 3 has no slot for (the ledger-specific roles). */
@Immutable
data class ExtraColors(
    val debt: Color,
    val debtContainer: Color,
    val credit: Color,
    val creditContainer: Color,
    val divider: Color,
    val isDark: Boolean,
)

private val LocalExtraColors = staticCompositionLocalOf<ExtraColors> {
    error("DaftarTheme is missing: wrap your screen in DaftarTheme { ... }")
}

/** Access point for theme extras: `DaftarTheme.extra.debt`. */
object DaftarTheme {
    val extra: ExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtraColors.current
}

/** Builds the Material 3 color scheme from our tokens. */
private fun ColorTokens.toColorScheme(): ColorScheme {
    val fallback = if (isDark) darkColorScheme() else lightColorScheme()
    return fallback.copy(
        primary = primary.toColor(),
        onPrimary = onPrimary.toColor(),
        primaryContainer = primaryContainer.toColor(),
        onPrimaryContainer = onPrimaryContainer.toColor(),
        secondary = primary.toColor(),
        onSecondary = onPrimary.toColor(),
        secondaryContainer = primaryContainer.toColor(),
        onSecondaryContainer = onPrimaryContainer.toColor(),
        tertiary = primary.toColor(),
        onTertiary = onPrimary.toColor(),
        tertiaryContainer = primaryContainer.toColor(),
        onTertiaryContainer = onPrimaryContainer.toColor(),
        background = background.toColor(),
        onBackground = onBackground.toColor(),
        surface = surface.toColor(),
        onSurface = onBackground.toColor(),
        surfaceVariant = surfaceVariant.toColor(),
        onSurfaceVariant = onSurfaceVariant.toColor(),
        surfaceTint = primary.toColor(),
        inverseSurface = onBackground.toColor(),
        inverseOnSurface = background.toColor(),
        inversePrimary = primaryContainer.toColor(),
        error = debt.toColor(),
        onError = background.toColor(),
        errorContainer = debtContainer.toColor(),
        onErrorContainer = debt.toColor(),
        outline = outline.toColor(),
        outlineVariant = divider.toColor(),
    )
}

private fun ColorTokens.toExtraColors() = ExtraColors(
    debt = debt.toColor(),
    debtContainer = debtContainer.toColor(),
    credit = credit.toColor(),
    creditContainer = creditContainer.toColor(),
    divider = divider.toColor(),
    isDark = isDark,
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Applies the chosen theme, the Vazirmatn typography, the layout direction of the chosen
 * language, and matching system-bar icon colors.
 */
@Composable
fun DaftarTheme(
    themeId: ThemeId,
    layoutDirection: LayoutDirection,
    content: @Composable () -> Unit,
) {
    val tokens = remember(themeId) { Palettes.of(themeId) }
    val colorScheme = remember(tokens) { tokens.toColorScheme() }
    val extra = remember(tokens) { tokens.toExtraColors() }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !tokens.isDark
                controller.isAppearanceLightNavigationBars = !tokens.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalExtraColors provides extra,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DaftarTypography,
            content = content,
        )
    }
}
