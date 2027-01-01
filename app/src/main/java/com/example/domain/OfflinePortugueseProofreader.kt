package com.example.domain

import java.util.Locale

data class ProofreadResult(
    val text: String,
    val totalFixes: Int,
    val summary: List<String>
)

/**
 * Revisor determinístico e 100% offline para português do Brasil.
 * Corrige apenas formatação, pontuação, espaços, maiúsculas após ponto final,
 * grafia pré-2009 inequívoca e acentuação/digitação bíblica segura — sem jamais
 * inventar frases ou alterar o sentido teológico do autor.
 */
object OfflinePortugueseProofreader {

    private val multiSpaceRegex = Regex("""[ \t]{2,}""")
    private val spaceBeforePunctRegex = Regex("""[ \t]+([,.;:!?])""")
    private val spaceInsideOpenRegex = Regex("""([(\[“‘])[ \t]+""")
    private val spaceInsideCloseRegex = Regex("""[ \t]+([)\]”’])""")
    private val doubledPunctRegex = Regex("""([,;:!?])\1+""")
    private val commaPeriodRegex = Regex(""",\.""")
    private val colonPeriodRegex = Regex(""":\.""")
    private val periodCommaRegex = Regex("""\.,(?![ \t]*\d)""")
    private val missingSpaceAfterPunctRegex = Regex("""([,;:!?])([A-Za-zÀ-ÿ])""")
    private val missingSpaceAfterPeriodRegex = Regex("""([a-zà-ÿ]{2,})\.([A-ZÀ-Ý][a-zà-ÿ])""")
    private val sentenceStartLowerRegex = Regex("""([.!?][ \t]+)([a-zà-ÿ])""")
    private val wordRegex = Regex("""(?<![\p{L}\d])\p{L}+(?![\p{L}\d])""")

    private val safeAbbreviations = setOf(
        "p.ex", "ex", "cf", "v", "vv", "cap", "caps", "sr", "sra", "dr", "dra",
        "prof", "pr", "a.c", "d.c", "etc", "obs", "lit", "fig", "gr", "hb", "heb"
    )

    private val pre2009AndCommonFixes: Map<String, String> = mapOf(
        // Ortografia pré-2009 inequívoca
        "idéia" to "ideia",
        "idéias" to "ideias",
        "assembléia" to "assembleia",
        "assembléias" to "assembleias",
        "européia" to "europeia",
        "européias" to "europeias",
        "estréia" to "estreia",
        "apóia" to "apoia",
        "apóiam" to "apoiam",
        "jóia" to "joia",
        "jóias" to "joias",
        "heróico" to "heroico",
        "heróicos" to "heroicos",
        "vôo" to "voo",
        "vôos" to "voos",
        "crêem" to "creem",
        "lêem" to "leem",
        "dêem" to "deem",
        "vêem" to "veem",
        "tranqüilo" to "tranquilo",
        "tranqüila" to "tranquila",
        "tranqüilos" to "tranquilos",
        "tranqüilas" to "tranquilas",
        "tranqüilidade" to "tranquilidade",
        "freqüente" to "frequente",
        "freqüentes" to "frequentes",
        "freqüentemente" to "frequentemente",
        "freqüência" to "frequência",
        "cinqüenta" to "cinquenta",
        "seqüência" to "sequência",
        "seqüências" to "sequências",
        "conseqüência" to "consequência",
        "conseqüências" to "consequências",
        "conseqüentemente" to "consequentemente",
        "iniqüidade" to "iniquidade",
        "iniqüidades" to "iniquidades",
        "eloqüente" to "eloquente",
        "antigüidade" to "antiguidade",
        "eqüidade" to "equidade",
        "ungüento" to "unguento",
        "pára" to "para",
        "pólo" to "polo",
        "galiléia" to "Galileia",
        "judéia" to "Judeia",
        "cesaréia" to "Cesareia",
        "arimatéia" to "Arimateia",
        "laodicéia" to "Laodiceia",
        "cencréia" to "Cencreia",
        "beréia" to "Bereia",
        "caldéia" to "Caldeia",
        "oséias" to "Oseias",
        "miquéias" to "Miqueias",
        "finéias" to "Fineias",
        // Acentos e grafias inequívocas de uso muito frequente em esboços/estudos
        "nao" to "não",
        "voce" to "você",
        "voces" to "vocês",
        "tambem" to "também",
        "entao" to "então",
        "porem" to "porém",
        "atraves" to "através",
        "apos" to "após",
        "ate" to "até",
        "ja" to "já",
        "biblia" to "Bíblia",
        "biblico" to "bíblico",
        "biblica" to "bíblica",
        "biblicos" to "bíblicos",
        "biblicas" to "bíblicas",
        "espirito" to "espírito",
        "oracao" to "oração",
        "oracoes" to "orações",
        "salvacao" to "salvação",
        "graca" to "graça",
        "coracao" to "coração",
        "coracoes" to "corações",
        "perdao" to "perdão",
        "bencao" to "bênção",
        "bencaos" to "bênçãos",
        "proposito" to "propósito",
        "propositos" to "propósitos",
        "decisao" to "decisão",
        "decisoes" to "decisões",
        "comunhao" to "comunhão",
        "missao" to "missão",
        "visao" to "visão",
        "atencao" to "atenção",
        "licao" to "lição",
        "licoes" to "lições",
        "aplicacao" to "aplicação",
        "aplicacoes" to "aplicações",
        "introducao" to "introdução",
        "conclusao" to "conclusão",
        "reflexao" to "reflexão",
        "reflexoes" to "reflexões",
        "exposicao" to "exposição",
        "ilustracao" to "ilustração",
        "ilustracoes" to "ilustrações",
        "historia" to "história",
        "familia" to "família",
        "familias" to "famílias",
        "justica" to "justiça",
        "alianca" to "aliança",
        "aliancas" to "alianças",
        "esperanca" to "esperança",
        "lembranca" to "lembrança",
        "confianca" to "confiança",
        "mudanca" to "mudança",
        "mudancas" to "mudanças",
        "paciencia" to "paciência",
        "obediencia" to "obediência",
        "presenca" to "presença",
        "gloria" to "glória",
        "misericordia" to "misericórdia",
        "vitoria" to "vitória",
        "ceu" to "céu",
        "ceus" to "céus",
        "unico" to "único",
        "unica" to "única",
        "ultimo" to "último",
        "ultima" to "última",
        "proximo" to "próximo",
        "proxima" to "próxima",
        "pratico" to "prático",
        "pratica" to "prática",
        "sermao" to "sermão",
        "sermoes" to "sermões",
        "esboco" to "esboço",
        "esbocos" to "esboços",
        "topico" to "tópico",
        "topicos" to "tópicos",
        "versiculo" to "versículo",
        "versiculos" to "versículos",
        "capitulo" to "capítulo",
        "capitulos" to "capítulos",
        "referencia" to "referência",
        "referencias" to "referências",
        "genesis" to "Gênesis",
        "exodo" to "Êxodo",
        "levitico" to "Levítico",
        "numeros" to "Números",
        "deuteronomio" to "Deuteronômio",
        "josue" to "Josué",
        "juizes" to "Juízes",
        "isaias" to "Isaías",
        "joao" to "João",
        "galatas" to "Gálatas",
        "efesios" to "Efésios",
        "corintios" to "Coríntios",
        "cronicas" to "Crônicas",
        "proverbios" to "Provérbios",
        "pecamos" to "peçamos",
        "exessivo" to "excessivo",
        "neccessario" to "necessário",
        "necessario" to "necessário",
        "possivel" to "possível",
        "impossivel" to "impossível",
        "tamben" to "também",
        "nimguem" to "ninguém",
        "ninguem" to "ninguém",
        "alguem" to "alguém",
        "fe" to "fé",
        "dificil" to "difícil",
        "dificeis" to "difíceis",
        "facil" to "fácil",
        "faceis" to "fáceis",
        "saude" to "saúde",
        "questao" to "questão",
        "questoes" to "questões",
        "acao" to "ação",
        "acoes" to "ações",
        "revelacao" to "revelação",
        "transformacao" to "transformação",
        "adoracao" to "adoração",
        "redencao" to "redenção",
        "santificacao" to "santificação",
        "justificacao" to "justificação",
        "reconciliacao" to "reconciliação",
        "edificacao" to "edificação",
        "exortacao" to "exortação",
        "consolacao" to "consolação",
        "condicao" to "condição",
        "direcao" to "direção",
        "protecao" to "proteção",
        "provisao" to "provisão",
        "devocao" to "devoção",
        "compaixao" to "compaixão",
        "geracao" to "geração",
        "geracoes" to "gerações",
        "nacao" to "nação",
        "nacoes" to "nações",
        "irmao" to "irmão",
        "irmaos" to "irmãos",
        "pao" to "pão",
        "mao" to "mão",
        "maos" to "mãos",
        "unicos" to "únicos",
        "unicas" to "únicas",
        "ultimos" to "últimos",
        "ultimas" to "últimas",
        "proximos" to "próximos",
        "proximas" to "próximas",
        "praticos" to "práticos",
        "praticas" to "práticas",
        "espiritos" to "espíritos",
        "discipulo" to "discípulo",
        "discipulos" to "discípulos",
        "apostolo" to "apóstolo",
        "apostolos" to "apóstolos",
        "parabola" to "parábola",
        "parabolas" to "parábolas",
        "lagrima" to "lágrima",
        "lagrimas" to "lágrimas",
        "calice" to "cálice",
        "idolo" to "ídolo",
        "idolos" to "ídolos",
        "tribulacao" to "tribulação",
        "perseguicao" to "perseguição",
        "intercessao" to "intercessão",
        "evangelizacao" to "evangelização",
        "glorificacao" to "glorificação",
        "condenacao" to "condenação",
        "ressurreicao" to "ressurreição",
        "ascensao" to "ascensão",
        "multiplicacao" to "multiplicação",
        "santuario" to "santuário",
        "tabernaculo" to "tabernáculo",
        "sacrificio" to "sacrifício",
        "sacrificios" to "sacrifícios",
        "retidao" to "retidão",
        "sabado" to "sábado",
        "pascoa" to "Páscoa",
        "teologico" to "teológico",
        "teologica" to "teológica",
        "homiletica" to "homilética",
        "hermeneutica" to "hermeneutica".let { "hermenêutica" }
    )

    private val properForceCapital: Set<String> = setOf(
        "biblia", "galileia", "judeia", "cesareia", "arimateia", "laodiceia",
        "cencreia", "bereia", "caldeia", "oseias", "miqueias", "fineias",
        "genesis", "exodo", "levitico", "deuteronomio", "josue", "juizes",
        "isaias", "joao", "galatas", "efesios", "corintios", "cronicas",
        "proverbios", "galiléia", "judéia", "cesaréia", "arimatéia",
        "laodicéia", "cencréia", "beréia", "caldéia", "oséias", "miquéias", "finéias"
    )

    fun proofread(raw: String): ProofreadResult {
        if (raw.isBlank()) return ProofreadResult(raw, 0, emptyList())

        var spaceFixes = 0
        var punctFixes = 0
        var accentAndSpellFixes = 0
        var caseFixes = 0

        val outLines = raw.replace("\r\n", "\n").replace("\r", "\n").split("\n").map { rawLine ->
            if (rawLine.isBlank()) return@map ""
            var line = rawLine.trimEnd()

            // Spaces
            val collapsed = multiSpaceRegex.replace(line, " ")
            if (collapsed != line) { spaceFixes++; line = collapsed }

            val noSpBefore = spaceBeforePunctRegex.replace(line, "$1")
            if (noSpBefore != line) { spaceFixes++; line = noSpBefore }

            val noSpOpen = spaceInsideOpenRegex.replace(line, "$1")
            if (noSpOpen != line) { spaceFixes++; line = noSpOpen }

            val noSpClose = spaceInsideCloseRegex.replace(line, "$1")
            if (noSpClose != line) { spaceFixes++; line = noSpClose }

            // Punctuation glitches
            val dedupPunct = doubledPunctRegex.replace(line, "$1")
            if (dedupPunct != line) { punctFixes++; line = dedupPunct }

            val noCommaDot = commaPeriodRegex.replace(line, ".")
            if (noCommaDot != line) { punctFixes++; line = noCommaDot }

            val noColonDot = colonPeriodRegex.replace(line, ".")
            if (noColonDot != line) { punctFixes++; line = noColonDot }

            val noDotComma = periodCommaRegex.replace(line) { m ->
                val start = (m.range.first - 5).coerceAtLeast(0)
                val prefix = line.substring(start, m.range.first).lowercase(Locale.ROOT)
                if (safeAbbreviations.any { prefix.endsWith(it) } || prefix.endsWith("d.c") || prefix.endsWith("a.c")) {
                    m.value
                } else {
                    punctFixes++
                    "."
                }
            }
            line = noDotComma

            // Missing space after punctuation (avoid breaking verse refs like 3:16 or abbreviations like p.ex.)
            val spAfterPunct = missingSpaceAfterPunctRegex.replace(line) { m ->
                val punct = m.groupValues[1]
                val nextChar = m.groupValues[2]
                spaceFixes++
                "$punct $nextChar"
            }
            line = spAfterPunct

            val spAfterPeriod = missingSpaceAfterPeriodRegex.replace(line) { m ->
                val prev = m.groupValues[1].lowercase(Locale.ROOT)
                if (prev in safeAbbreviations || prev == "p" || prev == "ex" || prev == "d" || prev == "a") {
                    m.value
                } else {
                    spaceFixes++
                    "${m.groupValues[1]}. ${m.groupValues[2]}"
                }
            }
            line = spAfterPeriod

            // Safe dictionary fixes (accents, typos, pre-2009)
            line = wordRegex.replace(line) { m ->
                val orig = m.value
                val lower = orig.lowercase(Locale.ROOT)
                val repl = pre2009AndCommonFixes[lower] ?: return@replace orig
                if (orig == repl) return@replace orig
                val cased = when {
                    orig.length > 1 && orig.all { it.isUpperCase() } -> repl.uppercase(Locale.ROOT)
                    orig[0].isUpperCase() || lower in properForceCapital ->
                        repl.replaceFirstChar { it.titlecase(Locale.ROOT) }
                    else -> repl
                }
                if (cased != orig) {
                    accentAndSpellFixes++
                    cased
                } else {
                    orig
                }
            }

            // Lowercase right after sentence-ending punctuation
            line = sentenceStartLowerRegex.replace(line) { m ->
                val startIdx = (m.range.first - 5).coerceAtLeast(0)
                val prefix = line.substring(startIdx, m.range.first).lowercase(Locale.ROOT)
                if (safeAbbreviations.any { prefix.endsWith(it) }) {
                    m.value
                } else {
                    caseFixes++
                    m.groupValues[1] + m.groupValues[2].uppercase(Locale.ROOT)
                }
            }

            line
        }

        val total = spaceFixes + punctFixes + accentAndSpellFixes + caseFixes
        val summary = buildList {
            if (accentAndSpellFixes > 0) add("$accentAndSpellFixes acentuação/grafia")
            if (spaceFixes > 0) add("$spaceFixes espaçamento")
            if (punctFixes > 0) add("$punctFixes pontuação")
            if (caseFixes > 0) add("$caseFixes maiúsculas")
        }

        return ProofreadResult(
            text = outLines.joinToString("\n"),
            totalFixes = total,
            summary = summary
        )
    }
}
