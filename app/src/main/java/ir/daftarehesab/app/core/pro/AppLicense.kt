package ir.daftarehesab.app.core.pro

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The current license state as Compose state, so every screen follows an activation or an expiry at once. */
object AppLicense {

    var state: LicenseState by mutableStateOf(LicenseState.FREE)
        private set

    fun refresh(store: LicenseStore) {
        state = store.evaluate()
    }
}
