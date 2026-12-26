package ir.daftarehesab.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** From this system font scale on, side-by-side layouts no longer fit a phone and are stacked. */
private const val LARGE_FONT_SCALE = 1.3f

@Composable
fun isLargeFont(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

/** Lets screen readers speak a message (error, result) when it changes, without moving focus. */
fun Modifier.announced(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }
