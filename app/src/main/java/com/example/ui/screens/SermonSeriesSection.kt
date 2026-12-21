package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.SermonSeries
import com.example.domain.DeviceCalendarBridge
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.OutlinesHubTab

@Composable
fun OutlinesHubSegmentBar(
    activeTab: OutlinesHubTab,
    outlinesCount: Int,
    seriesCount: Int,
    upcomingScheduleCount: Int,
    onSelectTab: (OutlinesHubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinesHubTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val badge = when (tab) {
                    OutlinesHubTab.OUTLINES -> outlinesCount
                    OutlinesHubTab.SERIES -> seriesCount
                    OutlinesHubTab.SCHEDULE -> upcomingScheduleCount
                }
                val icon = when (tab) {
                    OutlinesHubTab.OUTLINES -> Icons.Rounded.Description
                    OutlinesHubTab.SERIES -> Icons.Rounded.CollectionsBookmark
                    OutlinesHubTab.SCHEDULE -> Icons.Rounded.CalendarMonth
                }
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("outlines_hub_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (badge > 0) "${tab.label} ($badge)" else tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SermonSeriesListPane(
    seriesList: List<SermonSeries>,
    outlines: List<OutlineWithTopics>,
    scheduleEntries: List<PreachingScheduleEntry>,
    onSelectSeries: (SermonSeries) -> Unit,
    onCreateSeries: () -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    val filteredSeries = remember(seriesList, statusFilter) {
        if (statusFilter == "ALL") seriesList else seriesList.filter { it.status == statusFilter }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "ALL" to "Todas (${seriesList.size})",
                "ACTIVE" to "Em andamento",
                "COMPLETED" to "Concluídas",
                "ARCHIVED" to "Arquivadas"
            )
            items(filters) { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("series_filter_${key.lowercase()}")
                )
            }
        }

        if (filteredSeries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CollectionsBookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    )
                    Text(
                        text = "Nenhuma série de sermões",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Agrupe mensagens expositivas por livro bíblico ou tema, acompanhe o progresso e exporte a apostila completa em PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = onCreateSeries,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("empty_create_series_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Criar primeira série")
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredSeries, key = { it.id }) { series ->
                        val progress = remember(series.id, outlines, scheduleEntries) {
                            DeviceCalendarBridge.computeSeriesProgress(series.id, outlines, scheduleEntries)
                        }
                        val (accentColor, accentContainer) = resolveSeriesAccentColors(series.accentTone)
                        Card(
                            onClick = { onSelectSeries(series) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("series_card_${series.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accentContainer
                                    ) {
                                        Text(
                                            text = seriesStatusLabel(series.status).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (series.basePassage.isNotBlank()) {
                                        Text(
                                            text = series.basePassage,
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Text(
                                    text = series.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (series.subtitle.isNotBlank()) {
                                    Text(
                                        text = series.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${progress.totalParts} ${if (progress.totalParts == 1) "mensagem" else "mensagens"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${progress.preachedParts}/${progress.totalParts} pregada(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress.progressFraction },
                                        color = accentColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }

                                progress.nextScheduledEntry?.let { next ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Próxima: ${DeviceCalendarBridge.formatShortDayHeaderPtBr(next.scheduledDateMillis)} às ${next.timeLabel} · ${next.churchOrEvent}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SermonSeriesDetailOverlay(
    series: SermonSeries,
    allOutlines: List<OutlineWithTopics>,
    scheduleEntries: List<PreachingScheduleEntry>,
    onBack: () -> Unit,
    onEditSeries: (SermonSeries) -> Unit,
    onDeleteSeries: (Long) -> Unit,
    onCreateOutlineInSeries: (SermonSeries) -> Unit,
    onAssignOutlineToSeries: (outlineId: Long, seriesId: Long?) -> Unit,
    onSendOutlineToOutlines: (OutlineWithTopics) -> Unit = {},
    onMoveOutline: (seriesId: Long, outlineId: Long, moveUp: Boolean) -> Unit,
    onEditOutline: (OutlineWithTopics) -> Unit,
    onOpenPulpit: (OutlineWithTopics) -> Unit,
    onScheduleSeriesOutline: (OutlineWithTopics) -> Unit,
    onSaveSeriesPdf: (SermonSeries, List<OutlineWithTopics>) -> Unit,
    onShareSeriesPdf: (SermonSeries, List<OutlineWithTopics>) -> Unit
) {
    BackHandler(onBack = onBack)

    val seriesOutlines = remember(series.id, allOutlines) {
        allOutlines
            .filter { it.outline.seriesId == series.id }
            .sortedWith(compareBy<OutlineWithTopics>({ it.outline.seriesOrder }, { it.outline.createdAt }))
    }
    val availableOutlinesToLink = remember(series.id, allOutlines) {
        allOutlines
            .filter { it.outline.seriesId != series.id }
            .sortedWith(compareBy<OutlineWithTopics>({ it.outline.seriesId != null }, { it.outline.title.lowercase() }))
    }
    val progress = remember(series.id, allOutlines, scheduleEntries) {
        DeviceCalendarBridge.computeSeriesProgress(series.id, allOutlines, scheduleEntries)
    }
    val (accentColor, accentContainer) = resolveSeriesAccentColors(series.accentTone)

    var showLinkDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    FullScreenModalSurface(
        onDismissRequest = onBack,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.testTag("series_detail_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("series_detail_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = series.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = EditorialSerifFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${seriesStatusLabel(series.status)} · ${seriesOutlines.size} parte(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onEditSeries(series) },
                            modifier = Modifier.testTag("series_detail_edit_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar série")
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("series_detail_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Excluir série",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "series_header") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (series.basePassage.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = accentContainer) {
                                        Text(
                                            text = "Base bíblica: ${series.basePassage}",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (series.subtitle.isNotBlank()) {
                                    Text(
                                        text = series.subtitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (series.description.isNotBlank()) {
                                    Text(
                                        text = series.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Progresso da série",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${progress.preachedParts}/${progress.totalParts} pregada(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress.progressFraction },
                                    color = accentColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onSaveSeriesPdf(series, seriesOutlines) },
                                        enabled = seriesOutlines.isNotEmpty(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("series_export_pdf_button")
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Salvar Apostila PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { onShareSeriesPdf(series, seriesOutlines) },
                                        enabled = seriesOutlines.isNotEmpty(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("series_share_pdf_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Compartilhar apostila PDF", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Enviar")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "series_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onCreateOutlineInSeries(series) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("series_new_outline_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Novo Esboço")
                            }
                            OutlinedButton(
                                onClick = { showLinkDialog = true },
                                enabled = availableOutlinesToLink.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("series_link_existing_button")
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Vincular Existente")
                            }
                        }
                    }

                    if (seriesOutlines.isEmpty()) {
                        item(key = "series_empty_parts") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Ainda não há esboços nesta série. Crie um novo esboço ou vincule esboços já existentes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(seriesOutlines, key = { _, item -> item.outline.id }) { index, item ->
                            val isPreached = item.deliveryLogs.isNotEmpty()
                            Card(
                                onClick = { onEditOutline(item) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("series_outline_item_${item.outline.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(15.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(shape = RoundedCornerShape(8.dp), color = accentContainer) {
                                                Text(
                                                    text = "PARTE ${index + 1}",
                                                    fontFamily = ScholarMonoFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (isPreached) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Já pregado",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Pregado",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onMoveOutline(series.id, item.outline.id, true) },
                                                enabled = index > 0
                                            ) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Mover para cima", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { onMoveOutline(series.id, item.outline.id, false) },
                                                enabled = index < seriesOutlines.lastIndex
                                            ) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Mover para baixo", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { onAssignOutlineToSeries(item.outline.id, null) },
                                                modifier = Modifier.testTag("series_unlink_outline_${item.outline.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.LinkOff,
                                                    contentDescription = "Mover fora da série",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = item.outline.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = EditorialSerifFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.outline.baseReference.isNotBlank()) {
                                        Text(
                                            text = "${item.outline.baseReference} · ${item.outline.targetDurationMinutes} min",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onOpenPulpit(item) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("series_pulpit_outline_${item.outline.id}")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Púlpito", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onScheduleSeriesOutline(item) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("series_schedule_outline_${item.outline.id}")
                                        ) {
                                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Agendar", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onSendOutlineToOutlines(item) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("series_send_to_outlines_${item.outline.id}")
                                        ) {
                                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Para Esboços", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Vincular esboço à série") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "O esboço selecionado passará a ficar exclusivo dentro desta série:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    availableOutlinesToLink.forEach { candidate ->
                        Surface(
                            onClick = {
                                onAssignOutlineToSeries(candidate.outline.id, series.id)
                                showLinkDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("series_link_candidate_${candidate.outline.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = candidate.outline.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitleText = buildString {
                                    if (candidate.outline.baseReference.isNotBlank()) {
                                        append(candidate.outline.baseReference)
                                    }
                                    if (candidate.outline.seriesId != null) {
                                        if (isNotEmpty()) append(" · ")
                                        append("Atualmente em outra série")
                                    }
                                }
                                if (subtitleText.isNotBlank()) {
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Fechar") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Excluir série de sermões?") },
            text = {
                Text("A série \"${series.title}\" será removida, mas todos os seus esboços continuarão salvos intactos na aba Esboços.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSeries(series.id)
                        onBack()
                    }
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun SermonSeriesEditorDialog(
    initial: SermonSeries?,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, subtitle: String, description: String, basePassage: String, status: String, accentTone: String) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var basePassage by remember(initial) { mutableStateOf(initial?.basePassage.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var status by remember(initial) { mutableStateOf(initial?.status ?: "ACTIVE") }
    var accentTone by remember(initial) { mutableStateOf(initial?.accentTone ?: "PRIMARY") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = if (initial == null) "Nova Série de Sermões" else "Editar Série",
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título da Série *") },
                    placeholder = { Text("Ex: Carta aos Romanos") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("series_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtítulo (opcional)") },
                    placeholder = { Text("Ex: O Evangelho da Justiça de Deus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = basePassage,
                    onValueChange = { basePassage = it },
                    label = { Text("Livro ou Passagem Base") },
                    placeholder = { Text("Ex: Romanos 1–8") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Visão geral / Objetivo pastoral") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Status da série",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE" to "Em andamento", "COMPLETED" to "Concluída", "ARCHIVED" to "Arquivada").forEach { (key, label) ->
                        FilterChip(
                            selected = status == key,
                            onClick = { status = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Destaque visual (adaptado ao tema)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PRIMARY" to "Principal", "SECONDARY" to "Secundário", "TERTIARY" to "Clássico").forEach { (key, label) ->
                        FilterChip(
                            selected = accentTone == key,
                            onClick = { accentTone = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial?.id ?: 0L,
                        title,
                        subtitle,
                        description,
                        basePassage,
                        status,
                        accentTone
                    )
                    onDismiss()
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_series_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun resolveSeriesAccentColors(accentTone: String): Pair<Color, Color> = when (accentTone) {
    "SECONDARY" -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
    "TERTIARY" -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
    else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
}

private fun seriesStatusLabel(status: String): String = when (status) {
    "COMPLETED" -> "Concluída"
    "ARCHIVED" -> "Arquivada"
    else -> "Em andamento"
}
