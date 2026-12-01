package com.example.officearrival

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifier {
    private const val CHANNEL = "office_sms"

    private fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Office arrival", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    private fun post(c: Context, id: Int, b: NotificationCompat.Builder) {
        try { NotificationManagerCompat.from(c).notify(id, b.build()) } catch (_: SecurityException) {}
    }

    private fun base(c: Context, title: String, text: String): NotificationCompat.Builder {
        ensureChannel(c)
        return NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(text).setAutoCancel(true)
    }

    fun sent(c: Context, to: String) = post(c, 1, base(c, "Arrival SMS sent", "Sent to $to"))

    fun failed(c: Context, why: String) = post(c, 2, base(c, "Arrival SMS failed", why))

    fun sentExit(c: Context, to: String) = post(c, 4, base(c, "Exit SMS sent", "Sent to $to"))

    fun failedExit(c: Context, why: String) = post(c, 5, base(c, "Exit SMS failed", why))

    fun fallback(c: Context) {
        val pi = PendingIntent.getBroadcast(
            c, 0, Intent(c, ManualSendReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        post(c, 3, base(c, "Reached office?", "No automatic detection yet. Tap to send your arrival SMS.")
            .setContentIntent(pi).addAction(0, "Send now", pi))
    }
}
