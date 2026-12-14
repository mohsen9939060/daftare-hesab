package ir.daftarehesab.app.ui.transactions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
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
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.domain.LedgerValidator
import ir.daftarehesab.app.domain.PaymentMethod
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.domain.ValidationError
import ir.daftarehesab.app.domain.ValidationException
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.ChoiceChip
import ir.daftarehesab.app.ui.components.JalaliDatePickerDialog
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Record or edit a purchase / payment of one customer: amount, Persian date, optional note and,
 * for payments, how it was paid. [transactionId] == null means "new".
 */
@Composable
fun TransactionFormScreen(
    repository: LedgerRepository,
    customerId: Long,
    transactionId: Long?,
    initialType: TransactionType,
    digitStyle: DigitStyle,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val resources = LocalContext.current.resources
    val scope = rememberCoroutineScope()
    val isEdit = transactionId != null
    val today = remember { JalaliDate.today() }

    var amountText by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(initialType) }
    var dateEpochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var method by rememberSaveable { mutableStateOf<PaymentMethod?>(PaymentMethod.CASH) }
    var note by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(!isEdit) }

    var amountError by remember { mutableStateOf<MoneyParseError?>(null) }
    var validationError by remember { mutableStateOf<ValidationError?>(null) }
    var saveFailed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(transactionId) {
        if (transactionId != null && !loaded) {
            val existing = repository.getTransaction(transactionId)
            if (existing == null) {
                onBack()
            } else {
                amountText = DigitMapper.localize(existing.amount.toString(), digitStyle)
                type = existing.type
                dateEpochDay = existing.dateEpochDay
                method = existing.paymentMethod ?: PaymentMethod.CASH
                note = existing.note.orEmpty()
                loaded = true
            }
        }
    }

    fun save() {
        if (saving) return
        val parsed = MoneyParser.parse(amountText)
        if (parsed is MoneyParseResult.Invalid) {
            amountError = parsed.error
            return
        }
        val amount = (parsed as MoneyParseResult.Valid).amount
        saving = true
        saveFailed = false
        validationError = null
        scope.launch {
            try {
                val chosenMethod = if (type == TransactionType.PAYMENT) method else null
                val result = if (transactionId == null) {
                    repository.addTransaction(customerId, type, amount, dateEpochDay, chosenMethod, note).map { }
                } else {
                    repository.updateTransaction(transactionId, type, amount, dateEpochDay, chosenMethod, note)
                }
                result.onSuccess { onDone() }.onFailure { e ->
                    validationError = (e as? ValidationException)?.error
                    saveFailed = validationError == null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                saveFailed = true
            } finally {
                saving = false
            }
        }
    }

    val currentDate = remember(dateEpochDay) { runCatching { JalaliDate.fromEpochDay(dateEpochDay) }.getOrDefault(today) }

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
            verticalArrangement = spacedBy(18.dp),
        ) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(
                    when {
                        isEdit -> R.string.tx_form_title_edit
                        type == TransactionType.PURCHASE -> R.string.tx_form_title_add_purchase
                        else -> R.string.tx_form_title_add_payment
                    },
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = if (type == TransactionType.PURCHASE) DaftarTheme.extra.debt else DaftarTheme.extra.credit,
            )

            if (!loaded) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Column(verticalArrangement = spacedBy(8.dp)) {
                    SectionTitle(title = stringResource(R.string.field_tx_type))
                    Row(modifier = Modifier.selectableGroup(), horizontalArrangement = spacedBy(8.dp)) {
                        TransactionType.entries.forEach { option ->
                            ChoiceChip(
                                text = stringResource(option.labelRes()),
                                selected = type == option,
                                onClick = { type = option },
                            )
                        }
                    }
                }

                // --- Amount ---
                val parsedNow = MoneyParser.parse(amountText)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.take(40); amountError = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_amount)) },
                    isError = amountError != null,
                    supportingText = {
                        val error = amountError
                        if (error != null) {
                            Text(stringResource(moneyErrorRes(error)))
                        } else if (parsedNow is MoneyParseResult.Valid) {
                            Text(
                                stringResource(R.string.money_with_unit, MoneyFormatter.format(parsedNow.amount, digitStyle)),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.titleLarge,
                )

                // --- Date ---
                Column(verticalArrangement = spacedBy(8.dp)) {
                    SectionTitle(title = stringResource(R.string.field_date))
                    Text(
                        text = DateText.long(resources, currentDate, digitStyle, withWeekday = true),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { dateEpochDay = today.toEpochDay() },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.date_today), style = MaterialTheme.typography.labelLarge) }
                        OutlinedButton(
                            onClick = { dateEpochDay = today.plusDays(-1).toEpochDay() },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.date_yesterday), style = MaterialTheme.typography.labelLarge) }
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.date_change), style = MaterialTheme.typography.labelLarge) }
                    }
                }

                // --- Payment method (payments only) ---
                if (type == TransactionType.PAYMENT) {
                    Column(verticalArrangement = spacedBy(8.dp)) {
                        SectionTitle(title = stringResource(R.string.field_payment_method))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                            horizontalArrangement = spacedBy(8.dp),
                        ) {
                            PaymentMethod.entries.forEach { option ->
                                ChoiceChip(
                                    text = stringResource(option.labelRes()),
                                    selected = method == option,
                                    onClick = { method = option },
                                )
                            }
                        }
                    }
                }

                // --- Note ---
                val noteError = validationError == ValidationError.NOTE_TOO_LONG
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(LedgerValidator.MAX_NOTE_LENGTH + 50); validationError = null },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 5,
                    label = { Text(stringResource(R.string.field_tx_note)) },
                    isError = noteError,
                    supportingText = { if (noteError) Text(stringResource(R.string.error_note_too_long)) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                if (saveFailed) {
                    Text(
                        stringResource(R.string.error_save_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaftarTheme.extra.debt,
                    )
                }

                Button(
                    onClick = { save() },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                ) { Text(stringResource(R.string.action_save), style = MaterialTheme.typography.labelLarge) }

                if (isEdit) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(
                            stringResource(R.string.action_delete_tx),
                            style = MaterialTheme.typography.labelLarge,
                            color = DaftarTheme.extra.debt,
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initial = currentDate,
            digitStyle = digitStyle,
            onConfirm = { picked ->
                dateEpochDay = picked.toEpochDay()
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (confirmDelete && transactionId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dialog_delete_tx_title)) },
            text = { Text(stringResource(R.string.dialog_delete_tx_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            try {
                                repository.deleteTransaction(transactionId)
                                onDone()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                saveFailed = true
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.action_delete_confirm), color = DaftarTheme.extra.debt) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private fun moneyErrorRes(error: MoneyParseError): Int = when (error) {
    MoneyParseError.EMPTY -> R.string.money_error_empty
    MoneyParseError.INVALID_CHARACTERS -> R.string.money_error_invalid
    MoneyParseError.NOT_POSITIVE -> R.string.money_error_not_positive
    MoneyParseError.TOO_LARGE -> R.string.money_error_too_large
}
