package ir.daftarehesab.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.settings.SettingsStore
import ir.daftarehesab.app.core.locale.AppLanguage
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.domain.SortOrder
import ir.daftarehesab.app.domain.TransactionType
import ir.daftarehesab.app.ui.customerdetail.CustomerDetailScreen
import ir.daftarehesab.app.ui.customers.CustomerFormScreen
import ir.daftarehesab.app.ui.customers.CustomersScreen
import ir.daftarehesab.app.ui.diagnostics.DiagnosticsScreen
import ir.daftarehesab.app.ui.reminder.ReminderScreen
import ir.daftarehesab.app.ui.settings.SettingsScreen
import ir.daftarehesab.app.ui.theme.ThemeId
import ir.daftarehesab.app.ui.transactions.TransactionFormScreen

/** The screens of the app. */
private enum class Screen { CUSTOMERS, CUSTOMER_DETAIL, CUSTOMER_FORM, TRANSACTION_FORM, REMINDER, SETTINGS, DIAGNOSTICS }

/**
 * Decides which screen is visible and where "Back" goes:
 * form/detail -> customers, transaction form and reminder -> detail, settings -> customers, check -> settings.
 * (A navigation library will be added when the screen graph outgrows this.)
 */
@Composable
fun AppNavHost(
    repository: LedgerRepository,
    settings: SettingsStore,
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
    var newTransactionType by rememberSaveable { mutableStateOf(TransactionType.PURCHASE) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortOrder by rememberSaveable { mutableStateOf(SortOrder.HIGHEST_DEBT) }

    val defaultTemplate = stringResource(R.string.reminder_default_template)
    // The text field keeps whatever the person types (even an empty field); an empty or default text is stored as "use default".
    var templateText by rememberSaveable { mutableStateOf(settings.reminderTemplate ?: defaultTemplate) }
    var countryCode by rememberSaveable { mutableStateOf(settings.countryCode) }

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
                editingCustomerId = null
                screen = Screen.CUSTOMER_FORM
            },
            onOpenCustomer = { id ->
                selectedCustomerId = id
                screen = Screen.CUSTOMER_DETAIL
            },
            onOpenSettings = { screen = Screen.SETTINGS },
        )

        Screen.CUSTOMER_DETAIL -> if (customerId == null) {
            LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
        } else {
            CustomerDetailScreen(
                repository = repository,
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
                onBack = { screen = Screen.CUSTOMERS },
            )
        }

        Screen.REMINDER -> if (customerId == null) {
            LaunchedEffect(Unit) { screen = Screen.CUSTOMERS }
        } else {
            ReminderScreen(
                repository = repository,
                customerId = customerId,
                template = settings.reminderTemplate,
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
            versionName = versionName,
            reminderTemplate = templateText,
            onReminderTemplateChange = { text ->
                templateText = text
                settings.reminderTemplate = if (text == defaultTemplate) null else text
            },
            onReminderTemplateReset = {
                templateText = defaultTemplate
                settings.reminderTemplate = null
            },
            countryCode = countryCode,
            onCountryCodeChange = { code ->
                countryCode = code
                settings.countryCode = code
            },
            onOpenDiagnostics = { screen = Screen.DIAGNOSTICS },
            onBack = { screen = Screen.CUSTOMERS },
        )

        Screen.DIAGNOSTICS -> DiagnosticsScreen(
            digitStyle = language.digitStyle,
            onBack = { screen = Screen.SETTINGS },
        )
    }
}
