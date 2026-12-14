package ir.daftarehesab.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.theme.ThemeId

/**
 * Stage-1 home screen: shows the app identity, a live preview of the look, and the theme and
 * language pickers. Ledger features are added to this screen in later stages.
 */
@Composable
fun HomeScreen(
    selectedTheme: ThemeId,
    onThemeSelected: (ThemeId) -> Unit,
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    versionName: String,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = spacedBy(24.dp),
        ) {
            Column(verticalArrangement = spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(
                    title = stringResource(R.string.section_preview),
                    hint = stringResource(R.string.section_preview_hint),
                )
                PreviewCard()
            }

            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(
                    title = stringResource(R.string.section_theme),
                    hint = stringResource(R.string.section_theme_hint),
                )
                ThemePicker(selected = selectedTheme, onSelect = onThemeSelected)
            }

            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(
                    title = stringResource(R.string.section_language),
                    hint = stringResource(R.string.section_language_hint),
                )
                LanguagePicker(selected = selectedLanguage, onSelect = onLanguageSelected)
            }

            OutlinedButton(
                onClick = onOpenDiagnostics,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.action_open_diagnostics),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Text(
                text = stringResource(R.string.stage_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DaftarTheme.extra.divider.copy(alpha = 0.35f), MaterialTheme.shapes.large)
                    .padding(16.dp),
            )

            Text(
                text = stringResource(R.string.version_format, versionName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
