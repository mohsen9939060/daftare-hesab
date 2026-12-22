package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.license.LicenseState
import ir.daftarehesab.app.ui.components.SectionTitle

/** One line in Settings: which version this is, and a button to the license screen. */
@Composable
fun LicenseSummary(state: LicenseState, onOpenLicense: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = spacedBy(12.dp)) {
        SectionTitle(
            title = stringResource(R.string.license_title),
            hint = stringResource(if (state.isPro) R.string.license_summary_pro else R.string.license_summary_free),
        )
        OutlinedButton(onClick = onOpenLicense, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.license_manage), style = MaterialTheme.typography.labelLarge)
        }
    }
}
