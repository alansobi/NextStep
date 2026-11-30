package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object WeekdaySchedule {
    const val MONDAY = 0
    const val TUESDAY = 1
    const val WEDNESDAY = 2
    const val THURSDAY = 3
    const val FRIDAY = 4
    const val SATURDAY = 5
    const val SUNDAY = 6

    const val ALL_DAYS_COUNT = 7
    const val ALL_DAYS_MASK = 0b1111111

    val defaultPushMask: Int = (1 shl MONDAY) or (1 shl THURSDAY)
    val defaultPullMask: Int = (1 shl TUESDAY) or (1 shl FRIDAY)
    val defaultLegsMask: Int = (1 shl WEDNESDAY) or (1 shl SATURDAY)

    fun todayWeekdayIndex(nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> MONDAY
            Calendar.TUESDAY -> TUESDAY
            Calendar.WEDNESDAY -> WEDNESDAY
            Calendar.THURSDAY -> THURSDAY
            Calendar.FRIDAY -> FRIDAY
            Calendar.SATURDAY -> SATURDAY
            Calendar.SUNDAY -> SUNDAY
            else -> MONDAY
        }
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }

    fun isDayAssigned(mask: Int, dayIndex: Int): Boolean {
        if (dayIndex !in 0 until ALL_DAYS_COUNT) return false
        return (mask and (1 shl dayIndex)) != 0
    }

    fun toggleDayBit(mask: Int, dayIndex: Int): Int {
        if (dayIndex !in 0 until ALL_DAYS_COUNT) return mask
        return mask xor (1 shl dayIndex)
    }

    fun singleCharLabel(dayIndex: Int): String = when (dayIndex) {
        MONDAY -> "M"
        TUESDAY -> "T"
        WEDNESDAY -> "W"
        THURSDAY -> "T"
        FRIDAY -> "F"
        SATURDAY -> "S"
        SUNDAY -> "S"
        else -> ""
    }

    fun shortName(dayIndex: Int): String = when (dayIndex) {
        MONDAY -> "Mon"
        TUESDAY -> "Tue"
        WEDNESDAY -> "Wed"
        THURSDAY -> "Thu"
        FRIDAY -> "Fri"
        SATURDAY -> "Sat"
        SUNDAY -> "Sun"
        else -> ""
    }

    fun fullName(dayIndex: Int): String = when (dayIndex) {
        MONDAY -> "Monday"
        TUESDAY -> "Tuesday"
        WEDNESDAY -> "Wednesday"
        THURSDAY -> "Thursday"
        FRIDAY -> "Friday"
        SATURDAY -> "Saturday"
        SUNDAY -> "Sunday"
        else -> ""
    }

    fun formatAssignedDays(mask: Int): String {
        val days = (0 until ALL_DAYS_COUNT)
            .filter { isDayAssigned(mask, it) }
            .map { shortName(it) }
        return if (days.isEmpty()) "Unscheduled" else days.joinToString(" · ")
    }
}
