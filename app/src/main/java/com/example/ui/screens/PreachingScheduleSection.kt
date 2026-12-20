package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Church
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.SermonSeries
import com.example.domain.DeviceCalendarBridge
import com.example.domain.DeviceCalendarEvent
import com.example.domain.DeviceCalendarUiState
import com.example.domain.ScheduleConflict
import com.example.domain.ScheduleConflictSource
import com.example.ui.components.FullScreenModalSurface
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily

private enum class AgendaCategoryPreset(
    val label: String,
    val shortFilterLabel: String,
    val icon: ImageVector,
    val titlePlaceholder: String,
    val placePlaceholder: String,
    val outlineFocused: Boolean
) {
    PREACHING(
        label = "Pregação",
        shortFilterLabel = "Pregação",
        icon = Icons.Rounded.RecordVoiceOver,
        titlePlaceholder = "Ex: A Graça que Transforma",
        placePlaceholder = "Ex: Igreja Batista Central",
        outlineFocused = true
    ),
    SERVICE(
        label = "Culto",
        shortFilterLabel = "Culto",
        icon = Icons.Rounded.Church,
        titlePlaceholder = "Ex: Culto da Família / Culto de Oração",
        placePlaceholder = "Ex: Igreja Sede",
        outlineFocused = false
    ),
    CELL(
        label = "Célula",
        shortFilterLabel = "Célula",
        icon = Icons.Rounded.Groups,
        titlePlaceholder = "Ex: Célula Jardim América",
        placePlaceholder = "Ex: Casa do Irmão Marcos",
        outlineFocused = false
    ),
    CHURCH_VISIT(
        label = "Visita a Igreja",
        shortFilterLabel = "Visitas",
        icon = Icons.Rounded.DirectionsCar,
        titlePlaceholder = "Ex: Visita à Igreja Esperança",
        placePlaceholder = "Ex: Igreja Evangélica Esperança",
        outlineFocused = false
    ),
    EVENT(
        label = "Evento",
        shortFilterLabel = "Eventos",
        icon = Icons.Rounded.Celebration,
        titlePlaceholder = "Ex: Conferência de Jovens / Retiro",
        placePlaceholder = "Ex: Auditório Central / Chácara",
        outlineFocused = false
    ),
    BIBLE_STUDY(
        label = "Estudo Bíblico",
        shortFilterLabel = "Estudo",
        icon = Icons.Rounded.AutoStories,
        titlePlaceholder = "Ex: EBD · Estudo de Romanos",
        placePlaceholder = "Ex: Sala de Ensino / Templo",
        outlineFocused = true
    ),
    MEETING(
        label = "Reunião",
        shortFilterLabel = "Reunião",
        icon = Icons.Rounded.Event,
        titlePlaceholder = "Ex: Reunião de Liderança / Ministério",
        placePlaceholder = "Ex: Secretaria da Igreja",
        outlineFocused = false
    ),
    OTHER(
        label = "Outro",
        shortFilterLabel = "Outros",
        icon = Icons.Rounded.CalendarMonth,
        titlePlaceholder = "Ex: Visita Pastoral / Vigília / Casamento",
        placePlaceholder = "Ex: Local do compromisso",
        outlineFocused = false
    )
}

private fun resolvePresetFromServiceType(serviceType: String): AgendaCategoryPreset {
    val norm = serviceType.trim().lowercase()
    return when {
        norm.contains("prega") || norm.contains("serm") || norm.contains("ministra") -> AgendaCategoryPreset.PREACHING
        norm.contains("célula") || norm.contains("celula") || norm.contains("pequeno grupo") -> AgendaCategoryPreset.CELL
        norm.contains("visita") -> AgendaCategoryPreset.CHURCH_VISIT
        norm.contains("evento") || norm.contains("confer") || norm.contains("congresso") || norm.contains("retiro") || norm.contains("joven") -> AgendaCategoryPreset.EVENT
        norm.contains("estudo") || norm.contains("ensino") || norm.contains("ebd") || norm.contains("discipul") -> AgendaCategoryPreset.BIBLE_STUDY
        norm.contains("reuni") || norm.contains("lider") || norm.contains("conselho") -> AgendaCategoryPreset.MEETING
        norm.contains("culto") -> AgendaCategoryPreset.SERVICE
        else -> AgendaCategoryPreset.OTHER
    }
}

private val DurationPresets = listOf(30, 45, 60, 90, 120, 180)

@Composable
fun PreachingSchedulePane(
    scheduleEntries: List<PreachingScheduleEntry>,
    outlines: List<OutlineWithTopics>,
    seriesList: List<SermonSeries>,
    deviceCalendarState: DeviceCalendarUiState,
    onRefreshDeviceCalendar: () -> Unit,
    onSelectDeviceCalendarAccount: (Long) -> Unit,
    onToggleShowExternalEvents: (Boolean) -> Unit,
    onCreateSchedule: () -> Unit,
    onEditSchedule: (PreachingScheduleEntry) -> Unit,
    onDeleteSchedule: (PreachingScheduleEntry) -> Unit,
    onCompleteSchedule: (PreachingScheduleEntry, String) -> Unit,
    onReopenSchedule: (PreachingScheduleEntry) -> Unit,
    onOpenPulpit: (OutlineWithTopics) -> Unit,
    onCreateOutlineForSchedule: (PreachingScheduleEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val outlinesById = remember(outlines) { outlines.associateBy { it.outline.id } }
    val seriesById = remember(seriesList) { seriesList.associateBy { it.id } }
    var pendingComplete by remember { mutableStateOf<PreachingScheduleEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<PreachingScheduleEntry?>(null) }
    var showAccountMenu by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<AgendaCategoryPreset?>(null) }
    var onlyNext7Days by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshDeviceCalendar()
    }

    LaunchedEffect(Unit) {
        if (deviceCalendarState.hasReadPermission && deviceCalendarState.lastSyncedAt == 0L) {
            onRefreshDeviceCalendar()
        }
    }

    val upcomingEntries = remember(scheduleEntries, selectedCategoryFilter, onlyNext7Days) {
        val now = System.currentTimeMillis()
        val horizon7Days = now + 7 * 86_400_000L
        scheduleEntries
            .filter { entry ->
                val matchesCategory = selectedCategoryFilter == null || resolvePresetFromServiceType(entry.serviceType) == selectedCategoryFilter
                val matchesTime = !onlyNext7Days || (entry.scheduledDateMillis in now..horizon7Days)
                entry.status == "SCHEDULED" && matchesCategory && matchesTime
            }
            .sortedBy { it.scheduledDateMillis }
    }
    val completedEntries = remember(scheduleEntries, selectedCategoryFilter) {
        scheduleEntries
            .filter { entry ->
                entry.status == "COMPLETED" &&
                    (selectedCategoryFilter == null || resolvePresetFromServiceType(entry.serviceType) == selectedCategoryFilter)
            }
            .sortedByDescending { it.completedAt.takeIf { ts -> ts > 0L } ?: it.scheduledDateMillis }
    }
    val linkedEventIds = remember(scheduleEntries) {
        scheduleEntries.mapNotNull { it.deviceCalendarEventId }.toSet()
    }
    val upcomingExternalEvents = remember(deviceCalendarState.events, linkedEventIds) {
        val now = System.currentTimeMillis()
        val horizon = now + 21 * 86_400_000L
        deviceCalendarState.events
            .filter { ev ->
                ev.eventId !in linkedEventIds &&
                    ev.endMillis >= now &&
                    ev.startMillis <= horizon
            }
            .sortedBy { it.startMillis }
            .take(12)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Device Calendar Bidirectional Integration Banner
            item(key = "calendar_integration_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (deviceCalendarState.isConnected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (deviceCalendarState.isConnected) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_integration_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (deviceCalendarState.isConnected) {
                                        Icons.Rounded.EventAvailable
                                    } else {
                                        Icons.Rounded.Sync
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (deviceCalendarState.isConnected) {
                                            "Agenda do celular conectada"
                                        } else {
                                            "Conectar agenda do celular"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val selectedCal = deviceCalendarState.writableCalendars
                                        .firstOrNull { it.id == deviceCalendarState.effectiveCalendarId }
                                    Text(
                                        text = if (deviceCalendarState.isConnected) {
                                            buildString {
                                                append("${deviceCalendarState.events.size} compromisso(s) lido(s)")
                                                if (selectedCal != null) append(" · ${selectedCal.displayName}")
                                            }
                                        } else {
                                            "Salve cultos, eventos, células, visitas e pregações na agenda do celular e evite conflitos de horário."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (deviceCalendarState.isConnected) {
                                IconButton(
                                    onClick = onRefreshDeviceCalendar,
                                    modifier = Modifier.testTag("calendar_refresh_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Atualizar compromissos do celular"
                                    )
                                }
                            }
                        }

                        if (!deviceCalendarState.hasReadPermission || !deviceCalendarState.hasWritePermission) {
                            FilledTonalButton(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("connect_device_calendar_button")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Conectar agenda do celular")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = deviceCalendarState.showExternalEventsInAgenda,
                                    onClick = {
                                        onToggleShowExternalEvents(!deviceCalendarState.showExternalEventsInAgenda)
                                    },
                                    label = {
                                        Text(
                                            text = "Ver compromissos do celular",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_external_events_chip")
                                )
                                if (deviceCalendarState.writableCalendars.size > 1) {
                                    Box {
                                        OutlinedButton(
                                            onClick = { showAccountMenu = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 36.dp)
                                        ) {
                                            Text("Trocar conta", style = MaterialTheme.typography.labelSmall)
                                        }
                                        DropdownMenu(
                                            expanded = showAccountMenu,
                                            onDismissRequest = { showAccountMenu = false }
                                        ) {
                                            deviceCalendarState.writableCalendars.forEach { cal ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = if (cal.accountName.isNotBlank() && cal.accountName != cal.displayName) {
                                                                "${cal.displayName} (${cal.accountName})"
                                                            } else {
                                                                cal.displayName
                                                            }
                                                        )
                                                    },
                                                    onClick = {
                                                        showAccountMenu = false
                                                        onSelectDeviceCalendarAccount(cal.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Filter Strip
            if (scheduleEntries.isNotEmpty()) {
                item(key = "agenda_category_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "filter_all") {
                            FilterChip(
                                selected = selectedCategoryFilter == null && !onlyNext7Days,
                                onClick = {
                                    selectedCategoryFilter = null
                                    onlyNext7Days = false
                                },
                                label = { Text("Todos", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("agenda_filter_all")
                            )
                        }
                        item(key = "filter_next_7_days") {
                            FilterChip(
                                selected = onlyNext7Days,
                                onClick = { onlyNext7Days = !onlyNext7Days },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text("Próximos 7 dias", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("agenda_filter_next_7_days")
                            )
                        }
                        items(AgendaCategoryPreset.entries, key = { it.name }) { preset ->
                            FilterChip(
                                selected = selectedCategoryFilter == preset,
                                onClick = {
                                    selectedCategoryFilter = if (selectedCategoryFilter == preset) null else preset
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = preset.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text(preset.shortFilterLabel, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("agenda_filter_${preset.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Upcoming Commitments
            item(key = "section_upcoming_header") {
                Text(
                    text = "PRÓXIMOS COMPROMISSOS (${upcomingEntries.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (upcomingEntries.isEmpty()) {
                item(key = "empty_schedule_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (selectedCategoryFilter != null) {
                                    "Nenhum compromisso em \"${selectedCategoryFilter!!.label}\""
                                } else {
                                    "Nenhum compromisso agendado"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Agende cultos, eventos, células, visitas a outras igrejas, reuniões ou pregações e evite choques com sua agenda do celular.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = onCreateSchedule,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_create_schedule_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Novo compromisso")
                            }
                        }
                    }
                }
            } else {
                items(upcomingEntries, key = { it.id }) { entry ->
                    val linkedOutline = entry.outlineId?.let { outlinesById[it] }
                    val linkedSeries = entry.seriesId?.let { seriesById[it] }
                        ?: linkedOutline?.outline?.seriesId?.let { seriesById[it] }
                    val conflicts = remember(entry, deviceCalendarState.events, scheduleEntries) {
                        DeviceCalendarBridge.findTimeConflicts(
                            startMillis = entry.scheduledDateMillis,
                            durationMinutes = entry.durationMinutes,
                            deviceEvents = deviceCalendarState.events,
                            localEntries = scheduleEntries,
                            excludeScheduleId = entry.id,
                            excludeDeviceEventId = entry.deviceCalendarEventId
                        )
                    }
                    PreachingScheduleCard(
                        entry = entry,
                        linkedOutline = linkedOutline,
                        linkedSeries = linkedSeries,
                        conflicts = conflicts,
                        onOpenPulpit = { linkedOutline?.let(onOpenPulpit) },
                        onCreateOutline = { onCreateOutlineForSchedule(entry) },
                        onComplete = { pendingComplete = entry },
                        onReopen = { onReopenSchedule(entry) },
                        onEdit = { onEditSchedule(entry) },
                        onDelete = { pendingDelete = entry }
                    )
                }
            }

            // External Device Calendar Events preview (next 21 days)
            if (deviceCalendarState.isConnected &&
                deviceCalendarState.showExternalEventsInAgenda &&
                upcomingExternalEvents.isNotEmpty()
            ) {
                item(key = "section_external_events_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "COMPROMISSOS DO CELULAR (PRÓXIMOS 21 DIAS)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                items(
                    items = upcomingExternalEvents,
                    key = { "ext_${it.eventId}_${it.startMillis}" }
                ) { ext ->
                    ExternalCalendarEventRow(event = ext)
                }
            }

            // Completed Commitments
            if (completedEntries.isNotEmpty()) {
                item(key = "section_completed_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "CONCLUÍDOS (${completedEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(completedEntries, key = { "done_${it.id}" }) { entry ->
                    val linkedOutline = entry.outlineId?.let { outlinesById[it] }
                    val linkedSeries = entry.seriesId?.let { seriesById[it] }
                    PreachingScheduleCard(
                        entry = entry,
                        linkedOutline = linkedOutline,
                        linkedSeries = linkedSeries,
                        conflicts = emptyList(),
                        onOpenPulpit = { linkedOutline?.let(onOpenPulpit) },
                        onCreateOutline = { onCreateOutlineForSchedule(entry) },
                        onComplete = {},
                        onReopen = { onReopenSchedule(entry) },
                        onEdit = { onEditSchedule(entry) },
                        onDelete = { pendingDelete = entry }
                    )
                }
            }
        }
    }

    pendingComplete?.let { entry ->
        CompletePreachingDialog(
            entry = entry,
            hasLinkedOutline = entry.outlineId != null && entry.outlineId > 0L,
            onDismiss = { pendingComplete = null },
            onConfirm = { reflection ->
                onCompleteSchedule(entry, reflection)
                pendingComplete = null
            }
        )
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Remover compromisso?") },
            text = {
                val label = entry.plannedTitle.ifBlank { entry.churchOrEvent }
                Text(
                    buildString {
                        append("O compromisso \"$label\" (${DeviceCalendarBridge.formatDatePtBr(entry.scheduledDateMillis)}) será removido.")
                        if (entry.deviceCalendarEventId != null) {
                            append(" O evento sincronizado na agenda do celular também será excluído.")
                        }
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSchedule(entry)
                        pendingDelete = null
                    }
                ) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreachingScheduleCard(
    entry: PreachingScheduleEntry,
    linkedOutline: OutlineWithTopics?,
    linkedSeries: SermonSeries?,
    conflicts: List<ScheduleConflict>,
    onOpenPulpit: () -> Unit,
    onCreateOutline: () -> Unit,
    onComplete: () -> Unit,
    onReopen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isCompleted = entry.status == "COMPLETED"
    val categoryPreset = remember(entry.serviceType) { resolvePresetFromServiceType(entry.serviceType) }
    val proximity = remember(entry.scheduledDateMillis) {
        DeviceCalendarBridge.formatProximityBadge(entry.scheduledDateMillis)
    }
    val dateHeader = remember(entry.scheduledDateMillis) {
        DeviceCalendarBridge.formatShortDayHeaderPtBr(entry.scheduledDateMillis)
    }
    val displayTitle = linkedOutline?.outline?.title
        ?: entry.plannedTitle.ifBlank { entry.churchOrEvent.ifBlank { entry.serviceType } }
    val locationLine = listOf(entry.churchOrEvent, entry.cityOrContext)
        .filter { it.isNotBlank() && !it.equals(displayTitle, ignoreCase = true) }
        .joinToString(" · ")

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (conflicts.isNotEmpty() && !isCompleted) 1.25.dp else 0.75.dp,
            color = if (conflicts.isNotEmpty() && !isCompleted) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCompleted) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (isCompleted) "CONCLUÍDO" else proximity.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "$dateHeader · ${entry.timeLabel} (${entry.durationMinutes}m)",
                        fontFamily = ScholarMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar compromisso", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Excluir compromisso",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (locationLine.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = locationLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Category Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = categoryPreset.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = entry.serviceType.ifBlank { categoryPreset.label },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (linkedSeries != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = "Série: ${linkedSeries.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (entry.deviceCalendarEventId != null && entry.deviceCalendarEventId > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Agenda do celular",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (conflicts.isNotEmpty() && !isCompleted) {
                ScheduleConflictWarningBox(conflicts = conflicts)
            }

            if (entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (linkedOutline != null) {
                    FilledTonalButton(
                        onClick = onOpenPulpit,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("schedule_pulpit_btn_${entry.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Modo Púlpito", style = MaterialTheme.typography.labelMedium)
                    }
                } else if (!isCompleted && categoryPreset.outlineFocused) {
                    FilledTonalButton(
                        onClick = onCreateOutline,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("schedule_create_outline_btn_${entry.id}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Criar Esboço", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (!isCompleted) {
                    OutlinedButton(
                        onClick = onComplete,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("schedule_complete_btn_${entry.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Concluir", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    OutlinedButton(
                        onClick = onReopen,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reabrir", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (!isCompleted && linkedOutline == null && !categoryPreset.outlineFocused) {
                    TextButton(
                        onClick = onCreateOutline,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("schedule_create_outline_btn_${entry.id}")
                    ) {
                        Text("+ Esboço", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalCalendarEventRow(event: DeviceCalendarEvent) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(DeviceCalendarBridge.formatShortDayHeaderPtBr(event.startMillis))
                        append(" · ")
                        append(DeviceCalendarBridge.formatTimeRange(event.startMillis, event.endMillis, event.isAllDay))
                        if (event.calendarName.isNotBlank()) append(" · ${event.calendarName}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ScheduleConflictWarningBox(
    conflicts: List<ScheduleConflict>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("schedule_conflict_warning_box")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Alerta de conflito de horário",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = if (conflicts.size == 1) {
                        "Conflito de horário detectado"
                    } else {
                        "${conflicts.size} conflitos de horário detectados"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            conflicts.forEach { conflict ->
                val sourceTag = if (conflict.source == ScheduleConflictSource.DEVICE_CALENDAR) {
                    "Agenda do celular"
                } else {
                    "Agenda no Emet"
                }
                Text(
                    text = "• ${conflict.title} (${conflict.timeRangeLabel}) — $sourceTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreachingScheduleEditorDialog(
    initialEntry: PreachingScheduleEntry?,
    preselectedOutline: OutlineWithTopics? = null,
    outlines: List<OutlineWithTopics>,
    seriesList: List<SermonSeries>,
    existingScheduleEntries: List<PreachingScheduleEntry>,
    deviceCalendarState: DeviceCalendarUiState,
    onRefreshDeviceCalendar: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (entry: PreachingScheduleEntry, syncToDeviceCalendar: Boolean, calendarId: Long?) -> Unit
) {
    val defaultStart = remember(initialEntry) {
        initialEntry?.scheduledDateMillis ?: DeviceCalendarBridge.combineDateAndTimeMillis(
            dateMillis = System.currentTimeMillis() + 86_400_000L,
            timeLabel = "19:00"
        )
    }
    val initialPreset = remember(initialEntry, preselectedOutline) {
        when {
            initialEntry != null -> resolvePresetFromServiceType(initialEntry.serviceType)
            preselectedOutline != null -> AgendaCategoryPreset.PREACHING
            else -> AgendaCategoryPreset.SERVICE
        }
    }
    val initialCustomType = remember(initialEntry, initialPreset) {
        if (initialEntry != null && initialPreset == AgendaCategoryPreset.OTHER &&
            !initialEntry.serviceType.equals("Outro", ignoreCase = true)
        ) {
            initialEntry.serviceType
        } else {
            ""
        }
    }

    var selectedDateMillis by remember(initialEntry) { mutableLongStateOf(defaultStart) }
    var timeLabel by remember(initialEntry) { mutableStateOf(initialEntry?.timeLabel ?: "19:00") }
    var durationMinutes by remember(initialEntry) { mutableIntStateOf(initialEntry?.durationMinutes ?: 90) }
    var selectedPreset by remember(initialEntry, preselectedOutline) { mutableStateOf(initialPreset) }
    var customTypeText by remember(initialEntry) { mutableStateOf(initialCustomType) }
    var churchOrEvent by remember(initialEntry) { mutableStateOf(initialEntry?.churchOrEvent.orEmpty()) }
    var cityOrContext by remember(initialEntry) { mutableStateOf(initialEntry?.cityOrContext.orEmpty()) }
    var selectedOutlineId by remember(initialEntry, preselectedOutline) {
        mutableStateOf(initialEntry?.outlineId ?: preselectedOutline?.outline?.id)
    }
    var selectedSeriesId by remember(initialEntry, preselectedOutline) {
        mutableStateOf(initialEntry?.seriesId ?: preselectedOutline?.outline?.seriesId)
    }
    var plannedTitle by remember(initialEntry, preselectedOutline) {
        mutableStateOf(
            initialEntry?.plannedTitle?.ifBlank { preselectedOutline?.outline?.title.orEmpty() }
                ?: preselectedOutline?.outline?.title.orEmpty()
        )
    }
    var baseReference by remember(initialEntry, preselectedOutline) {
        mutableStateOf(
            initialEntry?.baseReference?.ifBlank { preselectedOutline?.outline?.baseReference.orEmpty() }
                ?: preselectedOutline?.outline?.baseReference.orEmpty()
        )
    }
    var notes by remember(initialEntry) { mutableStateOf(initialEntry?.notes.orEmpty()) }
    var showMinistryLinks by remember(initialEntry, preselectedOutline) {
        mutableStateOf(
            initialPreset.outlineFocused ||
                preselectedOutline != null ||
                initialEntry?.outlineId != null ||
                initialEntry?.seriesId != null ||
                !initialEntry?.baseReference.isNullOrBlank()
        )
    }
    var syncToDeviceCalendar by remember(initialEntry, deviceCalendarState.canWriteToCalendar) {
        mutableStateOf(
            if (initialEntry != null) {
                initialEntry.deviceCalendarEventId != null
            } else {
                deviceCalendarState.canWriteToCalendar
            }
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showOutlinePicker by remember { mutableStateOf(false) }
    var showSeriesPicker by remember { mutableStateOf(false) }

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        onRefreshDeviceCalendar()
        if (granted[Manifest.permission.WRITE_CALENDAR] == true) {
            syncToDeviceCalendar = true
        }
    }

    val combinedStartMillis = remember(selectedDateMillis, timeLabel) {
        DeviceCalendarBridge.combineDateAndTimeMillis(selectedDateMillis, timeLabel)
    }

    val liveConflicts = remember(
        combinedStartMillis,
        durationMinutes,
        deviceCalendarState.events,
        existingScheduleEntries,
        initialEntry
    ) {
        DeviceCalendarBridge.findTimeConflicts(
            startMillis = combinedStartMillis,
            durationMinutes = durationMinutes,
            deviceEvents = deviceCalendarState.events,
            localEntries = existingScheduleEntries,
            excludeScheduleId = initialEntry?.id,
            excludeDeviceEventId = initialEntry?.deviceCalendarEventId
        )
    }

    val sameDayEvents = remember(
        combinedStartMillis,
        deviceCalendarState.events,
        initialEntry
    ) {
        DeviceCalendarBridge.eventsOnSameDay(
            targetDateMillis = combinedStartMillis,
            deviceEvents = deviceCalendarState.events,
            excludeDeviceEventId = initialEntry?.deviceCalendarEventId
        )
    }

    val resolvedServiceType = if (selectedPreset == AgendaCategoryPreset.OTHER) {
        customTypeText.trim().ifBlank { "Compromisso" }
    } else {
        selectedPreset.label
    }
    val canSave = plannedTitle.trim().isNotEmpty() || churchOrEvent.trim().isNotEmpty()

    fun commitSave() {
        val cleanTitle = plannedTitle.trim()
        val cleanPlace = churchOrEvent.trim()
        val entry = PreachingScheduleEntry(
            id = initialEntry?.id ?: 0L,
            outlineId = selectedOutlineId,
            seriesId = selectedSeriesId,
            plannedTitle = cleanTitle,
            baseReference = baseReference.trim(),
            churchOrEvent = cleanPlace.ifBlank { cleanTitle },
            cityOrContext = cityOrContext.trim(),
            serviceType = resolvedServiceType,
            scheduledDateMillis = combinedStartMillis,
            timeLabel = timeLabel,
            durationMinutes = durationMinutes,
            notes = notes.trim(),
            status = initialEntry?.status ?: "SCHEDULED",
            completedAt = initialEntry?.completedAt ?: 0L,
            deviceCalendarId = initialEntry?.deviceCalendarId,
            deviceCalendarEventId = initialEntry?.deviceCalendarEventId,
            createdAt = initialEntry?.createdAt ?: System.currentTimeMillis()
        )
        onSave(entry, syncToDeviceCalendar, deviceCalendarState.effectiveCalendarId)
        onDismiss()
    }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_schedule_editor_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar editor de compromisso")
                        }
                        Column {
                            Text(
                                text = if (initialEntry == null) "Novo Compromisso" else "Editar Compromisso",
                                fontFamily = EditorialSerifFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cultos, eventos, células, visitas, reuniões ou pregações",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = ::commitSave,
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("save_schedule_button")
                    ) {
                        Text(if (liveConflicts.isNotEmpty()) "Salvar" else "Salvar")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Commitment Category Selector
                    Text(
                        text = "TIPO DE COMPROMISSO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AgendaCategoryPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = {
                                    selectedPreset = preset
                                    if (preset.outlineFocused) {
                                        showMinistryLinks = true
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = preset.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("schedule_type_${preset.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedPreset == AgendaCategoryPreset.OTHER) {
                        OutlinedTextField(
                            value = customTypeText,
                            onValueChange = { customTypeText = it },
                            label = { Text("Qual é o tipo de compromisso?") },
                            placeholder = { Text("Ex: Visita Pastoral, Vigília, Casamento, Ensaio") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_custom_type_input")
                        )
                    }

                    // 2. Title & Place
                    OutlinedTextField(
                        value = plannedTitle,
                        onValueChange = { plannedTitle = it },
                        label = { Text("Título do compromisso") },
                        placeholder = { Text(selectedPreset.titlePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_title_input")
                    )

                    OutlinedTextField(
                        value = churchOrEvent,
                        onValueChange = { churchOrEvent = it },
                        label = { Text("Igreja / Local") },
                        placeholder = { Text(selectedPreset.placePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_church_input")
                    )

                    OutlinedTextField(
                        value = cityOrContext,
                        onValueChange = { cityOrContext = it },
                        label = { Text("Cidade / Endereço (opcional)") },
                        placeholder = { Text("Ex: Campinas · Bairro Centro") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 3. Date, Time & Duration
                    Text(
                        text = "DATA, HORÁRIO E DURAÇÃO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("schedule_pick_date_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(DeviceCalendarBridge.formatDatePtBr(combinedStartMillis))
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 48.dp)
                                .testTag("schedule_pick_time_button")
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(timeLabel)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DurationPresets.forEach { mins ->
                            val label = if (mins >= 60 && mins % 60 == 0) "${mins / 60}h" else "${mins}m"
                            FilterChip(
                                selected = durationMinutes == mins,
                                onClick = { durationMinutes = mins },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    // 4. Live Conflict & Same-Day Device Calendar Feedback
                    when {
                        liveConflicts.isNotEmpty() -> {
                            ScheduleConflictWarningBox(conflicts = liveConflicts)
                        }
                        deviceCalendarState.isConnected && sameDayEvents.isNotEmpty() -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "✓ Horário livre · Outros compromissos neste dia:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    sameDayEvents.take(4).forEach { ev ->
                                        Text(
                                            text = "• ${ev.title} (${DeviceCalendarBridge.formatTimeRange(ev.startMillis, ev.endMillis, ev.isAllDay)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        deviceCalendarState.isConnected -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EventAvailable,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Horário livre na sua agenda do celular",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // 5. Optional Sermon / Study Linking Section
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { showMinistryLinks = !showMinistryLinks },
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Vincular Esboço, Série ou Texto Bíblico (opcional)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Útil quando você for pregar, dirigir célula ou ministrar estudo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showMinistryLinks) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showMinistryLinks) "Recolher vínculos" else "Expandir vínculos"
                                    )
                                }
                            }

                            if (showMinistryLinks) {
                                val selectedOutlineObj = outlines.firstOrNull { it.outline.id == selectedOutlineId }
                                Box {
                                    OutlinedButton(
                                        onClick = { showOutlinePicker = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = selectedOutlineObj?.let { "Esboço: ${it.outline.title}" }
                                                ?: "Vincular esboço (opcional)",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showOutlinePicker,
                                        onDismissRequest = { showOutlinePicker = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Nenhum esboço vinculado") },
                                            onClick = {
                                                selectedOutlineId = null
                                                showOutlinePicker = false
                                            }
                                        )
                                        outlines.forEach { candidate ->
                                            DropdownMenuItem(
                                                text = { Text(candidate.outline.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                onClick = {
                                                    selectedOutlineId = candidate.outline.id
                                                    if (plannedTitle.isBlank()) plannedTitle = candidate.outline.title
                                                    if (baseReference.isBlank()) baseReference = candidate.outline.baseReference
                                                    if (candidate.outline.seriesId != null) selectedSeriesId = candidate.outline.seriesId
                                                    showOutlinePicker = false
                                                }
                                            )
                                        }
                                    }
                                }

                                if (seriesList.isNotEmpty()) {
                                    val selectedSeriesObj = seriesList.firstOrNull { it.id == selectedSeriesId }
                                    Box {
                                        OutlinedButton(
                                            onClick = { showSeriesPicker = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = selectedSeriesObj?.let { "Série: ${it.title}" }
                                                    ?: "Vincular série (opcional)",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showSeriesPicker,
                                            onDismissRequest = { showSeriesPicker = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Nenhuma série") },
                                                onClick = {
                                                    selectedSeriesId = null
                                                    showSeriesPicker = false
                                                }
                                            )
                                            seriesList.forEach { s ->
                                                DropdownMenuItem(
                                                    text = { Text(s.title) },
                                                    onClick = {
                                                        selectedSeriesId = s.id
                                                        showSeriesPicker = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = baseReference,
                                    onValueChange = { baseReference = it },
                                    label = { Text("Texto bíblico de referência (opcional)") },
                                    placeholder = { Text("Ex: Efésios 2:1–10") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 6. Notes
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Observações (contato, pauta, tema, lembretes)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 7. Bidirectional Device Calendar Sync Switch
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Salvar na agenda do celular",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (deviceCalendarState.canWriteToCalendar) {
                                        "Cria/atualiza evento com lembrete de 1h antes"
                                    } else {
                                        "Toque para conceder acesso ao calendário"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = syncToDeviceCalendar,
                                onCheckedChange = { checked ->
                                    if (checked && (!deviceCalendarState.hasReadPermission || !deviceCalendarState.hasWritePermission)) {
                                        calendarPermLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CALENDAR,
                                                Manifest.permission.WRITE_CALENDAR
                                            )
                                        )
                                    } else {
                                        syncToDeviceCalendar = checked
                                    }
                                },
                                modifier = Modifier.testTag("schedule_sync_device_calendar_switch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = ::commitSave,
                        enabled = canSave,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Text(
                            text = if (liveConflicts.isNotEmpty()) {
                                "Salvar compromisso mesmo com conflito"
                            } else if (initialEntry == null) {
                                "Agendar compromisso"
                            } else {
                                "Salvar alterações"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DeviceCalendarBridge.localMillisToUtcDatePickerMillis(combinedStartMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateMillis = DeviceCalendarBridge.utcDatePickerMillisToLocalMillis(
                                utcMillis = utcMillis,
                                timeLabel = timeLabel
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val (initHour, initMinute) = remember(timeLabel) {
            DeviceCalendarBridge.parseTimeLabelToHourMinute(timeLabel)
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Escolher horário") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        timeLabel = DeviceCalendarBridge.formatHourMinute(
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CompletePreachingDialog(
    entry: PreachingScheduleEntry,
    hasLinkedOutline: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reflectionNotes: String) -> Unit
) {
    var reflectionNotes by remember(entry) { mutableStateOf(entry.notes) }
    val label = entry.plannedTitle.ifBlank { entry.churchOrEvent }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Concluir compromisso?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasLinkedOutline) {
                        "Ao concluir, esta ministração em \"${entry.churchOrEvent}\" será registrada automaticamente no histórico do esboço."
                    } else {
                        "Marcar \"$label\" como concluído na sua agenda."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reflectionNotes,
                    onValueChange = { reflectionNotes = it },
                    label = { Text("Notas ou observações finais (opcional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reflectionNotes) },
                modifier = Modifier.testTag("confirm_complete_schedule_button")
            ) {
                Text("Concluir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
