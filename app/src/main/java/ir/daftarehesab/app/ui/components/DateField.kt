package ir.daftarehesab.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import ir.daftarehesab.app.ui.format.DateText

/**
 * "Date" section shared by the transaction and invoice forms: the chosen Persian date in words,
 * quick buttons for today and yesterday, and a button that opens the date picker.
 */
@Composable
fun DateField(
    dateEpochDay: Long,
    onDateChange: (Long) -> Unit,
    digitStyle: DigitStyle,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val today = remember { JalaliDate.today() }
    val current = remember(dateEpochDay) { runCatching { JalaliDate.fromEpochDay(dateEpochDay) }.getOrDefault(today) }
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = spacedBy(8.dp)) {
        SectionTitle(title = stringResource(R.string.field_date))
        Text(
            text = DateText.long(resources, current, digitStyle, withWeekday = true),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { onDateChange(today.toEpochDay()) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.date_today), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = { onDateChange(today.plusDays(-1).toEpochDay()) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.date_yesterday), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.date_change), style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showPicker) {
        JalaliDatePickerDialog(
            initial = current,
            digitStyle = digitStyle,
            onConfirm = { picked ->
                onDateChange(picked.toEpochDay())
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}
