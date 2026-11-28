package com.example.officearrival

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import java.time.LocalDateTime

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError() || event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return
        val prefs = Prefs(context)
        if (!prefs.enabled) return
        if (SendPolicy.shouldSend(LocalDateTime.now(), prefs.lastSentDate)) {
            SmsSender.sendArrival(context)
        }
    }
}
