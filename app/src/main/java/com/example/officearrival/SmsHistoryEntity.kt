package com.example.officearrival

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SmsType { ARRIVAL, EXIT }
enum class SmsStatus { SENT, FAILED }

@Entity(tableName = "sms_history")
data class SmsHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val type: SmsType,
    val isTest: Boolean,
    val phone: String,
    val message: String,
    val status: SmsStatus,
    val error: String? = null
)
