package ir.daftarehesab.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.data.backup.BackupData
import ir.daftarehesab.app.data.backup.BackupException
import ir.daftarehesab.app.data.backup.BackupFiles
import ir.daftarehesab.app.data.backup.BackupProblem
import ir.daftarehesab.app.export.xlsx.ExcelExport
import ir.daftarehesab.app.export.xlsx.ExcelLabels
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.DaftarTheme
import java.io.IOException
import kotlinx.coroutines.launch

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

/** A one-line result under the buttons. */
private data class Notice(@StringRes val text: Int, val isError: Boolean)

/**
 * Backup (save to a file you choose, for example on Drive or a memory card), restore from such a file,
 * and an Excel copy of customers, transactions and invoices. Everything goes through Android's file picker:
 * the app needs no storage permission and sends nothing anywhere by itself.
 */
@Composable
fun BackupSettings(
    files: BackupFiles,
    digitStyle: DigitStyle,
    rightToLeft: Boolean,
    backupAllowed: Boolean,
    onUpgrade: () -> Unit,
    onRestored: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<Notice?>(null) }
    // A checked backup waiting for the person's confirmation. Never saved across rotation.
    var pending by remember { mutableStateOf<BackupData?>(null) }
    var showUpgrade by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run(scope, { busy = it }, { notice = it }, R.string.backup_saved, R.string.backup_failed) { files.saveBackup(uri) }
    }
    val excelLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(XLSX_MIME)) { uri ->
        if (uri != null) run(scope, { busy = it }, { notice = it }, R.string.excel_saved, R.string.excel_failed) {
            files.saveExcel(uri, excelLabels(context), rightToLeft)
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            notice = null
            scope.launch {
                try {
                    pending = files.readBackup(uri)
                } catch (e: BackupException) {
                    notice = Notice(problemText(e.problem), true)
                } catch (e: IOException) {
                    notice = Notice(R.string.restore_read_failed, true)
                } catch (e: SecurityException) {
                    notice = Notice(R.string.restore_read_failed, true)
                } catch (e: OutOfMemoryError) {
                    notice = Notice(R.string.restore_too_big, true)
                }
                busy = false
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = spacedBy(12.dp)) {
        SectionTitle(
            title = stringResource(R.string.section_backup),
            hint = stringResource(R.string.section_backup_hint),
        )
        BackupButton(R.string.backup_save, enabled = !busy) {
            notice = null
            if (backupAllowed) saveLauncher.launch(files.suggestedName("json")) else showUpgrade = true
        }
        BackupButton(R.string.backup_restore, enabled = !busy) { notice = null; openLauncher.launch(arrayOf("*/*")) }
        BackupButton(R.string.backup_excel, enabled = !busy) {
            notice = null
            if (backupAllowed) excelLauncher.launch(files.suggestedName("xlsx")) else showUpgrade = true
        }
        notice?.let {
            Text(
                text = stringResource(it.text),
                style = MaterialTheme.typography.bodyLarge,
                color = if (it.isError) DaftarTheme.extra.debt else DaftarTheme.extra.credit,
            )
        }
    }

    if (showUpgrade) {
        AlertDialog(
            onDismissRequest = { showUpgrade = false },
            title = { Text(stringResource(R.string.upgrade_action)) },
            text = { Text(stringResource(R.string.backup_locked)) },
            confirmButton = {
                TextButton(onClick = { showUpgrade = false; onUpgrade() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.upgrade_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpgrade = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.upgrade_close))
                }
            },
        )
    }

    pending?.let { data ->
        val counts = data.counts
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.restore_confirm_body,
                        DigitMapper.localize(counts.customers.toString(), digitStyle),
                        DigitMapper.localize(counts.transactions.toString(), digitStyle),
                        DigitMapper.localize(counts.invoices.toString(), digitStyle),
                        DigitMapper.localize(ExcelExport.dateText(data.createdAtMillis / MILLIS_PER_DAY), digitStyle),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        run(scope, { busy = it }, { notice = it }, R.string.restore_done, R.string.restore_failed, onSuccess = onRestored) {
                            files.restore(data)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.restore_confirm_action), color = DaftarTheme.extra.debt) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
private fun BackupButton(@StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    }
}

@StringRes
private fun problemText(problem: BackupProblem): Int = when (problem) {
    BackupProblem.NOT_A_BACKUP -> R.string.restore_not_backup
    BackupProblem.TOO_NEW -> R.string.restore_too_new
    BackupProblem.DAMAGED -> R.string.restore_damaged
    BackupProblem.TOO_BIG -> R.string.restore_too_big
}

/** Runs [work] with the busy flag on, then reports success or failure as a short notice. */
private fun run(
    scope: kotlinx.coroutines.CoroutineScope,
    setBusy: (Boolean) -> Unit,
    setNotice: (Notice?) -> Unit,
    @StringRes success: Int,
    @StringRes failure: Int,
    onSuccess: () -> Unit = {},
    work: suspend () -> Unit,
) {
    setBusy(true)
    setNotice(null)
    scope.launch {
        try {
            work()
            setNotice(Notice(success, false))
            onSuccess()
        } catch (e: BackupException) {
            setNotice(Notice(failure, true))
        } catch (e: IOException) {
            setNotice(Notice(failure, true))
        } catch (e: SecurityException) {
            setNotice(Notice(failure, true))
        } catch (e: IllegalStateException) {
            setNotice(Notice(failure, true))
        } catch (e: android.database.sqlite.SQLiteException) {
            setNotice(Notice(failure, true))
        }
        setBusy(false)
    }
}

/** All the words of the spreadsheet in the language the app is showing right now. */
private fun excelLabels(c: Context) = ExcelLabels(
    sheetCustomers = c.getString(R.string.xl_sheet_customers),
    sheetTransactions = c.getString(R.string.xl_sheet_transactions),
    sheetInvoices = c.getString(R.string.xl_sheet_invoices),
    colName = c.getString(R.string.xl_col_name),
    colPhone = c.getString(R.string.xl_col_phone),
    colBalance = c.getString(R.string.xl_col_balance),
    colLastDate = c.getString(R.string.xl_col_last_date),
    colPromiseDate = c.getString(R.string.xl_col_promise_date),
    colNote = c.getString(R.string.xl_col_note),
    colDate = c.getString(R.string.xl_col_date),
    colCustomer = c.getString(R.string.xl_col_customer),
    colType = c.getString(R.string.xl_col_type),
    colAmount = c.getString(R.string.xl_col_amount),
    colMethod = c.getString(R.string.xl_col_method),
    colNumber = c.getString(R.string.xl_col_number),
    colTotal = c.getString(R.string.xl_col_total),
    colDiscount = c.getString(R.string.xl_col_discount),
    colDebt = c.getString(R.string.xl_col_debt),
    typePurchase = c.getString(R.string.xl_type_purchase),
    typePayment = c.getString(R.string.xl_type_payment),
    methodCash = c.getString(R.string.xl_method_cash),
    methodCard = c.getString(R.string.xl_method_card),
    methodCheque = c.getString(R.string.xl_method_cheque),
    yes = c.getString(R.string.xl_yes),
    no = c.getString(R.string.xl_no),
)
