package ir.daftarehesab.app.ui.customers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.domain.BalanceStatus
import ir.daftarehesab.app.ui.format.DateText
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlin.math.abs
import androidx.compose.ui.semantics.clearAndSetSemantics
import ir.daftarehesab.app.ui.components.isLargeFont

/**
 * One customer in the list: initial, name, last transaction date, and the balance in red (owes)
 * or green (in credit). The status is also written as a word, so color is never the only signal.
 */
@Composable
fun CustomerRow(
    customer: CustomerWithBalance,
    digitStyle: DigitStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = DaftarTheme.extra
    val colors = MaterialTheme.colorScheme
    val status = BalanceStatus.of(customer.balance)
    val amountColor: Color
    val chipColor: Color
    val statusLabel: String
    when (status) {
        BalanceStatus.DEBTOR -> {
            amountColor = extra.debt
            chipColor = extra.debtContainer
            statusLabel = stringResource(R.string.label_debtor)
        }
        BalanceStatus.CREDITOR -> {
            amountColor = extra.credit
            chipColor = extra.creditContainer
            statusLabel = stringResource(R.string.label_creditor)
        }
        BalanceStatus.SETTLED -> {
            amountColor = colors.onSurfaceVariant
            chipColor = colors.surfaceVariant
            statusLabel = stringResource(R.string.label_settled)
        }
    }

    val lastText = customer.lastTransactionDay
        ?.let { day -> runCatching { JalaliDate.fromEpochDay(day) }.getOrNull() }
        ?.let { date -> stringResource(R.string.customer_last_transaction, DateText.numeric(date, digitStyle)) }
        ?: stringResource(R.string.customer_no_transactions)

    val large = isLargeFont()
    val balance: @Composable () -> Unit = {
        if (status != BalanceStatus.SETTLED) {
            Text(
                text = stringResource(
                    R.string.money_with_unit,
                    MoneyFormatter.format(abs(customer.balance), digitStyle),
                ),
                style = MaterialTheme.typography.titleMedium,
                color = amountColor,
            )
        }
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = amountColor,
            modifier = Modifier
                .background(chipColor, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, extra.divider),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
        ) {
            Box(
                // Decoration only: the full name is read right after it.
                modifier = Modifier.size(44.dp).background(colors.primaryContainer, CircleShape).clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = customer.name.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onPrimaryContainer,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lastText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = if (large) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // With a large system font the amount moves under the name instead of squeezing it.
                if (large) balance()
            }
            if (!large) Column(horizontalAlignment = Alignment.End) { balance() }
        }
    }
}
