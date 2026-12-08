package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DeadlineUrgency {
    CRITICAL_WARNING,
    UPCOMING_SOON,
    STANDARD,
}

object AcademicFormatters {
    private const val DAY_MS = 86_400_000L

    fun isWithinAlertWindow(
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
        nowMs: Long,
    ): Boolean {
        val remainingMs = dueAtEpochMs - nowMs
        val leadMs = alertLeadTimeDays.coerceAtLeast(1) * DAY_MS
        return remainingMs <= leadMs
    }

    fun computeUrgency(
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
        nowMs: Long,
    ): DeadlineUrgency {
        val remainingMs = dueAtEpochMs - nowMs
        return when {
            isWithinAlertWindow(dueAtEpochMs, alertLeadTimeDays, nowMs) ->
                DeadlineUrgency.CRITICAL_WARNING
            remainingMs < 7L * DAY_MS ->
                DeadlineUrgency.UPCOMING_SOON
            else ->
                DeadlineUrgency.STANDARD
        }
    }

    fun formatCountdown(dueAtEpochMs: Long, nowMs: Long): String {
        val remainingMs = dueAtEpochMs - nowMs
        if (remainingMs <= 0L) return "OVERDUE"

        val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L

        return when {
            days > 0L -> "${days}d ${hours}h left"
            hours > 0L -> "${hours}h ${minutes}m left"
            else -> "${minutes}m left"
        }
    }

    fun formatDueDateTime(epochMs: Long): String {
        val formatter = SimpleDateFormat("MMM dd · h:mm a", Locale.US)
        return formatter.format(Date(epochMs))
    }

    fun formatDueDateShort(epochMs: Long): String {
        val formatter = SimpleDateFormat("EEE, MMM dd", Locale.US)
        return formatter.format(Date(epochMs))
    }

    fun formatDueTimeShort(epochMs: Long): String {
        val formatter = SimpleDateFormat("h:mm a", Locale.US)
        return formatter.format(Date(epochMs))
    }

    fun formatHoursLogged(totalSeconds: Long): String {
        val hours = totalSeconds.coerceAtLeast(0L).toDouble() / 3600.0
        return String.format(Locale.US, "%.1fh", hours)
    }

    fun formatStudySession(elapsedSeconds: Long): String {
        val safe = elapsedSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    private val PLACEHOLDER_TAGS = setOf(
        "null",
        "none",
        "nil",
        "n/a",
        "na",
        "-",
        "--",
        "undefined",
    )

    fun sanitizeCourseTag(raw: String?): String {
        if (raw == null) return ""
        val cleaned = raw
            .replace(Regex("[\\u200B-\\u200D\\uFEFF\\u00A0\\u202A-\\u202E\\u2060]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return ""
        return if (cleaned.lowercase(Locale.US) in PLACEHOLDER_TAGS) "" else cleaned
    }

    fun sanitizeWishlistTag(raw: String?): String {
        return sanitizeCourseTag(raw).take(32).trim()
    }
}
