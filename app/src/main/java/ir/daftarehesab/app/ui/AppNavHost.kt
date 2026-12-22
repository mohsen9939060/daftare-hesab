package ir.daftarehesab.app.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.settings.SettingsStore
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.license.Entitlements
import ir.daftarehesab.app.core.license.LicenseState
import ir.daftarehesab.app.core.license.LicenseStore
import ir.daftarehesab.app.core.security.LockStore
import ir.daftarehesab.app.data.backup.BackupFiles
import ir.daftarehesab.app.data.InvoiceRepository
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.domain.SortOrder
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.ui.customerdetail.CustomerDetailScreen
import ir.daftarehesab.app.ui.customers.CustomerFormScreen
import ir.daftarehesab.app.ui.customers.CustomersScreen
import ir.daftarehesab.app.ui.diagnostics.DiagnosticsScreen
import ir.daftarehesab.app.ui.invoice.InvoiceFormScreen
import ir.daftarehesab.app.ui.invoice.InvoicePreviewScreen
import ir.daftarehesab.app.ui.invoice.SavedItemsScreen
import ir.daftarehesab.app.ui.license.LicenseScreen
import ir.daftarehesab.app.ui.reminder.ReminderScreen
import ir.daftarehesab.app.ui.reports.ReportsScreen
import ir.daftarehesab.app.ui.settings.SettingsScreen
import ir.daftarehesab.app.ui.theme.ThemeId
import ir.daftarehesab.app.ui.transactions.TransactionFormScreen
import kotlinx.coroutines.launch

/** The screens of the app. */
private enum class Screen { CUSTOMERS, CUSTOMER_DETAIL, CUSTOMER_FORM, TRANSACTION_FORM, REMINDER, INVOICE_FORM, INVOICE_PREVIEW, SAVED_ITEMS, REPORTS, SETTINGS, LICENSE, DIAGNOSTICS }

/**
 * Decides which screen is visible and where "Back" goes:
 * form/detail -> customers, transaction form, reminder, invoice form and invoice preview -> detail, settings and reports -> customers, saved items and check -> settings.
 * (A navigation library will be added when the screen graph outgrows this.)
 */
@Composable
fun AppNavHost(
    repository: LedgerRepository,
    invoiceRepository: InvoiceRepository,
    settings: SettingsStore,
    lockStore: LockStore,
    backupFiles: BackupFiles,
    licenseStore: LicenseStore,
    license: LicenseState,
    initialCustomerId: Long?,
    selectedTheme: ThemeId,
    onThemeSelected: (ThemeId) -> Unit,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    versionName: String,
) {
    // A tapped notification opens the customer's page directly.
    var screen by rememberSaveable { mutableStateOf(if (initialCustomerId != null) Screen.CUSTOMER_DETAIL else Screen.CUSTOMERS) }
    var selectedCustomerId by rememberSaveable { mutableStateOf(initialCustomerId) }
    var editingCustomerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingInvoiceId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newTransactionType by rememberSaveable { mutableStateOf(TransactionType.PURCHASE) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortOrder by rememberSaveable { mutableStateOf(SortOrder.HIGHEST_DEBT) }
    val scope = rememberCoroutineScope()
    var showCustomerLimit by remember { mutableStateOf(false) }

    // Each language has its own reminder text. `edited` is null while the language's default text is used.
    // (Deliberately not rememberSaveable: after a language change the new language's text must be shown.)
    val defaultTemplate = stringResource(R.string.reminder_default_template)
    var edited by remember(language.tag) { mutableStateOf(settings.reminderTemplate(language.tag)) }
    val templateText = edited ?: defaultTemplate
    var countryCode by rememberSaveable { mutableStateOf(settings.countryCode) }
    var businessName by rememberSaveable { mutableStateOf(settings.businessName) }
    var businessPhone by rememberSaveable { mutableStateOf(settings.businessPhone) }

    val customerId = selectedCustomerId
    when (screen) {
        Screen.CUSTOMERS -> CustomersScreen(
            repository = repository,
            digitStyle = language.digitStyle,
            query = query,
            onQueryChange = { query = it },
            sortOrder = sortOrder,
            onSortChange = { sortOrder = it },
            onAddCustomer = {
                // The free version keeps up to 20 customers; existing ones always stay usable.
                scope.launch {
                    if (license.entitlements.canAddCustomer(repository.customerCount())) {
                        editingCustomerId = null
                        screen = Screen.CUSTOMER_FORM
                    } else {
                        showCustomerLimit = true
                    }
                }
            },
            onOpenCustomer = { id ->
                selectedCustomerId = id
                screen = Screen.CUSTOMER_DETAIL
            },
            onOpenReports = { screen = Screen.REPORTS },
            onOpenSettings = { screen = Screen.SETTINGS },
        )

        Screen.CUSTOMER_DETAIL -> if (customerId == null) {
            LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
        } else {
            CustomerDetailScreen(
                repository = repository,
                invoiceRepository = invoiceRepository,
                customerId = customerId,
                digitStyle = language.digitStyle,
                onRecord = { type ->
                    editingTransactionId = null
                    newTransactionType = type
                    screen = Screen.TRANSACTION_FORM
                },
                onEditTransaction = { id ->
                    editingTransactionId = id
                    screen = Screen.TRANSACTION_FORM
                },
                onEditCustomer = {
                    editingCustomerId = customerId
                    screen = Screen.CUSTOMER_FORM
                },
                onRemind = { screen = Screen.REMINDER },
                onNewInvoice = {
                    editingInvoiceId = null
                    screen = Screen.INVOICE_FORM
                },
                onOpenInvoice = { id ->
                    editingInvoiceId = id
                    screen = Screen.INVOICE_FORM
                },
                onShareInvoice = { id ->
                    editingInvoiceId = id
                    screen = Screen.INVOICE_PREVIEW
                },
                onBack = { screen = Screen.CUSTOMERS },
            )
        }

        Screen.INVOICE_FORM -> if (customerId == null) {
            LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
        } else {
            InvoiceFormScreen(
                invoices = invoiceRepository,
                ledger = repository,
                customerId = customerId,
                invoiceId = editingInvoiceId,
                digitStyle = language.digitStyle,
                onDone = { previewId ->
                    if (previewId != null) {
                        editingInvoiceId = previewId
                        screen = Screen.INVOICE_PREVIEW
                    } else {
                        screen = Screen.CUSTOMER_DETAIL
                    }
                },
                onBack = { screen = Screen.CUSTOMER_DETAIL },
            )
        }

        Screen.INVOICE_PREVIEW -> {
            val previewId = editingInvoiceId
            if (customerId == null || previewId == null) {
                LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
            } else {
                InvoicePreviewScreen(
                    invoices = invoiceRepository,
                    ledger = repository,
                    customerId = customerId,
                    invoiceId = previewId,
                    businessName = businessName,
                    businessPhone = businessPhone,
                    language = language,
                    showBadge = !license.entitlements.removeInvoiceBadge,
                    onBack = { screen = Screen.CUSTOMER_DETAIL },
                )
            }
        }

        Screen.REPORTS -> ReportsScreen(
            repository = repository,
            digitStyle = language.digitStyle,
            fullReports = license.entitlements.fullReports,
            onUpgrade = { screen = Screen.LICENSE },
            onOpenCustomer = { id ->
                selectedCustomerId = id
                screen = Screen.CUSTOMER_DETAIL
            },
            onBack = { screen = Screen.CUSTOMERS },
        )

        Screen.SAVED_ITEMS -> SavedItemsScreen(
            invoices = invoiceRepository,
            digitStyle = language.digitStyle,
            onBack = { screen = Screen.SETTINGS },
        )

        Screen.REMINDER -> if (customerId == null) {
            LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
        } else {
            ReminderScreen(
                repository = repository,
                customerId = customerId,
                template = settings.reminderTemplate(language.tag),
                countryCode = countryCode,
                digitStyle = language.digitStyle,
                onBack = { screen = Screen.CUSTOMER_DETAIL },
            )
        }

        Screen.CUSTOMER_FORM -> CustomerFormScreen(
            repository = repository,
            customerId = editingCustomerId,
            onSaved = { id ->
                // After adding a customer, open their page so the first purchase can be recorded.
                selectedCustomerId = id
                screen = Screen.CUSTOMER_DETAIL
            },
            onDeleted = {
                selectedCustomerId = null
                screen = Screen.CUSTOMERS
            },
            onBack = { screen = if (editingCustomerId != null) Screen.CUSTOMER_DETAIL else Screen.CUSTOMERS },
        )

        Screen.TRANSACTION_FORM -> if (customerId == null) {
            LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
        } else {
            TransactionFormScreen(
                repository = repository,
                customerId = customerId,
                transactionId = editingTransactionId,
                initialType = newTransactionType,
                digitStyle = language.digitStyle,
                onDone = { screen = Screen.CUSTOMER_DETAIL },
                onBack = { screen = Screen.CUSTOMER_DETAIL },
            )
        }

        Screen.SETTINGS -> SettingsScreen(
            selectedTheme = selectedTheme,
            onThemeSelected = onThemeSelected,
            selectedLanguage = language,
            onLanguageSelected = onLanguageSelected,
            lockStore = lockStore,
            backupFiles = backupFiles,
            license = license,
            onOpenLicense = { screen = Screen.LICENSE },
            onDataRestored = {
                // The restored file replaced every customer, so old ids and open forms are meaningless.
                selectedCustomerId = null
                editingCustomerId = null
                editingTransactionId = null
                editingInvoiceId = null
                query = ""
                edited = settings.reminderTemplate(language.tag)
                countryCode = settings.countryCode
                businessName = settings.businessName
                businessPhone = settings.businessPhone
            },
            versionName = versionName,
            reminderTemplate = templateText,
            onReminderTemplateChange = { text ->
                edited = text
                settings.setReminderTemplate(language.tag, if (text == defaultTemplate) null else text)
            },
            onReminderTemplateReset = {
                edited = null
                settings.setReminderTemplate(language.tag, null)
            },
            countryCode = countryCode,
            onCountryCodeChange = { code ->
                countryCode = code
                settings.countryCode = code
            },
            businessName = businessName,
            onBusinessNameChange = { text ->
                businessName = text.take(SettingsStore.MAX_BUSINESS_TEXT)
                settings.businessName = businessName
            },
            businessPhone = businessPhone,
            onBusinessPhoneChange = { text ->
                businessPhone = text.take(SettingsStore.MAX_BUSINESS_TEXT)
                settings.businessPhone = businessPhone
            },
            onOpenSavedItems = { screen = Screen.SAVED_ITEMS },
            onOpenDiagnostics = { screen = Screen.DIAGNOSTICS },
            onBack = { screen = Screen.CUSTOMERS },
        )

        Screen.LICENSE -> LicenseScreen(
            store = licenseStore,
            state = license,
            digitStyle = language.digitStyle,
            onBack = { screen = Screen.SETTINGS },
        )

        Screen.DIAGNOSTICS -> DiagnosticsScreen(
            digitStyle = language.digitStyle,
            onBack = { screen = Screen.SETTINGS },
        )
    }

    if (showCustomerLimit) {
        AlertDialog(
            onDismissRequest = { showCustomerLimit = false },
            title = { Text(stringResource(R.string.upgrade_customer_limit_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.upgrade_customer_limit_body,
                        DigitMapper.localize(Entitlements.FREE_MAX_CUSTOMERS.toString(), language.digitStyle),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showCustomerLimit = false; screen = Screen.LICENSE },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.upgrade_action)) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomerLimit = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.upgrade_close))
                }
            },
        )
    }
}
