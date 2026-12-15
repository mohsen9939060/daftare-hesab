package ir.daftarehesab.app.domain

/** The message people send to a customer who owes money. Placeholders: {name} and {amount}. */
object ReminderTemplate {

    const val NAME = "{name}"
    const val AMOUNT = "{amount}"
    const val MAX_LENGTH = 500

    /** Fills the placeholders; [amountText] should already contain the unit (for example "1,250,000 Toman"). */
    fun render(template: String, name: String, amountText: String): String =
        template.replace(NAME, name).replace(AMOUNT, amountText).trim()

    /** A saved template that is blank means "use the default text of the current language". */
    fun effective(saved: String?, default: String): String = saved?.takeIf { it.isNotBlank() } ?: default

    fun clamp(text: String): String = text.take(MAX_LENGTH)
}
