package com.example.domain

import com.example.data.model.ReadingPlanDay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Timezone- and DST-safe calendar schedule calculations for Emet Reading Plans.
 * Uses local calendar dates mapped onto UTC day indices so schedule math works
 * identically across API 24–37 without requiring java.time desugaring.
 */
object ReadingPlanScheduleHelper {

    private const val MILLIS_PER_DAY = 86_400_000L
    private val ptBrLocale = Locale("pt", "BR")
    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    data class PlanScheduleSummary(
        val startDayIndex: Long,
        val todayDayIndex: Long,
        val overdueCount: Int,
        val nextPendingDay: ReadingPlanDay?,
        val nextPendingScheduledDayIndex: Long?,
        val projectedEndDayIndex: Long,
        val isAlignedToToday: Boolean,
        val isAheadOfSchedule: Boolean
    )

    fun todayLocalDayIndex(nowMs: Long = System.currentTimeMillis()): Long =
        epochMsToLocalDayIndex(nowMs)

    fun epochMsToLocalDayIndex(epochMs: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = epochMs }
        return localDateToDayIndex(
            year = local.get(Calendar.YEAR),
            monthZeroBased = local.get(Calendar.MONTH),
            dayOfMonth = local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun localDateToDayIndex(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(utcTimeZone).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    /**
     * Resolves the effective start day index for [planDays]:
     * 1. Uses [savedStartDayIndex] if the user has an anchored or adjusted schedule.
     * 2. Otherwise, if any day has a completion timestamp, derives the start date from the
     *    earliest completed day so existing users immediately see accurate schedule dates.
     * 3. Otherwise defaults to [todayDayIndex] (Day 1 = Hoje).
     */
    fun resolveEffectiveStartDayIndex(
        planDays: List<ReadingPlanDay>,
        savedStartDayIndex: Long?,
        todayDayIndex: Long = todayLocalDayIndex()
    ): Long {
        if (savedStartDayIndex != null && savedStartDayIndex > 0L) {
            return savedStartDayIndex
        }
        val earliestCompleted = planDays
            .filter { it.isCompleted && it.completedAt > 0L }
            .minByOrNull { it.completedAt }
        if (earliestCompleted != null) {
            val completedDayIndex = epochMsToLocalDayIndex(earliestCompleted.completedAt)
            return completedDayIndex - (earliestCompleted.dayNumber - 1).coerceAtLeast(0)
        }
        return todayDayIndex
    }

    fun scheduledDayIndexFor(startDayIndex: Long, dayNumber: Int): Long =
        startDayIndex + (dayNumber - 1).coerceAtLeast(0)

    /**
     * Computes the new startDayIndex needed so [targetDayNumber] falls on [targetDayIndex]
     * (e.g., today or tomorrow) without altering any completed day records.
     */
    fun computeStartDayIndexForTargetDay(
        targetDayNumber: Int,
        targetDayIndex: Long
    ): Long = targetDayIndex - (targetDayNumber - 1).coerceAtLeast(0)

    fun buildSummary(
        planDays: List<ReadingPlanDay>,
        savedStartDayIndex: Long?,
        todayDayIndex: Long = todayLocalDayIndex()
    ): PlanScheduleSummary {
        val sorted = planDays.sortedBy { it.dayNumber }
        val startDay = resolveEffectiveStartDayIndex(sorted, savedStartDayIndex, todayDayIndex)
        val totalDays = sorted.lastOrNull()?.dayNumber ?: sorted.size.coerceAtLeast(1)
        val nextPending = sorted.firstOrNull { !it.isCompleted }
        val overdueCount = sorted.count { day ->
            !day.isCompleted && scheduledDayIndexFor(startDay, day.dayNumber) < todayDayIndex
        }
        val nextScheduled = nextPending?.let { scheduledDayIndexFor(startDay, it.dayNumber) }
        val projectedEnd = scheduledDayIndexFor(startDay, totalDays)
        return PlanScheduleSummary(
            startDayIndex = startDay,
            todayDayIndex = todayDayIndex,
            overdueCount = overdueCount,
            nextPendingDay = nextPending,
            nextPendingScheduledDayIndex = nextScheduled,
            projectedEndDayIndex = projectedEnd,
            isAlignedToToday = nextScheduled == todayDayIndex,
            isAheadOfSchedule = nextScheduled != null && nextScheduled > todayDayIndex
        )
    }

    fun formatShortDate(dayIndex: Long): String {
        val sdf = SimpleDateFormat("dd/MM", ptBrLocale).apply {
            timeZone = utcTimeZone
        }
        return sdf.format(Date(dayIndex * MILLIS_PER_DAY))
    }

    fun formatFullDate(dayIndex: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", ptBrLocale).apply {
            timeZone = utcTimeZone
        }
        return sdf.format(Date(dayIndex * MILLIS_PER_DAY))
    }

    fun formatDayScheduleBadge(
        scheduledDayIndex: Long,
        todayDayIndex: Long,
        isCompleted: Boolean
    ): String {
        val shortDate = formatShortDate(scheduledDayIndex)
        if (isCompleted) {
            return if (scheduledDayIndex == todayDayIndex) "Hoje · $shortDate" else shortDate
        }
        return when {
            scheduledDayIndex < todayDayIndex -> "Atrasado · $shortDate"
            scheduledDayIndex == todayDayIndex -> "Hoje · $shortDate"
            scheduledDayIndex == todayDayIndex + 1L -> "Amanhã · $shortDate"
            else -> shortDate
        }
    }

    fun serializeStartDates(map: Map<String, Long>): String =
        map.entries
            .filter { (k, v) -> k.isNotBlank() && v > 0L }
            .sortedBy { it.key }
            .joinToString(",") { (k, v) -> "${k.trim()}=$v" }

    fun parseStartDates(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, Long>()
        raw.split(",").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val planId = parts[0].trim()
                val dayIndex = parts[1].trim().toLongOrNull()
                if (planId.isNotEmpty() && dayIndex != null && dayIndex > 0L) {
                    result[planId] = dayIndex
                }
            }
        }
        return result
    }
}
