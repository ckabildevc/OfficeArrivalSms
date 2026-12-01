package com.example.officearrival

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

object GeofenceManager {
    private const val ID = "office"

    private fun pendingIntent(c: Context) = PendingIntent.getBroadcast(
        c, 10, Intent(c, GeofenceReceiver::class.java),
        // Must be mutable: Play Services fills in the geofencing event extras.
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    )

    /** Idempotent: re-adding the same request id replaces the previous geofence. */
    @SuppressLint("MissingPermission")
    fun register(c: Context) {
        val p = Prefs(c)
        if (!p.enabled || !p.isConfigured) return
        val geofence = Geofence.Builder()
            .setRequestId(ID)
            .setCircularRegion(p.lat, p.lng, p.radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()
        try {
            LocationServices.getGeofencingClient(c).addGeofences(request, pendingIntent(c))
        } catch (_: SecurityException) { /* location permission missing */ }
    }

    fun unregister(c: Context) {
        LocationServices.getGeofencingClient(c).removeGeofences(pendingIntent(c))
    }
}
