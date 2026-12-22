package com.example.domain

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.EmetDao
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.CrossReference
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.model.VerseCommentary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.GZIPInputStream

data class BundledBibleSpec(
    val id: String,
    val shortName: String,
    val fullName: String,
    val assetPath: String
)

data class BundledBiblesIndexProgress(
    val installedCount: Int = 0,
    val totalCount: Int = 0,
    val activeShortName: String? = null
) {
    val isIndexing: Boolean
        get() = totalCount > 0 && installedCount < totalCount && activeShortName != null
}

/**
 * Instalador dos recursos bíblicos 100% em Português (PT-BR) embutidos de fábrica no APK/AAB
 * em `assets/estudos_ptbr/`:
 * - `kjf_bible_ptbr.tsv.gz`: Bíblia King James Fiel 1611 (KJF) completa (66 livros, 31.102 versículos) como tradução padrão do app
 * - `bibles/<versao>_bible_ptbr.tsv.gz`: Todas as demais 9 Bíblias completas em PT-BR (NVI, NVT, ARA, ARC, ACF, KJA, NAA, NTLH, AA)
 * - `originals_verses_ptbr.tsv.gz`: Todos os 39 livros do Antigo Testamento Hebraico (WLC, 23.261 versículos) e todos os 27 livros do Novo Testamento Grego (SBLGNT, 7.949 versículos)
 * - `interlinear_books/book_1.tsv.gz` .. `book_66.tsv.gz`: Interlinear palavra por palavra dos 66 livros (447.379 palavras) com glosas 100% em português, códigos Strong e morfologia
 * - `strong_lexicon_ptbr.tsv.gz`: Todos os verbetes Strong Hebraico (H1..H8674) e Grego (G1..G5624) já traduzidos para o português
 * - `commentaries_ptbr.tsv.gz`: Comentários exegéticos versículo a versículo (Matthew Henry & Jamieson-Fausset-Brown) em português
 * - `tsk_crossrefs_ptbr.tsv.gz`: Referências cruzadas temáticas (TSK) em português
 */
object BundledPortugueseStudyInstaller {

    private const val PREFS_NAME = "emet_bundled_pt_studies_prefs"
    private const val KEY_INSTALLED_VERSION = "bundled_pt_studies_version"
    private const val KEY_WIPED_FOR_VERSION = "wiped_for_version"
    private const val KEY_COMPLETED_INTERLINEAR_BOOKS = "completed_interlinear_books_v8"
    private const val KEY_COMPLETED_BUNDLED_BIBLES = "completed_bundled_bibles_v2"
    private const val KEY_AQUIFER_NOTES_VERSION = "aquifer_study_notes_version"
    private const val KEY_STRONG_CLEAN_VERSION = "bundled_strong_clean_version"
    private const val KEY_INTERLINEAR_CLEAN_VERSION = "bundled_interlinear_clean_version"
    private const val CURRENT_BUNDLED_VERSION = 8
    private const val CURRENT_AQUIFER_NOTES_VERSION = 1
    private const val CURRENT_STRONG_CLEAN_VERSION = 5
    private const val CURRENT_INTERLINEAR_CLEAN_VERSION = 6
    private const val AQUIFER_SOURCE_NAME = "Aquifer / Tyndale (PT-BR)"
    private const val TAG = "EmetBundledInstaller"

    private const val ASSET_DIR = "estudos_ptbr"
    private const val BIBLES_ASSET_DIR = "$ASSET_DIR/bibles"
    private const val KJF_BIBLE_ASSET = "$ASSET_DIR/kjf_bible_ptbr.tsv.gz"
    private const val ORIGINALS_VERSES_ASSET = "$ASSET_DIR/originals_verses_ptbr.tsv.gz"
    private const val INTERLINEAR_BOOKS_DIR = "$ASSET_DIR/interlinear_books"
    private const val STRONG_ASSET = "$ASSET_DIR/strong_lexicon_ptbr.tsv.gz"
    private const val COMMENTARIES_ASSET = "$ASSET_DIR/commentaries_ptbr.tsv.gz"
    private const val AQUIFER_STUDY_NOTES_ASSET = "$ASSET_DIR/aquifer_study_notes_ptbr.tsv.gz"
    private const val CROSSREFS_ASSET = "$ASSET_DIR/tsk_crossrefs_ptbr.tsv.gz"

    val bundledExtraBibles: List<BundledBibleSpec> = listOf(
        BundledBibleSpec("NVI", "NVI", "Nova Versão Internacional (NVI)", "$BIBLES_ASSET_DIR/nvi_bible_ptbr.tsv.gz"),
        BundledBibleSpec("NVT", "NVT", "Nova Versão Transformadora (NVT)", "$BIBLES_ASSET_DIR/nvt_bible_ptbr.tsv.gz"),
        BundledBibleSpec("ARA", "ARA", "Almeida Revista e Atualizada (ARA)", "$BIBLES_ASSET_DIR/ara_bible_ptbr.tsv.gz"),
        BundledBibleSpec("ARC", "ARC", "Almeida Revista e Corrigida (ARC)", "$BIBLES_ASSET_DIR/arc_bible_ptbr.tsv.gz"),
        BundledBibleSpec("ACF", "ACF", "Almeida Corrigida Fiel (ACF)", "$BIBLES_ASSET_DIR/acf_bible_ptbr.tsv.gz"),
        BundledBibleSpec("KJA", "King James", "King James Atualizada (KJA)", "$BIBLES_ASSET_DIR/kja_bible_ptbr.tsv.gz"),
        BundledBibleSpec("NAA", "NAA", "Nova Almeida Atualizada (NAA)", "$BIBLES_ASSET_DIR/naa_bible_ptbr.tsv.gz"),
        BundledBibleSpec("NTLH", "NTLH", "Nova Tradução na Linguagem de Hoje (NTLH)", "$BIBLES_ASSET_DIR/ntlh_bible_ptbr.tsv.gz"),
        BundledBibleSpec("AA", "Almeida Antiga", "Almeida Revisada Imprensa Bíblica (AA)", "$BIBLES_ASSET_DIR/aa_bible_ptbr.tsv.gz")
    )

    val bundledBibleIds: Set<String> = (listOf(EmetSeedCatalog.KJF_ID) + bundledExtraBibles.map { it.id }).toSet()

    private val installerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val upgradeWipeMutex = Mutex()
    private val bookInstallMutex = Mutex()
    private val bibleInstallMutex = Mutex()
    private val installedInterlinearBooks: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    private val installedBundledBibles: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val _readyInterlinearBooksFlow = kotlinx.coroutines.flow.MutableStateFlow<Set<Int>>(emptySet())
    val readyInterlinearBooksFlow: kotlinx.coroutines.flow.StateFlow<Set<Int>> = _readyInterlinearBooksFlow
    private val _readyBundledBiblesFlow = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())
    val readyBundledBiblesFlow: kotlinx.coroutines.flow.StateFlow<Set<String>> = _readyBundledBiblesFlow
    private val _bundledBiblesProgressFlow = kotlinx.coroutines.flow.MutableStateFlow(
        BundledBiblesIndexProgress(installedCount = 0, totalCount = bundledExtraBibles.size, activeShortName = null)
    )
    val bundledBiblesProgressFlow: kotlinx.coroutines.flow.StateFlow<BundledBiblesIndexProgress> = _bundledBiblesProgressFlow
    private val priorityBookOverride = AtomicInteger(0)
    private val priorityBibleOverride = AtomicReference<String?>(null)
    private val backgroundInstallerRunning = java.util.concurrent.atomic.AtomicBoolean(false)

    fun getBundledCompletedStudyIds(): Set<String> = bundledBibleIds + setOf(
        "LEX_HEB_FULL",
        "LEX_GRK_FULL",
        "TSK_XREF_FULL",
        "COMM_MATTHEW_HENRY",
        "COMM_JFB",
        EmetSeedCatalog.SBLGNT_ID,
        EmetSeedCatalog.WLC_ID
    )

    fun isBundledExtraBible(translationId: String): Boolean {
        val norm = translationId.trim().uppercase()
        return bundledExtraBibles.any { it.id == norm }
    }

    fun isBundledBibleReady(translationId: String): Boolean {
        val norm = translationId.trim().uppercase()
        return norm == EmetSeedCatalog.KJF_ID || norm in installedBundledBibles
    }

    private fun markBundledBibleReadyInMemory(translationId: String) {
        val norm = translationId.trim().uppercase()
        if (installedBundledBibles.add(norm)) {
            _readyBundledBiblesFlow.value = installedBundledBibles.toSet()
        }
        val extraDone = bundledExtraBibles.count { it.id in installedBundledBibles }
        val currActive = _bundledBiblesProgressFlow.value.activeShortName
        _bundledBiblesProgressFlow.value = BundledBiblesIndexProgress(
            installedCount = extraDone,
            totalCount = bundledExtraBibles.size,
            activeShortName = if (extraDone >= bundledExtraBibles.size) null else currActive
        )
    }

    private fun loadCompletedBundledBiblesFromPrefs(prefs: SharedPreferences): Set<String> {
        return prefs.getStringSet(KEY_COMPLETED_BUNDLED_BIBLES, emptySet())
            .orEmpty()
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun saveCompletedBundledBibleToPrefs(prefs: SharedPreferences, translationId: String) {
        markBundledBibleReadyInMemory(translationId)
        val merged = (loadCompletedBundledBiblesFromPrefs(prefs) + installedBundledBibles).toHashSet()
        prefs.edit().putStringSet(KEY_COMPLETED_BUNDLED_BIBLES, merged).apply()
    }

    fun isBookInterlinearReady(bookId: Int): Boolean = bookId in installedInterlinearBooks

    private fun markBookReadyInMemory(bookId: Int) {
        if (installedInterlinearBooks.add(bookId)) {
            _readyInterlinearBooksFlow.value = installedInterlinearBooks.toSet()
        }
    }

    private fun openBundledTsvReader(context: Context, assetPath: String): BufferedReader? {
        val strippedPath = assetPath.removeSuffix(".gz")
        val candidates = if (strippedPath != assetPath) {
            listOf(strippedPath, assetPath)
        } else {
            listOf(assetPath)
        }
        var lastError: Throwable? = null
        for (candidate in candidates) {
            try {
                val rawStream = context.assets.open(candidate)
                val bis = java.io.BufferedInputStream(rawStream, 16 * 1024)
                bis.mark(4)
                val b0 = bis.read()
                val b1 = bis.read()
                bis.reset()
                val isGzip = (b0 == 0x1f && b1 == 0x8b)
                val textStream = if (isGzip) GZIPInputStream(bis, 16 * 1024) else bis
                return BufferedReader(InputStreamReader(textStream, Charsets.UTF_8), 32 * 1024)
            } catch (t: Throwable) {
                lastError = t
            }
        }
        android.util.Log.e(TAG, "Falha ao abrir asset embutido: $assetPath", lastError)
        return null
    }

    private fun loadCompletedBooksFromPrefs(prefs: SharedPreferences): Set<Int> {
        return prefs.getStringSet(KEY_COMPLETED_INTERLINEAR_BOOKS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 1..66 }
            .toSet()
    }

    private fun saveCompletedBookToPrefs(prefs: SharedPreferences, bookId: Int) {
        markBookReadyInMemory(bookId)
        val merged = (loadCompletedBooksFromPrefs(prefs) + installedInterlinearBooks)
            .map { it.toString() }
            .toHashSet()
        prefs.edit().putStringSet(KEY_COMPLETED_INTERLINEAR_BOOKS, merged).apply()
    }

    private suspend fun ensureUpgradeWipeDone(appCtx: Context, dao: EmetDao) {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val needsWipe = prefs.getInt(KEY_WIPED_FOR_VERSION, 0) < CURRENT_BUNDLED_VERSION ||
            prefs.getInt(KEY_INTERLINEAR_CLEAN_VERSION, 0) < CURRENT_INTERLINEAR_CLEAN_VERSION
        if (!needsWipe) {
            return
        }
        upgradeWipeMutex.withLock {
            val stillNeedsWipe = prefs.getInt(KEY_WIPED_FOR_VERSION, 0) < CURRENT_BUNDLED_VERSION ||
                prefs.getInt(KEY_INTERLINEAR_CLEAN_VERSION, 0) < CURRENT_INTERLINEAR_CLEAN_VERSION
            if (!stillNeedsWipe) {
                return@withLock
            }
            dao.deleteAllInterlinearWords()
            installedInterlinearBooks.clear()
            _readyInterlinearBooksFlow.value = emptySet()
            prefs.edit()
                .remove(KEY_COMPLETED_INTERLINEAR_BOOKS)
                .putInt(KEY_WIPED_FOR_VERSION, CURRENT_BUNDLED_VERSION)
                .putInt(KEY_INTERLINEAR_CLEAN_VERSION, CURRENT_INTERLINEAR_CLEAN_VERSION)
                .apply()
        }
    }

    suspend fun installBundledStudiesIfNeeded(
        context: Context,
        dao: EmetDao,
        priorityBookId: Int = 43
    ) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val installedVersion = prefs.getInt(KEY_INSTALLED_VERSION, 0)
        val needsFullReplace = installedVersion < CURRENT_BUNDLED_VERSION

        // 0. Executa a limpeza de versão antes de qualquer leitura/inserção do interlinear (evita race condition)
        ensureUpgradeWipeDone(appCtx, dao)

        val kjfCount = dao.countVersesForTranslation(EmetSeedCatalog.KJF_ID)
        val wlcCount = dao.countVersesForTranslation(EmetSeedCatalog.WLC_ID)
        val sblgntCount = dao.countVersesForTranslation(EmetSeedCatalog.SBLGNT_ID)
        val strongCount = dao.countStrongEntries()
        val commentaryCount = dao.countCommentaries()
        val crossRefCount = dao.countCrossReferences()

        // 1. Garante imediatamente o Interlinear do livro atual do leitor (+ Gênesis, Salmos e João) em transação atômica
        val immediateBooks = listOf(priorityBookId.coerceIn(1, 66), 1, 43, 19).distinct()
        for (bId in immediateBooks) {
            ensureBookInterlinearInstalled(appCtx, dao, bId)
        }

        // 2. Garante a tradução padrão King James Fiel 1611 (KJF) completa (31.102 versículos) em transação única
        val kjfReady = if (needsFullReplace || kjfCount < 28_000) {
            installBundledKjfBible(appCtx, dao) > 0
        } else {
            true
        }

        // 3. Garante os Textos Originais completos: Hebraico WLC (23.261 v.) e Grego SBLGNT (7.949 v.)
        val originalsReady = if (needsFullReplace || wlcCount < 22_000 || sblgntCount < 7_500) {
            installBundledOriginalsVerses(appCtx, dao) > 0
        } else {
            true
        }

        // 4. Substitui todos os verbetes Strong pelos verbetes revisados em português natural
        val installedStrongCleanVersion = prefs.getInt(KEY_STRONG_CLEAN_VERSION, 0)
        val strongReady = if (needsFullReplace || installedStrongCleanVersion < CURRENT_STRONG_CLEAN_VERSION || strongCount < 14_000) {
            val installedStrongCount = installBundledStrongLexicon(appCtx, dao)
            if (installedStrongCount > 0) {
                prefs.edit().putInt(KEY_STRONG_CLEAN_VERSION, CURRENT_STRONG_CLEAN_VERSION).apply()
            }
            installedStrongCount > 0
        } else {
            true
        }

        // 5. Substitui comentários em inglês pelos comentários exegéticos 100% em português
        val commentariesReady = if (needsFullReplace || commentaryCount < 1_000) {
            installBundledCommentaries(appCtx, dao) > 0
        } else {
            true
        }

        // 5.5 Instala as 16.921 notas de estudo versículo a versículo Aquifer / Tyndale (PT-BR, CC BY-SA 4.0)
        val installedAquiferVersion = prefs.getInt(KEY_AQUIFER_NOTES_VERSION, 0)
        val aquiferCount = if (installedAquiferVersion >= CURRENT_AQUIFER_NOTES_VERSION && !needsFullReplace) {
            dao.countCommentariesBySource(AQUIFER_SOURCE_NAME)
        } else {
            0
        }
        if (needsFullReplace || installedAquiferVersion < CURRENT_AQUIFER_NOTES_VERSION || aquiferCount < 15_000) {
            if (installBundledAquiferStudyNotes(appCtx, dao) > 0) {
                prefs.edit().putInt(KEY_AQUIFER_NOTES_VERSION, CURRENT_AQUIFER_NOTES_VERSION).apply()
            }
        }

        // 6. Instala as referências cruzadas TSK 100% em português
        val crossRefsReady = if (needsFullReplace || crossRefCount < 1_000) {
            installBundledCrossReferences(appCtx, dao) > 0
        } else {
            true
        }

        if (kjfReady && originalsReady && strongReady && commentariesReady && crossRefsReady) {
            prefs.edit().putInt(KEY_INSTALLED_VERSION, CURRENT_BUNDLED_VERSION).apply()
        }

        // 6.5 Garante que todas as 9 Bíblias PT-BR extras embutidas apareçam imediatamente no seletor
        // e inicia a indexação não bloqueante em segundo plano (sem concorrência de lock no SQLite)
        val existingById = dao.getAllTranslationsOnce().associateBy { it.id.uppercase() }
        val persistedCompletedBibles = loadCompletedBundledBiblesFromPrefs(prefs)
        val placeholderMeta = mutableListOf<BibleTranslation>()
        for (spec in bundledExtraBibles) {
            val existing = existingById[spec.id]
            val actualCount = if (existing != null && spec.id in persistedCompletedBibles) {
                dao.countVersesForTranslation(spec.id)
            } else {
                0
            }
            if (spec.id in persistedCompletedBibles && actualCount >= 28_000) {
                saveCompletedBundledBibleToPrefs(prefs, spec.id)
            } else if (existing == null) {
                placeholderMeta.add(
                    BibleTranslation(
                        id = spec.id,
                        shortName = spec.shortName,
                        fullName = spec.fullName,
                        language = "pt-BR",
                        sourceLabel = "Biblioteca Emet",
                        isOriginal = false,
                        verseCount = 0
                    )
                )
            }
        }
        if (placeholderMeta.isNotEmpty()) {
            dao.insertTranslations(placeholderMeta)
        }

        val pendingExtraBibles = bundledExtraBibles.filter { it.id !in installedBundledBibles }
        val needsBackgroundWork = pendingExtraBibles.isNotEmpty() || installedInterlinearBooks.size < 66
        if (needsBackgroundWork && backgroundInstallerRunning.compareAndSet(false, true)) {
            installerScope.launch {
                try {
                    // Fase 1: Descompacta primeiro todas as 9 Bíblias PT-BR embutidas (priorizando qualquer versão ou livro pedido pelo leitor)
                    for (spec in bundledExtraBibles) {
                        val priorityId = priorityBibleOverride.getAndSet(null)
                        if (priorityId != null && priorityId !in installedBundledBibles) {
                            ensureBundledTranslationInstalled(appCtx, dao, priorityId)
                        }
                        val requestedBook = priorityBookOverride.getAndSet(0)
                        if (requestedBook in 1..66 && requestedBook !in installedInterlinearBooks) {
                            ensureBookInterlinearInstalled(appCtx, dao, requestedBook)
                        }
                        if (spec.id !in installedBundledBibles) {
                            ensureBundledTranslationInstalled(appCtx, dao, spec.id)
                        }
                    }
                    _bundledBiblesProgressFlow.value = BundledBiblesIndexProgress(
                        installedCount = bundledExtraBibles.count { it.id in installedBundledBibles },
                        totalCount = bundledExtraBibles.size,
                        activeShortName = null
                    )

                    // Fase 2: Indexa os demais livros interlineares (1..66) sem disputar lock com as Bíblias
                    for (bId in 1..66) {
                        val requested = priorityBookOverride.getAndSet(0)
                        if (requested in 1..66 && requested !in installedInterlinearBooks) {
                            ensureBookInterlinearInstalled(appCtx, dao, requested)
                        }
                        if (bId !in installedInterlinearBooks) {
                            ensureBookInterlinearInstalled(appCtx, dao, bId)
                        }
                    }
                } finally {
                    _bundledBiblesProgressFlow.value = BundledBiblesIndexProgress(
                        installedCount = bundledExtraBibles.count { it.id in installedBundledBibles },
                        totalCount = bundledExtraBibles.size,
                        activeShortName = null
                    )
                    backgroundInstallerRunning.set(false)
                }
            }
        } else {
            _bundledBiblesProgressFlow.value = BundledBiblesIndexProgress(
                installedCount = bundledExtraBibles.count { it.id in installedBundledBibles },
                totalCount = bundledExtraBibles.size,
                activeShortName = null
            )
        }
    }

    /**
     * Garante que uma tradução PT-BR embutida (ex.: NVI, NVT, ARA, ARC, ACF, KJA, NAA, NTLH, AA)
     * esteja gravada no Room imediatamente sob demanda (~400ms em transação atômica), sem precisar de internet.
     */
    suspend fun ensureBundledTranslationInstalled(
        context: Context,
        dao: EmetDao,
        translationId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val norm = translationId.trim().uppercase()
        if (norm == EmetSeedCatalog.KJF_ID) return@withContext true
        val spec = bundledExtraBibles.firstOrNull { it.id == norm } ?: return@withContext false
        if (norm in installedBundledBibles) return@withContext true

        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        priorityBibleOverride.set(norm)

        val alreadyUpToDate = norm in loadCompletedBundledBiblesFromPrefs(prefs) &&
            dao.countVersesForTranslation(norm) >= 28_000
        if (alreadyUpToDate) {
            saveCompletedBundledBibleToPrefs(prefs, norm)
            return@withContext true
        }

        _bundledBiblesProgressFlow.value = BundledBiblesIndexProgress(
            installedCount = bundledExtraBibles.count { it.id in installedBundledBibles },
            totalCount = bundledExtraBibles.size,
            activeShortName = spec.shortName
        )

        // Parsing fora do mutex para máxima responsividade
        val verses = parseBundledBibleTsv(appCtx, spec.assetPath, spec.id)
        if (verses.isEmpty()) return@withContext false

        bibleInstallMutex.withLock {
            if (norm in installedBundledBibles) return@withLock
            if (norm in loadCompletedBundledBiblesFromPrefs(prefs) && dao.countVersesForTranslation(norm) >= 28_000) {
                saveCompletedBundledBibleToPrefs(prefs, norm)
                return@withLock
            }
            dao.replaceTranslationWithVerses(
                translation = BibleTranslation(
                    id = spec.id,
                    shortName = spec.shortName,
                    fullName = spec.fullName,
                    language = "pt-BR",
                    sourceLabel = "Biblioteca Emet",
                    isOriginal = false,
                    verseCount = verses.size
                ),
                verses = verses
            )
            saveCompletedBundledBibleToPrefs(prefs, norm)
        }
        true
    }

    private fun parseBundledBibleTsv(
        context: Context,
        assetPath: String,
        translationId: String
    ): List<BibleVerse> {
        val verses = ArrayList<BibleVerse>(31_200)
        runCatching {
            openBundledTsvReader(context, assetPath)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t', limit = 4)
                    if (cols.size >= 4) {
                        val bookId = cols[0].toIntOrNull() ?: 0
                        val chapter = cols[1].toIntOrNull() ?: 0
                        val verse = cols[2].toIntOrNull() ?: 0
                        val text = cols[3].trim()
                        if (bookId in 1..66 && chapter > 0 && verse > 0 && text.isNotEmpty()) {
                            verses.add(
                                BibleVerse(
                                    translationId = translationId,
                                    bookId = bookId,
                                    chapter = chapter,
                                    verse = verse,
                                    text = text
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao parsear Bíblia embutida $translationId ($assetPath)", err)
        }
        return verses
    }

    /**
     * Garante que o Interlinear Hebraico (AT 1..39) ou Grego (NT 40..66) do livro [bookId]
     * esteja instalado no Room imediatamente sob demanda (< 30ms por livro em transação atômica).
     */
    suspend fun ensureBookInterlinearInstalled(
        context: Context,
        dao: EmetDao,
        bookId: Int
    ) = withContext(Dispatchers.IO) {
        if (bookId !in 1..66) return@withContext
        val appCtx = context.applicationContext
        ensureUpgradeWipeDone(appCtx, dao)
        if (bookId in installedInterlinearBooks) return@withContext

        priorityBookOverride.set(bookId)

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (bookId in loadCompletedBooksFromPrefs(prefs) && dao.countBookInterlinear(bookId) > 0) {
            markBookReadyInMemory(bookId)
            return@withContext
        }

        // Faz parsing do arquivo fora do mutex para não bloquear trocas de livro
        val parsedWords = parseSingleBookInterlinear(appCtx, bookId)
        if (parsedWords.isEmpty()) return@withContext

        bookInstallMutex.withLock {
            if (bookId in installedInterlinearBooks) return@withLock
            if (dao.countBookInterlinear(bookId) > 0 && bookId in loadCompletedBooksFromPrefs(prefs)) {
                markBookReadyInMemory(bookId)
                return@withLock
            }
            dao.replaceBookInterlinear(bookId, parsedWords)
            saveCompletedBookToPrefs(prefs, bookId)

            val chapters = HashSet<Pair<Int, Int>>()
            for (w in parsedWords) {
                chapters.add(w.bookId to w.chapter)
            }
            if (chapters.isNotEmpty()) {
                PortugueseTranslator.markChaptersTranslatedBatch(chapters)
            }
        }
    }

    suspend fun reinstallStrongLexiconFromBundle(
        context: Context,
        dao: EmetDao
    ): Int = withContext(Dispatchers.IO) {
        installBundledStrongLexicon(context.applicationContext, dao)
    }

    private suspend fun installBundledKjfBible(
        context: Context,
        dao: EmetDao
    ): Int {
        val verses = ArrayList<BibleVerse>(31_200)
        runCatching {
            openBundledTsvReader(context, KJF_BIBLE_ASSET)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t', limit = 4)
                    if (cols.size >= 4) {
                        val bookId = cols[0].toIntOrNull() ?: 0
                        val chapter = cols[1].toIntOrNull() ?: 0
                        val verse = cols[2].toIntOrNull() ?: 0
                        val text = cols[3].trim()
                        if (bookId in 1..66 && chapter > 0 && verse > 0 && text.isNotEmpty()) {
                            verses.add(
                                BibleVerse(
                                    translationId = EmetSeedCatalog.KJF_ID,
                                    bookId = bookId,
                                    chapter = chapter,
                                    verse = verse,
                                    text = text
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao instalar KJF embutida", err)
        }
        if (verses.isNotEmpty()) {
            dao.replaceTranslationWithVerses(
                translation = BibleTranslation(
                    id = EmetSeedCatalog.KJF_ID,
                    shortName = "King James Fiel",
                    fullName = "King James Fiel 1611 (KJF)",
                    language = "pt-BR",
                    sourceLabel = "Tradução padrão",
                    isOriginal = false,
                    verseCount = verses.size
                ),
                verses = verses
            )
        }
        return verses.size
    }

    private suspend fun installBundledOriginalsVerses(
        context: Context,
        dao: EmetDao
    ): Int {
        val verses = ArrayList<BibleVerse>(31_300)
        var wlcTotal = 0
        var sblgntTotal = 0
        runCatching {
            openBundledTsvReader(context, ORIGINALS_VERSES_ASSET)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t', limit = 4)
                    if (cols.size >= 4) {
                        val bookId = cols[0].toIntOrNull() ?: 0
                        val chapter = cols[1].toIntOrNull() ?: 0
                        val verse = cols[2].toIntOrNull() ?: 0
                        val text = cols[3].trim()
                        if (bookId in 1..66 && chapter > 0 && verse > 0 && text.isNotEmpty()) {
                            val transId = if (bookId <= 39) {
                                wlcTotal++
                                EmetSeedCatalog.WLC_ID
                            } else {
                                sblgntTotal++
                                EmetSeedCatalog.SBLGNT_ID
                            }
                            verses.add(
                                BibleVerse(
                                    translationId = transId,
                                    bookId = bookId,
                                    chapter = chapter,
                                    verse = verse,
                                    text = text
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao instalar originais embutidos", err)
        }
        if (verses.isNotEmpty()) {
            dao.replaceOriginalsVerses(
                wlcTranslation = BibleTranslation(
                    id = EmetSeedCatalog.WLC_ID,
                    shortName = "Hebraico WLC",
                    fullName = "Códice de Leningrado Massorético (WLC · AT Completo)",
                    language = "he",
                    sourceLabel = "Originais AT",
                    isOriginal = true,
                    verseCount = wlcTotal
                ),
                sblgntTranslation = BibleTranslation(
                    id = EmetSeedCatalog.SBLGNT_ID,
                    shortName = "Grego SBLGNT",
                    fullName = "Novo Testamento Grego Crítico Completo (SBLGNT · NT Completo)",
                    language = "el",
                    sourceLabel = "Originais NT",
                    isOriginal = true,
                    verseCount = sblgntTotal
                ),
                verses = verses
            )
        }
        return verses.size
    }

    private fun parseSingleBookInterlinear(
        context: Context,
        bookId: Int
    ): List<InterlinearWord> {
        val assetPath = "$INTERLINEAR_BOOKS_DIR/book_$bookId.tsv.gz"
        val words = ArrayList<InterlinearWord>(8000)

        runCatching {
            openBundledTsvReader(context, assetPath)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t')
                    if (cols.size >= 10) {
                        val bId = cols[0].toIntOrNull() ?: 0
                        val chapter = cols[1].toIntOrNull() ?: 0
                        val verse = cols[2].toIntOrNull() ?: 0
                        val wordOrder = cols[3].toIntOrNull() ?: 1
                        val originalText = cols[4].trim()
                        val transliteration = cols[5].trim()
                        val strongCode = cols[6].trim()
                        val morphCode = cols[7].trim()
                        val lemma = cols[8].trim()
                        val glossPt = cols[9].trim()

                        if (bId in 1..66 && chapter > 0 && verse > 0 && originalText.isNotEmpty()) {
                            words.add(
                                InterlinearWord(
                                    bookId = bId,
                                    chapter = chapter,
                                    verse = verse,
                                    wordOrder = wordOrder,
                                    originalText = originalText,
                                    transliteration = transliteration.ifEmpty { originalText },
                                    strongCode = strongCode,
                                    morphCode = morphCode,
                                    lemma = lemma.ifEmpty { originalText },
                                    glossPt = glossPt
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao parsear interlinear do livro $bookId", err)
        }
        return words
    }

    private suspend fun installBundledStrongLexicon(
        context: Context,
        dao: EmetDao
    ): Int {
        val entries = ArrayList<StrongEntry>(15_000)
        val installedCodes = ArrayList<String>(15_000)

        runCatching {
            openBundledTsvReader(context, STRONG_ASSET)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t')
                    if (cols.size >= 9) {
                        val code = cols[0].trim()
                        val lang = cols[1].trim()
                        val lemma = cols[2].trim().ifEmpty { code }
                        val translit = cols[3].trim().ifEmpty { code }
                        val shortDef = cols[4].trim()
                        val detailedDef = cols[5].replace("\\n", "\n").trim()
                        val etymology = cols[6].trim()
                        val usageSummary = cols[7].trim()
                        val semanticDomain = cols[8].trim()

                        if (code.isNotEmpty() && (shortDef.isNotEmpty() || detailedDef.isNotEmpty())) {
                            entries.add(
                                StrongEntry(
                                    code = code,
                                    language = lang,
                                    lemma = lemma,
                                    transliteration = translit,
                                    pronunciation = translit,
                                    shortDef = shortDef.ifEmpty { detailedDef.take(90) },
                                    detailedDef = detailedDef.ifEmpty { shortDef },
                                    bdbThayerDef = "",
                                    abbottSmithNotes = "",
                                    semanticDomain = semanticDomain,
                                    etymology = etymology,
                                    usageSummary = usageSummary
                                )
                            )
                            installedCodes.add(code)
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao instalar léxico Strong embutido", err)
        }

        if (entries.isNotEmpty()) {
            dao.replaceAllStrongEntries(entries)
            PortugueseTranslator.markStrongCodesTranslatedBatch(installedCodes)
        }
        return entries.size
    }

    private suspend fun installBundledCommentaries(
        context: Context,
        dao: EmetDao
    ): Int {
        val items = ArrayList<VerseCommentary>(12_000)

        runCatching {
            openBundledTsvReader(context, COMMENTARIES_ASSET)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t')
                    if (cols.size >= 7) {
                        val bookId = cols[0].toIntOrNull() ?: 0
                        val chapter = cols[1].toIntOrNull() ?: 0
                        val verse = cols[2].toIntOrNull() ?: 0
                        val source = cols[3].trim()
                        val type = cols[4].trim()
                        val title = cols[5].trim()
                        val content = cols[6].replace("\\n", "\n").trim()

                        if (bookId in 1..66 && chapter > 0 && verse > 0 && content.isNotEmpty()) {
                            items.add(
                                VerseCommentary(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verse = verse,
                                    source = source,
                                    type = if (type.endsWith("_PT")) type else "${type}_PT",
                                    title = title,
                                    content = content
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao instalar comentários embutidos", err)
        }

        if (items.isNotEmpty()) {
            dao.replaceAllCommentaries(items)
        }
        return items.size
    }

    private suspend fun installBundledAquiferStudyNotes(
        context: Context,
        dao: EmetDao
    ): Int {
        val items = ArrayList<VerseCommentary>(17_500)

        runCatching {
            openBundledTsvReader(context, AQUIFER_STUDY_NOTES_ASSET)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t')
                    if (cols.size >= 7) {
                        val bookId = cols[0].toIntOrNull() ?: 0
                        val chapter = cols[1].toIntOrNull() ?: 0
                        val verse = cols[2].toIntOrNull() ?: 0
                        val source = cols[3].trim().ifEmpty { AQUIFER_SOURCE_NAME }
                        val type = cols[4].trim().ifEmpty { "ESTUDO_AOSN_VERSO_PT" }
                        val title = cols[5].trim()
                        val content = cols[6].replace("\\n", "\n").trim()

                        if (bookId in 1..66 && chapter > 0 && verse > 0 && content.isNotEmpty()) {
                            items.add(
                                VerseCommentary(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verse = verse,
                                    source = source,
                                    type = if (type.endsWith("_PT")) type else "${type}_PT",
                                    title = title,
                                    content = content
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao instalar notas Aquifer/Tyndale PT-BR embutidas", err)
        }

        if (items.isNotEmpty()) {
            dao.replaceCommentariesForSource(AQUIFER_SOURCE_NAME, items)
        }
        return items.size
    }

    private suspend fun installBundledCrossReferences(
        context: Context,
        dao: EmetDao
    ): Int {
        val items = ArrayList<CrossReference>(20_000)

        runCatching {
            openBundledTsvReader(context, CROSSREFS_ASSET)?.use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val cols = line.split('\t')
                    if (cols.size >= 8) {
                        val fromBook = cols[0].toIntOrNull() ?: 0
                        val fromCh = cols[1].toIntOrNull() ?: 0
                        val fromVs = cols[2].toIntOrNull() ?: 0
                        val toBook = cols[3].toIntOrNull() ?: 0
                        val toCh = cols[4].toIntOrNull() ?: 0
                        val toVs = cols[5].toIntOrNull() ?: 0
                        val category = cols[6].trim().ifEmpty { "TSK" }
                        val note = cols[7].trim()

                        if (fromBook in 1..66 && toBook in 1..66 && fromCh > 0 && toCh > 0) {
                            items.add(
                                CrossReference(
                                    fromBookId = fromBook,
                                    fromChapter = fromCh,
                                    fromVerse = fromVs,
                                    toBookId = toBook,
                                    toChapter = toCh,
                                    toVerse = toVs,
                                    category = category,
                                    note = note
                                )
                            )
                        }
                    }
                    line = reader.readLine()
                }
            }
        }.onFailure { err ->
            android.util.Log.e(TAG, "Erro ao instalar referências TSK embutidas", err)
        }

        if (items.isNotEmpty()) {
            dao.replaceAllCrossReferences(items)
        }
        return items.size
    }
}
