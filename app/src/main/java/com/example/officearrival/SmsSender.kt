package com.example.officearrival

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import kotlinx.coroutines.Job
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
    ): Boolean = send(context, now, isTest, SmsType.ARRIVAL, Prefs(context).template).first

    /** Same contract as [sendArrival], for the "left the office" message. */
    fun sendExit(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(),
        isTest: Boolean = false
    ): Boolean = send(context, now, isTest, SmsType.EXIT, Prefs(context).exitTemplate).first

    /** Like [sendArrival], but also returns the history-write Job so a BroadcastReceiver using
     *  goAsync() can await it before the process becomes eligible to be killed. */
    fun sendArrivalAwaitable(context: Context, now: LocalDateTime = LocalDateTime.now()): Pair<Boolean, Job?> =
        send(context, now, false, SmsType.ARRIVAL, Prefs(context).template)

    /** Like [sendExit], but also returns the history-write Job (see [sendArrivalAwaitable]). */
    fun sendExitAwaitable(context: Context, now: LocalDateTime = LocalDateTime.now()): Pair<Boolean, Job?> =
        send(context, now, false, SmsType.EXIT, Prefs(context).exitTemplate)

    private fun send(
        context: Context,
        now: LocalDateTime,
        isTest: Boolean,
        type: SmsType,
        template: String
    ): Pair<Boolean, Job?> {
        val prefs = Prefs(context)
        if (prefs.phone.isBlank()) return false to null
        val body = template.replace("{time}", now.format(TIME_FMT))
        val text = if (isTest) "[Test] $body" else body
        return try {
            val sms = if (Build.VERSION.SDK_INT >= 31)
                context.getSystemService(SmsManager::class.java)
            else
                @Suppress("DEPRECATION") SmsManager.getDefault()
            val parts = sms.divideMessage(text)
            sms.sendMultipartTextMessage(prefs.phone, null, parts, null, null)
            if (!isTest) {
                when (type) {
                    SmsType.ARRIVAL -> {
                        prefs.lastSentDate = now.toLocalDate().toString()
                        prefs.lastSentTime = now.format(TIME_FMT)
                    }
                    SmsType.EXIT -> {
                        prefs.lastExitSentDate = now.toLocalDate().toString()
                        prefs.lastExitSentTime = now.format(TIME_FMT)
                    }
                }
            }
            when (type) {
                SmsType.ARRIVAL -> Notifier.sent(context, prefs.phone)
                SmsType.EXIT -> Notifier.sentExit(context, prefs.phone)
            }
            val job = HistoryRecorder.record(context, type, isTest, prefs.phone, text, SmsStatus.SENT)
            true to job
        } catch (e: Exception) { // SecurityException if permission missing, etc.
            val why = e.message ?: "unknown error"
            when (type) {
                SmsType.ARRIVAL -> Notifier.failed(context, why)
                SmsType.EXIT -> Notifier.failedExit(context, why)
            }
            val job = HistoryRecorder.record(context, type, isTest, prefs.phone, text, SmsStatus.FAILED, why)
            false to job
        }
    }
}
