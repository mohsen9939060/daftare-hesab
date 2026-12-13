package ir.daftarehesab.app.core.locale

import androidx.annotation.StringRes
import androidx.compose.ui.unit.LayoutDirection
import ir.daftarehesab.app.R

/** The language's own name, shown in its own script (identical in every translation). */
@StringRes
fun AppLanguage.nativeNameRes(): Int = when (this) {
    AppLanguage.FA -> R.string.lang_fa
    AppLanguage.EN -> R.string.lang_en
    AppLanguage.CKB -> R.string.lang_ckb
}

/** Compose layout direction for this language. */
val AppLanguage.layoutDirection: LayoutDirection
    get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
