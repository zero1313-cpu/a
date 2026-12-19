package com.shadow.os.core

import com.shadow.os.core.ai.ReminderParser
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderParserTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val parser = ReminderParser(zone)

    @Test
    fun parsesTomorrowMorning() {
        val now = ZonedDateTime.of(2026, 1, 1, 10, 0, 0, 0, zone)
        val r = parser.parse("Remind me tomorrow at 7 AM to study physics", now)
        assertFalse(r.needsClarification)
        assertNotNull(r.dueAtMillis)
        assertTrue(r.title.lowercase().contains("study"))
    }

    @Test
    fun needsClarificationWithoutTime() {
        val now = ZonedDateTime.of(2026, 1, 1, 10, 0, 0, 0, zone)
        val r = parser.parse("Remind me to call mom", now)
        assertTrue(r.needsClarification)
        assertNull(r.dueAtMillis)
    }

    @Test
    fun parsesInMinutes() {
        val now = ZonedDateTime.of(2026, 1, 1, 10, 0, 0, 0, zone)
        val r = parser.parse("Remind me in 15 minutes to drink water", now)
        assertFalse(r.needsClarification)
        assertEquals(now.plusMinutes(15).toInstant().toEpochMilli(), r.dueAtMillis)
    }
}
