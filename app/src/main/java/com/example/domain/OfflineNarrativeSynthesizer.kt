package com.example.domain

import com.example.data.repository.BibleSearchNormalizer
import java.util.Locale

/**
 * Pipeline offline de QA extrativo em sentenças e síntese narrativa multi-parágrafo em PT-BR.
 * Não gera afirmações inventadas: apenas seleciona as frases mais responsivas dos dados reais
 * do Emet e as articula em parágrafos naturais adaptados à intenção e ao tom da pergunta.
 */
object OfflineNarrativeSynthesizer {

    private val sentenceBoundaryRegex = Regex("""(?<=[.!?])\s+(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ«"(\d])""")
    private val protectedAbbrevRegex = Regex("""\b(?:v|cap|cf|ex|d\.C|a\.C|Mt|Mc|Lc|Jo|Rm|Sl|Gn|Ap)\.$""")

    internal fun splitPortugueseSentences(text: String): List<String> {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return emptyList()
        val rawParts = clean.split(sentenceBoundaryRegex)
        val merged = mutableListOf<String>()
        for (part in rawParts) {
            val trimmed = part.trim()
            if (trimmed.isBlank()) continue
            if (merged.isNotEmpty() && protectedAbbrevRegex.containsMatchIn(merged.last())) {
                merged[merged.lastIndex] = "${merged.last()} $trimmed"
            } else {
                merged.add(trimmed)
            }
        }
        return merged
    }

    /**
     * Extrai a frase (ou par adjacente curto) que melhor responde à pergunta dentro de um
     * comentário ou verbete teológico, combinando BM25 léxico + similaridade vetorial LiteRT
     * + pistas causais/comparativas.
     */
    fun extractBestPassage(
        text: String,
        queryTerms: List<String>,
        queryVector: FloatArray = FloatArray(0),
        isCausalWhy: Boolean = false,
        isComparative: Boolean = false,
        maxChars: Int = 270
    ): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxChars) return clean

        val sentences = splitPortugueseSentences(clean)
        if (sentences.size <= 1) return trimExcerpt(clean, maxChars)

        val normTerms = queryTerms
            .map { BibleSearchNormalizer.normalizeForBibleSearch(it) }
            .filter { it.length >= 3 || it == "fe" }
            .distinct()

        val highAccuracyActive = queryVector.isNotEmpty() && PtBrLiteRtNeuralEngine.isHighAccuracyNeuralActive

        // Pre-compute fast lexical score per sentence so neural transformer only runs on the top candidates
        val lexicalScores = FloatArray(sentences.size) { idx ->
            val normSent = BibleSearchNormalizer.normalizeForBibleSearch(sentences[idx])
            val words = normSent.split(' ').filter { it.isNotBlank() }.toSet()
            var score = 0f
            var termHits = 0
            for (t in normTerms) {
                if (t in words) {
                    termHits++
                    score += 3.5f
                } else if (t.length >= 5 && words.any { it.startsWith(t.take(5)) }) {
                    termHits++
                    score += 2.2f
                }
            }
            if (termHits >= 2) score += 2.5f
            if (isCausalWhy && (normSent.contains("porque") || normSent.contains("pois ") ||
                    normSent.contains("para que") || normSent.contains("razao") ||
                    normSent.contains("motivo") || normSent.contains("revela") ||
                    normSent.contains("mostra que") || normSent.contains("indica"))
            ) {
                score += 2.8f
            }
            if (isComparative && (normSent.contains("enquanto") || normSent.contains("ao contrario") ||
                    normSent.contains("difer") || normSent.contains("mas ") ||
                    normSent.contains("nao apenas") || normSent.contains("porem"))
            ) {
                score += 2.8f
            }
            if (sentences[idx].length in 45..260) score += 1.0f
            if (idx == 0) score += 0.3f
            score
        }

        val neuralCandidateIndices: Set<Int> = if (queryVector.isEmpty()) {
            emptySet()
        } else if (highAccuracyActive && sentences.size > 6) {
            sentences.indices
                .sortedWith(compareByDescending<Int> { lexicalScores[it] }.thenBy { it })
                .take(6)
                .toSet()
        } else {
            sentences.indices.toSet()
        }

        var bestScore = Float.NEGATIVE_INFINITY
        var bestIdx = 0

        sentences.forEachIndexed { idx, sent ->
            var score = lexicalScores[idx]
            if (idx in neuralCandidateIndices) {
                val sentVec = PtBrLiteRtNeuralEngine.encodePassageBlocking(sent)
                val sim = PtBrLiteRtNeuralEngine.cosineSimilarity(queryVector, sentVec)
                score += PtBrLiteRtNeuralEngine.scoreSentenceSimilarity(sim)
            }
            if (score > bestScore) {
                bestScore = score
                bestIdx = idx
            }
        }

        val chosen = sentences[bestIdx]
        // Include next sentence if both fit comfortably inside maxChars
        val combined = if (bestIdx + 1 < sentences.size &&
            chosen.length + 1 + sentences[bestIdx + 1].length <= maxChars
        ) {
            "$chosen ${sentences[bestIdx + 1]}"
        } else {
            chosen
        }
        return trimExcerpt(combined, maxChars)
    }

    fun synthesizeTopicNarrative(
        searchedLabel: String,
        focusIntent: AssistantFollowUpIntent,
        neuralIntent: NeuralIntentPrediction?,
        isContextFollowUp: Boolean,
        prefersOriginal: Boolean,
        verses: List<AssistantVerseHit>,
        comparisons: List<AssistantTranslationComparison>,
        personalNotes: List<AssistantPersonalNoteHit>,
        strongEntries: List<AssistantStrongHit>,
        dictionaryEntries: List<AssistantDictHit>,
        commentaries: List<AssistantCommentaryHit>,
        panoramas: List<AssistantPanoramaHit>,
        devotionals: List<AssistantDevotionalHit>,
        badges: List<String>,
        harmonyEvents: List<AssistantHarmonyHit> = emptyList(),
        citations: List<AssistantCitationHit> = emptyList(),
        crossReferences: List<AssistantVerseHit> = emptyList(),
        studyMode: AssistantStudyMode = AssistantStudyMode.BALANCED,
        isDeepAnalysis: Boolean = false
    ): String {
        if (badges.isEmpty()) {
            return "Não encontrei registros exatos para \"$searchedLabel\" no acervo offline. Tente reformular com outros termos em português, informar um livro (ex.: Romanos), uma referência direta (ex.: Filipenses 4:6) ou um código Strong."
        }

        val paragraphs = mutableListOf<String>()
        val isComparative = neuralIntent?.isComparative == true
        val isCausalWhy = neuralIntent?.isCausalWhy == true
        val isPastoral = neuralIntent?.isPastoralCounsel == true || studyMode == AssistantStudyMode.DEVOTIONAL
        val quoteLimit = if (isDeepAnalysis) 235 else 180
        val commLimit = if (isDeepAnalysis) 245 else 175
        val maxParagraphs = if (isDeepAnalysis) 4 else 3

        when {
            (focusIntent == AssistantFollowUpIntent.ORIGINAL || prefersOriginal) && strongEntries.isNotEmpty() -> {
                val s = strongEntries.first()
                val second = strongEntries.getOrNull(1)?.let {
                    " Também merece atenção ${it.code} (${it.lemma} · ${it.transliteration}), que traz o sentido de \"${it.shortDef}\"."
                }.orEmpty()
                paragraphs.add(
                    "No texto original, o termo central ligado a \"$searchedLabel\" é ${s.code} — ${s.lemma} (${s.transliteration}, ${s.language}), que significa \"${s.shortDef}\".$second"
                )
                dictionaryEntries.firstOrNull()?.let { d ->
                    paragraphs.add("No Dicionário Teológico (${d.termPt}), esse conceito se desdobra assim: ${trimExcerpt(d.summary, 200)}")
                }
            }

            focusIntent == AssistantFollowUpIntent.PERSONAL_NOTES -> {
                if (personalNotes.isNotEmpty()) {
                    val top = personalNotes.first()
                    paragraphs.add(
                        "Encontrei ${personalNotes.size} registro(s) no seu Caderno ligados a \"$searchedLabel\". O principal está em ${top.referenceLabel}: \"${trimExcerpt(top.excerpt, 180)}\""
                    )
                    verses.firstOrNull()?.let { v ->
                        paragraphs.add("Na base bíblica, a passagem em maior destaque é ${v.referenceLabel} (${v.translationShortName}): \"${trimExcerpt(v.text, 165)}\"")
                    }
                } else {
                    paragraphs.add("Você ainda não possui anotações ou destaques salvos no Caderno sobre \"$searchedLabel\". Reuni abaixo as referências, definições e comentários da base local.")
                }
            }

            focusIntent == AssistantFollowUpIntent.COMMENTARIES && commentaries.isNotEmpty() -> {
                val c = commentaries.first()
                val second = commentaries.getOrNull(1)?.let { c2 ->
                    val c2Label = formatCommentarySource(c2)
                    val bridge = if (c2.traditionLabel != c.traditionLabel) {
                        "Em diálogo com outra tradição ($c2Label, em ${c2.referenceLabel})"
                    } else {
                        "Em complemento, ${c2.source} observa em ${c2.referenceLabel}"
                    }
                    "\n\n$bridge: \"${trimExcerpt(c2.excerpt, 185)}\""
                }.orEmpty()
                paragraphs.add(
                    "Sobre \"$searchedLabel\", ${formatCommentarySource(c)} observa em ${c.referenceLabel}: \"${trimExcerpt(c.excerpt, 210)}\"$second"
                )
            }

            focusIntent == AssistantFollowUpIntent.CROSS_REFS && (citations.isNotEmpty() || crossReferences.isNotEmpty()) -> {
                val cit = citations.firstOrNull()
                val xr = crossReferences.firstOrNull()
                val lead = when {
                    cit != null -> "A conexão direta mais forte sobre \"$searchedLabel\" aponta para ${cit.targetReferenceLabel} (${cit.category}): ${cit.note}."
                    xr != null -> "A referência cruzada TSK em destaque para \"$searchedLabel\" é ${xr.referenceLabel}: \"${trimExcerpt(xr.text, 175)}\""
                    else -> "Reuni as conexões bíblicas cruzadas para \"$searchedLabel\"."
                }
                paragraphs.add(lead)
            }

            focusIntent == AssistantFollowUpIntent.PANORAMA_CONTEXT && (panoramas.isNotEmpty() || harmonyEvents.isNotEmpty()) -> {
                val h = harmonyEvents.firstOrNull()
                val p = panoramas.firstOrNull()
                when {
                    h != null -> paragraphs.add("Na Harmonia dos Evangelhos, o episódio \"${h.title}\" (${h.parallelLabels.joinToString(", ")}) resume o quadro histórico: ${trimExcerpt(h.summaryPt, 200)}")
                    p != null -> paragraphs.add("No panorama histórico, ${p.bookName} (${p.author}, ${p.dateRange}) aborda ${p.centralTheme}")
                }
            }

            focusIntent == AssistantFollowUpIntent.TRANSLATIONS && comparisons.size > 1 -> {
                val pair = comparisons.take(2).joinToString(" enquanto ") { "${it.shortName} verte como \"${trimExcerpt(it.text, 95)}\"" }
                paragraphs.add("Comparando as traduções disponíveis em ${verses.firstOrNull()?.referenceLabel ?: searchedLabel}, $pair.")
            }

            isComparative && dictionaryEntries.size >= 2 -> {
                val d1 = dictionaryEntries[0]
                val d2 = dictionaryEntries[1]
                paragraphs.add(
                    "Para distinguir os dois conceitos: ${d1.termPt} (${d1.originalTerms.ifBlank { d1.category }}) trata de ${trimExcerpt(d1.summary, 155)} Já ${d2.termPt} (${d2.originalTerms.ifBlank { d2.category }}) significa ${trimExcerpt(d2.summary, 155)}"
                )
                strongEntries.take(2).takeIf { it.isNotEmpty() }?.let { pair ->
                    val orig = pair.joinToString(" e ") { "${it.lemma} (${it.transliteration} = \"${it.shortDef}\")" }
                    paragraphs.add("No original, essa nuance fica clara ao comparar $orig.")
                }
            }

            isComparative && (dictionaryEntries.size == 1 || commentaries.isNotEmpty() || verses.size >= 2) -> {
                val dictLead = dictionaryEntries.firstOrNull()?.let { d ->
                    "${d.termPt} (${d.originalTerms.ifBlank { d.category }}) define-se assim: ${trimExcerpt(d.summary, 165)}"
                }
                val verseLead = if (verses.size >= 2) {
                    "Nas passagens relacionadas a \"$searchedLabel\", compare ${verses[0].referenceLabel} (\"${trimExcerpt(verses[0].text, 95)}\") com ${verses[1].referenceLabel} (\"${trimExcerpt(verses[1].text, 95)}\")."
                } else {
                    verses.firstOrNull()?.let { v ->
                        "A passagem em foco é ${v.referenceLabel}: \"${trimExcerpt(v.text, 145)}\""
                    }.orEmpty()
                }
                paragraphs.add(listOfNotNull(dictLead, verseLead.takeIf { it.isNotBlank() }).joinToString(" "))
            }

            isPastoral && verses.isNotEmpty() -> {
                val top = verses.first()
                paragraphs.add(
                    "Para o que você compartilhou sobre \"$searchedLabel\", ${top.referenceLabel} (${top.translationShortName}) traz um fundamento direto: \"${trimExcerpt(top.text, 190)}\""
                )
                val secondBridge = buildList {
                    dictionaryEntries.firstOrNull()?.let { d ->
                        add("Na teologia bíblica (${d.termPt}), ${trimExcerpt(d.summary, 145)}")
                    }
                    devotionals.firstOrNull()?.let { dev ->
                        add("Na meditação \"${dev.titlePt}\", Spurgeon lembra: ${trimExcerpt(dev.excerpt, 145)}")
                    }
                    if (isEmpty()) {
                        commentaries.firstOrNull()?.let { c ->
                            add("Comentando esse contexto (${c.source}), observa-se: ${trimExcerpt(c.excerpt, 155)}")
                        }
                    }
                }.firstOrNull()
                if (!secondBridge.isNullOrBlank()) paragraphs.add(secondBridge)
            }

            isCausalWhy && (commentaries.any { !isLikelyEnglish(it.excerpt) } || dictionaryEntries.isNotEmpty()) -> {
                val anchor = verses.firstOrNull()?.let { " tendo ${it.referenceLabel} como referência-chave" }.orEmpty()
                val causalAnswer = commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.let { c ->
                    "Considerando \"$searchedLabel\"$anchor, ${formatCommentarySource(c)} explica: ${trimExcerpt(c.excerpt, 200)}"
                } ?: dictionaryEntries.first().let { d ->
                    "Sobre \"$searchedLabel\"$anchor, ${d.termPt} esclarece: ${trimExcerpt(d.summary, 195)}"
                }
                paragraphs.add(causalAnswer)
            }

            studyMode == AssistantStudyMode.SERMON && focusIntent == AssistantFollowUpIntent.NONE && verses.isNotEmpty() -> {
                val top = verses.first()
                paragraphs.add(
                    "Texto-base em destaque para pregação sobre \"$searchedLabel\": ${top.referenceLabel} (${top.translationShortName}) — \"${trimExcerpt(top.text, quoteLimit)}\""
                )
                val secondPoint = buildList {
                    dictionaryEntries.firstOrNull()?.let { d ->
                        add("Eixo teológico (${d.termPt}): ${trimExcerpt(d.summary, commLimit)}")
                    }
                    verses.getOrNull(1)?.let { v2 ->
                        add("Passagem complementar em ${v2.referenceLabel}: \"${trimExcerpt(v2.text, 145)}\"")
                    }
                }
                if (secondPoint.isNotEmpty()) {
                    paragraphs.add(secondPoint.joinToString(" "))
                }
            }

            studyMode == AssistantStudyMode.EXEGESIS && focusIntent == AssistantFollowUpIntent.NONE &&
                (strongEntries.isNotEmpty() || commentaries.isNotEmpty()) -> {
                val leadVerse = verses.firstOrNull()?.let {
                    "Em ${it.referenceLabel} (${it.translationShortName}): \"${trimExcerpt(it.text, quoteLimit)}\" "
                }.orEmpty()
                val lexPart = strongEntries.firstOrNull { !isGenericProperNameDef(it.shortDef) }?.let { s ->
                    "No original (${s.language}), ${s.code} — ${s.lemma} (${s.transliteration}) traz o sentido de \"${s.shortDef}\"."
                }.orEmpty()
                val commPart = commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.let { c ->
                    " ${formatCommentarySource(c)} comenta em ${c.referenceLabel}: ${trimExcerpt(c.excerpt, commLimit)}"
                }.orEmpty()
                paragraphs.add("$leadVerse$lexPart$commPart".trim())
            }

            dictionaryEntries.isNotEmpty() -> {
                val d = dictionaryEntries.first()
                val orig = if (d.originalTerms.isNotBlank()) " (${d.originalTerms})" else ""
                val topVerse = verses.firstOrNull()?.let { " A passagem em maior destaque é ${it.referenceLabel}: \"${trimExcerpt(it.text, 135)}\"" }.orEmpty()
                paragraphs.add("${d.termPt}$orig: ${trimExcerpt(d.summary, commLimit)}$topVerse")
            }

            harmonyEvents.isNotEmpty() -> {
                val h = harmonyEvents.first()
                val topVerse = verses.firstOrNull()?.let { " Em ${it.referenceLabel} (${it.translationShortName}): \"${trimExcerpt(it.text, 135)}\"" }.orEmpty()
                paragraphs.add("${h.title} (${h.parallelLabels.joinToString(", ")}): ${trimExcerpt(h.summaryPt, commLimit)}$topVerse")
            }

            verses.isNotEmpty() -> {
                val top = verses.first()
                val prefix = if (isContextFollowUp) "Continuando sobre \"$searchedLabel\", " else "Sobre \"$searchedLabel\", "
                paragraphs.add("${prefix}o texto em destaque é ${top.referenceLabel} (${top.translationShortName}): \"${trimExcerpt(top.text, quoteLimit)}\"")
            }
        }

        // Second/supporting narrative paragraph weaving Strong + Commentaries + Personal Notes + Cross-Refs
        val p1 = paragraphs.firstOrNull().orEmpty()
        val extraClauses = mutableListOf<String>()
        val nonCircularStrong = strongEntries.firstOrNull { !isGenericProperNameDef(it.shortDef) }
        if (nonCircularStrong != null && !p1.contains(nonCircularStrong.code) && !isComparative) {
            extraClauses.add("No original (${nonCircularStrong.language}), ${nonCircularStrong.lemma} (${nonCircularStrong.transliteration}, ${nonCircularStrong.code}) aponta para \"${nonCircularStrong.shortDef}\".")
        }
        val preferredPtCommentary = commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }
        if (preferredPtCommentary != null && focusIntent != AssistantFollowUpIntent.COMMENTARIES &&
            !p1.contains(preferredPtCommentary.source)
        ) {
            extraClauses.add("${formatCommentarySource(preferredPtCommentary)} acrescenta em ${preferredPtCommentary.referenceLabel}: ${trimExcerpt(preferredPtCommentary.excerpt, commLimit)}")
        }
        if (personalNotes.isNotEmpty() && focusIntent != AssistantFollowUpIntent.PERSONAL_NOTES) {
            extraClauses.add("No seu Caderno há ${personalNotes.size} registro(s) relacionados, começando por ${personalNotes.first().referenceLabel}.")
        }
        if ((isDeepAnalysis || extraClauses.isEmpty()) && devotionals.isNotEmpty() && !isPastoral) {
            val dev = devotionals.first()
            extraClauses.add("Na meditação devocional \"${dev.titlePt}\" (${dev.scriptureRefPt}): ${trimExcerpt(dev.excerpt, 165)}")
        }
        if ((isDeepAnalysis || extraClauses.isEmpty()) && (citations.isNotEmpty() || crossReferences.isNotEmpty()) &&
            focusIntent != AssistantFollowUpIntent.CROSS_REFS
        ) {
            val cit = citations.firstOrNull()
            val xr = crossReferences.firstOrNull()
            when {
                cit != null -> extraClauses.add("Conexão bíblica com ${cit.targetReferenceLabel} (${cit.category}): ${cit.note}.")
                xr != null -> extraClauses.add("Em conexão paralela (TSK), veja também ${xr.referenceLabel}: \"${trimExcerpt(xr.text, 130)}\"")
            }
        }
        if (extraClauses.isNotEmpty() && paragraphs.size < maxParagraphs) {
            val takeCount = if (isDeepAnalysis) 3 else 2
            paragraphs.add(extraClauses.take(takeCount).joinToString(" "))
            if (isDeepAnalysis && extraClauses.size > takeCount && paragraphs.size < maxParagraphs) {
                paragraphs.add(extraClauses.drop(takeCount).take(2).joinToString(" "))
            }
        }

        if (paragraphs.isEmpty()) {
            paragraphs.add("Consulta offline sobre \"$searchedLabel\".")
        }
        paragraphs[paragraphs.lastIndex] = "${paragraphs.last()} (${badges.joinToString(" · ")})."
        return paragraphs.joinToString("\n\n")
    }

    fun synthesizeReferenceNarrative(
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
    ): String {
        val topVerse = verses.firstOrNull()
        val paragraphs = mutableListOf<String>()
        val quoteLimit = if (isDeepAnalysis) 235 else 175
        val commLimit = if (isDeepAnalysis) 230 else 170

        when (focusIntent) {
            AssistantFollowUpIntent.ORIGINAL -> {
                if (strongEntries.isNotEmpty()) {
                    val terms = strongEntries.take(if (isDeepAnalysis) 4 else 2).joinToString("; ") {
                        "${it.code} ${it.lemma} (${it.transliteration}) = \"${it.shortDef}\""
                    }
                    paragraphs.add("Na leitura original de $anchorLabel, destacam-se estes termos: $terms.")
                    commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.let { c ->
                        paragraphs.add("${formatCommentarySource(c)} ilumina o sentido da passagem: ${trimExcerpt(c.excerpt, commLimit)}")
                    }
                } else {
                    paragraphs.add("Não encontrei termos interlineares mapeados especificamente para $anchorLabel, mas reuni o texto bíblico e comentários abaixo.")
                }
            }
            AssistantFollowUpIntent.TRANSLATIONS -> {
                if (comparisons.size > 1) {
                    val pair = comparisons.take(if (isDeepAnalysis) 3 else 2).joinToString(" · ") { "${it.shortName}: \"${trimExcerpt(it.text, 95)}\"" }
                    paragraphs.add("Comparando $anchorLabel entre ${comparisons.size} versões disponíveis: $pair.")
                } else {
                    paragraphs.add("$anchorLabel ($translationShortName): \"${trimExcerpt(topVerse?.text.orEmpty(), quoteLimit)}\"")
                }
            }
            AssistantFollowUpIntent.PANORAMA_CONTEXT -> {
                val p = panoramas.firstOrNull()
                val harm = harmonyEvents.firstOrNull()?.let { " Na Harmonia dos Evangelhos, situa-se em \"${it.title}\"." }.orEmpty()
                if (p != null) {
                    paragraphs.add("${p.bookName} tem autoria atribuída a ${p.author} (${p.dateRange}); seu tema central é ${p.centralTheme}$harm")
                } else {
                    paragraphs.add("Contexto histórico de $primaryRefLabel ($translationShortName): \"${trimExcerpt(topVerse?.text.orEmpty(), quoteLimit)}\"$harm")
                }
            }
            AssistantFollowUpIntent.PERSONAL_NOTES -> {
                if (personalNotes.isNotEmpty()) {
                    val n = personalNotes.first()
                    paragraphs.add("Você tem ${personalNotes.size} registro(s) salvos no Caderno para $primaryRefLabel. Em ${n.referenceLabel}: \"${trimExcerpt(n.excerpt, commLimit)}\"")
                } else {
                    paragraphs.add("Você ainda não salvou anotações ou destaques pessoais em $primaryRefLabel; abaixo reuni os dados completos da passagem.")
                }
            }
            AssistantFollowUpIntent.COMMENTARIES -> {
                val c = commentaries.firstOrNull()
                if (c != null) {
                    paragraphs.add("${formatCommentarySource(c)} analisa $anchorLabel assim: ${trimExcerpt(c.excerpt, 210)}")
                    commentaries.getOrNull(1)?.let { c2 ->
                        paragraphs.add("Em complemento, ${formatCommentarySource(c2)} destaca: ${trimExcerpt(c2.excerpt, commLimit)}")
                    }
                    if (isDeepAnalysis) {
                        commentaries.getOrNull(2)?.let { c3 ->
                            paragraphs.add("Ainda sobre a passagem, ${formatCommentarySource(c3)} acrescenta: ${trimExcerpt(c3.excerpt, commLimit)}")
                        }
                    }
                } else {
                    paragraphs.add("Não há comentário indexado especificamente para $anchorLabel; confira as referências cruzadas e o léxico abaixo.")
                }
            }
            AssistantFollowUpIntent.CROSS_REFS -> {
                val cit = citations.firstOrNull()
                val xr = crossReferences.firstOrNull()
                when {
                    cit != null -> paragraphs.add("Em $anchorLabel há ligação direta com ${cit.targetReferenceLabel} (${cit.category}): ${cit.note}.")
                    xr != null -> paragraphs.add("A referência TSK principal de $anchorLabel conecta com ${xr.referenceLabel}: \"${trimExcerpt(xr.text, quoteLimit)}\"")
                    else -> paragraphs.add("Não encontrei referências TSK ou citações indexadas para $anchorLabel.")
                }
            }
            AssistantFollowUpIntent.DEVOTIONALS -> {
                val dev = devotionals.firstOrNull()
                if (dev != null) {
                    paragraphs.add("No devocional de Spurgeon ligado a $primaryRefLabel — \"${dev.titlePt}\" (${dev.dateLabelPt}): ${trimExcerpt(dev.excerpt, commLimit + 20)}")
                } else {
                    paragraphs.add("Não há devocional ligado diretamente a $primaryRefLabel; veja o texto e os comentários abaixo.")
                }
            }
            AssistantFollowUpIntent.DICTIONARY,
            AssistantFollowUpIntent.NONE -> {
                val prefix = if (isContextFollowUp) "Continuando em $primaryRefLabel" else "$primaryRefLabel ($translationShortName)"
                val chapterNote = if (isWholeChapterHighlights && totalChapterVerses > verses.size) {
                    " (destaques principais de $totalChapterVerses versículos)"
                } else {
                    ""
                }
                val quote = topVerse?.text?.let { ": \"${trimExcerpt(it, quoteLimit)}\"" }.orEmpty()
                paragraphs.add("$prefix$chapterNote$quote")

                val p2Parts = mutableListOf<String>()
                when (studyMode) {
                    AssistantStudyMode.EXEGESIS -> {
                        strongEntries.filter { !isGenericProperNameDef(it.shortDef) }
                            .take(if (isDeepAnalysis) 3 else 2)
                            .takeIf { it.isNotEmpty() }
                            ?.let { items ->
                                val joined = items.joinToString("; ") { "${it.lemma} (${it.transliteration}, ${it.code}: \"${it.shortDef}\")" }
                                p2Parts.add("Exegese no original: $joined.")
                            }
                        commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.let { c ->
                            p2Parts.add("${formatCommentarySource(c)} comenta: ${trimExcerpt(c.excerpt, commLimit)}")
                        }
                    }
                    AssistantStudyMode.DEVOTIONAL -> {
                        devotionals.firstOrNull()?.let { dev ->
                            p2Parts.add("Aplicação devocional (\"${dev.titlePt}\", ${dev.dateLabelPt}): ${trimExcerpt(dev.excerpt, commLimit)}")
                        }
                        if (personalNotes.isNotEmpty()) {
                            p2Parts.add("No seu Caderno: \"${trimExcerpt(personalNotes.first().excerpt, 140)}\"")
                        }
                    }
                    AssistantStudyMode.SERMON -> {
                        panoramas.firstOrNull()?.let { pan ->
                            p2Parts.add("Contexto para exposição (${pan.bookName}): ${pan.centralTheme}")
                        }
                        citations.firstOrNull()?.let { ct ->
                            p2Parts.add("Ponte bíblica com ${ct.targetReferenceLabel}: ${ct.note}.")
                        }
                        commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.let { c ->
                            p2Parts.add("Síntese homilética (${c.source}): ${trimExcerpt(c.excerpt, 155)}")
                        }
                    }
                    AssistantStudyMode.PANORAMA -> {
                        panoramas.firstOrNull()?.let { pan ->
                            p2Parts.add("Panorama (${pan.author}, ${pan.dateRange}): ${pan.centralTheme}")
                        }
                        harmonyEvents.firstOrNull()?.let { h ->
                            p2Parts.add("Harmonia (\"${h.title}\"): ${trimExcerpt(h.summaryPt, 145)}")
                        }
                    }
                    AssistantStudyMode.DOCTRINE,
                    AssistantStudyMode.BALANCED -> {
                        strongEntries.firstOrNull { !isGenericProperNameDef(it.shortDef) }?.let {
                            p2Parts.add("No original, destaca-se ${it.lemma} (${it.transliteration}, ${it.code}: \"${it.shortDef}\").")
                        }
                        commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.let { c ->
                            p2Parts.add("${formatCommentarySource(c)} comenta: ${trimExcerpt(c.excerpt, commLimit)}")
                        }
                        if (personalNotes.isNotEmpty()) {
                            p2Parts.add("Você também possui ${personalNotes.size} registro(s) no Caderno nesta passagem.")
                        }
                    }
                }
                if (isDeepAnalysis) {
                    crossReferences.firstOrNull()?.let { xr ->
                        p2Parts.add("Conexão TSK em ${xr.referenceLabel}: \"${trimExcerpt(xr.text, 120)}\"")
                    }
                }
                if (p2Parts.isNotEmpty()) {
                    paragraphs.add(p2Parts.joinToString(" "))
                }
            }
        }
        return paragraphs.joinToString("\n\n")
    }

    fun synthesizeBookOverviewNarrative(
        bookName: String,
        panorama: AssistantPanoramaHit?,
        keyVerseChapter: Int,
        keyVerseNumber: Int,
        topicKeywordsInBook: List<String>,
        focusIntent: AssistantFollowUpIntent,
        neuralIntent: NeuralIntentPrediction?,
        isContextFollowUp: Boolean,
        verses: List<AssistantVerseHit>,
        comparisons: List<AssistantTranslationComparison>,
        commentaries: List<AssistantCommentaryHit>,
        strongEntries: List<AssistantStrongHit>,
        personalNotes: List<AssistantPersonalNoteHit>,
        badges: List<String>
    ): String {
        if (panorama == null) {
            return "Panorama offline de $bookName: ${badges.joinToString(", ")}."
        }
        val paragraphs = mutableListOf<String>()
        val topicLabel = topicKeywordsInBook.joinToString(", ")

        when {
            focusIntent == AssistantFollowUpIntent.ORIGINAL && strongEntries.isNotEmpty() -> {
                val s = strongEntries.first()
                paragraphs.add(
                    "Em $bookName (${panorama.keyWordOriginal.ifBlank { panorama.divisionLabel }}), o destaque lexical recai em ${s.code} — ${s.lemma} (${s.transliteration}, ${s.language}): \"${s.shortDef}\"."
                )
            }
            focusIntent == AssistantFollowUpIntent.TRANSLATIONS && comparisons.size > 1 -> {
                val pair = comparisons.take(2).joinToString(" enquanto ") { "${it.shortName} traz \"${trimExcerpt(it.text, 90)}\"" }
                paragraphs.add("Em $bookName $keyVerseChapter:$keyVerseNumber, comparando as traduções locais, $pair.")
            }
            focusIntent == AssistantFollowUpIntent.PERSONAL_NOTES -> {
                if (personalNotes.isNotEmpty()) {
                    val n = personalNotes.first()
                    paragraphs.add("No seu Caderno há ${personalNotes.size} registro(s) em $bookName, começando por ${n.referenceLabel}: \"${trimExcerpt(n.excerpt, 165)}\"")
                } else {
                    paragraphs.add("Você ainda não possui anotações no Caderno em $bookName. Reuni abaixo o panorama histórico e as passagens-chave do livro.")
                }
            }
            topicKeywordsInBook.isNotEmpty() && verses.isNotEmpty() -> {
                val top = verses.first()
                val prefix = if (isContextFollowUp) "Continuando sobre \"$topicLabel\" agora no livro de $bookName" else "Sobre \"$topicLabel\" em $bookName"
                paragraphs.add(
                    "$prefix, a passagem em maior destaque é ${top.referenceLabel} (${top.translationShortName}): \"${trimExcerpt(top.text, 175)}\""
                )
            }
            neuralIntent?.isCausalWhy == true && commentaries.any { !isLikelyEnglish(it.excerpt) } -> {
                val c = commentaries.first { !isLikelyEnglish(it.excerpt) }
                paragraphs.add(
                    "$bookName foi dirigido a ${panorama.audienceAndContext} (${panorama.author}, ${panorama.dateRange}). Sobre essa questão, ${formatCommentarySource(c)} observa em ${c.referenceLabel}: ${trimExcerpt(c.excerpt, 185)}"
                )
            }
            else -> {
                paragraphs.add(
                    "${panorama.bookName} (${panorama.divisionLabel}) tem autoria atribuída a ${panorama.author} (${panorama.dateRange}), destinado originalmente a ${panorama.audienceAndContext}. Seu tema central é ${panorama.centralTheme}"
                )
            }
        }

        val p2 = mutableListOf<String>()
        if (paragraphs.firstOrNull()?.contains(panorama.centralTheme) == false) {
            p2.add("No panorama de ${panorama.bookName} (${panorama.author}, ${panorama.dateRange}), o eixo central é ${panorama.centralTheme}")
        } else {
            verses.firstOrNull()?.let { v ->
                p2.add("Versículo-chave em foco: ${v.referenceLabel} (${v.translationShortName}) — \"${trimExcerpt(v.text, 145)}\"")
            }
        }
        commentaries.firstOrNull { !isLikelyEnglish(it.excerpt) }?.takeIf { !paragraphs.first().contains(it.source) }?.let { c ->
            p2.add("${formatCommentarySource(c)} comenta em ${c.referenceLabel}: ${trimExcerpt(c.excerpt, 150)}")
        }
        if (p2.isNotEmpty()) {
            paragraphs.add(p2.joinToString(" "))
        }
        return paragraphs.joinToString("\n\n")
    }

    fun synthesizeStrongNarrative(
        strongCodes: List<String>,
        strongHits: List<AssistantStrongHit>,
        dictHits: List<AssistantDictHit>,
        verseHits: List<AssistantVerseHit>,
        personalNotes: List<AssistantPersonalNoteHit>,
        isContextFollowUp: Boolean
    ): String {
        if (strongHits.isEmpty()) {
            return "Não encontrei o código ${strongCodes.joinToString(", ")} no léxico Strong offline."
        }
        val top = strongHits.first()
        val prefix = if (isContextFollowUp) "Continuando no original, " else "No léxico Strong, "
        val paragraphs = mutableListOf<String>()
        paragraphs.add(
            "$prefix${top.code} — ${top.lemma} (${top.transliteration}, ${top.language}) significa \"${top.shortDef}\"."
        )
        val p2 = mutableListOf<String>()
        dictHits.firstOrNull()?.let { d ->
            p2.add("No Dicionário Teológico (${d.termPt}), esse conceito se articula assim: ${trimExcerpt(d.summary, 165)}")
        }
        verseHits.firstOrNull()?.let { v ->
            p2.add("Ocorrência em destaque em ${v.referenceLabel} (${v.translationShortName}): \"${trimExcerpt(v.text, 130)}\"")
        }
        if (personalNotes.isNotEmpty()) {
            p2.add("Você possui ${personalNotes.size} registro(s) relacionados no Caderno.")
        }
        if (p2.isNotEmpty()) {
            paragraphs.add(p2.joinToString(" "))
        }
        return paragraphs.joinToString("\n\n")
    }

    private fun formatCommentarySource(hit: AssistantCommentaryHit): String {
        val src = hit.source.trim()
        val label = hit.traditionLabel.trim()
        return when {
            label.isBlank() || label.equals("Comentário", ignoreCase = true) -> src
            src.contains(label, ignoreCase = true) -> src
            else -> "$src ($label)"
        }
    }

    internal fun isGenericProperNameDef(shortDef: String): Boolean {
        val norm = BibleSearchNormalizer.normalizeForBibleSearch(shortDef)
        return norm.contains("nome proprio")
    }

    private fun isLikelyEnglish(text: String): Boolean {
        val lower = " " + text.lowercase(Locale.ROOT).replace(Regex("""[^\p{L}\s]"""), " ") + " "
        val enMarkers = listOf(" the ", " and ", " concerning ", " which ", " with ", " from ", " their ", " this ", " that ", " not ")
        val ptMarkers = listOf(" que ", " dos ", " das ", " para ", " com ", " não ", " nao ", " pela ", " pelo ", " uma ", " sobre ", " mais ")
        val enHits = enMarkers.count { lower.contains(it) }
        val ptHits = ptMarkers.count { lower.contains(it) }
        return enHits >= 3 && enHits > ptHits + 1
    }

    private fun trimExcerpt(raw: String, maxChars: Int): String {
        val clean = raw.replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxChars) return clean
        val cut = clean.lastIndexOf(' ', maxChars).takeIf { it > maxChars / 2 } ?: maxChars
        return clean.take(cut).trimEnd(',', ';', ':', '.', '-') + "…"
    }
}
