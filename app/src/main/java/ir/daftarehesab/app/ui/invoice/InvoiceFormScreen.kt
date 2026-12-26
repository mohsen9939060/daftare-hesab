package ir.daftarehesab.app.ui.invoice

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser
import ir.daftarehesab.app.data.InvoiceInput
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.domain.DraftResult
import ir.daftarehesab.app.domain.InvoiceDraftParser
import ir.daftarehesab.app.domain.InvoiceError
import ir.daftarehesab.app.domain.InvoiceException
import ir.daftarehesab.app.domain.InvoiceMath
import ir.daftarehesab.app.domain.LedgerValidator
import ir.daftarehesab.app.domain.LineDraft
import ir.daftarehesab.app.domain.ValidationError
import ir.daftarehesab.app.domain.ValidationException
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.DateField
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ir.daftarehesab.app.ui.components.announced
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Write or edit an invoice of one customer: items (typed or picked from the saved list), discount,
 * date, note, and whether the total is also recorded as a purchase in the customer's account.
 */
@Composable
fun InvoiceFormScreen(
    invoices: InvoiceRepository,
    ledger: LedgerRepository,
    customerId: Long,
    invoiceId: Long?,
    digitStyle: DigitStyle,
    onDone: (previewInvoiceId: Long?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val resources = LocalContext.current.resources
    val scope = rememberCoroutineScope()
    val isEdit = invoiceId != null
    val today = remember { JalaliDate.today() }

    var lines by rememberSaveable(stateSaver = LineDraftListSaver) { mutableStateOf(listOf(LineDraft(1, "", "1", ""))) }
    var discountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var dateEpochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var registerDebt by rememberSaveable { mutableStateOf(true) }
    var invoiceNumber by rememberSaveable { mutableStateOf(0) }
    var loaded by rememberSaveable { mutableStateOf(!isEdit) }
    var customerName by rememberSaveable { mutableStateOf("") }

    var problem by remember { mutableStateOf<InvoiceException?>(null) }
    var validationError by remember { mutableStateOf<ValidationError?>(null) }
    var saveFailed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var justSavedKey by remember { mutableStateOf<Long?>(null) }

    val savedItems by remember { invoices.observeSavedItems() }.collectAsState(initial = emptyList())

    LaunchedEffect(customerId) {
        if (customerName.isEmpty()) customerName = ledger.getCustomer(customerId)?.name.orEmpty()
    }
    LaunchedEffect(invoiceId) {
        if (invoiceId != null && !loaded) {
            val existing = invoices.getInvoice(invoiceId)
            if (existing == null) {
                onBack()
            } else {
                lines = existing.items.mapIndexed { i, item ->
                    LineDraft(
                        key = i + 1L,
                        name = item.name,
                        quantity = DigitMapper.localize(item.quantity.toString(), digitStyle),
                        unitPrice = DigitMapper.localize(item.unitPrice.toString(), digitStyle),
                    )
                }.ifEmpty { listOf(LineDraft(1, "", "1", "")) }
                discountText = if (existing.invoice.discount > 0) DigitMapper.localize(existing.invoice.discount.toString(), digitStyle) else ""
                note = existing.invoice.note.orEmpty()
                dateEpochDay = existing.invoice.dateEpochDay
                registerDebt = existing.invoice.transactionId != null
                invoiceNumber = existing.invoice.number
                loaded = true
            }
        }
    }

    fun nextKey(): Long = (lines.maxOfOrNull { it.key } ?: 0L) + 1

    fun clearProblems() {
        problem = null
        validationError = null
        saveFailed = false
    }

    fun save(openPreview: Boolean) {
        if (saving) return
        clearProblems()
        val parsed = InvoiceDraftParser.parse(lines, discountText)
        if (parsed is DraftResult.Failed) {
            problem = parsed.error
            return
        }
        val ok = parsed as DraftResult.Ok
        val input = InvoiceInput(customerId, dateEpochDay, ok.lines, ok.discount, note, registerDebt)
        val debtNote: (Int) -> String = { number ->
            resources.getString(R.string.invoice_debt_note, DigitMapper.localize(number.toString(), digitStyle))
        }
        saving = true
        scope.launch {
            try {
                val result: Result<Long> = if (invoiceId == null) {
                    invoices.createInvoice(input, debtNote)
                } else {
                    invoices.updateInvoice(invoiceId, input, debtNote).map { invoiceId }
                }
                result.onSuccess { id -> onDone(if (openPreview) id else null) }.onFailure { e ->
                    when (e) {
                        is InvoiceException -> problem = e
                        is ValidationException -> validationError = e.error
                        else -> saveFailed = true
                    }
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

    fun saveLineToList(index: Int) {
        val draft = lines.getOrNull(index) ?: return
        clearProblems()
        val name = LedgerValidator.normalizeName(draft.name)
        val price = (MoneyParser.parseAllowZero(draft.unitPrice) as? MoneyParseResult.Valid)?.amount
        when {
            name.isEmpty() -> problem = InvoiceException(InvoiceError.NAME_EMPTY, index)
            price == null || price > InvoiceMath.MAX_UNIT_PRICE -> problem = InvoiceException(InvoiceError.PRICE_INVALID, index)
            else -> scope.launch {
                invoices.saveItem(name, price)
                    .onSuccess { justSavedKey = draft.key }
                    .onFailure { e -> problem = (e as? InvoiceException)?.let { InvoiceException(it.error, index) } }
            }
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
                text = stringResource(if (isEdit) R.string.invoice_form_title_edit else R.string.invoice_form_title_new),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            if (!loaded) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                if (customerName.isNotEmpty()) {
                    Text(
                        stringResource(R.string.invoice_customer, customerName),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                if (isEdit && invoiceNumber > 0) {
                    Text(
                        stringResource(R.string.invoice_number_label, DigitMapper.localize(invoiceNumber.toString(), digitStyle)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DateField(dateEpochDay = dateEpochDay, onDateChange = { dateEpochDay = it }, digitStyle = digitStyle)

                SectionTitle(title = stringResource(R.string.section_invoice_items))
                lines.forEachIndexed { index, draft ->
                    val rowError = problem?.takeIf { it.lineIndex == index }?.let { stringResource(it.error.messageRes()) }
                    InvoiceLineEditor(
                        draft = draft,
                        digitStyle = digitStyle,
                        errorText = rowError,
                        justSaved = justSavedKey == draft.key,
                        onChange = { changed ->
                            lines = lines.map { if (it.key == draft.key) changed else it }
                            justSavedKey = null
                            problem = null
                        },
                        onSaveToList = { saveLineToList(index) },
                        onRemove = {
                            val rest = lines.filterNot { it.key == draft.key }
                            lines = rest.ifEmpty { listOf(LineDraft(nextKey(), "", "1", "")) }
                            problem = null
                        },
                    )
                }

                OutlinedButton(
                    onClick = { lines = lines + LineDraft(nextKey(), "", "1", "") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.action_add_item), style = MaterialTheme.typography.labelLarge) }
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.action_add_saved_item), style = MaterialTheme.typography.labelLarge) }

                // --- general problems (not tied to a row) ---
                val generalError = problem?.takeIf { it.lineIndex == null }
                if (generalError != null && generalError.error != InvoiceError.DISCOUNT_INVALID) {
                    Text(stringResource(generalError.error.messageRes()), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt, modifier = Modifier.announced())
                }

                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.take(25); problem = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_discount)) },
                    isError = generalError?.error == InvoiceError.DISCOUNT_INVALID,
                    supportingText = {
                        if (generalError?.error == InvoiceError.DISCOUNT_INVALID) Text(stringResource(R.string.invoice_error_discount))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                // --- live totals ---
                val live = InvoiceDraftParser.parse(lines, discountText)
                if (live is DraftResult.Ok) {
                    val subtotal = InvoiceMath.subtotal(live.lines)
                    val total = InvoiceMath.total(subtotal, live.discount)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = DaftarTheme.extra.debtContainer,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.invoice_subtotal, stringResource(R.string.money_with_unit, MoneyFormatter.format(subtotal, digitStyle))),
                                style = MaterialTheme.typography.bodyLarge,
                                color = DaftarTheme.extra.debt,
                            )
                            if (live.discount > 0) {
                                Text(
                                    stringResource(R.string.invoice_discount_line, stringResource(R.string.money_with_unit, MoneyFormatter.format(live.discount, digitStyle))),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = DaftarTheme.extra.debt,
                                )
                            }
                            Text(
                                stringResource(R.string.invoice_total, stringResource(R.string.money_with_unit, MoneyFormatter.format(total, digitStyle))),
                                style = MaterialTheme.typography.headlineMedium,
                                color = DaftarTheme.extra.debt,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(LedgerValidator.MAX_NOTE_LENGTH + 50); validationError = null },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 5,
                    label = { Text(stringResource(R.string.field_invoice_note)) },
                    isError = validationError == ValidationError.NOTE_TOO_LONG,
                    supportingText = {
                        if (validationError == ValidationError.NOTE_TOO_LONG) Text(stringResource(R.string.error_note_too_long))
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.switch_register_debt), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(stringResource(R.string.switch_register_debt_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = registerDebt, onCheckedChange = { registerDebt = it; problem = null })
                }

                if (problem?.error == InvoiceError.TOTAL_NOT_POSITIVE_FOR_DEBT) {
                    Text(stringResource(R.string.invoice_error_debt_total), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt, modifier = Modifier.announced())
                }
                if (validationError != null && validationError != ValidationError.NOTE_TOO_LONG || saveFailed) {
                    Text(stringResource(R.string.error_save_failed), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt, modifier = Modifier.announced())
                }

                Button(
                    onClick = { save(openPreview = false) },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                ) { Text(stringResource(R.string.action_save), style = MaterialTheme.typography.labelLarge) }
                OutlinedButton(
                    onClick = { save(openPreview = true) },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.action_save_and_send), style = MaterialTheme.typography.labelLarge) }

                if (isEdit) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.action_delete_invoice), style = MaterialTheme.typography.labelLarge, color = DaftarTheme.extra.debt)
                    }
                }
            }
        }
    }

    if (showPicker) {
        SavedItemPickerDialog(
            items = savedItems,
            digitStyle = digitStyle,
            onPick = { item ->
                val row = LineDraft(nextKey(), item.name, DigitMapper.localize("1", digitStyle), DigitMapper.localize(item.unitPrice.toString(), digitStyle))
                // Replace a still-empty first row instead of leaving it blank above the picked item.
                lines = if (lines.size == 1 && lines[0].isBlank) listOf(row) else lines + row
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }

    if (confirmDelete && invoiceId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dialog_delete_invoice_title)) },
            text = {
                Text(stringResource(if (registerDebt) R.string.dialog_delete_invoice_message_debt else R.string.dialog_delete_invoice_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            try {
                                invoices.deleteInvoice(invoiceId)
                                onDone(null)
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
