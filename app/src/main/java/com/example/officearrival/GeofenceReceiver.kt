package com.example.officearrival

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val prefs = Prefs(context)
        if (!prefs.enabled) return
        val now = LocalDateTime.now()

        val action = when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER ->
                if (SendPolicy.shouldSend(now, prefs.lastSentDate)) ({ SmsSender.sendArrivalAwaitable(context, now) }) else null
            Geofence.GEOFENCE_TRANSITION_EXIT ->
                if (SendPolicy.shouldSendExit(now, prefs.lastExitSentDate)) ({ SmsSender.sendExitAwaitable(context, now) }) else null
            else -> null
        } ?: return

        // goAsync() keeps the process alive long enough for the history write (launched on a
        // background coroutine, so it can outlive onReceive's return) to actually complete.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (_, historyJob) = action()
                historyJob?.join()
            } finally {
                pending.finish()
            }
        }
    }
}
