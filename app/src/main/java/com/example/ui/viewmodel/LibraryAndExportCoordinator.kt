package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.DatabaseStats
import com.example.data.model.NotebookExportScope
import com.example.data.model.OutlineWithTopics
import com.example.data.model.SermonSeries
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.model.makeVerseKey
import com.example.data.repository.EmetRepository
import com.example.domain.BundledPortugueseStudyInstaller
import com.example.domain.CollaborativeStudyCodec
import com.example.domain.CollaborativeStudyPackage
import com.example.domain.GitHubCatalogCategory
import com.example.domain.GitHubCatalogItem
import com.example.domain.GitHubLibraryDownloader
import com.example.domain.ImportOutcome
import com.example.domain.NotebookPdfExporter
import com.example.domain.OfflineDbImporter
import com.example.domain.AiOutlineExamplePdfExporter
import com.example.domain.OutlinePdfExporter
import com.example.domain.StudyExportRequest
import com.example.domain.StudyExportScope
import com.example.domain.StudyImportPreview
import com.example.domain.StudyMergeStrategy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class LibraryAndExportCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val repository: EmetRepository,
    private val booksProvider: () -> List<BibleBook>,
    private val translationsProvider: () -> List<BibleTranslation>,
    private val commentarySourcesProvider: () -> Set<String>,
    private val databaseStatsProvider: () -> DatabaseStats,
    private val allOutlinesProvider: () -> List<OutlineWithTopics>,
    private val allSeriesProvider: () -> List<SermonSeries>,
    private val allNotesProvider: () -> List<VerseNote>,
    private val allHighlightsProvider: () -> List<VerseHighlight>,
    private val primaryTranslationIdProvider: () -> String,
    private val collaboratorNameProvider: () -> String,
    private val onShowMessage: (String) -> Unit,
    private val onSetPrimaryTranslation: (String) -> Unit,
    private val onRefreshLexiconSearch: () -> Unit,
    private val onSeriesImported: () -> Unit = {}
) {
    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importProgressText = MutableStateFlow("")
    val importProgressText: StateFlow<String> = _importProgressText.asStateFlow()

    private val _lastImportOutcome = MutableStateFlow<ImportOutcome?>(null)
    val lastImportOutcome: StateFlow<ImportOutcome?> = _lastImportOutcome.asStateFlow()

    private val _libraryDownloadState = MutableStateFlow(LibraryDownloadUiState())
    val libraryDownloadState: StateFlow<LibraryDownloadUiState> = _libraryDownloadState.asStateFlow()

    private val _completedStudyItemIds = MutableStateFlow<Set<String>>(
        BundledPortugueseStudyInstaller.getBundledCompletedStudyIds()
    )
    val completedStudyItemIds: StateFlow<Set<String>> = _completedStudyItemIds.asStateFlow()

    private val _studyExportRequest = MutableStateFlow<StudyExportRequest?>(null)
    val studyExportRequest: StateFlow<StudyExportRequest?> = _studyExportRequest.asStateFlow()

    private val _pendingStudyImport = MutableStateFlow<StudyImportPreview?>(null)
    val pendingStudyImport: StateFlow<StudyImportPreview?> = _pendingStudyImport.asStateFlow()

    private val _isProcessingStudyPackage = MutableStateFlow(false)
    val isProcessingStudyPackage: StateFlow<Boolean> = _isProcessingStudyPackage.asStateFlow()

    fun exportOutlinePdfToUri(
        uri: Uri,
        outlineWithTopics: OutlineWithTopics,
        style: com.example.domain.OutlinePdfStyle = com.example.domain.OutlinePdfStyle.SERMON
    ) {
        scope.launch {
            val booksMap = booksProvider().associateBy { it.id }
            val transMap = translationsProvider().associateBy { it.id }
            val fallbackTr = transMap[primaryTranslationIdProvider()]
                ?.let { "${it.shortName} (${it.fullName})" }
                .orEmpty()
            val result = OutlinePdfExporter.exportToUri(
                context = application,
                uri = uri,
                outlineWithTopics = outlineWithTopics,
                booksById = booksMap,
                translationsById = transMap,
                fallbackTranslationLabel = fallbackTr,
                authorName = collaboratorNameProvider(),
                style = style
            )
            onShowMessage(
                if (result.isSuccess) {
                    if (style == com.example.domain.OutlinePdfStyle.DAILY_MESSAGE) {
                        "PDF da Mensagem Diária salvo com sucesso!"
                    } else {
                        "PDF do esboço exportado com sucesso!"
                    }
                } else {
                    "Erro ao exportar PDF: ${result.exceptionOrNull()?.message}"
                }
            )
        }
    }

    fun createShareablePdf(
        outlineWithTopics: OutlineWithTopics,
        style: com.example.domain.OutlinePdfStyle = com.example.domain.OutlinePdfStyle.SERMON,
        onReady: (Uri) -> Unit
    ) {
        scope.launch {
            val booksMap = booksProvider().associateBy { it.id }
            val transMap = translationsProvider().associateBy { it.id }
            val fallbackTr = transMap[primaryTranslationIdProvider()]
                ?.let { "${it.shortName} (${it.fullName})" }
                .orEmpty()
            val result = OutlinePdfExporter.exportToShareableFileUri(
                context = application,
                outlineWithTopics = outlineWithTopics,
                booksById = booksMap,
                translationsById = transMap,
                fallbackTranslationLabel = fallbackTr,
                authorName = collaboratorNameProvider(),
                style = style
            )
            result.onSuccess(onReady).onFailure { err ->
                onShowMessage("Erro ao gerar PDF: ${err.message}")
            }
        }
    }

    fun exportAiExamplePdfToUri(uri: Uri) {
        scope.launch {
            val result = AiOutlineExamplePdfExporter.exportToUri(
                context = application,
                uri = uri,
                authorName = collaboratorNameProvider()
            )
            onShowMessage(
                if (result.isSuccess) {
                    "PDF modelo para IA salvo com sucesso!"
                } else {
                    "Erro ao salvar PDF modelo: ${result.exceptionOrNull()?.message}"
                }
            )
        }
    }

    fun createShareableAiExamplePdf(onReady: (Uri) -> Unit) {
        scope.launch {
            val result = AiOutlineExamplePdfExporter.exportToShareableFileUri(
                context = application,
                authorName = collaboratorNameProvider()
            )
            result.onSuccess(onReady).onFailure { err ->
                onShowMessage("Erro ao gerar PDF modelo para IA: ${err.message}")
            }
        }
    }

    fun exportSeriesPdfToUri(
        uri: Uri,
        series: SermonSeries,
        outlines: List<OutlineWithTopics>
    ) {
        scope.launch {
            val booksMap = booksProvider().associateBy { it.id }
            val transMap = translationsProvider().associateBy { it.id }
            val fallbackTr = transMap[primaryTranslationIdProvider()]
                ?.let { "${it.shortName} (${it.fullName})" }
                .orEmpty()
            val result = OutlinePdfExporter.exportSeriesToUri(
                context = application,
                uri = uri,
                series = series,
                outlines = outlines,
                booksById = booksMap,
                translationsById = transMap,
                fallbackTranslationLabel = fallbackTr,
                authorName = collaboratorNameProvider()
            )
            onShowMessage(
                if (result.isSuccess) {
                    "Apostila da série \"${series.title}\" exportada em PDF!"
                } else {
                    "Erro ao exportar apostila: ${result.exceptionOrNull()?.message}"
                }
            )
        }
    }

    fun createShareableSeriesPdf(
        series: SermonSeries,
        outlines: List<OutlineWithTopics>,
        onReady: (Uri) -> Unit
    ) {
        scope.launch {
            val booksMap = booksProvider().associateBy { it.id }
            val transMap = translationsProvider().associateBy { it.id }
            val fallbackTr = transMap[primaryTranslationIdProvider()]
                ?.let { "${it.shortName} (${it.fullName})" }
                .orEmpty()
            val result = OutlinePdfExporter.exportSeriesToShareableFileUri(
                context = application,
                series = series,
                outlines = outlines,
                booksById = booksMap,
                translationsById = transMap,
                fallbackTranslationLabel = fallbackTr,
                authorName = collaboratorNameProvider()
            )
            result.onSuccess(onReady).onFailure { err ->
                onShowMessage("Erro ao gerar apostila PDF: ${err.message}")
            }
        }
    }

    private suspend fun resolveVerseTextsForNotebook(
        notes: List<VerseNote>,
        highlights: List<VerseHighlight>
    ): Pair<Map<String, String>, String> = withContext(Dispatchers.IO) {
        val primaryId = primaryTranslationIdProvider()
        val transLabel = translationsProvider().firstOrNull { it.id == primaryId }?.shortName ?: "King James Fiel"
        val refs = buildSet {
            notes.forEach { add(Triple(it.bookId, it.chapter, it.verse)) }
            highlights.forEach { add(Triple(it.bookId, it.chapter, it.verse)) }
        }
        if (refs.isEmpty()) return@withContext emptyMap<String, String>() to transLabel

        val transOrder = if (primaryId != EmetSeedCatalog.DEFAULT_TRANSLATION_ID) {
            listOf(primaryId, EmetSeedCatalog.DEFAULT_TRANSLATION_ID)
        } else {
            listOf(primaryId)
        }
        val map = HashMap<String, String>(refs.size)
        val grouped = refs.groupBy { it.first to it.second }
        for ((bookChapter, chapterRefs) in grouped) {
            val rows = repository.getChapterAcrossTranslations(transOrder, bookChapter.first, bookChapter.second)
            val resolvedByVerse = HashMap<Int, BibleVerse>()
            for (row in rows) {
                val existing = resolvedByVerse[row.verse]
                if (existing == null || row.translationId == primaryId) {
                    resolvedByVerse[row.verse] = row
                }
            }
            for ((b, c, v) in chapterRefs) {
                resolvedByVerse[v]?.let { verse ->
                    map[makeVerseKey(b, c, v)] = verse.text
                }
            }
        }
        map to transLabel
    }

    fun exportNotebookPdfToUri(uri: Uri, scopeFilter: NotebookExportScope) {
        scope.launch {
            val notes = allNotesProvider()
            val highlights = allHighlightsProvider()
            val booksMap = booksProvider().associateBy { it.id }
            val (verseMap, transLabel) = resolveVerseTextsForNotebook(notes, highlights)
            val result = NotebookPdfExporter.exportToUri(
                context = application,
                uri = uri,
                scope = scopeFilter,
                notes = notes,
                highlights = highlights,
                booksById = booksMap,
                verseTextsByKey = verseMap,
                translationLabel = transLabel,
                authorName = collaboratorNameProvider()
            )
            onShowMessage(
                if (result.isSuccess) {
                    "Caderno exportado em PDF com sucesso!"
                } else {
                    "Erro ao exportar caderno: ${result.exceptionOrNull()?.message}"
                }
            )
        }
    }

    fun createShareableNotebookPdf(scopeFilter: NotebookExportScope, onReady: (Uri) -> Unit) {
        scope.launch {
            val notes = allNotesProvider()
            val highlights = allHighlightsProvider()
            val booksMap = booksProvider().associateBy { it.id }
            val (verseMap, transLabel) = resolveVerseTextsForNotebook(notes, highlights)
            val result = NotebookPdfExporter.exportToShareableFileUri(
                context = application,
                scope = scopeFilter,
                notes = notes,
                highlights = highlights,
                booksById = booksMap,
                verseTextsByKey = verseMap,
                translationLabel = transLabel,
                authorName = collaboratorNameProvider()
            )
            result.onSuccess(onReady).onFailure { err ->
                onShowMessage("Erro ao gerar PDF do caderno: ${err.message}")
            }
        }
    }

    fun importLocalDatabaseFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            _isImporting.value = true
            _importProgressText.value = "Preparando importação..."
            val outcome = OfflineDbImporter.importMultipleLocalFiles(
                context = application,
                uris = uris,
                repository = repository,
                onProgress = { msg -> _importProgressText.value = msg }
            )
            _lastImportOutcome.value = outcome
            _isImporting.value = false
            _importProgressText.value = ""
            onShowMessage(outcome.title)
            outcome.importedTranslationIds.firstOrNull()?.let(onSetPrimaryTranslation)
            onRefreshLexiconSearch()
        }
    }

    private fun isItemInstalledSnapshot(
        item: GitHubCatalogItem,
        verseCountById: Map<String, Int>,
        installedCommentarySources: Set<String>,
        stats: DatabaseStats,
        completedIds: Set<String>
    ): Boolean {
        return when (item.category) {
            GitHubCatalogCategory.PT_BIBLES -> {
                (verseCountById[item.id.uppercase()] ?: 0) >= item.completeVerseThreshold ||
                    item.id.uppercase() in completedIds
            }
            GitHubCatalogCategory.ORIGINALS -> {
                (verseCountById[item.id.uppercase()] ?: 0) >= 500 ||
                    stats.interlinearWordCount >= 50_000 ||
                    item.id in completedIds
            }
            GitHubCatalogCategory.COMMENTARIES -> {
                val label = item.commentarySourceLabel ?: return false
                label in installedCommentarySources || item.id in completedIds
            }
            GitHubCatalogCategory.LEXICONS_XREFS -> {
                when (item.id) {
                    "LEX_HEB_FULL" -> stats.strongHebrewCount >= 7_000
                    "LEX_GRK_FULL" -> stats.strongGreekCount >= 5_000
                    "TSK_XREF_FULL" -> stats.crossRefCount >= 1_500 || item.id in completedIds
                    else -> item.id in completedIds
                }
            }
        }
    }

    private fun isCatalogItemInstalled(item: GitHubCatalogItem): Boolean {
        val verseCountById = translationsProvider().associate { it.id.uppercase() to it.verseCount }
        return isItemInstalledSnapshot(
            item = item,
            verseCountById = verseCountById,
            installedCommentarySources = commentarySourcesProvider(),
            stats = databaseStatsProvider(),
            completedIds = _completedStudyItemIds.value
        )
    }

    fun downloadCatalogItem(item: GitHubCatalogItem) {
        if (_libraryDownloadState.value.isDownloading || _isImporting.value) return
        scope.launch {
            _libraryDownloadState.value = LibraryDownloadUiState(
                isDownloading = true,
                activeItemId = item.id,
                statusText = "Preparando download de ${item.shortName}...",
                progressFraction = null
            )
            val outcome = GitHubLibraryDownloader.downloadCatalogItem(
                context = application,
                item = item,
                repository = repository,
                onProgress = { msg, frac ->
                    _libraryDownloadState.update {
                        it.copy(statusText = msg, progressFraction = frac)
                    }
                }
            )
            if (outcome.success) {
                _completedStudyItemIds.update { it + item.id }
            }
            _libraryDownloadState.value = LibraryDownloadUiState()
            _lastImportOutcome.value = outcome
            onShowMessage(outcome.title)
            outcome.importedTranslationIds.firstOrNull()?.let(onSetPrimaryTranslation)
            onRefreshLexiconSearch()
        }
    }

    fun downloadAllStudiesPack() {
        if (_libraryDownloadState.value.isDownloading || _isImporting.value) return
        val pending = GitHubLibraryDownloader.officialCatalog.filter { item ->
            item.isInStudiesPack && !isCatalogItemInstalled(item)
        }
        if (pending.isEmpty()) {
            onShowMessage("Todos os estudos (Strong, comentários, TSK e originais) já estão instalados!")
            return
        }
        scope.launch {
            val installedNames = mutableListOf<String>()
            val failedNames = mutableListOf<String>()

            pending.forEachIndexed { idx, item ->
                _libraryDownloadState.value = LibraryDownloadUiState(
                    isDownloading = true,
                    activeItemId = item.id,
                    queueLabel = "Pacote de Estudos (${idx + 1} de ${pending.size})",
                    statusText = "Conectando para baixar ${item.shortName}...",
                    progressFraction = null
                )
                val outcome = GitHubLibraryDownloader.downloadCatalogItem(
                    context = application,
                    item = item,
                    repository = repository,
                    onProgress = { msg, frac ->
                        _libraryDownloadState.update {
                            it.copy(statusText = msg, progressFraction = frac)
                        }
                    }
                )
                if (outcome.success) {
                    installedNames.add(item.shortName)
                    _completedStudyItemIds.update { it + item.id }
                } else {
                    failedNames.add(item.shortName)
                }
            }

            _libraryDownloadState.value = LibraryDownloadUiState()
            val summary = ImportOutcome(
                success = installedNames.isNotEmpty(),
                title = when {
                    failedNames.isEmpty() -> "Pacote completo de estudos instalado!"
                    installedNames.isNotEmpty() -> "${installedNames.size} módulo(s) instalado(s) · ${failedNames.size} indisponível(is)"
                    else -> "Não foi possível baixar os módulos de estudo"
                },
                details = buildString {
                    if (installedNames.isNotEmpty()) append("Disponíveis: ${installedNames.joinToString(", ")}.")
                    if (failedNames.isNotEmpty()) {
                        if (isNotEmpty()) append("\n")
                        append("Não baixados: ${failedNames.joinToString(", ")}.")
                    }
                }
            )
            _lastImportOutcome.value = summary
            onShowMessage(summary.title)
            onRefreshLexiconSearch()
        }
    }

    fun openStudyExportSheet(
        scopeFilter: StudyExportScope = StudyExportScope.ALL_STUDIES,
        singleOutline: OutlineWithTopics? = null
    ) {
        _studyExportRequest.value = StudyExportRequest(
            scope = if (singleOutline != null) StudyExportScope.SINGLE_OUTLINE else scopeFilter,
            singleOutline = singleOutline
        )
    }

    fun dismissStudyExportSheet() {
        _studyExportRequest.value = null
    }

    fun dismissPendingStudyImport() {
        _pendingStudyImport.value = null
    }

    fun buildCollaborativeStudyPackage(
        scopeFilter: StudyExportScope,
        singleOutline: OutlineWithTopics?,
        includeRelatedNotesForSingle: Boolean,
        packageTitle: String,
        authorName: String,
        revisionNote: String
    ): CollaborativeStudyPackage {
        val cleanAuthor = authorName.trim().ifBlank { "Estudante Emet" }
        if (cleanAuthor.isNotBlank()) {
            scope.launch { repository.updateCollaboratorName(cleanAuthor) }
        }

        val currentOutlines = allOutlinesProvider()
        val currentNotes = allNotesProvider()
        val currentHighlights = allHighlightsProvider()

        val selectedOutlines: List<OutlineWithTopics>
        val selectedNotes: List<VerseNote>
        val selectedHighlights: List<VerseHighlight>

        when (scopeFilter) {
            StudyExportScope.SINGLE_OUTLINE -> {
                selectedOutlines = listOfNotNull(singleOutline)
                if (singleOutline != null && includeRelatedNotesForSingle) {
                    val refKeys = CollaborativeStudyCodec.extractReferencedVerseKeys(singleOutline)
                    selectedNotes = currentNotes.filter {
                        makeVerseKey(it.bookId, it.chapter, it.verse) in refKeys
                    }
                    selectedHighlights = currentHighlights.filter { it.verseKey in refKeys }
                } else {
                    selectedNotes = emptyList()
                    selectedHighlights = emptyList()
                }
            }
            StudyExportScope.ALL_STUDIES -> {
                selectedOutlines = currentOutlines
                selectedNotes = currentNotes
                selectedHighlights = currentHighlights
            }
            StudyExportScope.OUTLINES_ONLY -> {
                selectedOutlines = currentOutlines
                selectedNotes = emptyList()
                selectedHighlights = emptyList()
            }
            StudyExportScope.NOTES_AND_HIGHLIGHTS -> {
                selectedOutlines = emptyList()
                selectedNotes = currentNotes
                selectedHighlights = currentHighlights
            }
        }

        return CollaborativeStudyCodec.buildPackage(
            packageTitle = packageTitle,
            authorName = cleanAuthor,
            revisionNote = revisionNote,
            outlines = selectedOutlines,
            notes = selectedNotes,
            highlights = selectedHighlights,
            seriesList = allSeriesProvider()
        )
    }

    fun exportFullVaultBackupToUri(uri: Uri) {
        scope.launch {
            _isProcessingStudyPackage.value = true
            try {
                val outlines = repository.getAllOutlinesOnce()
                val series = repository.getAllSermonSeriesOnce()
                val notes = repository.getAllNotesOnce()
                val highlights = repository.getAllHighlightsOnce()
                val bookmarks = repository.getAllBookmarksOnce()
                val schedule = repository.getAllPreachingScheduleOnce()
                val readingDays = repository.getAllReadingPlanDaysOnce()
                val completedChapters = repository.getAllCompletedChaptersOnce()

                val pkg = CollaborativeStudyCodec.buildPackage(
                    packageTitle = "Backup Completo Emet",
                    authorName = "Meu Acervo Emet",
                    revisionNote = "Backup completo do acervo de estudos, notas, esboços, favoritos, agenda e progresso de leitura.",
                    outlines = outlines,
                    notes = notes,
                    highlights = highlights,
                    seriesList = series,
                    includeAllSeries = true,
                    bookmarks = bookmarks,
                    scheduleEntries = schedule,
                    readingPlanDays = readingDays,
                    completedChapters = completedChapters
                )
                if (pkg.totalItemCount == 0) {
                    onShowMessage("Ainda não há estudos, notas, destaques ou progresso de leitura para fazer backup.")
                    return@launch
                }
                val result = CollaborativeStudyCodec.writeJsonBackupToUri(application, uri, pkg)
                result.onSuccess {
                    val coreStudyCount = outlines.size + notes.size + highlights.size + bookmarks.size
                    repository.recordFullBackupCompleted(itemCount = coreStudyCount)
                    onShowMessage(
                        "Backup completo salvo (${outlines.size} esboços, ${notes.size} notas, ${highlights.size} destaques, ${bookmarks.size} favoritos)."
                    )
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Erro ao salvar o arquivo de backup completo.")
                }
            } finally {
                _isProcessingStudyPackage.value = false
            }
        }
    }

    fun exportStudyPackageToUri(uri: Uri, pkg: CollaborativeStudyPackage) {
        scope.launch {
            _isProcessingStudyPackage.value = true
            val result = CollaborativeStudyCodec.writeToUri(application, uri, pkg)
            _isProcessingStudyPackage.value = false
            result.onSuccess {
                _studyExportRequest.value = null
                onShowMessage("Pacote \"${pkg.packageTitle}\" salvo com sucesso!")
            }.onFailure { err ->
                onShowMessage(err.message ?: "Erro ao salvar pacote de estudo")
            }
        }
    }

    fun createShareableStudyPackageFile(
        pkg: CollaborativeStudyPackage,
        onReady: (Uri) -> Unit
    ) {
        scope.launch {
            _isProcessingStudyPackage.value = true
            val result = CollaborativeStudyCodec.createShareableFileUri(application, pkg)
            _isProcessingStudyPackage.value = false
            result.onSuccess { uri ->
                _studyExportRequest.value = null
                onReady(uri)
            }.onFailure { err ->
                onShowMessage(err.message ?: "Erro ao preparar arquivo de estudo")
            }
        }
    }

    fun inspectStudyPackageUri(uri: Uri) {
        scope.launch {
            _isProcessingStudyPackage.value = true
            val readResult = CollaborativeStudyCodec.readFromUri(application, uri)
            readResult.onSuccess { (fileName, pkg) ->
                val localOutlines = repository.getAllOutlinesOnce()
                val localNotes = repository.getAllNotesOnce()
                val localHighlights = repository.getAllHighlightsOnce()
                _pendingStudyImport.value = CollaborativeStudyCodec.analyzeAgainstLocal(
                    sourceFileName = fileName,
                    pkg = pkg,
                    localOutlines = localOutlines,
                    localNotes = localNotes,
                    localHighlights = localHighlights
                )
            }.onFailure { err ->
                onShowMessage(err.message ?: "Arquivo de estudo inválido. Selecione um PDF colaborativo exportado pelo Emet.")
            }
            _isProcessingStudyPackage.value = false
        }
    }

    fun confirmStudyPackageImport(
        strategy: StudyMergeStrategy,
        includeOutlines: Boolean,
        includeNotes: Boolean,
        includeHighlights: Boolean
    ) {
        val preview = _pendingStudyImport.value ?: return
        scope.launch {
            _isProcessingStudyPackage.value = true
            val result = repository.applyCollaborativeStudyPackage(
                pkg = preview.studyPackage,
                strategy = strategy,
                includeOutlines = includeOutlines,
                includeNotes = includeNotes,
                includeHighlights = includeHighlights
            )
            _isProcessingStudyPackage.value = false
            _pendingStudyImport.value = null
            if (includeOutlines && (result.seriesAdded > 0 || preview.seriesCount > 0)) {
                onSeriesImported()
            }
            onShowMessage(result.formatSummaryPt())
        }
    }
}
