package ir.daftarehesab.app.core.pro

import java.net.URLEncoder

/** Where people ask for an activation key. This is public contact information, not a secret. */
object SellerContact {

    /** Telegram user name without "@". Change it only here. */
    const val TELEGRAM_USER = "Mohsen8868486"

    /**
     * A link that opens the seller's Telegram chat with [message] already typed in.
     * Telegram versions that do not support pre-filled text simply open the chat.
     */
    fun telegramLink(message: String): String {
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://t.me/$TELEGRAM_USER?text=$encoded"
    }
}
