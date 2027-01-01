package com.example.domain

import android.content.Context
import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import com.example.data.model.HighlightTheme
import com.example.data.model.StrongEntry
import com.example.data.model.VerseHighlight
import com.example.data.model.VerseNote
import com.example.data.repository.BibleSearchNormalizer
import com.example.data.repository.EmetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Assistente Bíblico 100% offline e sem alucinação.
 * Responde exclusivamente a partir do acervo local do Emet:
 * Bíblias instaladas (com comparação entre traduções), Interlinear, Léxico Strong,
 * Dicionário Teológico unificado, Comentários balanceados (Aquifer / Patrística / Massorética),
 * Panorama dos 66 livros, Harmonia dos Evangelhos, Citações AT ↔ NT, Referências TSK,
 * Devocionais de Spurgeon e Notas/Destaques do próprio Caderno do usuário.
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
        "ele", "ela", "eles", "elas", "dele", "dela", "disso", "disto", "daquilo", "nisso",
        "me", "te", "lhe", "nos", "vos", "ser", "estar", "ter", "haver", "fazer", "ir", "vir",
        "diz", "dizer", "fala", "falar", "biblia", "bíblia", "versiculo", "versículo",
        "versiculos", "versículos", "texto", "passagem", "explique", "explica", "explicar",
        "significa", "significado", "quer", "queria", "saber", "posso", "devo", "faco", "faço",
        "respeito", "encontrar", "achar", "mostrar", "mostre", "traga", "traz", "veja", "ver",
        "palavra", "palavras", "termo", "termos", "grego", "hebraico", "original", "originais",
        "aramaico", "strong", "transliteracao", "transliteração", "lidere", "ajude", "ajuda",
        "dica", "dúvida", "duvida", "tem", "tenho", "temos", "tinha", "existe", "existem",
        "algum", "alguma", "algumas", "alguns", "outra", "outras", "outro", "outros", "aqui",
        "ainda", "tambem", "também", "detalhes", "livro", "compara", "compare", "mostra",
        "explica", "diga", "fale", "conte", "quem", "escreveu", "autoria", "escrito", "epoca",
        "época", "destinatario", "destinatário", "destinatarios", "destinatários", "definicao",
        "definição", "conceito", "diferenca", "diferença", "biblico", "bíblico", "teologico",
        "teológico", "vencer", "lidar", "superar", "entender", "compreender", "acerca",
        "poderia", "gostaria", "quero", "quais", "qual", "onde", "esta", "está", "versa",
        "trata", "seguinte", "anterior", "carta", "epistola", "epístola", "evangelho",
        "era", "eram", "foi", "foram", "fosse", "fossem", "seria", "seriam", "serao", "serão",
        "sao", "são", "sou", "somos", "estava", "estavam", "esteve", "estao", "estão",
        "havia", "houve", "teve", "tiveram", "tendo", "sendo", "sido", "seja", "sejam",
        "fez", "fizeram", "faz", "fazem", "feito", "feita", "deu", "disse", "falou", "falaram",
        "fora", "tudo", "nada", "algo", "alguem", "alguém", "ninguem", "ninguém",
        "cada", "todo", "toda", "todos", "todas", "mesmo", "mesma", "apenas", "somente",
        "agora", "antes", "depois", "entao", "então", "ali", "pelo", "pela", "pelos", "pelas",
        "num", "numa", "nuns", "numas", "dum", "duma", "dessa", "desse", "desta", "deste",
        "nesta", "neste", "nessa", "nesse", "qualquer", "nenhum", "nenhuma", "aonde",
        "coisa", "coisas", "vez", "vezes"
    )

    private val personQueryRegex = Regex(
        """^\s*(?:quem\s+(?:era|eram|foi|foram|e|é|sao|são|seria)|me\s+(?:fale|conte|explique)\s+(?:sobre|quem\s+(?:era|foi|e|é))|(?:fale|conte|explique)\s+(?:sobre|a\s+historia\s+d[eoas]|a\s+história\s+d[eoas])|(?:historia|história|biografia)\s+d[eoas])\b""",
        RegexOption.IGNORE_CASE
    )

    private val bookAuthorshipCueRegex = Regex(
        """\b(?:escreveu|autor|autoria|escrito|livro|carta|epistola|epístola|evangelho|data|epoca|época|destinatari[oa]s?)\b""",
        RegexOption.IGNORE_CASE
    )

    internal fun isPersonBiographicalQuery(question: String): Boolean {
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(question)
        return personQueryRegex.containsMatchIn(norm) && !bookAuthorshipCueRegex.containsMatchIn(norm)
    }

    /**
     * Gera variantes fonéticas/ortográficas seguras comuns em nomes bíblicos PT-BR
     * (ex.: "jesabel" -> "jezabel", "moizes" -> "moises", "eliseu" <-> "elizeu", "ph" -> "f").
     */
    internal fun generateBiblicalSpellingVariants(rawWord: String): List<String> {
        val w = BibleSearchNormalizer.normalizeForBibleSearch(rawWord.trim())
        if (w.length < 4 || w.contains(' ')) return emptyList()
        val variants = linkedSetOf<String>()

        // Single-substitution medial s <-> z (handles jesabel -> jezabel, moizes -> moises, etc.)
        for (i in 0 until w.length) {
            val ch = w[i]
            if (ch == 's') {
                variants.add(w.substring(0, i) + "z" + w.substring(i + 1))
            } else if (ch == 'z') {
                variants.add(w.substring(0, i) + "s" + w.substring(i + 1))
            }
        }
        // Classic biblical transliteration swaps
        val rules = listOf(
            "ph" to "f",
            "th" to "t",
            "y" to "i",
            "w" to "v",
            "k" to "c",
            "ch" to "c",
            "ss" to "s",
            "ll" to "l",
            "nn" to "n",
            "mm" to "m",
            "tt" to "t",
            "bb" to "b",
            "dd" to "d",
            "rr" to "r",
            "ge" to "je",
            "gi" to "ji"
        )
        for ((from, to) in rules) {
            if (w.contains(from)) {
                variants.add(w.replace(from, to))
            }
        }
        if (w.startsWith("h") && w.length >= 5) {
            variants.add(w.drop(1))
        }
        return variants.filter { it != w && it.length >= 4 }.take(8)
    }

    private val followUpOnlyWords = setOf(
        "traducao", "traducoes", "versao", "versoes", "comparar", "compare", "comparacao",
        "contexto", "historico", "historia", "panorama", "autor", "epoca", "harmonia",
        "sinotico", "sinoticos", "citacao", "citacoes", "comentario", "comentarios",
        "patristico", "patristicos", "patristica", "catena", "aquifer", "massoretica",
        "referencia", "referencias", "cruzada", "cruzadas", "paralelo", "paralelos", "tsk",
        "devocional", "devocionais", "spurgeon", "meditacao", "caderno", "anotei",
        "anotacao", "anotacoes", "nota", "notas", "destaque", "destaques", "aprofunde",
        "aprofundar", "aprofundado", "aprofundada", "estudo", "detalhe", "detalhes",
        "detalhar", "completo", "completa", "exegese", "sermao", "pregacao",
        "etimologia", "lema", "verso", "capitulo", "esboco", "biblias",
        "tema", "central", "resumo", "data", "doutrina", "dicionario"
    )

    internal val genericStrongCodes: Set<String> = setOf(
        "H1961", "H0853", "H3588", "H0834", "H0413", "H5921", "H0559",
        "H1980", "H0935", "H6213", "H5414",
        "G1510", "G2532", "G3588", "G1722", "G1519", "G1537", "G0846",
        "G1161", "G3754", "G3778", "G3004", "G4160"
    )

    private val narrativeActionBoostTerms: List<String> = listOf(
        "matou", "ordenou", "mandou", "ameacou", "fugiu", "pecou", "construiu",
        "venceu", "destruiu", "orou", "profetizou", "perseguiu", "tomou", "escreveu",
        "feriu", "mataram", "apedrejaram", "adorou", "serviu"
    )

    private val narrativeEndBoostTerms: List<String> = listOf(
        "morreu", "morte", "sepult", "feriu", "matou", "mataram", "lancada",
        "caes", "pisote", "cruz", "sucedeu", "velhice", "finado"
    )

    private fun isGenericProperNameDef(shortDef: String): Boolean =
        OfflineNarrativeSynthesizer.isGenericProperNameDef(shortDef)

    private fun narrativeBoostTermsForAspect(aspect: PersonQuestionAspect): List<String> = when (aspect) {
        PersonQuestionAspect.END -> narrativeEndBoostTerms
        PersonQuestionAspect.ACTIONS -> narrativeActionBoostTerms
        else -> emptyList()
    }

    // Curated biblical concept synonym clusters (PT-BR) for high recall without inventing content
    private val conceptSynonyms: List<List<String>> = listOf(
        listOf("ansiedade", "ansioso", "ansiosos", "preocupacao", "preocupação", "medo", "temor", "inquieta", "paz", "descanso"),
        listOf("perdao", "perdão", "perdoar", "perdoado", "misericordia", "misericórdia", "reconciliacao", "reconciliação", "ofensa"),
        listOf("graca", "graça", "favor", "misericordia", "misericórdia", "bondade", "compaixao", "compaixão", "benignidade"),
        listOf("fe", "fé", "crer", "crença", "crenca", "confianca", "confiança", "confiar", "fidelidade"),
        listOf("oracao", "oração", "orar", "suplica", "súplica", "intercessao", "intercessão", "jejum", "clamar"),
        listOf("salvacao", "salvação", "salvar", "redencao", "redenção", "justificacao", "justificação", "eterna", "resgate"),
        listOf("amor", "amar", "caridade", "agape", "ágape", "afeicao", "afeição", "proximo", "próximo"),
        listOf("sabedoria", "sabio", "sábio", "discernimento", "entendimento", "prudencia", "prudência", "conselho"),
        listOf("familia", "família", "casamento", "conjuge", "cônjuge", "esposa", "esposo", "marido", "mulher", "filhos", "pais", "lar"),
        listOf("sofrimento", "sofrer", "dor", "provacao", "provação", "tribulacao", "tribulação", "aflição", "aflicao", "consolo", "desanimo", "desânimo", "luta"),
        listOf("dinheiro", "riqueza", "riquezas", "prosperidade", "ofertas", "dizimo", "dízimo", "generosidade", "avareza", "mordomia"),
        listOf("espirito", "espírito", "consolador", "paracleto", "dons", "pentecostes", "santificacao", "santificação", "santidade", "santo"),
        listOf("igreja", "comunhao", "comunhão", "congregacao", "congregação", "corpo", "irmãos", "irmaos", "ministerio", "ministério"),
        listOf("esperanca", "esperança", "ceu", "céu", "eternidade", "ressurreicao", "ressurreição", "volta", "parousia"),
        listOf("pecado", "arrependimento", "arrepender", "confissao", "confissão", "culpa", "transgressao", "transgressão", "iniquidade"),
        listOf("proposito", "propósito", "vontade", "chamado", "vocacao", "vocação", "direcao", "direção", "caminho", "missao", "missão"),
        listOf("luto", "tristeza", "choro", "consolo", "consolacao", "consolação", "depressao", "depressão", "angustia", "angústia", "abatimento"),
        listOf("humildade", "humilde", "mansidao", "mansidão", "orgulho", "soberba", "servo"),
        listOf("lideranca", "liderança", "pastor", "pastoreio", "ensino", "discipulado", "exortacao", "exortação"),
        listOf("batalha", "espiritual", "armadura", "tentacao", "tentação", "vencer", "vitoria", "vitória"),
        listOf("adoracao", "adoração", "louvor", "culto", "reverencia", "reverência", "temor"),
        listOf("justica", "justiça", "justo", "retidao", "retidão", "verdade", "fidelidade")
    )

    // Safe morphological stem expansions (prefix length >= 4)
    private val stemExpansions: List<Pair<String, List<String>>> = listOf(
        "perdo" to listOf("perdao", "perdoar", "misericordia"),
        "santif" to listOf("santificacao", "santo", "santidade"),
        "justif" to listOf("justificacao", "justo", "justica"),
        "orac" to listOf("oracao", "orar", "suplica"),
        "orar" to listOf("oracao", "suplica", "clamar"),
        "ansio" to listOf("ansiedade", "preocupacao", "paz"),
        "ansie" to listOf("ansiedade", "ansioso", "paz"),
        "arrepend" to listOf("arrependimento", "arrepender", "pecado"),
        "esperanc" to listOf("esperanca", "esperar", "ressurreicao"),
        "misericord" to listOf("misericordia", "graca", "compaixao"),
        "humild" to listOf("humildade", "humilde", "mansidao"),
        "sabedor" to listOf("sabedoria", "sabio", "discernimento"),
        "desanim" to listOf("desanimo", "consolo", "esperanca", "sofrimento"),
        "sofri" to listOf("sofrimento", "sofrer", "tribulacao", "consolo"),
        "sofrer" to listOf("sofrimento", "aflição", "consolo"),
        "lutas" to listOf("provacao", "tribulacao", "batalha", "vitoria"),
        "reconcil" to listOf("reconciliacao", "paz", "perdao"),
        "batism" to listOf("batismo", "espirito", "fe")
    )

    suspend fun answer(
        context: Context,
        repository: EmetRepository,
        question: String,
        translationId: String,
        translationShortName: String,
        secondaryTranslationId: String = "",
        books: List<BibleBook>,
        allStrongEntries: List<StrongEntry>,
        conversationContext: AssistantConversationContext = AssistantConversationContext()
    ): AssistantAnswerPayload = withContext(Dispatchers.IO) {
        val trimmed = question.trim().take(500)
        if (trimmed.length < 2) {
            return@withContext AssistantAnswerPayload(
                summary = "Digite uma pergunta, tema bíblico, referência (ex.: João 3:16) ou código Strong (ex.: H2617).",
                sourceBadges = emptyList(),
                updatedContext = conversationContext
            )
        }

        runCatching { PtBrLiteRtNeuralEngine.ensureWarmup(context) }

        val booksById = books.associateBy { it.id }
        val detectedRefs = OfflineReferenceDetector.detectAll(trimmed, books)
        val proofreadQuestion = OfflinePortugueseProofreader.proofread(trimmed).text
        val explicitStrongCodes = strongCodeRegex.findAll(trimmed).map { m ->
            val letter = m.groupValues[1].uppercase(Locale.ROOT)
            val num = m.groupValues[2].toIntOrNull() ?: 0
            "$letter${num.toString().padStart(4, '0')}"
        }.distinct().toList()

        val isPersonQuery = isPersonBiographicalQuery(proofreadQuestion)
        val hasTopicalConcept = PtBrLiteRtNeuralEngine.hasTopicalConceptSignal(proofreadQuestion)
        val neuralIntent = PtBrLiteRtNeuralEngine.classifyIntentBlocking(proofreadQuestion)
        val queryVector = PtBrLiteRtNeuralEngine.encodeSemanticBlocking(proofreadQuestion)
        val ruleIntent = classifyFollowUpIntent(proofreadQuestion)
        val focusIntent = when {
            ruleIntent != AssistantFollowUpIntent.NONE -> ruleIntent
            isPersonQuery -> AssistantFollowUpIntent.NONE
            !hasTopicalConcept -> AssistantFollowUpIntent.NONE
            else -> neuralIntent?.suggestedFocusIntent ?: AssistantFollowUpIntent.NONE
        }

        val modeForFresh = detectStudyModeAndDepth(
            question = proofreadQuestion,
            focusIntent = focusIntent,
            neuralIntent = neuralIntent,
            previousContext = conversationContext,
            isContextFollowUp = false
        )
        val modeForFollowUp = detectStudyModeAndDepth(
            question = proofreadQuestion,
            focusIntent = focusIntent,
            neuralIntent = neuralIntent,
            previousContext = conversationContext,
            isContextFollowUp = true
        )

        // 1) Direct Strong code query
        if (explicitStrongCodes.isNotEmpty() && detectedRefs.isEmpty()) {
            return@withContext buildStrongDirectAnswer(
                context = context,
                repository = repository,
                strongCodes = explicitStrongCodes,
                allStrongEntries = allStrongEntries,
                translationId = translationId,
                translationShortName = translationShortName,
                booksById = booksById,
                focusIntent = focusIntent,
                studyMode = if (modeForFresh.studyMode == AssistantStudyMode.BALANCED) AssistantStudyMode.EXEGESIS else modeForFresh.studyMode,
                isDeepAnalysis = modeForFresh.isDeepAnalysis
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
                secondaryTranslationId = secondaryTranslationId,
                booksById = booksById,
                allStrongEntries = allStrongEntries,
                focusIntent = focusIntent,
                rawQuestion = proofreadQuestion,
                queryVector = queryVector,
                neuralIntent = neuralIntent,
                studyMode = modeForFresh.studyMode,
                isDeepAnalysis = modeForFresh.isDeepAnalysis
            )
        }

        // 2.5) Relative follow-up reference (e.g., "e o verso seguinte?", "e o versículo 17?", "e no cap 9?")
        if (detectedRefs.isEmpty() && conversationContext.activeRefs.isNotEmpty()) {
            val relativeRef = OfflineReferenceDetector.resolveRelativeFollowUpRef(
                rawQuestion = trimmed,
                activeRef = conversationContext.activeRefs.first(),
                booksById = booksById
            )
            if (relativeRef != null) {
                return@withContext buildReferenceAnswer(
                    context = context,
                    repository = repository,
                    refs = listOf(relativeRef),
                    translationId = translationId,
                    translationShortName = translationShortName,
                    secondaryTranslationId = secondaryTranslationId,
                    booksById = booksById,
                    allStrongEntries = allStrongEntries,
                    focusIntent = focusIntent,
                    isContextFollowUp = true,
                    rawQuestion = proofreadQuestion,
                    queryVector = queryVector,
                    neuralIntent = neuralIntent,
                    studyMode = modeForFollowUp.studyMode,
                    isDeepAnalysis = modeForFollowUp.isDeepAnalysis
                )
            }
        }

        // 2.6) Book-level mention without chapter/verse (e.g., "Quem escreveu Romanos?", "Tema de Apocalipse", "e em Mateus?")
        val mentionedBook = if (detectedRefs.isEmpty()) {
            OfflineReferenceDetector.detectMentionedBook(trimmed, books)
        } else {
            null
        }
        val keywords = extractKeywords(proofreadQuestion).ifEmpty { extractKeywords(trimmed) }
        val bookNameNorm = mentionedBook?.let { BibleSearchNormalizer.normalizeForBibleSearch(it.name) }.orEmpty()
        val substantiveNewKeywords = keywords.filter { kw ->
            val norm = BibleSearchNormalizer.normalizeForBibleSearch(kw)
            norm !in followUpOnlyWords && (bookNameNorm.isBlank() || norm != bookNameNorm)
        }

        val rawKeywordsForPerson = substantiveNewKeywords.ifEmpty { keywords }
        val detectedAspect = BiblicalCharacterCatalog.detectAspect(proofreadQuestion)
        val lexicalCharacter = if (detectedRefs.isEmpty() && explicitStrongCodes.isEmpty()) {
            BiblicalCharacterCatalog.findInKeywords(rawKeywordsForPerson, proofreadQuestion)
        } else {
            null
        }
        val semanticCharacter = if (
            lexicalCharacter == null &&
            detectedRefs.isEmpty() &&
            explicitStrongCodes.isEmpty() &&
            mentionedBook == null &&
            PtBrLiteRtNeuralEngine.isHighAccuracyNeuralActive &&
            (isPersonQuery || proofreadQuestion.contains("quem ", ignoreCase = true) || proofreadQuestion.contains("qual mulher", ignoreCase = true) || proofreadQuestion.contains("qual homem", ignoreCase = true) || proofreadQuestion.contains("qual rei", ignoreCase = true) || proofreadQuestion.contains("qual rainha", ignoreCase = true) || proofreadQuestion.contains("qual profeta", ignoreCase = true))
        ) {
            val hits = PtBrLiteRtNeuralEngine.searchSemanticCharacter(
                queryVector = queryVector,
                limit = 2,
                minSimilarity = PtBrLiteRtNeuralEngine.semanticCharacterThreshold()
            )
            val top = hits.firstOrNull()
            val second = hits.getOrNull(1)
            val minMargin = if (PtBrLiteRtNeuralEngine.isGraniteActive) 0.02f else 0.015f
            if (top != null && (second == null || top.second - second.second >= minMargin)) top.first else null
        } else {
            null
        }
        val directCharacter = lexicalCharacter ?: semanticCharacter
        val shouldRouteDirectCharacter = directCharacter != null && (
            isPersonQuery ||
                semanticCharacter != null ||
                (mentionedBook == null && focusIntent == AssistantFollowUpIntent.NONE && (
                    rawKeywordsForPerson.size == 1 ||
                        (detectedAspect != PersonQuestionAspect.WHO && rawKeywordsForPerson.size <= 2 && !hasTopicalConcept)
                    ))
            )
        if (shouldRouteDirectCharacter && directCharacter != null) {
            return@withContext buildCharacterAnswer(
                context = context,
                repository = repository,
                profile = directCharacter,
                aspect = detectedAspect,
                rawQuestion = proofreadQuestion,
                translationId = translationId,
                translationShortName = translationShortName,
                secondaryTranslationId = secondaryTranslationId,
                booksById = booksById,
                allStrongEntries = allStrongEntries,
                focusIntent = focusIntent,
                isContextFollowUp = false,
                queryVector = queryVector,
                neuralIntent = neuralIntent,
                studyMode = modeForFresh.studyMode,
                isDeepAnalysis = modeForFresh.isDeepAnalysis
            )
        }

        if (mentionedBook != null) {
            val isCrossBookCue = OfflineReferenceDetector.isCrossBookFollowUpCue(trimmed) && !conversationContext.isEmpty
            // Priority 1: Gospel Harmony parallel switch (e.g. "e em Lucas?" / "como Mateus conta?")
            if (isCrossBookCue && conversationContext.activeRefs.isNotEmpty() &&
                BookPanoramaAndHarmonyCatalog.isGospelBook(mentionedBook.id)
            ) {
                val gospelActiveRef = conversationContext.activeRefs.firstOrNull {
                    BookPanoramaAndHarmonyCatalog.isGospelBook(it.bookId) && it.bookId != mentionedBook.id
                }
                if (gospelActiveRef != null) {
                    val chapterEvents = BookPanoramaAndHarmonyCatalog.getHarmonyEventsForChapter(
                        gospelActiveRef.bookId,
                        gospelActiveRef.chapter
                    )
                    val matchedEvent = chapterEvents.firstOrNull { ev ->
                        val anchorV = gospelActiveRef.startVerse
                        anchorV == null || ev.passages.any {
                            it.bookId == gospelActiveRef.bookId &&
                                it.chapter == gospelActiveRef.chapter &&
                                anchorV in it.verseStart..it.verseEnd
                        }
                    } ?: chapterEvents.firstOrNull()
                    val parallel = matchedEvent?.passages?.firstOrNull { it.bookId == mentionedBook.id }
                    if (parallel != null) {
                        val parallelRef = DetectedBiblicalRef(
                            book = mentionedBook,
                            chapter = parallel.chapter,
                            startVerse = parallel.verseStart,
                            endVerse = parallel.verseEnd.coerceAtMost(parallel.verseStart + 5),
                            rawMatch = parallel.label
                        )
                        val crossBookMode = detectStudyModeAndDepth(
                            question = proofreadQuestion,
                            focusIntent = focusIntent,
                            neuralIntent = neuralIntent,
                            previousContext = conversationContext,
                            isContextFollowUp = isCrossBookCue
                        )
                        return@withContext buildReferenceAnswer(
                            context = context,
                            repository = repository,
                            refs = listOf(parallelRef),
                            translationId = translationId,
                            translationShortName = translationShortName,
                            secondaryTranslationId = secondaryTranslationId,
                            booksById = booksById,
                            allStrongEntries = allStrongEntries,
                            focusIntent = focusIntent,
                            isContextFollowUp = true,
                            rawQuestion = proofreadQuestion,
                            queryVector = queryVector,
                            neuralIntent = neuralIntent,
                            studyMode = crossBookMode.studyMode,
                            isDeepAnalysis = crossBookMode.isDeepAnalysis
                        )
                    }
                }
            }

            // Priority 2: Preserve active topic keywords when switching books (e.g. "e em Romanos?")
            val inheritedTopicKeywords = if (
                substantiveNewKeywords.isEmpty() &&
                isCrossBookCue &&
                conversationContext.activeTopicKeywords.isNotEmpty()
            ) {
                conversationContext.activeTopicKeywords
            } else {
                substantiveNewKeywords
            }

            val resolvedBookIntent = when {
                focusIntent != AssistantFollowUpIntent.NONE -> focusIntent
                inheritedTopicKeywords.isNotEmpty() -> AssistantFollowUpIntent.NONE
                else -> AssistantFollowUpIntent.PANORAMA_CONTEXT
            }
            val bookModeDetection = detectStudyModeAndDepth(
                question = proofreadQuestion,
                focusIntent = resolvedBookIntent,
                neuralIntent = neuralIntent,
                previousContext = conversationContext,
                isContextFollowUp = isCrossBookCue
            )

            return@withContext buildBookOverviewAnswer(
                context = context,
                repository = repository,
                book = mentionedBook,
                topicKeywordsInBook = inheritedTopicKeywords,
                translationId = translationId,
                translationShortName = translationShortName,
                secondaryTranslationId = secondaryTranslationId,
                booksById = booksById,
                allStrongEntries = allStrongEntries,
                focusIntent = resolvedBookIntent,
                rawQuestion = proofreadQuestion,
                queryVector = queryVector,
                neuralIntent = neuralIntent,
                isContextFollowUp = isCrossBookCue,
                studyMode = bookModeDetection.studyMode,
                isDeepAnalysis = bookModeDetection.isDeepAnalysis
            )
        }

        // 3) Conversational Follow-up Resolution (person -> narrative pronoun -> refs -> Strong -> topic)
        if (!conversationContext.isEmpty && isFollowUpQuery(trimmed, focusIntent, substantiveNewKeywords)) {
            val activeCharacter = conversationContext.activePersonId.takeIf { it.isNotBlank() }
                ?.let { BiblicalCharacterCatalog.findById(it) }
            when {
                activeCharacter != null -> {
                    val effectiveAspect = if (
                        detectedAspect == PersonQuestionAspect.WHO &&
                        focusIntent != AssistantFollowUpIntent.NONE &&
                        conversationContext.lastPersonAspect.isNotBlank()
                    ) {
                        runCatching { PersonQuestionAspect.valueOf(conversationContext.lastPersonAspect) }
                            .getOrDefault(PersonQuestionAspect.WHO)
                    } else {
                        detectedAspect
                    }
                    return@withContext buildCharacterAnswer(
                        context = context,
                        repository = repository,
                        profile = activeCharacter,
                        aspect = effectiveAspect,
                        rawQuestion = proofreadQuestion,
                        translationId = translationId,
                        translationShortName = translationShortName,
                        secondaryTranslationId = secondaryTranslationId,
                        booksById = booksById,
                        allStrongEntries = allStrongEntries,
                        focusIntent = focusIntent,
                        isContextFollowUp = true,
                        queryVector = queryVector,
                        neuralIntent = neuralIntent,
                        studyMode = modeForFollowUp.studyMode,
                        isDeepAnalysis = modeForFollowUp.isDeepAnalysis
                    )
                }
                conversationContext.activeTopicKeywords.isNotEmpty() &&
                    BiblicalCharacterCatalog.isNarrativePronounFollowUp(proofreadQuestion) -> {
                    val excludeKeys = conversationContext.activeRefs
                        .map { "${it.bookId}:${it.chapter}:${it.startVerse ?: 0}" }
                        .toSet()
                    return@withContext buildTopicAnswer(
                        context = context,
                        repository = repository,
                        keywords = conversationContext.activeTopicKeywords,
                        rawQuestion = proofreadQuestion,
                        translationId = translationId,
                        translationShortName = translationShortName,
                        secondaryTranslationId = secondaryTranslationId,
                        booksById = booksById,
                        allStrongEntries = allStrongEntries,
                        focusIntent = focusIntent,
                        isContextFollowUp = true,
                        queryVector = FloatArray(0),
                        neuralIntent = null,
                        isPersonQuery = true,
                        hasTopicalConcept = false,
                        diversifyByChapter = true,
                        excludeRefKeys = excludeKeys,
                        boostNarrativeTerms = narrativeBoostTermsForAspect(detectedAspect),
                        studyMode = modeForFollowUp.studyMode,
                        isDeepAnalysis = modeForFollowUp.isDeepAnalysis
                    )
                }
                conversationContext.activeRefs.isNotEmpty() -> {
                    val restoredRefs = conversationContext.activeRefs.mapNotNull { it.toDetectedRef(booksById) }
                    if (restoredRefs.isNotEmpty()) {
                        return@withContext buildReferenceAnswer(
                            context = context,
                            repository = repository,
                            refs = restoredRefs,
                            translationId = translationId,
                            translationShortName = translationShortName,
                            secondaryTranslationId = secondaryTranslationId,
                            booksById = booksById,
                            allStrongEntries = allStrongEntries,
                            focusIntent = focusIntent,
                            isContextFollowUp = true,
                            rawQuestion = proofreadQuestion,
                            queryVector = queryVector,
                            neuralIntent = neuralIntent,
                            studyMode = modeForFollowUp.studyMode,
                            isDeepAnalysis = modeForFollowUp.isDeepAnalysis
                        )
                    }
                }
                conversationContext.activeStrongCodes.isNotEmpty() -> {
                    return@withContext buildStrongDirectAnswer(
                        context = context,
                        repository = repository,
                        strongCodes = conversationContext.activeStrongCodes,
                        allStrongEntries = allStrongEntries,
                        translationId = translationId,
                        translationShortName = translationShortName,
                        booksById = booksById,
                        focusIntent = focusIntent,
                        isContextFollowUp = true,
                        studyMode = modeForFollowUp.studyMode,
                        isDeepAnalysis = modeForFollowUp.isDeepAnalysis
                    )
                }
                conversationContext.activeTopicKeywords.isNotEmpty() -> {
                    val topicHint = conversationContext.activeTitleHint.ifBlank {
                        conversationContext.activeTopicKeywords.joinToString(" ")
                    }
                    val followUpVec = PtBrLiteRtNeuralEngine.encodeSemanticBlocking(
                        "$topicHint $proofreadQuestion"
                    ).takeIf { it.isNotEmpty() } ?: queryVector
                    return@withContext buildTopicAnswer(
                        context = context,
                        repository = repository,
                        keywords = conversationContext.activeTopicKeywords,
                        rawQuestion = proofreadQuestion,
                        translationId = translationId,
                        translationShortName = translationShortName,
                        secondaryTranslationId = secondaryTranslationId,
                        booksById = booksById,
                        allStrongEntries = allStrongEntries,
                        focusIntent = focusIntent,
                        isContextFollowUp = true,
                        queryVector = followUpVec,
                        neuralIntent = neuralIntent,
                        studyMode = modeForFollowUp.studyMode,
                        isDeepAnalysis = modeForFollowUp.isDeepAnalysis
                    )
                }
            }
        }

        // 4) Lexical / Original-language or general conceptual/doctrinal question (with gated LiteRT semantic rescue)
        val rawTopicKeywords = substantiveNewKeywords.ifEmpty { keywords }
        val neuralActive = PtBrLiteRtNeuralEngine.isHighAccuracyNeuralActive
        val effectiveTopicKeywords = when {
            rawTopicKeywords.isNotEmpty() -> rawTopicKeywords
            (hasTopicalConcept || neuralActive) && !isPersonQuery ->
                PtBrLiteRtNeuralEngine.searchSemanticDictionary(
                    queryVector = queryVector,
                    limit = 2,
                    minSimilarity = PtBrLiteRtNeuralEngine.semanticDictionaryStrictThreshold()
                )
                    .flatMap { (d, _) -> extractKeywords(d.termPt) }
                    .distinct()
            else -> emptyList()
        }
        if (effectiveTopicKeywords.isEmpty()) {
            return@withContext AssistantAnswerPayload(
                summary = "Não identifiquei termos-chave suficientes na pergunta. Tente incluir um tema (ex.: ansiedade, perdão, graça), o nome de um livro (ex.: Romanos), uma referência (ex.: Salmo 23) ou um código Strong (ex.: G26).",
                sourceBadges = emptyList(),
                updatedContext = conversationContext
            )
        }

        buildTopicAnswer(
            context = context,
            repository = repository,
            keywords = effectiveTopicKeywords,
            rawQuestion = proofreadQuestion,
            translationId = translationId,
            translationShortName = translationShortName,
            secondaryTranslationId = secondaryTranslationId,
            booksById = booksById,
            allStrongEntries = allStrongEntries,
            focusIntent = focusIntent,
            isContextFollowUp = false,
            queryVector = queryVector,
            neuralIntent = neuralIntent,
            isPersonQuery = isPersonQuery,
            hasTopicalConcept = hasTopicalConcept,
            studyMode = modeForFresh.studyMode,
            isDeepAnalysis = modeForFresh.isDeepAnalysis
        )
    }

    internal fun classifyFollowUpIntent(question: String): AssistantFollowUpIntent {
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(question)
        val hasTranslationCue = norm.contains("traduc") || norm.contains("versoes") || norm.contains("versao") ||
            norm.contains("outras biblias") || norm.contains("lado a lado") ||
            Regex("""\b(?:kjf|arc|nvi|ara|acf|naa|nvt)\b""").containsMatchIn(norm)
        val isConceptualComparison = norm.contains("compar") && !hasTranslationCue &&
            Regex("""\b(?:e|com|vs|versus|contra|entre)\b""").containsMatchIn(norm)

        return when {
            norm.contains("grego") || norm.contains("hebraico") || norm.contains("aramaico") ||
                norm.contains("original") || norm.contains("strong") || norm.contains("translit") ||
                norm.contains("etimolog") || norm.contains("lema") -> AssistantFollowUpIntent.ORIGINAL
            hasTranslationCue || (norm.contains("compar") && !isConceptualComparison) ->
                AssistantFollowUpIntent.TRANSLATIONS
            norm.contains("caderno") || norm.contains("anotei") || norm.contains("anotac") ||
                norm.contains("minhas notas") || norm.contains("destaque") -> AssistantFollowUpIntent.PERSONAL_NOTES
            norm.contains("panorama") || norm.contains("contexto") || norm.contains("historic") ||
                norm.contains("autor") || norm.contains("escreveu") || norm.contains("epoca") ||
                norm.contains("destinatari") || norm.contains("harmonia") ||
                norm.contains("sinotic") || norm.contains("citac") -> AssistantFollowUpIntent.PANORAMA_CONTEXT
            norm.contains("comentario") || norm.contains("patristic") || norm.contains("catena") ||
                norm.contains("aquifer") || norm.contains("massoret") -> AssistantFollowUpIntent.COMMENTARIES
            norm.contains("referencia") || norm.contains("cruzad") || norm.contains("paralel") ||
                norm.contains("tsk") -> AssistantFollowUpIntent.CROSS_REFS
            norm.contains("devocional") || norm.contains("spurgeon") || norm.contains("meditac") ->
                AssistantFollowUpIntent.DEVOTIONALS
            norm.contains("o que e ") || norm.contains("definicao") || norm.contains("conceito") ||
                norm.contains("doutrina") || norm.contains("dicionario") ->
                AssistantFollowUpIntent.DICTIONARY
            else -> AssistantFollowUpIntent.NONE
        }
    }

    internal data class StudyModeDetectionResult(
        val studyMode: AssistantStudyMode,
        val isDeepAnalysis: Boolean
    )

    internal fun detectStudyModeAndDepth(
        question: String,
        focusIntent: AssistantFollowUpIntent = AssistantFollowUpIntent.NONE,
        neuralIntent: NeuralIntentPrediction? = null,
        previousContext: AssistantConversationContext = AssistantConversationContext(),
        isContextFollowUp: Boolean = false
    ): StudyModeDetectionResult {
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(question)
        val hasDepthCue = norm.contains("aprofund") || norm.contains("detalh") ||
            norm.contains("completo") || norm.contains("completa") ||
            norm.contains("exaustiv") || norm.contains("tudo sobre") ||
            norm.contains("mais fundo") || norm.contains("analise") ||
            norm.contains("exposicao") || norm.contains("estudo completo")
        val isDeepAnalysis = hasDepthCue || (isContextFollowUp && previousContext.isDeepAnalysis)

        val explicitMode: AssistantStudyMode? = when {
            norm.contains("sermao") || norm.contains("pregar") || norm.contains("pregac") ||
                norm.contains("esboco") || norm.contains("homilet") || norm.contains("culto") ||
                norm.contains("mensagem para") || norm.contains("topicos para") ->
                AssistantStudyMode.SERMON

            norm.contains("exeges") || norm.contains("original") || norm.contains("grego") ||
                norm.contains("hebraic") || norm.contains("aramaic") || norm.contains("strong") ||
                norm.contains("interlinear") || norm.contains("etimolog") || norm.contains("morfolog") ||
                norm.contains("patristic") || norm.contains("comentar") || norm.contains("catena") ||
                norm.contains("aquifer") || norm.contains("traduc") || norm.contains("versoes") ->
                AssistantStudyMode.EXEGESIS

            norm.contains("devocional") || norm.contains("meditac") || norm.contains("aplicac") ||
                norm.contains("para minha vida") || norm.contains("dia a dia") || norm.contains("oracao") ||
                norm.contains("consolo") || norm.contains("ansiedad") || norm.contains("desanimo") ||
                norm.contains("tristeza") || norm.contains("luto") || norm.contains("medo") ||
                norm.contains("como vencer") || norm.contains("como lidar") || norm.contains("spurgeon") ->
                AssistantStudyMode.DEVOTIONAL

            norm.contains("panorama") || norm.contains("contexto histor") || norm.contains("quem escreveu") ||
                norm.contains("autoria") || norm.contains("destinatar") || norm.contains("harmonia") ||
                norm.contains("sinotic") || norm.contains("cronolog") || norm.contains("epoca") ->
                AssistantStudyMode.PANORAMA

            norm.contains("doutrina") || norm.contains("teolog") || norm.contains("conceito") ||
                norm.contains("definicao") || norm.contains("justificac") || norm.contains("santificac") ||
                norm.contains("trindade") || norm.contains("soteriolog") || norm.contains("escatolog") ||
                norm.contains("alianca") ->
                AssistantStudyMode.DOCTRINE

            else -> null
        }

        val resolvedMode = when {
            explicitMode != null -> explicitMode
            focusIntent == AssistantFollowUpIntent.ORIGINAL ||
                focusIntent == AssistantFollowUpIntent.COMMENTARIES ||
                focusIntent == AssistantFollowUpIntent.TRANSLATIONS -> AssistantStudyMode.EXEGESIS
            focusIntent == AssistantFollowUpIntent.DEVOTIONALS -> AssistantStudyMode.DEVOTIONAL
            focusIntent == AssistantFollowUpIntent.DICTIONARY -> AssistantStudyMode.DOCTRINE
            focusIntent == AssistantFollowUpIntent.PANORAMA_CONTEXT -> AssistantStudyMode.PANORAMA
            neuralIntent?.isPastoralCounsel == true -> AssistantStudyMode.DEVOTIONAL
            neuralIntent?.isComparative == true -> AssistantStudyMode.EXEGESIS
            neuralIntent?.isCausalWhy == true -> AssistantStudyMode.DOCTRINE
            isContextFollowUp -> previousContext.studyMode
            else -> AssistantStudyMode.BALANCED
        }

        return StudyModeDetectionResult(
            studyMode = resolvedMode,
            isDeepAnalysis = isDeepAnalysis
        )
    }

    internal fun isFollowUpQuery(
        rawQuestion: String,
        intent: AssistantFollowUpIntent,
        substantiveNewKeywords: List<String>
    ): Boolean {
        if (substantiveNewKeywords.isEmpty()) return true
        if (BiblicalCharacterCatalog.isNarrativePronounFollowUp(rawQuestion)) return true
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(rawQuestion)
        val hasPronounFollowUp = norm.contains("disso") || norm.contains("sobre isso") ||
            norm.contains("nela") || norm.contains("nele") || norm.contains("nesse texto") ||
            norm.contains("essa passagem") || norm.contains("esse verso") || norm.contains("esse versiculo")
        return hasPronounFollowUp && (intent != AssistantFollowUpIntent.NONE || substantiveNewKeywords.size <= 1)
    }

    private suspend fun buildCharacterAnswer(
        context: Context,
        repository: EmetRepository,
        profile: BiblicalCharacterProfile,
        aspect: PersonQuestionAspect,
        rawQuestion: String,
        translationId: String,
        translationShortName: String,
        secondaryTranslationId: String,
        booksById: Map<Int, BibleBook>,
        allStrongEntries: List<StrongEntry>,
        focusIntent: AssistantFollowUpIntent,
        isContextFollowUp: Boolean,
        queryVector: FloatArray = FloatArray(0),
        neuralIntent: NeuralIntentPrediction? = null,
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): AssistantAnswerPayload {
        val orderedMilestones = orderMilestonesForAspect(profile.keyActions, aspect)
        val verseHits = mutableListOf<AssistantVerseHit>()
        val loadedMilestones = mutableListOf<Pair<CharacterActionMilestone, AssistantVerseHit>>()
        for ((idx, m) in orderedMilestones.withIndex()) {
            val found = runCatching {
                repository.getSingleVerse(translationId, m.bookId, m.chapter, m.verse)
            }.getOrNull() ?: continue
            val bookName = booksById[m.bookId]?.name ?: m.label.substringBeforeLast(' ')
            val badge = when {
                idx == 0 && aspect == PersonQuestionAspect.END -> "Desfecho"
                idx == 0 && aspect == PersonQuestionAspect.LESSON -> "Lição bíblica"
                idx == 0 && aspect == PersonQuestionAspect.ACTIONS -> "Ação-chave"
                idx == 0 -> "Introdução"
                else -> "Marco ${idx + 1}"
            }
            val hit = AssistantVerseHit(
                bookId = found.bookId,
                chapter = found.chapter,
                verse = found.verse,
                referenceLabel = "$bookName ${found.chapter}:${found.verse}",
                text = found.text.trim(),
                translationShortName = translationShortName,
                badge = badge
            )
            verseHits.add(hit)
            loadedMilestones.add(m to hit)
        }

        val anchorVerse = verseHits.firstOrNull()
        val anchorBookId = anchorVerse?.bookId ?: profile.keyActions.firstOrNull()?.bookId ?: 1
        val anchorCh = anchorVerse?.chapter ?: profile.keyActions.firstOrNull()?.chapter ?: 1
        val anchorV = anchorVerse?.verse ?: profile.keyActions.firstOrNull()?.verse ?: 1
        val anchorLabel = anchorVerse?.referenceLabel ?: profile.keyActions.firstOrNull()?.label ?: profile.namePt

        val comparisons = if (anchorVerse != null) {
            loadTranslationComparisons(
                repository = repository,
                bookId = anchorBookId,
                chapter = anchorCh,
                verse = anchorV,
                primaryTranslationId = translationId,
                secondaryTranslationId = secondaryTranslationId
            )
        } else {
            emptyList()
        }

        val overlapTerms = (listOf(profile.namePt) + extractKeywords(rawQuestion)).distinct()
        val commentaryPool = mutableListOf<com.example.data.model.VerseCommentary>()
        for (vh in verseHits.take(3)) {
            val verseComms = runCatching {
                repository.getCommentariesForVerse(vh.bookId, vh.chapter, vh.verse, limit = 10)
            }.getOrDefault(emptyList())
            commentaryPool.addAll(verseComms)
        }
        val commentaryHits = balanceCommentaries(commentaryPool, limit = 4).map { c ->
            val bookName = booksById[c.bookId]?.name ?: "Livro ${c.bookId}"
            AssistantCommentaryHit(
                source = c.source,
                referenceLabel = "$bookName ${c.chapter}:${c.verse}",
                title = c.title.trim(),
                excerpt = OfflineNarrativeSynthesizer.extractBestPassage(
                    text = c.content,
                    queryTerms = overlapTerms,
                    queryVector = queryVector,
                    maxChars = 270
                ),
                bookId = c.bookId,
                chapter = c.chapter,
                verse = c.verse,
                traditionLabel = classifyCommentaryTraditionLabel(c.source, c.type)
            )
        }

        // Strong lexicon: curated character codes first, then non-generic anchor interlinear words
        val strongHits = mutableListOf<AssistantStrongHit>()
        val seenStrong = mutableSetOf<String>()
        for (code in profile.strongCodes) {
            val normCode = code.trim().uppercase(Locale.ROOT)
            if (normCode in genericStrongCodes || !seenStrong.add(normCode)) continue
            val entry = runCatching { repository.getStrongByCode(normCode) }.getOrNull()
                ?: allStrongEntries.firstOrNull { it.code.equals(normCode, ignoreCase = true) }
            if (entry != null) strongHits.add(entry.toAssistantHit(usageHint = profile.namePt))
        }
        if (anchorVerse != null && strongHits.size < 4) {
            runCatching { repository.getInterlinearForVerse(anchorBookId, anchorCh, anchorV) }
                .getOrDefault(emptyList())
                .filter {
                    val code = it.strongCode.trim().uppercase(Locale.ROOT)
                    code.isNotBlank() && code !in genericStrongCodes && it.glossPt.trim().length >= 3
                }
                .distinctBy { it.strongCode.trim().uppercase(Locale.ROOT) }
                .take(4)
                .forEach { w ->
                    val normCode = w.strongCode.trim().uppercase(Locale.ROOT)
                    if (strongHits.size >= 4 || !seenStrong.add(normCode)) return@forEach
                    val entry = runCatching { repository.getStrongByCode(normCode) }.getOrNull()
                        ?: allStrongEntries.firstOrNull { it.code.equals(normCode, ignoreCase = true) }
                    if (entry != null && !isGenericProperNameDef(entry.shortDef)) {
                        strongHits.add(entry.toAssistantHit(usageHint = w.glossPt))
                    }
                }
        }

        val personalNotes = findPersonalNotesAndHighlights(
            repository = repository,
            booksById = booksById,
            translationId = translationId,
            targetRefs = emptyList(),
            keywords = listOf(profile.namePt),
            knownVerses = verseHits,
            queryVector = queryVector,
            limit = 4
        )

        val citationHits = mutableListOf<AssistantCitationHit>()
        val seenCit = mutableSetOf<String>()
        for (vh in verseHits.take(3)) {
            if (citationHits.size >= 3) break
            runCatching {
                BiblicalCitationsCatalog.findCitationsForVerse(vh.bookId, vh.chapter, vh.verse)
            }.getOrDefault(emptyList()).forEach { c ->
                val tk = "${c.toBookId}:${c.toChapter}:${c.toVerse}"
                if (citationHits.size >= 3 || !seenCit.add(tk)) return@forEach
                val targetVerse = repository.getSingleVerse(translationId, c.toBookId, c.toChapter, c.toVerse)
                val targetBook = booksById[c.toBookId]?.name ?: "Livro ${c.toBookId}"
                citationHits.add(
                    AssistantCitationHit(
                        category = c.category,
                        targetReferenceLabel = "$targetBook ${c.toChapter}:${c.toVerse}",
                        targetText = targetVerse?.text?.trim().orEmpty(),
                        note = c.note,
                        bookId = c.toBookId,
                        chapter = c.toChapter,
                        verse = c.toVerse
                    )
                )
            }
        }

        val crossRefHits = mutableListOf<AssistantVerseHit>()
        if (anchorVerse != null) {
            runCatching {
                repository.getCrossReferencesForVerse(anchorBookId, anchorCh, anchorV, limit = 6)
            }.getOrDefault(emptyList()).take(4).forEach { xr ->
                val targetVerse = repository.getSingleVerse(translationId, xr.toBookId, xr.toChapter, xr.toVerse) ?: return@forEach
                val targetBook = booksById[xr.toBookId]?.name ?: "Livro ${xr.toBookId}"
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

        val panoramas = listOfNotNull(buildPanoramaHit(anchorBookId, booksById))
        val devHits = if (focusIntent == AssistantFollowUpIntent.DEVOTIONALS) {
            searchDevotionals(context, listOf(profile.namePt), limit = 2)
        } else {
            emptyList()
        }

        val badges = buildList {
            add(profile.roleLabel)
            if (verseHits.isNotEmpty()) add("${verseHits.size} marco(s) bíblico(s)")
            if (comparisons.size > 1) add("${comparisons.size} traduções")
            if (strongHits.isNotEmpty()) add("${strongHits.size} termo(s) original")
            if (commentaryHits.isNotEmpty()) add("${commentaryHits.size} comentário(s)")
            if (personalNotes.isNotEmpty()) add("${personalNotes.size} do Caderno")
            if (crossRefHits.isNotEmpty()) add("${crossRefHits.size} ref. TSK")
        }

        val summary = when (focusIntent) {
            AssistantFollowUpIntent.ORIGINAL,
            AssistantFollowUpIntent.TRANSLATIONS,
            AssistantFollowUpIntent.COMMENTARIES,
            AssistantFollowUpIntent.CROSS_REFS,
            AssistantFollowUpIntent.PERSONAL_NOTES,
            AssistantFollowUpIntent.DEVOTIONALS -> OfflineNarrativeSynthesizer.synthesizeReferenceNarrative(
                primaryRefLabel = "${profile.namePt} ($anchorLabel)",
                anchorLabel = anchorLabel,
                translationShortName = translationShortName,
                focusIntent = focusIntent,
                isContextFollowUp = isContextFollowUp,
                verses = verseHits,
                comparisons = comparisons,
                personalNotes = personalNotes,
                strongEntries = strongHits,
                commentaries = commentaryHits,
                panoramas = panoramas,
                harmonyEvents = emptyList(),
                citations = citationHits,
                crossReferences = crossRefHits,
                devotionals = devHits,
                studyMode = studyMode,
                isDeepAnalysis = isDeepAnalysis
            )
            else -> buildCharacterNarrative(
                profile = profile,
                aspect = aspect,
                orderedMilestones = orderedMilestones,
                anchorVerse = anchorVerse,
                commentaries = commentaryHits
            )
        }

        val nextContext = AssistantConversationContext(
            activeRefs = anchorVerse?.let {
                listOf(AssistantActiveRef(it.bookId, it.chapter, it.verse, it.verse, it.referenceLabel))
            } ?: emptyList(),
            activeStrongCodes = strongHits.filter { !isGenericProperNameDef(it.shortDef) }.take(2).map { it.code },
            activeTopicKeywords = listOf(profile.namePt.lowercase(Locale.ROOT)),
            activeTitleHint = profile.namePt,
            lastIntent = focusIntent,
            activePersonId = profile.id,
            activePersonName = profile.namePt,
            lastPersonAspect = aspect.name,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )

        val payload = AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            comparisonReferenceLabel = anchorLabel,
            comparisonBookId = anchorBookId,
            comparisonChapter = anchorCh,
            comparisonVerse = anchorV,
            translationComparisons = comparisons,
            personalNotes = personalNotes,
            strongEntries = strongHits,
            commentaries = commentaryHits,
            bookPanoramas = panoramas,
            citations = citationHits,
            crossReferences = crossRefHits,
            devotionals = devHits,
            updatedContext = nextContext,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )
        return payload.copy(
            followUpSuggestions = buildFollowUpSuggestions(payload, focusIntent)
        )
    }

    private fun orderMilestonesForAspect(
        milestones: List<CharacterActionMilestone>,
        aspect: PersonQuestionAspect
    ): List<CharacterActionMilestone> {
        if (milestones.size <= 1) return milestones
        return when (aspect) {
            PersonQuestionAspect.WHO -> milestones
            PersonQuestionAspect.ACTIONS -> {
                val droppedIntro = milestones.drop(1)
                droppedIntro + milestones.first()
            }
            PersonQuestionAspect.END -> {
                val endMarkers = listOf("lançada", "morte", "morre", "morreu", "ferido", "cruz", "translad", "sepult", "martir", "remorso", "fim", "velhice", "juízo")
                val endIdx = milestones.indexOfLast { m ->
                    val s = m.summaryPt.lowercase(Locale.ROOT)
                    endMarkers.any { s.contains(it) }
                }.takeIf { it >= 0 } ?: milestones.lastIndex
                listOf(milestones[endIdx]) + milestones.filterIndexed { i, _ -> i != endIdx }
            }
            PersonQuestionAspect.LESSON -> {
                listOf(milestones.last()) + milestones.dropLast(1)
            }
        }
    }

    private fun buildCharacterNarrative(
        profile: BiblicalCharacterProfile,
        aspect: PersonQuestionAspect,
        orderedMilestones: List<CharacterActionMilestone>,
        anchorVerse: AssistantVerseHit?,
        commentaries: List<AssistantCommentaryHit>
    ): String {
        val paragraphs = mutableListOf<String>()
        when (aspect) {
            PersonQuestionAspect.WHO -> {
                paragraphs.add(profile.whoWasPt)
                val arc = profile.keyActions.take(4).joinToString(" · ") { "${it.label}: ${it.summaryPt.trimEnd('.')}" }
                if (arc.isNotBlank()) {
                    paragraphs.add("Na narrativa bíblica: $arc.")
                }
            }
            PersonQuestionAspect.ACTIONS -> {
                paragraphs.add(profile.whatDidPt)
                val bullets = orderedMilestones.take(4).joinToString("\n") { m ->
                    "• ${m.label}: ${m.summaryPt}"
                }
                if (bullets.isNotBlank()) {
                    paragraphs.add(bullets)
                }
            }
            PersonQuestionAspect.END -> {
                paragraphs.add(profile.howEndedPt)
                orderedMilestones.firstOrNull()?.let { m ->
                    paragraphs.add("Referência principal: ${m.label} — ${m.summaryPt}")
                }
            }
            PersonQuestionAspect.LESSON -> {
                paragraphs.add(profile.spiritualLessonPt)
                orderedMilestones.firstOrNull()?.let { m ->
                    paragraphs.add("Passagem de referência: ${m.label} — ${m.summaryPt}")
                }
            }
        }

        if (anchorVerse != null && aspect != PersonQuestionAspect.ACTIONS) {
            paragraphs.add("Em ${anchorVerse.referenceLabel} (${anchorVerse.translationShortName}): \"${trimExcerpt(anchorVerse.text, 190)}\"")
        }
        if (profile.relatedNames.isNotEmpty() && aspect == PersonQuestionAspect.WHO) {
            paragraphs.add("Personagens ligados: ${profile.relatedNames.joinToString(", ")}.")
        }
        val ptComm = commentaries.firstOrNull {
            val lower = " " + it.excerpt.lowercase(Locale.ROOT) + " "
            val en = listOf(" the ", " and ", " concerning ", " which ").count { m -> lower.contains(m) }
            en < 2
        }
        if (ptComm != null && aspect == PersonQuestionAspect.END && paragraphs.size < 3) {
            paragraphs.add("${ptComm.source} em ${ptComm.referenceLabel}: ${trimExcerpt(ptComm.excerpt, 155)}")
        }
        return paragraphs.joinToString("\n\n")
    }

    private suspend fun buildTopicAnswer(
        context: Context,
        repository: EmetRepository,
        keywords: List<String>,
        rawQuestion: String,
        translationId: String,
        translationShortName: String,
        secondaryTranslationId: String,
        booksById: Map<Int, BibleBook>,
        allStrongEntries: List<StrongEntry>,
        focusIntent: AssistantFollowUpIntent,
        isContextFollowUp: Boolean,
        queryVector: FloatArray = FloatArray(0),
        neuralIntent: NeuralIntentPrediction? = null,
        isPersonQuery: Boolean = false,
        hasTopicalConcept: Boolean = true,
        diversifyByChapter: Boolean = false,
        excludeRefKeys: Set<String> = emptySet(),
        boostNarrativeTerms: List<String> = emptyList(),
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): AssistantAnswerPayload {
        val prefersOriginal = focusIntent == AssistantFollowUpIntent.ORIGINAL ||
            rawQuestion.contains("significa", ignoreCase = true)
        val neuralActive = PtBrLiteRtNeuralEngine.isHighAccuracyNeuralActive
        val allowSemanticFallback = (hasTopicalConcept || neuralActive) && !isPersonQuery && queryVector.isNotEmpty()

        // Pre-resolve biblical proper-name / phonetic spelling variants if direct verse lookup finds 0 hits
        val correctedTermsMap = linkedMapOf<String, String>()
        val candidateVerses = linkedMapOf<String, BibleVerse>()
        val keyPassageKeys = mutableSetOf<String>()
        val exactPhraseMatchedKeys = mutableSetOf<String>()

        for (kw in keywords.take(4)) {
            val directFound = runCatching {
                repository.searchVerses(
                    translationId = translationId,
                    query = kw,
                    ignorePunctuation = true
                )
            }.getOrDefault(emptyList())
            if (directFound.isNotEmpty()) {
                for (v in directFound.take(60)) {
                    candidateVerses.putIfAbsent("${v.bookId}:${v.chapter}:${v.verse}", v)
                }
            } else {
                // Safe phonetic/spelling fallback (e.g., "jesabel" -> "jezabel")
                for (variant in generateBiblicalSpellingVariants(kw)) {
                    val varFound = runCatching {
                        repository.searchVerses(
                            translationId = translationId,
                            query = variant,
                            ignorePunctuation = true
                        )
                    }.getOrDefault(emptyList())
                    if (varFound.isNotEmpty()) {
                        correctedTermsMap[kw] = variant
                        for (v in varFound.take(60)) {
                            candidateVerses.putIfAbsent("${v.bookId}:${v.chapter}:${v.verse}", v)
                        }
                        break
                    }
                }
            }
        }

        val resolvedKeywords = keywords.map { correctedTermsMap[it] ?: it }.distinct()
        val effectiveNeuralIntent = if (isPersonQuery) null else neuralIntent
        val expandedKeywords = if (isPersonQuery) emptyList() else expandWithSynonyms(resolvedKeywords)
        val inflectedTerms = if (isPersonQuery) emptyList() else resolvedKeywords.flatMap { generatePortugueseInflections(it) }.distinct()
        val primaryTerms = (resolvedKeywords + expandedKeywords + inflectedTerms).distinct().take(12)
        val queryOverlapTerms = (resolvedKeywords + primaryTerms).distinct()

        // 1) Hybrid Lexical + gated LiteRT PT-BR Semantic Theological Dictionary search
        val lexicalDicts = searchUnifiedDictionaryEntries(primaryTerms, limit = 4)
        val semanticDicts = if (allowSemanticFallback) {
            PtBrLiteRtNeuralEngine.searchSemanticDictionary(
                queryVector = queryVector,
                limit = 4,
                minSimilarity = PtBrLiteRtNeuralEngine.semanticDictionaryThreshold()
            ).map { it.first }
        } else {
            emptyList()
        }
        val matchedRawDicts = (lexicalDicts + semanticDicts)
            .distinctBy { it.id }
            .take(4)
        val dictHits = matchedRawDicts.map { d ->
            AssistantDictHit(
                termPt = d.termPt,
                category = d.category,
                originalTerms = d.originalTerms,
                strongCodes = d.strongCodes,
                summary = d.summary.trim(),
                biblicalTheology = OfflineNarrativeSynthesizer.extractBestPassage(
                    text = d.biblicalTheology,
                    queryTerms = queryOverlapTerms,
                    queryVector = if (allowSemanticFallback) queryVector else FloatArray(0),
                    isCausalWhy = effectiveNeuralIntent?.isCausalWhy == true,
                    isComparative = effectiveNeuralIntent?.isComparative == true,
                    maxChars = 240
                )
            )
        }

        // 1.5) Hybrid Lexical + gated LiteRT Gospel Harmony events
        val lexicalHarmony = searchHarmonyEventsByQuery(rawQuestion, resolvedKeywords, limit = 2)
        val semanticHarmony = if (allowSemanticFallback) {
            PtBrLiteRtNeuralEngine.searchSemanticHarmony(
                queryVector = queryVector,
                limit = 2,
                minSimilarity = PtBrLiteRtNeuralEngine.semanticHarmonyThreshold()
            ).map { it.first }
        } else {
            emptyList()
        }
        val matchedHarmonyEvents = (lexicalHarmony + semanticHarmony)
            .distinctBy { it.id }
            .take(2)
        val harmonyHits = matchedHarmonyEvents.map { ev ->
            val p = ev.passages.first()
            AssistantHarmonyHit(
                periodLabel = ev.periodLabel,
                title = ev.title,
                summaryPt = ev.summaryPt,
                parallelLabels = ev.passages.map { it.label },
                bookId = p.bookId,
                chapter = p.chapter,
                verseStart = p.verseStart
            )
        }

        // 2) Gather additional candidates from matching dictionary entries, harmony events,
        //    exact compound phrases, and top inflections/synonyms (without duplicating candidateVerses map)
        for (d in matchedRawDicts) {
            for (kp in d.keyPassages) {
                val kpKey = "${kp.bookId}:${kp.chapter}:${kp.verse}"
                keyPassageKeys.add(kpKey)
                if (kpKey !in candidateVerses) {
                    val v = repository.getSingleVerse(translationId, kp.bookId, kp.chapter, kp.verse)
                    if (v != null) candidateVerses[kpKey] = v
                }
            }
        }

        for (ev in matchedHarmonyEvents) {
            for (p in ev.passages.take(2)) {
                val maxV = p.verseEnd.coerceAtMost(p.verseStart + 2)
                for (vNum in p.verseStart..maxV) {
                    val key = "${p.bookId}:${p.chapter}:$vNum"
                    if (vNum == p.verseStart) keyPassageKeys.add(key)
                    if (key !in candidateVerses) {
                        val v = repository.getSingleVerse(translationId, p.bookId, p.chapter, vNum)
                        if (v != null) candidateVerses[key] = v
                    }
                }
            }
        }

        val compoundPhrases = extractCompoundPhrases(rawQuestion, resolvedKeywords)
        for (phrase in compoundPhrases) {
            val found = runCatching {
                repository.searchVerses(
                    translationId = translationId,
                    query = phrase,
                    ignorePunctuation = true
                )
            }.getOrDefault(emptyList())
            for (v in found.take(30)) {
                val key = "${v.bookId}:${v.chapter}:${v.verse}"
                exactPhraseMatchedKeys.add(key)
                candidateVerses.putIfAbsent(key, v)
            }
        }

        val extraSearchQueries = (inflectedTerms.take(3) + expandedKeywords.take(3)).distinct().take(4)
        for (term in extraSearchQueries) {
            val found = runCatching {
                repository.searchVerses(
                    translationId = translationId,
                    query = term,
                    ignorePunctuation = true
                )
            }.getOrDefault(emptyList())
            for (v in found.take(60)) {
                candidateVerses.putIfAbsent("${v.bookId}:${v.chapter}:${v.verse}", v)
            }
        }

        // Fetch personal highlight/note keys to boost & surface user's Caderno connections
        val allNotes = runCatching { repository.getAllNotesOnce() }.getOrDefault(emptyList())
        val allHighlights = runCatching { repository.getAllHighlightsOnce() }.getOrDefault(emptyList())
        val personalNoteKeys = (allNotes.map { "${it.bookId}:${it.chapter}:${it.verse}" } +
            allHighlights.map { "${it.bookId}:${it.chapter}:${it.verse}" }).toSet()

        val verseSemanticScorer: ((BibleVerse) -> Int)? =
            if (PtBrLiteRtNeuralEngine.isGraniteActive && queryVector.isNotEmpty()) {
                { verse ->
                    val vVec = PtBrLiteRtNeuralEngine.encodePassageBlocking(verse.text)
                    val cos = PtBrLiteRtNeuralEngine.cosineSimilarity(queryVector, vVec)
                    PtBrLiteRtNeuralEngine.scoreVerseGraniteBonus(cos)
                }
            } else {
                null
            }

        val verseHits = scoreAndRankThematicVerses(
            candidates = candidateVerses.values.toList(),
            coreKeywords = resolvedKeywords,
            expandedTerms = (expandedKeywords + inflectedTerms).distinct(),
            keyPassageKeys = keyPassageKeys,
            personalNoteKeys = personalNoteKeys,
            booksById = booksById,
            translationShortName = translationShortName,
            limit = if (isDeepAnalysis) 12 else 8,
            exactPhrases = compoundPhrases,
            exactPhraseMatchedKeys = exactPhraseMatchedKeys,
            diversifyByChapter = isPersonQuery || diversifyByChapter,
            excludeRefKeys = excludeRefKeys,
            boostNarrativeTerms = boostNarrativeTerms,
            semanticScorer = verseSemanticScorer
        )

        // Compare top verse hit across translations if requested or helpful
        val anchorVerse = verseHits.firstOrNull()
        val comparisons = if (anchorVerse != null &&
            (focusIntent == AssistantFollowUpIntent.TRANSLATIONS || focusIntent == AssistantFollowUpIntent.NONE)
        ) {
            loadTranslationComparisons(
                repository = repository,
                bookId = anchorVerse.bookId,
                chapter = anchorVerse.chapter,
                verse = anchorVerse.verse,
                primaryTranslationId = translationId,
                secondaryTranslationId = secondaryTranslationId
            )
        } else {
            emptyList()
        }

        // 3) Ranked Strong Lexicon hits (prioritizing dict-linked codes and exact shortDef/transliteration)
        val strongPool = linkedMapOf<String, StrongEntry>()
        val dictStrongCodes = dictHits.flatMap { it.strongCodes }.map { it.uppercase(Locale.ROOT) }.toSet()
        dictStrongCodes.forEach { code ->
            val entry = repository.getStrongByCode(code)
                ?: allStrongEntries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (entry != null) strongPool[entry.code.uppercase(Locale.ROOT)] = entry
        }
        val strongSearchTerms = (resolvedKeywords + expandedKeywords.take(2)).distinct().take(if (prefersOriginal) 5 else 3)
        for (term in strongSearchTerms) {
            val found = runCatching {
                repository.searchStrong(term, allStrongEntries)
            }.getOrDefault(emptyList())
            for (s in found) {
                strongPool.putIfAbsent(s.code.uppercase(Locale.ROOT), s)
            }
        }
        val strongLimit = when {
            isDeepAnalysis -> 7
            prefersOriginal || focusIntent == AssistantFollowUpIntent.DICTIONARY || studyMode == AssistantStudyMode.EXEGESIS -> 6
            else -> 4
        }
        val strongHits = scoreAndRankStrongHits(
            entries = strongPool.values.toList(),
            queryTerms = resolvedKeywords,
            preferredDictCodes = dictStrongCodes,
            limit = strongLimit
        )

        // 4) Balanced Commentaries (Aquifer + Patrística + Massorética) cross-linked to top verses
        val commentaryPool = mutableListOf<com.example.data.model.VerseCommentary>()
        val commentaryQueries = resolvedKeywords.take(3).flatMap { kw ->
            val fixed = OfflinePortugueseProofreader.proofread(kw).text.lowercase(Locale.ROOT)
            val norm = BibleSearchNormalizer.normalizeForBibleSearch(kw)
            listOf(kw, fixed, norm).distinct().filter {
                isAllowedKeywordTerm(BibleSearchNormalizer.normalizeForBibleSearch(it))
            }
        }.distinct()
        for (term in commentaryQueries.take(4)) {
            if (commentaryPool.size >= 24) break
            val found = runCatching { repository.searchCommentaries(term, limit = 16) }.getOrDefault(emptyList())
            commentaryPool.addAll(found)
        }
        for (vh in verseHits.take(if (isDeepAnalysis) 4 else 3)) {
            if (commentaryPool.size >= 28) break
            val verseComms = runCatching {
                repository.getCommentariesForVerse(vh.bookId, vh.chapter, vh.verse, limit = 6)
            }.getOrDefault(emptyList())
            commentaryPool.addAll(verseComms)
        }
        val commentaryLimit = if (isDeepAnalysis) 6 else 4
        val commentaryMaxChars = if (isDeepAnalysis) 400 else 270
        val commentaryHits = balanceCommentaries(commentaryPool, limit = commentaryLimit).map { c ->
            val bookName = booksById[c.bookId]?.name ?: "Livro ${c.bookId}"
            AssistantCommentaryHit(
                source = c.source,
                referenceLabel = "$bookName ${c.chapter}:${c.verse}",
                title = c.title.trim(),
                excerpt = OfflineNarrativeSynthesizer.extractBestPassage(
                    text = c.content,
                    queryTerms = queryOverlapTerms,
                    queryVector = if (allowSemanticFallback) queryVector else FloatArray(0),
                    isCausalWhy = effectiveNeuralIntent?.isCausalWhy == true,
                    isComparative = effectiveNeuralIntent?.isComparative == true,
                    maxChars = commentaryMaxChars
                ),
                bookId = c.bookId,
                chapter = c.chapter,
                verse = c.verse,
                traditionLabel = classifyCommentaryTraditionLabel(c.source, c.type)
            )
        }

        // 5) Direct AT <-> NT Citations & TSK Cross References linked to top thematic verses
        val citationHits = mutableListOf<AssistantCitationHit>()
        val crossRefHits = mutableListOf<AssistantVerseHit>()
        val seenCitationTargets = mutableSetOf<String>()
        for (vh in verseHits.take(3)) {
            if (citationHits.size >= 3) break
            val rows = runCatching {
                BiblicalCitationsCatalog.findCitationsForVerse(vh.bookId, vh.chapter, vh.verse)
            }.getOrDefault(emptyList())
            for (c in rows) {
                if (citationHits.size >= 3) break
                val targetKey = "${c.toBookId}:${c.toChapter}:${c.toVerse}"
                if (!seenCitationTargets.add(targetKey)) continue
                val targetVerse = repository.getSingleVerse(translationId, c.toBookId, c.toChapter, c.toVerse)
                val targetBook = booksById[c.toBookId]?.name ?: "Livro ${c.toBookId}"
                citationHits.add(
                    AssistantCitationHit(
                        category = c.category,
                        targetReferenceLabel = "$targetBook ${c.toChapter}:${c.toVerse}",
                        targetText = targetVerse?.text?.trim().orEmpty(),
                        note = c.note,
                        bookId = c.toBookId,
                        chapter = c.toChapter,
                        verse = c.toVerse
                    )
                )
            }
        }
        val verseHitKeys = verseHits.map { "${it.bookId}:${it.chapter}:${it.verse}" }.toSet()
        val seenTskTargets = mutableSetOf<String>()
        for (vh in verseHits.take(2)) {
            if (crossRefHits.size >= 4) break
            val xrs = runCatching {
                repository.getCrossReferencesForVerse(vh.bookId, vh.chapter, vh.verse, limit = 6)
            }.getOrDefault(emptyList())
            for (xr in xrs) {
                if (crossRefHits.size >= 4) break
                val tKey = "${xr.toBookId}:${xr.toChapter}:${xr.toVerse}"
                if (tKey in seenCitationTargets || tKey in verseHitKeys || !seenTskTargets.add(tKey)) continue
                val targetVerse = repository.getSingleVerse(translationId, xr.toBookId, xr.toChapter, xr.toVerse) ?: continue
                val targetBook = booksById[xr.toBookId]?.name ?: "Livro ${xr.toBookId}"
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

        // Personal Notes & Highlights matching topic keywords + Granite semantic affinity
        val personalNotes = findPersonalNotesAndHighlights(
            repository = repository,
            booksById = booksById,
            translationId = translationId,
            targetRefs = emptyList(),
            keywords = primaryTerms,
            knownVerses = verseHits,
            queryVector = queryVector,
            limit = 4
        )

        // Book Panorama if requested (from anchor verses + gated LiteRT semantic book recommendation)
        val panoramas = if (focusIntent == AssistantFollowUpIntent.PANORAMA_CONTEXT) {
            val fromVerses = verseHits.map { it.bookId }.distinct().take(1)
            val fromSemantic = if (allowSemanticFallback) {
                PtBrLiteRtNeuralEngine.searchSemanticPanorama(
                    queryVector = queryVector,
                    limit = 2,
                    minSimilarity = PtBrLiteRtNeuralEngine.semanticPanoramaThreshold()
                ).map { it.first }
            } else {
                emptyList()
            }
            (fromVerses + fromSemantic).distinct().take(2).mapNotNull { bId ->
                buildPanoramaHit(bId, booksById)
            }
        } else {
            emptyList()
        }

        val lexicalDevs = searchDevotionals(context, primaryTerms, limit = 2)
        val semanticDevs = if (allowSemanticFallback) {
            PtBrLiteRtNeuralEngine.searchSemanticDevotionals(
                context = context,
                queryVector = queryVector,
                limit = 2,
                minSimilarity = PtBrLiteRtNeuralEngine.semanticDevotionalThreshold()
            ).map { (d, _) ->
                AssistantDevotionalHit(
                    dateLabelPt = d.dateLabelPt,
                    periodLabelPt = d.period.shortLabelPt,
                    titlePt = d.titlePt,
                    scriptureRefPt = d.scriptureRefPt,
                    excerpt = OfflineNarrativeSynthesizer.extractBestPassage(
                        text = d.paragraphsPt.joinToString(" "),
                        queryTerms = queryOverlapTerms,
                        queryVector = queryVector,
                        isCausalWhy = effectiveNeuralIntent?.isCausalWhy == true,
                        isComparative = effectiveNeuralIntent?.isComparative == true,
                        maxChars = 230
                    ),
                    bookId = d.bookId,
                    chapter = d.chapter,
                    verseStart = d.verseStart
                )
            }
        } else {
            emptyList()
        }
        val devotionalHits = (lexicalDevs + semanticDevs)
            .distinctBy { "${it.dateLabelPt}:${it.titlePt}" }
            .take(2)

        val badges = buildList {
            if (verseHits.isNotEmpty()) add("${verseHits.size} versículo(s)")
            if (comparisons.size > 1) add("${comparisons.size} traduções")
            if (personalNotes.isNotEmpty()) add("${personalNotes.size} do Caderno")
            if (strongHits.isNotEmpty()) add("${strongHits.size} termo(s) Strong")
            if (dictHits.isNotEmpty()) add("${dictHits.size} verbete(s)")
            if (commentaryHits.isNotEmpty()) add("${commentaryHits.size} comentário(s)")
            if (harmonyHits.isNotEmpty()) add("${harmonyHits.size} harmonia")
            if (citationHits.isNotEmpty()) add("${citationHits.size} citação(ões) AT↔NT")
            if (crossRefHits.isNotEmpty()) add("${crossRefHits.size} ref. TSK")
            if (panoramas.isNotEmpty()) add("${panoramas.size} panorama(s)")
            if (devotionalHits.isNotEmpty()) add("${devotionalHits.size} devocional(is)")
        }

        val searchedLabel = resolvedKeywords.joinToString(", ").ifBlank { primaryTerms.first() }
        val nextContext = if (badges.isEmpty()) {
            AssistantConversationContext()
        } else {
            AssistantConversationContext(
                activeRefs = anchorVerse?.let {
                    listOf(AssistantActiveRef(it.bookId, it.chapter, it.verse, it.verse, it.referenceLabel))
                } ?: emptyList(),
                activeStrongCodes = strongHits.filter { !isGenericProperNameDef(it.shortDef) }.take(2).map { it.code },
                activeTopicKeywords = resolvedKeywords.take(4),
                activeTitleHint = searchedLabel,
                lastIntent = focusIntent,
                studyMode = studyMode,
                isDeepAnalysis = isDeepAnalysis
            )
        }

        val spellingCorrectionNote = if (correctedTermsMap.isNotEmpty()) {
            val pairs = correctedTermsMap.entries.joinToString(", ") { "\"${it.key}\" → \"${it.value}\"" }
            "Ajustei a grafia para a forma bíblica ($pairs).\n\n"
        } else {
            ""
        }
        val summaryBody = synthesizeTopicSummary(
            searchedLabel = searchedLabel,
            focusIntent = focusIntent,
            isContextFollowUp = isContextFollowUp,
            prefersOriginal = prefersOriginal,
            verses = verseHits,
            comparisons = comparisons,
            personalNotes = personalNotes,
            strongEntries = strongHits,
            dictionaryEntries = dictHits,
            commentaries = commentaryHits,
            panoramas = panoramas,
            badges = badges,
            harmonyEvents = harmonyHits,
            citations = citationHits,
            crossReferences = crossRefHits,
            neuralIntent = effectiveNeuralIntent,
            devotionals = devotionalHits,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )
        val summary = if (badges.isNotEmpty()) "$spellingCorrectionNote$summaryBody" else summaryBody

        val payload = AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            comparisonReferenceLabel = anchorVerse?.referenceLabel.orEmpty(),
            comparisonBookId = anchorVerse?.bookId ?: 0,
            comparisonChapter = anchorVerse?.chapter ?: 0,
            comparisonVerse = anchorVerse?.verse ?: 0,
            translationComparisons = comparisons,
            personalNotes = personalNotes,
            strongEntries = strongHits,
            dictionaryEntries = dictHits,
            commentaries = commentaryHits,
            bookPanoramas = panoramas,
            harmonyEvents = harmonyHits,
            citations = citationHits,
            crossReferences = crossRefHits,
            devotionals = devotionalHits,
            updatedContext = nextContext,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )
        return payload.copy(
            followUpSuggestions = buildFollowUpSuggestions(payload, focusIntent)
        )
    }

    private suspend fun buildBookOverviewAnswer(
        context: Context,
        repository: EmetRepository,
        book: BibleBook,
        topicKeywordsInBook: List<String>,
        translationId: String,
        translationShortName: String,
        secondaryTranslationId: String,
        booksById: Map<Int, BibleBook>,
        allStrongEntries: List<StrongEntry>,
        focusIntent: AssistantFollowUpIntent,
        rawQuestion: String = "",
        queryVector: FloatArray = FloatArray(0),
        neuralIntent: NeuralIntentPrediction? = null,
        isContextFollowUp: Boolean = false,
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): AssistantAnswerPayload {
        val panorama = buildPanoramaHit(book.id, booksById)
        val rawPanorama = BookPanoramaAndHarmonyCatalog.getBookPanorama(book.id)

        // Gather verses scoped strictly inside this book
        val verseCandidates = linkedMapOf<String, BibleVerse>()
        val keyPassages = mutableSetOf<String>()
        val keyVerseObj = repository.getSingleVerse(
            translationId,
            book.id,
            rawPanorama.keyVerseChapter,
            rawPanorama.keyVerseNumber
        )
        if (keyVerseObj != null) {
            val k = "${keyVerseObj.bookId}:${keyVerseObj.chapter}:${keyVerseObj.verse}"
            verseCandidates[k] = keyVerseObj
            keyPassages.add(k)
        }

        if (topicKeywordsInBook.isNotEmpty()) {
            val expanded = expandWithSynonyms(topicKeywordsInBook)
            val inflections = topicKeywordsInBook.flatMap { generatePortugueseInflections(it) }
            val scopedTerms = (topicKeywordsInBook + inflections.take(3) + expanded.take(3)).distinct().take(6)
            for (term in scopedTerms) {
                val found = runCatching {
                    repository.searchVerses(
                        translationId = translationId,
                        query = term,
                        bookFilterId = book.id,
                        ignorePunctuation = true
                    )
                }.getOrDefault(emptyList())
                for (v in found.take(50)) {
                    verseCandidates.putIfAbsent("${v.bookId}:${v.chapter}:${v.verse}", v)
                }
            }
        }

        val allNotes = runCatching { repository.getAllNotesOnce() }.getOrDefault(emptyList())
        val allHighlights = runCatching { repository.getAllHighlightsOnce() }.getOrDefault(emptyList())
        val personalNoteKeys = (allNotes.map { "${it.bookId}:${it.chapter}:${it.verse}" } +
            allHighlights.map { "${it.bookId}:${it.chapter}:${it.verse}" }).toSet()

        val bookSemanticScorer: ((BibleVerse) -> Int)? =
            if (PtBrLiteRtNeuralEngine.isGraniteActive && queryVector.isNotEmpty()) {
                { verse ->
                    val vVec = PtBrLiteRtNeuralEngine.encodePassageBlocking(verse.text)
                    val cos = PtBrLiteRtNeuralEngine.cosineSimilarity(queryVector, vVec)
                    PtBrLiteRtNeuralEngine.scoreVerseGraniteBonus(cos)
                }
            } else {
                null
            }

        val verseHits = if (topicKeywordsInBook.isNotEmpty() && verseCandidates.size > 1) {
            scoreAndRankThematicVerses(
                candidates = verseCandidates.values.toList(),
                coreKeywords = topicKeywordsInBook,
                expandedTerms = expandWithSynonyms(topicKeywordsInBook),
                keyPassageKeys = keyPassages,
                personalNoteKeys = personalNoteKeys,
                booksById = booksById,
                translationShortName = translationShortName,
                limit = 6,
                semanticScorer = bookSemanticScorer
            )
        } else {
            keyVerseObj?.let {
                listOf(
                    AssistantVerseHit(
                        bookId = it.bookId,
                        chapter = it.chapter,
                        verse = it.verse,
                        referenceLabel = "${book.name} ${it.chapter}:${it.verse}",
                        text = it.text.trim(),
                        translationShortName = translationShortName,
                        badge = "Versículo-chave"
                    )
                )
            } ?: emptyList()
        }

        val anchorVerse = verseHits.firstOrNull()
        val anchorCh = anchorVerse?.chapter ?: rawPanorama.keyVerseChapter
        val anchorV = anchorVerse?.verse ?: rawPanorama.keyVerseNumber
        val anchorLabel = "${book.name} $anchorCh:$anchorV"

        val comparisons = loadTranslationComparisons(
            repository = repository,
            bookId = book.id,
            chapter = anchorCh,
            verse = anchorV,
            primaryTranslationId = translationId,
            secondaryTranslationId = secondaryTranslationId
        )

        val bookOverlapTerms = (topicKeywordsInBook + extractKeywords(rawQuestion) + listOf(book.name)).distinct()
        val rawCommentaries = runCatching {
            repository.getCommentariesForVerse(book.id, anchorCh, anchorV, limit = 20)
        }.getOrDefault(emptyList())
        val commentaryHits = balanceCommentaries(rawCommentaries, limit = 4).map { c ->
            AssistantCommentaryHit(
                source = c.source,
                referenceLabel = "${book.name} ${c.chapter}:${c.verse}",
                title = c.title.trim(),
                excerpt = OfflineNarrativeSynthesizer.extractBestPassage(
                    text = c.content,
                    queryTerms = bookOverlapTerms,
                    queryVector = queryVector,
                    isCausalWhy = neuralIntent?.isCausalWhy == true,
                    isComparative = neuralIntent?.isComparative == true,
                    maxChars = 280
                ),
                bookId = c.bookId,
                chapter = c.chapter,
                verse = c.verse,
                traditionLabel = classifyCommentaryTraditionLabel(c.source, c.type)
            )
        }

        val strongHits = mutableListOf<AssistantStrongHit>()
        val seenStrong = mutableSetOf<String>()
        runCatching { repository.getInterlinearForVerse(book.id, anchorCh, anchorV) }
            .getOrDefault(emptyList())
            .filter {
                val code = it.strongCode.trim().uppercase(Locale.ROOT)
                code.isNotBlank() && code !in genericStrongCodes && it.glossPt.trim().length >= 3
            }
            .distinctBy { it.strongCode.trim().uppercase(Locale.ROOT) }
            .take(4)
            .forEach { w ->
                val normCode = w.strongCode.trim().uppercase(Locale.ROOT)
                if (!seenStrong.add(normCode)) return@forEach
                val entry = repository.getStrongByCode(w.strongCode)
                    ?: allStrongEntries.firstOrNull { it.code.equals(w.strongCode, ignoreCase = true) }
                if (entry != null) strongHits.add(entry.toAssistantHit(usageHint = w.glossPt))
            }

        val bookNotes = findPersonalNotesAndHighlights(
            repository = repository,
            booksById = booksById,
            translationId = translationId,
            targetRefs = listOf(DetectedBiblicalRef(book, anchorCh, null, null, book.name)),
            keywords = topicKeywordsInBook,
            knownVerses = verseHits,
            queryVector = queryVector,
            limit = 4
        )

        val harmonyHits = if (BookPanoramaAndHarmonyCatalog.isGospelBook(book.id)) {
            BookPanoramaAndHarmonyCatalog.getHarmonyEventsForChapter(book.id, anchorCh).take(2).map { ev ->
                val p = ev.passages.firstOrNull { it.bookId == book.id && it.chapter == anchorCh } ?: ev.passages.first()
                AssistantHarmonyHit(
                    periodLabel = ev.periodLabel,
                    title = ev.title,
                    summaryPt = ev.summaryPt,
                    parallelLabels = ev.passages.map { it.label },
                    bookId = p.bookId,
                    chapter = p.chapter,
                    verseStart = p.verseStart
                )
            }
        } else {
            emptyList()
        }

        val dictHits = if (topicKeywordsInBook.isNotEmpty()) {
            searchUnifiedDictionary(topicKeywordsInBook, limit = 3)
        } else {
            emptyList()
        }

        val devHits = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
            .filter { it.bookId == book.id }
            .take(2)
            .map { d ->
                AssistantDevotionalHit(
                    dateLabelPt = d.dateLabelPt,
                    periodLabelPt = d.period.shortLabelPt,
                    titlePt = d.titlePt,
                    scriptureRefPt = d.scriptureRefPt,
                    excerpt = OfflineNarrativeSynthesizer.extractBestPassage(
                        text = d.paragraphsPt.joinToString(" "),
                        queryTerms = bookOverlapTerms,
                        queryVector = queryVector,
                        isCausalWhy = neuralIntent?.isCausalWhy == true,
                        isComparative = neuralIntent?.isComparative == true,
                        maxChars = 220
                    ),
                    bookId = d.bookId,
                    chapter = d.chapter,
                    verseStart = d.verseStart
                )
            }

        val panoramas = listOfNotNull(panorama)
        val badges = buildList {
            if (panoramas.isNotEmpty()) add("Panorama de ${book.name}")
            if (verseHits.isNotEmpty()) add("${verseHits.size} versículo(s)")
            if (comparisons.size > 1) add("${comparisons.size} traduções")
            if (bookNotes.isNotEmpty()) add("${bookNotes.size} do Caderno")
            if (strongHits.isNotEmpty()) add("${strongHits.size} termo(s) original")
            if (commentaryHits.isNotEmpty()) add("${commentaryHits.size} comentário(s)")
            if (dictHits.isNotEmpty()) add("${dictHits.size} verbete(s)")
        }

        val summary = OfflineNarrativeSynthesizer.synthesizeBookOverviewNarrative(
            bookName = book.name,
            panorama = panorama,
            keyVerseChapter = rawPanorama.keyVerseChapter,
            keyVerseNumber = rawPanorama.keyVerseNumber,
            topicKeywordsInBook = topicKeywordsInBook,
            focusIntent = focusIntent,
            neuralIntent = neuralIntent,
            isContextFollowUp = isContextFollowUp,
            verses = verseHits,
            comparisons = comparisons,
            commentaries = commentaryHits,
            strongEntries = strongHits,
            personalNotes = bookNotes,
            badges = badges
        )

        val nextContext = AssistantConversationContext(
            activeRefs = listOf(AssistantActiveRef(book.id, anchorCh, anchorV, anchorV, anchorLabel)),
            activeStrongCodes = strongHits.take(2).map { it.code },
            activeTopicKeywords = topicKeywordsInBook.take(4),
            activeTitleHint = book.name,
            lastIntent = focusIntent,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )

        val payload = AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            comparisonReferenceLabel = anchorLabel,
            comparisonBookId = book.id,
            comparisonChapter = anchorCh,
            comparisonVerse = anchorV,
            translationComparisons = comparisons,
            personalNotes = bookNotes,
            strongEntries = strongHits,
            dictionaryEntries = dictHits,
            commentaries = commentaryHits,
            bookPanoramas = panoramas,
            harmonyEvents = harmonyHits,
            devotionals = devHits,
            updatedContext = nextContext,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )
        return payload.copy(
            followUpSuggestions = buildFollowUpSuggestions(payload, focusIntent)
        )
    }

    private suspend fun buildStrongDirectAnswer(
        context: Context,
        repository: EmetRepository,
        strongCodes: List<String>,
        allStrongEntries: List<StrongEntry>,
        translationId: String,
        translationShortName: String,
        booksById: Map<Int, BibleBook>,
        focusIntent: AssistantFollowUpIntent,
        isContextFollowUp: Boolean = false,
        studyMode: AssistantStudyMode = AssistantStudyMode.EXEGESIS,
        isDeepAnalysis: Boolean = false
    ): AssistantAnswerPayload {
        val strongHits = mutableListOf<AssistantStrongHit>()
        val verseHits = mutableListOf<AssistantVerseHit>()
        val dictHits = mutableListOf<AssistantDictHit>()

        for (code in strongCodes.take(3)) {
            val entry = repository.getStrongByCode(code)
                ?: allStrongEntries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (entry != null) {
                strongHits.add(entry.toAssistantHit())
                TheologicalAndTskCatalog.dictionaryEntries
                    .filter { it.strongCodes.any { c -> c.equals(entry.code, ignoreCase = true) } }
                    .take(3)
                    .forEach { d ->
                        dictHits.add(
                            AssistantDictHit(
                                termPt = d.termPt,
                                category = d.category,
                                originalTerms = d.originalTerms,
                                strongCodes = d.strongCodes,
                                summary = d.summary.trim(),
                                biblicalTheology = OfflineNarrativeSynthesizer.extractBestPassage(
                                    text = d.biblicalTheology,
                                    queryTerms = listOf(entry.code, entry.transliteration, entry.shortDef),
                                    maxChars = 240
                                )
                            )
                        )
                    }
            }
        }

        // Resolve real verse occurrences from Interlinear first, falling back to gloss search
        val primaryCode = strongHits.firstOrNull()?.code ?: strongCodes.first()
        val occurrences = runCatching { repository.getStrongOccurrences(primaryCode) }.getOrDefault(emptyList())
        val seenRefs = mutableSetOf<String>()
        for (occ in occurrences) {
            if (verseHits.size >= 4) break
            val key = "${occ.bookId}:${occ.chapter}:${occ.verse}"
            if (!seenRefs.add(key)) continue
            val verse = repository.getSingleVerse(translationId, occ.bookId, occ.chapter, occ.verse) ?: continue
            val bookName = booksById[occ.bookId]?.name ?: "Livro ${occ.bookId}"
            verseHits.add(
                AssistantVerseHit(
                    bookId = occ.bookId,
                    chapter = occ.chapter,
                    verse = occ.verse,
                    referenceLabel = "$bookName ${occ.chapter}:${occ.verse}",
                    text = verse.text.trim(),
                    translationShortName = translationShortName,
                    badge = occ.glossPt.takeIf { it.isNotBlank() }?.let { "Glosa: $it" } ?: primaryCode
                )
            )
        }

        if (verseHits.isEmpty()) {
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
        }

        val glossKeywords = strongHits.flatMap {
            it.shortDef.split(',', ';', '/').map { g -> g.trim() }.filter { g ->
                g.length >= 4 || BibleSearchNormalizer.normalizeForBibleSearch(g) == "fe"
            }
        }.take(3)
        val personalNotes = findPersonalNotesAndHighlights(
            repository = repository,
            booksById = booksById,
            translationId = translationId,
            targetRefs = emptyList(),
            keywords = glossKeywords,
            knownVerses = verseHits,
            limit = 3
        )
        val devotionals = if (glossKeywords.isNotEmpty()) {
            searchDevotionals(context, glossKeywords, limit = 1)
        } else {
            emptyList()
        }

        val badges = buildList {
            if (strongHits.isNotEmpty()) add("${strongHits.size} léxico(s) Strong")
            if (dictHits.isNotEmpty()) add("${dictHits.distinctBy { it.termPt }.size} verbete(s)")
            if (verseHits.isNotEmpty()) add("${verseHits.size} ocorrência(s)")
            if (personalNotes.isNotEmpty()) add("${personalNotes.size} do Caderno")
        }

        val uniqueDictHits = dictHits.distinctBy { it.termPt }
        val summary = OfflineNarrativeSynthesizer.synthesizeStrongNarrative(
            strongCodes = strongCodes,
            strongHits = strongHits,
            dictHits = uniqueDictHits,
            verseHits = verseHits,
            personalNotes = personalNotes,
            isContextFollowUp = isContextFollowUp
        )

        val nextContext = AssistantConversationContext(
            activeRefs = verseHits.firstOrNull()?.let {
                listOf(AssistantActiveRef(it.bookId, it.chapter, it.verse, it.verse, it.referenceLabel))
            } ?: emptyList(),
            activeStrongCodes = strongHits.map { it.code }.ifEmpty { strongCodes },
            activeTopicKeywords = glossKeywords,
            activeTitleHint = primaryCode,
            lastIntent = focusIntent,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )

        val payload = AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            personalNotes = personalNotes,
            strongEntries = strongHits,
            dictionaryEntries = dictHits.distinctBy { it.termPt },
            devotionals = devotionals,
            updatedContext = nextContext,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )
        return payload.copy(
            followUpSuggestions = buildFollowUpSuggestions(payload, focusIntent)
        )
    }

    private suspend fun buildReferenceAnswer(
        context: Context,
        repository: EmetRepository,
        refs: List<DetectedBiblicalRef>,
        translationId: String,
        translationShortName: String,
        secondaryTranslationId: String,
        booksById: Map<Int, BibleBook>,
        allStrongEntries: List<StrongEntry>,
        focusIntent: AssistantFollowUpIntent,
        isContextFollowUp: Boolean = false,
        rawQuestion: String = "",
        queryVector: FloatArray = FloatArray(0),
        neuralIntent: NeuralIntentPrediction? = null,
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): AssistantAnswerPayload {
        val primaryRef = refs.first()
        val verseHits = mutableListOf<AssistantVerseHit>()
        var expandedChapterVerses = emptyList<AssistantVerseHit>()
        var chapterExpandLabel = ""
        var smartWholeChapterAnchor: Int? = null
        val crossRefHits = mutableListOf<AssistantVerseHit>()
        val strongHits = mutableListOf<AssistantStrongHit>()
        val seenStrong = mutableSetOf<String>()

        val isSingleWholeChapter = refs.size == 1 && primaryRef.startVerse == null
        if (isSingleWholeChapter) {
            val allChapterVerses = runCatching {
                repository.getChapterVersesOnce(translationId, primaryRef.book.id, primaryRef.chapter)
            }.getOrDefault(emptyList())

            if (allChapterVerses.isNotEmpty()) {
                val rawPanorama = BookPanoramaAndHarmonyCatalog.getBookPanorama(primaryRef.book.id)
                val panoramaKeyVerse = rawPanorama.keyVerseNumber.takeIf {
                    rawPanorama.keyVerseChapter == primaryRef.chapter
                }
                val dictKeyVerses = TheologicalAndTskCatalog.dictionaryEntries
                    .flatMap { it.keyPassages }
                    .filter { it.bookId == primaryRef.book.id && it.chapter == primaryRef.chapter }
                    .map { it.verse }
                    .toSet()
                val allNotes = runCatching { repository.getAllNotesOnce() }.getOrDefault(emptyList())
                val allHighlights = runCatching { repository.getAllHighlightsOnce() }.getOrDefault(emptyList())
                val cadernoVerses = (
                    allNotes.filter { it.bookId == primaryRef.book.id && it.chapter == primaryRef.chapter }.map { it.verse } +
                        allHighlights.filter { it.bookId == primaryRef.book.id && it.chapter == primaryRef.chapter }.map { it.verse }
                    ).toSet()
                val citationVerses = allChapterVerses
                    .filter {
                        BiblicalCitationsCatalog.findCitationsForVerse(
                            primaryRef.book.id,
                            primaryRef.chapter,
                            it.verse
                        ).isNotEmpty()
                    }
                    .map { it.verse }
                    .toSet()

                val selection = selectWholeChapterKeyVerses(
                    chapterVerses = allChapterVerses,
                    bookName = primaryRef.book.name,
                    translationShortName = translationShortName,
                    panoramaKeyVerse = panoramaKeyVerse,
                    dictKeyVerses = dictKeyVerses,
                    cadernoVerses = cadernoVerses,
                    citationVerses = citationVerses,
                    maxHighlights = 6
                )
                verseHits.addAll(selection.highlightedVerses)
                smartWholeChapterAnchor = selection.topAnchorVerse
                val highlightBadges = selection.highlightedVerses.associate { it.verse to it.badge }
                expandedChapterVerses = allChapterVerses.map { v ->
                    AssistantVerseHit(
                        bookId = v.bookId,
                        chapter = v.chapter,
                        verse = v.verse,
                        referenceLabel = "${primaryRef.book.name} ${v.chapter}:${v.verse}",
                        text = v.text.trim(),
                        translationShortName = translationShortName,
                        badge = highlightBadges[v.verse].orEmpty()
                    )
                }
                if (expandedChapterVerses.size > verseHits.size) {
                    chapterExpandLabel = primaryRef.label
                }
            }
        }

        if (verseHits.isEmpty()) {
            for (ref in refs) {
                val isWholeChapter = ref.startVerse == null
                val startV = ref.startVerse ?: 1
                val endV = if (isWholeChapter) 6 else (ref.endVerse ?: startV).coerceAtMost(startV + 4)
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
        }

        val anchorVerse = primaryRef.startVerse ?: smartWholeChapterAnchor ?: verseHits.firstOrNull()?.verse ?: 1
        val anchorLabel = "${primaryRef.book.name} ${primaryRef.chapter}:$anchorVerse"

        // Multi-translation inline comparison for anchor verse
        val comparisons = loadTranslationComparisons(
            repository = repository,
            bookId = primaryRef.book.id,
            chapter = primaryRef.chapter,
            verse = anchorVerse,
            primaryTranslationId = translationId,
            secondaryTranslationId = secondaryTranslationId
        )

        // Personal Notes & Highlights on the requested passage
        val personalNotes = findPersonalNotesAndHighlights(
            repository = repository,
            booksById = booksById,
            translationId = translationId,
            targetRefs = refs,
            keywords = emptyList(),
            knownVerses = verseHits,
            limit = 4
        )

        // Balanced Commentaries (Aquifer + Catena Patrística + Nota Massorética) with Extractive Sentence QA
        val refQueryTerms = if (rawQuestion.isNotBlank()) extractKeywords(rawQuestion) else emptyList()
        val rawCommentaries = runCatching {
            repository.getCommentariesForVerse(primaryRef.book.id, primaryRef.chapter, anchorVerse, limit = 24)
        }.getOrDefault(emptyList())
        val commentaryLimit = if (isDeepAnalysis) 7 else 5
        val commentaryMaxChars = if (isDeepAnalysis) 420 else 300
        val commentaryHits = balanceCommentaries(rawCommentaries, limit = commentaryLimit).map { c ->
            AssistantCommentaryHit(
                source = c.source,
                referenceLabel = "${primaryRef.book.name} ${c.chapter}:${c.verse}",
                title = c.title.trim(),
                excerpt = OfflineNarrativeSynthesizer.extractBestPassage(
                    text = c.content,
                    queryTerms = refQueryTerms,
                    queryVector = queryVector,
                    isCausalWhy = neuralIntent?.isCausalWhy == true,
                    isComparative = neuralIntent?.isComparative == true,
                    maxChars = commentaryMaxChars
                ),
                bookId = c.bookId,
                chapter = c.chapter,
                verse = c.verse,
                traditionLabel = classifyCommentaryTraditionLabel(c.source, c.type)
            )
        }

        // Direct AT <-> NT Citations & Synoptic Echoes (resolved to real text)
        val citationHits = mutableListOf<AssistantCitationHit>()
        val citationRows = runCatching {
            BiblicalCitationsCatalog.findCitationsForVerse(primaryRef.book.id, primaryRef.chapter, anchorVerse)
        }.getOrDefault(emptyList()).take(if (isDeepAnalysis) 5 else 4)
        for (c in citationRows) {
            val targetVerse = repository.getSingleVerse(translationId, c.toBookId, c.toChapter, c.toVerse)
            val targetBook = booksById[c.toBookId]?.name ?: "Livro ${c.toBookId}"
            citationHits.add(
                AssistantCitationHit(
                    category = c.category,
                    targetReferenceLabel = "$targetBook ${c.toChapter}:${c.toVerse}",
                    targetText = targetVerse?.text?.trim().orEmpty(),
                    note = c.note,
                    bookId = c.toBookId,
                    chapter = c.toChapter,
                    verse = c.toVerse
                )
            )
        }

        // TSK Cross References resolved to real text (excluding duplicates of citations)
        val citationTargetKeys = citationHits.map { "${it.bookId}:${it.chapter}:${it.verse}" }.toSet()
        runCatching {
            repository.getCrossReferencesForVerse(primaryRef.book.id, primaryRef.chapter, anchorVerse, limit = 10)
        }.getOrDefault(emptyList())
            .filter { "${it.toBookId}:${it.toChapter}:${it.toVerse}" !in citationTargetKeys }
            .take(if (isDeepAnalysis) 7 else 5)
            .forEach { xr ->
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
            .filter {
                val code = it.strongCode.trim().uppercase(Locale.ROOT)
                code.isNotBlank() && code !in genericStrongCodes && it.glossPt.trim().length >= 3
            }
            .distinctBy { it.strongCode.trim().uppercase(Locale.ROOT) }
            .take(if (isDeepAnalysis) 8 else 6)
            .forEach { w ->
                val normCode = w.strongCode.trim().uppercase(Locale.ROOT)
                if (!seenStrong.add(normCode)) return@forEach
                val entry = repository.getStrongByCode(w.strongCode)
                    ?: allStrongEntries.firstOrNull { it.code.equals(w.strongCode, ignoreCase = true) }
                if (entry != null) {
                    strongHits.add(entry.toAssistantHit(usageHint = w.glossPt))
                }
            }

        // Theological dictionary entries linked to anchor Strong codes
        val dictHits = if (strongHits.isNotEmpty()) {
            val codeSet = strongHits.map { it.code.uppercase(Locale.ROOT) }.toSet()
            TheologicalAndTskCatalog.dictionaryEntries
                .filter { entry -> entry.strongCodes.any { it.uppercase(Locale.ROOT) in codeSet } }
                .take(2)
                .map { d ->
                    AssistantDictHit(
                        termPt = d.termPt,
                        category = d.category,
                        originalTerms = d.originalTerms,
                        strongCodes = d.strongCodes,
                        summary = d.summary.trim(),
                        biblicalTheology = d.biblicalTheology.trim()
                    )
                }
        } else {
            emptyList()
        }

        // Book Panorama & Gospel Harmony
        val panoramas = refs.map { it.book.id }.distinct().take(2).mapNotNull { bId ->
            buildPanoramaHit(bId, booksById)
        }
        val harmonyHits = if (BookPanoramaAndHarmonyCatalog.isGospelBook(primaryRef.book.id)) {
            BookPanoramaAndHarmonyCatalog.getHarmonyEventsForChapter(primaryRef.book.id, primaryRef.chapter)
                .take(2)
                .map { ev ->
                    val matchingPass = ev.passages.firstOrNull {
                        it.bookId == primaryRef.book.id && it.chapter == primaryRef.chapter
                    } ?: ev.passages.first()
                    AssistantHarmonyHit(
                        periodLabel = ev.periodLabel,
                        title = ev.title,
                        summaryPt = ev.summaryPt,
                        parallelLabels = ev.passages.map { it.label },
                        bookId = matchingPass.bookId,
                        chapter = matchingPass.chapter,
                        verseStart = matchingPass.verseStart
                    )
                }
        } else {
            emptyList()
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
            if (expandedChapterVerses.size > verseHits.size && verseHits.isNotEmpty()) {
                add("${verseHits.size} destaques de ${expandedChapterVerses.size} versículos")
            } else if (verseHits.isNotEmpty()) {
                add("${verseHits.size} versículo(s)")
            }
            if (comparisons.size > 1) add("${comparisons.size} traduções")
            if (personalNotes.isNotEmpty()) add("${personalNotes.size} do Caderno")
            if (strongHits.isNotEmpty()) add("${strongHits.size} termo(s) original")
            if (commentaryHits.isNotEmpty()) add("${commentaryHits.size} comentário(s)")
            if (panoramas.isNotEmpty()) add("Panorama")
            if (citationHits.isNotEmpty()) add("${citationHits.size} citação(ões) AT↔NT")
            if (crossRefHits.isNotEmpty()) add("${crossRefHits.size} ref. TSK")
            if (devHits.isNotEmpty()) add("${devHits.size} devocional(is)")
        }

        val summary = if (verseHits.isEmpty()) {
            "Reconheci a referência ${primaryRef.label}, mas não encontrei o texto na tradução ativa ($translationShortName)."
        } else {
            synthesizeReferenceSummary(
                primaryRefLabel = primaryRef.label,
                anchorLabel = anchorLabel,
                translationShortName = translationShortName,
                focusIntent = focusIntent,
                isContextFollowUp = isContextFollowUp,
                verses = verseHits,
                comparisons = comparisons,
                personalNotes = personalNotes,
                strongEntries = strongHits,
                commentaries = commentaryHits,
                panoramas = panoramas,
                harmonyEvents = harmonyHits,
                citations = citationHits,
                crossReferences = crossRefHits,
                devotionals = devHits,
                isWholeChapterHighlights = expandedChapterVerses.size > verseHits.size,
                totalChapterVerses = expandedChapterVerses.size,
                studyMode = studyMode,
                isDeepAnalysis = isDeepAnalysis
            )
        }

        val nextContext = AssistantConversationContext(
            activeRefs = refs.map {
                AssistantActiveRef(it.book.id, it.chapter, it.startVerse, it.endVerse, it.label)
            },
            activeStrongCodes = strongHits.take(3).map { it.code },
            activeTopicKeywords = emptyList(),
            activeTitleHint = primaryRef.label,
            lastIntent = focusIntent,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )

        val payload = AssistantAnswerPayload(
            summary = summary,
            sourceBadges = badges,
            verses = verseHits,
            expandedChapterVerses = expandedChapterVerses,
            chapterExpandLabel = chapterExpandLabel,
            comparisonReferenceLabel = anchorLabel,
            comparisonBookId = primaryRef.book.id,
            comparisonChapter = primaryRef.chapter,
            comparisonVerse = anchorVerse,
            translationComparisons = comparisons,
            personalNotes = personalNotes,
            strongEntries = strongHits,
            dictionaryEntries = dictHits,
            commentaries = commentaryHits,
            bookPanoramas = panoramas,
            harmonyEvents = harmonyHits,
            citations = citationHits,
            crossReferences = crossRefHits,
            devotionals = devHits,
            updatedContext = nextContext,
            studyMode = studyMode,
            isDeepAnalysis = isDeepAnalysis
        )
        return payload.copy(
            followUpSuggestions = buildFollowUpSuggestions(payload, focusIntent)
        )
    }

    private suspend fun loadTranslationComparisons(
        repository: EmetRepository,
        bookId: Int,
        chapter: Int,
        verse: Int,
        primaryTranslationId: String,
        secondaryTranslationId: String
    ): List<AssistantTranslationComparison> {
        val allVersions = runCatching {
            repository.getVerseAcrossAllVersions(bookId, chapter, verse)
        }.getOrDefault(emptyList())
        if (allVersions.isEmpty()) return emptyList()

        val sorted = allVersions.sortedWith(
            compareBy<com.example.data.model.VerseVersionComparison>(
                {
                    when {
                        it.translation.id == primaryTranslationId -> 0
                        secondaryTranslationId.isNotBlank() && it.translation.id == secondaryTranslationId -> 1
                        !it.translation.isOriginal -> 2
                        else -> 3
                    }
                },
                { it.translation.shortName }
            )
        ).take(6)

        val basePt = sorted.firstOrNull { !it.translation.isOriginal }
        val baseWordSet = if (basePt != null) {
            LexicalDiffEngine.extractNormalizedWordSet(basePt.text)
        } else {
            emptySet()
        }

        return sorted.map { item ->
            val cleanText = item.text.trim()
            val isBase = basePt != null && item.translation.id == basePt.translation.id
            val diffs = if (isBase || baseWordSet.isEmpty()) {
                emptyList()
            } else {
                LexicalDiffEngine.diffAgainstBase(
                    candidateText = cleanText,
                    baseWordSet = baseWordSet,
                    isOriginalScript = item.translation.isOriginal
                )
            }
            AssistantTranslationComparison(
                translationId = item.translation.id,
                shortName = item.translation.shortName,
                fullName = item.translation.fullName,
                text = cleanText,
                isOriginal = item.translation.isOriginal,
                diffTokens = diffs
            )
        }
    }

    private suspend fun findPersonalNotesAndHighlights(
        repository: EmetRepository,
        booksById: Map<Int, BibleBook>,
        translationId: String,
        targetRefs: List<DetectedBiblicalRef>,
        keywords: List<String>,
        knownVerses: List<AssistantVerseHit>,
        queryVector: FloatArray = FloatArray(0),
        limit: Int
    ): List<AssistantPersonalNoteHit> {
        val allNotes = runCatching { repository.getAllNotesOnce() }.getOrDefault(emptyList())
        val allHighlights = runCatching { repository.getAllHighlightsOnce() }.getOrDefault(emptyList())
        if (allNotes.isEmpty() && allHighlights.isEmpty()) return emptyList()

        val highlightsByCoord = allHighlights.associateBy { Triple(it.bookId, it.chapter, it.verse) }
        val knownTextByCoord = knownVerses.associate { Triple(it.bookId, it.chapter, it.verse) to it.text }

        val hits = mutableListOf<AssistantPersonalNoteHit>()
        val seenKeys = mutableSetOf<String>()

        if (targetRefs.isNotEmpty()) {
            val matchedNotes = allNotes.filter { note ->
                targetRefs.any { ref ->
                    note.bookId == ref.book.id && note.chapter == ref.chapter &&
                        (ref.startVerse == null || note.verse in ref.startVerse..(ref.endVerse ?: ref.startVerse))
                }
            }.ifEmpty {
                // Fall back to same chapter notes if exact verse has none
                allNotes.filter { note ->
                    targetRefs.any { ref -> note.bookId == ref.book.id && note.chapter == ref.chapter }
                }
            }

            for (n in matchedNotes.take(limit)) {
                val coord = Triple(n.bookId, n.chapter, n.verse)
                val theme = HighlightTheme.fromId(highlightsByCoord[coord]?.themeId)
                val bookName = booksById[n.bookId]?.name ?: "Livro ${n.bookId}"
                val key = "${n.bookId}:${n.chapter}:${n.verse}:${n.id}"
                if (seenKeys.add(key)) {
                    hits.add(
                        AssistantPersonalNoteHit(
                            bookId = n.bookId,
                            chapter = n.chapter,
                            verse = n.verse,
                            referenceLabel = "$bookName ${n.chapter}:${n.verse}",
                            title = n.title.trim(),
                            excerpt = trimExcerpt(n.contentRich, 220),
                            tags = n.tags.trim(),
                            highlightThemeLabel = theme?.label.orEmpty(),
                            highlightThemeId = theme?.id.orEmpty(),
                            isHighlightOnly = false
                        )
                    )
                }
            }

            // Include highlighted verses on targetRefs that don't yet have a note hit
            val coveredCoords = hits.map { Triple(it.bookId, it.chapter, it.verse) }.toSet()
            for (ref in targetRefs) {
                if (hits.size >= limit) break
                val matchingHls = allHighlights.filter { hl ->
                    hl.bookId == ref.book.id && hl.chapter == ref.chapter &&
                        (ref.startVerse == null || hl.verse in ref.startVerse..(ref.endVerse ?: ref.startVerse)) &&
                        Triple(hl.bookId, hl.chapter, hl.verse) !in coveredCoords
                }
                for (hl in matchingHls) {
                    if (hits.size >= limit) break
                    val coord = Triple(hl.bookId, hl.chapter, hl.verse)
                    val theme = HighlightTheme.fromId(hl.themeId) ?: HighlightTheme.PROMESSA
                    val bookName = booksById[hl.bookId]?.name ?: "Livro ${hl.bookId}"
                    val vText = knownTextByCoord[coord]
                        ?: repository.getSingleVerse(translationId, hl.bookId, hl.chapter, hl.verse)?.text?.trim().orEmpty()
                    hits.add(
                        AssistantPersonalNoteHit(
                            bookId = hl.bookId,
                            chapter = hl.chapter,
                            verse = hl.verse,
                            referenceLabel = "$bookName ${hl.chapter}:${hl.verse}",
                            title = "Destaque: ${theme.label}",
                            excerpt = trimExcerpt(vText.ifBlank { theme.description }, 200),
                            highlightThemeLabel = theme.label,
                            highlightThemeId = theme.id,
                            isHighlightOnly = true
                        )
                    )
                }
            }
            return hits
        }

        // Topic / keyword + Granite 311M hybrid search across personal notes and highlighted verses
        val normTerms = keywords.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) }
        val noteSemanticScorer: ((VerseNote) -> Float)? =
            if (PtBrLiteRtNeuralEngine.isGraniteActive && queryVector.isNotEmpty()) {
                { note ->
                    val noteText = "${note.title}. ${note.tags}. ${note.contentRich.take(420)}".trim()
                    if (noteText.isBlank()) 0f
                    else {
                        val nVec = PtBrLiteRtNeuralEngine.encodePassageBlocking(noteText)
                        val cos = PtBrLiteRtNeuralEngine.cosineSimilarity(queryVector, nVec)
                        PtBrLiteRtNeuralEngine.scorePersonalNoteGraniteBonus(cos)
                    }
                }
            } else {
                null
            }

        if (normTerms.isEmpty() && noteSemanticScorer == null) return emptyList()

        val rankedNotes = rankPersonalNotesHybrid(
            notes = allNotes,
            normTerms = normTerms,
            limit = limit,
            semanticNoteScorer = noteSemanticScorer
        )

        for (n in rankedNotes) {
            val coord = Triple(n.bookId, n.chapter, n.verse)
            val theme = HighlightTheme.fromId(highlightsByCoord[coord]?.themeId)
            val bookName = booksById[n.bookId]?.name ?: "Livro ${n.bookId}"
            hits.add(
                AssistantPersonalNoteHit(
                    bookId = n.bookId,
                    chapter = n.chapter,
                    verse = n.verse,
                    referenceLabel = "$bookName ${n.chapter}:${n.verse}",
                    title = n.title.trim(),
                    excerpt = trimExcerpt(n.contentRich, 220),
                    tags = n.tags.trim(),
                    highlightThemeLabel = theme?.label.orEmpty(),
                    highlightThemeId = theme?.id.orEmpty(),
                    isHighlightOnly = false
                )
            )
        }

        // Also surface highlights matching the found verses
        if (hits.size < limit && knownVerses.isNotEmpty()) {
            val covered = hits.map { Triple(it.bookId, it.chapter, it.verse) }.toSet()
            for (vh in knownVerses) {
                if (hits.size >= limit) break
                val coord = Triple(vh.bookId, vh.chapter, vh.verse)
                if (coord in covered) continue
                val hl = highlightsByCoord[coord] ?: continue
                val theme = HighlightTheme.fromId(hl.themeId) ?: HighlightTheme.PROMESSA
                hits.add(
                    AssistantPersonalNoteHit(
                        bookId = vh.bookId,
                        chapter = vh.chapter,
                        verse = vh.verse,
                        referenceLabel = vh.referenceLabel,
                        title = "Destaque: ${theme.label}",
                        excerpt = trimExcerpt(vh.text, 200),
                        highlightThemeLabel = theme.label,
                        highlightThemeId = theme.id,
                        isHighlightOnly = true
                    )
                )
            }
        }
        return hits
    }

    internal fun rankPersonalNotesHybrid(
        notes: List<VerseNote>,
        normTerms: List<String>,
        limit: Int,
        semanticNoteScorer: ((VerseNote) -> Float)? = null
    ): List<VerseNote> {
        if (notes.isEmpty() || limit <= 0) return emptyList()
        if (normTerms.isEmpty() && semanticNoteScorer == null) return emptyList()

        data class ScoredNote(
            val note: VerseNote,
            val totalScore: Float
        )

        val lexicalScores = FloatArray(notes.size)
        for (idx in notes.indices) {
            if (normTerms.isEmpty()) continue
            val n = notes[idx]
            val hay = BibleSearchNormalizer.normalizeForBibleSearch("${n.title} ${n.contentRich} ${n.tags} ${n.folder}")
            val titleNorm = BibleSearchNormalizer.normalizeForBibleSearch(n.title)
            val hayWords = hay.split(' ').filter { it.isNotBlank() }.toSet()
            val titleWords = titleNorm.split(' ').filter { it.isNotBlank() }.toSet()
            var lexScore = 0f
            for (t in normTerms) {
                if (containsNormalizedTerm(titleNorm, titleWords, t)) lexScore += 3f
                else if (containsNormalizedTerm(hay, hayWords, t)) lexScore += 1f
            }
            lexicalScores[idx] = lexScore
        }

        val semanticCandidates: Set<Int> = if (semanticNoteScorer != null) {
            val topLexIdx = notes.indices
                .filter { lexicalScores[it] > 0f }
                .sortedByDescending { lexicalScores[it] }
                .take(18)
            val recentIdx = notes.indices
                .sortedByDescending { notes[it].updatedAt }
                .take(24)
            (topLexIdx + recentIdx).toSet()
        } else {
            emptySet()
        }

        val scored = mutableListOf<ScoredNote>()
        for (idx in notes.indices) {
            val n = notes[idx]
            val lex = lexicalScores[idx]
            val sem = if (semanticNoteScorer != null && idx in semanticCandidates) {
                semanticNoteScorer(n).coerceAtLeast(0f)
            } else {
                0f
            }
            // Se não houve palavra-chave literal, exige relevância semântica clara (>= 2.2f)
            if (lex > 0f || sem >= 2.2f) {
                scored.add(ScoredNote(n, lex + sem))
            }
        }

        return scored
            .sortedWith(
                compareByDescending<ScoredNote> { it.totalScore }
                    .thenByDescending { it.note.updatedAt }
            )
            .take(limit)
            .map { it.note }
    }

    private fun buildPanoramaHit(bookId: Int, booksById: Map<Int, BibleBook>): AssistantPanoramaHit? {
        if (bookId !in 1..66) return null
        val entry = BookPanoramaAndHarmonyCatalog.getBookPanorama(bookId)
        val bookName = booksById[bookId]?.name ?: "Livro $bookId"
        return AssistantPanoramaHit(
            bookId = bookId,
            bookName = bookName,
            divisionLabel = entry.division.shortLabel,
            author = entry.author,
            dateRange = entry.dateRange,
            audienceAndContext = entry.audienceAndContext,
            centralTheme = entry.centralTheme,
            keyWordOriginal = entry.keyWordOriginal
        )
    }

    internal fun searchUnifiedDictionary(terms: List<String>, limit: Int = 4): List<AssistantDictHit> {
        return searchUnifiedDictionaryEntries(terms, limit).map { d ->
            AssistantDictHit(
                termPt = d.termPt,
                category = d.category,
                originalTerms = d.originalTerms,
                strongCodes = d.strongCodes,
                summary = d.summary.trim(),
                biblicalTheology = trimExcerpt(d.biblicalTheology, 220)
            )
        }
    }

    private fun searchUnifiedDictionaryEntries(
        terms: List<String>,
        limit: Int = 4
    ): List<TheologicalDictionaryEntry> {
        val normTerms = terms.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) }
        if (normTerms.isEmpty()) return emptyList()

        val exactMatches = TheologicalAndTskCatalog.dictionaryEntries
            .mapNotNull { d ->
                val titleNorm = BibleSearchNormalizer.normalizeForBibleSearch(d.termPt)
                val titleWords = titleNorm.split(' ').filter { it.isNotBlank() }.toSet()
                val origNorm = BibleSearchNormalizer.normalizeForBibleSearch(
                    "${d.originalTerms} ${d.strongCodes.joinToString(" ")}"
                )
                val origWords = origNorm.split(' ').filter { it.isNotBlank() }.toSet()
                val summaryNorm = BibleSearchNormalizer.normalizeForBibleSearch(d.summary)
                val summaryWords = summaryNorm.split(' ').filter { it.isNotBlank() }.toSet()
                val deepNorm = BibleSearchNormalizer.normalizeForBibleSearch(
                    "${d.biblicalTheology} ${d.homileticalApplication} ${d.keyPassages.joinToString(" ") { it.label }}"
                )
                val deepWords = deepNorm.split(' ').filter { it.isNotBlank() }.toSet()
                var score = 0
                for (t in normTerms) {
                    when {
                        containsNormalizedTerm(titleNorm, titleWords, t) -> score += 5
                        containsNormalizedTerm(origNorm, origWords, t) -> score += 3
                        containsNormalizedTerm(summaryNorm, summaryWords, t) -> score += 2
                        containsNormalizedTerm(deepNorm, deepWords, t) -> score += 1
                    }
                }
                if (score > 0) score to d else null
            }
            .sortedByDescending { it.first }
            .take(limit)
            .map { it.second }

        if (exactMatches.size >= 2 || exactMatches.size >= limit) return exactMatches

        // Fuzzy typo tolerance on dictionary title words (length >= 5)
        val longTerms = normTerms.filter { it.length >= 5 }
        if (longTerms.isEmpty()) return exactMatches

        val exactIds = exactMatches.map { it.id }.toSet()
        val fuzzyMatches = TheologicalAndTskCatalog.dictionaryEntries
            .asSequence()
            .filter { it.id !in exactIds }
            .mapNotNull { d ->
                val titleWords = BibleSearchNormalizer.normalizeForBibleSearch(d.termPt)
                    .split(' ')
                    .filter { it.length >= 5 }
                var bestFuzzyScore = 0
                for (t in longTerms) {
                    val maxAllowed = if (t.length >= 8) 2 else 1
                    for (tw in titleWords) {
                        val dist = OfflineReferenceDetector.boundedEditDistance(t, tw, maxAllowed)
                        if (dist <= maxAllowed) {
                            bestFuzzyScore += (4 - dist)
                        }
                    }
                }
                if (bestFuzzyScore > 0) bestFuzzyScore to d else null
            }
            .sortedByDescending { it.first }
            .take((limit - exactMatches.size).coerceAtLeast(0))
            .map { it.second }
            .toList()

        return exactMatches + fuzzyMatches
    }

    internal fun balanceCommentaries(
        pool: List<com.example.data.model.VerseCommentary>,
        limit: Int
    ): List<com.example.data.model.VerseCommentary> {
        if (pool.isEmpty()) return emptyList()
        val deduped = pool.distinctBy { "${it.bookId}:${it.chapter}:${it.verse}:${it.source.trim().lowercase(Locale.ROOT)}" }
        val buckets = linkedMapOf<String, MutableList<com.example.data.model.VerseCommentary>>()
        for (item in deduped) {
            val bucket = classifyCommentaryTraditionKey(item.source, item.type)
            buckets.getOrPut(bucket) { mutableListOf() }.add(item)
        }
        val selected = mutableListOf<com.example.data.model.VerseCommentary>()
        val queues = buckets.values.toList()
        var round = 0
        while (selected.size < limit) {
            var addedThisRound = false
            for (q in queues) {
                if (round < q.size && selected.size < limit) {
                    selected.add(q[round])
                    addedThisRound = true
                }
            }
            if (!addedThisRound) break
            round++
        }
        return selected
    }

    private fun classifyCommentaryTraditionKey(source: String, type: String): String {
        val s = source.lowercase(Locale.ROOT)
        val t = type.lowercase(Locale.ROOT)
        return when {
            s.contains("aquifer") -> "AQUIFER"
            s.contains("catena") || s.contains("patr") || s.contains("crisost") ||
                s.contains("crisóst") || s.contains("agost") || s.contains("jeron") ||
                s.contains("jerôn") || s.contains("atan") -> "PATRISTICA"
            t.contains("massor") || s.contains("massor") -> "MASSORETICA"
            else -> "SRC_$s"
        }
    }

    private fun classifyCommentaryTraditionLabel(source: String, type: String): String {
        return when (classifyCommentaryTraditionKey(source, type)) {
            "AQUIFER" -> "Aquifer"
            "PATRISTICA" -> "Patrística"
            "MASSORETICA" -> "Nota Massorética"
            else -> "Comentário"
        }
    }

    private fun buildFollowUpSuggestions(
        payload: AssistantAnswerPayload,
        currentIntent: AssistantFollowUpIntent
    ): List<String> {
        if (payload.updatedContext.isEmpty) return emptyList()
        val suggestions = mutableListOf<String>()
        val activeCharacter = payload.updatedContext.activePersonId.takeIf { it.isNotBlank() }
            ?.let { BiblicalCharacterCatalog.findById(it) }
        if (activeCharacter != null) {
            val pron = if (activeCharacter.isFemale) "ela" else "ele"
            val lastAspect = runCatching {
                PersonQuestionAspect.valueOf(payload.updatedContext.lastPersonAspect)
            }.getOrNull()
            if (lastAspect != PersonQuestionAspect.ACTIONS) suggestions.add("O que $pron fez?")
            if (lastAspect != PersonQuestionAspect.END) suggestions.add("Como $pron morreu?")
            if (lastAspect != PersonQuestionAspect.LESSON) suggestions.add("Qual a lição?")
            if (currentIntent != AssistantFollowUpIntent.ORIGINAL && payload.strongEntries.isNotEmpty()) {
                suggestions.add("E no original?")
            }
            if (currentIntent != AssistantFollowUpIntent.COMMENTARIES && payload.commentaries.isNotEmpty()) {
                suggestions.add("Comentários patrísticos")
            }
            return suggestions.distinct().take(4)
        }
        if (currentIntent != AssistantFollowUpIntent.ORIGINAL && payload.strongEntries.isNotEmpty()) {
            suggestions.add("E no original?")
        }
        if (currentIntent != AssistantFollowUpIntent.TRANSLATIONS && payload.translationComparisons.size > 1) {
            suggestions.add("Compare nas traduções")
        }
        if (currentIntent != AssistantFollowUpIntent.PANORAMA_CONTEXT &&
            (payload.bookPanoramas.isNotEmpty() || payload.verses.isNotEmpty())
        ) {
            suggestions.add("Contexto histórico?")
        }
        if (currentIntent != AssistantFollowUpIntent.PERSONAL_NOTES) {
            suggestions.add("O que tenho no Caderno?")
        }
        if (currentIntent != AssistantFollowUpIntent.COMMENTARIES && payload.commentaries.isNotEmpty()) {
            suggestions.add("Comentários patrísticos")
        }
        if (currentIntent != AssistantFollowUpIntent.CROSS_REFS &&
            (payload.crossReferences.isNotEmpty() || payload.citations.isNotEmpty())
        ) {
            suggestions.add("Referências cruzadas")
        }
        if (payload.updatedContext.activeRefs.isNotEmpty()) {
            suggestions.add("Verso seguinte")
        }
        if (!payload.isDeepAnalysis && payload.totalEvidenceCount > 0) {
            suggestions.add("Aprofundar estudo")
        }
        return suggestions.distinct().take(4)
    }

    private suspend fun searchDevotionals(
        context: Context,
        terms: List<String>,
        limit: Int
    ): List<AssistantDevotionalHit> {
        if (terms.isEmpty()) return emptyList()
        val all = runCatching { DevotionalCatalog.loadAll(context) }.getOrDefault(emptyList())
        if (all.isEmpty()) return emptyList()
        val normTerms = terms.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) }
        if (normTerms.isEmpty()) return emptyList()

        return all.mapNotNull { entry ->
            val hay = BibleSearchNormalizer.normalizeForBibleSearch(
                "${entry.titlePt} ${entry.scriptureRefPt} ${entry.keyVerseQuotePt} ${entry.themeTags.joinToString(" ")} ${entry.paragraphsPt.firstOrNull().orEmpty()}"
            )
            val hayWords = hay.split(' ').filter { it.isNotBlank() }.toSet()
            var score = 0
            val titleNorm = BibleSearchNormalizer.normalizeForBibleSearch(entry.titlePt)
            val titleWords = titleNorm.split(' ').filter { it.isNotBlank() }.toSet()
            for (t in normTerms) {
                if (containsNormalizedTerm(titleNorm, titleWords, t)) score += 3
                else if (containsNormalizedTerm(hay, hayWords, t)) score += 1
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

    private fun isAllowedKeywordTerm(norm: String): Boolean = norm.length >= 3 || norm == "fe"

    private fun containsNormalizedTerm(
        haystackNorm: String,
        haystackWords: Set<String>,
        termNorm: String
    ): Boolean = if (termNorm.length < 3) termNorm in haystackWords else haystackNorm.contains(termNorm)

    internal fun extractKeywords(text: String): List<String> {
        return text
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("\\s+"))
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { kw ->
                val norm = BibleSearchNormalizer.normalizeForBibleSearch(kw)
                isAllowedKeywordTerm(norm) && kw !in stopWords && norm !in stopWords
            }
            .distinct()
    }

    internal fun expandWithSynonyms(keywords: List<String>): List<String> {
        val extras = mutableListOf<String>()
        for (kw in keywords) {
            val normKw = BibleSearchNormalizer.normalizeForBibleSearch(kw)
            for (group in conceptSynonyms) {
                val matches = group.any { BibleSearchNormalizer.normalizeForBibleSearch(it) == normKw }
                if (matches) {
                    group.filter { BibleSearchNormalizer.normalizeForBibleSearch(it) != normKw }
                        .take(3)
                        .forEach { extras.add(it) }
                }
            }
            if (normKw.length >= 4) {
                for ((stem, stemsOut) in stemExpansions) {
                    if (normKw.startsWith(stem)) {
                        stemsOut.filter { it != normKw }.forEach { extras.add(it) }
                    }
                }
            }
        }
        return extras.distinct()
    }

    internal fun generatePortugueseInflections(rawWord: String): List<String> {
        val w = BibleSearchNormalizer.normalizeForBibleSearch(rawWord.trim())
        if (w.length < 4) return emptyList()
        val variants = linkedSetOf<String>()

        // Plurais e singulares comuns
        when {
            w.endsWith("oes") && w.length >= 5 -> variants.add(w.dropLast(3) + "ao")
            w.endsWith("aes") && w.length >= 5 -> variants.add(w.dropLast(3) + "ao")
            w.endsWith("eis") && w.length >= 5 -> variants.add(w.dropLast(3) + "el")
            w.endsWith("ores") && w.length >= 6 -> variants.add(w.dropLast(2))
            w.endsWith("ns") && w.length >= 4 -> variants.add(w.dropLast(2) + "m")
            w.endsWith("s") && !w.endsWith("ss") && w.length >= 5 -> variants.add(w.dropLast(1))
            w.endsWith("ao") && w.length >= 5 -> variants.add(w.dropLast(2) + "oes")
            w.endsWith("el") && w.length >= 5 -> variants.add(w.dropLast(2) + "eis")
            w.endsWith("m") && w.length >= 4 -> variants.add(w.dropLast(1) + "ns")
        }

        // Flexões verbais frequentes (infinitivo <-> presente / particípio / pretérito)
        if (w.length >= 5) {
            when {
                w.endsWith("ar") -> {
                    val stem = w.dropLast(2)
                    if (stem.length >= 3) {
                        variants.add("${stem}a")
                        variants.add("${stem}ai")
                        variants.add("${stem}ando")
                        variants.add("${stem}ou")
                    }
                }
                w.endsWith("er") -> {
                    val stem = w.dropLast(2)
                    if (stem.length >= 3) {
                        variants.add("${stem}e")
                        variants.add("${stem}endo")
                        variants.add("${stem}eu")
                    }
                }
                w.endsWith("ir") -> {
                    val stem = w.dropLast(2)
                    if (stem.length >= 3) {
                        variants.add("${stem}e")
                        variants.add("${stem}indo")
                        variants.add("${stem}iu")
                    }
                }
                w.endsWith("ando") || w.endsWith("endo") || w.endsWith("indo") -> {
                    val stem = w.dropLast(4)
                    val vowel = w[w.length - 4]
                    if (stem.length >= 3) {
                        variants.add("${stem}${vowel}r")
                        variants.add("${stem}${if (vowel == 'a') 'a' else 'e'}")
                    }
                }
                w.endsWith("ado") || w.endsWith("ida") || w.endsWith("ido") -> {
                    val stem = w.dropLast(3)
                    val vowel = w[w.length - 3]
                    if (stem.length >= 4) {
                        variants.add("${stem}${vowel}r")
                    }
                }
            }
        }
        return variants.filter { it != w && it.length >= 4 }.take(4)
    }

    internal fun extractCompoundPhrases(
        rawQuestion: String,
        keywords: List<String>
    ): List<String> {
        val phrases = linkedSetOf<String>()
        val tokens = rawQuestion
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("\\s+"))
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }

        val normKeywords = keywords.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }.toSet()
        for (i in 0 until tokens.size) {
            // 2-word and 3-word consecutive spans containing at least 2 query keywords (preserving natural PT connectors like "do", "da", "de")
            if (i + 1 < tokens.size) {
                val span2 = tokens.subList(i, i + 2)
                if (span2.count { BibleSearchNormalizer.normalizeForBibleSearch(it) in normKeywords } >= 2) {
                    phrases.add(span2.joinToString(" "))
                }
            }
            if (i + 2 < tokens.size) {
                val span3 = tokens.subList(i, i + 3)
                if (span3.count { BibleSearchNormalizer.normalizeForBibleSearch(it) in normKeywords } >= 2) {
                    phrases.add(span3.joinToString(" "))
                }
            }
        }
        if (keywords.size >= 2) {
            for (i in 0 until keywords.lastIndex) {
                phrases.add("${keywords[i]} ${keywords[i + 1]}")
            }
        }
        return phrases.take(4)
    }

    internal fun searchHarmonyEventsByQuery(
        rawQuestion: String,
        keywords: List<String>,
        limit: Int = 2
    ): List<GospelHarmonyEvent> {
        val normQuestion = BibleSearchNormalizer.normalizeForBibleSearch(rawQuestion)
        val normKeywords = keywords.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) }
        if (normQuestion.isBlank() && normKeywords.isEmpty()) return emptyList()

        return BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents.mapNotNull { ev ->
            val titleNorm = BibleSearchNormalizer.normalizeForBibleSearch(ev.title)
            val summaryNorm = BibleSearchNormalizer.normalizeForBibleSearch(ev.summaryPt)
            val periodNorm = BibleSearchNormalizer.normalizeForBibleSearch(ev.periodLabel)
            val titleAllWords = titleNorm.split(' ').filter { it.isNotBlank() }.toSet()
            val summaryWords = summaryNorm.split(' ').filter { it.isNotBlank() }.toSet()
            val periodWords = periodNorm.split(' ').filter { it.isNotBlank() }.toSet()
            val titleWords = titleNorm.split(' ').filter { it.length >= 5 }

            var score = 0
            // Exact multi-word phrase inside title or summary
            extractCompoundPhrases(rawQuestion, keywords).forEach { phrase ->
                val normPhrase = BibleSearchNormalizer.normalizeForBibleSearch(phrase)
                if (normPhrase.isNotBlank()) {
                    if (titleNorm.contains(normPhrase)) score += 16
                    else if (summaryNorm.contains(normPhrase)) score += 10
                }
            }

            for (kw in normKeywords) {
                when {
                    containsNormalizedTerm(titleNorm, titleAllWords, kw) -> score += 6
                    containsNormalizedTerm(summaryNorm, summaryWords, kw) -> score += 3
                    containsNormalizedTerm(periodNorm, periodWords, kw) -> score += 2
                    kw.length >= 5 -> {
                        val maxDist = if (kw.length >= 8) 2 else 1
                        if (titleWords.any { OfflineReferenceDetector.boundedEditDistance(kw, it, maxDist) <= maxDist }) {
                            score += 4
                        }
                    }
                }
            }
            if (score >= 6) score to ev else null
        }.sortedByDescending { it.first }
            .take(limit)
            .map { it.second }
    }

    internal fun scoreAndRankStrongHits(
        entries: List<StrongEntry>,
        queryTerms: List<String>,
        preferredDictCodes: Set<String>,
        limit: Int = 4
    ): List<AssistantStrongHit> {
        if (entries.isEmpty()) return emptyList()
        val normQueries = queryTerms.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) }
        val normPreferred = preferredDictCodes.map { it.uppercase(Locale.ROOT) }.toSet()

        return entries
            .distinctBy { it.code.uppercase(Locale.ROOT) }
            .map { entry ->
                var score = 0
                val codeUpper = entry.code.uppercase(Locale.ROOT)
                if (codeUpper in normPreferred) score += 40

                val shortWords = BibleSearchNormalizer.normalizeForBibleSearch(entry.shortDef)
                    .split(' ', ',', ';', '/')
                    .filter { it.isNotBlank() }
                    .toSet()
                val shortNorm = BibleSearchNormalizer.normalizeForBibleSearch(entry.shortDef)
                val translitNorm = BibleSearchNormalizer.normalizeForBibleSearch(entry.transliteration)
                val usageNorm = BibleSearchNormalizer.normalizeForBibleSearch("${entry.usageSummary} ${entry.semanticDomain}")
                val usageWords = usageNorm.split(' ').filter { it.isNotBlank() }.toSet()
                val deepNorm = BibleSearchNormalizer.normalizeForBibleSearch("${entry.detailedDef} ${entry.bdbThayerDef}")
                val deepWords = deepNorm.split(' ').filter { it.isNotBlank() }.toSet()

                for (q in normQueries) {
                    when {
                        q in shortWords -> score += 35
                        translitNorm == q -> score += 28
                        containsNormalizedTerm(shortNorm, shortWords, q) -> score += 20
                        containsNormalizedTerm(usageNorm, usageWords, q) -> score += 10
                        containsNormalizedTerm(deepNorm, deepWords, q) -> score += 4
                    }
                }
                score to entry
            }
            .sortedWith(
                compareByDescending<Pair<Int, StrongEntry>> { it.first }
                    .thenBy { it.second.code }
            )
            .take(limit)
            .map { it.second.toAssistantHit() }
    }

    internal data class WholeChapterSelectionResult(
        val highlightedVerses: List<AssistantVerseHit>,
        val topAnchorVerse: Int
    )

    internal fun selectWholeChapterKeyVerses(
        chapterVerses: List<BibleVerse>,
        bookName: String,
        translationShortName: String,
        panoramaKeyVerse: Int?,
        dictKeyVerses: Set<Int>,
        cadernoVerses: Set<Int>,
        citationVerses: Set<Int>,
        maxHighlights: Int = 6
    ): WholeChapterSelectionResult {
        if (chapterVerses.isEmpty()) return WholeChapterSelectionResult(emptyList(), 1)
        if (chapterVerses.size <= maxHighlights) {
            val allHits = chapterVerses.sortedBy { it.verse }.map { v ->
                val badge = when {
                    panoramaKeyVerse == v.verse -> "Versículo-chave"
                    v.verse in dictKeyVerses -> "Doutrina-chave"
                    v.verse in cadernoVerses -> "Seu Caderno"
                    v.verse in citationVerses -> "Citação AT↔NT"
                    else -> ""
                }
                AssistantVerseHit(
                    bookId = v.bookId,
                    chapter = v.chapter,
                    verse = v.verse,
                    referenceLabel = "$bookName ${v.chapter}:${v.verse}",
                    text = v.text.trim(),
                    translationShortName = translationShortName,
                    badge = badge
                )
            }
            val anchor = panoramaKeyVerse ?: allHits.first().verse
            return WholeChapterSelectionResult(allHits, anchor)
        }

        val lastVerse = chapterVerses.maxOf { it.verse }
        val scored = chapterVerses.map { v ->
            var score = 0
            val badge = when {
                panoramaKeyVerse == v.verse -> {
                    score += 50
                    "Versículo-chave"
                }
                v.verse in dictKeyVerses -> {
                    score += 38
                    "Doutrina-chave"
                }
                v.verse in cadernoVerses -> {
                    score += 32
                    "Seu Caderno"
                }
                v.verse in citationVerses -> {
                    score += 24
                    "Citação AT↔NT"
                }
                v.verse == 1 -> {
                    score += 20
                    "Abertura"
                }
                v.verse == lastVerse -> {
                    score += 12
                    "Fechamento"
                }
                else -> ""
            }
            if (v.verse in dictKeyVerses && badge != "Doutrina-chave") score += 16
            if (v.verse in cadernoVerses && badge != "Seu Caderno") score += 14
            if (v.verse in citationVerses && badge != "Citação AT↔NT") score += 10
            if (v.text.length in 55..220) score += 2
            Triple(v, score, badge)
        }

        val topAnchor = scored.maxByOrNull { it.second }?.first?.verse ?: chapterVerses.first().verse
        val selected = scored
            .sortedWith(compareByDescending<Triple<BibleVerse, Int, String>> { it.second }.thenBy { it.first.verse })
            .take(maxHighlights)
            .sortedBy { it.first.verse }
            .map { (v, _, badge) ->
                AssistantVerseHit(
                    bookId = v.bookId,
                    chapter = v.chapter,
                    verse = v.verse,
                    referenceLabel = "$bookName ${v.chapter}:${v.verse}",
                    text = v.text.trim(),
                    translationShortName = translationShortName,
                    badge = badge
                )
            }
        return WholeChapterSelectionResult(selected, topAnchor)
    }

    internal fun scoreAndRankThematicVerses(
        candidates: List<BibleVerse>,
        coreKeywords: List<String>,
        expandedTerms: List<String>,
        keyPassageKeys: Set<String>,
        personalNoteKeys: Set<String>,
        booksById: Map<Int, BibleBook>,
        translationShortName: String,
        limit: Int = 8,
        exactPhrases: List<String> = emptyList(),
        exactPhraseMatchedKeys: Set<String> = emptySet(),
        diversifyByChapter: Boolean = false,
        excludeRefKeys: Set<String> = emptySet(),
        boostNarrativeTerms: List<String> = emptyList(),
        semanticScorer: ((BibleVerse) -> Int)? = null
    ): List<AssistantVerseHit> {
        if (candidates.isEmpty()) return emptyList()

        val normCore = coreKeywords.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) }
            .distinct()
        val inflectionsByCore = normCore.associateWith { kw ->
            listOf(kw) + generatePortugueseInflections(kw)
        }
        val normExpanded = expandedTerms.map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { isAllowedKeywordTerm(it) && it !in normCore }
            .distinct()
        val normExactPhrases = exactPhrases
            .map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { it.contains(' ') && it.length >= 6 }
            .distinct()
        val normNarrativeBoost = boostNarrativeTerms
            .map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { it.length >= 4 }
            .distinct()

        data class ScoredVerse(
            val verse: BibleVerse,
            val score: Int,
            val matchedCoreCount: Int,
            val matchedExpandedTerm: String?,
            val isKeyPassage: Boolean,
            val isExactPhrase: Boolean,
            val semanticBonus: Int = 0
        )

        val rescuedKeyPassages = mutableListOf<ScoredVerse>()
        val scoredLexical = candidates.mapNotNull { v ->
            val key = "${v.bookId}:${v.chapter}:${v.verse}"
            val normText = BibleSearchNormalizer.normalizeForBibleSearch(v.text)
            val words = normText.split(' ').filter { it.isNotBlank() }.toSet()

            var matchedCoreCount = 0
            var score = 0

            for ((_, forms) in inflectionsByCore) {
                val exactMatch = forms.any { f -> f in words }
                val stemMatch = if (!exactMatch) {
                    val base = forms.first()
                    base.length >= 5 && words.any { w -> w.startsWith(base.take(5)) }
                } else {
                    false
                }
                when {
                    exactMatch -> {
                        matchedCoreCount++
                        score += 14
                    }
                    stemMatch -> {
                        matchedCoreCount++
                        score += 9
                    }
                }
            }

            if (matchedCoreCount >= 2) {
                score += (matchedCoreCount - 1) * 18
            }

            val isExactPhrase = key in exactPhraseMatchedKeys ||
                normExactPhrases.any { phrase -> normText.contains(phrase) }
            if (isExactPhrase) {
                score += 24
            } else if (normCore.size >= 2) {
                // Phrase adjacency bonus for 2+ core keywords near each other
                for (i in 0 until normCore.lastIndex) {
                    val pairPattern = Regex("""\b${Regex.escape(normCore[i])}\s+(?:\S+\s+)?${Regex.escape(normCore[i + 1])}\b""")
                    if (pairPattern.containsMatchIn(normText)) {
                        score += 12
                        break
                    }
                }
            }

            var matchedExp: String? = null
            var expMatches = 0
            for (exp in normExpanded) {
                if (exp in words) {
                    expMatches++
                    if (matchedExp == null) matchedExp = exp
                    if (expMatches <= 3) score += 5
                }
            }

            val hasRealTextMatch = matchedCoreCount > 0 || expMatches > 0 || isExactPhrase
            if (hasRealTextMatch && normNarrativeBoost.isNotEmpty()) {
                val narrativeHits = normNarrativeBoost.count { nt ->
                    words.any { w -> w == nt || (nt.length >= 5 && w.startsWith(nt.take(5))) }
                }
                score += (narrativeHits * 6).coerceAtMost(18)
            }
            val isKey = key in keyPassageKeys && hasRealTextMatch
            if (isKey) score += 16
            if (key in personalNoteKeys && hasRealTextMatch) score += 4

            if (score <= 0) {
                if (semanticScorer != null && key in keyPassageKeys && rescuedKeyPassages.size < 6) {
                    rescuedKeyPassages.add(
                        ScoredVerse(v, 0, matchedCoreCount, matchedExp, isKeyPassage = true, isExactPhrase = false)
                    )
                }
                return@mapNotNull null
            }
            ScoredVerse(v, score, matchedCoreCount, matchedExp, isKey, isExactPhrase)
        }.sortedWith(
            compareByDescending<ScoredVerse> { it.score }
                .thenByDescending { it.isExactPhrase }
                .thenByDescending { it.matchedCoreCount }
                .thenBy { it.verse.bookId }
                .thenBy { it.verse.chapter }
                .thenBy { it.verse.verse }
        )

        val scoredAll = if (semanticScorer != null && (scoredLexical.isNotEmpty() || rescuedKeyPassages.isNotEmpty())) {
            val rerankHeadCount = 24
            val headPool = (scoredLexical.take(rerankHeadCount) + rescuedKeyPassages)
            val tailPool = if (scoredLexical.size > rerankHeadCount) scoredLexical.drop(rerankHeadCount) else emptyList()
            val rerankedHead = headPool.mapNotNull { item ->
                val bonus = semanticScorer(item.verse).coerceAtLeast(0)
                val newScore = item.score + bonus
                if (newScore <= 0) null
                else item.copy(score = newScore, semanticBonus = bonus)
            }
            (rerankedHead + tailPool).sortedWith(
                compareByDescending<ScoredVerse> { it.score }
                    .thenByDescending { it.isExactPhrase }
                    .thenByDescending { it.semanticBonus }
                    .thenByDescending { it.matchedCoreCount }
                    .thenBy { it.verse.bookId }
                    .thenBy { it.verse.chapter }
                    .thenBy { it.verse.verse }
            )
        } else {
            scoredLexical
        }

        val nonExcluded = if (excludeRefKeys.isNotEmpty()) {
            scoredAll.filter { "${it.verse.bookId}:${it.verse.chapter}:${it.verse.verse}" !in excludeRefKeys }
                .ifEmpty { scoredAll }
        } else {
            scoredAll
        }

        val selected = if (diversifyByChapter && nonExcluded.size > 1) {
            val picked = mutableListOf<ScoredVerse>()
            val seenChapters = mutableSetOf<String>()
            for (item in nonExcluded) {
                if (picked.size >= limit) break
                val chKey = "${item.verse.bookId}:${item.verse.chapter}"
                if (seenChapters.add(chKey)) {
                    picked.add(item)
                }
            }
            if (picked.size < limit) {
                val pickedKeys = picked.map { "${it.verse.bookId}:${it.verse.chapter}:${it.verse.verse}" }.toSet()
                for (item in nonExcluded) {
                    if (picked.size >= limit) break
                    val key = "${item.verse.bookId}:${item.verse.chapter}:${item.verse.verse}"
                    if (key !in pickedKeys) {
                        picked.add(item)
                    }
                }
            }
            picked
        } else {
            nonExcluded.take(limit)
        }

        return selected.map { item ->
            val v = item.verse
            val bookName = booksById[v.bookId]?.name ?: "Livro ${v.bookId}"
            val badge = when {
                item.isKeyPassage -> "Passagem-chave"
                item.isExactPhrase -> "Frase exata"
                item.matchedCoreCount >= 2 -> "Combina ${item.matchedCoreCount} termos"
                item.semanticBonus >= 12 -> "Afinidade semântica"
                item.matchedCoreCount == 0 && item.matchedExpandedTerm != null -> "Relacionado a \"${item.matchedExpandedTerm}\""
                else -> ""
            }
            AssistantVerseHit(
                bookId = v.bookId,
                chapter = v.chapter,
                verse = v.verse,
                referenceLabel = "$bookName ${v.chapter}:${v.verse}",
                text = v.text.trim(),
                translationShortName = translationShortName,
                badge = badge
            )
        }
    }

    internal fun synthesizeTopicSummary(
        searchedLabel: String,
        focusIntent: AssistantFollowUpIntent,
        isContextFollowUp: Boolean,
        prefersOriginal: Boolean,
        verses: List<AssistantVerseHit>,
        comparisons: List<AssistantTranslationComparison>,
        personalNotes: List<AssistantPersonalNoteHit>,
        strongEntries: List<AssistantStrongHit>,
        dictionaryEntries: List<AssistantDictHit>,
        commentaries: List<AssistantCommentaryHit>,
        panoramas: List<AssistantPanoramaHit>,
        badges: List<String>,
        harmonyEvents: List<AssistantHarmonyHit> = emptyList(),
        citations: List<AssistantCitationHit> = emptyList(),
        crossReferences: List<AssistantVerseHit> = emptyList(),
        neuralIntent: NeuralIntentPrediction? = null,
        devotionals: List<AssistantDevotionalHit> = emptyList(),
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): String = OfflineNarrativeSynthesizer.synthesizeTopicNarrative(
        searchedLabel = searchedLabel,
        focusIntent = focusIntent,
        neuralIntent = neuralIntent,
        isContextFollowUp = isContextFollowUp,
        prefersOriginal = prefersOriginal,
        verses = verses,
        comparisons = comparisons,
        personalNotes = personalNotes,
        strongEntries = strongEntries,
        dictionaryEntries = dictionaryEntries,
        commentaries = commentaries,
        panoramas = panoramas,
        devotionals = devotionals,
        badges = badges,
        harmonyEvents = harmonyEvents,
        citations = citations,
        crossReferences = crossReferences,
        studyMode = studyMode,
        isDeepAnalysis = isDeepAnalysis
    )

    internal fun synthesizeReferenceSummary(
        primaryRefLabel: String,
        anchorLabel: String,
        translationShortName: String,
        focusIntent: AssistantFollowUpIntent,
        isContextFollowUp: Boolean,
        verses: List<AssistantVerseHit>,
        comparisons: List<AssistantTranslationComparison>,
        personalNotes: List<AssistantPersonalNoteHit>,
        strongEntries: List<AssistantStrongHit>,
        commentaries: List<AssistantCommentaryHit>,
        panoramas: List<AssistantPanoramaHit>,
        harmonyEvents: List<AssistantHarmonyHit>,
        citations: List<AssistantCitationHit>,
        crossReferences: List<AssistantVerseHit>,
        devotionals: List<AssistantDevotionalHit>,
        isWholeChapterHighlights: Boolean = false,
        totalChapterVerses: Int = 0,
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): String = OfflineNarrativeSynthesizer.synthesizeReferenceNarrative(
        primaryRefLabel = primaryRefLabel,
        anchorLabel = anchorLabel,
        translationShortName = translationShortName,
        focusIntent = focusIntent,
        isContextFollowUp = isContextFollowUp,
        verses = verses,
        comparisons = comparisons,
        personalNotes = personalNotes,
        strongEntries = strongEntries,
        commentaries = commentaries,
        panoramas = panoramas,
        harmonyEvents = harmonyEvents,
        citations = citations,
        crossReferences = crossReferences,
        devotionals = devotionals,
        isWholeChapterHighlights = isWholeChapterHighlights,
        totalChapterVerses = totalChapterVerses,
        studyMode = studyMode,
        isDeepAnalysis = isDeepAnalysis
    )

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
