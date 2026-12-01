package com.example.officearrival

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Fire-and-forget history writer; callers that need the write to finish before their
 *  process can be killed (BroadcastReceivers) should await the returned Job inside goAsync(). */
object HistoryRecorder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun record(
        context: Context,
        type: SmsType,
        isTest: Boolean,
        phone: String,
        message: String,
        status: SmsStatus,
        error: String? = null
    ): Job = scope.launch {
        AppDatabase.get(context).historyDao().insert(
            SmsHistoryEntity(
                timestamp = System.currentTimeMillis(),
                type = type,
                isTest = isTest,
                phone = phone,
                message = message,
                status = status,
                error = error
            )
        )
    }
}
