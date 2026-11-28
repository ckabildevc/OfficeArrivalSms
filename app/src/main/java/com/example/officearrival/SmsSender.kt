package com.example.officearrival

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object SmsSender {
    /** Sends the arrival SMS and records today's date. Returns true if handed to the radio. */
    fun sendArrival(context: Context, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val prefs = Prefs(context)
        if (prefs.phone.isBlank()) return false
        val text = prefs.template.replace("{time}", now.format(DateTimeFormatter.ofPattern("h:mm a")))
        return try {
            val sms = if (Build.VERSION.SDK_INT >= 31)
                context.getSystemService(SmsManager::class.java)
            else
                @Suppress("DEPRECATION") SmsManager.getDefault()
            val parts = sms.divideMessage(text)
            sms.sendMultipartTextMessage(prefs.phone, null, parts, null, null)
            prefs.lastSentDate = now.toLocalDate().toString()
            Notifier.sent(context, prefs.phone)
            true
        } catch (e: Exception) { // SecurityException if permission missing, etc.
            Notifier.failed(context, e.message ?: "unknown error")
            false
        }
    }
}
