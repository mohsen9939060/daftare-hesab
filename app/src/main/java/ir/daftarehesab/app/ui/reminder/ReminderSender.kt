package ir.daftarehesab.app.ui.reminder

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import ir.daftarehesab.app.core.phone.PhoneNumbers

/**
 * Hands a ready message to another app. The person always taps "send" there, so the app needs no
 * SMS permission and never sends anything by itself. Every function returns false when no app could
 * handle the request.
 */
object ReminderSender {

    /** Opens the default messaging app with the number and text filled in. */
    fun sms(context: Context, phone: String, text: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(phone)))
            .putExtra("sms_body", text)
        return start(context, intent)
    }

    /** Opens a WhatsApp chat (or the wa.me web page if WhatsApp is not installed). */
    fun whatsApp(context: Context, phone: String, countryCode: String, text: String): Boolean {
        val link = PhoneNumbers.whatsAppLink(phone, countryCode, text) ?: return false
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse(link)))
    }

    /** Opens the phone's dialer with the number typed in; the person presses call, so no permission is needed. */
    fun dial(context: Context, phone: String): Boolean =
        start(context, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))

    /** Opens a web link in the app that handles it (Telegram for t.me links) or in the browser. */
    fun openLink(context: Context, link: String): Boolean =
        start(context, Intent(Intent.ACTION_VIEW, Uri.parse(link)))

    /** Lets the person pick any app (Telegram, email, ...) to send the text. */
    fun share(context: Context, text: String): Boolean {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        return start(context, Intent.createChooser(send, null))
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
