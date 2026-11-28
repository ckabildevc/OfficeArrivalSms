package com.example.officearrival

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDateTime

/** Handles the "Send now" button on the fallback notification. */
class ManualSendReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        if (!SendPolicy.alreadySentToday(LocalDateTime.now(), prefs.lastSentDate)) {
            SmsSender.sendArrival(context)
        }
    }
}
