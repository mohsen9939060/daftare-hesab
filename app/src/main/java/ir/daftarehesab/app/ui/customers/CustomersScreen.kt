package ir.daftarehesab.app.ui.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.domain.CustomerListLogic
import ir.daftarehesab.app.domain.SortOrder
import ir.daftarehesab.app.ui.components.ChoiceChip
import ir.daftarehesab.app.ui.theme.DaftarTheme
import java.util.Locale
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** What the list screen is showing right now. */
private sealed interface CustomersUiState {
    data object Loading : CustomersUiState
    data class Failed(val detail: String) : CustomersUiState
    data class Content(val customers: List<CustomerWithBalance>) : CustomersUiState
}

/**
 * The main screen: search, sort, the customer list, and a big "new customer" button.
 * Handles the loading, error, empty and "nothing found" states.
 */
@Composable
fun CustomersScreen(
    repository: LedgerRepository,
    digitStyle: DigitStyle,
    query: String,
    onQueryChange: (String) -> Unit,
    sortOrder: SortOrder,
    onSortChange: (SortOrder) -> Unit,
    onAddCustomer: () -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var attempt by remember { mutableIntStateOf(0) }
    val flow = remember(attempt) {
        repository.observeCustomers()
            .map<List<CustomerWithBalance>, CustomersUiState> { CustomersUiState.Content(it) }
            .catch { emit(CustomersUiState.Failed(it.message ?: it.javaClass.simpleName)) }
    }
    val state by flow.collectAsState(initial = CustomersUiState.Loading)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.customers_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
                modifier = Modifier.padding(top = 16.dp),
            )
            Row(horizontalArrangement = spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenReports, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_reports), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_settings), style = MaterialTheme.typography.labelLarge)
                }
            }

            val content = state as? CustomersUiState.Content
            if (content == null || content.customers.isNotEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { onQueryChange(it.take(60)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                SortChips(selected = sortOrder, onSelect = onSortChange)
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (val s = state) {
                    CustomersUiState.Loading -> CenteredMessage {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.customers_loading), style = MaterialTheme.typography.bodyLarge)
                    }
                    is CustomersUiState.Failed -> CenteredMessage {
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
                    is CustomersUiState.Content -> {
                        val shown = remember(s.customers, query, sortOrder) {
                            CustomerListLogic.filterAndSort(s.customers, query, sortOrder, Locale.getDefault())
                        }
                        when {
                            s.customers.isEmpty() -> CenteredMessage {
                                Text(
                                    stringResource(R.string.customers_empty_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    stringResource(R.string.customers_empty_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            shown.isEmpty() -> CenteredMessage {
                                Text(
                                    stringResource(R.string.customers_no_results),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            else -> LazyColumn(verticalArrangement = spacedBy(10.dp)) {
                                items(shown, key = { it.id }) { customer ->
                                    CustomerRow(customer, digitStyle, onClick = { onOpenCustomer(customer.id) })
                                }
                            }
                        }
                    }
                }
            }

            val isEmptyList = (state as? CustomersUiState.Content)?.customers?.isEmpty() == true
            Button(
                onClick = onAddCustomer,
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(bottom = 12.dp),
            ) {
                Text(
                    text = stringResource(if (isEmptyList) R.string.action_add_first_customer else R.string.action_add_customer),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun SortChips(selected: SortOrder, onSelect: (SortOrder) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = spacedBy(8.dp),
    ) {
        ChoiceChip(stringResource(R.string.sort_debt), selected == SortOrder.HIGHEST_DEBT, { onSelect(SortOrder.HIGHEST_DEBT) })
        ChoiceChip(stringResource(R.string.sort_recent), selected == SortOrder.LAST_TRANSACTION, { onSelect(SortOrder.LAST_TRANSACTION) })
        ChoiceChip(stringResource(R.string.sort_name), selected == SortOrder.NAME, { onSelect(SortOrder.NAME) })
    }
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        content()
    }
}
