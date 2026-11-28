package com.example.officearrival

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object SmsSender {
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

    /**
     * Sends the arrival SMS. A real send records today's date (so only one goes out per day);
     * a test send does not, so testing never blocks the real arrival message.
     * Returns true if handed to the radio.
     */
    fun sendArrival(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(),
        isTest: Boolean = false
    ): Boolean {
        val prefs = Prefs(context)
        if (prefs.phone.isBlank()) return false
        val body = prefs.template.replace("{time}", now.format(TIME_FMT))
        val text = if (isTest) "[Test] $body" else body
        return try {
            val sms = if (Build.VERSION.SDK_INT >= 31)
                context.getSystemService(SmsManager::class.java)
            else
                @Suppress("DEPRECATION") SmsManager.getDefault()
            val parts = sms.divideMessage(text)
            sms.sendMultipartTextMessage(prefs.phone, null, parts, null, null)
            if (!isTest) {
                prefs.lastSentDate = now.toLocalDate().toString()
                prefs.lastSentTime = now.format(TIME_FMT)
            }
            Notifier.sent(context, prefs.phone)
            true
        } catch (e: Exception) { // SecurityException if permission missing, etc.
            Notifier.failed(context, e.message ?: "unknown error")
            false
        }
    }
}
