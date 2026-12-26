package ir.daftarehesab.app.ui.customerdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.data.db.InvoiceSummary
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.components.isLargeFont

/**
 * The invoices of one customer: a "new invoice" button and one row per invoice. Tapping a row edits the
 * invoice; the "preview / send" button under it opens the printable page to share.
 */
@Composable
fun InvoiceSection(
    invoices: List<InvoiceSummary>,
    digitStyle: DigitStyle,
    onNewInvoice: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    onShareInvoice: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = DaftarTheme.extra
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = spacedBy(10.dp)) {
        SectionTitle(title = stringResource(R.string.invoices_title))
        OutlinedButton(onClick = onNewInvoice, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.action_new_invoice), style = MaterialTheme.typography.labelLarge)
        }
        if (invoices.isEmpty()) {
            Text(stringResource(R.string.invoices_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        invoices.forEach { invoice ->
            val date = runCatching { JalaliDate.fromEpochDay(invoice.dateEpochDay) }.getOrNull()
                ?.let { DateText.numeric(it, digitStyle) }.orEmpty()
            val large = isLargeFont()
            val totals: @Composable () -> Unit = {
                Text(
                    stringResource(R.string.money_with_unit, MoneyFormatter.format(invoice.total, digitStyle)),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primary,
                )
                Text(
                    stringResource(if (invoice.registeredAsDebt) R.string.invoice_registered else R.string.invoice_not_registered),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (invoice.registeredAsDebt) extra.debt else colors.onSurfaceVariant,
                    modifier = Modifier
                        .background(if (invoice.registeredAsDebt) extra.debtContainer else colors.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, extra.divider),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onOpenInvoice(invoice.id) }
                            .heightIn(min = 64.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.invoice_row_title, DigitMapper.localize(invoice.number.toString(), digitStyle)),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onBackground,
                            )
                            Text(date, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            if (large) totals()
                        }
                        if (!large) Column(horizontalAlignment = Alignment.End) { totals() }
                    }
                    TextButton(
                        onClick = { onShareInvoice(invoice.id) },
                        modifier = Modifier.padding(horizontal = 6.dp).heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_preview_send), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        SectionTitle(title = stringResource(R.string.statement_title))
    }
}
