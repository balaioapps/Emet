package com.example.ui.viewmodel

import android.app.Application
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.SermonSeries
import com.example.data.repository.EmetRepository
import com.example.domain.DeviceCalendarBridge
import com.example.domain.DeviceCalendarUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SeriesAndScheduleCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val repository: EmetRepository,
    private val allOutlinesProvider: () -> List<OutlineWithTopics>,
    private val allSeriesProvider: () -> List<SermonSeries>,
    private val onShowMessage: (String) -> Unit
) {
    private val _activeOutlinesHubTab = MutableStateFlow(OutlinesHubTab.OUTLINES)
    val activeOutlinesHubTab: StateFlow<OutlinesHubTab> = _activeOutlinesHubTab.asStateFlow()

    private val _deviceCalendarState = MutableStateFlow(DeviceCalendarUiState())
    val deviceCalendarState: StateFlow<DeviceCalendarUiState> = _deviceCalendarState.asStateFlow()

    fun selectOutlinesHubTab(tab: OutlinesHubTab) {
        _activeOutlinesHubTab.value = tab
        if (tab == OutlinesHubTab.SCHEDULE) {
            refreshDeviceCalendarIfPermitted()
        }
    }

    fun refreshDeviceCalendarIfPermitted() {
        val hasRead = DeviceCalendarBridge.hasReadPermission(application)
        val hasWrite = DeviceCalendarBridge.hasWritePermission(application)
        if (!hasRead) {
            _deviceCalendarState.update {
                it.copy(
                    hasReadPermission = false,
                    hasWritePermission = hasWrite,
                    isLoading = false,
                    writableCalendars = emptyList(),
                    events = emptyList(),
                    errorMessage = null
                )
            }
            return
        }
        refreshDeviceCalendar()
    }

    fun refreshDeviceCalendar(daysBefore: Int = 14, daysAfter: Int = 180) {
        val hasRead = DeviceCalendarBridge.hasReadPermission(application)
        val hasWrite = DeviceCalendarBridge.hasWritePermission(application)
        if (!hasRead) {
            _deviceCalendarState.update {
                it.copy(
                    hasReadPermission = false,
                    hasWritePermission = hasWrite,
                    isLoading = false,
                    writableCalendars = emptyList(),
                    events = emptyList()
                )
            }
            return
        }
        scope.launch {
            _deviceCalendarState.update {
                it.copy(
                    hasReadPermission = true,
                    hasWritePermission = hasWrite,
                    isLoading = true,
                    errorMessage = null
                )
            }
            val now = System.currentTimeMillis()
            val startMillis = now - daysBefore * 86_400_000L
            val endMillis = now + daysAfter * 86_400_000L
            val calendars = DeviceCalendarBridge.listWritableCalendars(application)
            val events = DeviceCalendarBridge.queryEventsInRange(application, startMillis, endMillis)
            _deviceCalendarState.update { current ->
                val chosenCalendarId = current.selectedCalendarId
                    ?.takeIf { id -> calendars.any { it.id == id } }
                    ?: calendars.firstOrNull { it.isPrimary }?.id
                    ?: calendars.firstOrNull()?.id
                current.copy(
                    hasReadPermission = true,
                    hasWritePermission = hasWrite,
                    isLoading = false,
                    writableCalendars = calendars,
                    selectedCalendarId = chosenCalendarId,
                    events = events,
                    lastSyncedAt = System.currentTimeMillis(),
                    errorMessage = null
                )
            }
        }
    }

    fun selectDeviceCalendarAccount(calendarId: Long) {
        _deviceCalendarState.update { it.copy(selectedCalendarId = calendarId) }
    }

    fun setShowExternalEventsInAgenda(show: Boolean) {
        _deviceCalendarState.update { it.copy(showExternalEventsInAgenda = show) }
    }

    // Sermon Series CRUD & Ordering
    fun saveSermonSeries(
        id: Long = 0L,
        title: String,
        subtitle: String,
        description: String,
        basePassage: String,
        status: String,
        accentTone: String,
        onSaved: (Long) -> Unit = {}
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            onShowMessage("Informe o título da série de sermões.")
            return
        }
        scope.launch {
            val existing = allSeriesProvider().firstOrNull { it.id == id }
            val entity = SermonSeries(
                id = id,
                title = cleanTitle,
                subtitle = subtitle.trim(),
                description = description.trim(),
                basePassage = basePassage.trim(),
                status = status.ifBlank { "ACTIVE" },
                accentTone = accentTone.ifBlank { "PRIMARY" },
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val savedId = repository.saveSermonSeries(entity)
            onShowMessage(
                if (id > 0L) "Série \"$cleanTitle\" atualizada!" else "Série \"$cleanTitle\" criada!"
            )
            onSaved(savedId)
        }
    }

    fun deleteSermonSeries(seriesId: Long) {
        scope.launch {
            repository.deleteSermonSeries(seriesId)
            onShowMessage("Série removida. Os esboços foram preservados na aba Esboços.")
        }
    }

    fun assignOutlineToSeries(outlineId: Long, seriesId: Long?) {
        scope.launch {
            repository.assignOutlineToSeries(outlineId, seriesId)
            val seriesTitle = seriesId?.let { id -> allSeriesProvider().firstOrNull { it.id == id }?.title }
            onShowMessage(
                if (seriesTitle != null) {
                    "Esboço enviado para a série \"$seriesTitle\"."
                } else {
                    "Esboço movido para a aba Esboços."
                }
            )
        }
    }

    fun sendSeriesOutlineToOutlines(source: OutlineWithTopics) {
        scope.launch {
            repository.copyOutlineToStandalone(source)
            onShowMessage("\"${source.outline.title}\" enviado para a aba Esboços.")
        }
    }

    fun moveOutlineInSeries(seriesId: Long, outlineId: Long, moveUp: Boolean) {
        scope.launch {
            val ordered = allOutlinesProvider()
                .filter { it.outline.seriesId == seriesId }
                .sortedWith(compareBy<OutlineWithTopics>({ it.outline.seriesOrder }, { it.outline.createdAt }))
                .map { it.outline.id }
                .toMutableList()
            val index = ordered.indexOf(outlineId)
            if (index < 0) return@launch
            val targetIndex = if (moveUp) index - 1 else index + 1
            if (targetIndex !in ordered.indices) return@launch
            val swapped = ordered[targetIndex]
            ordered[targetIndex] = ordered[index]
            ordered[index] = swapped
            repository.reorderSeriesOutlines(seriesId, ordered)
        }
    }

    // Agenda / Schedule CRUD + Bidirectional Device Calendar Sync
    fun savePreachingScheduleEntry(
        entry: PreachingScheduleEntry,
        syncToDeviceCalendar: Boolean,
        preferredCalendarId: Long? = null,
        onSaved: (Long) -> Unit = {}
    ) {
        val cleanTitle = entry.plannedTitle.trim()
        val cleanChurch = entry.churchOrEvent.trim()
        if (cleanTitle.isBlank() && cleanChurch.isBlank()) {
            onShowMessage("Informe o título ou o local do compromisso.")
            return
        }
        scope.launch {
            val normalized = entry.copy(
                plannedTitle = cleanTitle,
                baseReference = entry.baseReference.trim(),
                churchOrEvent = cleanChurch.ifBlank { cleanTitle },
                cityOrContext = entry.cityOrContext.trim(),
                serviceType = entry.serviceType.trim().ifBlank { "Compromisso" },
                notes = entry.notes.trim()
            )
            val savedId = repository.savePreachingScheduleEntry(normalized)
            val savedEntry = normalized.copy(id = savedId)

            if (syncToDeviceCalendar) {
                val calId = preferredCalendarId
                    ?: savedEntry.deviceCalendarId
                    ?: _deviceCalendarState.value.effectiveCalendarId
                if (calId != null && DeviceCalendarBridge.hasWritePermission(application)) {
                    val outlineTitle = savedEntry.outlineId?.let { oid ->
                        allOutlinesProvider().firstOrNull { it.outline.id == oid }?.outline?.title
                    }
                    val seriesTitle = savedEntry.seriesId?.let { sid ->
                        allSeriesProvider().firstOrNull { it.id == sid }?.title
                    }
                    val syncResult = DeviceCalendarBridge.upsertPreachingEvent(
                        context = application,
                        calendarId = calId,
                        existingEventId = savedEntry.deviceCalendarEventId,
                        entry = savedEntry,
                        outlineTitle = outlineTitle,
                        seriesTitle = seriesTitle
                    )
                    syncResult.onSuccess { eventId ->
                        repository.updateScheduleDeviceCalendarRef(savedId, calId, eventId)
                        refreshDeviceCalendar()
                        onShowMessage("Compromisso salvo e sincronizado na agenda do celular!")
                    }.onFailure {
                        onShowMessage("Compromisso salvo no Emet (sem sincronização externa).")
                    }
                } else {
                    onShowMessage("Compromisso salvo no Emet. Conecte a agenda do celular para sincronizar.")
                }
            } else {
                val oldEventId = savedEntry.deviceCalendarEventId
                if (oldEventId != null && oldEventId > 0L) {
                    DeviceCalendarBridge.deletePreachingEvent(application, oldEventId)
                    repository.updateScheduleDeviceCalendarRef(savedId, null, null)
                    refreshDeviceCalendar()
                }
                onShowMessage(
                    if (entry.id > 0L) "Compromisso atualizado!" else "Compromisso agendado com sucesso!"
                )
            }
            onSaved(savedId)
        }
    }

    fun deletePreachingScheduleEntry(
        entry: PreachingScheduleEntry,
        deleteFromDeviceCalendar: Boolean = true
    ) {
        scope.launch {
            repository.deletePreachingScheduleEntry(entry.id)
            val eventId = entry.deviceCalendarEventId
            if (deleteFromDeviceCalendar && eventId != null && eventId > 0L) {
                DeviceCalendarBridge.deletePreachingEvent(application, eventId)
                refreshDeviceCalendar()
            }
            onShowMessage("Compromisso removido da agenda.")
        }
    }

    fun completePreachingScheduleEntry(
        entry: PreachingScheduleEntry,
        reflectionNotes: String
    ) {
        scope.launch {
            val dateText = DeviceCalendarBridge.formatDatePtBr(entry.scheduledDateMillis)
            val logged = repository.completeScheduleEntry(
                entryId = entry.id,
                dateText = dateText,
                reflectionNotes = reflectionNotes.trim()
            )
            onShowMessage(
                if (logged) {
                    "Compromisso concluído e registrado no histórico do esboço!"
                } else {
                    "Compromisso marcado como concluído!"
                }
            )
        }
    }

    fun reopenPreachingScheduleEntry(entry: PreachingScheduleEntry) {
        scope.launch {
            repository.reopenScheduleEntry(entry.id, entry.notes)
            onShowMessage("Compromisso reaberto como agendado.")
        }
    }
}
