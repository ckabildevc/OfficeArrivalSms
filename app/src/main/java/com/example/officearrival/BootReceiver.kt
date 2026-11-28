package com.example.officearrival

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Geofences are cleared on reboot/update, so register everything again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Scheduler.setupAll(context)
    }
}
