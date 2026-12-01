package com.example.officearrival

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsHistoryDao {
    @Insert
    suspend fun insert(entry: SmsHistoryEntity): Long

    @Query("SELECT * FROM sms_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SmsHistoryEntity>>
}
