package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.ui.theme.DaftarTheme

/**
 * Static, non-interactive sample of the real ledger look (customer rows with red/green
 * balances and the two big action shapes), so each theme can be judged at a glance.
 * It shows no real data and has no click handlers on purpose.
 */
@Composable
fun PreviewCard(modifier: Modifier = Modifier) {
    val extra = DaftarTheme.extra
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.divider),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = spacedBy(12.dp),
        ) {
            SampleCustomerRow(
                name = stringResource(R.string.sample_customer_debtor),
                amount = stringResource(R.string.sample_amount_debt),
                statusLabel = stringResource(R.string.label_debtor),
                amountColor = extra.debt,
                chipColor = extra.debtContainer,
            )
            SampleCustomerRow(
                name = stringResource(R.string.sample_customer_creditor),
                amount = stringResource(R.string.sample_amount_credit),
                statusLabel = stringResource(R.string.label_creditor),
                amountColor = extra.credit,
                chipColor = extra.creditContainer,
            )
            Row(horizontalArrangement = spacedBy(12.dp)) {
                SampleActionShape(
                    text = stringResource(R.string.sample_action_purchase),
                    textColor = extra.debt,
                    fill = extra.debtContainer,
                    modifier = Modifier.weight(1f),
                )
                SampleActionShape(
                    text = stringResource(R.string.sample_action_payment),
                    textColor = extra.credit,
                    fill = extra.creditContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SampleCustomerRow(
    name: String,
    amount: String,
    statusLabel: String,
    amountColor: Color,
    chipColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.take(1),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                color = amountColor,
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = amountColor,
                modifier = Modifier
                    .background(chipColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun SampleActionShape(
    text: String,
    textColor: Color,
    fill: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .background(fill, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = textColor,
        )
    }
}
