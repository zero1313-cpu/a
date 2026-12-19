package com.shadow.os.core.ai

import java.time.*
import java.util.Locale
import java.util.regex.Pattern

data class ParsedReminder(
    val title: String,
    val dueAtMillis: Long?,
    val needsClarification: Boolean,
    val clarification: String? = null
)

class ReminderParser(private val zone: ZoneId = ZoneId.systemDefault()) {

    fun parse(input: String, now: ZonedDateTime = ZonedDateTime.now(zone)): ParsedReminder {
        val raw = input.trim()
        val lower = raw.lowercase(Locale.getDefault())

        var dt = now.withSecond(0).withNano(0)
        var hasDate = false
        var hasTime = false

        when {
            Regex("\\bday after tomorrow\\b|\\bparso\\b").containsMatchIn(lower) -> { dt = dt.plusDays(2); hasDate = true }
            Regex("\\btomorrow\\b|\\bkal\\b").containsMatchIn(lower) -> { dt = dt.plusDays(1); hasDate = true }
            Regex("\\btoday\\b|\\baaj\\b").containsMatchIn(lower) -> { hasDate = true }
        }

        val dayNames = mapOf(
            "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
            "thursday" to DayOfWeek.THURSDAY, "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY, "sunday" to DayOfWeek.SUNDAY,
            "somvar" to DayOfWeek.MONDAY, "mangal" to DayOfWeek.TUESDAY, "budh" to DayOfWeek.WEDNESDAY,
            "guru" to DayOfWeek.THURSDAY, "shukr" to DayOfWeek.FRIDAY, "shani" to DayOfWeek.SATURDAY, "ravi" to DayOfWeek.SUNDAY
        )
        for ((k, dow) in dayNames) {
            if (Regex("\\b$k\\b").containsMatchIn(lower)) {
                var days = (dow.value - now.dayOfWeek.value + 7) % 7
                if (days == 0) days = 7
                dt = now.plusDays(days.toLong()).withSecond(0).withNano(0)
                hasDate = true
                break
            }
        }

        // Time: 7 am, 7:30pm, 18:00
        val time = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b", RegexOption.IGNORE_CASE).find(lower)
        if (time != null) {
            val hRaw = time.groupValues[1].toIntOrNull()
            val mRaw = time.groupValues[2].ifBlank { "0" }.toIntOrNull() ?: 0
            val ampm = time.groupValues[3].lowercase(Locale.getDefault())
            if (hRaw != null && hRaw in 0..23 && mRaw in 0..59) {
                var hour = hRaw
                when (ampm) {
                    "pm" -> if (hour < 12) hour += 12
                    "am" -> if (hour == 12) hour = 0
                    "" -> {
                        // no am/pm; keep as-is but if "subah"/"morning" or "shaam"/"evening" appears adjust
                        if (Regex("\\b(evening|shaam|raat|night)\\b").containsMatchIn(lower) && hour < 12) hour += 12
                        if (Regex("\\b(morning|subah)\\b").containsMatchIn(lower) && hour == 12) hour = 0
                    }
                }
                if (hour in 0..23) {
                    dt = dt.withHour(hour).withMinute(mRaw)
                    hasTime = true
                }
            }
        }

        // "in X minutes/hours"
        val inMin = Regex("\\bin\\s+(\\d+)\\s*(min|minute|minutes)\\b").find(lower)
        val inHr = Regex("\\bin\\s+(\\d+)\\s*(hour|hours|ghante|ghanta)\\b").find(lower)
        if (inMin != null) {
            dt = now.plusMinutes(inMin.groupValues[1].toLong()).withSecond(0).withNano(0); hasDate = true; hasTime = true
        } else if (inHr != null) {
            dt = now.plusHours(inHr.groupValues[1].toLong()).withSecond(0).withNano(0); hasDate = true; hasTime = true
        }

        val title = extractTitle(raw)
        if (!hasTime) {
            return ParsedReminder(title, null, true, "Time missing. Please specify time, e.g. 'tomorrow 7 AM'. / Time clear nahi hai.")
        }
        var due = dt
        if (!hasDate && due.isBefore(now)) {
            // time given but no date and already passed -> assume tomorrow
            due = due.plusDays(1)
        }
        if (due.isBefore(now)) {
            return ParsedReminder(title, null, true, "The time seems to be in the past. Please specify date/time clearly.")
        }
        return ParsedReminder(title, due.toInstant().toEpochMilli(), false, null)
    }

    private fun extractTitle(raw: String): String {
        var t = raw
        t = t.replace(Regex("(?i)\\b(remind me to|remind me|reminder to|reminder|yaad dilana|yaad dila do|yaad dila|please)\\b"), " ")
        t = t.replace(Regex("(?i)\\b(tomorrow|today|day after tomorrow|kal|aaj|parso)\\b"), " ")
        t = t.replace(Regex("(?i)\\b(at|on|in|by)\\b"), " ")
        t = t.replace(Regex("(?i)\\b(\\d{1,2})(:\\d{2})?\\s*(am|pm)?\\b"), " ")
        t = t.replace(Regex("(?i)\\b(morning|evening|night|subah|shaam|raat)\\b"), " ")
        t = t.replace(Regex("(?i)\\b(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b"), " ")
        t = t.replace(Regex("(?i)\\b(minutes?|hours?|min|ghante|ghanta)\\b"), " ")
        t = t.replace(Regex("\\s+"), " ").trim().trim(',', '.', '-', ':')
        return t.ifBlank { "Reminder" }.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }
}
