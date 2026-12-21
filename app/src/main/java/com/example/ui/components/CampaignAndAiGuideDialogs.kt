package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CampaignDaySlot
import com.example.domain.CampaignOutlineHelper
import com.example.domain.CampaignPreset
import com.example.domain.CampaignRecurrence
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.OutlineTopicDraft

data class CampaignBuildResult(
    val title: String,
    val subtitle: String,
    val baseReference: String,
    val introductionRich: String,
    val conclusionRich: String,
    val useAsRoster: Boolean,
    val slots: List<CampaignDaySlot>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignOutlineBuilderDialog(
    initialTitle: String = "",
    initialBaseReference: String = "",
    initialSlots: List<CampaignDaySlot> = emptyList(),
    initialUseAsRoster: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (CampaignBuildResult) -> Unit
) {
    val isEditingExisting = initialSlots.isNotEmpty()
    var selectedPreset by remember {
        mutableStateOf(
            if (isEditingExisting) CampaignPreset.CUSTOM else CampaignPreset.SEVEN_FRIDAYS
        )
    }
    var dayCount by remember {
        mutableIntStateOf(
            if (isEditingExisting) {
                initialSlots.size.coerceIn(
                    CampaignOutlineHelper.MIN_CAMPAIGN_DAYS,
                    CampaignOutlineHelper.MAX_CAMPAIGN_DAYS
                )
            } else {
                CampaignPreset.SEVEN_FRIDAYS.defaultDays
            }
        )
    }
    var customPrefix by remember { mutableStateOf("Dia") }
    var recurrence by remember { mutableStateOf(selectedPreset.recurrence) }
    var startDateText by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("19h30") }
    var useAsRoster by remember { mutableStateOf(initialUseAsRoster) }
    var titleInput by remember {
        mutableStateOf(initialTitle.ifBlank { selectedPreset.suggestedCampaignTitle })
    }
    var baseRefInput by remember {
        mutableStateOf(initialBaseReference.ifBlank { selectedPreset.suggestedBaseReference })
    }
    var slots by remember {
        mutableStateOf(
            if (isEditingExisting) {
                initialSlots
            } else {
                CampaignOutlineHelper.generateDaySlots(
                    preset = CampaignPreset.SEVEN_FRIDAYS,
                    dayCount = CampaignPreset.SEVEN_FRIDAYS.defaultDays,
                    recurrence = CampaignPreset.SEVEN_FRIDAYS.recurrence,
                    timeLabel = "19h30",
                    useSampleThemes = true
                )
            }
        )
    }
    var activeAssignDayIndex by remember { mutableIntStateOf(0) }

    fun rebuildSlots(
        nextPreset: CampaignPreset = selectedPreset,
        nextCount: Int = dayCount,
        nextPrefix: String = customPrefix,
        nextRecurrence: CampaignRecurrence = recurrence,
        nextStartDate: String = startDateText,
        nextTime: String = timeLabel,
        resetThemesFromPreset: Boolean = false
    ) {
        val clamped = nextCount.coerceIn(
            CampaignOutlineHelper.MIN_CAMPAIGN_DAYS,
            CampaignOutlineHelper.MAX_CAMPAIGN_DAYS
        )
        dayCount = clamped
        val preserved = if (resetThemesFromPreset) {
            slots.map { it.copy(themeTitle = "") }
        } else {
            slots
        }
        slots = CampaignOutlineHelper.generateDaySlots(
            preset = nextPreset,
            dayCount = clamped,
            customPrefix = nextPrefix,
            recurrence = nextRecurrence,
            startDateText = nextStartDate,
            timeLabel = nextTime,
            useSampleThemes = resetThemesFromPreset || !isEditingExisting,
            preserveExisting = preserved
        )
    }

    val knownMinisters = remember(slots) {
        slots.map { it.ministerName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }
    val assignedCount = remember(slots) { slots.count { it.ministerName.isNotBlank() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("campaign_builder_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isEditingExisting) "Editar Escala da Campanha" else "Esboço de Campanha / Vários Dias",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Organize 7 sextas, 12 dias de plantio ou qualquer campanha com escala de ministrantes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Modelo de Campanha",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CampaignPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = {
                                val prevDefaultTitle = selectedPreset.suggestedCampaignTitle
                                val prevDefaultRef = selectedPreset.suggestedBaseReference
                                selectedPreset = preset
                                recurrence = preset.recurrence
                                if (titleInput.isBlank() || titleInput == prevDefaultTitle) {
                                    titleInput = preset.suggestedCampaignTitle
                                }
                                if (baseRefInput.isBlank() || baseRefInput == prevDefaultRef) {
                                    baseRefInput = preset.suggestedBaseReference
                                }
                                rebuildSlots(
                                    nextPreset = preset,
                                    nextCount = preset.defaultDays,
                                    nextRecurrence = preset.recurrence,
                                    resetThemesFromPreset = !isEditingExisting
                                )
                            },
                            label = { Text(preset.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("campaign_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Título da Campanha") },
                    placeholder = { Text("Ex: 7 Sextas-feiras de Vitória") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_title_input")
                )

                OutlinedTextField(
                    value = baseRefInput,
                    onValueChange = { baseRefInput = it },
                    label = { Text("Texto-Base da Campanha (opcional)") },
                    placeholder = { Text("Ex: Salmos 126:5-6") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Day count stepper + optional custom prefix
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quantidade de dias / encontros",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "De ${CampaignOutlineHelper.MIN_CAMPAIGN_DAYS} até ${CampaignOutlineHelper.MAX_CAMPAIGN_DAYS} dias",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { rebuildSlots(nextCount = dayCount - 1) },
                                    enabled = dayCount > CampaignOutlineHelper.MIN_CAMPAIGN_DAYS,
                                    modifier = Modifier.testTag("campaign_days_minus_btn")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuir dias")
                                }
                                Text(
                                    text = "$dayCount",
                                    fontFamily = ScholarMonoFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { rebuildSlots(nextCount = dayCount + 1) },
                                    enabled = dayCount < CampaignOutlineHelper.MAX_CAMPAIGN_DAYS,
                                    modifier = Modifier.testTag("campaign_days_plus_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar dias")
                                }
                            }
                        }

                        if (selectedPreset == CampaignPreset.CUSTOM) {
                            OutlinedTextField(
                                value = customPrefix,
                                onValueChange = { next ->
                                    customPrefix = next
                                    rebuildSlots(nextPrefix = next)
                                },
                                label = { Text("Rótulo de cada encontro") },
                                placeholder = { Text("Ex: Dia, Noite, Quarta, Semana, ª Sexta") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("campaign_custom_prefix_input")
                            )
                        }
                    }
                }

                // Toggle: Funcionar como escala de ministrantes
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (useAsRoster) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (useAsRoster) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Usar como Escala de Ministração",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Permite definir quem vai pregar e a data de cada dia.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = useAsRoster,
                            onCheckedChange = { useAsRoster = it },
                            modifier = Modifier.testTag("campaign_use_roster_switch")
                        )
                    }
                }

                // Auto-date calculator
                AnimatedVisibility(visible = useAsRoster) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = startDateText,
                                onValueChange = { next ->
                                    startDateText = next
                                    rebuildSlots(nextStartDate = next)
                                },
                                label = { Text("1º dia (dd/mm/aaaa)") },
                                placeholder = { Text("05/06/2026") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("campaign_start_date_input")
                            )
                            OutlinedTextField(
                                value = timeLabel,
                                onValueChange = { next ->
                                    timeLabel = next
                                    rebuildSlots(nextTime = next)
                                },
                                label = { Text("Horário") },
                                placeholder = { Text("19h30") },
                                singleLine = true,
                                modifier = Modifier.weight(0.75f)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CampaignRecurrence.entries.forEach { rec ->
                                FilterChip(
                                    selected = recurrence == rec,
                                    onClick = {
                                        recurrence = rec
                                        rebuildSlots(nextRecurrence = rec)
                                    },
                                    label = { Text(rec.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (useAsRoster) {
                            "Escala dos Dias ($assignedCount/${slots.size} escalados)"
                        } else {
                            "Dias da Campanha (${slots.size})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (useAsRoster && knownMinisters.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Toque para atribuir rapidamente ao dia selecionado (${slots.getOrNull(activeAssignDayIndex)?.dayLabel ?: ""}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            knownMinisters.forEach { preacher ->
                                FilterChip(
                                    selected = slots.getOrNull(activeAssignDayIndex)?.ministerName.equals(preacher, ignoreCase = true),
                                    onClick = {
                                        if (activeAssignDayIndex in slots.indices) {
                                            slots = slots.toMutableList().apply {
                                                this[activeAssignDayIndex] = this[activeAssignDayIndex].copy(ministerName = preacher)
                                            }
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text(preacher, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                slots.forEachIndexed { idx, slot ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (activeAssignDayIndex == idx) 1.5.dp else 1.dp,
                            color = if (activeAssignDayIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = slot.dayLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (slot.scheduledDateLabel.isNotBlank()) {
                                    Text(
                                        text = slot.scheduledDateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontFamily = ScholarMonoFamily
                                    )
                                }
                            }
                            if (useAsRoster) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = slot.ministerName,
                                        onValueChange = { v ->
                                            activeAssignDayIndex = idx
                                            slots = slots.toMutableList().apply {
                                                this[idx] = this[idx].copy(ministerName = v)
                                            }
                                        },
                                        label = { Text("Quem vai ministrar") },
                                        placeholder = { Text("Ex: Pr. João Silva") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .testTag("campaign_slot_minister_$idx")
                                    )
                                    OutlinedTextField(
                                        value = slot.scheduledDateLabel,
                                        onValueChange = { v ->
                                            activeAssignDayIndex = idx
                                            slots = slots.toMutableList().apply {
                                                this[idx] = this[idx].copy(scheduledDateLabel = v)
                                            }
                                        },
                                        label = { Text("Data") },
                                        placeholder = { Text("Sex 05/06") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = slot.themeTitle,
                                onValueChange = { v ->
                                    activeAssignDayIndex = idx
                                    slots = slots.toMutableList().apply {
                                        this[idx] = this[idx].copy(themeTitle = v)
                                    }
                                },
                                label = { Text("Tema do dia (opcional)") },
                                placeholder = { Text("Tema ou foco da ministração") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("campaign_slot_theme_$idx")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = titleInput.trim().ifBlank { selectedPreset.suggestedCampaignTitle }
                    val subtitleParts = buildList {
                        add("${slots.size} dias")
                        if (useAsRoster && assignedCount > 0) add("Escala com $assignedCount ministração(ões)")
                        else if (useAsRoster) add("Escala de Ministração")
                    }
                    onConfirm(
                        CampaignBuildResult(
                            title = cleanTitle,
                            subtitle = subtitleParts.joinToString(" · "),
                            baseReference = baseRefInput.trim(),
                            introductionRich = selectedPreset.suggestedIntro,
                            conclusionRich = selectedPreset.suggestedConclusion,
                            useAsRoster = useAsRoster,
                            slots = slots
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("campaign_builder_confirm_button")
            ) {
                Text(if (isEditingExisting) "Atualizar Escala (${slots.size})" else "Aplicar Campanha (${slots.size} dias)")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun CampaignRosterOverviewCard(
    topics: List<OutlineTopicDraft>,
    onJumpToDay: (Int) -> Unit,
    onEditFullRoster: () -> Unit,
    onAddNextDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    val assignedCount = remember(topics) { topics.count { it.ministerName.isNotBlank() } }
    val uniqueMinisters = remember(topics) {
        topics.map { it.ministerName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("campaign_roster_overview_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Escala da Campanha (${topics.size} dias)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (assignedCount > 0) {
                                    "$assignedCount/${topics.size} com ministrante · ${uniqueMinisters.size} pregador(es)"
                                } else {
                                    "Toque em um dia para preencher quem vai ministrar"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Recolher escala" else "Expandir escala",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    topics.forEachIndexed { idx, topic ->
                        val dayTag = topic.dayLabel.trim().ifBlank { "Dia ${idx + 1}" }
                        val minister = topic.ministerName.trim().ifBlank { "Ministrante a definir" }
                        Surface(
                            onClick = { onJumpToDay(idx) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("roster_overview_day_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = dayTag,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (topic.scheduledDateLabel.isNotBlank()) {
                                            Text(
                                                text = "· ${topic.scheduledDateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = ScholarMonoFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (topic.title.isNotBlank() && !topic.title.equals(dayTag, ignoreCase = true)) {
                                        Text(
                                            text = topic.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (topic.ministerName.isNotBlank()) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ) {
                                    Text(
                                        text = minister,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (topic.ministerName.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (topic.ministerName.isNotBlank()) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditFullRoster,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("roster_edit_full_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Editar Escala", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onAddNextDay,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("roster_add_next_day_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("+ Adicionar Dia", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiExamplePdfExportDialog(
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.testTag("ai_example_pdf_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "PDF Modelo para IA Externa",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporte o guia completo oficial para enviar a qualquer IA externa (ChatGPT, Gemini, Claude, etc.) com todas as opções do Emet: Série de Esboços para campanhas de vários dias, escala, 66 livros, traduções, formatação rica, notas, destaques e JSON importável.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "O que vai neste PDF completo:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Série de Esboços (Recomendado)",
                                "Campanha Única + Escala",
                                "Tabela dos 66 Livros",
                                "Todas Traduções & Categorias",
                                "Formatação Rica & [palco]",
                                "Bandeja, Notas & Destaques",
                                "JSON Completo Importável"
                            ).forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onSharePdf()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ai_example_pdf_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartilhar PDF com IA / WhatsApp")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSavePdf()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ai_example_pdf_save_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salvar PDF Modelo no Dispositivo")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Fechar")
            }
        }
    )
}
