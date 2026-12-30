package com.example.ui.viewmodel

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.model.StrongOccurrence
import com.example.data.model.VerseCommentary
import com.example.data.model.VerseVersionComparison
import com.example.data.repository.EmetRepository
import com.example.domain.ExegeticalFormatter
import com.example.domain.MorphologyDecoder
import com.example.domain.PericopeRangeResolver
import com.example.domain.PortugueseTranslator
import com.example.domain.StrongComparisonCatalog
import com.example.domain.StrongComparisonTermSnapshot
import com.example.domain.StrongComparisonUiState
import com.example.domain.StrongCooccurrenceDisplayItem
import com.example.domain.StrongFamilyCatalog
import com.example.domain.StrongFilterEngine
import com.example.domain.StrongImageInfo
import com.example.domain.StudyCrossLinkEngine
import com.example.domain.TheologicalAndTskCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

internal class LexiconAndStrongCoordinator(
    private val scope: CoroutineScope,
    private val repository: EmetRepository,
    private val readerStateProvider: () -> ReaderUiState,
    private val booksProvider: () -> List<BibleBook>,
    private val translationsProvider: () -> List<BibleTranslation>,
    private val primaryTranslationIdProvider: () -> String,
    private val favoriteStrongCodesProvider: () -> Set<String>,
    private val allStrongEntriesProvider: () -> List<StrongEntry>,
    private val onShowMessage: (String) -> Unit
) {
    private val _selectedStudyVerse = MutableStateFlow<BibleVerse?>(null)
    val selectedStudyVerse: StateFlow<BibleVerse?> = _selectedStudyVerse.asStateFlow()

    private val _selectedVerseVersions = MutableStateFlow<List<VerseVersionComparison>>(emptyList())
    val selectedVerseVersions: StateFlow<List<VerseVersionComparison>> = _selectedVerseVersions.asStateFlow()

    private val _selectedVerseCrossRefTexts = MutableStateFlow<Map<String, String>>(emptyMap())
    val selectedVerseCrossRefTexts: StateFlow<Map<String, String>> = _selectedVerseCrossRefTexts.asStateFlow()

    private val _strongSheet = MutableStateFlow<StrongSheetState?>(null)
    val strongSheet: StateFlow<StrongSheetState?> = _strongSheet.asStateFlow()

    private val _strongComparisonState = MutableStateFlow(StrongComparisonUiState())
    val strongComparisonState: StateFlow<StrongComparisonUiState> = _strongComparisonState.asStateFlow()

    private val _lexiconState = MutableStateFlow(LexiconSearchState())
    val lexiconState: StateFlow<LexiconSearchState> = _lexiconState.asStateFlow()

    private val _isTranslatingStudy = MutableStateFlow(false)
    val isTranslatingStudy: StateFlow<Boolean> = _isTranslatingStudy.asStateFlow()

    private val inProgressStrongCodes = ConcurrentHashMap.newKeySet<String>()
    private var strongComparisonJob: Job? = null
    private var lexiconSearchJob: Job? = null
    private var lexiconTranslationJob: Job? = null
    private var strongLookupJob: Job? = null
    private var verseStudyJob: Job? = null

    fun selectVerseForStudy(verse: BibleVerse) {
        verseStudyJob?.cancel()
        strongLookupJob?.cancel()
        _strongSheet.value = null
        _selectedStudyVerse.value = verse
        _selectedVerseCrossRefTexts.value = emptyMap()
        verseStudyJob = scope.launch {
            val versions = repository.getVerseAcrossAllVersions(
                bookId = verse.bookId,
                chapter = verse.chapter,
                verse = verse.verse
            )
            if (_selectedStudyVerse.value?.id == verse.id) {
                _selectedVerseVersions.value = versions
            }
            launch(Dispatchers.IO) {
                val dbRefs = readerStateProvider().crossRefsByVerse[verse.verse].orEmpty()
                val resolvedRefs = TheologicalAndTskCatalog.resolveTskCrossReferencesForVerse(
                    bookId = verse.bookId,
                    chapter = verse.chapter,
                    verse = verse.verse,
                    verseText = verse.text,
                    dbCrossRefs = dbRefs
                )
                val texts = repository.resolveCrossRefVerseTexts(
                    translationId = primaryTranslationIdProvider(),
                    refs = resolvedRefs
                )
                if (_selectedStudyVerse.value?.id == verse.id) {
                    _selectedVerseCrossRefTexts.value = texts
                }
            }
            val verseComms = readerStateProvider().commentariesByVerse[verse.verse].orEmpty()
                .filter {
                    !it.type.endsWith("_PT") &&
                        (PortugueseTranslator.looksLikeEnglish(it.content) || PortugueseTranslator.looksLikeEnglish(it.title))
                }
            if (verseComms.isNotEmpty()) {
                val updated = mutableListOf<VerseCommentary>()
                for (c in verseComms) {
                    val (tr, changed) = PortugueseTranslator.translateCommentaryIfNeeded(c, allowNetworkDownload = false)
                    if (changed) updated.add(tr)
                }
                if (updated.isNotEmpty()) {
                    repository.importCommentariesBatch(updated)
                }
            }
        }
    }

    fun dismissVerseStudy() {
        verseStudyJob?.cancel()
        _selectedStudyVerse.value = null
        _selectedVerseVersions.value = emptyList()
        _selectedVerseCrossRefTexts.value = emptyMap()
    }

    fun retryTranslateCurrentVerseStudy() {
        val verse = _selectedStudyVerse.value ?: return
        scope.launch(Dispatchers.IO) {
            _isTranslatingStudy.value = true
            try {
                if (!PortugueseTranslator.ensureModelReady(allowNetworkDownload = true)) {
                    onShowMessage("Não foi possível preparar o tradutor. Verifique sua conexão uma vez.")
                    return@launch
                }
                val verseComms = readerStateProvider().commentariesByVerse[verse.verse].orEmpty()
                val updated = mutableListOf<VerseCommentary>()
                for (c in verseComms) {
                    if (PortugueseTranslator.looksLikeEnglish(c.content) || PortugueseTranslator.looksLikeEnglish(c.title)) {
                        val (tr, changed) = PortugueseTranslator.translateCommentaryIfNeeded(
                            item = c,
                            force = true,
                            allowNetworkDownload = true
                        )
                        if (changed) updated.add(tr)
                    }
                }
                if (updated.isNotEmpty()) {
                    repository.importCommentariesBatch(updated)
                    onShowMessage("${updated.size} comentário(s) traduzido(s) para o português!")
                } else {
                    onShowMessage("Os comentários deste versículo já estão em português.")
                }
            } finally {
                _isTranslatingStudy.value = false
            }
        }
    }

    suspend fun loadInterlinearWordsForVerse(bookId: Int, chapter: Int, verse: Int): List<InterlinearWord> {
        return withContext(Dispatchers.IO) {
            runCatching { repository.ensureBookInterlinearReady(bookId) }
            repository.observeChapterInterlinear(bookId, chapter).first().filter { it.verse == verse }
        }
    }

    suspend fun resolveStrongImageInfo(word: InterlinearWord): StrongImageInfo {
        return withContext(Dispatchers.IO) {
            val rawEntry = repository.getStrongByCode(word.strongCode)
            val entry = if (rawEntry != null && !PortugueseTranslator.isStrongTranslated(rawEntry.code)) {
                val (trEntry, changed) = PortugueseTranslator.translateStrongEntryIfNeeded(rawEntry)
                if (changed) repository.importStrongBatch(listOf(trEntry))
                trEntry
            } else {
                rawEntry
            }
            val isHebrew = (entry?.language == "HEBREW") || word.strongCode.uppercase().startsWith("H")
            val morph = MorphologyDecoder.decodeFromEntryOrCode(
                morphCode = word.morphCode,
                entryUsageSummary = entry?.usageSummary,
                isHebrew = isHebrew
            ) ?: MorphologyDecoder.decode(word.morphCode)

            val rawShortDef = ExegeticalFormatter.cleanStrongShortDef(entry?.shortDef.orEmpty())
            val rawDetailed = ExegeticalFormatter.cleanLexicalText(entry?.detailedDef.orEmpty())
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString("; ")
                .take(180)
            val showcaseMatch = TheologicalAndTskCatalog.findDailyHighlightByStrongCode(word.strongCode)
                ?.takeIf { it.bookId == word.bookId && it.chapter == word.chapter && it.verse == word.verse }
            val explanation = showcaseMatch?.originalMeaning?.takeIf { it.isNotBlank() }
                ?: rawShortDef.takeIf { it.isNotBlank() }
                ?: rawDetailed.takeIf { it.isNotBlank() }
                ?: word.glossPt.ifBlank { word.lemma }

            val (_, cleanedUsageRaw) = if (entry != null) {
                ExegeticalFormatter.cleanEtymologyAndUsage(entry.etymology, entry.usageSummary)
            } else {
                null to null
            }
            val semanticDom = entry?.semanticDomain?.trim().orEmpty()
            val contextUsage = buildList {
                if (!cleanedUsageRaw.isNullOrBlank()) add(cleanedUsageRaw)
                if (semanticDom.isNotBlank()) add("Domínio: $semanticDom")
                if (isEmpty() && morph.exegeticalTip.isNotBlank()) add(morph.exegeticalTip)
            }.joinToString(" · ")

            val verseCommentaries = runCatching {
                val chapterComms = repository.observeChapterCommentaries(word.bookId, word.chapter).first()
                PericopeRangeResolver.resolveForSingleVerse(
                    bookId = word.bookId,
                    chapter = word.chapter,
                    verse = word.verse,
                    rawCommentaries = chapterComms
                ).map { it.commentary }
            }.getOrDefault(emptyList())

            val resolvedSense = TheologicalAndTskCatalog.resolveVerseTheologicalSense(
                bookId = word.bookId,
                chapter = word.chapter,
                verse = word.verse,
                verseText = "",
                interlinearWords = listOf(word),
                commentaries = verseCommentaries,
                primaryEntry = entry
            )
            val theologicalSenseText = showcaseMatch?.reflectionPt
                ?: TheologicalAndTskCatalog.conciseTheologicalSenseForImage(resolvedSense)

            StrongImageInfo(
                strongCode = word.strongCode.uppercase(),
                originalText = word.originalText.ifBlank { entry?.lemma.orEmpty() },
                transliteration = word.transliteration.ifBlank { entry?.transliteration.orEmpty() },
                gloss = word.glossPt.ifBlank { word.lemma },
                shortExplanation = explanation,
                morphology = morph.summary,
                contextUsage = contextUsage,
                theologicalSense = theologicalSenseText
            )
        }
    }

    private suspend fun resolveRelatedEntriesForStrong(
        code: String,
        rawEntry: StrongEntry?
    ): List<StrongEntry> = withContext(Dispatchers.IO) {
        val relatedCodes = StrongFamilyCatalog.resolveRelatedCodes(code, rawEntry?.relatedStrongs.orEmpty())
        if (relatedCodes.isEmpty()) return@withContext emptyList()
        val cachedByCanon = allStrongEntriesProvider()
            .associateBy { EmetRepository.canonicalStrongCode(it.code) }
        relatedCodes.mapNotNull { relCode ->
            cachedByCanon[EmetRepository.canonicalStrongCode(relCode)]
                ?: repository.getStrongByCode(relCode)
        }
    }

    fun inspectInterlinearWord(word: InterlinearWord) {
        strongLookupJob?.cancel()
        strongLookupJob = scope.launch {
            val canonicalCode = EmetRepository.canonicalStrongCode(word.strongCode)
            val rawEntry = repository.getStrongByCode(word.strongCode)
            val isHebrew = (rawEntry?.language == "HEBREW") || canonicalCode.startsWith("H")
            val morph = MorphologyDecoder.decodeFromEntryOrCode(
                morphCode = word.morphCode,
                entryUsageSummary = rawEntry?.usageSummary,
                isHebrew = isHebrew
            ) ?: MorphologyDecoder.decode(word.morphCode)

            val (occurrences, totalCount, dist, topGlosses) = loadStrongMetrics(word.strongCode)
            val relatedEntries = resolveRelatedEntriesForStrong(canonicalCode, rawEntry)

            launch(Dispatchers.IO) { repository.recordRecentStrongCode(canonicalCode) }
            _strongSheet.value = StrongSheetState(
                code = canonicalCode,
                entry = rawEntry,
                clickedWord = word,
                morphology = morph,
                occurrences = occurrences,
                totalOccurrenceCount = totalCount.coerceAtLeast(occurrences.size),
                bookDistribution = dist,
                topGlosses = topGlosses,
                selectedBookFilterId = null,
                navigationTrail = emptyList(),
                relatedEntries = relatedEntries
            )

            launch(Dispatchers.IO) {
                val (translatedWord, wordChanged) = PortugueseTranslator.translateInterlinearWordIfNeeded(word)
                if (wordChanged) {
                    repository.importInterlinearBatch(listOf(translatedWord))
                }
                val finalEntry = if (rawEntry != null && !PortugueseTranslator.isStrongTranslated(rawEntry.code)) {
                    val (trEntry, entryChanged) = PortugueseTranslator.translateStrongEntryIfNeeded(rawEntry)
                    if (entryChanged) repository.importStrongBatch(listOf(trEntry))
                    trEntry
                } else {
                    rawEntry
                }
                if (wordChanged || finalEntry != rawEntry) {
                    _strongSheet.update { curr ->
                        if (curr?.code == canonicalCode) {
                            curr.copy(entry = finalEntry, clickedWord = translatedWord)
                        } else {
                            curr
                        }
                    }
                }
            }
        }
    }

    fun inspectStrongCode(code: String, pushToTrail: Boolean = false) {
        strongLookupJob?.cancel()
        strongLookupJob = scope.launch {
            val normalized = EmetRepository.canonicalStrongCode(code)
            if (normalized.isBlank()) return@launch
            val prevState = _strongSheet.value
            val nextTrail = if (pushToTrail && prevState != null && prevState.code != normalized) {
                (prevState.navigationTrail + prevState.code).distinct().takeLast(6)
            } else {
                emptyList()
            }
            launch(Dispatchers.IO) { repository.recordRecentStrongCode(normalized) }
            val rawEntry = repository.getStrongByCode(normalized)
            val isHebrew = (rawEntry?.language == "HEBREW") || normalized.startsWith("H")
            val morph = MorphologyDecoder.decodeFromEntryOrCode(
                morphCode = null,
                entryUsageSummary = rawEntry?.usageSummary,
                isHebrew = isHebrew
            )

            val (occurrences, totalCount, dist, topGlosses) = loadStrongMetrics(normalized)
            val relatedEntries = resolveRelatedEntriesForStrong(normalized, rawEntry)

            _strongSheet.value = StrongSheetState(
                code = normalized,
                entry = rawEntry,
                clickedWord = null,
                morphology = morph,
                occurrences = occurrences,
                totalOccurrenceCount = totalCount.coerceAtLeast(occurrences.size),
                bookDistribution = dist,
                topGlosses = topGlosses,
                selectedBookFilterId = null,
                navigationTrail = nextTrail,
                relatedEntries = relatedEntries
            )

            if (rawEntry != null && !PortugueseTranslator.isStrongTranslated(rawEntry.code)) {
                launch(Dispatchers.IO) {
                    val (trEntry, entryChanged) = PortugueseTranslator.translateStrongEntryIfNeeded(rawEntry)
                    if (entryChanged) {
                        repository.importStrongBatch(listOf(trEntry))
                        _strongSheet.update { curr ->
                            if (curr?.code == normalized) curr.copy(entry = trEntry) else curr
                        }
                    }
                }
            }
        }
    }

    fun navigateStrongTrailTo(trailIndex: Int) {
        val curr = _strongSheet.value ?: return
        val targetCode = curr.navigationTrail.getOrNull(trailIndex) ?: return
        val remainingTrail = curr.navigationTrail.take(trailIndex)
        strongLookupJob?.cancel()
        strongLookupJob = scope.launch {
            val normalized = EmetRepository.canonicalStrongCode(targetCode)
            val rawEntry = repository.getStrongByCode(normalized)
            val isHebrew = (rawEntry?.language == "HEBREW") || normalized.startsWith("H")
            val morph = MorphologyDecoder.decodeFromEntryOrCode(
                morphCode = null,
                entryUsageSummary = rawEntry?.usageSummary,
                isHebrew = isHebrew
            )
            val (occurrences, totalCount, dist, topGlosses) = loadStrongMetrics(normalized)
            val relatedEntries = resolveRelatedEntriesForStrong(normalized, rawEntry)
            _strongSheet.value = StrongSheetState(
                code = normalized,
                entry = rawEntry,
                clickedWord = null,
                morphology = morph,
                occurrences = occurrences,
                totalOccurrenceCount = totalCount.coerceAtLeast(occurrences.size),
                bookDistribution = dist,
                topGlosses = topGlosses,
                selectedBookFilterId = null,
                navigationTrail = remainingTrail,
                relatedEntries = relatedEntries
            )
        }
    }

    private suspend fun loadStrongMetrics(code: String): StrongMetrics = coroutineScope {
        val occDef = async(Dispatchers.IO) { repository.getStrongOccurrences(code) }
        val totalDef = async(Dispatchers.IO) { repository.getStrongTotalOccurrenceCount(code) }
        val distDef = async(Dispatchers.IO) { repository.getStrongBookDistribution(code) }
        val glossDef = async(Dispatchers.IO) { repository.getStrongTopGlosses(code) }
        StrongMetrics(occDef.await(), totalDef.await(), distDef.await(), glossDef.await())
    }

    fun filterStrongOccurrencesByBook(bookId: Int?) {
        val curr = _strongSheet.value ?: return
        val targetCode = curr.code
        val nextBookId = if (curr.selectedBookFilterId == bookId) null else bookId
        scope.launch {
            val filtered = if (nextBookId == null) {
                repository.getStrongOccurrences(targetCode)
            } else {
                repository.getStrongOccurrencesInBook(targetCode, nextBookId)
            }
            _strongSheet.update { st ->
                if (st?.code == targetCode) {
                    st.copy(occurrences = filtered, selectedBookFilterId = nextBookId)
                } else {
                    st
                }
            }
        }
    }

    fun openStrongComparison(codeA: String? = null, codeB: String? = null) {
        val defaultPair = StrongComparisonCatalog.classicPairs.first()
        val resolvedA = codeA?.takeIf { it.isNotBlank() }?.let { EmetRepository.canonicalStrongCode(it) }
            ?: defaultPair.codeA
        val resolvedB = when {
            !codeB.isNullOrBlank() -> EmetRepository.canonicalStrongCode(codeB)
            codeA.isNullOrBlank() -> defaultPair.codeB
            else -> suggestComparisonPartnerCode(resolvedA)
        }
        loadStrongComparisonPair(resolvedA, resolvedB)
    }

    fun setComparisonTermA(code: String) {
        val normA = EmetRepository.canonicalStrongCode(code)
        if (normA.isBlank()) return
        val currB = _strongComparisonState.value.termB?.code
            ?.takeUnless { it.equals(normA, ignoreCase = true) }
            ?: suggestComparisonPartnerCode(normA)
        loadStrongComparisonPair(normA, currB)
    }

    fun setComparisonTermB(code: String) {
        val normB = EmetRepository.canonicalStrongCode(code)
        if (normB.isBlank()) return
        val currA = _strongComparisonState.value.termA?.code
            ?.takeUnless { it.equals(normB, ignoreCase = true) }
            ?: suggestComparisonPartnerCode(normB)
        loadStrongComparisonPair(currA, normB)
    }

    fun swapComparisonTerms() {
        val curr = _strongComparisonState.value
        val codeA = curr.termA?.code ?: return
        val codeB = curr.termB?.code ?: return
        loadStrongComparisonPair(codeB, codeA)
    }

    fun closeStrongComparison() {
        strongComparisonJob?.cancel()
        _strongComparisonState.update { it.copy(isOpen = false, isLoading = false) }
    }

    suspend fun searchStrongsForComparison(query: String): List<StrongEntry> {
        return repository.searchStrong(query, allStrongEntriesProvider())
    }

    private fun suggestComparisonPartnerCode(codeA: String): String {
        val norm = EmetRepository.canonicalStrongCode(codeA)
        StrongComparisonCatalog.classicPairs.firstOrNull {
            it.codeA.equals(norm, ignoreCase = true)
        }?.let { return it.codeB }
        StrongComparisonCatalog.classicPairs.firstOrNull {
            it.codeB.equals(norm, ignoreCase = true)
        }?.let { return it.codeA }
        return if (norm.startsWith("H", ignoreCase = true)) {
            if (norm.equals("H2617", ignoreCase = true)) "H571" else "H2617"
        } else {
            if (norm.equals("G5485", ignoreCase = true)) "G4102" else "G5485"
        }
    }

    private suspend fun buildComparisonSnapshot(code: String): StrongComparisonTermSnapshot {
        val norm = EmetRepository.canonicalStrongCode(code)
        val entry = repository.getStrongByCode(norm)
        val (totalCount, topGlosses) = coroutineScope {
            val totalDef = async(Dispatchers.IO) { repository.getStrongTotalOccurrenceCount(norm) }
            val glossDef = async(Dispatchers.IO) { repository.getStrongTopGlosses(norm) }
            totalDef.await() to glossDef.await()
        }
        val sense = TheologicalAndTskCatalog.resolveTheologicalSense(entry, norm)
        return StrongComparisonTermSnapshot(
            code = norm,
            entry = entry,
            totalOccurrences = totalCount,
            topGlosses = topGlosses,
            theologicalSense = sense
        )
    }

    private fun loadStrongComparisonPair(codeA: String, codeB: String) {
        strongComparisonJob?.cancel()
        _strongComparisonState.update { it.copy(isOpen = true, isLoading = true) }
        strongComparisonJob = scope.launch {
            val (snapA, snapB) = coroutineScope {
                val defA = async(Dispatchers.IO) { buildComparisonSnapshot(codeA) }
                val defB = async(Dispatchers.IO) { buildComparisonSnapshot(codeB) }
                defA.await() to defB.await()
            }

            val isCrossTestament = snapA.isHebrew != snapB.isHebrew
            val (coTotal, coItems) = if (!isCrossTestament && !snapA.code.equals(snapB.code, ignoreCase = true)) {
                loadEnrichedCooccurrences(snapA.code, snapB.code)
            } else {
                0 to emptyList()
            }

            _strongComparisonState.value = StrongComparisonUiState(
                isOpen = true,
                isLoading = false,
                termA = snapA,
                termB = snapB,
                cooccurrenceTotalCount = coTotal,
                cooccurrences = coItems,
                isCrossTestamentPair = isCrossTestament
            )
        }
    }

    fun retryTranslateCurrentStrong() {
        val curr = _strongSheet.value ?: return
        val entry = curr.entry ?: return
        scope.launch(Dispatchers.IO) {
            _isTranslatingStudy.value = true
            try {
                if (!PortugueseTranslator.ensureModelReady(allowNetworkDownload = true)) {
                    onShowMessage("Tradutor indisponível no momento.")
                    return@launch
                }
                val (tr, changed) = PortugueseTranslator.translateStrongEntryIfNeeded(
                    entry = entry,
                    force = true,
                    allowNetworkDownload = true
                )
                if (changed) {
                    repository.importStrongBatch(listOf(tr))
                    _strongSheet.update { it?.copy(entry = tr) }
                    onShowMessage("Verbete ${entry.code} traduzido!")
                }
            } finally {
                _isTranslatingStudy.value = false
            }
        }
    }

    fun dismissStrongSheet() {
        strongLookupJob?.cancel()
        _strongSheet.value = null
    }

    fun selectReferenceTab(tab: ReferenceTab) {
        _lexiconState.value = _lexiconState.value.copy(activeTab = tab)
        refreshLexiconSearch()
    }

    fun updateLexiconQuery(query: String) {
        _lexiconState.value = _lexiconState.value.copy(query = query)
        refreshLexiconSearch(debounceMs = 180L)
    }

    fun updateVerseTestamentFilter(filter: String) {
        _lexiconState.update {
            it.copy(
                testamentFilter = filter,
                divisionFilter = "ALL",
                bookFilterId = null
            )
        }
        refreshLexiconSearch()
    }

    fun updateVerseDivisionFilter(division: String) {
        val nextTestament = when (division) {
            "PENTATEUCH", "HISTORICAL", "WISDOM", "PROPHETS" -> "AT"
            "GOSPELS", "EPISTLES", "REVELATION" -> "NT"
            else -> _lexiconState.value.testamentFilter
        }
        _lexiconState.update {
            it.copy(
                testamentFilter = nextTestament,
                divisionFilter = if (it.divisionFilter == division) "ALL" else division,
                bookFilterId = null
            )
        }
        refreshLexiconSearch()
    }

    fun updateVerseBookFilter(bookId: Int?) {
        val nextTestament = when {
            bookId == null -> _lexiconState.value.testamentFilter
            bookId <= 39 -> "AT"
            else -> "NT"
        }
        _lexiconState.update {
            it.copy(
                testamentFilter = nextTestament,
                divisionFilter = "ALL",
                bookFilterId = if (it.bookFilterId == bookId) null else bookId
            )
        }
        refreshLexiconSearch()
    }

    fun toggleIgnorePunctuation() {
        _lexiconState.update { it.copy(ignorePunctuation = !it.ignorePunctuation) }
        refreshLexiconSearch()
    }

    fun updateLexiconLanguageFilter(lang: String) {
        _lexiconState.value = _lexiconState.value.copy(languageFilter = lang)
        refreshLexiconSearch()
    }

    fun toggleOnlyFavoriteStrongs() {
        _lexiconState.update { it.copy(onlyFavoriteStrongs = !it.onlyFavoriteStrongs) }
        refreshLexiconSearch()
    }

    fun updateStrongPosFilter(pos: String) {
        _lexiconState.update { it.copy(posFilter = pos) }
        refreshLexiconSearch()
    }

    fun toggleOnlyTheologicalStrongs() {
        _lexiconState.update { it.copy(onlyTheological = !it.onlyTheological) }
        refreshLexiconSearch()
    }

    fun toggleOnlyDetailedStrongs() {
        _lexiconState.update { it.copy(onlyDetailed = !it.onlyDetailed) }
        refreshLexiconSearch()
    }

    fun toggleDeduplicateStrongCodes() {
        _lexiconState.update { it.copy(deduplicateCodes = !it.deduplicateCodes) }
        refreshLexiconSearch()
    }

    fun clearStrongFilters() {
        _lexiconState.update {
            it.copy(
                query = "",
                languageFilter = "ALL",
                onlyFavoriteStrongs = false,
                posFilter = "ALL",
                onlyTheological = false,
                onlyDetailed = false,
                deduplicateCodes = true
            )
        }
        refreshLexiconSearch()
    }

    fun updateTheologicalCategoryFilter(category: String) {
        _lexiconState.update { it.copy(theologicalCategoryFilter = category) }
        refreshLexiconSearch()
    }

    fun refreshLexiconSearch(debounceMs: Long = 0L) {
        lexiconSearchJob?.cancel()
        lexiconSearchJob = scope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            val st = _lexiconState.value
            when (st.activeTab) {
                ReferenceTab.VERSES -> {
                    val verses = if (st.query.trim().length >= 2) {
                        repository.searchVerses(
                            translationId = primaryTranslationIdProvider(),
                            query = st.query,
                            testamentFilter = st.testamentFilter,
                            divisionFilter = st.divisionFilter,
                            bookFilterId = st.bookFilterId,
                            ignorePunctuation = st.ignorePunctuation
                        )
                    } else {
                        emptyList()
                    }
                    _lexiconState.value = _lexiconState.value.copy(verseResults = verses)
                }
                ReferenceTab.LEXICONS -> {
                    val trimmedQuery = st.query.trim()
                    val allStrong = allStrongEntriesProvider()
                    val multiPair = StudyCrossLinkEngine.parseMultiStrongQuery(trimmedQuery)
                    if (multiPair != null) {
                        val (codeA, codeB) = multiPair
                        val entryA = repository.getStrongByCode(codeA)
                        val entryB = repository.getStrongByCode(codeB)
                        val sameTestament = codeA.first().equals(codeB.first(), ignoreCase = true)
                        val (coTotal, coItems) = if (sameTestament) {
                            loadEnrichedCooccurrences(codeA, codeB)
                        } else {
                            0 to emptyList()
                        }
                        _lexiconState.value = _lexiconState.value.copy(
                            strongResults = listOfNotNull(entryA, entryB),
                            multiStrongPair = multiPair,
                            multiStrongCooccurrenceTotal = coTotal,
                            multiStrongCooccurrences = coItems
                        )
                        return@launch
                    }
                    val dbResults = if (trimmedQuery.isBlank()) {
                        allStrong.ifEmpty { repository.searchStrong("") }
                    } else {
                        repository.searchStrong(trimmedQuery, allStrong)
                    }
                    val showcaseBonus = if (trimmedQuery.length >= 2) {
                        TheologicalAndTskCatalog.findDailyHighlightsMatchingQuery(trimmedQuery)
                            .mapNotNull { repository.getStrongByCode(it.strongCode) }
                    } else {
                        emptyList()
                    }
                    val theologicalBonus = if (trimmedQuery.length >= 3) {
                        val cachedByCanon = allStrong.associateBy { EmetRepository.canonicalStrongCode(it.code) }
                        TheologicalAndTskCatalog.searchDictionary(trimmedQuery, "Todos")
                            .take(6)
                            .flatMap { it.strongCodes }
                            .distinct()
                            .mapNotNull { code ->
                                cachedByCanon[EmetRepository.canonicalStrongCode(code)]
                                    ?: repository.getStrongByCode(code)
                            }
                    } else {
                        emptyList()
                    }
                    val familyBonus = if (trimmedQuery.matches(Regex("^[HGhg]0*\\d+[A-Za-z]?$"))) {
                        val cachedByCanon = allStrong.associateBy { EmetRepository.canonicalStrongCode(it.code) }
                        StrongFamilyCatalog.resolveRelatedCodes(trimmedQuery)
                            .mapNotNull { relCode ->
                                cachedByCanon[EmetRepository.canonicalStrongCode(relCode)]
                                    ?: repository.getStrongByCode(relCode)
                            }
                    } else {
                        emptyList()
                    }
                    val raw = (showcaseBonus + theologicalBonus + dbResults + familyBonus)
                    val favCodes = favoriteStrongCodesProvider()
                    val filtered = StrongFilterEngine.applyFilters(
                        entries = raw,
                        query = trimmedQuery,
                        languageFilter = st.languageFilter,
                        onlyFavorites = st.onlyFavoriteStrongs,
                        favoriteCodes = favCodes,
                        posFilter = st.posFilter,
                        onlyTheological = st.onlyTheological,
                        onlyDetailed = st.onlyDetailed,
                        deduplicateCodes = st.deduplicateCodes
                    )
                    _lexiconState.value = _lexiconState.value.copy(
                        strongResults = filtered,
                        multiStrongPair = null,
                        multiStrongCooccurrenceTotal = 0,
                        multiStrongCooccurrences = emptyList()
                    )

                    val englishBatch = filtered
                        .asSequence()
                        .filter { entry ->
                            !PortugueseTranslator.isStrongTranslated(entry.code) &&
                                entry.code !in inProgressStrongCodes &&
                                (PortugueseTranslator.looksLikeEnglish(entry.shortDef) ||
                                    PortugueseTranslator.looksLikeEnglish(entry.detailedDef))
                        }
                        .take(10)
                        .toList()
                    if (englishBatch.isNotEmpty()) {
                        lexiconTranslationJob?.cancel()
                        lexiconTranslationJob = launch(Dispatchers.IO) {
                            val codes = englishBatch.map { it.code }
                            inProgressStrongCodes.addAll(codes)
                            try {
                                val updated = mutableListOf<StrongEntry>()
                                for (entry in englishBatch) {
                                    val (tr, changed) = PortugueseTranslator.translateStrongEntryIfNeeded(entry)
                                    if (changed) updated.add(tr)
                                }
                                if (updated.isNotEmpty()) {
                                    repository.importStrongBatch(updated)
                                    val byCode = updated.associateBy { it.code }
                                    _lexiconState.update { curr ->
                                        curr.copy(strongResults = curr.strongResults.map { byCode[it.code] ?: it })
                                    }
                                }
                            } finally {
                                inProgressStrongCodes.removeAll(codes.toSet())
                            }
                        }
                    }
                }
                ReferenceTab.THEOLOGICAL_DICTIONARY -> {
                    val results = TheologicalAndTskCatalog.searchDictionary(
                        query = st.query,
                        categoryFilter = st.theologicalCategoryFilter
                    )
                    _lexiconState.update { it.copy(theologicalResults = results) }
                }
                ReferenceTab.ASSISTANT -> {
                    // Handled independently by OfflineBiblicalAssistantEngine inside EmetViewModel
                }
            }
        }
    }

    private suspend fun loadEnrichedCooccurrences(
        codeA: String,
        codeB: String
    ): Pair<Int, List<StrongCooccurrenceDisplayItem>> {
        val (total, rawVerses) = repository.getStrongCooccurrences(codeA, codeB)
        val booksMap = booksProvider().associateBy { it.id }
        val primaryTransId = primaryTranslationIdProvider()
        val transMap = translationsProvider().associateBy { it.id }
        val enriched = withContext(Dispatchers.IO) {
            val transOrder = if (primaryTransId != EmetSeedCatalog.DEFAULT_TRANSLATION_ID) {
                listOf(primaryTransId, EmetSeedCatalog.DEFAULT_TRANSLATION_ID)
            } else {
                listOf(primaryTransId)
            }
            val chapterCache = HashMap<Pair<Int, Int>, Map<Int, BibleVerse>>()
            rawVerses.groupBy { it.bookId to it.chapter }.keys.forEach { (bId, ch) ->
                val rows = repository.getChapterAcrossTranslations(transOrder, bId, ch)
                val resolvedByVerse = HashMap<Int, BibleVerse>()
                for (row in rows) {
                    val existing = resolvedByVerse[row.verse]
                    if (existing == null || row.translationId == primaryTransId) {
                        resolvedByVerse[row.verse] = row
                    }
                }
                chapterCache[bId to ch] = resolvedByVerse
            }
            rawVerses.map { hit ->
                val verseObj = chapterCache[hit.bookId to hit.chapter]?.get(hit.verse)
                val bookName = booksMap[hit.bookId]?.name ?: "Livro ${hit.bookId}"
                val transShort = verseObj?.translationId?.let { transMap[it]?.shortName }
                    ?: transMap[primaryTransId]?.shortName
                    ?: "KJF"
                StrongCooccurrenceDisplayItem(
                    bookId = hit.bookId,
                    chapter = hit.chapter,
                    verse = hit.verse,
                    referenceLabel = "$bookName ${hit.chapter}:${hit.verse}",
                    verseText = verseObj?.text?.trim().orEmpty(),
                    translationShortName = transShort,
                    originalTextA = hit.originalTextA.trim(),
                    glossPtA = hit.glossPtA.trim(),
                    originalTextB = hit.originalTextB.trim(),
                    glossPtB = hit.glossPtB.trim()
                )
            }
        }
        return total to enriched
    }

    private data class StrongMetrics(
        val occurrences: List<StrongOccurrence>,
        val totalCount: Int,
        val distribution: List<com.example.data.model.StrongBookDistribution>,
        val topGlosses: List<com.example.data.model.StrongGlossStat>
    )
}
