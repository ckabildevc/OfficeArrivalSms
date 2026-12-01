package com.example.officearrival

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Handles the "Send now" button on the fallback notification. */
class ManualSendReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        if (SendPolicy.alreadySentToday(LocalDateTime.now(), prefs.lastSentDate)) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (_, historyJob) = SmsSender.sendArrivalAwaitable(context)
                historyJob?.join()
            } finally {
                pending.finish()
            }
        }
    }
}
