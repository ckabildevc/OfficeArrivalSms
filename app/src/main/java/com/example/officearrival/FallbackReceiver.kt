package com.example.officearrival

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDateTime

/** Fires ~11:50: if nothing was sent today, offer a one-tap manual send. */
class FallbackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        val now = LocalDateTime.now()
        if (prefs.enabled && SendPolicy.isActiveDay(now) &&
            !SendPolicy.alreadySentToday(now, prefs.lastSentDate)) {
            Notifier.fallback(context)
        }
    }
}
