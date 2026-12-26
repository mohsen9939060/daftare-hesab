package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.diag.CrashStore
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.reminder.ReminderSender

/** Settings section that lets the person send or delete the last crash report. */
@Composable
fun SupportSettings() {
    val context = LocalContext.current
    val store = remember { CrashStore(context.filesDir) }
    var report by remember { mutableStateOf(store.read()) }

    Column(verticalArrangement = spacedBy(12.dp)) {
        SectionTitle(
            title = stringResource(R.string.section_support),
            hint = stringResource(if (report == null) R.string.support_no_crash else R.string.support_has_crash),
        )
        val saved = report
        if (saved != null) {
            OutlinedButton(
                onClick = { ReminderSender.share(context, saved) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.action_share_crash))
            }
            TextButton(
                onClick = {
                    store.clear()
                    report = null
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_delete_crash))
            }
        }
    }
}
