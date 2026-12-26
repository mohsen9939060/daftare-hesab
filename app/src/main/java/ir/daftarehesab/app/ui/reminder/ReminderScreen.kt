package ir.daftarehesab.app.ui.reminder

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.domain.ReminderTemplate
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlin.math.abs
import ir.daftarehesab.app.ui.components.announced
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Prepares the debt reminder for one customer: the message is filled from the saved template and
 * can be edited before it is sent by SMS, WhatsApp or any other app.
 */
@Composable
fun ReminderScreen(
    repository: LedgerRepository,
    customerId: Long,
    template: String?,
    countryCode: String,
    digitStyle: DigitStyle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val customer by remember(customerId) { repository.observeCustomer(customerId) }.collectAsState(initial = null)
    val defaultTemplate = stringResource(R.string.reminder_default_template)

    var message by rememberSaveable { mutableStateOf("") }
    var prepared by rememberSaveable { mutableStateOf(false) }
    var sendFailed by remember { mutableStateOf(false) }

    val current = customer
    val unitText = current?.let {
        stringResource(R.string.money_with_unit, MoneyFormatter.format(abs(it.balance), digitStyle))
    }
    LaunchedEffect(current?.id) {
        if (!prepared && current != null && unitText != null) {
            message = ReminderTemplate.render(ReminderTemplate.effective(template, defaultTemplate), current.name, unitText)
            prepared = true
        }
    }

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
            verticalArrangement = spacedBy(16.dp),
        ) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(R.string.reminder_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            if (current == null || !prepared) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Text(current.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                if (unitText != null) {
                    Text(
                        stringResource(R.string.reminder_balance, unitText),
                        style = MaterialTheme.typography.titleMedium,
                        color = DaftarTheme.extra.debt,
                    )
                }
                SectionTitle(
                    title = stringResource(R.string.field_reminder_message),
                    hint = stringResource(R.string.reminder_hint),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = ReminderTemplate.clamp(it); sendFailed = false },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 10,
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                val phone = current.phone
                val canSend = message.isNotBlank()
                if (phone.isNullOrBlank()) {
                    Text(
                        stringResource(R.string.reminder_no_phone),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Button(
                        onClick = { sendFailed = !ReminderSender.sms(context, phone, message) },
                        enabled = canSend,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    ) { Text(stringResource(R.string.action_send_sms), style = MaterialTheme.typography.labelLarge) }
                    Button(
                        onClick = { sendFailed = !ReminderSender.whatsApp(context, phone, countryCode, message) },
                        enabled = canSend,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    ) { Text(stringResource(R.string.action_send_whatsapp), style = MaterialTheme.typography.labelLarge) }
                }
                OutlinedButton(
                    onClick = { sendFailed = !ReminderSender.share(context, message) },
                    enabled = canSend,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.action_send_other), style = MaterialTheme.typography.labelLarge) }

                if (sendFailed) {
                    Text(
                        stringResource(R.string.reminder_send_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaftarTheme.extra.debt,
                        modifier = Modifier.announced(),
                    )
                }
            }
        }
    }
}
