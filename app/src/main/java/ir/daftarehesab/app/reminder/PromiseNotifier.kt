package ir.daftarehesab.app.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ir.daftarehesab.app.MainActivity
import ir.daftarehesab.app.R
import ir.daftarehesab.app.core.date.JalaliDate
import ir.daftarehesab.app.core.format.MoneyFormatter
import ir.daftarehesab.app.data.db.CustomerWithBalance
import ir.daftarehesab.app.ui.format.DateText

/** Shows the "this customer promised to pay today" notification. */
object PromiseNotifier {

    private const val CHANNEL_ID = "payment_promises"

    /** Returns true if a notification was actually posted (false when notifications are switched off). */
    fun notify(context: Context, customer: CustomerWithBalance): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false

        val language = LocalizedContext.language(context)
        val localized = LocalizedContext.of(context, language)
        ensureChannel(localized)

        val amount = localized.getString(
            R.string.money_with_unit,
            MoneyFormatter.format(customer.balance, language.digitStyle),
        )
        val promiseText = customer.promiseDateEpochDay
            ?.let { day -> runCatching { JalaliDate.fromEpochDay(day) }.getOrNull() }
            ?.let { DateText.long(localized.resources, it, language.digitStyle) }
            .orEmpty()

        val openApp = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_CUSTOMER_ID, customer.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val pending = PendingIntent.getActivity(
            context,
            customer.id.toInt(),
            openApp,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(localized.getString(R.string.notif_title))
            .setContentText(localized.getString(R.string.notif_text, customer.name, amount, promiseText))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(localized.getString(R.string.notif_text, customer.name, amount, promiseText)),
            )
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(customer.id.toInt(), notification)
        return true
    }

    private fun ensureChannel(localized: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = localized.getString(R.string.notif_channel_desc) }
        NotificationManagerCompat.from(localized).createNotificationChannel(channel)
    }
}
