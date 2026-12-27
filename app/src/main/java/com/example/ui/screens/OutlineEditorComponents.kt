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

@Composable
internal fun CollapsibleOutlineSectionCard(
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
internal fun EditableTopicCard(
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

internal fun formatHumanReferenceLabel(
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
internal fun LiveBibleReferencePane(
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
internal fun SermonDeliveryHistoryDialog(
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

