package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.ui.components.SelectableRow
import ir.daftarehesab.app.ui.theme.Hsl
import ir.daftarehesab.app.ui.theme.Palettes
import ir.daftarehesab.app.ui.theme.ThemeId
import ir.daftarehesab.app.ui.theme.labelRes
import ir.daftarehesab.app.ui.theme.toColor

/** Lists every built-in theme; each row previews that theme's own colors. */
@Composable
fun ThemePicker(
    selected: ThemeId,
    onSelect: (ThemeId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup(), verticalArrangement = spacedBy(10.dp)) {
        ThemeId.entries.forEach { id ->
            val tokens = Palettes.of(id)
            SelectableRow(
                selected = id == selected,
                onSelect = { onSelect(id) },
                containerColor = tokens.surface.toColor(),
                checkColor = tokens.primary.toColor(),
            ) {
                Row(horizontalArrangement = spacedBy(6.dp)) {
                    Dot(tokens.primary, tokens.outline)
                    Dot(tokens.debt, tokens.outline)
                    Dot(tokens.credit, tokens.outline)
                    Dot(tokens.onBackground, tokens.outline)
                }
                Text(
                    text = stringResource(id.labelRes()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.onBackground.toColor(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** A small color swatch with a thin outline so it stays visible on any row background. */
@Composable
private fun Dot(color: Hsl, outline: Hsl) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .background(color.toColor(), CircleShape)
            .border(1.dp, outline.toColor(), CircleShape),
    )
}
