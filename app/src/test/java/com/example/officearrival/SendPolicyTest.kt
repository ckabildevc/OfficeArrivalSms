package com.example.officearrival

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class SendPolicyTest {
    // 2026-11-23 is a Monday, 2026-11-28 is a Saturday.
    private fun at(day: Int, h: Int, m: Int) = LocalDateTime.of(2026, 11, day, h, m)

    @Test fun sendsInsideWindowOnWeekday() =
        assertTrue(SendPolicy.shouldSend(at(23, 11, 30), ""))

    @Test fun windowBoundaries() {
        assertTrue(SendPolicy.shouldSend(at(23, 11, 0), ""))
        assertFalse(SendPolicy.shouldSend(at(23, 10, 59), ""))
        assertFalse(SendPolicy.shouldSend(at(23, 12, 0), ""))
    }

    @Test fun skipsWeekend() =
        assertFalse(SendPolicy.shouldSend(at(28, 11, 30), ""))

    @Test fun onlyOncePerDay() {
        assertFalse(SendPolicy.shouldSend(at(23, 11, 30), "2026-11-23"))
        assertTrue(SendPolicy.shouldSend(at(23, 11, 30), "2026-11-22"))
    }

    @Test fun exitSendsAnyTimeOnWeekday() {
        assertTrue(SendPolicy.shouldSendExit(at(23, 8, 0), ""))
        assertTrue(SendPolicy.shouldSendExit(at(23, 18, 45), ""))
    }

    @Test fun exitSkipsWeekend() =
        assertFalse(SendPolicy.shouldSendExit(at(28, 15, 0), ""))

    @Test fun exitOnlyOncePerDay() {
        assertFalse(SendPolicy.shouldSendExit(at(23, 18, 0), "2026-11-23"))
        assertTrue(SendPolicy.shouldSendExit(at(23, 18, 0), "2026-11-22"))
    }
}
