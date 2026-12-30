package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.FullScreenModalSurface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OutlineWithTopics
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.makeVerseKey
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.StudyExportRequest
import com.example.domain.StudyExportScope
import com.example.domain.StudyImportPreview
import com.example.domain.StudyMergeStrategy
import com.example.ui.theme.EditorialSerifFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CollaborativeStudyHubCard(
    outlinesCount: Int,
    notesCount: Int,
    highlightsCount: Int,
    onExportStudies: () -> Unit,
    onImportStudy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("collaborative_study_hub_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Estudos Colaborativos (PDF)",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Exporte seus esboços, notas e destaques em um arquivo PDF fácil de enviar no WhatsApp e importe PDFs recebidos com mesclagem inteligente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    text = "Seu acervo pessoal: $outlinesCount esboço(s) · $notesCount nota(s) · $highlightsCount destaque(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportStudies,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hub_export_study_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar / Enviar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onImportStudy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hub_import_study_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar Estudo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyExportSheet(
    request: StudyExportRequest,
    defaultAuthorName: String,
    allOutlines: List<OutlineWithTopics>,
    allNotes: List<VerseNote>,
    allHighlights: List<VerseHighlight>,
    isProcessing: Boolean,
    onShareWhatsApp: (scope: StudyExportScope, singleOutline: OutlineWithTopics?, includeRelated: Boolean, title: String, author: String, revisionNote: String) -> Unit,
    onShareFile: (scope: StudyExportScope, singleOutline: OutlineWithTopics?, includeRelated: Boolean, title: String, author: String, revisionNote: String) -> Unit,
    onSaveFile: (scope: StudyExportScope, singleOutline: OutlineWithTopics?, includeRelated: Boolean, title: String, author: String, revisionNote: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isSingleMode = request.singleOutline != null
    var selectedScope by remember(request) { mutableStateOf(request.scope) }
    var includeRelatedForSingle by remember(request) { mutableStateOf(true) }
    var authorName by remember(defaultAuthorName) { mutableStateOf(defaultAuthorName) }
    var packageTitle by remember(request) {
        mutableStateOf(
            request.singleOutline?.outline?.title ?: "Estudos Colaborativos Emet"
        )
    }
    var revisionNote by remember(request) { mutableStateOf("") }

    val relatedKeys = remember(request.singleOutline) {
        request.singleOutline?.let { CollaborativeStudyCodec.extractReferencedVerseKeys(it) }.orEmpty()
    }
    val relatedNotesCount = remember(allNotes, relatedKeys) {
        allNotes.count { makeVerseKey(it.bookId, it.chapter, it.verse) in relatedKeys }
    }
    val relatedHighlightsCount = remember(allHighlights, relatedKeys) {
        allHighlights.count { it.verseKey in relatedKeys }
    }

    val (outlinesCount, notesCount, highlightsCount) = when (selectedScope) {
        StudyExportScope.SINGLE_OUTLINE -> Triple(
            if (request.singleOutline != null) 1 else 0,
            if (includeRelatedForSingle) relatedNotesCount else 0,
            if (includeRelatedForSingle) relatedHighlightsCount else 0
        )
        StudyExportScope.ALL_STUDIES -> Triple(allOutlines.size, allNotes.size, allHighlights.size)
        StudyExportScope.OUTLINES_ONLY -> Triple(allOutlines.size, 0, 0)
        StudyExportScope.NOTES_AND_HIGHLIGHTS -> Triple(0, allNotes.size, allHighlights.size)
    }
    val totalItems = outlinesCount + notesCount + highlightsCount

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSingleMode) "Enviar Estudo Colaborativo" else "Exportar Estudos para Colaboração",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gere um PDF com instruções na 1ª página e os dados do estudo para enviar pelo WhatsApp e colaborar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar exportação colaborativa")
                }
            }

            if (!isSingleMode) {
                Text(
                    text = "O QUE INCLUIR NO PACOTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        StudyExportScope.ALL_STUDIES,
                        StudyExportScope.OUTLINES_ONLY,
                        StudyExportScope.NOTES_AND_HIGHLIGHTS
                    ).forEach { scope ->
                        FilterChip(
                            selected = selectedScope == scope,
                            onClick = { selectedScope = scope },
                            label = { Text(scope.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("export_scope_${scope.name.lowercase()}")
                        )
                    }
                }
            } else {
                request.singleOutline?.let { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.outline.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${item.outline.category} · ${item.topics.size} tópico(s)" +
                                    if (item.outline.baseReference.isNotBlank()) " · ${item.outline.baseReference}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (relatedNotesCount > 0 || relatedHighlightsCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = includeRelatedForSingle,
                                        onCheckedChange = { includeRelatedForSingle = it }
                                    )
                                    Text(
                                        text = "Incluir $relatedNotesCount nota(s) e $relatedHighlightsCount destaque(s) dos versículos citados",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = authorName,
                onValueChange = { authorName = it },
                label = { Text("Seu nome (aparece como autor/colaborador)") },
                placeholder = { Text("Ex.: Pr. João, Maria, Grupo de Estudo...") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_author_input")
            )

            OutlinedTextField(
                value = packageTitle,
                onValueChange = { packageTitle = it },
                label = { Text("Título do pacote de estudo") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_title_input")
            )

            OutlinedTextField(
                value = revisionNote,
                onValueChange = { revisionNote = it },
                label = { Text("Nota de revisão para o grupo (opcional)") },
                placeholder = { Text("Ex.: Adicionei tópico 3 e comentários em Romanos 8") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_revision_input")
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (totalItems == 0) {
                        "Nenhum estudo disponível nesta seleção. Crie um esboço, nota ou destaque antes de exportar."
                    } else {
                        "Conteúdo pronto para envio: $outlinesCount esboço(s) · $notesCount nota(s) · $highlightsCount destaque(s)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }

            if (isProcessing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Preparando arquivo de estudo...", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Button(
                    onClick = {
                        onShareWhatsApp(
                            selectedScope,
                            request.singleOutline,
                            includeRelatedForSingle,
                            packageTitle,
                            authorName,
                            revisionNote
                        )
                    },
                    enabled = totalItems > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_whatsapp_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviar pelo WhatsApp (PDF)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onShareFile(
                                selectedScope,
                                request.singleOutline,
                                includeRelatedForSingle,
                                packageTitle,
                                authorName,
                                revisionNote
                            )
                        },
                        enabled = totalItems > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_share_generic_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartilhar", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveFile(
                                selectedScope,
                                request.singleOutline,
                                includeRelatedForSingle,
                                packageTitle,
                                authorName,
                                revisionNote
                            )
                        },
                        enabled = totalItems > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_save_file_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salvar PDF", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyImportPreviewSheet(
    preview: StudyImportPreview,
    isProcessing: Boolean,
    onConfirmImport: (
        strategy: StudyMergeStrategy,
        includeOutlines: Boolean,
        includeNotes: Boolean,
        includeHighlights: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val pkg = preview.studyPackage
    var selectedStrategy by remember(preview) { mutableStateOf(StudyMergeStrategy.MERGE_COLLABORATIVE) }
    var includeOutlines by remember(preview) { mutableStateOf(pkg.outlines.isNotEmpty()) }
    var includeNotes by remember(preview) { mutableStateOf(pkg.notes.isNotEmpty()) }
    var includeHighlights by remember(preview) { mutableStateOf(pkg.highlights.isNotEmpty()) }

    val formattedDate = remember(pkg.exportedAt) {
        SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR")).format(Date(pkg.exportedAt))
    }
    val hasMatchingItems = preview.matchingOutlinesCount > 0 ||
        preview.matchingNotesCount > 0 ||
        preview.matchingHighlightsCount > 0

    val hasVaultExtras = preview.bookmarksCount > 0 ||
        preview.scheduleEntriesCount > 0 ||
        preview.readingProgressCount > 0

    val canImport = (includeOutlines && (pkg.outlines.isNotEmpty() || pkg.series.isNotEmpty())) ||
        (includeNotes && pkg.notes.isNotEmpty()) ||
        (includeHighlights && pkg.highlights.isNotEmpty()) ||
        hasVaultExtras

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.MergeType, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ESTUDO COLABORATIVO RECEBIDO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = pkg.packageTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar importação colaborativa")
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Enviado por: ${pkg.authorName} · $formattedDate",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (pkg.contributors.size > 1) {
                        Text(
                            text = "Colaboradores: ${pkg.contributors.joinToString(" → ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (pkg.revisionNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nota de revisão: \"${pkg.revisionNote}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "CONTEÚDO DO ARQUIVO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (pkg.outlines.isNotEmpty() || pkg.series.isNotEmpty()) {
                    val seriesOutlinesCount = pkg.outlines.count {
                        it.seriesKey.isNotBlank() || it.seriesTitle.isNotBlank()
                    }
                    val standaloneOutlinesCount = pkg.outlines.size - seriesOutlinesCount
                    ImportCategoryRow(
                        checked = includeOutlines,
                        onCheckedChange = { includeOutlines = it },
                        title = when {
                            preview.seriesCount > 0 && standaloneOutlinesCount == 0 ->
                                "${preview.seriesCount} Série(s) (${seriesOutlinesCount} ministração(ões))"
                            preview.seriesCount > 0 ->
                                "${preview.seriesCount} Série(s) · $standaloneOutlinesCount Esboço(s) avulso(s)"
                            else -> "${pkg.outlines.size} Esboço(s) Bíblico(s)"
                        },
                        subtitle = buildString {
                            append("${preview.newOutlinesCount} novo(s)")
                            if (preview.matchingOutlinesCount > 0) {
                                append(" · ${preview.matchingOutlinesCount} já existe(m) no seu aparelho")
                            }
                            if (preview.seriesCount > 0) {
                                append(" · Exclusivo(s) da aba Séries")
                            }
                        }
                    )
                }
                if (pkg.notes.isNotEmpty()) {
                    ImportCategoryRow(
                        checked = includeNotes,
                        onCheckedChange = { includeNotes = it },
                        title = "${pkg.notes.size} Anotação(ões) em Versículos",
                        subtitle = buildString {
                            append("${preview.newNotesCount} nova(s)")
                            if (preview.matchingNotesCount > 0) {
                                append(" · ${preview.matchingNotesCount} no mesmo versículo/título")
                            }
                        }
                    )
                }
                if (pkg.highlights.isNotEmpty()) {
                    ImportCategoryRow(
                        checked = includeHighlights,
                        onCheckedChange = { includeHighlights = it },
                        title = "${pkg.highlights.size} Destaque(s) Temático(s)",
                        subtitle = buildString {
                            append("${preview.newHighlightsCount} novo(s)")
                            if (preview.matchingHighlightsCount > 0) {
                                append(" · ${preview.matchingHighlightsCount} já destacado(s)")
                            }
                        }
                    )
                }
                if (hasVaultExtras) {
                    val extrasSummary = buildList {
                        if (preview.bookmarksCount > 0) add("${preview.bookmarksCount} favorito(s)")
                        if (preview.scheduleEntriesCount > 0) add("${preview.scheduleEntriesCount} agenda(s)")
                        if (preview.readingProgressCount > 0) add("${preview.readingProgressCount} progresso(s) de leitura")
                    }.joinToString(" · ")
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Backup completo inclui também: $extrasSummary (restaurados automaticamente sem duplicar).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "ESTRATÉGIA DE IMPORTAÇÃO (ESCOLHA EXPLÍCITA)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            StudyMergeStrategy.entries.forEach { strategy ->
                val selected = selectedStrategy == strategy
                Surface(
                    onClick = { selectedStrategy = strategy },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("merge_strategy_${strategy.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { selectedStrategy = strategy }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strategy.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strategy.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isProcessing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Integrando estudo colaborativo...", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.4f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            onConfirmImport(
                                selectedStrategy,
                                includeOutlines,
                                includeNotes,
                                includeHighlights
                            )
                        },
                        enabled = canImport,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.6f)
                            .testTag("confirm_study_import_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar Agora")
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportCategoryRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
