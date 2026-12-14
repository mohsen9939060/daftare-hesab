package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.locale.nativeNameRes
import ir.daftarehesab.app.ui.components.SelectableRow

/** Lists the supported languages, each written in its own script. */
@Composable
fun LanguagePicker(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup(), verticalArrangement = spacedBy(10.dp)) {
        AppLanguage.entries.forEach { language ->
            SelectableRow(
                selected = language == selected,
                onSelect = { onSelect(language) },
            ) {
                Text(
                    text = stringResource(language.nativeNameRes()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
