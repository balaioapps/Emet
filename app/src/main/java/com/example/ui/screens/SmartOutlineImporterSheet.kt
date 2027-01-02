package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RichTextEngine
import com.example.domain.StructuredOutlinePreview
import com.example.domain.StructuredTopicPreview
import com.example.ui.components.FullScreenModalSurface
import com.example.ui.theme.EditorialSerifFamily

private val SupportedCategories = listOf("Expositivo", "Temático", "Estudo Bíblico", "Devocional")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartOutlineImporterSheet(
    preview: StructuredOutlinePreview?,
    isProcessing: Boolean,
    statusText: String,
    errorMessage: String?,
    onPreviewChange: (StructuredOutlinePreview?) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onProcessDocumentUri: (Uri, Boolean) -> Unit,
    onProcessPastedText: (String, String, Boolean) -> Unit,
    onConfirmImport: (StructuredOutlinePreview) -> Unit,
    initialSharedTextTitle: String? = null,
    initialSharedTextBody: String? = null,
    initialSharedTextNonce: Int = 0,
    onConsumeInitialSharedText: () -> Unit = {}
) {
    var applyProofreading by rememberSaveable { mutableStateOf(true) }

    // Paste text mode
    var showPasteEditor by rememberSaveable { mutableStateOf(false) }
    var pasteTitleHint by rememberSaveable { mutableStateOf("") }
    var pasteBody by rememberSaveable { mutableStateOf("") }

    // Diff / refs / edit toggles
    var showOriginalVsCorrected by rememberSaveable { mutableStateOf(false) }
    var showDetectedRefsExpanded by rememberSaveable { mutableStateOf(true) }
    var isEditingPreviewFields by rememberSaveable { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    androidx.compose.runtime.LaunchedEffect(initialSharedTextNonce, initialSharedTextBody) {
        val incomingBody = initialSharedTextBody?.trim().orEmpty()
        if (incomingBody.isNotBlank()) {
            val incomingTitle = initialSharedTextTitle?.trim().orEmpty()
            pasteTitleHint = incomingTitle
            pasteBody = incomingBody
            showPasteEditor = true
            showOriginalVsCorrected = false
            showDetectedRefsExpanded = true
            onClearError()
            onPreviewChange(null)
            onConsumeInitialSharedText()
            if (incomingBody.length >= 20) {
                onProcessPastedText(incomingBody, incomingTitle, applyProofreading)
            }
        }
    }

    val handleDismissOrBack: () -> Unit = {
        when {
            isProcessing -> Unit
            preview != null -> {
                onPreviewChange(null)
                onClearError()
            }
            showPasteEditor -> {
                showPasteEditor = false
                onClearError()
            }
            else -> onDismiss()
        }
    }

    BackHandler(onBack = handleDismissOrBack)

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showOriginalVsCorrected = false
            showDetectedRefsExpanded = true
            onProcessDocumentUri(uri, applyProofreading)
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showOriginalVsCorrected = false
            showDetectedRefsExpanded = true
            onProcessDocumentUri(uri, applyProofreading)
        }
    }

    FullScreenModalSurface(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = handleDismissOrBack,
                        enabled = !isProcessing,
                        modifier = Modifier.testTag("smart_importer_back_button")
                    ) {
                        Icon(
                            imageVector = if (preview != null || showPasteEditor) {
                                Icons.AutoMirrored.Rounded.ArrowBack
                            } else {
                                Icons.Rounded.Close
                            },
                            contentDescription = if (preview != null || showPasteEditor) "Voltar" else "Fechar"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                preview != null -> "Revisar Esboço Estruturado"
                                showPasteEditor -> "Colar Texto para Estruturar"
                                else -> "Importar para Esboço"
                            },
                            fontFamily = EditorialSerifFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "100% offline · Não inventa conteúdo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (preview != null) {
                        TextButton(
                            onClick = { isEditingPreviewFields = !isEditingPreviewFields },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("importer_toggle_edit_preview")
                        ) {
                            Icon(
                                imageVector = if (isEditingPreviewFields) Icons.Rounded.Visibility else Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isEditingPreviewFields) "Prévia" else "Editar")
                        }
                        TextButton(
                            onClick = {
                                isEditingPreviewFields = false
                                onPreviewChange(null)
                                onClearError()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Trocar")
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            when {
                isProcessing -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = statusText.ifBlank { "Processando documento offline..." },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tudo é processado localmente no aparelho, sem enviar seu arquivo para a nuvem.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                preview != null -> {
                    val activePreview = preview!!
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Summary badges card
                        item(key = "preview_summary") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${activePreview.sourceKind.label} · ${activePreview.sourceName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SummaryBadge("${activePreview.topics.size} tópico(s)")
                                        SummaryBadge("${activePreview.detectedRefs.size} referência(s)")
                                        SummaryBadge("${activePreview.proofreadFixesCount} correção(ões) PT-BR")
                                    }
                                    if (activePreview.truncatedPages) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "PDF longo: foram lidas as primeiras 15 páginas via OCR offline.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    if (activePreview.proofreadSummary.isNotEmpty()) {
                                        Text(
                                            text = "Ajustes de português: ${activePreview.proofreadSummary.joinToString(" · ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    if (activePreview.originalText != activePreview.processedText) {
                                        TextButton(
                                            onClick = { showOriginalVsCorrected = !showOriginalVsCorrected },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                if (showOriginalVsCorrected) "Ocultar comparação original × corrigido"
                                                else "Ver original × corrigido"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showOriginalVsCorrected) {
                            item(key = "preview_diff") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Texto original (antes da correção)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = activePreview.originalText.take(1200),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        HorizontalDivider()
                                        Text(
                                            text = "Texto revisado (correção básica PT-BR)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = activePreview.processedText.take(1200),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (!isEditingPreviewFields) {
                            // Formatted editorial preview card (Title, Base Ref, Category)
                            item(key = "preview_formatted_header") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = activePreview.category.ifBlank { "Temático" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            if (activePreview.baseReference.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                                ) {
                                                    Text(
                                                        text = activePreview.baseReference,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = activePreview.title.ifBlank { "Esboço Estruturado" },
                                            fontFamily = EditorialSerifFamily,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (activePreview.introduction.isNotBlank()) {
                                item(key = "preview_formatted_intro") {
                                    FormattedPreviewSectionCard(
                                        eyebrow = "INTRODUÇÃO",
                                        bodyRich = activePreview.introduction
                                    )
                                }
                            }

                            itemsIndexed(activePreview.topics) { idx, topic ->
                                FormattedPreviewTopicCard(
                                    indexZeroBased = idx,
                                    topic = topic
                                )
                            }

                            if (activePreview.conclusion.isNotBlank()) {
                                item(key = "preview_formatted_conclusion") {
                                    FormattedPreviewSectionCard(
                                        eyebrow = "CONCLUSÃO & APLICAÇÃO",
                                        bodyRich = activePreview.conclusion
                                    )
                                }
                            }
                        } else {
                            // Editable Metadata fields
                            item(key = "preview_meta") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = activePreview.title,
                                        onValueChange = { onPreviewChange(activePreview.copy(title = it)) },
                                        label = { Text("Título do esboço") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("importer_title_field")
                                    )
                                    OutlinedTextField(
                                        value = activePreview.baseReference,
                                        onValueChange = { onPreviewChange(activePreview.copy(baseReference = it)) },
                                        label = { Text("Texto-base") },
                                        placeholder = { Text("Ex.: João 3:16") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        SupportedCategories.forEach { cat ->
                                            FilterChip(
                                                selected = activePreview.category == cat,
                                                onClick = { onPreviewChange(activePreview.copy(category = cat)) },
                                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }

                            // Introduction
                            item(key = "preview_intro") {
                                OutlinedTextField(
                                    value = activePreview.introduction,
                                    onValueChange = { onPreviewChange(activePreview.copy(introduction = it)) },
                                    label = { Text("Introdução (opcional)") },
                                    minLines = 2,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Topics
                            item(key = "preview_topics_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tópicos estruturados (${activePreview.topics.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(
                                        onClick = {
                                            val nextTopics = activePreview.topics + StructuredTopicPreview(
                                                title = "Novo tópico ${activePreview.topics.size + 1}",
                                                body = "",
                                                linkedReferences = ""
                                            )
                                            onPreviewChange(activePreview.copy(topics = nextTopics))
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Adicionar")
                                    }
                                }
                            }

                            itemsIndexed(activePreview.topics) { idx, topic ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = topic.title,
                                                onValueChange = { updatedTitle ->
                                                    val list = activePreview.topics.toMutableList()
                                                    list[idx] = topic.copy(title = updatedTitle)
                                                    onPreviewChange(activePreview.copy(topics = list))
                                                },
                                                label = { Text("Tópico ${idx + 1}") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (activePreview.topics.size > 1) {
                                                IconButton(
                                                    onClick = {
                                                        val list = activePreview.topics.toMutableList()
                                                        list.removeAt(idx)
                                                        onPreviewChange(activePreview.copy(topics = list))
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Remover tópico",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                        OutlinedTextField(
                                            value = topic.body,
                                            onValueChange = { updatedBody ->
                                                val list = activePreview.topics.toMutableList()
                                                list[idx] = topic.copy(body = updatedBody)
                                                onPreviewChange(activePreview.copy(topics = list))
                                            },
                                            label = { Text("Conteúdo") },
                                            minLines = 2,
                                            maxLines = 8,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (topic.linkedReferences.isNotBlank()) {
                                            Text(
                                                text = "Referências no tópico: ${topic.linkedReferences}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            // Conclusion
                            item(key = "preview_conclusion") {
                                OutlinedTextField(
                                    value = activePreview.conclusion,
                                    onValueChange = { onPreviewChange(activePreview.copy(conclusion = it)) },
                                    label = { Text("Conclusão / Aplicação (opcional)") },
                                    minLines = 2,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Detected Bible references
                        if (activePreview.detectedRefs.isNotEmpty()) {
                            item(key = "preview_refs") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { showDetectedRefsExpanded = !showDetectedRefsExpanded },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Versículos identificados (${activePreview.detectedRefs.size})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showDetectedRefsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null
                                            )
                                        }
                                        if (showDetectedRefsExpanded) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            activePreview.detectedRefs.forEach { item ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = buildString {
                                                            append(item.ref.label)
                                                            if (item.translationShortName.isNotBlank()) {
                                                                append(" (${item.translationShortName})")
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    if (item.resolvedText.isNotBlank()) {
                                                        Text(
                                                            text = item.resolvedText,
                                                            fontFamily = EditorialSerifFamily,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom action bar
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onPreviewChange(null)
                                    onClearError()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Voltar")
                            }
                            Button(
                                onClick = { onConfirmImport(activePreview) },
                                modifier = Modifier
                                    .weight(1.7f)
                                    .heightIn(min = 48.dp)
                                    .testTag("importer_open_editor_button")
                            ) {
                                Text("Abrir no Editor de Esboços", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                showPasteEditor -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Formatação do WhatsApp (*negrito*, _itálico_, emojis) é convertida automaticamente.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        pasteBody = clip
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("importer_paste_clipboard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Colar")
                            }
                        }
                        OutlinedTextField(
                            value = pasteTitleHint,
                            onValueChange = { pasteTitleHint = it },
                            label = { Text("Título (opcional)") },
                            placeholder = { Text("Deixe em branco para detectar automaticamente") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = pasteBody,
                            onValueChange = { pasteBody = it },
                            label = { Text("Cole aqui a mensagem do WhatsApp, sermão ou estudo") },
                            placeholder = {
                                Text("Ex.:\n📖 *A Paz que Excede Todo Entendimento*\nTexto-base: Filipenses 4:6-7\n\n*Introdução:*\n...\n1️⃣ *Orar em lugar de se preocupar*\n...")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("importer_paste_field")
                        )
                        ProofreadToggleRow(
                            checked = applyProofreading,
                            onCheckedChange = { applyProofreading = it }
                        )
                        errorMessage?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                showOriginalVsCorrected = false
                                showDetectedRefsExpanded = true
                                isEditingPreviewFields = false
                                onProcessPastedText(pasteBody, pasteTitleHint, applyProofreading)
                            },
                            enabled = pasteBody.trim().length >= 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("importer_structure_paste_button")
                        ) {
                            Text("Estruturar em Esboço")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "importer_intro_banner") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Organiza seu material sem inventar frases",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Escolha um PDF, documento Word (.docx), texto, foto de anotação ou cole um rascunho. O Emet separa Título, Texto-Base, Introdução, Tópicos e Conclusão, resolve os versículos na sua Bíblia offline e corrige erros básicos de português.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "importer_proofread_toggle") {
                            ProofreadToggleRow(
                                checked = applyProofreading,
                                onCheckedChange = { applyProofreading = it }
                            )
                        }

                        if (errorMessage != null) {
                            item(key = "importer_error") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "source_document") {
                            ImportSourceCard(
                                icon = Icons.Rounded.PictureAsPdf,
                                title = "Arquivo PDF, DOCX, TXT ou MD",
                                subtitle = "Lê PDFs digitais rapidamente, PDFs escaneados via OCR offline, documentos Word (.docx) e arquivos de texto.",
                                badge = "Recomendado",
                                testTag = "importer_pick_document_button",
                                onClick = {
                                    documentPickerLauncher.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                            "text/plain",
                                            "text/markdown",
                                            "text/csv",
                                            "*/*"
                                        )
                                    )
                                }
                            )
                        }

                        item(key = "source_image") {
                            ImportSourceCard(
                                icon = Icons.Rounded.DocumentScanner,
                                title = "Foto ou Imagem (OCR offline)",
                                subtitle = "Use uma foto de caderno, folha impressa ou print para extrair o texto e montar o esboço.",
                                badge = "Sem internet",
                                testTag = "importer_pick_image_button",
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }

                        item(key = "source_paste") {
                            ImportSourceCard(
                                icon = Icons.Rounded.ContentPaste,
                                title = "Colar texto ou rascunho",
                                subtitle = "Cole anotações do WhatsApp, bloco de notas ou qualquer sermão já escrito.",
                                badge = "Instantâneo",
                                testTag = "importer_open_paste_button",
                                onClick = {
                                    onClearError()
                                    showPasteEditor = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProofreadToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Spellcheck,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Corrigir erros básicos de português",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Acentuação inequívoca, espaços, pontuação e ortografia antiga",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("importer_proofread_switch")
            )
        }
    }
}

@Composable
private fun ImportSourceCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun FormattedPreviewSectionCard(
    eyebrow: String,
    bodyRich: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = RichTextEngine.renderAnnotated(
                    raw = bodyRich,
                    baseTextColor = MaterialTheme.colorScheme.onSurface,
                    primaryAccent = MaterialTheme.colorScheme.primary,
                    secondaryAccent = MaterialTheme.colorScheme.secondary
                ),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FormattedPreviewTopicCard(
    indexZeroBased: Int,
    topic: StructuredTopicPreview
) {
    val roman = when (indexZeroBased) {
        0 -> "I"
        1 -> "II"
        2 -> "III"
        3 -> "IV"
        4 -> "V"
        5 -> "VI"
        6 -> "VII"
        7 -> "VIII"
        else -> (indexZeroBased + 1).toString()
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$roman. ${topic.title}",
                fontFamily = EditorialSerifFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (topic.linkedReferences.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = topic.linkedReferences,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (topic.body.isNotBlank()) {
                Text(
                    text = RichTextEngine.renderAnnotated(
                        raw = topic.body,
                        baseTextColor = MaterialTheme.colorScheme.onSurface,
                        primaryAccent = MaterialTheme.colorScheme.primary,
                        secondaryAccent = MaterialTheme.colorScheme.secondary
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
