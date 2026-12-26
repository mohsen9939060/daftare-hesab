package ir.daftarehesab.app.ui.pro

import ir.daftarehesab.app.ui.reminder.ReminderSender
import ir.daftarehesab.app.core.pro.SellerContact
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.pro.AppLicense
import ir.daftarehesab.app.core.pro.Entitlements
import ir.daftarehesab.app.core.pro.LicenseCheck
import ir.daftarehesab.app.core.pro.LicenseProblem
import ir.daftarehesab.app.core.pro.LicenseState
import ir.daftarehesab.app.core.pro.LicenseStore
import ir.daftarehesab.app.export.xlsx.ExcelExport
import ir.daftarehesab.app.ui.components.BackButton
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.theme.DaftarTheme
import ir.daftarehesab.app.ui.components.announced
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

private data class Notice(@StringRes val text: Int, val isError: Boolean)

/**
 * The pro version: what it unlocks, this phone's code for the seller, and the box where the key is pasted.
 * Everything is checked on the phone; nothing is sent anywhere.
 */
@Composable
fun LicenseScreen(
    store: LicenseStore,
    state: LicenseState,
    digitStyle: DigitStyle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val clipboard = LocalClipboardManager.current
    var keyText by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<Notice?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = spacedBy(20.dp),
        ) {
            BackButton(onClick = onBack)
            Text(
                text = stringResource(R.string.license_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            // ---- status ----
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (state.isPro) DaftarTheme.extra.creditContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, DaftarTheme.extra.divider),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = spacedBy(8.dp)) {
                    Text(
                        text = statusText(state, digitStyle),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.isPro) DaftarTheme.extra.credit else MaterialTheme.colorScheme.onSurface,
                    )
                    state.problem?.let { problem ->
                        if (state.hasKey) {
                            Text(stringResource(problemText(problem)), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt)
                        }
                    }
                    if (!state.isPro) {
                        Text(
                            text = stringResource(R.string.license_free_limits, DigitMapper.localize(Entitlements.FREE_MAX_CUSTOMERS.toString(), digitStyle)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (!store.isConfigured) {
                Text(stringResource(R.string.license_not_configured), style = MaterialTheme.typography.bodyMedium, color = DaftarTheme.extra.debt)
            }

            // ---- device code ----
            Column(verticalArrangement = spacedBy(8.dp)) {
                SectionTitle(title = stringResource(R.string.license_device_title), hint = stringResource(R.string.license_device_hint))
                Text(
                    text = store.deviceCode,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(store.deviceCode))
                        notice = Notice(R.string.license_copied, false)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.license_copy_code), style = MaterialTheme.typography.labelLarge) }
            }

            // ---- ask the seller for a key ----
            ContactSeller(
                deviceCode = store.deviceCode,
                onBeforeOpen = { clipboard.setText(AnnotatedString(store.deviceCode)) },
            )

            // ---- key ----
            Column(verticalArrangement = spacedBy(12.dp)) {
                SectionTitle(title = stringResource(R.string.license_key_label))
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it; notice = null },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                    ),
                )
                Row(horizontalArrangement = spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val pasted = clipboard.getText()?.text.orEmpty()
                            if (pasted.isBlank()) notice = Notice(R.string.license_paste_empty, true) else { keyText = pasted; notice = null }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.license_paste), style = MaterialTheme.typography.labelLarge) }
                    Button(
                        onClick = {
                            notice = when (val result = store.activate(keyText)) {
                                is LicenseCheck.Valid -> {
                                    keyText = ""
                                    AppLicense.refresh(store)
                                    Notice(R.string.license_activated, false)
                                }
                                is LicenseCheck.Invalid -> Notice(problemText(result.problem), true)
                            }
                        },
                        enabled = keyText.isNotBlank(),
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.license_activate), style = MaterialTheme.typography.labelLarge) }
                }
                notice?.let {
                    Text(
                        text = stringResource(it.text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (it.isError) DaftarTheme.extra.debt else DaftarTheme.extra.credit,
                        modifier = Modifier.announced(),
                    )
                }
            }

            if (state.hasKey) {
                OutlinedButton(onClick = { confirmRemove = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.license_remove), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(stringResource(R.string.license_remove_title)) },
            text = { Text(stringResource(R.string.license_remove_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemove = false
                        store.remove()
                        AppLicense.refresh(store)
                        notice = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.license_remove), color = DaftarTheme.extra.debt) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun statusText(state: LicenseState, digitStyle: DigitStyle): String {
    val expires = state.license?.expiresEpochDay
    return when {
        state.isPro && expires != null ->
            stringResource(R.string.license_status_pro_until, DigitMapper.localize(ExcelExport.dateText(expires), digitStyle))
        state.isPro -> stringResource(R.string.license_status_pro_lifetime)
        else -> stringResource(R.string.license_status_free)
    }
}

@StringRes
private fun problemText(problem: LicenseProblem): Int = when (problem) {
    LicenseProblem.NOT_CONFIGURED -> R.string.license_err_not_configured
    LicenseProblem.MALFORMED -> R.string.license_err_malformed
    LicenseProblem.BAD_SIGNATURE -> R.string.license_err_signature
    LicenseProblem.WRONG_PRODUCT -> R.string.license_err_product
    LicenseProblem.WRONG_DEVICE -> R.string.license_err_device
    LicenseProblem.EXPIRED -> R.string.license_err_expired
}

/** Opens a Telegram chat with the seller; the message already holds this phone's device code. */
@Composable
private fun ContactSeller(deviceCode: String, onBeforeOpen: () -> Unit) {
    val context = LocalContext.current
    val message = stringResource(R.string.license_telegram_message, deviceCode)
    var failed by remember { mutableStateOf(false) }

    Column(verticalArrangement = spacedBy(8.dp)) {
        SectionTitle(
            title = stringResource(R.string.license_contact_title),
            hint = stringResource(R.string.license_contact_hint),
        )
        Button(
            onClick = {
                // The code is also copied, for Telegram versions that drop the pre-filled text.
                onBeforeOpen()
                failed = !ReminderSender.openLink(context, SellerContact.telegramLink(message))
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        ) { Text(stringResource(R.string.license_contact_telegram), style = MaterialTheme.typography.labelLarge) }
        // Shown as text too, so the seller can be searched for when the link does not open.
        Text(
            text = "@" + SellerContact.TELEGRAM_USER,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (failed) {
            Text(
                text = stringResource(R.string.license_contact_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = DaftarTheme.extra.debt,
                modifier = Modifier.announced(),
            )
        }
    }
}

