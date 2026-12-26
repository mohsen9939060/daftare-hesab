package ir.daftarehesab.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import ir.daftarehesab.app.core.pro.LicenseState
import ir.daftarehesab.app.core.security.LockStore
import ir.daftarehesab.app.data.backup.BackupFiles
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.ThemeId
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** Settings: appearance (theme), language, and the internal check page. More settings arrive in later stages. */
@Composable
fun SettingsScreen(
    selectedTheme: ThemeId,
    onThemeSelected: (ThemeId) -> Unit,
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    lockStore: LockStore,
    backupFiles: BackupFiles,
    license: LicenseState,
    onOpenLicense: () -> Unit,
    onDataRestored: () -> Unit,
    versionName: String,
    reminderTemplate: String,
    onReminderTemplateChange: (String) -> Unit,
    onReminderTemplateReset: () -> Unit,
    countryCode: String,
    onCountryCodeChange: (String) -> Unit,
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    businessPhone: String,
    onBusinessPhoneChange: (String) -> Unit,
    onOpenSavedItems: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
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
            BackButton(onClick = onBack)

            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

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

            LicenseSummary(state = license, onOpenLicense = onOpenLicense)

            LockSettings(store = lockStore, digitStyle = selectedLanguage.digitStyle)

            BackupSettings(
                files = backupFiles,
                digitStyle = selectedLanguage.digitStyle,
                rightToLeft = selectedLanguage.isRtl,
                backupAllowed = license.entitlements.backupAndExcel,
                onUpgrade = onOpenLicense,
                onRestored = onDataRestored,
            )

            ReminderSettings(
                template = reminderTemplate,
                onTemplateChange = onReminderTemplateChange,
                onTemplateReset = onReminderTemplateReset,
                countryCode = countryCode,
                onCountryCodeChange = onCountryCodeChange,
            )

            BusinessSettings(
                name = businessName,
                onNameChange = onBusinessNameChange,
                phone = businessPhone,
                onPhoneChange = onBusinessPhoneChange,
            )

            OutlinedButton(
                onClick = onOpenSavedItems,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.action_saved_items),
                    style = MaterialTheme.typography.labelLarge,
                )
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

            SupportSettings()

            Text(
                text = stringResource(R.string.version_format, versionName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
