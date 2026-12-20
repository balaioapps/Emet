package com.example

import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.domain.DeviceCalendarBridge
import com.example.domain.DeviceCalendarEvent
import com.example.domain.ScheduleConflictSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SeriesAndScheduleUnitTest {

    private val tz: TimeZone = TimeZone.getTimeZone("America/Sao_Paulo")

    private fun localMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(tz).apply {
            clear()
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun utcMidnight(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun detectsPartialOverlapWithDeviceCalendarEvent() {
        val preachingStart = localMillis(2026, Calendar.DECEMBER, 20, 19, 0)
        val deviceEvent = DeviceCalendarEvent(
            eventId = 101L,
            calendarId = 1L,
            calendarName = "Pessoal",
            title = "Jantar em família",
            location = "Casa",
            startMillis = localMillis(2026, Calendar.DECEMBER, 20, 18, 0),
            endMillis = localMillis(2026, Calendar.DECEMBER, 20, 19, 30),
            isAllDay = false
        )

        val conflicts = DeviceCalendarBridge.findTimeConflicts(
            startMillis = preachingStart,
            durationMinutes = 90,
            deviceEvents = listOf(deviceEvent),
            localEntries = emptyList(),
            timeZone = tz
        )

        assertEquals(1, conflicts.size)
        assertEquals(ScheduleConflictSource.DEVICE_CALENDAR, conflicts.first().source)
        assertEquals("Jantar em família", conflicts.first().title)
    }

    @Test
    fun adjacentBackToBackEventsDoNotConflict() {
        val preachingStart = localMillis(2026, Calendar.DECEMBER, 20, 19, 0)
        val beforeEvent = DeviceCalendarEvent(
            eventId = 102L,
            calendarId = 1L,
            calendarName = "Trabalho",
            title = "Reunião anterior",
            location = "",
            startMillis = localMillis(2026, Calendar.DECEMBER, 20, 18, 0),
            endMillis = localMillis(2026, Calendar.DECEMBER, 20, 19, 0),
            isAllDay = false
        )
        val afterEvent = DeviceCalendarEvent(
            eventId = 103L,
            calendarId = 1L,
            calendarName = "Trabalho",
            title = "Compromisso posterior",
            location = "",
            startMillis = localMillis(2026, Calendar.DECEMBER, 20, 20, 30),
            endMillis = localMillis(2026, Calendar.DECEMBER, 20, 21, 30),
            isAllDay = false
        )

        val conflicts = DeviceCalendarBridge.findTimeConflicts(
            startMillis = preachingStart,
            durationMinutes = 90,
            deviceEvents = listOf(beforeEvent, afterEvent),
            localEntries = emptyList(),
            timeZone = tz
        )

        assertTrue(conflicts.isEmpty())
    }

    @Test
    fun excludesOwnSyncedDeviceEventAndOwnScheduleEntry() {
        val preachingStart = localMillis(2026, Calendar.DECEMBER, 20, 19, 0)
        val syncedEvent = DeviceCalendarEvent(
            eventId = 555L,
            calendarId = 1L,
            calendarName = "Google",
            title = "Pregação: Romanos 8",
            location = "Igreja Central",
            startMillis = preachingStart,
            endMillis = preachingStart + 90 * 60_000L,
            isAllDay = false
        )
        val selfEntry = PreachingScheduleEntry(
            id = 42L,
            plannedTitle = "Romanos 8",
            churchOrEvent = "Igreja Central",
            scheduledDateMillis = preachingStart,
            timeLabel = "19:00",
            durationMinutes = 90,
            deviceCalendarEventId = 555L
        )
        val cancelledOther = PreachingScheduleEntry(
            id = 43L,
            plannedTitle = "Cancelado",
            churchOrEvent = "Outra Igreja",
            scheduledDateMillis = preachingStart,
            timeLabel = "19:00",
            durationMinutes = 60,
            status = "CANCELLED"
        )

        val conflicts = DeviceCalendarBridge.findTimeConflicts(
            startMillis = preachingStart,
            durationMinutes = 90,
            deviceEvents = listOf(syncedEvent),
            localEntries = listOf(selfEntry, cancelledOther),
            excludeScheduleId = 42L,
            excludeDeviceEventId = 555L,
            timeZone = tz
        )

        assertTrue(conflicts.isEmpty())
    }

    @Test
    fun detectsAllDayDeviceEventConflictAndLocalScheduleConflict() {
        val preachingStart = localMillis(2026, Calendar.DECEMBER, 21, 19, 30)
        val allDayEvent = DeviceCalendarEvent(
            eventId = 700L,
            calendarId = 2L,
            calendarName = "Viagens",
            title = "Viagem a trabalho",
            location = "SP",
            startMillis = utcMidnight(2026, Calendar.DECEMBER, 21),
            endMillis = utcMidnight(2026, Calendar.DECEMBER, 22),
            isAllDay = true
        )
        val otherPreaching = PreachingScheduleEntry(
            id = 88L,
            plannedTitle = "Culto de Jovens",
            churchOrEvent = "Igreja Esperança",
            scheduledDateMillis = localMillis(2026, Calendar.DECEMBER, 21, 20, 0),
            timeLabel = "20:00",
            durationMinutes = 60,
            status = "SCHEDULED"
        )

        val conflicts = DeviceCalendarBridge.findTimeConflicts(
            startMillis = preachingStart,
            durationMinutes = 90,
            deviceEvents = listOf(allDayEvent),
            localEntries = listOf(otherPreaching),
            timeZone = tz
        )

        assertEquals(2, conflicts.size)
        assertTrue(conflicts.any { it.source == ScheduleConflictSource.DEVICE_CALENDAR && it.isAllDay })
        assertTrue(conflicts.any { it.source == ScheduleConflictSource.EMET_SCHEDULE && it.scheduleEntryId == 88L })
    }

    @Test
    fun datePickerUtcConversionPreservesLocalCalendarDate() {
        val utcPicked = utcMidnight(2026, Calendar.DECEMBER, 25)
        val combined = DeviceCalendarBridge.utcDatePickerMillisToLocalMillis(utcPicked, "19:30", tz)
        assertEquals("25/12/2026", DeviceCalendarBridge.formatDatePtBr(combined, tz))
        val roundTripUtc = DeviceCalendarBridge.localMillisToUtcDatePickerMillis(combined, tz)
        assertEquals(utcPicked, roundTripUtc)
    }

    @Test
    fun proximityBadgeFormatsTodayTomorrowAndFutureDays() {
        val now = localMillis(2026, Calendar.DECEMBER, 14, 10, 0)
        assertEquals(
            "Hoje",
            DeviceCalendarBridge.formatProximityBadge(localMillis(2026, Calendar.DECEMBER, 14, 19, 30), now, tz)
        )
        assertEquals(
            "Amanhã",
            DeviceCalendarBridge.formatProximityBadge(localMillis(2026, Calendar.DECEMBER, 15, 9, 0), now, tz)
        )
        assertEquals(
            "Em 4 dias",
            DeviceCalendarBridge.formatProximityBadge(localMillis(2026, Calendar.DECEMBER, 18, 20, 0), now, tz)
        )
        assertEquals(
            "Ontem",
            DeviceCalendarBridge.formatProximityBadge(localMillis(2026, Calendar.DECEMBER, 13, 19, 0), now, tz)
        )
    }

    @Test
    fun seriesProgressCountsDeliveryLogsAndCompletedScheduleEntries() {
        val outline1 = OutlineWithTopics(
            outline = SermonOutline(id = 1L, title = "Parte 1", seriesId = 10L, seriesOrder = 1),
            topics = emptyList(),
            deliveryLogs = listOf(SermonDeliveryLog(id = 1L, outlineId = 1L, churchOrEvent = "Sede"))
        )
        val outline2 = OutlineWithTopics(
            outline = SermonOutline(id = 2L, title = "Parte 2", seriesId = 10L, seriesOrder = 2),
            topics = emptyList()
        )
        val outline3 = OutlineWithTopics(
            outline = SermonOutline(id = 3L, title = "Parte 3", seriesId = 10L, seriesOrder = 3),
            topics = emptyList()
        )
        val futureStart = System.currentTimeMillis() + 3 * 86_400_000L
        val entries = listOf(
            PreachingScheduleEntry(
                id = 1L,
                outlineId = 2L,
                seriesId = 10L,
                churchOrEvent = "Igreja A",
                scheduledDateMillis = System.currentTimeMillis() - 86_400_000L,
                status = "COMPLETED"
            ),
            PreachingScheduleEntry(
                id = 2L,
                outlineId = 3L,
                seriesId = 10L,
                churchOrEvent = "Igreja B",
                scheduledDateMillis = futureStart,
                status = "SCHEDULED"
            )
        )

        val summary = DeviceCalendarBridge.computeSeriesProgress(
            seriesId = 10L,
            outlines = listOf(outline1, outline2, outline3),
            scheduleEntries = entries
        )

        assertEquals(3, summary.totalParts)
        assertEquals(2, summary.preachedParts)
        assertEquals(2L, summary.nextScheduledEntry?.id)
    }

    @Test
    fun buildsDeviceCalendarTitleUsingGeneralCommitmentCategories() {
        val ts = localMillis(2026, Calendar.DECEMBER, 22, 19, 30)
        val cellEntry = PreachingScheduleEntry(
            plannedTitle = "Célula Jardim América",
            churchOrEvent = "Casa do Marcos",
            serviceType = "Célula",
            scheduledDateMillis = ts
        )
        val visitEntry = PreachingScheduleEntry(
            plannedTitle = "Igreja Batista Esperança",
            churchOrEvent = "Igreja Batista Esperança",
            serviceType = "Visita a Igreja",
            scheduledDateMillis = ts
        )
        val preachingEntry = PreachingScheduleEntry(
            plannedTitle = "Romanos 8",
            churchOrEvent = "Igreja Sede",
            serviceType = "Pregação",
            scheduledDateMillis = ts
        )

        assertEquals("Célula Jardim América", DeviceCalendarBridge.buildDeviceCalendarEventTitle(cellEntry))
        assertEquals("Visita a Igreja: Igreja Batista Esperança", DeviceCalendarBridge.buildDeviceCalendarEventTitle(visitEntry))
        assertEquals("Pregação: A Graça que Salva", DeviceCalendarBridge.buildDeviceCalendarEventTitle(preachingEntry, outlineTitle = "A Graça que Salva"))
    }
}
