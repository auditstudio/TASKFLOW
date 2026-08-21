package com.example.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeUtils {

    private val dateFormats = listOf(
        "yyyy-MM-dd",
        "yyyy/MM/dd",
        "dd-MM-yyyy",
        "dd/MM/yyyy",
        "MM/dd/yyyy",
        "MMM d, yyyy",
        "MMMM d, yyyy",
        "d MMM yyyy",
        "d MMMM yyyy",
        "EEEE, d MMMM yyyy"
    )

    private val timeFormats = listOf(
        "hh:mm a",
        "h:mm a",
        "hh:mma",
        "h:mma",
        "hh:mm:ss a",
        "HH:mm",
        "H:mm",
        "HH:mm:ss"
    )

    fun parseDate(dateStr: String): Date? {
        val clean = dateStr.trim()
        if (clean.isEmpty()) return null
        for (pattern in dateFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val parsed = sdf.parse(clean)
                if (parsed != null) return parsed
            } catch (_: Exception) {}
            try {
                val sdf = SimpleDateFormat(pattern, Locale.getDefault()).apply { isLenient = false }
                val parsed = sdf.parse(clean)
                if (parsed != null) return parsed
            } catch (_: Exception) {}
        }
        return null
    }

    fun parseTime(timeStr: String): Pair<Int, Int>? {
        val clean = timeStr.trim().uppercase(Locale.US)
        if (clean.isEmpty()) return null

        for (pattern in timeFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val parsed = sdf.parse(clean)
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply { time = parsed }
                    return Pair(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                }
            } catch (_: Exception) {}
            try {
                val sdf = SimpleDateFormat(pattern, Locale.getDefault()).apply { isLenient = false }
                val parsed = sdf.parse(clean)
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply { time = parsed }
                    return Pair(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                }
            } catch (_: Exception) {}
        }

        // Regex fallback: e.g. "9:30pm" or "09:30" or "9"
        val regex12 = Regex("""^(\d{1,2})(?::(\d{1,2}))?\s*(AM|PM)$""", RegexOption.IGNORE_CASE)
        val match12 = regex12.find(clean)
        if (match12 != null) {
            var hour = match12.groupValues[1].toIntOrNull() ?: 0
            val min = match12.groupValues[2].toIntOrNull() ?: 0
            val amPm = match12.groupValues[3].uppercase(Locale.US)
            if (amPm == "PM" && hour < 12) hour += 12
            if (amPm == "AM" && hour == 12) hour = 0
            return Pair(hour, min)
        }

        val regex24 = Regex("""^(\d{1,2}):(\d{1,2})$""")
        val match24 = regex24.find(clean)
        if (match24 != null) {
            val hour = match24.groupValues[1].toIntOrNull() ?: 0
            val min = match24.groupValues[2].toIntOrNull() ?: 0
            return Pair(hour, min)
        }

        return null
    }

    fun parseTaskDateTime(dueDate: String, reminderTime: String): Long? {
        val parsedDate = parseDate(dueDate) ?: return null
        val timePair = parseTime(reminderTime) ?: Pair(9, 0) // default 09:00

        val cal = Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, timePair.first)
            set(Calendar.MINUTE, timePair.second)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isDateTimePast(dueDate: String, reminderTime: String): Boolean {
        val millis = parseTaskDateTime(dueDate, reminderTime) ?: return false
        return millis < System.currentTimeMillis()
    }

    fun formatTimeToAmPm(timeStr: String): String {
        val timePair = parseTime(timeStr) ?: return timeStr.ifBlank { "09:00 AM" }
        val hour24 = timePair.first
        val min = timePair.second
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, min, amPm)
    }

    fun formatDateToStandard(dateStr: String): String {
        val date = parseDate(dateStr) ?: return dateStr.ifBlank {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
    }

    fun getTimeAmPmComponents(timeStr: String): Triple<Int, Int, String> {
        val timePair = parseTime(timeStr) ?: Pair(9, 0)
        val hour24 = timePair.first
        val min = timePair.second
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return Triple(hour12, min, amPm)
    }

    fun buildTimeString(hour12: Int, minute: Int, amPm: String): String {
        val validHour = if (hour12 in 1..12) hour12 else 9
        val validMin = if (minute in 0..59) minute else 0
        val validAmPm = if (amPm.equals("PM", ignoreCase = true)) "PM" else "AM"
        return String.format(Locale.US, "%02d:%02d %s", validHour, validMin, validAmPm)
    }

    fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun getCurrentTimeAmPm(): String {
        return SimpleDateFormat("hh:mm a", Locale.US).format(Date())
    }
}
