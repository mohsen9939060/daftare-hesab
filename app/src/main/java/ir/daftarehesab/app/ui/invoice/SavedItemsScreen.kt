package ir.daftarehesab.app.ui.invoice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser
import ir.daftarehesab.app.data.DuplicateItemNameException
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.db.SavedItemEntity
import ir.daftarehesab.app.domain.InvoiceError
import ir.daftarehesab.app.domain.InvoiceException
import ir.daftarehesab.app.domain.InvoiceMath
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Manage the list of frequently used items and their usual prices. */
@Composable
fun SavedItemsScreen(
    invoices: InvoiceRepository,
    digitStyle: DigitStyle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val savedItems by remember { invoices.observeSavedItems() }.collectAsState(initial = null)
    // null = no dialog, id 0 = new item, other = editing that item
    var editing by remember { mutableStateOf<SavedItemEntity?>(null) }
    var adding by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = spacedBy(12.dp),
        ) {
            BackButton(onClick = onBack)
            SectionTitle(
                title = stringResource(R.string.saved_items_title),
                hint = stringResource(R.string.saved_items_hint),
            )
            val list = savedItems
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (list != null && list.isEmpty()) {
                    Text(
                        stringResource(R.string.saved_items_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                } else if (list != null) {
                    LazyColumn(verticalArrangement = spacedBy(8.dp)) {
                        items(list, key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { editing = item },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, DaftarTheme.extra.divider),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = spacedBy(12.dp),
                                ) {
                                    Text(item.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    Text(
                                        stringResource(R.string.money_with_unit, MoneyFormatter.format(item.unitPrice, digitStyle)),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = { adding = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
            ) { Text(stringResource(R.string.action_add_saved), style = MaterialTheme.typography.labelLarge) }
        }
    }

    if (adding || editing != null) {
        SavedItemDialog(
            invoices = invoices,
            item = editing,
            digitStyle = digitStyle,
            onClose = {
                adding = false
                editing = null
            },
        )
    }
}

@Composable
private fun SavedItemDialog(
    invoices: InvoiceRepository,
    item: SavedItemEntity?,
    digitStyle: DigitStyle,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(item?.name.orEmpty()) }
    var price by remember { mutableStateOf(item?.let { DigitMapper.localize(it.unitPrice.toString(), digitStyle) }.orEmpty()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(if (item == null) R.string.saved_item_dialog_new else R.string.saved_item_dialog_edit)) },
        text = {
            Column(verticalArrangement = spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(InvoiceMath.MAX_NAME_LENGTH + 20); errorRes = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_item_name)) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.take(25); errorRes = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_item_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                errorRes?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    val amount = (MoneyParser.parseAllowZero(price) as? MoneyParseResult.Valid)?.amount
                    if (amount == null) {
                        errorRes = InvoiceError.PRICE_INVALID.messageRes()
                        return@TextButton
                    }
                    busy = true
                    scope.launch {
                        try {
                            val result = if (item == null) invoices.saveItem(name, amount).map { } else invoices.updateSavedItem(item.id, name, amount)
                            result.onSuccess { onClose() }.onFailure { e ->
                                errorRes = when (e) {
                                    is InvoiceException -> e.error.messageRes()
                                    is DuplicateItemNameException -> R.string.saved_item_duplicate
                                    else -> R.string.error_save_failed
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            errorRes = R.string.error_save_failed
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text(stringResource(R.string.action_save), style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = {
            Row(horizontalArrangement = spacedBy(4.dp)) {
                if (item != null) {
                    TextButton(
                        modifier = Modifier.heightIn(min = 48.dp),
                        onClick = {
                            scope.launch {
                                invoices.deleteSavedItem(item.id)
                                onClose()
                            }
                        },
                    ) { Text(stringResource(R.string.action_delete_confirm), color = DaftarTheme.extra.debt) }
                }
                TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}
