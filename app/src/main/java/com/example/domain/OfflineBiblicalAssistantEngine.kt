package com.example.domain

import android.content.Context
import com.example.data.model.BibleBook
import com.example.data.model.StrongEntry
import com.example.data.repository.BibleSearchNormalizer
import com.example.data.repository.EmetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class AssistantVerseHit(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val text: String,
    val translationShortName: String,
    val badge: String = ""
)

data class AssistantStrongHit(
    val code: String,
    val lemma: String,
    val transliteration: String,
    val language: String,
    val shortDef: String,
    val usageHint: String = ""
)

data class AssistantCommentaryHit(
    val source: String,
    val referenceLabel: String,
    val title: String,
    val excerpt: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int
)

data class AssistantDevotionalHit(
    val dateLabelPt: String,
    val periodLabelPt: String,
    val titlePt: String,
    val scriptureRefPt: String,
    val excerpt: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int
)

data class AssistantDictHit(
    val termPt: String,
    val category: String,
    val originalTerms: String,
    val strongCodes: List<String>,
    val summary: String
)

data class AssistantAnswerPayload(
    val summary: String,
    val sourceBadges: List<String>,
    val verses: List<AssistantVerseHit> = emptyList(),
    val crossReferences: List<AssistantVerseHit> = emptyList(),
    val strongEntries: List<AssistantStrongHit> = emptyList(),
    val dictionaryEntries: List<AssistantDictHit> = emptyList(),
    val commentaries: List<AssistantCommentaryHit> = emptyList(),
    val devotionals: List<AssistantDevotionalHit> = emptyList()
) {
    val totalEvidenceCount: Int
        get() = verses.size + crossReferences.size + strongEntries.size +
            dictionaryEntries.size + commentaries.size + devotionals.size

    fun toPlainText(question: String): String = buildString {
        appendLine("Pergunta: $question")
        appendLine()
        appendLine(summary)
        if (verses.isNotEmpty()) {
            appendLine()
            appendLine("VERSÍCULOS")
            verses.forEach { appendLine("• ${it.referenceLabel} (${it.translationShortName}): ${it.text}") }
        }
        if (strongEntries.isNotEmpty()) {
            appendLine()
            appendLine("PALAVRAS NO ORIGINAL (STRONG)")
            strongEntries.forEach { appendLine("• ${it.code} (${it.lemma} · ${it.transliteration}): ${it.shortDef}") }
        }
        if (dictionaryEntries.isNotEmpty()) {
            appendLine()
            appendLine("DICIONÁRIO TEOLÓGICO")
            dictionaryEntries.forEach { appendLine("• ${it.termPt} (${it.category}): ${it.summary}") }
        }
        if (commentaries.isNotEmpty()) {
            appendLine()
            appendLine("COMENTÁRIOS")
            commentaries.forEach { appendLine("• ${it.source} — ${it.referenceLabel}: ${it.excerpt}") }
        }
        if (crossReferences.isNotEmpty()) {
            appendLine()
            appendLine("REFERÊNCIAS CRUZADAS")
            crossReferences.forEach { appendLine("• ${it.referenceLabel}: ${it.text}") }
        }
        if (devotionals.isNotEmpty()) {
            appendLine()
            appendLine("DEVOCIONAIS (SPURGEON)")
            devotionals.forEach { appendLine("• ${it.titlePt} (${it.scriptureRefPt}): ${it.excerpt}") }
        }
    }.trim()
}

data class AssistantMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val answer: AssistantAnswerPayload? = null
)

/**
 * Assistente Bíblico 100% offline e sem alucinação.
 * Responde exclusivamente a partir do acervo local do Emet:
 * Bíblias instaladas, Interlinear, Léxico Strong, Dicionário Teológico,
 * Comentários (Aquifer / Catena), Referências Cruzadas (TSK) e Devocionais de Spurgeon.
 */
object OfflineBiblicalAssistantEngine {

    private val strongCodeRegex = Regex("""\b([HGhg])\s*0*(\d{1,5})\b""")

    private val stopWords = setOf(
        "a", "o", "as", "os", "um", "uma", "uns", "umas", "de", "do", "da", "dos", "das",
        "em", "no", "na", "nos", "nas", "por", "para", "pra", "com", "sem", "sob", "sobre",
        "entre", "ate", "até", "após", "apos", "que", "quem", "qual", "quais", "onde", "como",
        "quando", "quanto", "porque", "porquê", "pois", "mas", "porém", "porem", "contudo",
        "e", "ou", "nem", "se", "não", "nao", "sim", "já", "ja", "mais", "menos", "muito",
        "muita", "muitos", "muitas", "meu", "minha", "meus", "minhas", "seu", "sua", "seus",
        "suas", "nosso", "nossa", "isso", "isto", "aquilo", "esse", "essa", "este", "esta",
        "me", "te", "lhe", "nos", "vos", "ser", "estar", "ter", "haver", "fazer", "ir", "vir",
        "diz", "dizer", "fala", "falar", "biblia", "bíblia", "versiculo", "versículo",
        "versiculos", "versículos", "texto", "passagem", "explique", "explica", "explicar",
        "significa", "significado", "quer", "queria", "saber", "posso", "devo", "faco", "faço",
        "sobre", "respeito", "encontrar", "achar", "mostrar", "mostre", "traga", "traz",
        "palavra", "palavras", "termo", "grego", "hebraico", "original", "aramaico", "strong",
        "transliteracao", "transliteração", "lidere", "ajude", "ajuda", "dica", "dúvida", "duvida"
    )

    // Curated biblical concept synonym clusters (PT-BR) for high recall without inventing content
    private val conceptSynonyms: List<List<String>> = listOf(
        listOf("ansiedade", "ansioso", "ansiosos", "preocupacao", "preocupação", "medo", "temor", "inquieta", "paz", "descanso"),
        listOf("perdao", "perdão", "perdoar", "perdoado", "misericordia", "misericórdia", "reconciliacao", "reconciliação", "ofensa"),
        listOf("graca", "graça", "favor", "misericordia", "misericórdia", "bondade", "compaixao", "compaixão"),
        listOf("fe", "fé", "crer", "crença", "crenca", "confianca", "confiança", "confiar", "obras"),
        listOf("oracao", "oração", "orar", "suplica", "súplica", "intercessao", "intercessão", "jejum", "clamar"),
        listOf("salvacao", "salvação", "salvar", "redencao", "redenção", "justificacao", "justificação", "eterna"),
        listOf("amor", "amar", "caridade", "agape", "ágape", "afeicao", "afeição", "proximo", "próximo"),
        listOf("sabedoria", "sabio", "sábio", "discernimento", "entendimento", "prudencia", "prudência", "conselho"),
        listOf("familia", "família", "casamento", "esposa", "esposo", "marido", "mulher", "filhos", "pais", "lar"),
        listOf("sofrimento", "sofrer", "dor", "provacao", "provação", "tribulacao", "tribulação", "aflição", "aflicao", "consolo"),
        listOf("dinheiro", "riqueza", "riquezas", "prosperidade", "ofertas", "dizimo", "dízimo", "generosidade", "avareza"),
        listOf("espirito", "espírito", "consolador", "paracleto", "dons", "pentecostes", "santificacao", "santificação"),
        listOf("igreja", "comunhao", "comunhão", "congregacao", "congregação", "corpo", "irmãos", "irmaos"),
        listOf("esperanca", "esperança", "ceu", "céu", "eternidade", "ressurreicao", "ressurreição", "volta"),
        listOf("pecado", "arrependimento", "arrepender", "confissao", "confissão", "culpa", "transgressao", "transgressão"),
        listOf("proposito", "propósito", "vontade", "chamado", "vocacao", "vocação", "direcao", "direção", "caminho"),
        listOf("luto", "tristeza", "choro", "consolo", "consolacao", "consolação", "depressao", "depressão", "angustia", "angústia")
    )

    suspend fun answer(
        context: Context,
        repository: EmetRepository,
        question: String,
        translationId: String,
        translationShortName: String,
        books: List<BibleBook>,
        allStrongEntries: List<StrongEntry>
    ): AssistantAnswerPayload = withContext(Dispatchers.IO) {
        val trimmed = question.trim()
        if (trimmed.length < 2) {
            return@withContext AssistantAnswerPayload(
                summary = "Digite uma pergunta, tema bíblico, referência (ex.: João 3:16) ou código Strong (ex.: H2617).",
                sourceBadges = emptyList()
            )
        }

        val booksById = books.associateBy { it.id }
        val detectedRefs = OfflineReferenceDetector.detectAll(trimmed, books)
        val explicitStrongCodes = strongCodeRegex.findAll(trimmed).map { m ->
            val letter = m.groupValues[1].uppercase(Locale.ROOT)
            val num = m.groupValues[2].toIntOrNull() ?: 0
            "$letter${num.toString().padStart(4, '0')}"
        }.distinct().toList()

        // 1) Direct Strong code query
        if (explicitStrongCodes.isNotEmpty() && detectedRefs.isEmpty()) {
            return@withContext buildStrongDirectAnswer(
                repository = repository,
                strongCodes = explicitStrongCodes,
                allStrongEntries = allStrongEntries,
                translationId = translationId,
                translationShortName = translationShortName,
                booksById = booksById
            )
        }

        // 2) Direct Biblical reference query
        if (detectedRefs.isNotEmpty()) {
            return@withContext buildReferenceAnswer(
                context = context,
                repository = repository,
                refs = detectedRefs.take(3),
                translationId = translationId,
                translationShortName = translationShortName,
                booksById = booksById,
                allStrongEntries = allStrongEntries
            )
        }

        // 3) Lexical / Original-language or general conceptual/doctrinal question
        val lower = trimmed.lowercase(Locale.ROOT)
        val prefersOriginal = lower.contains("grego") || lower.contains("hebraico") ||
            lower.contains("original") || lower.contains("significa") ||
            lower.contains("aramaico") || lower.contains("strong") ||
            lower.contains("transliteração") || lower.contains("transliteracao")

        val keywords = extractKeywords(trimmed)
        val expandedKeywords = expandWithSynonyms(keywords)
        val primaryTerms = (keywords + expandedKeywords).distinct().take(6)

        if (primaryTerms.isEmpty()) {
            return@withContext AssistantAnswerPayload(
                summary = "Não identifiquei termos-chave suficientes na pergunta. Tente incluir um tema (ex.: ansiedade, perdão, graça), uma referência (ex.: Salmo 23) ou um código Strong (ex.: G26).",
                sourceBadges = emptyList()
            )
        }

        val verseHits = mutableListOf<AssistantVerseHit>()
        val seenVerseKeys = mutableSetOf<String>()
        for (term in primaryTerms.take(3)) {
            if (verseHits.size >= 8) break
            val found = runCatching {
                repository.searchVerses(
                    translationId = translationId,
                    query = term,
                    ignorePunctuation = true
                )
            }.getOrDefault(emptyList())
            for (v in found) {
                val key = "${v.bookId}:${v.chapter}:${v.verse}"
                if (!seenVerseKeys.add(key)) continue
                val bookName = booksById[v.bookId]?.name ?: "Livro ${v.bookId}"
                verseHits.add(
                    AssistantVerseHit(
                        bookId = v.bookId,
                        chapter = v.chapter,
                        verse = v.verse,
                        referenceLabel = "$bookName ${v.chapter}:${v.verse}",
                        text = v.text.trim(),
                        translationShortName = translationShortName,
                        badge = if (term in keywords) "" else "Relacionado a \"$term\""
                    )
                )
                if (verseHits.size >= 8) break
            }
        }

        val strongHits = mutableListOf<AssistantStrongHit>()
        val seenStrongCodes = mutableSetOf<String>()
        for (term in primaryTerms.take(if (prefersOriginal) 4 else 2)) {
            if (strongHits.size >= (if (prefersOriginal) 6 else 3)) break
            val found = runCatching {
                repository.searchStrong(term, allStrongEntries)
            }.getOrDefault(emptyList())
            for (s in found) {
                if (!seenStrongCodes.add(s.code)) continue
                strongHits.add(s.toAssistantHit())
                if (strongHits.size >= (if (prefersOriginal) 6 else 3)) break
            }
        }

        val dictHits = mutableListOf<AssistantDictHit>()
        val seenDict = mutableSetOf<String>()
        for (term in primaryTerms.take(4)) {
            if (dictHits.size >= 4) break
            TheologicalAndTskCatalog.searchDictionary(term, "Todos").forEach { d ->
                if (dictHits.size < 4 && seenDict.add(d.id)) {
                    dictHits.add(
                        AssistantDictHit(
                            termPt = d.termPt,
                            category = d.category,
                            originalTerms = d.originalTerms,
                            strongCodes = d.strongCodes,
                            summary = d.summary.trim()
                        )
                    )
                }
            }
        }

        // Also enrich Strong hits referenced by top dictionary entries if user asked for original meanings
        if (prefersOriginal && dictHits.isNotEmpty() && strongHits.size < 6) {
            dictHits.flatMap { it.strongCodes }.distinct().forEach { code ->
                if (strongHits.size >= 6 || code in seenStrongCodes) return@forEach
                val entry = repository.getStrongByCode(code)
                    ?: allStrongEntries.firstOrNull { it.code.equals(code, ignoreCase = true) }
                if (entry != null && seenStrongCodes.add(entry.code)) {
                    strongHits.add(entry.toAssistantHit())
                }
            }
        }

        val commentaryHits = mutableListOf<AssistantCommentaryHit>()
        val seenComm = mutableSetOf<String>()
        val commentaryQueries = keywords.take(2).flatMap { kw ->
            val fixed = OfflinePortugueseProofreader.proofread(kw).text.lowercase(Locale.ROOT)
            listOf(kw, fixed).distinct()
        }
        for (term in commentaryQueries) {
            if (commentaryHits.size >= 3) break
            val found = runCatching { repository.searchCommentaries(term, limit = 8) }.getOrDefault(emptyList())
            for (c in found) {
                val cKey = "${c.bookId}:${c.chapter}:${c.verse}:${c.source}"
                if (!seenComm.add(cKey)) continue
                val bookName = booksById[c.bookId]?.name ?: "Livro ${c.bookId}"
                commentaryHits.add(
                    AssistantCommentaryHit(
                        source = c.source,
                        referenceLabel = "$bookName ${c.chapter}:${c.verse}",
                        title = c.title.trim(),
                        excerpt = trimExcerpt(c.content, 260),
                        bookId = c.bookId,
                        chapter = c.chapter,
                        verse = c.verse
                    )
                )
                if (commentaryHits.size >= 3) break
            }
        }

        val devotionalHits = searchDevotionals(context, primaryTerms, limit = 2)

        val badges = buildList {
            if (verseHits.isNotEmpty()) add("${verseHits.size} versículo(s)")
            if (strongHits.isNotEmpty()) add("${strongHits.size} termo(s) Strong")
            if (dictHits.isNotEmpty()) add("${dictHits.size} verbete(s)")
            if (commentaryHits.isNotEmpty()) add("${commentaryHits.size} comentário(s)")
            if (devotionalHits.isNotEmpty()) add("${devotionalHits.size} devocional(is)")
        }

        val summary = if (badges.isEmpty()) {
            "Não encontrei registros exatos para \"${keywords.joinToString(", ")}\" no acervo offline. Tente termos bíblicos mais simples, uma referência direta (ex.: Filipenses 4:6) ou um código Strong."
        } else {
            val searchedLabel = keywords.joinToString(", ").ifBlank { primaryTerms.first() }
            val extraNote = if (prefersOriginal && strongHits.isNotEmpty()) {
                " Destaquei primeiro os termos originais encontrados no Léxico Strong."
            } else {
                ""
            }
            "Encontrei ${badges.joinToString(", ")} na base offline do Emet relacionados a \"$searchedLabel\".$extraNote Nenhum conteúdo foi inventado — toque em qualquer item para abrir no leitor ou no léxico."
        }

        AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            strongEntries = strongHits,
            dictionaryEntries = dictHits,
            commentaries = commentaryHits,
            devotionals = devotionalHits
        )
    }

    private suspend fun buildStrongDirectAnswer(
        repository: EmetRepository,
        strongCodes: List<String>,
        allStrongEntries: List<StrongEntry>,
        translationId: String,
        translationShortName: String,
        booksById: Map<Int, BibleBook>
    ): AssistantAnswerPayload {
        val strongHits = mutableListOf<AssistantStrongHit>()
        val verseHits = mutableListOf<AssistantVerseHit>()
        val dictHits = mutableListOf<AssistantDictHit>()

        for (code in strongCodes.take(3)) {
            val entry = repository.getStrongByCode(code)
                ?: allStrongEntries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (entry != null) {
                strongHits.add(entry.toAssistantHit())
                // Search dictionary entries citing this code
                TheologicalAndTskCatalog.dictionaryEntries
                    .filter { it.strongCodes.any { c -> c.equals(entry.code, ignoreCase = true) } }
                    .take(2)
                    .forEach { d ->
                        dictHits.add(
                            AssistantDictHit(
                                termPt = d.termPt,
                                category = d.category,
                                originalTerms = d.originalTerms,
                                strongCodes = d.strongCodes,
                                summary = d.summary.trim()
                            )
                        )
                    }
            }
        }

        // Also resolve a few key biblical occurrences if shortDef gives good PT keywords
        strongHits.firstOrNull()?.let { first ->
            val gloss = first.shortDef.split(',', ';', '/').map { it.trim() }.firstOrNull { it.length >= 4 }
            if (gloss != null) {
                val found = runCatching { repository.searchVerses(translationId, gloss, ignorePunctuation = true) }
                    .getOrDefault(emptyList())
                found.take(3).forEach { v ->
                    val bookName = booksById[v.bookId]?.name ?: "Livro ${v.bookId}"
                    verseHits.add(
                        AssistantVerseHit(
                            bookId = v.bookId,
                            chapter = v.chapter,
                            verse = v.verse,
                            referenceLabel = "$bookName ${v.chapter}:${v.verse}",
                            text = v.text.trim(),
                            translationShortName = translationShortName,
                            badge = "Termo relacionado: $gloss"
                        )
                    )
                }
            }
        }

        val badges = buildList {
            if (strongHits.isNotEmpty()) add("${strongHits.size} léxico(s) Strong")
            if (dictHits.isNotEmpty()) add("${dictHits.size} verbete(s)")
            if (verseHits.isNotEmpty()) add("${verseHits.size} versículo(s)")
        }

        val summary = if (strongHits.isEmpty()) {
            "Não encontrei o código ${strongCodes.joinToString(", ")} no léxico Strong offline."
        } else {
            val top = strongHits.first()
            "Consulta direta ao Léxico Strong offline: ${top.code} (${top.lemma} · ${top.transliteration}) — ${top.shortDef}. Toque no cartão para abrir etimologia, distribuição nos livros e ocorrências."
        }

        return AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            strongEntries = strongHits,
            dictionaryEntries = dictHits.distinctBy { it.termPt }
        )
    }

    private suspend fun buildReferenceAnswer(
        context: Context,
        repository: EmetRepository,
        refs: List<DetectedBiblicalRef>,
        translationId: String,
        translationShortName: String,
        booksById: Map<Int, BibleBook>,
        allStrongEntries: List<StrongEntry>
    ): AssistantAnswerPayload {
        val primaryRef = refs.first()
        val verseHits = mutableListOf<AssistantVerseHit>()
        val commentaryHits = mutableListOf<AssistantCommentaryHit>()
        val crossRefHits = mutableListOf<AssistantVerseHit>()
        val strongHits = mutableListOf<AssistantStrongHit>()
        val seenStrong = mutableSetOf<String>()

        for (ref in refs) {
            val isWholeChapter = ref.startVerse == null
            val startV = ref.startVerse ?: 1
            val endV = if (isWholeChapter) 6 else (ref.endVerse ?: startV).coerceAtMost(startV + 3)
            for (v in startV..endV) {
                val found = repository.getSingleVerse(translationId, ref.book.id, ref.chapter, v) ?: continue
                verseHits.add(
                    AssistantVerseHit(
                        bookId = found.bookId,
                        chapter = found.chapter,
                        verse = found.verse,
                        referenceLabel = "${ref.book.name} ${found.chapter}:${found.verse}",
                        text = found.text.trim(),
                        translationShortName = translationShortName
                    )
                )
            }
        }

        val anchorVerse = primaryRef.startVerse ?: 1
        // Commentaries (Aquifer / Catena / Massorética)
        runCatching {
            repository.getCommentariesForVerse(primaryRef.book.id, primaryRef.chapter, anchorVerse, limit = 6)
        }.getOrDefault(emptyList()).forEach { c ->
            commentaryHits.add(
                AssistantCommentaryHit(
                    source = c.source,
                    referenceLabel = "${primaryRef.book.name} ${c.chapter}:${c.verse}",
                    title = c.title.trim(),
                    excerpt = trimExcerpt(c.content, 320),
                    bookId = c.bookId,
                    chapter = c.chapter,
                    verse = c.verse
                )
            )
        }

        // TSK Cross References resolved to real text
        runCatching {
            repository.getCrossReferencesForVerse(primaryRef.book.id, primaryRef.chapter, anchorVerse, limit = 6)
        }.getOrDefault(emptyList()).forEach { xr ->
            val targetVerse = repository.getSingleVerse(translationId, xr.toBookId, xr.toChapter, xr.toVerse)
            val targetBook = booksById[xr.toBookId]?.name ?: "Livro ${xr.toBookId}"
            if (targetVerse != null) {
                crossRefHits.add(
                    AssistantVerseHit(
                        bookId = xr.toBookId,
                        chapter = xr.toChapter,
                        verse = xr.toVerse,
                        referenceLabel = "$targetBook ${xr.toChapter}:${xr.toVerse}",
                        text = targetVerse.text.trim(),
                        translationShortName = translationShortName,
                        badge = xr.category.ifBlank { "TSK" }
                    )
                )
            }
        }

        // Key Strong words from Interlinear of anchor verse
        runCatching {
            repository.getInterlinearForVerse(primaryRef.book.id, primaryRef.chapter, anchorVerse)
        }.getOrDefault(emptyList())
            .filter { it.strongCode.isNotBlank() && it.glossPt.trim().length >= 3 }
            .distinctBy { it.strongCode }
            .take(5)
            .forEach { w ->
                if (!seenStrong.add(w.strongCode)) return@forEach
                val entry = repository.getStrongByCode(w.strongCode)
                    ?: allStrongEntries.firstOrNull { it.code.equals(w.strongCode, ignoreCase = true) }
                if (entry != null) {
                    strongHits.add(entry.toAssistantHit(usageHint = w.glossPt))
                }
            }

        // Devotional entries anchored to same book/chapter
        val devHits = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
            .filter { it.bookId == primaryRef.book.id && it.chapter == primaryRef.chapter }
            .sortedBy { kotlin.math.abs(it.verseStart - anchorVerse) }
            .take(2)
            .map { d ->
                AssistantDevotionalHit(
                    dateLabelPt = d.dateLabelPt,
                    periodLabelPt = d.period.shortLabelPt,
                    titlePt = d.titlePt,
                    scriptureRefPt = d.scriptureRefPt,
                    excerpt = trimExcerpt(d.paragraphsPt.firstOrNull().orEmpty(), 240),
                    bookId = d.bookId,
                    chapter = d.chapter,
                    verseStart = d.verseStart
                )
            }

        val badges = buildList {
            if (verseHits.isNotEmpty()) add("${verseHits.size} versículo(s)")
            if (strongHits.isNotEmpty()) add("${strongHits.size} termo(s) no original")
            if (commentaryHits.isNotEmpty()) add("${commentaryHits.size} comentário(s)")
            if (crossRefHits.isNotEmpty()) add("${crossRefHits.size} ref. cruzada(s)")
            if (devHits.isNotEmpty()) add("${devHits.size} devocional(is)")
        }

        val summary = if (verseHits.isEmpty()) {
            "Reconheci a referência ${primaryRef.label}, mas não encontrei o texto na tradução ativa ($translationShortName)."
        } else {
            "Estudo offline reunido para ${primaryRef.label} na tradução $translationShortName: ${badges.joinToString(", ")}. Todos os dados vêm diretamente dos arquivos locais do Emet."
        }

        return AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            crossReferences = crossRefHits,
            strongEntries = strongHits,
            commentaries = commentaryHits,
            devotionals = devHits
        )
    }

    private suspend fun searchDevotionals(
        context: Context,
        terms: List<String>,
        limit: Int
    ): List<AssistantDevotionalHit> {
        if (terms.isEmpty()) return emptyList()
        val all = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
        if (all.isEmpty()) return emptyList()
        val normTerms = terms.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }.filter { it.length >= 3 }
        if (normTerms.isEmpty()) return emptyList()

        return all.mapNotNull { entry ->
            val hay = BibleSearchNormalizer.normalizeForBibleSearch(
                "${entry.titlePt} ${entry.scriptureRefPt} ${entry.keyVerseQuotePt} ${entry.themeTags.joinToString(" ")} ${entry.paragraphsPt.firstOrNull().orEmpty()}"
            )
            var score = 0
            val titleNorm = BibleSearchNormalizer.normalizeForBibleSearch(entry.titlePt)
            for (t in normTerms) {
                if (titleNorm.contains(t)) score += 3
                else if (hay.contains(t)) score += 1
            }
            if (score > 0) score to entry else null
        }
            .sortedByDescending { it.first }
            .take(limit)
            .map { (_, d) ->
                AssistantDevotionalHit(
                    dateLabelPt = d.dateLabelPt,
                    periodLabelPt = d.period.shortLabelPt,
                    titlePt = d.titlePt,
                    scriptureRefPt = d.scriptureRefPt,
                    excerpt = trimExcerpt(d.paragraphsPt.firstOrNull().orEmpty(), 220),
                    bookId = d.bookId,
                    chapter = d.chapter,
                    verseStart = d.verseStart
                )
            }
    }

    private fun extractKeywords(text: String): List<String> {
        return text
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("\\s+"))
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()
    }

    private fun expandWithSynonyms(keywords: List<String>): List<String> {
        val extras = mutableListOf<String>()
        for (kw in keywords) {
            val normKw = BibleSearchNormalizer.normalizeForBibleSearch(kw)
            for (group in conceptSynonyms) {
                val matches = group.any { BibleSearchNormalizer.normalizeForBibleSearch(it) == normKw }
                if (matches) {
                    group.filter { BibleSearchNormalizer.normalizeForBibleSearch(it) != normKw }
                        .take(2)
                        .forEach { extras.add(it) }
                }
            }
        }
        return extras.distinct()
    }

    private fun StrongEntry.toAssistantHit(usageHint: String = ""): AssistantStrongHit {
        return AssistantStrongHit(
            code = code,
            lemma = lemma,
            transliteration = transliteration,
            language = if (language.equals("HEBREW", ignoreCase = true) || code.startsWith("H")) "Hebraico" else "Grego",
            shortDef = shortDef.trim().ifBlank { detailedDef.trim().take(120) },
            usageHint = usageHint.trim()
        )
    }

    private fun trimExcerpt(raw: String, maxChars: Int): String {
        val clean = raw.replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxChars) return clean
        val cut = clean.lastIndexOf(' ', maxChars).takeIf { it > maxChars / 2 } ?: maxChars
        return clean.take(cut).trimEnd(',', ';', ':', '.', '-') + "…"
    }
}
