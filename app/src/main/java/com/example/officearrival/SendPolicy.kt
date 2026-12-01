package com.example.officearrival

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

/** Pure decision logic: should an arrival SMS be sent right now? */
object SendPolicy {
    val WINDOW_START: LocalTime = LocalTime.of(11, 0)
    val WINDOW_END: LocalTime = LocalTime.of(12, 0)
    val FALLBACK_TIME: LocalTime = LocalTime.of(11, 50)
    val DAILY_SETUP_TIME: LocalTime = LocalTime.of(10, 55)

    private val ACTIVE_DAYS = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    )

    fun isActiveDay(now: LocalDateTime) = now.dayOfWeek in ACTIVE_DAYS

    fun isInWindow(now: LocalDateTime): Boolean {
        val t = now.toLocalTime()
        return !t.isBefore(WINDOW_START) && t.isBefore(WINDOW_END)
    }

    fun alreadySentToday(now: LocalDateTime, lastSentDate: String) =
        lastSentDate == now.toLocalDate().toString()

    fun shouldSend(now: LocalDateTime, lastSentDate: String): Boolean =
        isActiveDay(now) && isInWindow(now) && !alreadySentToday(now, lastSentDate)

    /** Exit SMS: once per active (Mon-Fri) day, no time-of-day window. */
    fun shouldSendExit(now: LocalDateTime, lastExitSentDate: String): Boolean =
        isActiveDay(now) && !alreadySentToday(now, lastExitSentDate)
}
