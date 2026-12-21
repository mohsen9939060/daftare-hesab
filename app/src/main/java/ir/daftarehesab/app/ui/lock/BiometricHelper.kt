package ir.daftarehesab.app.ui.lock

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Thin wrapper over the system fingerprint / biometric prompt.
 * Biometrics are only a shortcut: the PIN always works, and nothing is encrypted with the fingerprint.
 */
object BiometricHelper {

    /** Only "strong" biometrics (most fingerprint sensors); weaker face unlock is not accepted. */
    private const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG

    /** True when the phone has a sensor and at least one enrolled fingerprint/biometric. */
    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    /**
     * Shows the system prompt. [onSuccess] runs only when the person was recognised; cancelling,
     * errors and "use PIN" do nothing (the PIN pad stays on screen). Never throws.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String,
        negativeText: String,
        onSuccess: () -> Unit,
    ) {
        try {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setNegativeButtonText(negativeText)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build()
            prompt.authenticate(info)
        } catch (e: IllegalStateException) {
            // The activity was not in a state that can show the prompt; the PIN pad still works.
        }
    }
}

/** Finds the [FragmentActivity] behind a Compose context (needed by the biometric prompt). */
tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
