package com.example.domain

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DeviceCalendarAccount(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val isPrimary: Boolean
)

data class DeviceCalendarEvent(
    val eventId: Long,
    val calendarId: Long,
    val calendarName: String,
    val title: String,
    val location: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean
)

enum class ScheduleConflictSource {
    DEVICE_CALENDAR,
    EMET_SCHEDULE
}

data class ScheduleConflict(
    val source: ScheduleConflictSource,
    val title: String,
    val timeRangeLabel: String,
    val locationOrContext: String,
    val isAllDay: Boolean = false,
    val deviceEventId: Long? = null,
    val scheduleEntryId: Long? = null
)

data class DeviceCalendarUiState(
    val hasReadPermission: Boolean = false,
    val hasWritePermission: Boolean = false,
    val isLoading: Boolean = false,
    val writableCalendars: List<DeviceCalendarAccount> = emptyList(),
    val selectedCalendarId: Long? = null,
    val events: List<DeviceCalendarEvent> = emptyList(),
    val showExternalEventsInAgenda: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val errorMessage: String? = null
) {
    val isConnected: Boolean get() = hasReadPermission
    val canWriteToCalendar: Boolean get() = hasWritePermission && writableCalendars.isNotEmpty()
    val effectiveCalendarId: Long?
        get() = selectedCalendarId?.takeIf { id -> writableCalendars.any { it.id == id } }
            ?: writableCalendars.firstOrNull { it.isPrimary }?.id
            ?: writableCalendars.firstOrNull()?.id
}

data class SeriesProgressSummary(
    val totalParts: Int,
    val preachedParts: Int,
    val nextScheduledEntry: PreachingScheduleEntry?
) {
    val progressFraction: Float
        get() = if (totalParts <= 0) 0f else (preachedParts.toFloat() / totalParts.toFloat()).coerceIn(0f, 1f)
}

object DeviceCalendarBridge {

    private val PT_BR = Locale("pt", "BR")
    private const val ONE_DAY_MS = 86_400_000L

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun parseTimeLabelToHourMinute(timeLabel: String): Pair<Int, Int> {
        val cleaned = timeLabel.trim()
        val match = Regex("^(\\d{1,2})[:hH](\\d{2})$").find(cleaned)
        if (match != null) {
            val h = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 19
            val m = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            return h to m
        }
        val onlyHour = Regex("^(\\d{1,2})[hH]?$").find(cleaned)?.groupValues?.get(1)?.toIntOrNull()
        return if (onlyHour != null) onlyHour.coerceIn(0, 23) to 0 else 19 to 0
    }

    fun formatHourMinute(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun startOfDayMillis(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun combineDateAndTimeMillis(
        dateMillis: Long,
        timeLabel: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val (hour, minute) = parseTimeLabelToHourMinute(timeLabel)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Converts Material3 DatePicker UTC midnight millis into the equivalent local calendar date
     * (preserving year/month/day without timezone drift) combined with the chosen timeLabel.
     */
    fun utcDatePickerMillisToLocalMillis(
        utcMillis: Long,
        timeLabel: String,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val (hour, minute) = parseTimeLabelToHourMinute(timeLabel)
        val localCal = Calendar.getInstance(localTimeZone).apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                hour,
                minute,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun localMillisToUtcDatePickerMillis(
        localMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val localCal = Calendar.getInstance(localTimeZone).apply { timeInMillis = localMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    fun isSameLocalDay(
        aMillis: Long,
        bMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val calA = Calendar.getInstance(timeZone).apply { timeInMillis = aMillis }
        val calB = Calendar.getInstance(timeZone).apply { timeInMillis = bMillis }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    private fun isAllDayEventOnLocalDate(
        event: DeviceCalendarEvent,
        targetLocalMillis: Long,
        localTimeZone: TimeZone
    ): Boolean {
        val targetCal = Calendar.getInstance(localTimeZone).apply { timeInMillis = targetLocalMillis }
        val targetUtcStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                targetCal.get(Calendar.YEAR),
                targetCal.get(Calendar.MONTH),
                targetCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val targetUtcEnd = targetUtcStart + ONE_DAY_MS
        val effectiveEnd = event.endMillis.coerceAtLeast(event.startMillis + ONE_DAY_MS)
        return event.startMillis < targetUtcEnd && effectiveEnd > targetUtcStart
    }

    fun formatDatePtBr(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("dd/MM/yyyy", PT_BR).apply { this.timeZone = timeZone }
        return fmt.format(Date(epochMillis))
    }

    fun formatShortDayHeaderPtBr(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("EEE, dd 'de' MMM", PT_BR).apply { this.timeZone = timeZone }
        return fmt.format(Date(epochMillis)).replaceFirstChar { it.titlecase(PT_BR) }
    }

    fun formatTimeRange(
        startMillis: Long,
        endMillis: Long,
        isAllDay: Boolean,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (isAllDay) return "Dia inteiro"
        val fmt = SimpleDateFormat("HH:mm", PT_BR).apply { this.timeZone = timeZone }
        val safeEnd = endMillis.coerceAtLeast(startMillis + 60_000L)
        return "${fmt.format(Date(startMillis))}–${fmt.format(Date(safeEnd))}"
    }

    fun formatProximityBadge(
        scheduledDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val todayStart = startOfDayMillis(nowMillis, timeZone)
        val targetStart = startOfDayMillis(scheduledDateMillis, timeZone)
        val diffDays = ((targetStart - todayStart) / ONE_DAY_MS).toInt()
        return when {
            diffDays == 0 -> "Hoje"
            diffDays == 1 -> "Amanhã"
            diffDays in 2..6 -> "Em $diffDays dias"
            diffDays in 7..13 -> "Próxima semana"
            diffDays > 13 -> "Em $diffDays dias"
            diffDays == -1 -> "Ontem"
            else -> "Há ${-diffDays} dias"
        }
    }

    fun eventsOnSameDay(
        targetDateMillis: Long,
        deviceEvents: List<DeviceCalendarEvent>,
        excludeDeviceEventId: Long? = null,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<DeviceCalendarEvent> {
        val dayStart = startOfDayMillis(targetDateMillis, timeZone)
        val dayEnd = dayStart + ONE_DAY_MS
        return deviceEvents
            .filter { event ->
                if (excludeDeviceEventId != null && event.eventId == excludeDeviceEventId) {
                    false
                } else if (event.isAllDay) {
                    isAllDayEventOnLocalDate(event, targetDateMillis, timeZone)
                } else {
                    val safeEnd = event.endMillis.coerceAtLeast(event.startMillis + 60_000L)
                    event.startMillis < dayEnd && safeEnd > dayStart
                }
            }
            .sortedWith(compareByDescending<DeviceCalendarEvent> { it.isAllDay }.thenBy { it.startMillis })
    }

    fun findTimeConflicts(
        startMillis: Long,
        durationMinutes: Int,
        deviceEvents: List<DeviceCalendarEvent>,
        localEntries: List<PreachingScheduleEntry>,
        excludeScheduleId: Long? = null,
        excludeDeviceEventId: Long? = null,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduleConflict> {
        val safeDuration = durationMinutes.coerceIn(15, 720)
        val endMillis = startMillis + safeDuration * 60_000L
        val conflicts = mutableListOf<ScheduleConflict>()

        for (event in deviceEvents) {
            if (excludeDeviceEventId != null && event.eventId == excludeDeviceEventId) continue
            val overlaps = if (event.isAllDay) {
                isAllDayEventOnLocalDate(event, startMillis, timeZone)
            } else {
                val evEnd = event.endMillis.coerceAtLeast(event.startMillis + 60_000L)
                startMillis < evEnd && event.startMillis < endMillis
            }
            if (overlaps) {
                conflicts += ScheduleConflict(
                    source = ScheduleConflictSource.DEVICE_CALENDAR,
                    title = event.title.ifBlank { "Compromisso na agenda" },
                    timeRangeLabel = formatTimeRange(event.startMillis, event.endMillis, event.isAllDay, timeZone),
                    locationOrContext = event.location.ifBlank { event.calendarName },
                    isAllDay = event.isAllDay,
                    deviceEventId = event.eventId
                )
            }
        }

        for (entry in localEntries) {
            if (entry.status == "CANCELLED") continue
            if (excludeScheduleId != null && entry.id == excludeScheduleId) continue
            val otherStart = entry.scheduledDateMillis
            val otherEnd = otherStart + entry.durationMinutes.coerceIn(15, 720) * 60_000L
            if (startMillis < otherEnd && otherStart < endMillis) {
                conflicts += ScheduleConflict(
                    source = ScheduleConflictSource.EMET_SCHEDULE,
                    title = entry.plannedTitle.ifBlank { entry.churchOrEvent },
                    timeRangeLabel = formatTimeRange(otherStart, otherEnd, false, timeZone),
                    locationOrContext = listOf(entry.churchOrEvent, entry.serviceType)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    isAllDay = false,
                    scheduleEntryId = entry.id
                )
            }
        }

        return conflicts
    }

    fun computeSeriesProgress(
        seriesId: Long,
        outlines: List<OutlineWithTopics>,
        scheduleEntries: List<PreachingScheduleEntry>
    ): SeriesProgressSummary {
        val seriesOutlines = outlines.filter { it.outline.seriesId == seriesId }
        val completedOutlineIds = scheduleEntries
            .asSequence()
            .filter { it.status == "COMPLETED" && it.outlineId != null }
            .mapNotNull { it.outlineId }
            .toSet()

        val preachedCount = seriesOutlines.count { ow ->
            ow.deliveryLogs.isNotEmpty() || ow.outline.id in completedOutlineIds
        }
        val outlineIds = seriesOutlines.map { it.outline.id }.toSet()
        val nowStart = startOfDayMillis(System.currentTimeMillis())
        val nextEntry = scheduleEntries
            .filter { entry ->
                entry.status == "SCHEDULED" &&
                    entry.scheduledDateMillis >= nowStart &&
                    (entry.seriesId == seriesId || (entry.outlineId != null && entry.outlineId in outlineIds))
            }
            .minByOrNull { it.scheduledDateMillis }

        return SeriesProgressSummary(
            totalParts = seriesOutlines.size,
            preachedParts = preachedCount,
            nextScheduledEntry = nextEntry
        )
    }

    suspend fun listWritableCalendars(context: Context): List<DeviceCalendarAccount> =
        withContext(Dispatchers.IO) {
            if (!hasReadPermission(context)) return@withContext emptyList()
            val result = mutableListOf<DeviceCalendarAccount>()
            val projection = arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.IS_PRIMARY,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                CalendarContract.Calendars.VISIBLE
            )
            val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ? AND ${CalendarContract.Calendars.VISIBLE} = 1"
            val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
            runCatching {
                context.contentResolver.query(
                    CalendarContract.Calendars.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                    val nameCol = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                    val accountCol = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                    val primaryCol = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                    while (cursor.moveToNext()) {
                        val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                        val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                        val accountName = if (accountCol >= 0) cursor.getString(accountCol).orEmpty() else ""
                        val isPrimary = primaryCol >= 0 && cursor.getInt(primaryCol) == 1
                        result += DeviceCalendarAccount(
                            id = id,
                            displayName = displayName.ifBlank { accountName.ifBlank { "Agenda #$id" } },
                            accountName = accountName,
                            isPrimary = isPrimary
                        )
                    }
                }
            }
            result
        }

    suspend fun queryEventsInRange(
        context: Context,
        startMillis: Long,
        endMillis: Long
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasReadPermission(context)) return@withContext emptyList()
        val result = mutableListOf<DeviceCalendarEvent>()
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, startMillis)
        ContentUris.appendId(builder, endMillis)
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val eventIdCol = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val calIdCol = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val calNameCol = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val locCol = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val beginCol = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endCol = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayCol = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                while (cursor.moveToNext()) {
                    val eventId = if (eventIdCol >= 0) cursor.getLong(eventIdCol) else continue
                    val calId = if (calIdCol >= 0) cursor.getLong(calIdCol) else 0L
                    val calName = if (calNameCol >= 0) cursor.getString(calNameCol).orEmpty() else ""
                    val title = if (titleCol >= 0) cursor.getString(titleCol).orEmpty() else ""
                    val loc = if (locCol >= 0) cursor.getString(locCol).orEmpty() else ""
                    val begin = if (beginCol >= 0) cursor.getLong(beginCol) else 0L
                    val end = if (endCol >= 0) cursor.getLong(endCol) else begin
                    val allDay = allDayCol >= 0 && cursor.getInt(allDayCol) == 1
                    result += DeviceCalendarEvent(
                        eventId = eventId,
                        calendarId = calId,
                        calendarName = calName,
                        title = title.ifBlank { "Compromisso" },
                        location = loc,
                        startMillis = begin,
                        endMillis = end,
                        isAllDay = allDay
                    )
                }
            }
        }
        result
    }

    fun buildDeviceCalendarEventTitle(
        entry: PreachingScheduleEntry,
        outlineTitle: String? = null
    ): String {
        val main = outlineTitle?.takeIf { it.isNotBlank() }
            ?: entry.plannedTitle.takeIf { it.isNotBlank() }
            ?: entry.churchOrEvent.takeIf { it.isNotBlank() }
            ?: "Compromisso"
        val rawType = entry.serviceType.trim()
        val prefix = when {
            rawType.isNotBlank() -> rawType
            outlineTitle != null || entry.outlineId != null -> "Pregação"
            else -> "Compromisso"
        }
        return if (main.startsWith(prefix, ignoreCase = true)) {
            main
        } else {
            "$prefix: $main"
        }
    }

    suspend fun upsertPreachingEvent(
        context: Context,
        calendarId: Long,
        existingEventId: Long?,
        entry: PreachingScheduleEntry,
        outlineTitle: String?,
        seriesTitle: String?
    ): Result<Long> = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) {
            return@withContext Result.failure(SecurityException("Sem permissão de escrita na agenda do celular."))
        }
        runCatching {
            val startMillis = entry.scheduledDateMillis
            val endMillis = startMillis + entry.durationMinutes.coerceIn(15, 720) * 60_000L
            val resolvedTitle = buildDeviceCalendarEventTitle(entry, outlineTitle)
            val location = listOf(entry.churchOrEvent, entry.cityOrContext)
                .filter { it.isNotBlank() }
                .joinToString(" — ")
            val description = buildString {
                if (entry.serviceType.isNotBlank()) appendLine("Tipo: ${entry.serviceType}")
                if (!seriesTitle.isNullOrBlank()) appendLine("Série: $seriesTitle")
                if (entry.baseReference.isNotBlank()) appendLine("Texto-base: ${entry.baseReference}")
                if (entry.notes.isNotBlank()) {
                    appendLine()
                    appendLine(entry.notes.trim())
                }
                appendLine()
                append("Agendado pelo Emet · Bíblia & Exegese")
            }.trim()

            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, resolvedTitle)
                put(CalendarContract.Events.EVENT_LOCATION, location)
                put(CalendarContract.Events.DESCRIPTION, description)
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }

            if (existingEventId != null && existingEventId > 0L) {
                val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingEventId)
                val updatedRows = context.contentResolver.update(updateUri, values, null, null)
                if (updatedRows > 0) {
                    return@runCatching existingEventId
                }
            }

            val insertedUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                ?: error("Não foi possível criar o evento na agenda do dispositivo.")
            val newEventId = insertedUri.lastPathSegment?.toLongOrNull()
                ?: error("ID de evento inválido retornado pela agenda do dispositivo.")

            runCatching {
                val reminderValues = ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, newEventId)
                    put(CalendarContract.Reminders.MINUTES, 60)
                    put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                }
                context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
            }

            newEventId
        }
    }

    suspend fun deletePreachingEvent(context: Context, eventId: Long): Boolean =
        withContext(Dispatchers.IO) {
            if (!hasWritePermission(context) || eventId <= 0L) return@withContext false
            runCatching {
                val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
                context.contentResolver.delete(deleteUri, null, null) > 0
            }.getOrDefault(false)
        }
}
