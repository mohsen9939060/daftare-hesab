package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.domain.ReminderTemplate
import ir.daftarehesab.app.ui.components.SectionTitle

/**
 * Settings for debt reminders: the message template (with a live preview) and the country code
 * used to turn local numbers such as 0918... into international WhatsApp numbers.
 */
@Composable
fun ReminderSettings(
    template: String,
    onTemplateChange: (String) -> Unit,
    onTemplateReset: () -> Unit,
    countryCode: String,
    onCountryCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = spacedBy(12.dp)) {
        SectionTitle(
            title = stringResource(R.string.section_reminder),
            hint = stringResource(R.string.section_reminder_hint),
        )
        OutlinedTextField(
            value = template,
            onValueChange = { onTemplateChange(ReminderTemplate.clamp(it)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 8,
            label = { Text(stringResource(R.string.field_reminder_template)) },
            textStyle = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(
                R.string.reminder_preview,
                ReminderTemplate.render(
                    template,
                    stringResource(R.string.sample_customer_debtor),
                    stringResource(R.string.sample_amount_debt),
                ),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onTemplateReset, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.action_reset_template), style = MaterialTheme.typography.labelLarge)
        }

        SectionTitle(
            title = stringResource(R.string.section_country),
            hint = stringResource(R.string.section_country_hint),
        )
        OutlinedTextField(
            value = countryCode,
            onValueChange = { onCountryCodeChange(it.filter { ch -> ch in '0'..'9' }.take(4)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.field_country_code)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
    }
}
