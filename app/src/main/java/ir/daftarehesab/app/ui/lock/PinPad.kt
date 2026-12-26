package ir.daftarehesab.app.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.format.DigitMapper
import ir.daftarehesab.app.core.format.DigitStyle
import ir.daftarehesab.app.core.security.PinHasher
import ir.daftarehesab.app.ui.theme.DaftarTheme
import kotlinx.coroutines.delay
import ir.daftarehesab.app.ui.components.announced

/**
 * A PIN prompt: a title, four dots, a message line, and a large number pad.
 * The typed digits live only in this composable's memory (never in saved state), and are cleared
 * as soon as the last digit is typed and [onComplete] is called.
 *
 * @param message one line under the dots (wrong PIN, waiting time...), or null
 * @param padEnabled false while the person must wait; the keys are dimmed and ignored
 */
@Composable
fun PinEntry(
    title: String,
    digitStyle: DigitStyle,
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    padEnabled: Boolean = true,
) {
    var digits by remember { mutableStateOf("") }

    LaunchedEffect(digits) {
        if (digits.length == PinHasher.PIN_LENGTH) {
            delay(120) // let the fourth dot show before it clears
            val entered = digits
            digits = ""
            onComplete(entered)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        PinDots(filled = digits.length, digitStyle = digitStyle)
        Box(modifier = Modifier.heightIn(min = 52.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = DaftarTheme.extra.debt,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.announced(),
                )
            }
        }
        PinPad(
            digitStyle = digitStyle,
            enabled = padEnabled,
            onDigit = { d -> if (digits.length < PinHasher.PIN_LENGTH) digits += d },
            onBackspace = { if (digits.isNotEmpty()) digits = digits.dropLast(1) },
        )
    }
}

/** Four dots showing how many digits were typed. Read aloud as "2 of 4 digits". */
@Composable
private fun PinDots(filled: Int, digitStyle: DigitStyle) {
    val progress = stringResource(
        R.string.lock_pin_progress,
        DigitMapper.localize(filled.toString(), digitStyle),
        DigitMapper.localize(PinHasher.PIN_LENGTH.toString(), digitStyle),
    )
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier.semantics { contentDescription = progress },
        horizontalArrangement = spacedBy(18.dp),
    ) {
        repeat(PinHasher.PIN_LENGTH) { index ->
            val on = index < filled
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (on) primary else MaterialTheme.colorScheme.background)
                    .border(2.dp, if (on) primary else outline, CircleShape),
            )
        }
    }
}

/** The number keys, always laid out 1-2-3 / 4-5-6 / 7-8-9 / 0 whatever the language direction. */
@Composable
private fun PinPad(
    digitStyle: DigitStyle,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            listOf("123", "456", "789").forEach { row ->
                Row(horizontalArrangement = spacedBy(20.dp)) {
                    row.forEach { d -> DigitKey(d, digitStyle, enabled, onDigit) }
                }
            }
            Row(horizontalArrangement = spacedBy(20.dp)) {
                Box(modifier = Modifier.size(KEY_SIZE))
                DigitKey('0', digitStyle, enabled, onDigit)
                BackspaceKey(enabled, onBackspace)
            }
        }
    }
}

private val KEY_SIZE = 76.dp

@Composable
private fun DigitKey(digit: Char, digitStyle: DigitStyle, enabled: Boolean, onDigit: (Char) -> Unit) {
    KeyShell(enabled = enabled, onClick = { onDigit(digit) }) {
        Text(
            text = DigitMapper.localize(digit.toString(), digitStyle),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun BackspaceKey(enabled: Boolean, onBackspace: () -> Unit) {
    KeyShell(enabled = enabled, onClick = onBackspace) {
        Icon(
            painter = painterResource(R.drawable.ic_backspace),
            contentDescription = stringResource(R.string.lock_key_delete),
            tint = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** A round key at least 48dp (here 76dp) wide; dimmed and inactive while [enabled] is false. */
@Composable
private fun KeyShell(enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(KEY_SIZE)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, DaftarTheme.extra.divider, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
