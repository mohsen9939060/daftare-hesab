package ir.daftarehesab.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.date.JalaliDateStepper
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * A Persian-calendar date chooser with large "+" and "-" buttons for day, month and year
 * (Material's own picker only knows the Gregorian calendar).
 */
@Composable
fun JalaliDatePickerDialog(
    initial: JalaliDate,
    digitStyle: DigitStyle,
    onConfirm: (JalaliDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var date by remember { mutableStateOf(initial) }
    val months = stringArrayResource(R.array.jalali_months)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.date_picker_title)) },
        text = {
            val steppers: @Composable () -> Unit = {
                Stepper(
                    label = stringResource(R.string.date_picker_day),
                    value = DigitMapper.localize(date.day.toString(), digitStyle),
                    onUp = { date = JalaliDateStepper.stepDay(date, 1) },
                    onDown = { date = JalaliDateStepper.stepDay(date, -1) },
                )
                Stepper(
                    label = stringResource(R.string.date_picker_month),
                    value = months[date.month - 1],
                    onUp = { date = JalaliDateStepper.stepMonth(date, 1) },
                    onDown = { date = JalaliDateStepper.stepMonth(date, -1) },
                )
                Stepper(
                    label = stringResource(R.string.date_picker_year),
                    value = DigitMapper.localize(date.year.toString(), digitStyle),
                    onUp = { date = JalaliDateStepper.stepYear(date, 1) },
                    onDown = { date = JalaliDateStepper.stepYear(date, -1) },
                )
            }
            // Three columns do not fit with a large font, so they are stacked and can scroll.
            if (isLargeFont()) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) { steppers() }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { steppers() }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(date) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.date_picker_ok), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

@Composable
private fun Stepper(label: String, value: String, onUp: () -> Unit, onDown: () -> Unit) {
    val increase = stringResource(R.string.date_picker_increase, label)
    val decrease = stringResource(R.string.date_picker_decrease, label)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(
            onClick = onUp,
            modifier = Modifier.widthIn(min = 64.dp).heightIn(min = 48.dp).semantics { contentDescription = increase },
            contentPadding = PaddingValues(0.dp),
        ) { Text(stringResource(R.string.symbol_plus), style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {}) }
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.announced())
        OutlinedButton(
            onClick = onDown,
            modifier = Modifier.widthIn(min = 64.dp).heightIn(min = 48.dp).semantics { contentDescription = decrease },
            contentPadding = PaddingValues(0.dp),
        ) { Text(stringResource(R.string.symbol_minus), style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {}) }
    }
}
