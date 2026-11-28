package com.example.officearrival

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

object Scheduler {
    private const val WORK = "daily_setup"

    /** Enqueue the next 10:55 setup run (today if still ahead, otherwise tomorrow). */
    fun scheduleNextDaily(c: Context) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(SendPolicy.DAILY_SETUP_TIME)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val req = OneTimeWorkRequestBuilder<DailyWorker>()
            .setInitialDelay(Duration.between(now, next))
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelDaily(c: Context) {
        WorkManager.getInstance(c).cancelUniqueWork(WORK)
        alarmManager(c).cancel(fallbackIntent(c))
    }

    /** Inexact alarm around 11:50 for the manual-send fallback notification. */
    fun scheduleFallbackToday(c: Context) {
        val now = LocalDateTime.now()
        val at = now.toLocalDate().atTime(SendPolicy.FALLBACK_TIME)
        if (!at.isAfter(now)) return
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, fallbackIntent(c))
    }

    private fun alarmManager(c: Context) = c.getSystemService(AlarmManager::class.java)

    private fun fallbackIntent(c: Context) = PendingIntent.getBroadcast(
        c, 20, Intent(c, FallbackReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Everything needed after enabling, after reboot, and after an app update. */
    fun setupAll(c: Context) {
        if (!Prefs(c).enabled) return
        GeofenceManager.register(c)
        scheduleFallbackToday(c)
        scheduleNextDaily(c)
    }
}

class DailyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        Scheduler.setupAll(applicationContext)
        return Result.success()
    }
}
