package ir.daftarehesab.app.ui.customerdetail

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.domain.BalanceStatus
import ir.daftarehesab.app.domain.Statement
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.domain.ValidationError
import ir.daftarehesab.app.domain.ValidationException
import ir.daftarehesab.app.reminder.PromiseScheduler
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.reminder.ReminderSender
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlin.math.abs
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

private sealed interface DetailState {
    data object Loading : DetailState
    data class Failed(val detail: String) : DetailState
    data class Loaded(val customer: CustomerWithBalance?) : DetailState
}

/**
 * One customer's page: current balance, the two big action buttons, and the full statement
 * (every transaction, newest first, with the balance after it). Tapping a transaction edits it.
 */
@Composable
fun CustomerDetailScreen(
    repository: LedgerRepository,
    invoiceRepository: InvoiceRepository,
    customerId: Long,
    digitStyle: DigitStyle,
    onRecord: (TransactionType) -> Unit,
    onEditTransaction: (Long) -> Unit,
    onEditCustomer: () -> Unit,
    onRemind: () -> Unit,
    onNewInvoice: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    onShareInvoice: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var attempt by remember { mutableIntStateOf(0) }
    val customerFlow = remember(customerId, attempt) {
        repository.observeCustomer(customerId)
            .map<CustomerWithBalance?, DetailState> { DetailState.Loaded(it) }
            .catch { emit(DetailState.Failed(it.message ?: it.javaClass.simpleName)) }
    }
    val state by customerFlow.collectAsState(initial = DetailState.Loading)
    val transactionFlow = remember(customerId, attempt) {
        repository.observeTransactions(customerId).catch { emit(emptyList()) }
    }
    val transactions by transactionFlow.collectAsState(initial = emptyList())
    val statement = remember(transactions) { Statement.build(transactions) }
    val invoiceFlow = remember(customerId) { invoiceRepository.observeInvoices(customerId).catch { emit(emptyList()) } }
    val invoices by invoiceFlow.collectAsState(initial = emptyList())

    // --- payment promise + notification permission ---
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var promiseError by remember { mutableStateOf<ValidationError?>(null) }
    var permissionRound by remember { mutableIntStateOf(0) }
    val notificationsEnabled = remember(permissionRound) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionRound++
    }
    val promiseErrorText = when (promiseError) {
        ValidationError.PROMISE_IN_PAST -> stringResource(R.string.promise_past_error)
        null -> null
        else -> stringResource(R.string.error_save_failed)
    }

    // The customer was deleted while this page was open.
    val loaded = state as? DetailState.Loaded
    LaunchedEffect(loaded) {
        if (loaded != null && loaded.customer == null) onBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (val s = state) {
            DetailState.Loading -> CircularProgressIndicator(modifier = Modifier.padding(48.dp))
            is DetailState.Failed -> Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(14.dp),
            ) {
                BackButton(onClick = onBack)
                Text(
                    stringResource(R.string.customers_error),
                    style = MaterialTheme.typography.bodyLarge,
                    color = DaftarTheme.extra.debt,
                    textAlign = TextAlign.Center,
                )
                Text(s.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { attempt++ }, modifier = Modifier.heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.labelLarge)
                }
            }
            is DetailState.Loaded -> {
                val customer = s.customer
                if (customer != null) {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = spacedBy(10.dp),
                    ) {
                        item {
                            Header(
                                customer = customer,
                                digitStyle = digitStyle,
                                notificationsEnabled = notificationsEnabled,
                                promiseError = promiseErrorText,
                                onBack = onBack,
                                onRecord = onRecord,
                                onEditCustomer = onEditCustomer,
                                onRemind = onRemind,
                                onSetPromise = { day ->
                                    scope.launch {
                                        val result = repository.setPromise(customer.id, day)
                                        promiseError = (result.exceptionOrNull() as? ValidationException)?.error
                                        if (result.isSuccess) {
                                            if (Build.VERSION.SDK_INT >= 33 && !notificationsEnabled) {
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            PromiseScheduler.runNow(context)
                                        }
                                    }
                                },
                                onClearPromise = {
                                    scope.launch {
                                        repository.setPromise(customer.id, null)
                                        promiseError = null
                                    }
                                },
                            )
                        }
                        item {
                            InvoiceSection(
                                invoices = invoices,
                                digitStyle = digitStyle,
                                onNewInvoice = onNewInvoice,
                                onOpenInvoice = onOpenInvoice,
                                onShareInvoice = onShareInvoice,
                            )
                        }
                        if (statement.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.statement_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                )
                            }
                        } else {
                            items(statement, key = { it.transaction.id }) { row ->
                                TransactionRow(row, digitStyle, onClick = { onEditTransaction(row.transaction.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    customer: CustomerWithBalance,
    digitStyle: DigitStyle,
    notificationsEnabled: Boolean,
    promiseError: String?,
    onBack: () -> Unit,
    onRecord: (TransactionType) -> Unit,
    onEditCustomer: () -> Unit,
    onRemind: () -> Unit,
    onSetPromise: (Long) -> Unit,
    onClearPromise: () -> Unit,
) {
    val extra = DaftarTheme.extra
    val colors = MaterialTheme.colorScheme
    val status = BalanceStatus.of(customer.balance)
    val amountColor = when (status) {
        BalanceStatus.DEBTOR -> extra.debt
        BalanceStatus.CREDITOR -> extra.credit
        BalanceStatus.SETTLED -> colors.onSurfaceVariant
    }
    val container = when (status) {
        BalanceStatus.DEBTOR -> extra.debtContainer
        BalanceStatus.CREDITOR -> extra.creditContainer
        BalanceStatus.SETTLED -> colors.surfaceVariant
    }
    val statusLabel = stringResource(
        when (status) {
            BalanceStatus.DEBTOR -> R.string.label_debtor
            BalanceStatus.CREDITOR -> R.string.label_creditor
            BalanceStatus.SETTLED -> R.string.label_settled
        },
    )

    Column(verticalArrangement = spacedBy(16.dp)) {
        BackButton(onClick = onBack)

        Column(verticalArrangement = spacedBy(2.dp)) {
            Text(
                customer.name,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            if (!customer.phone.isNullOrBlank()) {
                Text(customer.phone, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                CallButton(customer.phone)
            }
            if (!customer.note.isNullOrBlank()) {
                Text(customer.note, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = container,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.detail_balance_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = amountColor,
                )
                if (status != BalanceStatus.SETTLED) {
                    Text(
                        stringResource(R.string.money_with_unit, MoneyFormatter.format(abs(customer.balance), digitStyle)),
                        style = MaterialTheme.typography.headlineMedium,
                        color = amountColor,
                    )
                }
                Text(statusLabel, style = MaterialTheme.typography.titleMedium, color = amountColor)
            }
        }

        Row(horizontalArrangement = spacedBy(12.dp)) {
            Button(
                onClick = { onRecord(TransactionType.PURCHASE) },
                modifier = Modifier.weight(1f).heightIn(min = 72.dp),
                colors = ButtonDefaults.buttonColors(containerColor = extra.debt, contentColor = colors.background),
            ) {
                Text(
                    stringResource(R.string.action_record_purchase),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = { onRecord(TransactionType.PAYMENT) },
                modifier = Modifier.weight(1f).heightIn(min = 72.dp),
                colors = ButtonDefaults.buttonColors(containerColor = extra.credit, contentColor = colors.background),
            ) {
                Text(
                    stringResource(R.string.action_record_payment),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (status == BalanceStatus.DEBTOR) {
            OutlinedButton(
                onClick = onRemind,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.action_remind), style = MaterialTheme.typography.labelLarge)
            }
            PromiseSection(
                promiseEpochDay = customer.promiseDateEpochDay,
                digitStyle = digitStyle,
                notificationsEnabled = notificationsEnabled,
                errorMessage = promiseError,
                onSetPromise = onSetPromise,
                onClearPromise = onClearPromise,
            )
        }

        OutlinedButton(
            onClick = onEditCustomer,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text(stringResource(R.string.action_edit_customer), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Opens the dialer for the customer's number. Phones without a dialer (some tablets) get a short notice. */
@Composable
private fun CallButton(phone: String) {
    val context = LocalContext.current
    val noApp = stringResource(R.string.call_no_app)
    OutlinedButton(
        onClick = {
            if (!ReminderSender.dial(context, phone)) Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
        },
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.action_call), style = MaterialTheme.typography.labelLarge)
    }
}
