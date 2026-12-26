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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.domain.BalanceStatus
import ir.daftarehesab.app.domain.StatementRow
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.transactions.labelRes
import kotlin.math.abs
import ir.daftarehesab.app.ui.components.isLargeFont

/** One line of the statement: type, date, note, amount and the running balance after it. */
@Composable
fun TransactionRow(
    row: StatementRow,
    digitStyle: DigitStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = DaftarTheme.extra
    val colors = MaterialTheme.colorScheme
    val tx = row.transaction
    val isPurchase = tx.type == TransactionType.PURCHASE
    val accent = if (isPurchase) extra.debt else extra.credit
    val accentContainer = if (isPurchase) extra.debtContainer else extra.creditContainer

    val typeText = stringResource(tx.type.labelRes())
    val methodText = tx.paymentMethod?.let { stringResource(it.labelRes()) }
    val typeLabel = if (methodText != null) "$typeText \u00B7 $methodText" else typeText

    val resources = LocalContext.current.resources
    val dateText = runCatching { JalaliDate.fromEpochDay(tx.dateEpochDay) }.getOrNull()
        ?.let { DateText.long(resources, it, digitStyle) }.orEmpty()

    val balanceText = when (BalanceStatus.of(row.balanceAfter)) {
        BalanceStatus.DEBTOR -> stringResource(
            R.string.statement_balance_after,
            stringResource(R.string.money_with_unit, MoneyFormatter.format(abs(row.balanceAfter), digitStyle)),
            stringResource(R.string.label_debtor),
        )
        BalanceStatus.CREDITOR -> stringResource(
            R.string.statement_balance_after,
            stringResource(R.string.money_with_unit, MoneyFormatter.format(abs(row.balanceAfter), digitStyle)),
            stringResource(R.string.label_creditor),
        )
        BalanceStatus.SETTLED -> stringResource(R.string.statement_balance_settled)
    }

    Surface(
        modifier = modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, extra.divider),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(14.dp),
            verticalArrangement = spacedBy(6.dp),
        ) {
            val typeChip: @Composable () -> Unit = {
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier
                        .background(accentContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                )
            }
            val dateLabel: @Composable (Modifier) -> Unit = { textModifier ->
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = textModifier,
                )
            }
            val amount: @Composable () -> Unit = {
                Text(
                    text = stringResource(R.string.money_with_unit, MoneyFormatter.format(tx.amount, digitStyle)),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
            }
            if (isLargeFont()) {
                typeChip()
                dateLabel(Modifier)
                amount()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = spacedBy(10.dp)) {
                    typeChip()
                    dateLabel(Modifier.weight(1f))
                    amount()
                }
            }
            if (!tx.note.isNullOrBlank()) {
                Text(text = tx.note, style = MaterialTheme.typography.bodyMedium, color = colors.onBackground)
            }
            Text(text = balanceText, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
