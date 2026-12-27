package com.example.domain

import java.util.Locale

data class MorphologyAnalysis(
    val code: String,
    val language: String,
    val summary: String,
    val tags: List<String>,
    val exegeticalTip: String,
    val structuredFields: List<Pair<String, String>> = emptyList()
)

object MorphologyDecoder {

    private val embeddedMorphRegex = Regex(
        """Morfologia:\s*([A-Za-z0-9:\-/]+)""",
        RegexOption.IGNORE_CASE
    )

    private fun isAramaicOshbCode(clean: String): Boolean {
        if (clean.length < 2 || clean[0] != 'A') return false
        val upper = clean.uppercase(Locale.ROOT)
        if (upper == "ARAM" || upper == "ADV" || upper.startsWith("ADV-") || upper.startsWith("A-")) {
            return false
        }
        val second = clean[1]
        return second in setOf('C', 'c', 'R', 'T', 'N', 'V', 'A', 'P', 'D', 'S')
    }

    private fun isHebrewOshbCode(clean: String): Boolean {
        if (clean.length < 2 || clean[0] != 'H') return false
        val upper = clean.uppercase(Locale.ROOT)
        if (upper == "HEB" || upper.startsWith("H:")) return false
        val second = clean[1]
        return second in setOf('C', 'c', 'R', 'T', 'N', 'V', 'A', 'P', 'D', 'S')
    }

    /**
     * Decodifica a morfologia a partir do código da palavra interlinear ou, quando aberto
     * diretamente pelo Dicionário Strong, extrai o código gramatical do verbete (ex.: G:N-M, H:V).
     */
    fun decodeFromEntryOrCode(
        morphCode: String?,
        entryUsageSummary: String?,
        isHebrew: Boolean
    ): MorphologyAnalysis? {
        val primary = morphCode?.trim().orEmpty()
        if (primary.isNotEmpty() && primary != "-" && primary != "HEB" && primary != "GRK" && primary != "ARAM") {
            return decode(primary)
        }
        val embedded = entryUsageSummary?.let { embeddedMorphRegex.find(it)?.groupValues?.getOrNull(1)?.trim() }.orEmpty()
        if (embedded.isNotEmpty()) {
            return decode(embedded)
        }
        if (primary == "HEB" || primary == "GRK" || primary == "ARAM") {
            return decode(primary)
        }
        return null
    }

    /**
     * Retorna uma etiqueta gramatical curta e legível em português para exibição nos cartões
     * interlineares (ex.: "Verbo", "Substantivo", "Adjetivo"), ocultando códigos técnicos brutos.
     */
    fun shortPosLabel(morphCode: String): String? {
        val clean = morphCode.trim()
        if (clean.isEmpty() || clean == "-") return null
        val upper = clean.uppercase(Locale.ROOT)
        if (upper == "HEB" || upper == "GRK" || upper == "ARAM") return null

        if (upper.startsWith("G:") || upper.startsWith("H:") || upper.startsWith("A:")) {
            val pos = upper.substringAfter(":").substringBefore("-")
            return when (pos) {
                "N" -> "Substantivo"
                "V" -> "Verbo"
                "A" -> "Adjetivo"
                "ADV", "D" -> "Advérbio"
                "PREP", "P" -> "Preposição"
                "CONJ", "COND", "C" -> "Conjunção"
                "PRT", "T" -> "Partícula"
                "PRON", "R", "F", "S", "K", "I", "X", "Q" -> "Pronome"
                "INJ" -> "Interjeição"
                else -> null
            }
        }

        if (isHebrewOshbCode(clean) || isAramaicOshbCode(clean)) {
            val segments = clean.drop(1).split("/").filter { it.isNotEmpty() }
            // Prioriza a classe lexical principal sobre prefixos (conjunção/preposição/artigo)
            for (seg in segments) {
                when (seg[0]) {
                    'V' -> return "Verbo"
                    'N' -> return if (seg.getOrNull(1) == 'p') "Nome Próprio" else "Substantivo"
                    'A' -> return "Adjetivo"
                    'D' -> return "Advérbio"
                    'P' -> return "Pronome"
                }
            }
            for (seg in segments) {
                when (seg[0]) {
                    'R' -> return "Preposição"
                    'C', 'c' -> return "Conjunção"
                    'T' -> return when (seg.getOrNull(1)) {
                        'd', 'a' -> "Artigo"
                        'j' -> "Interjeição"
                        'c' -> "Conjunção"
                        'r' -> "Pronome"
                        else -> "Partícula"
                    }
                    'S' -> return "Pronome"
                }
            }
            return null
        }

        val primaryChunk = clean.substringBefore('+').trim().substringBefore('=')
        val parts = primaryChunk.uppercase(Locale.ROOT).split("-")
        val pos = parts.firstOrNull().orEmpty()
        return when (pos) {
            "V" -> "Verbo"
            "N" -> {
                val tail = parts.getOrNull(2).orEmpty()
                if (tail == "P" || tail == "L" || tail == "PG" || tail == "LG" || parts.getOrNull(1) == "PRI") {
                    "Nome Próprio"
                } else {
                    "Substantivo"
                }
            }
            "A" -> "Adjetivo"
            "ADV" -> "Advérbio"
            "T" -> "Artigo"
            "PREP" -> "Preposição"
            "CONJ", "COND" -> "Conjunção"
            "PRT" -> "Partícula"
            "INJ" -> "Interjeição"
            "P", "R", "D", "C", "F", "S", "K", "I", "X", "Q" -> "Pronome"
            else -> null
        }
    }

    /**
     * Indica se o código morfológico pertence a uma palavra lexical principal
     * (verbo, substantivo, nome próprio, adjetivo ou advérbio) — filtrando artigos,
     * preposições, conjunções, partículas e pronomes no modo "Termos-chave".
     */
    fun isKeyLexicalMorph(morphCode: String): Boolean {
        val label = shortPosLabel(morphCode) ?: return true
        return label == "Verbo" ||
            label == "Substantivo" ||
            label == "Nome Próprio" ||
            label == "Adjetivo" ||
            label == "Advérbio"
    }

    /**
     * Retorna uma descrição curta e legível em português para exibir nas linhas de ocorrências
     * (evitando códigos brutos como "G:V-AAI-3S" ou "Hc/Vqw3ms").
     */
    fun compactOccurrenceLabel(morphCode: String): String? {
        val clean = morphCode.trim()
        if (clean.isEmpty() || clean == "-") return null
        val upper = clean.uppercase(Locale.ROOT)
        if (upper == "HEB" || upper == "GRK" || upper == "ARAM") {
            return when (upper) {
                "HEB" -> "Hebraico"
                "ARAM" -> "Aramaico"
                else -> "Grego"
            }
        }
        val analysis = decode(clean)
        val compact = analysis.tags.take(3).joinToString(" · ")
        return compact.ifBlank { shortPosLabel(clean) }
    }

    fun decode(code: String): MorphologyAnalysis {
        val clean = code.trim()
        if (clean.isEmpty() || clean == "-") {
            return MorphologyAnalysis(
                code = "-",
                language = "Indefinido",
                summary = "Sem marcação morfológica específica",
                tags = emptyList(),
                exegeticalTip = "Toque em uma palavra no modo Interlinear para ver a análise morfológica flexionada no versículo.",
                structuredFields = emptyList()
            )
        }

        val upper = clean.uppercase(Locale.ROOT)

        // 1. STEPBible Lexicon Codes (e.g. G:N-M, G:V, H:N-F, H:V, H:A, G:PREP)
        if (upper.startsWith("G:") || upper.startsWith("H:") || upper.startsWith("A:")) {
            return decodeStepBibleLexiconCode(clean)
        }

        // 2. Generic language placeholders (including NT Aramaic/Hebrew transliterations)
        if (upper == "HEB") {
            return MorphologyAnalysis(
                code = "HEB",
                language = "Hebraico Bíblico",
                summary = "Termo do Hebraico Bíblico (Indeclinável / Transliterado)",
                tags = listOf("Hebraico Bíblico"),
                exegeticalTip = "Palavra de origem hebraica preservada na forma original. Consulte a definição léxica e ocorrências abaixo.",
                structuredFields = listOf("Idioma Original" to "Hebraico Bíblico")
            )
        }
        if (upper == "ARAM") {
            return MorphologyAnalysis(
                code = "ARAM",
                language = "Aramaico Bíblico",
                summary = "Termo do Aramaico Bíblico (Indeclinável / Transliterado)",
                tags = listOf("Aramaico Bíblico"),
                exegeticalTip = "Palavra de origem aramaica preservada no texto bíblico (como em Daniel, Esdras ou expressões de Jesus nos Evangelhos).",
                structuredFields = listOf("Idioma Original" to "Aramaico Bíblico")
            )
        }
        if (upper == "GRK") {
            return MorphologyAnalysis(
                code = "GRK",
                language = "Grego Koiné",
                summary = "Termo do Grego Koiné (Novo Testamento)",
                tags = listOf("Grego Koiné"),
                exegeticalTip = "Palavra do Novo Testamento Grego. Consulte a definição léxica e ocorrências abaixo.",
                structuredFields = listOf("Idioma Original" to "Grego Koiné (SBLGNT)")
            )
        }

        // 3. OSHB Hebrew vs OSHB Biblical Aramaic vs Robinson Greek
        return when {
            isHebrewOshbCode(clean) -> decodeSemiticOshb(clean, isAramaic = false)
            isAramaicOshbCode(clean) -> decodeSemiticOshb(clean, isAramaic = true)
            else -> decodeGreekRobinson(clean)
        }
    }

    private fun decodeStepBibleLexiconCode(code: String): MorphologyAnalysis {
        val upper = code.trim().uppercase(Locale.ROOT)
        val isHebrew = upper.startsWith("H:")
        val isAramaic = upper.startsWith("A:")
        val lang = when {
            isAramaic -> "Aramaico Bíblico"
            isHebrew -> "Hebraico Bíblico"
            else -> "Grego Koiné"
        }
        val body = upper.substringAfter(":")
        val parts = body.split("-")
        val posCode = parts.firstOrNull().orEmpty()
        val subCode = parts.getOrNull(1).orEmpty()

        val fields = mutableListOf<Pair<String, String>>()
        val tags = mutableListOf<String>()

        val posLabel = when (posCode) {
            "N" -> "Substantivo"
            "V" -> "Verbo"
            "A" -> "Adjetivo"
            "ADV", "D" -> "Advérbio"
            "PREP", "P" -> "Preposição"
            "CONJ", "C" -> "Conjunção"
            "COND" -> "Conjunção Condicional"
            "PRT", "T" -> "Partícula / Artigo"
            "PRON", "R", "F", "S", "K", "I", "X", "Q" -> "Pronome"
            "INJ" -> "Interjeição"
            else -> "Termo Lexical ($posCode)"
        }
        fields.add("Classe Gramatical" to posLabel)
        tags.add(posLabel)

        val genderOrType = when (subCode) {
            "M" -> "Masculino"
            "F" -> "Feminino"
            "N" -> "Neutro"
            "C" -> "Gênero Comum"
            "PRI" -> "Nome Próprio / Indeclinável"
            "LI" -> "Letra / Indeclinável"
            else -> null
        }
        if (genderOrType != null) {
            fields.add("Gênero / Tipo Lexical" to genderOrType)
            tags.add(genderOrType)
        }

        val tip = when (posCode) {
            "V" -> if (isHebrew || isAramaic) {
                "Verbo semítico: no contexto bíblico, a nuance de sentido varia conforme o tronco verbal (Binyan) em cada ocorrência."
            } else {
                "Verbo grego: observe no texto interlinear o tempo e o aspecto verbal (Presente contínuo, Aoristo pontual ou Perfeito permanente)."
            }
            "N" -> "Substantivo: verifique o domínio semântico e os principais contextos em que este termo ocorre nas Escrituras."
            "A" -> "Adjetivo: qualifica ou atribui caráter teológico ao substantivo ao qual se vincula."
            else -> "Classificação gramatical lexical ($lang)."
        }

        return MorphologyAnalysis(
            code = code,
            language = lang,
            summary = tags.joinToString(" · "),
            tags = tags,
            exegeticalTip = tip,
            structuredFields = fields
        )
    }

    /**
     * Decodificador unificado OSHB para Hebraico Bíblico (prefixo H) e Aramaico Bíblico (prefixo A),
     * cobrindo conjunções consecutivas (Hc/), preposição+artigo (Rd), todos os troncos verbais
     * hebraicos e aramaicos, partículas e sufixos pronominais/direcionais/paragógicos.
     */
    private fun decodeSemiticOshb(code: String, isAramaic: Boolean): MorphologyAnalysis {
        val body = code.drop(1)
        val segments = body.split("/")
        val tags = mutableListOf<String>()
        val fields = mutableListOf<Pair<String, String>>()
        val prefixes = mutableListOf<String>()
        val langLabel = if (isAramaic) "Aramaico Bíblico" else "Hebraico Bíblico"
        var tip = if (isAramaic) {
            "Morfologia do Aramaico Bíblico (Daniel, Esdras e Jeremias 10:11 — padrão OSHB)."
        } else {
            "Morfologia do Hebraico Bíblico (padrão OpenScriptures / WLC)."
        }

        for (seg in segments) {
            if (seg.isEmpty()) continue
            when (seg[0]) {
                'C' -> {
                    prefixes.add("Conjunção וְ (e / mas)")
                    tags.add("Conjunção (וְ)")
                }
                'c' -> {
                    prefixes.add("Vav Consecutivo וַ (e então)")
                    tags.add("Vav Consecutivo (וַ)")
                }
                'R' -> {
                    if (seg.getOrNull(1) == 'd') {
                        prefixes.add("Preposição + Artigo Definido")
                        tags.add("Prep. + Artigo")
                    } else {
                        prefixes.add("Preposição")
                        tags.add("Preposição")
                    }
                }
                'T' -> {
                    val partLabel = when (seg.getOrNull(1)) {
                        'd' -> "Artigo Definido (הַ)"
                        'a' -> if (isAramaic) "Artigo / Estado Enfático Aramaico (-ָא)" else "Partícula Afirmativa"
                        'o' -> "Marcador de Objeto Direto (אֵת)"
                        'n' -> "Partícula Negativa"
                        'c' -> "Conjunção / Partícula Condicional"
                        'r' -> if (isAramaic) "Partícula Relativa (דִּי — que/de)" else "Partícula Relativa (אֲשֶׁר — que)"
                        'm' -> "Partícula Demonstrativa"
                        'j' -> "Interjeição"
                        'i' -> "Partícula Interrogativa"
                        'e' -> "Partícula de Exortação"
                        else -> "Partícula"
                    }
                    if (seg.getOrNull(1) == 'j') {
                        fields.add("Classe Gramatical" to partLabel)
                    } else if (seg.getOrNull(1) == 'a' && isAramaic) {
                        fields.add("Determinação Aramaica" to partLabel)
                    } else {
                        prefixes.add(partLabel)
                    }
                    tags.add(partLabel)
                }
                'S' -> {
                    when (seg.getOrNull(1)) {
                        'p' -> {
                            val pgn = formatHebrewPgn(
                                person = seg.getOrNull(2),
                                gender = seg.getOrNull(3),
                                number = seg.getOrNull(4)
                            )
                            val suffixLabel = if (pgn.isNotEmpty()) "Sufixo Pronominal ($pgn)" else "Sufixo Pronominal"
                            fields.add("Sufixo Acoplado" to suffixLabel)
                            tags.add(suffixLabel)
                        }
                        'd' -> {
                            fields.add("Sufixo Acoplado" to "He Direcional (Locativo — 'em direção a')")
                            tags.add("He Direcional")
                        }
                        'h' -> {
                            fields.add("Sufixo Acoplado" to "He Paragógico (Ênfase / Volição)")
                            tags.add("He Paragógico")
                        }
                        'n' -> {
                            fields.add("Sufixo Acoplado" to "Nun Paragógico (Ênfase Verbal)")
                            tags.add("Nun Paragógico")
                        }
                        else -> {
                            fields.add("Sufixo Acoplado" to "Sufixo")
                            tags.add("Sufixo")
                        }
                    }
                }
                'N' -> {
                    val subChar = seg.getOrNull(1)
                    val subType = when (subChar) {
                        'c' -> "Substantivo Comum"
                        'p' -> when (seg.getOrNull(2)) {
                            'l' -> "Nome Próprio de Lugar"
                            't' -> "Nome Próprio / Povo ou Título"
                            'f' -> "Nome Próprio Feminino"
                            'm' -> "Nome Próprio Masculino"
                            else -> "Nome Próprio"
                        }
                        'g' -> "Gentílico / Povo"
                        't' -> "Termo / Título Técnico"
                        else -> "Substantivo"
                    }
                    fields.add("Classe Gramatical" to subType)
                    tags.add(subType)
                    if (subChar != 'p') {
                        decodeSemiticGenderNumberStateStructured(seg.drop(2), isAramaic, tags, fields)
                    }
                }
                'A' -> {
                    val adjType = when (seg.getOrNull(1)) {
                        'c' -> "Numeral Cardinal"
                        'o' -> "Numeral Ordinal"
                        else -> "Adjetivo"
                    }
                    fields.add("Classe Gramatical" to adjType)
                    tags.add(adjType)
                    decodeSemiticGenderNumberStateStructured(seg.drop(2), isAramaic, tags, fields)
                }
                'P' -> {
                    val pronType = when (seg.getOrNull(1)) {
                        'p' -> "Pronome Pessoal"
                        'd' -> "Pronome Demonstrativo"
                        'i' -> "Pronome Interrogativo"
                        'r' -> "Pronome Relativo"
                        'f' -> "Pronome Indefinido"
                        else -> "Pronome"
                    }
                    fields.add("Classe Gramatical" to pronType)
                    tags.add(pronType)
                    val pgn = formatHebrewPgn(
                        person = seg.getOrNull(2),
                        gender = seg.getOrNull(3),
                        number = seg.getOrNull(4)
                    )
                    if (pgn.isNotEmpty()) {
                        fields.add("Pessoa · Gênero · Número" to pgn)
                        tags.add(pgn)
                    }
                }
                'D' -> {
                    fields.add("Classe Gramatical" to "Advérbio")
                    tags.add("Advérbio")
                }
                'V' -> {
                    fields.add("Classe Gramatical" to "Verbo")
                    tags.add("Verbo")
                    val stem = if (isAramaic) {
                        decodeAramaicStem(seg.getOrNull(1))
                    } else {
                        decodeHebrewStem(seg.getOrNull(1))
                    }
                    if (stem != null) {
                        fields.add("Tronco Verbal (Binyan)" to stem)
                        tags.add("Tronco ${stem.substringBefore(" (")}")
                    }

                    val conjChar = seg.getOrNull(2)
                    val conj = when (conjChar) {
                        'p' -> {
                            tip = if (isAramaic) {
                                "Perfeito aramaico: apresenta a ação como concluída ou fato estabelecido."
                            } else {
                                "Perfeito hebraico (Qatal): apresenta a ação como completa, decidida ou fato consumado."
                            }
                            "Perfeito (Ação Completa)"
                        }
                        'i' -> {
                            tip = if (isAramaic) {
                                "Imperfeito aramaico: indica ação em curso, habitual, modal ou futura."
                            } else {
                                "Imperfeito hebraico (Yiqtol): expressa ação em andamento, habitual, modal ou futura."
                            }
                            "Imperfeito (Ação Incompleta / Futura)"
                        }
                        'w' -> {
                            tip = "Wayyiqtol (Vav consecutivo): impulsiona a sequência narrativa histórica no Antigo Testamento."
                            "Narrativo (Wayyiqtol — Sequência Histórica)"
                        }
                        'q' -> {
                            tip = "Weqatal: sequência profética, instrucional ou consequência futura."
                            "Sequencial (Weqatal)"
                        }
                        'j' -> {
                            tip = "Jussivo: expressa decreto soberano, desejo ou ordem ('Haja luz!')."
                            "Jussivo (Decreto / Desejo)"
                        }
                        'u' -> {
                            tip = "Forma volitiva (Jussivo/Coortativo): expressa determinação, propósito ou desejo ('Façamos!', 'Que domine!')."
                            "Volitivo (Jussivo / Coortativo)"
                        }
                        'r' -> {
                            tip = "Particípio Ativo: destaca ação contínua, atributo duradouro ou ofício ('Aquele que guarda')."
                            "Particípio Ativo"
                        }
                        's' -> "Particípio Passivo"
                        'v' -> {
                            tip = "Imperativo: ordem direta, exortação ou súplica urgente."
                            "Imperativo (Ordem / Súplica)"
                        }
                        'c' -> "Infinitivo Construto (Finalidade / Ação Verbal)"
                        'a' -> {
                            tip = "Infinitivo Absoluto: frequentemente usado para dar ênfase solene ('Certamente...')."
                            "Infinitivo Absoluto (Ênfase)"
                        }
                        else -> null
                    }
                    if (conj != null) {
                        fields.add("Conjugação / Aspecto" to conj)
                        tags.add(conj.substringBefore(" ("))
                    }

                    // Participles (r/s) carry Gender-Number-State at positions 3..5; finite verbs carry Person-Gender-Number
                    if (conjChar == 'r' || conjChar == 's') {
                        decodeSemiticGenderNumberStateStructured(seg.drop(3), isAramaic, tags, fields)
                    } else {
                        val pgn = formatHebrewPgn(
                            person = seg.getOrNull(3),
                            gender = seg.getOrNull(4),
                            number = seg.getOrNull(5)
                        )
                        if (pgn.isNotEmpty()) {
                            fields.add("Pessoa · Gênero · Número" to pgn)
                            tags.add(pgn)
                        }
                    }
                }
            }
        }

        if (prefixes.isNotEmpty()) {
            fields.add(0, "Prefixos / Partículas" to prefixes.joinToString(" + "))
        }

        return MorphologyAnalysis(
            code = code,
            language = langLabel,
            summary = tags.distinct().joinToString(" · ").ifEmpty { "Forma em $langLabel ($code)" },
            tags = tags.distinct(),
            exegeticalTip = tip,
            structuredFields = fields
        )
    }

    private fun decodeHebrewStem(ch: Char?): String? = when (ch) {
        'q' -> "Qal (Ação Simples Ativa)"
        'N' -> "Nifal (Voz Passiva / Reflexiva)"
        'p' -> "Piel (Ação Intensiva Ativa)"
        'P' -> "Pual (Ação Intensiva Passiva)"
        'h' -> "Hifil (Ação Causativa Ativa)"
        'H' -> "Hofal (Ação Causativa Passiva)"
        't' -> "Hitpael (Ação Reflexiva / Recíproca)"
        'v' -> "Hishtafel (Reflexivo — ex.: prostrar-se em adoração)"
        'u' -> "Hotpaal (Voz Reflexiva Passiva)"
        'D' -> "Nitpael (Voz Reflexiva-Passiva)"
        'm', 'o' -> "Polel (Intensivo Poético)"
        'O' -> "Polal (Intensivo Passivo)"
        'r' -> "Hitpolel (Reflexivo Intensivo)"
        'k' -> "Palel (Intensivo)"
        'K' -> "Pulal (Intensivo Passivo)"
        'l' -> "Pilpel (Intensivo Reduplicado)"
        'L' -> "Polpal (Passivo Reduplicado)"
        'c' -> "Tifel (Forma Verbal Intensiva Especial)"
        else -> null
    }

    private fun decodeAramaicStem(ch: Char?): String? = when (ch) {
        'q' -> "Peal (Ação Simples Ativa)"
        'Q' -> "Peil (Voz Passiva do Peal)"
        'p' -> "Pael (Ação Intensiva Ativa)"
        'P' -> "Paal Passivo (Ação Intensiva Passiva)"
        'h' -> "Hafel (Ação Causativa Ativa)"
        'a' -> "Afel (Ação Causativa Ativa)"
        'H' -> "Hofal (Ação Causativa Passiva)"
        'u' -> "Hitpeel (Voz Passiva / Reflexiva do Peal)"
        'M' -> "Hitpaal (Voz Reflexiva / Passiva do Pael)"
        'e' -> "Shafel / Eshtafal (Causativo / Reflexivo)"
        'i' -> "Ittafal (Voz Passiva Causativa)"
        'v' -> "Hishtafel (Ação Reflexiva)"
        else -> null
    }

    private fun formatHebrewPgn(person: Char?, gender: Char?, number: Char?): String {
        val parts = mutableListOf<String>()
        if (person in listOf('1', '2', '3')) parts.add("${person}ª Pessoa")
        when (gender) {
            'm' -> parts.add("Masculino")
            'f' -> parts.add("Feminino")
            'c', 'b' -> parts.add("Comum")
        }
        when (number) {
            's' -> parts.add("Singular")
            'p' -> parts.add("Plural")
            'd' -> parts.add("Dual")
        }
        return parts.joinToString(" · ")
    }

    private fun decodeSemiticGenderNumberStateStructured(
        rest: String,
        isAramaic: Boolean,
        tags: MutableList<String>,
        fields: MutableList<Pair<String, String>>
    ) {
        val gnParts = mutableListOf<String>()
        when (rest.getOrNull(0)) {
            'm' -> {
                gnParts.add("Masculino")
                tags.add("Masculino")
            }
            'f' -> {
                gnParts.add("Feminino")
                tags.add("Feminino")
            }
            'b', 'c' -> {
                gnParts.add("Gênero Comum")
                tags.add("Comum")
            }
        }
        when (rest.getOrNull(1)) {
            's' -> {
                gnParts.add("Singular")
                tags.add("Singular")
            }
            'p' -> {
                gnParts.add("Plural")
                tags.add("Plural")
            }
            'd' -> {
                gnParts.add("Dual")
                tags.add("Dual")
            }
        }
        if (gnParts.isNotEmpty()) {
            fields.add("Gênero e Número" to gnParts.joinToString(" · "))
        }
        when (rest.getOrNull(2)) {
            'a' -> {
                fields.add("Estado Gramatical" to "Estado Absoluto (Independente)")
                tags.add("Estado Absoluto")
            }
            'c' -> {
                fields.add("Estado Gramatical" to "Estado Construto (Relação 'de...')")
                tags.add("Estado Construto ('de...')")
            }
            'd' -> {
                val detLabel = if (isAramaic) "Estado Enfático / Determinado" else "Determinado"
                fields.add("Estado Gramatical" to detLabel)
                tags.add(detLabel)
            }
        }
    }

    private fun decodeGreekRobinson(code: String): MorphologyAnalysis {
        // Handle compound / crasis Robinson strings e.g. "P-1NS + G2532=CONJ" or "CONJ + G1437=COND"
        val compoundChunks = code.trim().split("+").map { it.trim() }.filter { it.isNotEmpty() }
        val primaryClean = compoundChunks.firstOrNull().orEmpty().substringBefore('=').trim()
        val parts = primaryClean.uppercase(Locale.ROOT).split("-")
        val pos = parts.firstOrNull().orEmpty()
        val tags = mutableListOf<String>()
        val fields = mutableListOf<Pair<String, String>>()
        var tip = "Análise morfológica do Grego Koiné (padrão Robinson / SBLGNT)."

        when (pos) {
            "V" -> {
                fields.add("Classe Gramatical" to "Verbo")
                tags.add("Verbo")
                val rawTvm = parts.getOrNull(1).orEmpty()
                val isSecondForm = rawTvm.startsWith("2")
                val tvm = rawTvm.removePrefix("2")
                val tense = when (tvm.getOrNull(0)) {
                    'P' -> {
                        tip = "Tempo Presente grego: destaca ação contínua, linear, progressiva ou habitual."
                        "Presente (Ação Contínua / Linear)"
                    }
                    'I' -> {
                        tip = "Imperfeito grego: ação contínua e duradoura no passado (ex.: 'no princípio já era o Verbo')."
                        "Imperfeito (Ação Contínua no Passado)"
                    }
                    'A' -> {
                        tip = "Aoristo grego: focaliza a ação como um evento completo e decisivo em sua totalidade."
                        if (isSecondForm) "2º Aoristo (Ação Completa / Pontual)" else "Aoristo (Ação Completa / Pontual)"
                    }
                    'R' -> {
                        tip = "Perfeito grego: ação concluída no passado cujos efeitos e resultados permanecem vivos no presente."
                        if (isSecondForm) "2º Perfeito (Efeito Permanente)" else "Perfeito (Ação Concluída com Efeito Permanente)"
                    }
                    'F' -> {
                        tip = "Futuro grego: afirma expectativa, promessa ou certeza escatológica futura."
                        if (isSecondForm) "2º Futuro" else "Futuro"
                    }
                    'L' -> "Mais-que-perfeito"
                    else -> null
                }
                if (tense != null) {
                    fields.add("Tempo / Aspecto Verbal" to tense)
                    tags.add(tense.substringBefore(" ("))
                }

                val voice = when (tvm.getOrNull(1)) {
                    'A' -> "Voz Ativa (O sujeito pratica a ação)"
                    'M' -> "Voz Média (O sujeito age em seu próprio interesse/participação)"
                    'P' -> "Voz Passiva (O sujeito recebe a ação)"
                    'D', 'E', 'O', 'N' -> "Voz Média / Depoente (Forma média/passiva com sentido ativo)"
                    'Q' -> "Voz Impessoal / Ativa"
                    else -> null
                }
                if (voice != null) {
                    fields.add("Voz Verbal" to voice)
                    tags.add(voice.substringBefore(" ("))
                }

                val mood = when (tvm.getOrNull(2)) {
                    'I' -> "Indicativo (Declaração de fato / certeza)"
                    'S' -> "Subjuntivo (Possibilidade / propósito / exortação)"
                    'M' -> "Imperativo (Mandamento / apelo direto)"
                    'P' -> "Particípio (Adjetivo/advérbio verbal)"
                    'N' -> "Infinitivo (Propósito ou complemento verbal)"
                    'O' -> "Optativo (Desejo / oração)"
                    else -> null
                }
                if (mood != null) {
                    fields.add("Modo Verbal" to mood)
                    tags.add(mood.substringBefore(" ("))
                }

                val detail = parts.getOrNull(2).orEmpty()
                if (detail.length == 2 && detail[0].isDigit()) {
                    val num = if (detail[1] == 'S') "Singular" else "Plural"
                    val personStr = "${detail[0]}ª Pessoa · $num"
                    fields.add("Pessoa e Número" to personStr)
                    tags.add("${detail[0]}ª Pessoa $num")
                } else if (detail.length >= 3) {
                    decodeGreekCaseNumberGenderStructured(detail, tags, fields)
                }
            }
            "N" -> {
                val tail = parts.getOrNull(2).orEmpty()
                val second = parts.getOrNull(1).orEmpty()
                val nounLabel = when {
                    second == "PRI" || tail == "P" -> "Nome Próprio de Pessoa"
                    tail == "L" -> "Nome Próprio de Lugar"
                    tail == "PG" || tail == "LG" -> "Gentílico / Povo"
                    tail == "T" -> "Substantivo / Título"
                    second == "LI" -> "Letra / Indeclinável"
                    second == "OI" || second == "UI" -> "Substantivo Indeclinável"
                    else -> "Substantivo"
                }
                fields.add("Classe Gramatical" to nounLabel)
                tags.add(nounLabel)
                if (second !in setOf("PRI", "LI", "OI", "UI")) {
                    decodeGreekCaseNumberGenderStructured(second, tags, fields)
                } else {
                    fields.add("Flexão" to "Forma Indeclinável")
                    tags.add("Indeclinável")
                }
            }
            "A" -> {
                val second = parts.getOrNull(1).orEmpty()
                val tail = parts.getOrNull(2).orEmpty()
                val adjLabel = when {
                    second == "NUI" -> "Numeral Indeclinável"
                    tail == "C" -> "Adjetivo Comparativo"
                    tail == "S" -> "Adjetivo Superlativo"
                    else -> "Adjetivo"
                }
                fields.add("Classe Gramatical" to adjLabel)
                tags.add(adjLabel)
                if (second != "NUI") {
                    decodeGreekCaseNumberGenderStructured(second, tags, fields)
                }
            }
            "T" -> {
                fields.add("Classe Gramatical" to "Artigo Definido")
                tags.add("Artigo Definido")
                decodeGreekCaseNumberGenderStructured(parts.getOrNull(1).orEmpty(), tags, fields)
            }
            "PREP" -> {
                fields.add("Classe Gramatical" to "Preposição")
                tags.add("Preposição")
                tip = "No grego Koiné, o caso gramatical (Genitivo, Dativo ou Acusativo) do termo regido define a nuance exata da preposição."
            }
            "CONJ" -> {
                val sub = when (parts.getOrNull(1)) {
                    "N" -> "Conjunção Negativa"
                    else -> "Conjunção"
                }
                fields.add("Classe Gramatical" to sub)
                tags.add(sub)
            }
            "COND" -> {
                fields.add("Classe Gramatical" to "Conjunção Condicional")
                tags.add("Conjunção Condicional")
                tip = "Introduz uma oração condicional ('se', 'caso'), indicando o grau de probabilidade ou realidade na argumentação bíblica."
            }
            "ADV" -> {
                val advLabel = when (parts.getOrNull(1)) {
                    "N" -> "Advérbio Negativo"
                    "I" -> "Advérbio Interrogativo"
                    "C" -> "Advérbio Comparativo"
                    "S" -> "Advérbio Superlativo"
                    "K" -> "Advérbio Correlativo"
                    else -> "Advérbio"
                }
                fields.add("Classe Gramatical" to advLabel)
                tags.add(advLabel)
            }
            "PRT" -> {
                val prtLabel = when (parts.getOrNull(1)) {
                    "N" -> "Partícula Negativa"
                    "I" -> "Partícula Interrogativa"
                    else -> "Partícula"
                }
                fields.add("Classe Gramatical" to prtLabel)
                tags.add(prtLabel)
            }
            "INJ" -> {
                fields.add("Classe Gramatical" to "Interjeição")
                tags.add("Interjeição")
                tip = "Exclamação de ênfase, lamento, aclamação ou chamada solene no texto grego."
            }
            "P", "R", "D", "C", "F", "S", "K", "I", "X", "Q" -> {
                val pronLabel = when (pos) {
                    "P" -> "Pronome Pessoal"
                    "R" -> "Pronome Relativo"
                    "D" -> "Pronome Demonstrativo"
                    "C" -> "Pronome Recíproco ('uns aos outros')"
                    "F" -> "Pronome Reflexivo"
                    "S" -> "Pronome Possessivo"
                    "K" -> "Pronome Correlativo"
                    "I" -> "Pronome Interrogativo"
                    "Q" -> "Pronome Correlativo / Interrogativo"
                    "X" -> "Pronome Indefinido"
                    else -> "Pronome"
                }
                fields.add("Classe Gramatical" to pronLabel)
                tags.add(pronLabel.substringBefore(" ("))
                decodeGreekCaseNumberGenderStructured(parts.getOrNull(1).orEmpty(), tags, fields)
            }
            else -> {
                fields.add("Classe Gramatical" to "Forma Lexical ($primaryClean)")
                tags.add(primaryClean)
            }
        }

        // Annotate compound / crasis elements cleanly (e.g. "+ G2532=CONJ")
        if (compoundChunks.size > 1) {
            val extraDescriptions = compoundChunks.drop(1).mapNotNull { chunk ->
                val morphPart = chunk.substringAfter('=', chunk).trim()
                shortPosLabel(morphPart) ?: morphPart.takeIf { it.isNotEmpty() }
            }
            if (extraDescriptions.isNotEmpty()) {
                val combined = extraDescriptions.joinToString(" + ")
                fields.add("Forma Composta (Crase)" to "+ $combined")
                tags.add("Crase (+$combined)")
                tip = "Forma contraída (crase) no grego Koiné, unindo dois elementos gramaticais em uma única palavra."
            }
        }

        return MorphologyAnalysis(
            code = code.trim(),
            language = "Grego Koiné",
            summary = tags.distinct().joinToString(" · "),
            tags = tags.distinct(),
            exegeticalTip = tip,
            structuredFields = fields
        )
    }

    private fun decodeGreekCaseNumberGenderStructured(
        cng: String,
        tags: MutableList<String>,
        fields: MutableList<Pair<String, String>>
    ) {
        if (cng.isEmpty()) return
        // Handle optional person digit prefix e.g. "1NS" or "2GP"
        val startIdx = if (cng[0].isDigit()) {
            fields.add("Pessoa Gramatical" to "${cng[0]}ª Pessoa")
            tags.add("${cng[0]}ª Pessoa")
            1
        } else {
            0
        }

        val caseChar = cng.getOrNull(startIdx)
        val numChar = cng.getOrNull(startIdx + 1)
        val genChar = cng.getOrNull(startIdx + 2)

        val caseLabel = when (caseChar) {
            'N' -> "Nominativo (Sujeito ou Predicativo)"
            'G' -> "Genitivo (Posse, Origem ou Fonte)"
            'D' -> "Dativo (Objeto Indireto, Meio ou Locativo)"
            'A' -> "Acusativo (Objeto Direto ou Extensão)"
            'V' -> "Vocativo (Chamamento Direto)"
            else -> null
        }
        if (caseLabel != null) {
            fields.add("Caso e Função Sintática" to caseLabel)
            tags.add(caseLabel.substringBefore(" ("))
        }

        val numGender = buildList {
            when (numChar) {
                'S' -> {
                    add("Singular")
                    tags.add("Singular")
                }
                'P' -> {
                    add("Plural")
                    tags.add("Plural")
                }
            }
            when (genChar) {
                'M' -> {
                    add("Masculino")
                    tags.add("Masculino")
                }
                'F' -> {
                    add("Feminino")
                    tags.add("Feminino")
                }
                'N' -> {
                    add("Neutro")
                    tags.add("Neutro")
                }
            }
        }
        if (numGender.isNotEmpty()) {
            fields.add("Número e Gênero" to numGender.joinToString(" · "))
        }
    }
}
