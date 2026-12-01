package com.example.officearrival

import android.content.Context

/** Simple synchronous settings store (usable from BroadcastReceivers). */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("office_sms", Context.MODE_PRIVATE)

    var phone: String
        get() = sp.getString("phone", "") ?: ""
        set(v) = sp.edit().putString("phone", v.trim()).apply()

    var lat: Double
        get() = java.lang.Double.longBitsToDouble(sp.getLong("lat", 0L))
        set(v) = sp.edit().putLong("lat", java.lang.Double.doubleToRawLongBits(v)).apply()

    var lng: Double
        get() = java.lang.Double.longBitsToDouble(sp.getLong("lng", 0L))
        set(v) = sp.edit().putLong("lng", java.lang.Double.doubleToRawLongBits(v)).apply()

    var locationSet: Boolean
        get() = sp.getBoolean("locationSet", false)
        set(v) = sp.edit().putBoolean("locationSet", v).apply()

    var radiusMeters: Float
        get() = sp.getFloat("radius", 150f)
        set(v) = sp.edit().putFloat("radius", v).apply()

    var template: String
        get() = sp.getString("template", "Reached office safely at {time}") ?: ""
        set(v) = sp.edit().putString("template", v).apply()

    var enabled: Boolean
        get() = sp.getBoolean("enabled", false)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    /** ISO date (yyyy-MM-dd) of the last day an SMS was sent, or "". */
    var lastSentDate: String
        get() = sp.getString("lastSentDate", "") ?: ""
        set(v) = sp.edit().putString("lastSentDate", v).apply()

    /** Display time (e.g. "11:32 AM") of the last real arrival SMS. */
    var lastSentTime: String
        get() = sp.getString("lastSentTime", "") ?: ""
        set(v) = sp.edit().putString("lastSentTime", v).apply()

    var exitTemplate: String
        get() = sp.getString("exitTemplate", "Left the office at {time}") ?: ""
        set(v) = sp.edit().putString("exitTemplate", v).apply()

    /** ISO date (yyyy-MM-dd) of the last day an exit SMS was sent, or "". */
    var lastExitSentDate: String
        get() = sp.getString("lastExitSentDate", "") ?: ""
        set(v) = sp.edit().putString("lastExitSentDate", v).apply()

    /** Display time (e.g. "6:05 PM") of the last real exit SMS. */
    var lastExitSentTime: String
        get() = sp.getString("lastExitSentTime", "") ?: ""
        set(v) = sp.edit().putString("lastExitSentTime", v).apply()

    val isConfigured: Boolean get() = phone.isNotBlank() && locationSet
}
