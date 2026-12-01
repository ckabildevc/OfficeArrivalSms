package com.example.officearrival

import androidx.room.TypeConverter

/** Explicit string-based enum conversion so storage survives future enum reordering. */
class Converters {
    @TypeConverter
    fun fromType(v: SmsType): String = v.name

    @TypeConverter
    fun toType(v: String): SmsType = SmsType.valueOf(v)

    @TypeConverter
    fun fromStatus(v: SmsStatus): String = v.name

    @TypeConverter
    fun toStatus(v: String): SmsStatus = SmsStatus.valueOf(v)
}
