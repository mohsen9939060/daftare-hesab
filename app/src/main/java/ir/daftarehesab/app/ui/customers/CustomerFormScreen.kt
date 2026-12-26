package ir.daftarehesab.app.ui.customers

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.data.LedgerRepository
import ir.daftarehesab.app.domain.LedgerValidator
import ir.daftarehesab.app.domain.ValidationError
import ir.daftarehesab.app.domain.ValidationException
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Add a customer ([customerId] == null) or edit one. Offers the contact picker when adding, and a
 * delete button (with confirmation) when editing.
 */
@Composable
fun CustomerFormScreen(
    repository: LedgerRepository,
    customerId: Long?,
    onSaved: (Long) -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = customerId != null

    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(!isEdit) }
    var error by remember { mutableStateOf<ValidationError?>(null) }
    var saveFailed by remember { mutableStateOf(false) }
    var contactFailed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Load the customer being edited once; if it no longer exists, leave the screen.
    LaunchedEffect(customerId) {
        if (customerId != null && !loaded) {
            val existing = repository.getCustomer(customerId)
            if (existing == null) {
                onBack()
            } else {
                name = existing.name
                phone = existing.phone.orEmpty()
                note = existing.note.orEmpty()
                loaded = true
            }
        }
    }

    val pickContact = rememberLauncherForActivityResult(PickPhoneContact()) { uri ->
        if (uri != null) {
            val picked = ContactReader.read(context, uri)
            if (picked == null) {
                contactFailed = true
            } else {
                contactFailed = false
                if (picked.name.isNotEmpty()) name = picked.name
                // Contacts store numbers with spaces ("+98 918 886 8486"); keep only digits and a leading "+".
                if (picked.phone.isNotEmpty()) phone = LedgerValidator.normalizePhone(picked.phone).orEmpty()
                error = null
            }
        }
    }

    fun save() {
        if (saving) return
        saving = true
        saveFailed = false
        error = null
        scope.launch {
            try {
                val result: Result<Long> = if (customerId == null) {
                    repository.addCustomer(name, phone, note)
                } else {
                    repository.updateCustomer(customerId, name, phone, note).map { customerId }
                }
                result.onSuccess { id -> onSaved(id) }.onFailure { e ->
                    error = (e as? ValidationException)?.error
                    saveFailed = error == null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                saveFailed = true
            } finally {
                saving = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = spacedBy(16.dp),
        ) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(if (isEdit) R.string.form_title_edit else R.string.form_title_add),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            if (!loaded) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                if (!isEdit) {
                    OutlinedButton(
                        onClick = {
                            try {
                                pickContact.launch(Unit)
                            } catch (e: ActivityNotFoundException) {
                                contactFailed = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.action_pick_contact), style = MaterialTheme.typography.labelLarge)
                    }
                    if (contactFailed) {
                        Text(
                            stringResource(R.string.contact_pick_failed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaftarTheme.extra.debt,
                        )
                    }
                }

                val nameError = error == ValidationError.NAME_EMPTY || error == ValidationError.NAME_TOO_LONG
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(LedgerValidator.MAX_NAME_LENGTH + 20); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_name)) },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text(stringResource(if (error == ValidationError.NAME_EMPTY) R.string.error_name_empty else R.string.error_name_too_long))
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                val phoneError = error == ValidationError.PHONE_INVALID
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(40); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.field_phone)) },
                    isError = phoneError,
                    supportingText = { if (phoneError) Text(stringResource(R.string.error_phone_invalid)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                val noteError = error == ValidationError.NOTE_TOO_LONG
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(LedgerValidator.MAX_NOTE_LENGTH + 50); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 5,
                    label = { Text(stringResource(R.string.field_note)) },
                    isError = noteError,
                    supportingText = { if (noteError) Text(stringResource(R.string.error_note_too_long)) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                if (saveFailed) {
                    Text(
                        stringResource(R.string.error_save_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DaftarTheme.extra.debt,
                    )
                }

                Button(
                    onClick = { save() },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                ) {
                    Text(stringResource(R.string.action_save), style = MaterialTheme.typography.labelLarge)
                }

                if (isEdit) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(
                            stringResource(R.string.action_delete),
                            style = MaterialTheme.typography.labelLarge,
                            color = DaftarTheme.extra.debt,
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete && customerId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_message, LedgerValidator.normalizeName(name))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            try {
                                repository.deleteCustomer(customerId)
                                onDeleted()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                saveFailed = true
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_delete_confirm), color = DaftarTheme.extra.debt)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
