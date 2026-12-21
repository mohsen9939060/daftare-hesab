package ir.daftarehesab.app.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.security.LockStore
import ir.daftarehesab.app.core.security.PinResult
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Covers the whole app until the right PIN (or fingerprint) is given. While it is shown, the app's
 * own screens are not composed at all, so nothing of the customers can be seen or read by screen readers.
 */
@Composable
fun LockScreen(
    store: LockStore,
    digitStyle: DigitStyle,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val biometricReady = remember { store.biometricEnabled && BiometricHelper.isAvailable(context) }
    var wrongPin by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var showForgot by remember { mutableStateOf(false) }
    val waitLeft = rememberLockWait(store, refresh)

    val promptTitle = stringResource(R.string.lock_biometric_prompt_title)
    val promptNegative = stringResource(R.string.lock_biometric_use_pin)
    val showPrompt = {
        if (activity != null) {
            BiometricHelper.authenticate(activity, promptTitle, promptNegative, onUnlocked)
        }
    }
    LaunchedEffect(Unit) { if (biometricReady) showPrompt() }

    val message = when {
        waitLeft > 0L -> stringResource(R.string.lock_wait, formatWait(waitLeft, digitStyle))
        wrongPin -> stringResource(R.string.lock_wrong_pin)
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            PinEntry(
                title = stringResource(R.string.lock_enter_pin),
                digitStyle = digitStyle,
                message = message,
                padEnabled = waitLeft <= 0L,
                onComplete = { pin ->
                    when (store.attempt(pin)) {
                        PinResult.Success -> onUnlocked()
                        is PinResult.Wrong -> wrongPin = true
                        is PinResult.Waiting -> Unit
                    }
                    refresh++
                },
            )
            if (biometricReady) {
                TextButton(onClick = { showPrompt() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.lock_use_biometric), style = MaterialTheme.typography.labelLarge)
                }
            }
            TextButton(onClick = { showForgot = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.lock_forgot), style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showForgot) {
        AlertDialog(
            onDismissRequest = { showForgot = false },
            title = { Text(stringResource(R.string.lock_forgot)) },
            text = { Text(stringResource(R.string.lock_forgot_info), textAlign = TextAlign.Start) },
            confirmButton = {
                TextButton(onClick = { showForgot = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_got_it))
                }
            },
        )
    }
}

/**
 * The milliseconds the person still has to wait, counting down while it is above zero.
 * Pass a changing [refresh] value after each attempt so the count restarts.
 */
@Composable
fun rememberLockWait(store: LockStore, refresh: Int): Long {
    var left by remember { mutableLongStateOf(store.remainingWaitMillis()) }
    LaunchedEffect(refresh) {
        left = store.remainingWaitMillis()
        while (left > 0L) {
            delay(250)
            left = store.remainingWaitMillis()
        }
    }
    return left
}

/** "mm:ss" with the digits of the current language, rounded up so it never shows 00:00 while waiting. */
internal fun formatWait(millis: Long, digitStyle: DigitStyle): String {
    val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
    val text = String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60L, totalSeconds % 60L)
    return DigitMapper.localize(text, digitStyle)
}
