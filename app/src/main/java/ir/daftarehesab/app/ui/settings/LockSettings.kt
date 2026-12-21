package ir.daftarehesab.app.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.security.AutoLockDelay
import ir.daftarehesab.app.core.security.LockStore
import ir.daftarehesab.app.ui.components.ChoiceChip
import ir.daftarehesab.app.ui.components.SectionTitle
import ir.daftarehesab.app.ui.lock.BiometricHelper
import ir.daftarehesab.app.ui.lock.PinFlowDialog
import ir.daftarehesab.app.ui.lock.PinFlowMode
import ir.daftarehesab.app.ui.lock.findFragmentActivity

/**
 * Settings for the app lock: on/off (with PIN), change PIN, fingerprint shortcut and the
 * time the app may stay in the background before it asks for the PIN again.
 */
@Composable
fun LockSettings(
    store: LockStore,
    digitStyle: DigitStyle,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var enabled by remember { mutableStateOf(store.isEnabled) }
    var biometric by remember { mutableStateOf(store.biometricEnabled) }
    var delay by remember { mutableStateOf(store.autoLockDelay) }
    var dialog by remember { mutableStateOf<PinFlowMode?>(null) }
    val biometricAvailable = remember { BiometricHelper.isAvailable(context) }

    val enableTitle = stringResource(R.string.lock_biometric_enable_title)
    val usePin = stringResource(R.string.lock_biometric_use_pin)

    Column(modifier = modifier, verticalArrangement = spacedBy(12.dp)) {
        SectionTitle(
            title = stringResource(R.string.section_lock),
            hint = stringResource(R.string.section_lock_hint),
        )

        SwitchRow(
            label = stringResource(R.string.lock_switch_label),
            checked = enabled,
            onCheckedChange = { on -> dialog = if (on) PinFlowMode.ENABLE else PinFlowMode.DISABLE },
        )

        if (enabled) {
            if (biometricAvailable) {
                SwitchRow(
                    label = stringResource(R.string.lock_biometric_label),
                    checked = biometric,
                    onCheckedChange = { on ->
                        if (!on) {
                            store.biometricEnabled = false
                            biometric = false
                        } else if (activity != null) {
                            // Prove it works before relying on it.
                            BiometricHelper.authenticate(activity, enableTitle, usePin) {
                                store.biometricEnabled = true
                                biometric = true
                            }
                        }
                    },
                )
            } else {
                Text(
                    text = stringResource(R.string.lock_biometric_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedButton(
                onClick = { dialog = PinFlowMode.CHANGE },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.action_change_pin), style = MaterialTheme.typography.labelLarge)
            }

            SectionTitle(
                title = stringResource(R.string.lock_delay_title),
                hint = stringResource(R.string.lock_delay_hint),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                horizontalArrangement = spacedBy(8.dp),
            ) {
                DelayChip(R.string.lock_delay_immediately, AutoLockDelay.IMMEDIATELY, delay) { delay = it; store.autoLockDelay = it }
                DelayChip(R.string.lock_delay_1m, AutoLockDelay.ONE_MINUTE, delay) { delay = it; store.autoLockDelay = it }
                DelayChip(R.string.lock_delay_5m, AutoLockDelay.FIVE_MINUTES, delay) { delay = it; store.autoLockDelay = it }
            }
        }
    }

    dialog?.let { mode ->
        PinFlowDialog(
            mode = mode,
            store = store,
            digitStyle = digitStyle,
            onFinished = {
                enabled = store.isEnabled
                biometric = store.biometricEnabled
                dialog = null
            },
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun DelayChip(labelRes: Int, value: AutoLockDelay, selected: AutoLockDelay, onPick: (AutoLockDelay) -> Unit) {
    ChoiceChip(text = stringResource(labelRes), selected = value == selected, onClick = { onPick(value) })
}

/** A whole row that toggles a switch, at least 64dp tall; read by screen readers as one switch. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}
