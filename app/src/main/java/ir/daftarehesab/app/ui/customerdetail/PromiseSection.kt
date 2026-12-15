package ir.daftarehesab.app.ui.customerdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.ui.components.JalaliDatePickerDialog
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme

/**
 * "Payment promise" card of a debtor: shows the promised date, lets the person set, change or clear
 * it, and warns when notifications are switched off (so the day-of reminder could not be shown).
 */
@Composable
fun PromiseSection(
    promiseEpochDay: Long?,
    digitStyle: DigitStyle,
    notificationsEnabled: Boolean,
    errorMessage: String?,
    onSetPromise: (Long) -> Unit,
    onClearPromise: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    var showPicker by remember { mutableStateOf(false) }
    val today = remember { JalaliDate.today() }
    val promiseDate = promiseEpochDay?.let { runCatching { JalaliDate.fromEpochDay(it) }.getOrNull() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, DaftarTheme.extra.divider),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = spacedBy(8.dp)) {
            Text(
                stringResource(R.string.promise_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = if (promiseDate != null) {
                    stringResource(R.string.promise_date_label, DateText.long(resources, promiseDate, digitStyle, withWeekday = true))
                } else {
                    stringResource(R.string.promise_none)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (promiseDate != null && !notificationsEnabled) {
                Text(
                    stringResource(R.string.promise_notifications_off),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaftarTheme.extra.debt,
                )
            }
            if (errorMessage != null) {
                Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt)
            }
            Row(horizontalArrangement = spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(if (promiseDate == null) R.string.promise_set else R.string.promise_change),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (promiseDate != null) {
                    OutlinedButton(onClick = onClearPromise, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.promise_clear), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showPicker) {
        JalaliDatePickerDialog(
            initial = promiseDate ?: today.plusDays(1),
            digitStyle = digitStyle,
            onConfirm = { picked ->
                showPicker = false
                onSetPromise(picked.toEpochDay())
            },
            onDismiss = { showPicker = false },
        )
    }
}
