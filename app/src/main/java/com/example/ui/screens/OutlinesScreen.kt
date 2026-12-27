package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Person
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.OutlineTopic
import com.example.data.model.OutlineVerseTrayItem
import com.example.data.model.OutlineWithTopics
import com.example.data.model.PreachingScheduleEntry
import com.example.data.model.SermonDeliveryLog
import com.example.data.model.SermonOutline
import com.example.data.model.SermonSeries
import com.example.domain.CampaignDaySlot
import com.example.domain.CampaignOutlineHelper
import com.example.domain.DeviceCalendarUiState
import com.example.domain.LexicalDiffEngine
import com.example.domain.LuminaCommandAction
import com.example.domain.RichFormatAction
import com.example.domain.RichTextEngine
import com.example.ui.components.AiExamplePdfExportDialog
import com.example.ui.components.CampaignBuildResult
import com.example.ui.components.CampaignOutlineBuilderDialog
import com.example.ui.components.CampaignRosterOverviewCard
import com.example.ui.components.LuminaLiveControlBar
import com.example.ui.components.LuminaStatusPill
import com.example.ui.components.RichTextEditorCard
import com.example.ui.components.UnifiedRichTextFormattingBar
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.EditorBiblePaneState
import com.example.ui.viewmodel.LuminaConnectionStatus
import com.example.ui.viewmodel.LuminaUiState
import com.example.ui.viewmodel.OutlineEditorDraftState
import com.example.ui.viewmodel.OutlineInsertTarget
import com.example.ui.viewmodel.OutlineTopicDraft
import com.example.ui.viewmodel.OutlinesHubTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val OutlineCategories = listOf("Expositivo", "Temático", "Textual", "Estudo Bíblico", "Devocional", "Campanha")

enum class OutlineQuickTemplate(
    val title: String,
    val description: String,
    val category: String,
    val durationMinutes: String,
    val defaultTopics: List<String>
) {
    EXPOSITORY(
        title = "Sermão Expositivo",
        description = "Contexto do texto, explicação versículo a versículo e aplicação prática",
        category = "Expositivo",
        durationMinutes = "40",
        defaultTopics = listOf(
            "O Contexto e Cenário da Passagem",
            "A Verdade Central no Texto Bíblico",
            "Aplicação Prática para Nossa Vida"
        )
    ),
    THEMATIC(
        title = "Mensagem Temática",
        description = "Explora um tema central conectando diversas passagens bíblicas",
        category = "Temático",
        durationMinutes = "35",
        defaultTopics = listOf(
            "O Que a Bíblia Ensina Sobre Este Tema",
            "Exemplos e Promessas nas Escrituras",
            "Como Viver Essa Verdade no Dia a Dia"
        )
    ),
    BIBLE_STUDY(
        title = "Estudo Exegético",
        description = "Análise do texto, palavras-chave originais (Strong) e paralelos",
        category = "Estudo Bíblico",
        durationMinutes = "45",
        defaultTopics = listOf(
            "Análise do Texto e Termos Originais (Strong)",
            "Textos Paralelos e Contexto Teológico",
            "Síntese Doutrinária e Implicações"
        )
    ),
    DEVOTIONAL(
        title = "Devocional Prático",
        description = "Meditação objetiva com ensino central, reflexão e oração",
        category = "Devocional",
        durationMinutes = "15",
        defaultTopics = listOf(
            "A Promessa ou Ensino Central do Texto",
            "O Que Deus Fala ao Nosso Coração Hoje"
        )
    ),
    BLANK(
        title = "Esboço Livre",
        description = "Começar com 1 tópico aberto para estruturar do seu jeito",
        category = "Expositivo",
        durationMinutes = "35",
        defaultTopics = listOf("")
    )
}

private enum class EditorAccordionSection {
    METADATA,
    INTRO,
    TOPICS,
    CONCLUSION
}

private enum class OutlineListFilterMode(val label: String) {
    RECENT("Mais recentes"),
    TITLE_AZ("A–Z"),
    UNPREACHED("Não pregados"),
    PREACHED("Já pregados")
}

@Composable
fun OutlinesListScreen(
    outlines: List<OutlineWithTopics>,
    translations: List<BibleTranslation> = emptyList(),
    seriesList: List<SermonSeries> = emptyList(),
    scheduleEntries: List<PreachingScheduleEntry> = emptyList(),
    activeHubTab: OutlinesHubTab = OutlinesHubTab.OUTLINES,
    deviceCalendarState: DeviceCalendarUiState = DeviceCalendarUiState(),
    onSelectHubTab: (OutlinesHubTab) -> Unit = {},
    onRefreshDeviceCalendar: () -> Unit = {},
    onSelectDeviceCalendarAccount: (Long) -> Unit = {},
    onToggleShowExternalEvents: (Boolean) -> Unit = {},
    onSaveSeries: (Long, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteSeries: (Long) -> Unit = {},
    onAssignOutlineToSeries: (Long, Long?) -> Unit = { _, _ -> },
    onSendSeriesOutlineToOutlines: (OutlineWithTopics) -> Unit = {},
    onMoveOutlineInSeries: (Long, Long, Boolean) -> Unit = { _, _, _ -> },
    onCreateOutlineInSeries: (SermonSeries) -> Unit = {},
    onCreateOutlineForSchedule: (PreachingScheduleEntry) -> Unit = {},
    onSaveScheduleEntry: (PreachingScheduleEntry, Boolean, Long?) -> Unit = { _, _, _ -> },
    onDeleteScheduleEntry: (PreachingScheduleEntry) -> Unit = {},
    onCompleteScheduleEntry: (PreachingScheduleEntry, String) -> Unit = { _, _ -> },
    onReopenScheduleEntry: (PreachingScheduleEntry) -> Unit = {},
    onSaveSeriesPdf: (SermonSeries, List<OutlineWithTopics>) -> Unit = { _, _ -> },
    onShareSeriesPdf: (SermonSeries, List<OutlineWithTopics>) -> Unit = { _, _ -> },
    onCreateNew: () -> Unit,
    onCreateCampaign: (CampaignBuildResult) -> Unit = {},
    onSaveAiExamplePdf: () -> Unit = {},
    onShareAiExamplePdf: () -> Unit = {},
    onEditOutline: (OutlineWithTopics) -> Unit,
    onOpenPulpit: (OutlineWithTopics) -> Unit,
    onDuplicateOutline: (OutlineWithTopics) -> Unit = {},
    onSavePdf: (OutlineWithTopics) -> Unit,
    onSharePdf: (OutlineWithTopics) -> Unit,
    onShareWhatsAppText: (OutlineWithTopics) -> Unit = {},
    onCopyOutlineText: (OutlineWithTopics) -> Unit = {},
    onShareCollaborativeOutline: (OutlineWithTopics) -> Unit = {},
    onExportAllStudies: () -> Unit = {},
    onImportStudyFile: () -> Unit = {},
    onCreateMiniOutlineImage: () -> Unit = {},
    onCreateImageFromOutline: (OutlineWithTopics) -> Unit = {},
    onDeleteOutline: (Long) -> Unit,
    onAddDeliveryLog: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteDeliveryLog: (Long) -> Unit = {},
    luminaState: LuminaUiState = LuminaUiState(),
    onOpenLuminaConnect: () -> Unit = {},
    onSendOutlineToLumina: (OutlineWithTopics, Boolean) -> Unit = { _, _ -> },
    onSendLuminaCommand: (LuminaCommandAction, Int?) -> Unit = { _, _ -> },
    onToggleLuminaRemoteBar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val translationsById = remember(translations) { translations.associateBy { it.id } }
    val seriesById = remember(seriesList) { seriesList.associateBy { it.id } }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var filterMode by remember { mutableStateOf(OutlineListFilterMode.RECENT) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var showHeaderOverflow by remember { mutableStateOf(false) }
    var showCampaignBuilder by remember { mutableStateOf(false) }
    var showAiExampleDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<OutlineWithTopics?>(null) }
    var deliveryHistoryOutlineId by remember { mutableStateOf<Long?>(null) }
    var selectedSeriesId by remember { mutableStateOf<Long?>(null) }
    var editingSeries by remember { mutableStateOf<SermonSeries?>(null) }
    var showSeriesEditor by remember { mutableStateOf(false) }
    var editingScheduleEntry by remember { mutableStateOf<PreachingScheduleEntry?>(null) }
    var preselectedScheduleOutline by remember { mutableStateOf<OutlineWithTopics?>(null) }
    var showScheduleEditor by remember { mutableStateOf(false) }
    var pendingSendToSeriesOutline by remember { mutableStateOf<OutlineWithTopics?>(null) }

    val standaloneOutlines = remember(outlines) {
        outlines.filter { it.outline.seriesId == null }
    }

    val upcomingScheduleCount = remember(scheduleEntries) {
        scheduleEntries.count { it.status == "SCHEDULED" }
    }

    val activeFilterCount = (if (selectedCategory != "Todos") 1 else 0) +
        (if (filterMode != OutlineListFilterMode.RECENT) 1 else 0)

    BackHandler(
        enabled = selectedSeriesId == null && (
            activeHubTab != OutlinesHubTab.OUTLINES ||
                filtersExpanded ||
                query.isNotBlank() ||
                selectedCategory != "Todos" ||
                filterMode != OutlineListFilterMode.RECENT
            )
    ) {
        when {
            activeHubTab != OutlinesHubTab.OUTLINES -> onSelectHubTab(OutlinesHubTab.OUTLINES)
            filtersExpanded -> filtersExpanded = false
            query.isNotBlank() -> query = ""
            selectedCategory != "Todos" -> selectedCategory = "Todos"
            else -> filterMode = OutlineListFilterMode.RECENT
        }
    }

    val filtered = remember(standaloneOutlines, query, selectedCategory, filterMode) {
        val base = standaloneOutlines.filter { item ->
            val matchCat = selectedCategory == "Todos" || item.outline.category.equals(selectedCategory, ignoreCase = true)
            val matchStatus = when (filterMode) {
                OutlineListFilterMode.PREACHED -> item.deliveryLogs.isNotEmpty()
                OutlineListFilterMode.UNPREACHED -> item.deliveryLogs.isEmpty()
                else -> true
            }
            val matchQuery = query.isBlank() ||
                item.outline.title.contains(query, ignoreCase = true) ||
                item.outline.baseReference.contains(query, ignoreCase = true) ||
                item.outline.subtitle.contains(query, ignoreCase = true) ||
                item.topics.any {
                    it.ministerName.contains(query, ignoreCase = true) ||
                        it.dayLabel.contains(query, ignoreCase = true) ||
                        it.title.contains(query, ignoreCase = true)
                } ||
                item.deliveryLogs.any {
                    it.churchOrEvent.contains(query, ignoreCase = true) ||
                        it.cityOrContext.contains(query, ignoreCase = true)
                }
            matchCat && matchStatus && matchQuery
        }
        when (filterMode) {
            OutlineListFilterMode.TITLE_AZ -> base.sortedBy { it.outline.title.lowercase(Locale.ROOT) }
            else -> base.sortedByDescending { it.outline.updatedAt }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Estúdio de Esboços",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (activeHubTab) {
                                        OutlinesHubTab.OUTLINES -> "${standaloneOutlines.size} esboço(s) · salvo automaticamente"
                                        OutlinesHubTab.SERIES -> "${seriesList.size} série(s) de mensagens"
                                        OutlinesHubTab.SCHEDULE -> "$upcomingScheduleCount compromisso(s) agendado(s)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LuminaStatusPill(
                                    state = luminaState,
                                    onClick = onOpenLuminaConnect,
                                    testTag = "outlines_lumina_pill"
                                )
                                FilledTonalButton(
                                    onClick = onCreateMiniOutlineImage,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("outlines_mini_outline_image_button")
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Mini Esboço",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showHeaderOverflow = true },
                                        modifier = Modifier.testTag("outlines_header_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Mais opções de estudos",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showHeaderOverflow,
                                        onDismissRequest = { showHeaderOverflow = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Nova Campanha / Escala (vários dias)") },
                                            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                            onClick = {
                                                showHeaderOverflow = false
                                                showCampaignBuilder = true
                                            },
                                            modifier = Modifier.testTag("outlines_new_campaign_menu_item")
                                        )
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Conectar ao Lumina Worship") },
                                            leadingIcon = { Icon(Icons.Rounded.Cast, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                            onClick = {
                                                showHeaderOverflow = false
                                                onOpenLuminaConnect()
                                            },
                                            modifier = Modifier.testTag("outlines_connect_lumina_menu_item")
                                        )
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Importar estudo (.emet / JSON)") },
                                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                            onClick = {
                                                showHeaderOverflow = false
                                                onImportStudyFile()
                                            },
                                            modifier = Modifier.testTag("outlines_import_study_button")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Exportar todos os estudos") },
                                            leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                            onClick = {
                                                showHeaderOverflow = false
                                                onExportAllStudies()
                                            },
                                            modifier = Modifier.testTag("outlines_export_studies_button")
                                        )
                                    }
                                }
                            }
                        }

                        OutlinesHubSegmentBar(
                            activeTab = activeHubTab,
                            outlinesCount = standaloneOutlines.size,
                            seriesCount = seriesList.size,
                            upcomingScheduleCount = upcomingScheduleCount,
                            onSelectTab = onSelectHubTab
                        )

                        if (activeHubTab == OutlinesHubTab.OUTLINES) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text("Buscar título, texto ou igreja...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = "" }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Limpar busca")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("outlines_search_input")
                            )

                            Surface(
                                onClick = { filtersExpanded = !filtersExpanded },
                                shape = RoundedCornerShape(14.dp),
                                color = if (filtersExpanded || activeFilterCount > 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("outlines_toggle_filters_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Filtros e ordenação",
                                        tint = if (filtersExpanded || activeFilterCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (activeFilterCount > 0) "Filtros ($activeFilterCount)" else "Filtros",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (filtersExpanded || activeFilterCount > 0) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { showCampaignBuilder = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("outlines_quick_campaign_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Campanha / Escala (vários dias)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        AnimatedVisibility(visible = filtersExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("Todos") + OutlineCategories, key = { it }) { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(OutlineListFilterMode.entries, key = { it.name }) { mode ->
                                        val selected = filterMode == mode
                                        Surface(
                                            onClick = { filterMode = mode },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("outline_sort_${mode.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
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

            when (activeHubTab) {
                OutlinesHubTab.SERIES -> {
                    SermonSeriesListPane(
                        seriesList = seriesList,
                        outlines = outlines,
                        scheduleEntries = scheduleEntries,
                        onSelectSeries = { selectedSeriesId = it.id },
                        onCreateSeries = {
                            editingSeries = null
                            showSeriesEditor = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinesHubTab.SCHEDULE -> {
                    PreachingSchedulePane(
                        scheduleEntries = scheduleEntries,
                        outlines = outlines,
                        seriesList = seriesList,
                        deviceCalendarState = deviceCalendarState,
                        onRefreshDeviceCalendar = onRefreshDeviceCalendar,
                        onSelectDeviceCalendarAccount = onSelectDeviceCalendarAccount,
                        onToggleShowExternalEvents = onToggleShowExternalEvents,
                        onCreateSchedule = {
                            editingScheduleEntry = null
                            preselectedScheduleOutline = null
                            showScheduleEditor = true
                        },
                        onEditSchedule = { entry ->
                            editingScheduleEntry = entry
                            preselectedScheduleOutline = null
                            showScheduleEditor = true
                        },
                        onDeleteSchedule = onDeleteScheduleEntry,
                        onCompleteSchedule = onCompleteScheduleEntry,
                        onReopenSchedule = onReopenScheduleEntry,
                        onOpenPulpit = onOpenPulpit,
                        onCreateOutlineForSchedule = onCreateOutlineForSchedule,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinesHubTab.OUTLINES -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (filtered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Nenhum esboço encontrado", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Toque em 'Novo Esboço' para estruturar sua próxima pregação ou estudo exegético.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filtered, key = { it.outline.id }) { item ->
                                        val trShort = translationsById[item.outline.defaultTranslationId]?.shortName
                                        val seriesName = item.outline.seriesId?.let { seriesById[it]?.title }
                                        OutlineSummaryCard(
                                            item = item,
                                            translationShortName = trShort,
                                            seriesName = seriesName,
                                            hasSeries = seriesList.isNotEmpty(),
                                            onEdit = { onEditOutline(item) },
                                            onPulpit = { onOpenPulpit(item) },
                                            onScheduleOutline = {
                                                editingScheduleEntry = null
                                                preselectedScheduleOutline = item
                                                showScheduleEditor = true
                                            },
                                            onSendToSeries = { pendingSendToSeriesOutline = item },
                                            onSendToLumina = { projectNow ->
                                                onSendOutlineToLumina(item, projectNow)
                                            },
                                            onCreateMiniOutlineImage = { onCreateImageFromOutline(item) },
                                            onDuplicate = { onDuplicateOutline(item) },
                                            onOpenHistory = { deliveryHistoryOutlineId = item.outline.id },
                                            onSavePdf = { onSavePdf(item) },
                                            onSharePdf = { onSharePdf(item) },
                                            onShareWhatsAppText = { onShareWhatsAppText(item) },
                                            onCopyOutlineText = { onCopyOutlineText(item) },
                                            onCollaborate = { onShareCollaborativeOutline(item) },
                                            onDelete = { pendingDelete = item }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LuminaLiveControlBar(
                state = luminaState,
                onCommand = onSendLuminaCommand,
                onOpenConnectDialog = onOpenLuminaConnect,
                onToggleExpanded = onToggleLuminaRemoteBar,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        val haptic = LocalHapticFeedback.current
        val fabInteractionSource = remember { MutableInteractionSource() }
        fun triggerPrimaryFabAction() {
            when (activeHubTab) {
                OutlinesHubTab.OUTLINES -> onCreateNew()
                OutlinesHubTab.SERIES -> {
                    editingSeries = null
                    showSeriesEditor = true
                }
                OutlinesHubTab.SCHEDULE -> {
                    editingScheduleEntry = null
                    preselectedScheduleOutline = null
                    showScheduleEditor = true
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 6.dp,
            tonalElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 18.dp,
                    bottom = if (luminaState.isOnline) 88.dp else 18.dp
                )
                .heightIn(min = 56.dp)
                .indication(fabInteractionSource, ripple())
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    onClick {
                        triggerPrimaryFabAction()
                        true
                    }
                }
                .pointerInput(activeHubTab) {
                    coroutineScope {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTime = down.uptimeMillis
                            val press = PressInteraction.Press(down.position)
                            fabInteractionSource.tryEmit(press)

                            var longHoldTriggered = false
                            var holdJob: Job? = null
                            if (activeHubTab == OutlinesHubTab.OUTLINES) {
                                holdJob = launch {
                                    delay(5_000L)
                                    if (!longHoldTriggered) {
                                        longHoldTriggered = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showAiExampleDialog = true
                                    }
                                }
                            }

                            var releasedWithinBounds = false
                            var lastUpTime = downTime
                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    if (longHoldTriggered) {
                                        event.changes.forEach { it.consume() }
                                    }
                                    val allUp = event.changes.all { !it.pressed }
                                    val anyCancelledOrOutside = event.changes.any {
                                        (it.isConsumed && !longHoldTriggered) ||
                                            it.position.x < 0f || it.position.y < 0f ||
                                            it.position.x > size.width || it.position.y > size.height
                                    }
                                    if (allUp) {
                                        lastUpTime = event.changes.maxOfOrNull { it.uptimeMillis } ?: downTime
                                        releasedWithinBounds = !anyCancelledOrOutside
                                        break
                                    }
                                    if (anyCancelledOrOutside && !longHoldTriggered) {
                                        break
                                    }
                                }
                            } finally {
                                holdJob?.cancel()
                                holdJob = null
                            }

                            if (!longHoldTriggered &&
                                releasedWithinBounds &&
                                activeHubTab == OutlinesHubTab.OUTLINES &&
                                lastUpTime - downTime >= 5_000L
                            ) {
                                longHoldTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showAiExampleDialog = true
                            }

                            if (releasedWithinBounds && !longHoldTriggered) {
                                fabInteractionSource.tryEmit(PressInteraction.Release(press))
                                triggerPrimaryFabAction()
                            } else {
                                fabInteractionSource.tryEmit(PressInteraction.Cancel(press))
                            }
                        }
                    }
                }
                .testTag(
                    when (activeHubTab) {
                        OutlinesHubTab.OUTLINES -> "new_outline_fab"
                        OutlinesHubTab.SERIES -> "new_series_fab"
                        OutlinesHubTab.SCHEDULE -> "new_schedule_fab"
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = when (activeHubTab) {
                        OutlinesHubTab.OUTLINES -> Icons.Rounded.Add
                        OutlinesHubTab.SERIES -> Icons.Rounded.CollectionsBookmark
                        OutlinesHubTab.SCHEDULE -> Icons.Rounded.CalendarMonth
                    },
                    contentDescription = null
                )
                Text(
                    text = when (activeHubTab) {
                        OutlinesHubTab.OUTLINES -> "Novo Esboço"
                        OutlinesHubTab.SERIES -> "Nova Série"
                        OutlinesHubTab.SCHEDULE -> "Novo Compromisso"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        selectedSeriesId?.let { activeSeriesId ->
            val targetSeries = seriesList.firstOrNull { it.id == activeSeriesId }
            if (targetSeries != null) {
                SermonSeriesDetailOverlay(
                    series = targetSeries,
                    allOutlines = outlines,
                    scheduleEntries = scheduleEntries,
                    onBack = { selectedSeriesId = null },
                    onEditSeries = { s ->
                        editingSeries = s
                        showSeriesEditor = true
                    },
                    onDeleteSeries = onDeleteSeries,
                    onCreateOutlineInSeries = onCreateOutlineInSeries,
                    onAssignOutlineToSeries = onAssignOutlineToSeries,
                    onSendOutlineToOutlines = onSendSeriesOutlineToOutlines,
                    onMoveOutline = onMoveOutlineInSeries,
                    onEditOutline = onEditOutline,
                    onOpenPulpit = onOpenPulpit,
                    onScheduleSeriesOutline = { item ->
                        editingScheduleEntry = null
                        preselectedScheduleOutline = item
                        showScheduleEditor = true
                    },
                    onSaveSeriesPdf = onSaveSeriesPdf,
                    onShareSeriesPdf = onShareSeriesPdf
                )
            } else {
                selectedSeriesId = null
            }
        }
    }

    if (showSeriesEditor) {
        SermonSeriesEditorDialog(
            initial = editingSeries,
            onDismiss = {
                showSeriesEditor = false
                editingSeries = null
            },
            onSave = onSaveSeries
        )
    }

    if (showScheduleEditor) {
        PreachingScheduleEditorDialog(
            initialEntry = editingScheduleEntry,
            preselectedOutline = preselectedScheduleOutline,
            outlines = outlines,
            seriesList = seriesList,
            existingScheduleEntries = scheduleEntries,
            deviceCalendarState = deviceCalendarState,
            onRefreshDeviceCalendar = onRefreshDeviceCalendar,
            onDismiss = {
                showScheduleEditor = false
                editingScheduleEntry = null
                preselectedScheduleOutline = null
            },
            onSave = onSaveScheduleEntry
        )
    }

    pendingDelete?.let { item ->
        ConfirmDeleteDialog(
            title = "Excluir esboço bíblico?",
            message = "O esboço \"${item.outline.title}\" e todos os seus ${item.topics.size} tópico(s) serão removidos permanentemente do dispositivo.",
            onConfirm = {
                onDeleteOutline(item.outline.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    deliveryHistoryOutlineId?.let { targetId ->
        val activeOutline = outlines.firstOrNull { it.outline.id == targetId }
        if (activeOutline != null) {
            SermonDeliveryHistoryDialog(
                outlineTitle = activeOutline.outline.title,
                logs = activeOutline.sortedDeliveryLogs,
                onAddLog = { church, city, dateStr, notes ->
                    onAddDeliveryLog(targetId, church, city, dateStr, notes)
                },
                onDeleteLog = onDeleteDeliveryLog,
                onDismiss = { deliveryHistoryOutlineId = null }
            )
        } else {
            deliveryHistoryOutlineId = null
        }
    }

    if (showCampaignBuilder) {
        CampaignOutlineBuilderDialog(
            onDismiss = { showCampaignBuilder = false },
            onConfirm = { build ->
                showCampaignBuilder = false
                onCreateCampaign(build)
            }
        )
    }

    if (showAiExampleDialog) {
        AiExamplePdfExportDialog(
            onSavePdf = onSaveAiExamplePdf,
            onSharePdf = onShareAiExamplePdf,
            onDismiss = { showAiExampleDialog = false }
        )
    }

    pendingSendToSeriesOutline?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingSendToSeriesOutline = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.testTag("send_outline_to_series_dialog"),
            title = { Text("Enviar esboço para Série") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\"${target.outline.title}\" passará a ficar exclusivo dentro da série escolhida:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    seriesList.forEach { series ->
                        Surface(
                            onClick = {
                                onAssignOutlineToSeries(target.outline.id, series.id)
                                pendingSendToSeriesOutline = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("send_outline_to_series_choice_${series.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = series.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (series.basePassage.isNotBlank()) {
                                    Text(
                                        text = series.basePassage,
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
                TextButton(onClick = { pendingSendToSeriesOutline = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun OutlineSummaryCard(
    item: OutlineWithTopics,
    translationShortName: String? = null,
    seriesName: String? = null,
    hasSeries: Boolean = false,
    onEdit: () -> Unit,
    onPulpit: () -> Unit,
    onScheduleOutline: () -> Unit = {},
    onSendToSeries: () -> Unit = {},
    onSendToLumina: (Boolean) -> Unit = {},
    onCreateMiniOutlineImage: () -> Unit,
    onDuplicate: () -> Unit,
    onOpenHistory: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onShareWhatsAppText: () -> Unit,
    onCopyOutlineText: () -> Unit,
    onCollaborate: () -> Unit,
    onDelete: () -> Unit
) {
    val outline = item.outline
    val logs = item.sortedDeliveryLogs
    var showMoreMenu by remember { mutableStateOf(false) }
    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("outline_card_${outline.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)) {
                        Text(
                            text = outline.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (!translationShortName.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(
                                text = translationShortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (outline.baseReference.isNotBlank()) {
                        Text(
                            text = outline.baseReference,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text("${outline.targetDurationMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val isCampaignCard = remember(outline, item.topics) {
                CampaignOutlineHelper.isCampaignOutline(outline, item.sortedTopics)
            }
            val rosterSummary = remember(item.topics) {
                CampaignOutlineHelper.buildRosterSummary(item.sortedTopics)
            }

            if (isCampaignCard) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = buildString {
                                append("Campanha · ${rosterSummary.totalDays} dia(s)")
                                if (rosterSummary.assignedMinistersCount > 0) {
                                    append(" · ${rosterSummary.assignedMinistersCount}/${rosterSummary.totalDays} na escala")
                                    if (rosterSummary.uniqueMinisters.isNotEmpty()) {
                                        append(" (${rosterSummary.uniqueMinisters.size} ministrante(s))")
                                    }
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!seriesName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CollectionsBookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (outline.seriesOrder > 0) {
                                "Série: $seriesName · Parte ${outline.seriesOrder}"
                            } else {
                                "Série: $seriesName"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = outline.title,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (outline.subtitle.isNotBlank()) {
                Text(
                    text = outline.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val previewSnippet = RichTextEngine.stripMarkupForPlainText(outline.introductionRich)
            if (previewSnippet.isNotBlank()) {
                Text(
                    text = previewSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val trayCount = item.trayItems.size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        val parts = mutableListOf<String>()
                        if (outline.introductionRich.isNotBlank()) parts.add("Intro")
                        parts.add("${item.topics.size} tópico(s)")
                        if (outline.conclusionRich.isNotBlank()) parts.add("Conclusão")
                        if (trayCount > 0) parts.add("Caixinha ($trayCount)")
                        append(parts.joinToString(" · "))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                if (logs.isNotEmpty()) {
                    val latest = logs.first()
                    Text(
                        text = "📍 ${latest.churchOrEvent}" + (if (latest.dateText.isNotBlank()) " (${latest.dateText})" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = onPulpit,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pulpit_btn_${outline.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Modo Púlpito", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }

                    Surface(
                        onClick = onOpenHistory,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("history_outline_btn_${outline.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = "Histórico de ministrações", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (logs.isEmpty()) "Onde preguei" else "Pregado (${logs.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("outline_more_btn_${outline.id}")
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Mais ações do esboço",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Enviar esboço para o Lumina") },
                            leadingIcon = { Icon(Icons.Rounded.Cast, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showMoreMenu = false
                                onSendToLumina(false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Enviar e projetar capa agora") },
                            leadingIcon = { Icon(Icons.Rounded.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                            onClick = {
                                showMoreMenu = false
                                onSendToLumina(true)
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Agendar pregação") },
                            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showMoreMenu = false
                                onScheduleOutline()
                            }
                        )
                        if (hasSeries) {
                            DropdownMenuItem(
                                text = { Text("Enviar para Série") },
                                leadingIcon = { Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                                onClick = {
                                    showMoreMenu = false
                                    onSendToSeries()
                                },
                                modifier = Modifier.testTag("outline_send_to_series_${outline.id}")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Enviar no WhatsApp (Texto)") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showMoreMenu = false
                                onShareWhatsAppText()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copiar esboço (Texto)") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showMoreMenu = false
                                onCopyOutlineText()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Criar imagem / vídeo (Mini Esboço)") },
                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showMoreMenu = false
                                onCreateMiniOutlineImage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicar esboço") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            onClick = {
                                showMoreMenu = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Salvar PDF") },
                            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                            onClick = {
                                showMoreMenu = false
                                onSavePdf()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Compartilhar PDF") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            onClick = {
                                showMoreMenu = false
                                onSharePdf()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Enviar estudo colaborativo") },
                            leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                            onClick = {
                                showMoreMenu = false
                                onCollaborate()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Excluir esboço", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMoreMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutlineEditorScreen(
    draft: OutlineEditorDraftState,
    biblePane: EditorBiblePaneState,
    books: List<BibleBook>,
    translations: List<BibleTranslation>,
    seriesList: List<SermonSeries> = emptyList(),
    onUpdateDraft: ((OutlineEditorDraftState) -> OutlineEditorDraftState) -> Unit,
    onSelectDefaultTranslation: (String) -> Unit = {},
    onChangeBibleChapter: (String, Int, Int) -> Unit,
    onSearchBibleVerses: (String) -> Unit,
    onInsertVerseCitation: (BibleVerse, Boolean) -> Unit,
    onInsertMultipleVerses: (List<BibleVerse>, Boolean) -> Unit,
    onAddVersesToTray: (List<BibleVerse>) -> Unit = {},
    onInsertTrayItem: (OutlineVerseTrayItem, OutlineInsertTarget, Boolean) -> Unit = { _, _, _ -> },
    onRemoveTrayItem: (OutlineVerseTrayItem) -> Unit = {},
    onSetBaseReference: (List<BibleVerse>) -> Unit,
    onBack: () -> Unit,
    onSave: (SermonOutline, List<OutlineTopic>, List<OutlineVerseTrayItem>, Boolean) -> Unit,
    onOpenPulpitEphemeral: ((OutlineWithTopics) -> Unit)? = null,
    onExportPdf: (OutlineWithTopics) -> Unit,
    onSharePdf: (OutlineWithTopics) -> Unit,
    onShareWhatsAppText: (OutlineWithTopics) -> Unit = {},
    onCopyOutlineText: (OutlineWithTopics) -> Unit = {},
    onCreateMiniOutlineFromEditor: ((OutlineWithTopics) -> Unit)? = null,
    onShareCollaborative: (OutlineWithTopics) -> Unit = {},
    onAddDeliveryLog: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteDeliveryLog: (Long) -> Unit = {},
    luminaState: LuminaUiState = LuminaUiState(),
    onOpenLuminaConnect: () -> Unit = {},
    onSendOutlineToLumina: (OutlineWithTopics, Boolean) -> Unit = { _, _ -> },
    onProjectSlideToLumina: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onProjectReferenceToLumina: (String) -> Unit = {},
    onSendLuminaCommand: (LuminaCommandAction, Int?) -> Unit = { _, _ -> },
    onToggleLuminaRemoteBar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showMobileBibleSheet by remember { mutableStateOf(false) }
    var showDeliveryHistoryDialog by remember { mutableStateOf(false) }
    var showEditorShareMenu by remember { mutableStateOf(false) }

    fun buildCurrentData(): OutlineWithTopics {
        val outline = SermonOutline(
            id = draft.outlineId,
            title = draft.title.trim().ifBlank { "Novo Esboço Bíblico" },
            subtitle = draft.subtitle.trim(),
            category = draft.category,
            baseReference = draft.baseReference.trim(),
            defaultTranslationId = draft.defaultTranslationId,
            targetDurationMinutes = draft.targetDurationText.toIntOrNull()?.coerceIn(5, 180) ?: 35,
            introductionRich = draft.introductionRich.trim(),
            conclusionRich = draft.conclusionRich.trim(),
            seriesId = draft.seriesId,
            seriesOrder = draft.seriesOrder,
            createdAt = draft.createdAt
        )
        val builtTopics = draft.topics.mapIndexed { idx, t -> t.toEntity(outline.id, idx) }
        return OutlineWithTopics(outline, builtTopics, draft.trayItems, draft.deliveryLogs)
    }

    if (showDeliveryHistoryDialog) {
        SermonDeliveryHistoryDialog(
            outlineTitle = draft.title.ifBlank { "Novo Esboço Bíblico" },
            logs = draft.deliveryLogs,
            onAddLog = { church, city, dateStr, notes ->
                onAddDeliveryLog(draft.outlineId, church, city, dateStr, notes)
            },
            onDeleteLog = onDeleteDeliveryLog,
            onDismiss = { showDeliveryHistoryDialog = false }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isSplitScreen = maxWidth >= 700.dp

        fun openVersePickerFor(target: OutlineInsertTarget) {
            onUpdateDraft { it.copy(insertTarget = target) }
            if (!isSplitScreen) {
                showMobileBibleSheet = true
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Ultra-Compact Single-Row Editor Top Bar (48.dp total height, maximizes writing canvas)
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("editor_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = draft.title.ifBlank { if (draft.outlineId == 0L) "Novo Esboço" else "Editar Esboço" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    !draft.autoSaveEnabled -> "Rascunho temporário · só salva se enviar p/ Esboços"
                                    draft.isAutoSaving -> "Salvando..."
                                    else -> "✓ Salvo automaticamente"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = when {
                                    !draft.autoSaveEnabled -> MaterialTheme.colorScheme.secondary
                                    draft.isAutoSaving -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isSplitScreen) {
                            Surface(
                                onClick = { showMobileBibleSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("editor_open_bible_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = "Inserir versículo da Bíblia",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Bíblia",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showDeliveryHistoryDialog = true },
                            modifier = Modifier.size(48.dp).testTag("editor_delivery_history_button")
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = "Histórico de onde pregou",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenLuminaConnect,
                            modifier = Modifier.size(48.dp).testTag("editor_lumina_connect_button")
                        ) {
                            Icon(
                                imageVector = if (luminaState.isOnline) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                contentDescription = "Conectar ao Lumina Worship",
                                tint = when (luminaState.connectionStatus) {
                                    LuminaConnectionStatus.ONLINE -> MaterialTheme.colorScheme.primary
                                    LuminaConnectionStatus.AWAITING_AUTHORIZATION -> MaterialTheme.colorScheme.tertiary
                                    LuminaConnectionStatus.OFFLINE,
                                    LuminaConnectionStatus.PAIRING_REJECTED -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showEditorShareMenu = true },
                                modifier = Modifier.size(48.dp).testTag("editor_share_menu_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Compartilhar ou exportar esboço",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showEditorShareMenu,
                                onDismissRequest = { showEditorShareMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Enviar esboço para o Lumina") },
                                    leadingIcon = { Icon(Icons.Rounded.Cast, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onSendOutlineToLumina(buildCurrentData(), false)
                                    },
                                    modifier = Modifier.testTag("editor_menu_send_lumina_outline")
                                )
                                DropdownMenuItem(
                                    text = { Text("Enviar e projetar capa agora") },
                                    leadingIcon = { Icon(Icons.Rounded.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onSendOutlineToLumina(buildCurrentData(), true)
                                    },
                                    modifier = Modifier.testTag("editor_menu_send_lumina_project_now")
                                )
                                DropdownMenuItem(
                                    text = { Text("Conectar ao Lumina Worship") },
                                    leadingIcon = { Icon(Icons.Rounded.CastConnected, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onOpenLuminaConnect()
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Enviar no WhatsApp (Texto)") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onShareWhatsAppText(buildCurrentData())
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copiar esboço (Texto)") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onCopyOutlineText(buildCurrentData())
                                    }
                                )
                                if (onCreateMiniOutlineFromEditor != null) {
                                    DropdownMenuItem(
                                        text = { Text("Criar Arte / Vídeo (Mini Esboço)") },
                                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            showEditorShareMenu = false
                                            onCreateMiniOutlineFromEditor(buildCurrentData())
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Salvar PDF") },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onExportPdf(buildCurrentData())
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Compartilhar PDF") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onSharePdf(buildCurrentData())
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Enviar estudo colaborativo") },
                                    leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                    onClick = {
                                        showEditorShareMenu = false
                                        onShareCollaborative(buildCurrentData())
                                    }
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val data = buildCurrentData()
                                if (!draft.autoSaveEnabled && onOpenPulpitEphemeral != null) {
                                    onOpenPulpitEphemeral(data)
                                } else {
                                    onSave(data.outline, data.topics, data.trayItems, true)
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("editor_pulpit_button")
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Abrir Modo Púlpito",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Button(
                            onClick = {
                                val data = buildCurrentData()
                                onSave(data.outline, data.topics, data.trayItems, false)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 40.dp).testTag("editor_save_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (!draft.autoSaveEnabled) "Enviar p/ Esboços" else "Concluir",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Real-Time Word Count & Speech Duration Estimator Strip
            val estimatedWordCount = remember(
                draft.showIntroSection,
                draft.introductionRich,
                draft.topics,
                draft.showConclusionSection,
                draft.conclusionRich
            ) {
                buildString {
                    if (draft.showIntroSection) {
                        append(RichTextEngine.stripMarkupForPlainText(draft.introductionRich))
                        append(' ')
                    }
                    draft.topics.forEach { topic ->
                        append(topic.title)
                        append(' ')
                        append(RichTextEngine.stripMarkupForPlainText(topic.bodyRich))
                        append(' ')
                    }
                    if (draft.showConclusionSection) {
                        append(RichTextEngine.stripMarkupForPlainText(draft.conclusionRich))
                    }
                }.trim().split(Regex("\\s+")).count { it.isNotBlank() }
            }
            val targetMinutes = draft.targetDurationText.toIntOrNull()?.coerceIn(5, 180) ?: 35
            val estimatedReadMinutes = if (estimatedWordCount == 0) 0 else ((estimatedWordCount / 130f) + 0.5f).toInt().coerceAtLeast(1)
            val estimatedPreachMinutes = if (estimatedWordCount == 0) 0 else ((estimatedWordCount / 75f) + 0.5f).toInt().coerceAtLeast(1)
            val paceTint = when {
                estimatedPreachMinutes == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                estimatedPreachMinutes > targetMinutes + 5 -> MaterialTheme.colorScheme.error
                estimatedPreachMinutes >= (targetMinutes * 0.7f).toInt() -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.secondary
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_speech_estimator_strip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = paceTint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (estimatedWordCount == 0) {
                                "Meta: ${targetMinutes} min · comece a escrever para estimar o tempo"
                            } else {
                                "$estimatedWordCount palavras · ~${estimatedReadMinutes}m leitura / ~${estimatedPreachMinutes}m exposição"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = paceTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Meta ${targetMinutes}m",
                        fontFamily = ScholarMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Main Body: Split-Screen Editor + Live Bible Side Pane on >= 700.dp
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                OutlineEditorFormPane(
                    draft = draft,
                    books = books,
                    translations = translations,
                    seriesList = seriesList,
                    isSplitScreen = isSplitScreen,
                    onUpdateDraft = onUpdateDraft,
                    onSelectDefaultTranslation = onSelectDefaultTranslation,
                    onInsertTrayItem = onInsertTrayItem,
                    onRemoveTrayItem = onRemoveTrayItem,
                    onRequestInsertVerse = ::openVersePickerFor,
                    onOpenBibleForBaseRef = {
                        if (!isSplitScreen) showMobileBibleSheet = true
                    },
                    onOpenDeliveryHistory = { showDeliveryHistoryDialog = true },
                    onSendOutlineToLumina = { projectNow ->
                        onSendOutlineToLumina(buildCurrentData(), projectNow)
                    },
                    onProjectSlideToLumina = { blockKind, label, headline, rawBody, nextPreview ->
                        onProjectSlideToLumina(
                            draft.title.trim().ifBlank { "Novo Esboço Bíblico" },
                            blockKind,
                            label,
                            headline,
                            rawBody,
                            nextPreview
                        )
                    },
                    onProjectReferenceToLumina = onProjectReferenceToLumina,
                    modifier = Modifier
                        .weight(if (isSplitScreen) 0.56f else 1f)
                        .fillMaxHeight()
                )

                if (isSplitScreen) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                            .testTag("editor_split_bible_pane")
                    ) {
                        LiveBibleReferencePane(
                            biblePane = biblePane,
                            draft = draft,
                            books = books,
                            translations = translations,
                            onSelectInsertTarget = { target ->
                                onUpdateDraft { it.copy(insertTarget = target) }
                            },
                            onChangeBibleChapter = onChangeBibleChapter,
                            onSearchBibleVerses = onSearchBibleVerses,
                            onInsertVerseCitation = onInsertVerseCitation,
                            onInsertMultipleVerses = onInsertMultipleVerses,
                            onAddVersesToTray = onAddVersesToTray,
                            onSetBaseReference = onSetBaseReference,
                            onProjectReferenceToLumina = onProjectReferenceToLumina
                        )
                    }
                }
            }

            LuminaLiveControlBar(
                state = luminaState,
                onCommand = onSendLuminaCommand,
                onOpenConnectDialog = onOpenLuminaConnect,
                onToggleExpanded = onToggleLuminaRemoteBar,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        if (!isSplitScreen && showMobileBibleSheet) {
            FullScreenModalSurface(
                onDismissRequest = { showMobileBibleSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Referência Bíblica",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showMobileBibleSheet = false },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_mobile_bible_sheet_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar referência bíblica")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LiveBibleReferencePane(
                            biblePane = biblePane,
                            draft = draft,
                            books = books,
                            translations = translations,
                            onSelectInsertTarget = { target ->
                                onUpdateDraft { it.copy(insertTarget = target) }
                            },
                            onChangeBibleChapter = onChangeBibleChapter,
                            onSearchBibleVerses = onSearchBibleVerses,
                            onInsertVerseCitation = onInsertVerseCitation,
                            onInsertMultipleVerses = { selectedList, includeText ->
                                onInsertMultipleVerses(selectedList, includeText)
                                showMobileBibleSheet = false
                            },
                            onAddVersesToTray = { selectedList ->
                                onAddVersesToTray(selectedList)
                            },
                            onSetBaseReference = { selectedList ->
                                onSetBaseReference(selectedList)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutlineEditorFormPane(
    draft: OutlineEditorDraftState,
    books: List<BibleBook>,
    translations: List<BibleTranslation>,
    seriesList: List<SermonSeries> = emptyList(),
    isSplitScreen: Boolean,
    onUpdateDraft: ((OutlineEditorDraftState) -> OutlineEditorDraftState) -> Unit,
    onSelectDefaultTranslation: (String) -> Unit,
    onInsertTrayItem: (OutlineVerseTrayItem, OutlineInsertTarget, Boolean) -> Unit,
    onRemoveTrayItem: (OutlineVerseTrayItem) -> Unit,
    onRequestInsertVerse: (OutlineInsertTarget) -> Unit,
    onOpenBibleForBaseRef: () -> Unit,
    onOpenDeliveryHistory: () -> Unit = {},
    onSendOutlineToLumina: (Boolean) -> Unit = {},
    onProjectSlideToLumina: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onProjectReferenceToLumina: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val booksById = remember(books) { books.associateBy { it.id } }
    val translationsById = remember(translations) { translations.associateBy { it.id } }

    var introField by remember(draft.createdAt) { mutableStateOf(TextFieldValue(draft.introductionRich)) }
    LaunchedEffect(draft.introductionRich) {
        if (introField.text != draft.introductionRich) {
            introField = TextFieldValue(draft.introductionRich, TextRange(draft.introductionRich.length))
        }
    }

    var conclusionField by remember(draft.createdAt) { mutableStateOf(TextFieldValue(draft.conclusionRich)) }
    LaunchedEffect(draft.conclusionRich) {
        if (conclusionField.text != draft.conclusionRich) {
            conclusionField = TextFieldValue(draft.conclusionRich, TextRange(draft.conclusionRich.length))
        }
    }

    var activeTopicSelection by remember(draft.createdAt) {
        mutableStateOf<Pair<Int, TextFieldValue>?>(null)
    }

    var trayExpanded by remember(draft.createdAt) { mutableStateOf(false) }
    var trayItemToInsert by remember { mutableStateOf<OutlineVerseTrayItem?>(null) }
    var trayInsertTarget by remember(draft.topics.size) { mutableStateOf<OutlineInsertTarget>(draft.insertTarget) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showCampaignBuilderDialog by remember { mutableStateOf(false) }
    var showExtraMetadataFields by remember { mutableStateOf(false) }

    val isCampaignMode = draft.isCampaignRosterMode ||
        draft.category.equals(CampaignOutlineHelper.CATEGORY_CAMPAIGN, ignoreCase = true) ||
        draft.topics.any { it.dayLabel.isNotBlank() || it.ministerName.isNotBlank() || it.scheduledDateLabel.isNotBlank() }

    val knownMinisters = remember(draft.topics) {
        draft.topics.map { it.ministerName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    var activeSection by remember(draft.createdAt) {
        mutableStateOf(
            if (draft.title.isBlank() && draft.outlineId == 0L) {
                EditorAccordionSection.METADATA
            } else {
                EditorAccordionSection.TOPICS
            }
        )
    }
    var expandAllSections by remember { mutableStateOf(false) }
    var activeTopicIndex by remember(draft.createdAt) { mutableIntStateOf(0) }
    var unifiedPreviewMode by remember { mutableStateOf(false) }

    fun openSection(section: EditorAccordionSection) {
        activeSection = section
        when (section) {
            EditorAccordionSection.INTRO -> onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.INTRO) }
            EditorAccordionSection.TOPICS -> {
                val safeIdx = activeTopicIndex.coerceIn(0, (draft.topics.size - 1).coerceAtLeast(0))
                onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.TOPIC(safeIdx)) }
            }
            EditorAccordionSection.CONCLUSION -> onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.CONCLUSION) }
            EditorAccordionSection.METADATA -> Unit
        }
    }

    fun applyQuickTemplate(template: OutlineQuickTemplate) {
        val baseKey = System.nanoTime()
        val generatedTopics = template.defaultTopics.mapIndexed { idx, topicTitle ->
            OutlineTopicDraft(
                localKey = baseKey + idx,
                title = topicTitle,
                bodyRich = "",
                linkedReferences = "",
                strongRefs = ""
            )
        }
        onUpdateDraft { current ->
            current.copy(
                category = template.category,
                targetDurationText = template.durationMinutes,
                showIntroSection = true,
                showConclusionSection = true,
                isCampaignRosterMode = false,
                topics = generatedTopics,
                insertTarget = OutlineInsertTarget.TOPIC(0)
            )
        }
        activeTopicIndex = 0
        activeSection = EditorAccordionSection.TOPICS
        showTemplatesDialog = false
    }

    fun applyCampaignBuildToDraft(build: CampaignBuildResult) {
        val baseKey = System.nanoTime()
        onUpdateDraft { current ->
            val updatedTopics = build.slots.mapIndexed { idx, slot ->
                val existing = current.topics.getOrNull(idx)
                OutlineTopicDraft(
                    localKey = existing?.localKey ?: (baseKey + idx),
                    title = slot.themeTitle.trim(),
                    bodyRich = existing?.bodyRich.orEmpty(),
                    linkedReferences = existing?.linkedReferences.orEmpty(),
                    strongRefs = existing?.strongRefs.orEmpty(),
                    dayLabel = slot.dayLabel.trim(),
                    ministerName = if (build.useAsRoster) slot.ministerName.trim() else "",
                    scheduledDateLabel = if (build.useAsRoster) slot.scheduledDateLabel.trim() else ""
                )
            }
            current.copy(
                title = build.title.ifBlank { current.title },
                subtitle = build.subtitle.ifBlank { current.subtitle },
                category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
                baseReference = build.baseReference.ifBlank { current.baseReference },
                introductionRich = current.introductionRich.ifBlank { build.introductionRich },
                conclusionRich = current.conclusionRich.ifBlank { build.conclusionRich },
                showIntroSection = true,
                showConclusionSection = true,
                isCampaignRosterMode = build.useAsRoster,
                topics = updatedTopics,
                insertTarget = OutlineInsertTarget.TOPIC(0)
            )
        }
        activeTopicIndex = 0
        activeSection = EditorAccordionSection.TOPICS
        showCampaignBuilderDialog = false
    }

    if (showCampaignBuilderDialog) {
        val prefilledSlots = if (isCampaignMode && draft.topics.isNotEmpty()) {
            draft.topics.mapIndexed { idx, t ->
                CampaignDaySlot(
                    dayNumber = idx + 1,
                    dayLabel = t.dayLabel.ifBlank { "Dia ${idx + 1}" },
                    scheduledDateLabel = t.scheduledDateLabel,
                    ministerName = t.ministerName,
                    themeTitle = t.title
                )
            }
        } else {
            emptyList()
        }
        CampaignOutlineBuilderDialog(
            initialTitle = draft.title,
            initialBaseReference = draft.baseReference,
            initialSlots = prefilledSlots,
            initialUseAsRoster = draft.isCampaignRosterMode || prefilledSlots.isEmpty(),
            onDismiss = { showCampaignBuilderDialog = false },
            onConfirm = ::applyCampaignBuildToDraft
        )
    }

    if (showTemplatesDialog) {
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Escolher Modelo de Esboço") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Selecione uma estrutura pronta ou monte uma campanha de vários dias com escala de ministrantes:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        onClick = {
                            showTemplatesDialog = false
                            showCampaignBuilderDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("outline_template_campaign_builder")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Campanha / Vários Dias com Escala",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "7 Sextas-feiras, 12 Dias de Plantio, Congresso, Jejum ou personalizado + nome de quem ministra em cada dia",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }

                    OutlineQuickTemplate.entries.forEach { template ->
                        Surface(
                            onClick = { applyQuickTemplate(template) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("outline_template_${template.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${template.title} (${template.durationMinutes}m)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = template.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showTemplatesDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Fechar")
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Action Strip with Wrap Support
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { showTemplatesDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_templates_dialog_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Modelos Prontos",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (isCampaignMode) {
                            showCampaignBuilderDialog = true
                        } else {
                            onUpdateDraft { st ->
                                val seededTopics = st.topics.mapIndexed { idx, t ->
                                    if (t.dayLabel.isBlank()) t.copy(dayLabel = "Dia ${idx + 1}") else t
                                }
                                st.copy(
                                    category = CampaignOutlineHelper.CATEGORY_CAMPAIGN,
                                    isCampaignRosterMode = true,
                                    topics = seededTopics
                                )
                            }
                            activeSection = EditorAccordionSection.TOPICS
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCampaignMode) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (isCampaignMode) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_campaign_roster_mode_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isCampaignMode) "Escala (${draft.topics.size}d)" else "Campanha / Escala",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCampaignMode) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCampaignMode) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    onClick = onOpenDeliveryHistory,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_delivery_history_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (draft.deliveryLogs.isEmpty()) "Onde preguei" else "Pregado (${draft.deliveryLogs.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    onClick = { expandAllSections = !expandAllSections },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_expand_all_outline_sections")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (expandAllSections) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (expandAllSections) "1 por vez" else "Abrir tudo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // CARD 1: IDENTIFICAÇÃO, TEXTO-BASE & TRADUÇÃO (Compact & Collapsible)
            val isMetaOpen = expandAllSections || activeSection == EditorAccordionSection.METADATA
            val metaSummary = buildString {
                append(draft.title.ifBlank { "Sem título definido" })
                if (draft.baseReference.isNotBlank()) append("  ·  ${draft.baseReference}")
                append("  ·  ${draft.category}")
            }
            CollapsibleOutlineSectionCard(
                stepBadge = "PASSO 1",
                title = "Título & Texto-Base",
                collapsedSummary = metaSummary,
                isExpanded = isMetaOpen,
                isFilled = draft.title.isNotBlank() || draft.baseReference.isNotBlank(),
                onToggleExpand = {
                    if (isMetaOpen && !expandAllSections) {
                        openSection(EditorAccordionSection.TOPICS)
                    } else {
                        openSection(EditorAccordionSection.METADATA)
                    }
                },
                testTag = "section_card_metadata"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                        label = { Text("Título da Mensagem / Estudo") },
                        placeholder = { Text("Ex: O Poder da Palavra de Deus") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("outline_title_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft.baseReference,
                            onValueChange = { v -> onUpdateDraft { it.copy(baseReference = v) } },
                            label = { Text("Texto-Base") },
                            placeholder = { Text("Ex: João 1:1–14") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isSplitScreen) {
                            OutlinedButton(
                                onClick = onOpenBibleForBaseRef,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("editor_pick_base_verse_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bíblia", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showExtraMetadataFields = !showExtraMetadataFields },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (showExtraMetadataFields) {
                                    "Ocultar Subtítulo, Categoria, Tempo e Versão ▲"
                                } else {
                                    "Mais opções (Subtítulo, Categoria, Tempo e Versão) ▼"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Button(
                            onClick = {
                                if (draft.showIntroSection) {
                                    openSection(EditorAccordionSection.INTRO)
                                } else {
                                    openSection(EditorAccordionSection.TOPICS)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Avançar →", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    AnimatedVisibility(visible = showExtraMetadataFields) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = draft.subtitle,
                                    onValueChange = { v -> onUpdateDraft { it.copy(subtitle = v) } },
                                    label = { Text("Subtítulo (opcional)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = draft.targetDurationText,
                                    onValueChange = { v ->
                                        val clean = v.filter { it.isDigit() }.take(3)
                                        onUpdateDraft { it.copy(targetDurationText = clean) }
                                    },
                                    label = { Text("Minutos") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }

                            Text(
                                text = "Estilo do Esboço:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(OutlineCategories) { cat ->
                                    FilterChip(
                                        selected = draft.category == cat,
                                        onClick = { onUpdateDraft { it.copy(category = cat) } },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            val ptTranslations = remember(translations) {
                                translations.filter { !it.isOriginal }.ifEmpty { translations }
                            }
                            if (ptTranslations.isNotEmpty()) {
                                Text(
                                    text = "Versão Bíblica Padrão (Púlpito e PDF):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(ptTranslations, key = { it.id }) { tr ->
                                        FilterChip(
                                            selected = draft.defaultTranslationId == tr.id,
                                            onClick = { onSelectDefaultTranslation(tr.id) },
                                            label = { Text(tr.shortName, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("outline_trans_${tr.id}")
                                        )
                                    }
                                }
                            }

                            if (seriesList.isNotEmpty()) {
                                Text(
                                    text = "Série de Sermões:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item(key = "series_none") {
                                        FilterChip(
                                            selected = draft.seriesId == null,
                                            onClick = { onUpdateDraft { it.copy(seriesId = null, seriesOrder = 0) } },
                                            label = { Text("Nenhuma", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    items(seriesList, key = { it.id }) { series ->
                                        FilterChip(
                                            selected = draft.seriesId == series.id,
                                            onClick = {
                                                onUpdateDraft {
                                                    it.copy(
                                                        seriesId = series.id,
                                                        seriesOrder = if (it.seriesId == series.id) it.seriesOrder else 0
                                                    )
                                                }
                                            },
                                            label = { Text(series.title, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CAIXINHA DE VERSÍCULOS (Compact Collapsible Tray - Deletable/Hidable)
            if (draft.showVerseTraySection) {
                val pendingCount = draft.trayItems.count { !it.isInserted }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(
                        1.dp,
                        if (pendingCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("outline_verse_tray_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { trayExpanded = !trayExpanded },
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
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
                                        Icons.Rounded.Inbox,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Caixinha de Versículos (${draft.trayItems.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (draft.trayItems.isEmpty()) {
                                                "Versículos guardados para colar com 1 toque."
                                            } else {
                                                "$pendingCount pendente(s) · Toque para abrir."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            onUpdateDraft { it.copy(showVerseTraySection = false) }
                                        },
                                        modifier = Modifier.testTag("delete_section_tray_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Excluir seção Caixinha de Versículos",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (trayExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (trayExpanded) "Recolher caixinha" else "Expandir caixinha",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (trayExpanded && draft.trayItems.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                draft.trayItems.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (item.isInserted) {
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (item.isInserted) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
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
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = item.referenceLabel,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    if (item.translationShortName.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.secondaryContainer
                                                        ) {
                                                            Text(
                                                                text = item.translationShortName,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    if (item.isInserted) {
                                                        Text(
                                                            text = "Inserido ✓",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { onRemoveTrayItem(item) }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Delete,
                                                        contentDescription = "Remover da caixinha",
                                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = item.verseText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val quickTargetLabel = when (val t = draft.insertTarget) {
                                                OutlineInsertTarget.INTRO -> "Introdução"
                                                OutlineInsertTarget.CONCLUSION -> "Conclusão"
                                                is OutlineInsertTarget.TOPIC -> "Tópico ${(t.index + 1).coerceAtMost(draft.topics.size.coerceAtLeast(1))}"
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onProjectReferenceToLumina(item.referenceLabel) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("tray_project_lumina_${item.id}")
                                                ) {
                                                    Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Projetar", style = MaterialTheme.typography.labelMedium)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        trayInsertTarget = draft.insertTarget
                                                        trayItemToInsert = item
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("tray_insert_btn_${item.id}")
                                                ) {
                                                    Text("Opções", style = MaterialTheme.typography.labelMedium)
                                                }
                                                Button(
                                                    onClick = {
                                                        onInsertTrayItem(item, draft.insertTarget, true)
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("tray_quick_insert_btn_${item.id}")
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Colar em $quickTargetLabel", style = MaterialTheme.typography.labelMedium)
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

            // Dialog to pick target section + Texto Completo vs Só Referência when inserting from Caixinha
            trayItemToInsert?.let { item ->
                AlertDialog(
                    onDismissRequest = { trayItemToInsert = null },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = { Text("Inserir ${item.referenceLabel}") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Escolha onde inserir e se deseja colar o texto completo ou apenas a referência (${item.translationShortName.ifBlank { "versão atual" }}):",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (draft.showIntroSection) {
                                    item {
                                        FilterChip(
                                            selected = trayInsertTarget is OutlineInsertTarget.INTRO,
                                            onClick = { trayInsertTarget = OutlineInsertTarget.INTRO },
                                            label = { Text("Introdução", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                items(draft.topics.size, key = { idx -> draft.topics[idx].localKey }) { idx ->
                                    FilterChip(
                                        selected = trayInsertTarget == OutlineInsertTarget.TOPIC(idx),
                                        onClick = { trayInsertTarget = OutlineInsertTarget.TOPIC(idx) },
                                        label = { Text("Tópico ${idx + 1}", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                if (draft.showConclusionSection) {
                                    item {
                                        FilterChip(
                                            selected = trayInsertTarget is OutlineInsertTarget.CONCLUSION,
                                            onClick = { trayInsertTarget = OutlineInsertTarget.CONCLUSION },
                                            label = { Text("Conclusão", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    onInsertTrayItem(item, trayInsertTarget, true)
                                    trayItemToInsert = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tray_confirm_full_text")
                            ) {
                                Text("Inserir Texto + Referência")
                            }
                            OutlinedButton(
                                onClick = {
                                    onInsertTrayItem(item, trayInsertTarget, false)
                                    trayItemToInsert = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tray_confirm_ref_only")
                            ) {
                                Text("Inserir Só a Referência")
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { trayItemToInsert = null }) { Text("Cancelar") }
                    }
                )
            }

            // CARD 2: INTRODUÇÃO DA MENSAGEM (Collapsible & Deletable)
            if (draft.showIntroSection) {
                val isIntroOpen = expandAllSections || activeSection == EditorAccordionSection.INTRO
                val introPlain = RichTextEngine.stripMarkupForPlainText(draft.introductionRich)
                CollapsibleOutlineSectionCard(
                    stepBadge = "PASSO 2 · INÍCIO",
                    title = "Introdução da Mensagem",
                    collapsedSummary = introPlain.ifBlank { "Contexto inicial, gancho e ideia central da mensagem" },
                    isExpanded = isIntroOpen,
                    isFilled = draft.introductionRich.isNotBlank(),
                    actionLabel = "+ Versículo",
                    onActionClick = {
                        openSection(EditorAccordionSection.INTRO)
                        onRequestInsertVerse(OutlineInsertTarget.INTRO)
                    },
                    onDeleteSection = {
                        introField = TextFieldValue("")
                        onUpdateDraft {
                            it.copy(
                                introductionRich = "",
                                showIntroSection = false,
                                insertTarget = if (it.topics.isNotEmpty()) OutlineInsertTarget.TOPIC(0) else OutlineInsertTarget.CONCLUSION
                            )
                        }
                        if (activeSection == EditorAccordionSection.INTRO) {
                            activeSection = EditorAccordionSection.TOPICS
                        }
                    },
                    onToggleExpand = {
                        if (isIntroOpen && !expandAllSections) {
                            openSection(EditorAccordionSection.TOPICS)
                        } else {
                            openSection(EditorAccordionSection.INTRO)
                        }
                    },
                    testTag = "section_card_intro"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RichTextEditorCard(
                            label = "Texto da Introdução",
                            value = introField,
                            onValueChange = { next ->
                                introField = next
                                onUpdateDraft { it.copy(introductionRich = next.text, insertTarget = OutlineInsertTarget.INTRO) }
                            },
                            placeholder = "Apresente o contexto da passagem, o tema e a ideia principal...",
                            minHeightDp = 125,
                            testTagPrefix = "intro_editor",
                            showInlineToolbar = false,
                            externalPreviewMode = unifiedPreviewMode,
                            onFocused = {
                                activeSection = EditorAccordionSection.INTRO
                                onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.INTRO) }
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val firstTopicPreview = draft.topics.firstOrNull()?.title.orEmpty()
                                    onProjectSlideToLumina(
                                        "point",
                                        "Introdução",
                                        "Introdução",
                                        draft.introductionRich,
                                        firstTopicPreview
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("intro_project_slide_button")
                            ) {
                                Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Projetar este slide agora", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { openSection(EditorAccordionSection.TOPICS) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Ir para Tópicos →", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // CAMPAIGN ROSTER OVERVIEW CARD (when multi-day campaign / roster mode is active)
            if (isCampaignMode && draft.topics.isNotEmpty()) {
                CampaignRosterOverviewCard(
                    topics = draft.topics,
                    onJumpToDay = { dayIdx ->
                        activeTopicIndex = dayIdx
                        activeSection = EditorAccordionSection.TOPICS
                        onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.TOPIC(dayIdx)) }
                    },
                    onEditFullRoster = { showCampaignBuilderDialog = true },
                    onAddNextDay = {
                        val newIdx = draft.topics.size
                        onUpdateDraft { st ->
                            val nextKey = (st.topics.maxOfOrNull { it.localKey } ?: 0L) + 1L
                            val suggestedDayLabel = CampaignOutlineHelper.suggestNextDayLabel(
                                existingLabels = st.topics.map { it.dayLabel },
                                nextIndexOneBased = st.topics.size + 1
                            )
                            val newList = st.topics + OutlineTopicDraft(
                                localKey = nextKey,
                                title = "",
                                bodyRich = "",
                                linkedReferences = "",
                                strongRefs = "",
                                dayLabel = suggestedDayLabel
                            )
                            st.copy(
                                isCampaignRosterMode = true,
                                topics = newList,
                                insertTarget = OutlineInsertTarget.TOPIC(newList.lastIndex)
                            )
                        }
                        activeTopicIndex = newIdx
                        activeSection = EditorAccordionSection.TOPICS
                    }
                )
            }

            // CARD 3: TÓPICOS DO DESENVOLVIMENTO / DIAS DA CAMPANHA (Collapsible + Per-Topic Accordion + Deletable)
            if (draft.topics.isNotEmpty()) {
                val isTopicsOpen = expandAllSections || activeSection == EditorAccordionSection.TOPICS
                val filledTopicsCount = draft.topics.count {
                    it.title.isNotBlank() || it.bodyRich.isNotBlank() || it.ministerName.isNotBlank()
                }
                val assignedRosterCount = draft.topics.count { it.ministerName.isNotBlank() }
                val topicsSummary = if (isCampaignMode) {
                    "${draft.topics.size} dia(s) · $assignedRosterCount na escala · $filledTopicsCount preenchido(s)"
                } else {
                    "${draft.topics.size} tópico(s) · $filledTopicsCount preenchido(s)"
                }
                CollapsibleOutlineSectionCard(
                    stepBadge = if (isCampaignMode) "PASSO 3 · ESCALA & DIAS" else "PASSO 3 · MEIO",
                    title = if (isCampaignMode) {
                        "Dias da Campanha (${draft.topics.size})"
                    } else {
                        "Tópicos da Mensagem (${draft.topics.size})"
                    },
                    collapsedSummary = topicsSummary,
                    isExpanded = isTopicsOpen,
                    isFilled = filledTopicsCount > 0,
                    onDeleteSection = {
                        onUpdateDraft {
                            it.copy(
                                topics = emptyList(),
                                insertTarget = if (it.showIntroSection) OutlineInsertTarget.INTRO else OutlineInsertTarget.CONCLUSION
                            )
                        }
                    },
                    onToggleExpand = {
                        if (isTopicsOpen && !expandAllSections) {
                            openSection(EditorAccordionSection.CONCLUSION)
                        } else {
                            openSection(EditorAccordionSection.TOPICS)
                        }
                    },
                    testTag = "section_card_topics"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        draft.topics.forEachIndexed { index, topic ->
                            val isTopicExpanded = expandAllSections || activeTopicIndex == index || draft.topics.size == 1
                            EditableTopicCard(
                                index = index,
                                totalCount = draft.topics.size,
                                topic = topic,
                                booksById = booksById,
                                translationsById = translationsById,
                                isExpanded = isTopicExpanded,
                                isSplitScreen = isSplitScreen,
                                isCitationTarget = draft.insertTarget == OutlineInsertTarget.TOPIC(index),
                                externalPreviewMode = unifiedPreviewMode,
                                isCampaignRosterMode = isCampaignMode,
                                knownMinisters = knownMinisters,
                                onExpandTopic = {
                                    activeTopicIndex = index
                                    activeSection = EditorAccordionSection.TOPICS
                                    onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.TOPIC(index)) }
                                },
                                onFocusedBody = { currentFieldValue ->
                                    activeTopicIndex = index
                                    activeSection = EditorAccordionSection.TOPICS
                                    activeTopicSelection = index to currentFieldValue
                                    onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.TOPIC(index)) }
                                },
                                onBodyFieldChanged = { nextFieldValue ->
                                    activeTopicSelection = index to nextFieldValue
                                },
                                onRequestInsertVerse = {
                                    activeTopicIndex = index
                                    onRequestInsertVerse(OutlineInsertTarget.TOPIC(index))
                                },
                                onMoveUp = {
                                    if (index > 0) {
                                        onUpdateDraft { st ->
                                            val list = st.topics.toMutableList()
                                            val moved = list.removeAt(index)
                                            list.add(index - 1, moved)
                                            st.copy(topics = list)
                                        }
                                        activeTopicIndex = index - 1
                                    }
                                },
                                onMoveDown = {
                                    if (index < draft.topics.lastIndex) {
                                        onUpdateDraft { st ->
                                            val list = st.topics.toMutableList()
                                            val moved = list.removeAt(index)
                                            list.add(index + 1, moved)
                                            st.copy(topics = list)
                                        }
                                        activeTopicIndex = index + 1
                                    }
                                },
                                onRemove = {
                                    onUpdateDraft { st ->
                                        val list = st.topics.toMutableList().apply { removeAt(index) }
                                        val nextTarget = if (list.isNotEmpty()) {
                                            OutlineInsertTarget.TOPIC((index - 1).coerceAtLeast(0))
                                        } else if (st.showIntroSection) {
                                            OutlineInsertTarget.INTRO
                                        } else {
                                            OutlineInsertTarget.CONCLUSION
                                        }
                                        st.copy(topics = list, insertTarget = nextTarget)
                                    }
                                    activeTopicIndex = (index - 1).coerceAtLeast(0)
                                },
                                onChangeTopic = { updated ->
                                    onUpdateDraft { st ->
                                        val list = st.topics.toMutableList()
                                        if (index in list.indices) {
                                            list[index] = updated
                                        }
                                        st.copy(topics = list, insertTarget = OutlineInsertTarget.TOPIC(index))
                                    }
                                },
                                onProjectSlide = {
                                    val nextTopic = draft.topics.getOrNull(index + 1)
                                    val nextTitle = nextTopic?.let { nt ->
                                        listOf(nt.dayLabel.trim(), nt.title.trim()).filter { it.isNotBlank() }.joinToString(" · ")
                                    } ?: if (draft.showConclusionSection) "Conclusão" else ""
                                    val slideLabel = topic.dayLabel.trim().ifBlank {
                                        "Ponto ${String.format(Locale.ROOT, "%02d", index + 1)}"
                                    }
                                    val stageInfo = buildList {
                                        if (topic.scheduledDateLabel.isNotBlank()) add("Data: ${topic.scheduledDateLabel.trim()}")
                                        if (topic.ministerName.isNotBlank()) add("Ministrante: ${topic.ministerName.trim()}")
                                        if (nextTitle.isNotBlank()) add("Próximo: $nextTitle")
                                    }.joinToString(" | ")
                                    onProjectSlideToLumina(
                                        "point",
                                        slideLabel,
                                        topic.title.ifBlank { slideLabel },
                                        topic.bodyRich,
                                        stageInfo
                                    )
                                },
                                onProjectReference = onProjectReferenceToLumina
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val newIdx = draft.topics.size
                                    onUpdateDraft { st ->
                                        val nextKey = (st.topics.maxOfOrNull { it.localKey } ?: 0L) + 1L
                                        val suggestedDayLabel = if (isCampaignMode) {
                                            CampaignOutlineHelper.suggestNextDayLabel(
                                                existingLabels = st.topics.map { it.dayLabel },
                                                nextIndexOneBased = st.topics.size + 1
                                            )
                                        } else {
                                            ""
                                        }
                                        val newList = st.topics + OutlineTopicDraft(
                                            localKey = nextKey,
                                            title = "",
                                            bodyRich = "",
                                            linkedReferences = "",
                                            strongRefs = "",
                                            dayLabel = suggestedDayLabel
                                        )
                                        st.copy(topics = newList, insertTarget = OutlineInsertTarget.TOPIC(newList.lastIndex))
                                    }
                                    activeTopicIndex = newIdx
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("add_topic_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isCampaignMode) "Novo Dia" else "Novo Tópico")
                            }

                            if (draft.showConclusionSection) {
                                Button(
                                    onClick = { openSection(EditorAccordionSection.CONCLUSION) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Ir para Conclusão →", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // CARD 4: CONCLUSÃO E APLICAÇÃO (Collapsible & Deletable)
            if (draft.showConclusionSection) {
                val isConclusionOpen = expandAllSections || activeSection == EditorAccordionSection.CONCLUSION
                val conclusionPlain = RichTextEngine.stripMarkupForPlainText(draft.conclusionRich)
                CollapsibleOutlineSectionCard(
                    stepBadge = "PASSO 4 · FIM",
                    title = "Conclusão e Aplicação",
                    collapsedSummary = conclusionPlain.ifBlank { "Fechamento da mensagem, apelo prático e oração" },
                    isExpanded = isConclusionOpen,
                    isFilled = draft.conclusionRich.isNotBlank(),
                    actionLabel = "+ Versículo",
                    onActionClick = {
                        openSection(EditorAccordionSection.CONCLUSION)
                        onRequestInsertVerse(OutlineInsertTarget.CONCLUSION)
                    },
                    onDeleteSection = {
                        conclusionField = TextFieldValue("")
                        onUpdateDraft {
                            it.copy(
                                conclusionRich = "",
                                showConclusionSection = false,
                                insertTarget = if (it.topics.isNotEmpty()) OutlineInsertTarget.TOPIC(0) else OutlineInsertTarget.INTRO
                            )
                        }
                        if (activeSection == EditorAccordionSection.CONCLUSION) {
                            activeSection = EditorAccordionSection.TOPICS
                        }
                    },
                    onToggleExpand = {
                        if (isConclusionOpen && !expandAllSections) {
                            openSection(EditorAccordionSection.TOPICS)
                        } else {
                            openSection(EditorAccordionSection.CONCLUSION)
                        }
                    },
                    testTag = "section_card_conclusion"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RichTextEditorCard(
                            label = "Texto da Conclusão",
                            value = conclusionField,
                            onValueChange = { next ->
                                conclusionField = next
                                onUpdateDraft { it.copy(conclusionRich = next.text, insertTarget = OutlineInsertTarget.CONCLUSION) }
                            },
                            placeholder = "Resuma o ensino principal e deixe uma aplicação prática para os ouvintes...",
                            minHeightDp = 120,
                            testTagPrefix = "conclusion_editor",
                            showInlineToolbar = false,
                            externalPreviewMode = unifiedPreviewMode,
                            onFocused = {
                                activeSection = EditorAccordionSection.CONCLUSION
                                onUpdateDraft { it.copy(insertTarget = OutlineInsertTarget.CONCLUSION) }
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onProjectSlideToLumina(
                                        "point",
                                        "Conclusão",
                                        "Conclusão e Aplicação",
                                        draft.conclusionRich,
                                        ""
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("conclusion_project_slide_button")
                            ) {
                                Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Projetar este slide agora", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Restoration / Add Section Bar (if user deleted Intro, Topics, Conclusion, or Tray, or wants to add a Topic)
            if (!draft.showIntroSection || draft.topics.isEmpty() || !draft.showConclusionSection || !draft.showVerseTraySection) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!draft.showIntroSection) {
                        OutlinedButton(
                            onClick = {
                                onUpdateDraft { it.copy(showIntroSection = true, insertTarget = OutlineInsertTarget.INTRO) }
                                activeSection = EditorAccordionSection.INTRO
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("restore_intro_section_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adicionar Introdução", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (draft.topics.isEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onUpdateDraft { st ->
                                    val newList = listOf(
                                        OutlineTopicDraft(
                                            localKey = System.nanoTime(),
                                            title = "",
                                            bodyRich = "",
                                            linkedReferences = "",
                                            strongRefs = ""
                                        )
                                    )
                                    st.copy(topics = newList, insertTarget = OutlineInsertTarget.TOPIC(0))
                                }
                                activeTopicIndex = 0
                                activeSection = EditorAccordionSection.TOPICS
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("restore_topics_section_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adicionar Tópicos", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (!draft.showConclusionSection) {
                        OutlinedButton(
                            onClick = {
                                onUpdateDraft { it.copy(showConclusionSection = true, insertTarget = OutlineInsertTarget.CONCLUSION) }
                                activeSection = EditorAccordionSection.CONCLUSION
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("restore_conclusion_section_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adicionar Conclusão", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (!draft.showVerseTraySection) {
                        OutlinedButton(
                            onClick = {
                                onUpdateDraft { it.copy(showVerseTraySection = true) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("restore_tray_section_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mostrar Caixinha", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Lumina Worship Direct Send Bar inside Outline Editor
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Projeção no Lumina Worship",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Dica: linhas com \"[Palco]\" ou \"Notas do Pregador:\" vão apenas para a Tela de Palco e ficam ocultas para a igreja.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onSendOutlineToLumina(false) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("editor_send_lumina_outline_btn")
                        ) {
                            Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enviar esboço para o Lumina", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = { onSendOutlineToLumina(true) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("editor_send_lumina_project_now_btn")
                        ) {
                            Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enviar e projetar capa agora", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Single Pinned Formatting Toolbar at the bottom when writing in Introduction, Topics, or Conclusion
        val showFormattingBar = expandAllSections || activeSection != EditorAccordionSection.METADATA
        if (showFormattingBar) {
            val activeLabel = when (val target = draft.insertTarget) {
                OutlineInsertTarget.INTRO -> "Introdução"
                OutlineInsertTarget.CONCLUSION -> "Conclusão"
                is OutlineInsertTarget.TOPIC -> "Tópico ${target.index + 1}"
            }
            UnifiedRichTextFormattingBar(
                activeTargetLabel = activeLabel,
                isPreviewMode = unifiedPreviewMode,
                onTogglePreviewMode = { unifiedPreviewMode = !unifiedPreviewMode },
                onApplyFormat = { action ->
                    when (val target = draft.insertTarget) {
                        OutlineInsertTarget.INTRO -> {
                            val formatted = RichTextEngine.applyFormat(introField, action)
                            introField = formatted
                            onUpdateDraft { it.copy(introductionRich = formatted.text) }
                        }
                        OutlineInsertTarget.CONCLUSION -> {
                            val formatted = RichTextEngine.applyFormat(conclusionField, action)
                            conclusionField = formatted
                            onUpdateDraft { it.copy(conclusionRich = formatted.text) }
                        }
                        is OutlineInsertTarget.TOPIC -> {
                            val idx = target.index.coerceIn(0, (draft.topics.size - 1).coerceAtLeast(0))
                            val topic = draft.topics.getOrNull(idx) ?: return@UnifiedRichTextFormattingBar
                            val currentVal = activeTopicSelection?.takeIf { it.first == idx }?.second
                                ?: TextFieldValue(topic.bodyRich, TextRange(topic.bodyRich.length))
                            val formatted = RichTextEngine.applyFormat(currentVal, action)
                            activeTopicSelection = idx to formatted
                            onUpdateDraft { st ->
                                val list = st.topics.toMutableList()
                                if (idx in list.indices) {
                                    list[idx] = list[idx].copy(bodyRich = formatted.text)
                                }
                                st.copy(topics = list)
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun CollapsibleOutlineSectionCard(
    stepBadge: String,
    title: String,
    collapsedSummary: String,
    isExpanded: Boolean,
    isFilled: Boolean,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onDeleteSection: (() -> Unit)? = null,
    onToggleExpand: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onToggleExpand,
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isExpanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = stepBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (isFilled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "✓ Preenchido",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onActionClick != null && actionLabel != null) {
                                Surface(
                                    onClick = onActionClick,
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = actionLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            if (onDeleteSection != null) {
                                IconButton(
                                    onClick = onDeleteSection,
                                    modifier = Modifier.testTag("${testTag}_delete_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Excluir seção $title",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Recolher seção" else "Expandir seção",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!isExpanded) {
                        Text(
                            text = collapsedSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableTopicCard(
    index: Int,
    totalCount: Int,
    topic: OutlineTopicDraft,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>,
    isExpanded: Boolean,
    isSplitScreen: Boolean,
    isCitationTarget: Boolean,
    externalPreviewMode: Boolean,
    isCampaignRosterMode: Boolean = false,
    knownMinisters: List<String> = emptyList(),
    onExpandTopic: () -> Unit,
    onFocusedBody: (TextFieldValue) -> Unit,
    onBodyFieldChanged: (TextFieldValue) -> Unit,
    onRequestInsertVerse: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onChangeTopic: (OutlineTopicDraft) -> Unit,
    onProjectSlide: () -> Unit = {},
    onProjectReference: (String) -> Unit = {}
) {
    var bodyField by remember(topic.localKey) { mutableStateOf(TextFieldValue(topic.bodyRich)) }
    var showAddStrongDialog by remember { mutableStateOf(false) }
    var newStrongInput by remember { mutableStateOf("") }

    LaunchedEffect(topic.bodyRich) {
        if (bodyField.text != topic.bodyRich) {
            bodyField = TextFieldValue(topic.bodyRich, TextRange(topic.bodyRich.length))
        }
    }

    val referenceCodes = remember(topic.linkedReferences) {
        topic.linkedReferences.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val strongCodes = remember(topic.strongRefs) {
        topic.strongRefs.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }
    }

    if (showAddStrongDialog) {
        AlertDialog(
            onDismissRequest = { showAddStrongDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Vincular Código Strong ao Tópico ${index + 1}") },
            text = {
                OutlinedTextField(
                    value = newStrongInput,
                    onValueChange = { newStrongInput = it.uppercase().trim() },
                    label = { Text("Código Strong (ex: G3056 ou H0571)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newStrongInput.trim().uppercase()
                        if (clean.isNotEmpty()) {
                            val updated = (strongCodes + clean).distinct().joinToString(",")
                            onChangeTopic(topic.copy(strongRefs = updated))
                        }
                        newStrongInput = ""
                        showAddStrongDialog = false
                    }
                ) {
                    Text("Adicionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStrongDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (isCitationTarget && isExpanded) 1.5.dp else 1.dp,
            color = if (isCitationTarget && isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Topic Header (tap to expand/collapse)
            Surface(
                onClick = onExpandTopic,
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val showRosterFields = isCampaignRosterMode ||
                            topic.dayLabel.isNotBlank() ||
                            topic.ministerName.isNotBlank() ||
                            topic.scheduledDateLabel.isNotBlank()
                        val headerTitle = if (showRosterFields) {
                            topic.dayLabel.trim().ifBlank { "Dia ${index + 1}" }
                        } else {
                            "Tópico ${index + 1}"
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            if (topic.scheduledDateLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = topic.scheduledDateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = ScholarMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (topic.ministerName.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = topic.ministerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (referenceCodes.isNotEmpty() || strongCodes.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${referenceCodes.size + strongCodes.size} ref(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (!isExpanded) {
                            val summaryText = topic.title.ifBlank {
                                RichTextEngine.stripMarkupForPlainText(topic.bodyRich).ifBlank {
                                    if (showRosterFields) "Toque para editar escala e tema deste dia..." else "Toque para escrever este tópico..."
                                }
                            }
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = onRequestInsertVerse,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("topic_insert_verse_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isSplitScreen && isCitationTarget) "Ativo" else "+ Versículo",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        if (totalCount > 1) {
                            IconButton(onClick = onMoveUp, enabled = index > 0) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Mover tópico para cima", modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Mover tópico para baixo", modifier = Modifier.size(15.dp))
                            }
                        }
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("delete_topic_btn_$index")
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Excluir tópico ${index + 1}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                val showRosterFields = isCampaignRosterMode ||
                    topic.dayLabel.isNotBlank() ||
                    topic.ministerName.isNotBlank() ||
                    topic.scheduledDateLabel.isNotBlank()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showRosterFields) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = topic.dayLabel,
                                        onValueChange = { onChangeTopic(topic.copy(dayLabel = it)) },
                                        label = { Text("Dia / Rótulo") },
                                        placeholder = { Text("Ex: 1ª Sexta-feira / Dia 01") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .testTag("topic_day_label_$index")
                                    )
                                    OutlinedTextField(
                                        value = topic.scheduledDateLabel,
                                        onValueChange = { onChangeTopic(topic.copy(scheduledDateLabel = it)) },
                                        label = { Text("Data / Horário") },
                                        placeholder = { Text("Sex 05/06 · 19h30") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("topic_date_label_$index")
                                    )
                                }
                                OutlinedTextField(
                                    value = topic.ministerName,
                                    onValueChange = { onChangeTopic(topic.copy(ministerName = it)) },
                                    label = { Text("Quem vai ministrar") },
                                    placeholder = { Text("Nome do pregador / ministrante deste dia") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("topic_minister_input_$index")
                                )
                                if (knownMinisters.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        knownMinisters.forEach { preacher ->
                                            FilterChip(
                                                selected = topic.ministerName.trim().equals(preacher, ignoreCase = true),
                                                onClick = { onChangeTopic(topic.copy(ministerName = preacher)) },
                                                label = { Text(preacher, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = topic.title,
                        onValueChange = { onChangeTopic(topic.copy(title = it)) },
                        label = {
                            Text(if (showRosterFields) "Tema do Dia ${index + 1}" else "Título do Tópico ${index + 1}")
                        },
                        placeholder = {
                            Text(if (showRosterFields) "Ex: A Fé que Move Montanhas" else "Ex: O Sentido Original da Palavra...")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    RichTextEditorCard(
                        label = "Conteúdo e Subtópicos",
                        value = bodyField,
                        onValueChange = { next ->
                            bodyField = next
                            onBodyFieldChanged(next)
                            onChangeTopic(topic.copy(bodyRich = next.text))
                        },
                        placeholder = "Escreva a explicação do tópico, exemplos e citações...",
                        minHeightDp = 115,
                        testTagPrefix = "topic_${index}_editor",
                        showInlineToolbar = false,
                        externalPreviewMode = externalPreviewMode,
                        onFocused = { onFocusedBody(bodyField) }
                    )

                    // Human-Readable Linked Bible References & Strong Chips (No raw "43:1:1" technical codes!)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Versículos e Termos Strong vinculados ao tópico (clicáveis no Modo Púlpito):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            referenceCodes.forEach { rawCode ->
                                val humanLabel = formatHumanReferenceLabel(rawCode, booksById, translationsById)
                                Surface(
                                    onClick = {
                                        val nextRefs = referenceCodes.filterNot { it == rawCode }.joinToString(";")
                                        onChangeTopic(topic.copy(linkedReferences = nextRefs))
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = humanLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remover referência $humanLabel",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }

                            strongCodes.forEach { sCode ->
                                Surface(
                                    onClick = {
                                        val nextStrongs = strongCodes.filterNot { it == sCode }.joinToString(",")
                                        onChangeTopic(topic.copy(strongRefs = nextStrongs))
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Strong $sCode",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remover Strong $sCode",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { showAddStrongDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Strong",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (referenceCodes.isNotEmpty()) {
                                val firstCleanRef = formatHumanReferenceLabel(referenceCodes.first(), booksById, emptyMap())
                                TextButton(
                                    onClick = { onProjectReference(firstCleanRef) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("topic_${index}_project_first_ref_btn")
                                ) {
                                    Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Projetar $firstCleanRef", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            FilledTonalButton(
                                onClick = onProjectSlide,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("topic_${index}_project_slide_button")
                            ) {
                                Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Projetar este slide agora", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatHumanReferenceLabel(
    rawCode: String,
    booksById: Map<Int, BibleBook>,
    translationsById: Map<String, BibleTranslation>
): String {
    val parsed = LexicalDiffEngine.parseOutlineReference(rawCode) ?: return rawCode
    val bookName = booksById[parsed.bookId]?.name ?: "Livro ${parsed.bookId}"
    val trShort = parsed.translationId?.let { translationsById[it]?.shortName ?: it }
    return if (!trShort.isNullOrBlank()) {
        "$bookName ${parsed.chapter}:${parsed.verse} ($trShort)"
    } else {
        "$bookName ${parsed.chapter}:${parsed.verse}"
    }
}

@Composable
private fun LiveBibleReferencePane(
    biblePane: EditorBiblePaneState,
    draft: OutlineEditorDraftState,
    books: List<BibleBook>,
    translations: List<BibleTranslation>,
    onSelectInsertTarget: (OutlineInsertTarget) -> Unit,
    onChangeBibleChapter: (String, Int, Int) -> Unit,
    onSearchBibleVerses: (String) -> Unit,
    onInsertVerseCitation: (BibleVerse, Boolean) -> Unit,
    onInsertMultipleVerses: (List<BibleVerse>, Boolean) -> Unit,
    onAddVersesToTray: (List<BibleVerse>) -> Unit,
    onSetBaseReference: (List<BibleVerse>) -> Unit,
    onProjectReferenceToLumina: (String) -> Unit = {}
) {
    val booksById = remember(books) { books.associateBy { it.id } }
    val currentBook = booksById[biblePane.bookId]
    val currentTrans = translations.firstOrNull { it.id == biblePane.translationId }
    val isRtl = currentTrans?.language == "he"
    val loadedBookIds = biblePane.availableChaptersByBook.keys

    var showPassagePickerSheet by remember { mutableStateOf(false) }
    var selectedVerses by remember(biblePane.translationId) { mutableStateOf<Map<String, BibleVerse>>(emptyMap()) }
    var pendingBiblePaneScroll by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    val biblePaneListState = rememberLazyListState()

    val loadedChapters = biblePane.availableChaptersByBook[biblePane.bookId].orEmpty().sorted()
        .ifEmpty { (1..(currentBook?.chapterCount ?: 1)).toList() }
    val isSearching = biblePane.searchQuery.trim().length >= 2
    val displayedVerses = if (isSearching) biblePane.searchResults else biblePane.verses
    val targetLabel = when (val t = draft.insertTarget) {
        OutlineInsertTarget.INTRO -> "Introdução"
        OutlineInsertTarget.CONCLUSION -> "Conclusão"
        is OutlineInsertTarget.TOPIC -> "Tópico ${t.index + 1}"
    }

    LaunchedEffect(isSearching, biblePane.bookId, biblePane.chapter, displayedVerses, pendingBiblePaneScroll) {
        val pending = pendingBiblePaneScroll ?: return@LaunchedEffect
        if (isSearching || biblePane.bookId != pending.first || biblePane.chapter != pending.second) {
            return@LaunchedEffect
        }
        val firstV = displayedVerses.firstOrNull() ?: return@LaunchedEffect
        if (firstV.bookId != pending.first || firstV.chapter != pending.second) {
            return@LaunchedEffect
        }
        val targetIdx = displayedVerses.indexOfFirst { it.verse == pending.third }
        if (targetIdx >= 0) {
            biblePaneListState.animateScrollToItem(targetIdx)
        }
        pendingBiblePaneScroll = null
    }

    if (showPassagePickerSheet && books.isNotEmpty()) {
        BookChapterVersePickerSheet(
            books = books,
            currentBookId = biblePane.bookId,
            currentChapter = biblePane.chapter,
            completedChaptersSet = emptySet(),
            onDismiss = { showPassagePickerSheet = false },
            onSelectPassage = { bId, ch, v ->
                showPassagePickerSheet = false
                pendingBiblePaneScroll = v?.takeIf { it > 0 }?.let { Triple(bId, ch, it) }
                onChangeBibleChapter(biblePane.translationId, bId, ch)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Inserir Versículos da Bíblia",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Surface(
                onClick = { showPassagePickerSheet = true },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("editor_open_book_picker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${currentBook?.name ?: "João"} ${biblePane.chapter} · Trocar Livro/Cap.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Destination Target Selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = draft.insertTarget is OutlineInsertTarget.INTRO,
                    onClick = { onSelectInsertTarget(OutlineInsertTarget.INTRO) },
                    label = { Text("Introdução", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            items(draft.topics.size, key = { idx -> draft.topics[idx].localKey }) { idx ->
                FilterChip(
                    selected = draft.insertTarget == OutlineInsertTarget.TOPIC(idx),
                    onClick = { onSelectInsertTarget(OutlineInsertTarget.TOPIC(idx)) },
                    label = { Text("Tópico ${idx + 1}", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            item {
                FilterChip(
                    selected = draft.insertTarget is OutlineInsertTarget.CONCLUSION,
                    onClick = { onSelectInsertTarget(OutlineInsertTarget.CONCLUSION) },
                    label = { Text("Conclusão", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        // Direct Search Field (supports reference like "João 3:16" OR keyword like "graça")
        OutlinedTextField(
            value = biblePane.searchQuery,
            onValueChange = onSearchBibleVerses,
            placeholder = { Text("Buscar por ref. (João 3:16) ou palavra...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (biblePane.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchBibleVerses("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Limpar busca", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_bible_search_input")
        )

        // Translation Switcher Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(translations.filter { !it.isOriginal }.ifEmpty { translations }, key = { it.id }) { tr ->
                FilterChip(
                    selected = tr.id == biblePane.translationId,
                    onClick = {
                        onChangeBibleChapter(tr.id, biblePane.bookId, biblePane.chapter)
                        if (biblePane.searchQuery.trim().length >= 2) {
                            onSearchBibleVerses(biblePane.searchQuery)
                        }
                    },
                    label = { Text(tr.shortName, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (!isSearching) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showPassagePickerSheet = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Text(
                        text = "66 Livros (${currentBook?.abbreviation ?: "Jo"}) ▾",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                if (loadedChapters.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(loadedChapters) { ch ->
                            val selected = ch == biblePane.chapter
                            Surface(
                                onClick = { onChangeBibleChapter(biblePane.translationId, biblePane.bookId, ch) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Cap. $ch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (displayedVerses.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSearching) {
                        "Nenhum versículo encontrado para \"${biblePane.searchQuery}\" em ${currentTrans?.shortName ?: "versão atual"}."
                    } else {
                        "Escolha um livro e capítulo acima ou busque uma referência para inserir diretamente no esboço."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                text = "Toque nos versículos para selecionar vários ou use \"Texto\" / \"Só Ref.\" para inserir em $targetLabel.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(
                state = biblePaneListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(displayedVerses, key = { "${it.translationId}_${it.bookId}_${it.chapter}_${it.verse}" }) { verse ->
                    val vKey = "${verse.bookId}:${verse.chapter}:${verse.verse}"
                    val isChecked = vKey in selectedVerses
                    val vBook = booksById[verse.bookId]
                    Surface(
                        onClick = {
                            selectedVerses = if (isChecked) {
                                selectedVerses - vKey
                            } else {
                                selectedVerses + (vKey to verse)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isChecked) 1.5.dp else 1.dp,
                            color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selecionado",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "${vBook?.name ?: currentBook?.name ?: ""} ${verse.chapter}:${verse.verse}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        onClick = {
                                            val refStr = "${vBook?.name ?: currentBook?.name ?: ""} ${verse.chapter}:${verse.verse}".trim()
                                            if (refStr.isNotBlank()) onProjectReferenceToLumina(refStr)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("editor_project_verse_btn_${verse.verse}")
                                    ) {
                                        Text(
                                            text = "Projetar",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { onAddVersesToTray(listOf(verse)) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("tray_verse_btn_${verse.verse}")
                                    ) {
                                        Text(
                                            text = "+ Caixinha",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { onInsertVerseCitation(verse, true) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("cite_verse_btn_${verse.verse}")
                                    ) {
                                        Text(
                                            text = "Texto",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { onInsertVerseCitation(verse, false) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("ref_only_verse_btn_${verse.verse}")
                                    ) {
                                        Text(
                                            text = "Só Ref.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                Text(
                                    text = verse.text,
                                    fontFamily = if (isRtl) MaterialTheme.typography.bodyLarge.fontFamily else EditorialSerifFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 21.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Multi-Verse Insertion Bar inside the Bible Picker
        if (selectedVerses.isNotEmpty()) {
            val orderedSelection = selectedVerses.values.sortedWith(compareBy({ it.bookId }, { it.chapter }, { it.verse }))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${orderedSelection.size} versículo(s) selecionado(s)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            onClick = { selectedVerses = emptyMap() },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = "Limpar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                onAddVersesToTray(orderedSelection)
                                selectedVerses = emptyMap()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_tray_selected_verses_btn")
                        ) {
                            Text("Caixinha", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                onInsertMultipleVerses(orderedSelection, true)
                                selectedVerses = emptyMap()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_insert_selected_verses_btn")
                        ) {
                            Text("Texto", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                onInsertMultipleVerses(orderedSelection, false)
                                selectedVerses = emptyMap()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_insert_ref_only_btn")
                        ) {
                            Text("Só Ref.", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onSetBaseReference(orderedSelection)
                            selectedVerses = emptyMap()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_set_base_ref_btn")
                    ) {
                        Text("Definir como Texto-Base", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun SermonDeliveryHistoryDialog(
    outlineTitle: String,
    logs: List<SermonDeliveryLog>,
    onAddLog: (String, String, String, String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val todayFormatted = remember {
        java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())
    }
    var churchInput by remember { mutableStateOf("") }
    var cityInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(todayFormatted) }
    var reflectionInput by remember { mutableStateOf("") }
    var isAddingNew by remember(logs.size) { mutableStateOf(logs.isEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Histórico de Pregações",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = outlineTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (logs.isEmpty()) "Nenhuma pregação registrada" else "Pregado ${logs.size}x",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = { isAddingNew = !isAddingNew },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("toggle_new_delivery_log_form")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isAddingNew) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isAddingNew) "Ocultar formulário" else "Registrar Pregação",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isAddingNew) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = churchInput,
                                onValueChange = { churchInput = it },
                                label = { Text("Igreja, Congresso ou Evento *") },
                                placeholder = { Text("Ex: Igreja Central — Culto de Domingo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("delivery_log_church_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = cityInput,
                                    onValueChange = { cityInput = it },
                                    label = { Text("Cidade / Contexto") },
                                    placeholder = { Text("Ex: São Paulo") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = dateInput,
                                    onValueChange = { dateInput = it },
                                    label = { Text("Data") },
                                    singleLine = true,
                                    modifier = Modifier.width(122.dp)
                                )
                            }
                            OutlinedTextField(
                                value = reflectionInput,
                                onValueChange = { reflectionInput = it },
                                label = { Text("Observações pós-púlpito (opcional)") },
                                placeholder = { Text("Ex: Forte apelo no tópico II, recepção edificante...") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (churchInput.isNotBlank()) {
                                        onAddLog(
                                            churchInput.trim(),
                                            cityInput.trim(),
                                            dateInput.trim().ifBlank { todayFormatted },
                                            reflectionInput.trim()
                                        )
                                        churchInput = ""
                                        cityInput = ""
                                        reflectionInput = ""
                                        isAddingNew = false
                                    }
                                },
                                enabled = churchInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("save_delivery_log_button")
                            ) {
                                Text("Salvar Registro de Pregação")
                            }
                        }
                    }
                }

                if (logs.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    logs.forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = log.churchOrEvent,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val metaParts = listOfNotNull(
                                        log.dateText.takeIf { it.isNotBlank() },
                                        log.cityOrContext.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (metaParts.isNotBlank()) {
                                        Text(
                                            text = metaParts,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    if (log.reflectionNotes.isNotBlank()) {
                                        Text(
                                            text = log.reflectionNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteLog(log.id) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Remover registro",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

