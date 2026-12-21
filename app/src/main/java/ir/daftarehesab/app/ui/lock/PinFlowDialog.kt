package ir.daftarehesab.app.ui.lock

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.security.AppLock
import ir.daftarehesab.app.core.security.LockStore
import ir.daftarehesab.app.core.security.PinResult

/** What the PIN dialog in Settings is for. */
enum class PinFlowMode { ENABLE, CHANGE, DISABLE }

private enum class PinStage { VERIFY_CURRENT, CHOOSE_NEW, CONFIRM_NEW }

private enum class FlowProblem { NONE, WRONG_PIN, MISMATCH }

/**
 * Turn the lock on (choose + repeat a PIN), change the PIN (current PIN first), or turn it off
 * (current PIN first). The wrong-PIN waiting rules apply here too.
 * Nothing in this dialog is saved across rotation: after a rotation the steps simply start again.
 */
@Composable
fun PinFlowDialog(
    mode: PinFlowMode,
    store: LockStore,
    digitStyle: DigitStyle,
    onFinished: () -> Unit,
    onDismiss: () -> Unit,
) {
    var stage by remember { mutableStateOf(if (mode == PinFlowMode.ENABLE) PinStage.CHOOSE_NEW else PinStage.VERIFY_CURRENT) }
    var firstPin by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf(FlowProblem.NONE) }
    var refresh by remember { mutableIntStateOf(0) }
    val waitLeft = rememberLockWait(store, refresh)

    val title = when (stage) {
        PinStage.VERIFY_CURRENT -> stringResource(
            if (mode == PinFlowMode.DISABLE) R.string.lock_verify_disable else R.string.lock_verify_change,
        )
        PinStage.CHOOSE_NEW -> stringResource(R.string.lock_choose_new)
        PinStage.CONFIRM_NEW -> stringResource(R.string.lock_confirm_new)
    }
    val message = when {
        waitLeft > 0L -> stringResource(R.string.lock_wait, formatWait(waitLeft, digitStyle))
        problem == FlowProblem.WRONG_PIN -> stringResource(R.string.lock_wrong_pin)
        problem == FlowProblem.MISMATCH -> stringResource(R.string.lock_mismatch)
        else -> null
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = spacedBy(8.dp),
            ) {
                PinEntry(
                    title = title,
                    digitStyle = digitStyle,
                    message = message,
                    padEnabled = waitLeft <= 0L,
                    onComplete = { pin ->
                        when (stage) {
                            PinStage.VERIFY_CURRENT -> when (store.attempt(pin)) {
                                PinResult.Success -> {
                                    problem = FlowProblem.NONE
                                    if (mode == PinFlowMode.DISABLE) {
                                        store.clear()
                                        AppLock.unlock()
                                        onFinished()
                                    } else {
                                        stage = PinStage.CHOOSE_NEW
                                    }
                                }
                                is PinResult.Wrong -> problem = FlowProblem.WRONG_PIN
                                is PinResult.Waiting -> Unit
                            }
                            PinStage.CHOOSE_NEW -> {
                                firstPin = pin
                                problem = FlowProblem.NONE
                                stage = PinStage.CONFIRM_NEW
                            }
                            PinStage.CONFIRM_NEW -> if (pin == firstPin) {
                                store.savePin(pin)
                                firstPin = ""
                                onFinished()
                            } else {
                                firstPin = ""
                                problem = FlowProblem.MISMATCH
                                stage = PinStage.CHOOSE_NEW
                            }
                        }
                        refresh++
                    },
                )
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
