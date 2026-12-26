package ir.daftarehesab.app.ui.invoice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.core.format.MoneyParseResult
import ir.daftarehesab.app.core.format.MoneyParser
import ir.daftarehesab.app.domain.InvoiceMath
import ir.daftarehesab.app.domain.LineDraft
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.components.announced

/** One editable invoice row: name, quantity, unit price, its live total, "save to list" and "remove". */
@Composable
fun InvoiceLineEditor(
    draft: LineDraft,
    digitStyle: DigitStyle,
    errorText: String?,
    justSaved: Boolean,
    onChange: (LineDraft) -> Unit,
    onSaveToList: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quantity = (MoneyParser.parse(draft.quantity) as? MoneyParseResult.Valid)?.amount
    val price = (MoneyParser.parseAllowZero(draft.unitPrice) as? MoneyParseResult.Valid)?.amount
    val lineTotal = if (quantity != null && price != null && quantity <= InvoiceMath.MAX_QUANTITY && price <= InvoiceMath.MAX_UNIT_PRICE) {
        quantity * price
    } else {
        null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (errorText != null) 2.dp else 1.dp, if (errorText != null) DaftarTheme.extra.debt else DaftarTheme.extra.divider),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onChange(draft.copy(name = it.take(InvoiceMath.MAX_NAME_LENGTH + 20))) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.field_item_name)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                textStyle = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.quantity,
                    onValueChange = { onChange(draft.copy(quantity = it.take(10))) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_item_qty)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                OutlinedTextField(
                    value = draft.unitPrice,
                    onValueChange = { onChange(draft.copy(unitPrice = it.take(25))) },
                    modifier = Modifier.weight(2f),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_item_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
            }
            if (lineTotal != null) {
                Text(
                    stringResource(R.string.item_line_total, stringResource(R.string.money_with_unit, MoneyFormatter.format(lineTotal, digitStyle))),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (errorText != null) {
                Text(errorText, style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt, modifier = Modifier.announced())
            }
            Row(horizontalArrangement = spacedBy(8.dp)) {
                OutlinedButton(onClick = onSaveToList, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(
                        stringResource(if (justSaved) R.string.item_saved else R.string.action_save_item),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(onClick = onRemove, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_remove_item), style = MaterialTheme.typography.labelLarge, color = DaftarTheme.extra.debt)
                }
            }
        }
    }
}
