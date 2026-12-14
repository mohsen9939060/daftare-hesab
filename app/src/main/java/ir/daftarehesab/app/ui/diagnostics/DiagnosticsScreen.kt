package ir.daftarehesab.app.ui.diagnostics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.core.format.MoneyParseError
import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.launch

/**
 * Developer-facing page that proves the data layer works on this phone: today's Jalali date,
 * live amount parsing/formatting, and the database self-test.
 */
@Composable
fun DiagnosticsScreen(
    digitStyle: DigitStyle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var amountText by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<CheckResult>?>(null) }
    var running by remember { mutableStateOf(false) }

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
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_back), style = MaterialTheme.typography.labelLarge)
            }

            SectionTitle(
                title = stringResource(R.string.diag_title),
                hint = stringResource(R.string.diag_hint),
            )

            // --- Date ---
            Column(verticalArrangement = spacedBy(6.dp)) {
                SectionTitle(title = stringResource(R.string.diag_section_date))
                val today = remember { JalaliDate.today() }
                Text(
                    text = stringResource(
                        R.string.diag_date_jalali,
                        DateText.long(context.resources, today, digitStyle, withWeekday = true),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(
                        R.string.diag_date_numeric,
                        DateText.numeric(today, digitStyle),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.diag_date_gregorian,
                        DateText.iso(today.toLocalDate(), digitStyle),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // --- Money ---
            Column(verticalArrangement = spacedBy(10.dp)) {
                SectionTitle(title = stringResource(R.string.diag_section_money))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.diag_money_input_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                val parsed = MoneyParser.parse(amountText)
                val message: String
                val isError: Boolean
                when (parsed) {
                    is MoneyParseResult.Valid -> {
                        message = stringResource(
                            R.string.money_with_unit,
                            MoneyFormatter.format(parsed.amount, digitStyle),
                        )
                        isError = false
                    }
                    is MoneyParseResult.Invalid -> {
                        message = stringResource(
                            when (parsed.error) {
                                MoneyParseError.EMPTY -> R.string.money_error_empty
                                MoneyParseError.INVALID_CHARACTERS -> R.string.money_error_invalid
                                MoneyParseError.NOT_POSITIVE -> R.string.money_error_not_positive
                                MoneyParseError.TOO_LARGE -> R.string.money_error_too_large
                            },
                        )
                        isError = parsed.error != MoneyParseError.EMPTY
                    }
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isError) DaftarTheme.extra.debt else MaterialTheme.colorScheme.onBackground,
                )
            }

            // --- Database ---
            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(title = stringResource(R.string.diag_section_db))
                Button(
                    onClick = {
                        if (!running) {
                            running = true
                            scope.launch {
                                results = DatabaseSelfTest.run(context)
                                running = false
                            }
                        }
                    },
                    enabled = !running,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text(
                        text = stringResource(if (running) R.string.diag_running else R.string.diag_run_checks),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                results?.let { list ->
                    val failed = list.count { !it.passed }
                    Text(
                        text = if (failed == 0) {
                            stringResource(R.string.diag_all_passed)
                        } else {
                            stringResource(R.string.diag_some_failed, DigitMapper.localize(failed.toString(), digitStyle))
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (failed == 0) DaftarTheme.extra.credit else DaftarTheme.extra.debt,
                    )
                    list.forEach { CheckRow(it) }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(result: CheckResult) {
    val extra = DaftarTheme.extra
    val color = if (result.passed) extra.credit else extra.debt
    Column(verticalArrangement = spacedBy(2.dp)) {
        Row(horizontalArrangement = spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(if (result.passed) R.string.label_passed else R.string.label_failed),
                style = MaterialTheme.typography.labelMedium,
                color = color,
                modifier = Modifier
                    .background(if (result.passed) extra.creditContainer else extra.debtContainer, MaterialTheme.shapes.small)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
            Text(
                text = stringResource(result.nameRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (!result.passed && result.detail != null) {
            Text(
                text = result.detail,
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
    }
}
