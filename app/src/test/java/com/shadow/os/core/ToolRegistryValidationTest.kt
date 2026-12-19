package com.shadow.os.core

import com.shadow.os.core.ai.ReminderParser
import org.junit.Assert.*
import org.junit.Test

class ToolRegistryValidationTest {
    @Test
    fun reminderParserRejectsPastTime() {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val parser = ReminderParser(zone)
        val now = java.time.ZonedDateTime.of(2026, 1, 2, 10, 0, 0, 0, zone)
        // explicit past today case: 7am today but now 10am should become clarification or tomorrow depending on logic
        val r = parser.parse("Remind me today at 7 AM to study", now)
        // our parser moves past no-date times to tomorrow, but explicit today+past should be clarification
        val due = r.dueAtMillis
        assertTrue(r.needsClarification || (due != null && due > now.toInstant().toEpochMilli()))
    }

    @Test
    fun titleExtractionIsClean() {
        val parser = ReminderParser(java.time.ZoneId.of("Asia/Kolkata"))
        val now = java.time.ZonedDateTime.of(2026, 1, 1, 10, 0, 0, 0, java.time.ZoneId.of("Asia/Kolkata"))
        val r = parser.parse("Remind me tomorrow at 7 AM to study physics", now)
        assertFalse(r.title.lowercase().contains("remind"))
        assertTrue(r.title.isNotBlank())
    }
}
