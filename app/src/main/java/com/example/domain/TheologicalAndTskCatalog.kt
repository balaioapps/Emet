package com.example.domain

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.ChapterReadProgress
import com.example.data.model.CrossReference
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.model.VerseCommentary
import com.example.data.repository.EmetRepository
import java.util.Calendar
import java.util.Locale

data class TheologicalWordHighlight(
    val strongCode: String,
    val originalText: String,
    val transliteration: String,
    val termTitlePt: String,
    val glossPt: String = ""
)

data class TestamentConnectionLink(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val relationLabel: String,
    val summaryPt: String
)

data class StrongTheologicalSense(
    val title: String,
    val meaningSummary: String,
    val theologicalInsight: String,
    val applicationOrContext: String? = null,
    val relatedReferenceLabel: String? = null,
    val sourceLabel: String = "",
    val combinedTerms: List<TheologicalWordHighlight> = emptyList(),
    val testamentConnections: List<TestamentConnectionLink> = emptyList()
)

data class TheologicalReferenceLink(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val label: String,
    val previewPt: String
)

data class TheologicalDictionaryEntry(
    val id: String,
    val termPt: String,
    val category: String,
    val originalTerms: String,
    val strongCodes: List<String>,
    val summary: String,
    val biblicalTheology: String,
    val homileticalApplication: String,
    val keyPassages: List<TheologicalReferenceLink>
)

data class DailyVerseShowcase(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val referenceLabel: String,
    val defaultTextPt: String,
    val originalWord: String,
    val transliteration: String,
    val strongCode: String,
    val originalMeaning: String,
    val reflectionPt: String,
    val targetWordInText: String = ""
) {
    val effectiveTargetWord: String
        get() {
            if (targetWordInText.isNotBlank()) return targetWordInText
            val cleanVerseWords = defaultTextPt
                .replace(Regex("[.,;:!?—\"“«»()\\[\\]]"), " ")
                .split("\\s+".toRegex())
                .map { it.trim() }
                .filter { it.length >= 2 }

            // 1. Direct match with meaning words (e.g. "Luz" -> "luz")
            val meaningWords = originalMeaning
                .replace(Regex("[.,;:!?—()\\[\\]\"“«»]"), " ")
                .split("\\s+".toRegex())
                .map { it.trim().lowercase(Locale.ROOT) }
                .filter { it.length >= 3 }

            for (mw in meaningWords) {
                val match = cleanVerseWords.firstOrNull { it.equals(mw, ignoreCase = true) }
                if (match != null) return match
            }

            // Look for stem/prefix match (e.g. "criou" <-> "criar", "salvação" <-> "salvar")
            for (mw in meaningWords) {
                val stemM = mw.take(4)
                val match = cleanVerseWords.firstOrNull {
                    val cw = it.lowercase(Locale.ROOT)
                    (cw.length >= 4 && mw.length >= 4 && (cw.startsWith(stemM) || mw.startsWith(cw.take(4))))
                }
                if (match != null) return match
            }

            // 2. Specific fallback mapping for prominent Strong codes
            val codeMap = mapOf(
                "H0216" to "luz",
                "H3444" to "salvação",
                "H5027" to "profeta",
                "H6944" to "santo",
                "H2617" to "benignidade",
                "H7965" to "paz",
                "H0530" to "fidelidade",
                "H3068" to "Senhor",
                "H0430" to "Deus",
                "H430" to "Deus",
                "H3820" to "coração",
                "H5315" to "alma",
                "H7307" to "Espírito",
                "G0026" to "amor",
                "G4102" to "fé",
                "G5485" to "graça",
                "G1515" to "paz",
                "G4991" to "salvação",
                "G3056" to "Verbo",
                "G2222" to "vida",
                "G2198" to "vive",
                "G4151" to "Espírito",
                "G2962" to "Senhor",
                "G2316" to "Deus"
            )
            val mapped = codeMap[strongCode.trim().uppercase(Locale.ROOT)]
            if (mapped != null) {
                val found = cleanVerseWords.firstOrNull { it.equals(mapped, ignoreCase = true) || it.startsWith(mapped, ignoreCase = true) }
                if (found != null) return found
            }

            // 3. Fallback: match any verse word of length >= 4 appearing anywhere in originalMeaning
            for (vw in cleanVerseWords) {
                if (vw.length >= 4 && originalMeaning.contains(vw, ignoreCase = true)) {
                    return vw
                }
            }

            // 4. Fallback to first significant word
            return cleanVerseWords.firstOrNull { it.length >= 4 } ?: cleanVerseWords.firstOrNull() ?: ""
        }
}

data class BiblicalDivisionProgress(
    val divisionName: String,
    val bookRangeLabel: String,
    val completedChapters: Int,
    val totalChapters: Int
) {
    val fraction: Float
        get() = if (totalChapters > 0) (completedChapters.toFloat() / totalChapters).coerceIn(0f, 1f) else 0f
}

data class ReadingVisualStats(
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val chaptersReadToday: Int,
    val dailyGoalChapters: Int = 3,
    val totalChaptersRead: Int,
    val totalBibleChapters: Int = 1189,
    val completedBooksCount: Int,
    val totalBooksCount: Int = 66,
    val completedOtChapters: Int,
    val totalOtChapters: Int = 929,
    val completedNtChapters: Int,
    val totalNtChapters: Int = 260,
    val divisions: List<BiblicalDivisionProgress>
)

object TheologicalAndTskCatalog {

    val categories: List<String> = listOf(
        "Todos",
        "Doutrina & Deus",
        "Cristologia",
        "Salvação (Soteriologia)",
        "Espírito & Igreja",
        "Vida Cristã & Aliança",
        "Escatologia"
    )

    private val coreDictionaryEntries: List<TheologicalDictionaryEntry> = listOf(
        TheologicalDictionaryEntry(
            id = "graca_chesed_charis",
            termPt = "Graça e Benignidade (Chesed / Charis)",
            category = "Salvação (Soteriologia)",
            originalTerms = "חֶסֶד (Chesed) • χάρις (Charis)",
            strongCodes = listOf("H2617", "G5485"),
            summary = "O favor imerecido, leal e soberano de Deus em direção ao pecador, fundamentado no caráter fiel da Sua aliança e manifestado plenamente em Cristo Jesus.",
            biblicalTheology = "No Antigo Testamento, 'Chesed' (H2617) une amor leal, misericórdia pactuada e fidelidade inabalável de Yahweh ao Seu povo. No Novo Testamento, 'Charis' (G5485) expressa a dádiva gratuita da salvação e o poder capacitador de Deus para a santificação, contrapondo-se a qualquer mérito humano por obras.",
            homileticalApplication = "A graça não é apenas o perdão inicial na conversão, mas o ambiente diário onde o cristão permanece, serve e vence o pecado.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 1, 16, "João 1:16", "Porque todos nós temos recebido da sua plenitude e graça sobre graça."),
                TheologicalReferenceLink(49, 2, 8, "Efésios 2:8", "Porque pela graça sois salvos, mediante a fé; e isto não vem de vós; é dom de Deus."),
                TheologicalReferenceLink(25, 3, 22, "Lamentações 3:22", "As misericórdias do Senhor são a causa de não sermos consumidos."),
                TheologicalReferenceLink(56, 2, 11, "Tito 2:11", "Porquanto a graça de Deus se manifestou salvadora a todos os homens.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "verdade_emet_aletheia",
            termPt = "Verdade e Fidelidade (Emet / Aletheia)",
            category = "Doutrina & Deus",
            originalTerms = "אֱמֶת (Emet) • ἀλήθεια (Aletheia)",
            strongCodes = listOf("H0571", "G0225"),
            summary = "Aquilo que é firme, fidedigno, inabalável e correspondente à própria realidade do caráter e da Palavra de Deus.",
            biblicalTheology = "O termo hebraico 'Emet' (H0571, raiz Aman) denota firmeza, estabilidade e confiabilidade absoluta — Deus é Rocha que não falha. No grego, 'Aletheia' (G0225) significa a realidade revelada sem ocultação, personificada no próprio Cristo ('Eu sou o caminho, a verdade e a vida').",
            homileticalApplication = "Em uma época de relativismo, a Verdade bíblica não é apenas um conceito abstrato, mas uma Pessoa confiável sobre a qual edificamos a vida.",
            keyPassages = listOf(
                TheologicalReferenceLink(19, 119, 160, "Salmos 119:160", "A soma da tua palavra é a verdade, e cada uma das tuas justas ordenanças dura para sempre."),
                TheologicalReferenceLink(43, 14, 6, "João 14:6", "Respondeu-lhe Jesus: Eu sou o caminho, e a verdade, e a vida."),
                TheologicalReferenceLink(43, 8, 32, "João 8:32", "E conhecereis a verdade, e a verdade vos libertará."),
                TheologicalReferenceLink(43, 17, 17, "João 17:17", "Santifica-os na verdade; a tua palavra é a verdade.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "logos_verbo_divino",
            termPt = "Logos (O Verbo Eterno)",
            category = "Cristologia",
            originalTerms = "דָּבָר (Davar) • λόγος (Logos)",
            strongCodes = listOf("G3056", "H1697"),
            summary = "Cristo como a autoexpressão eterna, criadora e reveladora do Pai, preexistente antes da criação e encarnado na história.",
            biblicalTheology = "Enquanto a filosofia grega via o 'Logos' como uma razão cósmica impessoal, João (Jo 1:1-14) ancora o Logos no 'Davar Yahweh' (a Palavra criadora de Gênesis 1 e Salmo 33:6): o Verbo é eterno, distinto do Pai em pessoa, mas idêntico em essência divina ('e o Verbo era Deus'), que armou Seu tabernáculo entre nós.",
            homileticalApplication = "Jesus é a última e perfeita Palavra de Deus à humanidade: olhar para Cristo é contemplar a glória e o coração do Pai.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 1, 1, "João 1:1", "No princípio era o Verbo, e o Verbo estava com Deus, e o Verbo era Deus."),
                TheologicalReferenceLink(43, 1, 14, "João 1:14", "E o Verbo se fez carne e habitou entre nós, cheio de graça e de verdade."),
                TheologicalReferenceLink(58, 1, 2, "Hebreus 1:2", "Nestes últimos dias, nos falou pelo Filho, a quem constituiu herdeiro de todas as coisas."),
                TheologicalReferenceLink(66, 19, 13, "Apocalipse 19:13", "Está vestido com um manto tinto de sangue, e o seu nome se chama o Verbo de Deus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "justificacao_dikaiosis",
            termPt = "Justificação pela Fé (Tsedeq / Dikaiosis)",
            category = "Salvação (Soteriologia)",
            originalTerms = "צֶדֶק (Tsedeq) • δικαίωσις (Dikaiosis)",
            strongCodes = listOf("H6664", "G1344", "G1343"),
            summary = "O ato judicial e gracioso pelo qual Deus declara justo o pecador que crê em Cristo, imputando-lhe a justiça perfeita do Redentor.",
            biblicalTheology = "A justificação não significa tornar alguém internamente sem pecado de forma imediata (isso pertence ao processo da santificação), mas sim um veredito forense do Tribunal Divino: nossas culpas foram creditadas a Cristo na cruz, e a obediência justa de Cristo é creditada à nossa conta mediante a fé (Gn 15:6; Rm 3:21-28; 5:1).",
            homileticalApplication = "O cristão não trabalha para obter aceitação diante de Deus; ele serve com alegria porque já foi plenamente aceito e justificado em Cristo.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 5, 1, "Romanos 5:1", "Justificados, pois, mediante a fé, temos paz com Deus por meio de nosso Senhor Jesus Cristo."),
                TheologicalReferenceLink(45, 3, 24, "Romanos 3:24", "Sendo justificados gratuitamente, por sua graça, mediante a redenção que há em Cristo Jesus."),
                TheologicalReferenceLink(1, 15, 6, "Gênesis 15:6", "Ele creu no Senhor, e isso lhe foi imputado para justiça."),
                TheologicalReferenceLink(48, 2, 16, "Gálatas 2:16", "Sabendo, contudo, que o homem não é justificado por obras da lei, e sim mediante a fé em Cristo Jesus.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "alianca_berith_diatheke",
            termPt = "Aliança e Pacto (Berith / Diatheke)",
            category = "Vida Cristã & Aliança",
            originalTerms = "בְּרִית (Berith) • διαθήκη (Diatheke)",
            strongCodes = listOf("H1285", "G1242"),
            summary = "O compromisso solene e irrevogável estabelecido soberanamente por Deus para redimir, habitar e reinar com o Seu povo.",
            biblicalTheology = "A espinha dorsal das Escrituras é pactual: desde a aliança com Noé, Abraão, Moisés e Davi até a Nova Aliança profetizada em Jeremias 31:31-34 e inaugurada no sangue de Cristo. Na Nova Aliança, a Lei de Deus é gravada no coração pelo Espírito Santo.",
            homileticalApplication = "Nossa segurança espiritual não repousa na força da nossa promessa a Deus, mas na fidelidade do sangue da Nova Aliança de Cristo por nós.",
            keyPassages = listOf(
                TheologicalReferenceLink(24, 31, 33, "Jeremias 31:33", "Na mente, lhes imprimirei as minhas leis, também no coração lhes inscreverei; eu serei o seu Deus."),
                TheologicalReferenceLink(42, 22, 20, "Lucas 22:20", "Este é o cálice da nova aliança no meu sangue derramado em favor de vós."),
                TheologicalReferenceLink(58, 8, 6, "Hebreus 8:6", "Agora, com efeito, obteve Jesus ministério tanto mais excelente, quanto é também mediador de superior aliança."),
                TheologicalReferenceLink(1, 17, 7, "Gênesis 17:7", "Estabelecerei a minha aliança entre mim e ti e a tua descendência, por aliança perpétua.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "expiacao_propiciacao_kippur",
            termPt = "Expiação e Propiciação (Kafar / Hilasterion)",
            category = "Cristologia",
            originalTerms = "כָּפַר (Kafar) • ἱλαστήριον (Hilasterion)",
            strongCodes = listOf("H3722", "G2435", "G2434"),
            summary = "O sacrifício substitutivo que cobre e remove a culpa do pecado e satisfaz plenamente a santa justiça de Deus.",
            biblicalTheology = "No Dia da Expiação (Yom Kippur, Lv 16), o sangue era aspergido sobre o propiciatório ('Kapporet' / 'Hilasterion'). Paulo e João revelam que Cristo é o nosso verdadeiro Propiciatório: na cruz, a ira justa de Deus contra o pecado foi satisfeita e a comunhão foi restaurada.",
            homileticalApplication = "Onde antes havia o trono do julgamento, o sangue de Cristo abriu o trono da graça para nos achegarmos com confiança.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 3, 25, "Romanos 3:25", "A quem Deus propôs, no seu sangue, como propiciação, mediante a fé."),
                TheologicalReferenceLink(62, 2, 2, "1 João 2:2", "E ele é a propiciação pelos nossos pecados e não somente pelos nossos próprios, mas ainda pelos do mundo inteiro."),
                TheologicalReferenceLink(3, 17, 11, "Levítico 17:11", "Porque a vida da carne está no sangue. Eu vo-lo tenho dado sobre o altar, para fazer expiação."),
                TheologicalReferenceLink(23, 53, 5, "Isaías 53:5", "Mas ele foi traspassado pelas nossas transgressões e moído pelas nossas iniquidades.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "santificacao_qadosh_hagiasmos",
            termPt = "Santidade e Santificação (Qadosh / Hagiasmos)",
            category = "Vida Cristã & Aliança",
            originalTerms = "קָדוֹשׁ (Qadosh) • ἁγιασμός (Hagiasmos)",
            strongCodes = listOf("H6918", "G0038", "G0040"),
            summary = "Ser separado do pecado e consagrado exclusivamente a Deus, sendo transformado progressivamente à imagem moral de Cristo.",
            biblicalTheology = "A santificação possui três dimensões nas Escrituras: (1) Posicional — já fomos separados para Deus em Cristo (1Co 1:2); (2) Progressiva — somos diariamente renovados pelo Espírito e pela Palavra (2Co 3:18); e (3) Final — seremos glorificados sem mancha na vinda do Senhor (1Jo 3:2).",
            homileticalApplication = "Santidade não é isolamento do mundo, mas pertencer tão inteiramente a Deus que nossa vida reflete o caráter de Cristo no mundo.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 12, 14, "Hebreus 12:14", "Segui a paz com todos e a santificação, sem a qual ninguém verá o Senhor."),
                TheologicalReferenceLink(60, 1, 16, "1 Pedro 1:16", "Sede santos, porque eu sou santo."),
                TheologicalReferenceLink(52, 4, 3, "1 Tessalonicenses 4:3", "Pois esta é a vontade de Deus: a vossa santificação."),
                TheologicalReferenceLink(23, 6, 3, "Isaías 6:3", "Santo, santo, santo é o Senhor dos Exércitos; toda a terra está cheia da sua glória.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "reino_de_deus_basileia",
            termPt = "Reino de Deus (Malkuth / Basileia)",
            category = "Escatologia",
            originalTerms = "מַלְכוּת (Malkuth) • βασιλεία (Basileia)",
            strongCodes = listOf("H4438", "G0932"),
            summary = "O governo soberano, redentor e restaurador de Deus irrompendo na história através de Jesus o Messias e caminhando para sua consumação eterna.",
            biblicalTheology = "O Reino de Deus vive a tensão do 'já e ainda não': já foi inaugurado na primeira vinda de Cristo (expulsando trevas, perdoando pecados e formando o povo da Nova Aliança) e será consumado visivelmente em glória no retorno do Rei (Ap 11:15).",
            homileticalApplication = "Viver como cidadão do Reino hoje é submeter nossa família, vocação e ética ao senhorio presente de Cristo enquanto aguardamos Sua vinda.",
            keyPassages = listOf(
                TheologicalReferenceLink(40, 6, 33, "Mateus 6:33", "Buscai, pois, em primeiro lugar, o seu reino e a sua justiça, e todas estas coisas vos serão acrescentadas."),
                TheologicalReferenceLink(41, 1, 15, "Marcos 1:15", "O tempo está cumprido, e o reino de Deus está próximo; arrependei-vos e crede no evangelho."),
                TheologicalReferenceLink(45, 14, 17, "Romanos 14:17", "Porque o reino de Deus não é comida nem bebida, mas justiça, e paz, e alegria no Espírito Santo."),
                TheologicalReferenceLink(66, 11, 15, "Apocalipse 11:15", "O reino do mundo se tornou de nosso Senhor e do seu Cristo, e ele reinará pelos séculos dos séculos.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "arrependimento_shuv_metanoia",
            termPt = "Arrependimento e Conversão (Shuv / Metanoia)",
            category = "Salvação (Soteriologia)",
            originalTerms = "שׁוּב (Shuv) • μετάνοια (Metanoia)",
            strongCodes = listOf("H7725", "G3341", "G3340"),
            summary = "Mudança profunda de mente, coração e direção de vida: dar as costas ao pecado e à autonomia para voltar-se inteiramente para Deus.",
            biblicalTheology = "No hebraico, 'Shuv' (H7725) é um verbo de movimento: dar meia-volta na estrada e retornar ao Senhor da Aliança. No grego, 'Metanoia' (G3341) vai além do mero remorso emocional (2Co 7:10), produzindo transformação do entendimento, da afeição e da conduta.",
            homileticalApplication = "O remorso olha apenas para a dor da consequência; o verdadeiro arrependimento olha para a graça de Deus e muda de direção.",
            keyPassages = listOf(
                TheologicalReferenceLink(44, 3, 19, "Atos 3:19", "Arrependei-vos, pois, e convertei-vos para serem cancelados os vossos pecados."),
                TheologicalReferenceLink(47, 7, 10, "2 Coríntios 7:10", "Porque a tristeza segundo Deus produz arrependimento para a salvação, que a ninguém traz pesar."),
                TheologicalReferenceLink(14, 7, 14, "2 Crônicas 7:14", "Se o meu povo, que se chama pelo meu nome, se humilhar, e orar, e me buscar, e se converter dos seus maus caminhos..."),
                TheologicalReferenceLink(23, 55, 7, "Isaías 55:7", "Deixe o perverso o seu caminho, o iníquo, os seus pensamentos; converta-se ao Senhor, que se compadecerá dele.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "espirito_santo_ruach_pneuma",
            termPt = "Espírito Santo e Consolador (Ruach / Pneuma / Parakletos)",
            category = "Espírito & Igreja",
            originalTerms = "רוּחַ (Ruach) • πνεῦμα (Pneuma) • παράκλητος (Parakletos)",
            strongCodes = listOf("H7307", "G4151", "G3875"),
            summary = "A Terceira Pessoa da Trindade que regenera, habita, sela, ilumina as Escrituras, distribui dons e produz o caráter de Cristo na Igreja.",
            biblicalTheology = "Desde o pairar criador sobre as águas (Gn 1:2) até o derramamento escatológico prometido em Joel 2 e cumprido em Atos 2, o Espírito Santo ('Parakletos' — Advogado e Auxiliador ao nosso lado) glorifica a Cristo e habita em cada crente como penhor da nossa herança.",
            homileticalApplication = "Não estudamos nem pregamos a Palavra apenas com técnica intelectual; dependemos da iluminação viva do mesmo Espírito que inspirou as Escrituras.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 14, 26, "João 14:26", "Mas o Consolador, o Espírito Santo, a quem o Pai enviará em meu nome, esse vos ensinará todas as coisas."),
                TheologicalReferenceLink(44, 1, 8, "Atos 1:8", "Mas recebereis poder, ao descer sobre vós o Espírito Santo, e sereis minhas testemunhas."),
                TheologicalReferenceLink(45, 8, 26, "Romanos 8:26", "Também o Espírito, semelhantemente, nos assiste em nossa fraqueza; porque não sabemos orar como convém."),
                TheologicalReferenceLink(48, 5, 22, "Gálatas 5:22", "Mas o fruto do Espírito é: amor, alegria, paz, longanimidade, benignidade, bondade, fidelidade.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "redencao_geulah_apolutrosis",
            termPt = "Redenção e Resgate (Gaal / Apolutrosis)",
            category = "Salvação (Soteriologia)",
            originalTerms = "גָּאַל (Gaal) • ἀπολύτρωσις (Apolutrosis)",
            strongCodes = listOf("H1350", "G0629", "G3083"),
            summary = "A libertação definitiva de um cativo mediante o pagamento integral de um preço de resgate pelo Parente Remidor.",
            biblicalTheology = "No Antigo Testamento, o 'Goel' (Parente Remidor, como em Rute e no Êxodo) assumia a dívida do familiar empobrecido ou escravizado. No Novo Testamento, Cristo se faz nosso irmão na encarnação para pagar com Seu próprio sangue o preço da nossa alforria espiritual (Mc 10:45; Ef 1:7).",
            homileticalApplication = "Em Cristo fomos comprados por bom preço: não somos mais escravos da culpa nem do medo, mas filhos libertos para glorificar ao Pai.",
            keyPassages = listOf(
                TheologicalReferenceLink(49, 1, 7, "Efésios 1:7", "No qual temos a redenção, pelo seu sangue, a remissão dos pecados, segundo a riqueza da sua graça."),
                TheologicalReferenceLink(41, 10, 45, "Marcos 10:45", "Pois o próprio Filho do Homem não veio para ser servido, mas para servir e dar a sua vida em resgate por muitos."),
                TheologicalReferenceLink(18, 19, 25, "Jó 19:25", "Porque eu sei que o meu Redentor vive e por fim se levantará sobre a terra."),
                TheologicalReferenceLink(60, 1, 18, "1 Pedro 1:18", "Sabendo que não foi mediante coisas corruptíveis, como prata ou ouro, que fostes resgatados...")
            )
        ),
        TheologicalDictionaryEntry(
            id = "parousia_segunda_vinda",
            termPt = "Segunda Vinda e Esperança Bendita (Parousia / Epiphaneia)",
            category = "Escatologia",
            originalTerms = "παρουσία (Parousia) • ἐπιφάνεια (Epiphaneia)",
            strongCodes = listOf("G3952", "G2015"),
            summary = "O retorno pessoal, visível e glorioso do Senhor Jesus Cristo para ressuscitar os mortos, julgar com justiça e consumar novos céus e nova terra.",
            biblicalTheology = "'Parousia' (G3952) designava a chegada oficial de um rei ou imperador a uma província. A esperança cristã não termina em uma alma desencarnada, mas na ressurreição do corpo e na renovação de toda a criação sob a presença manifesta ('Epiphaneia') do Cordeiro.",
            homileticalApplication = "A certeza do retorno de Cristo é o maior combustível para a perseverança no sofrimento, a pureza de vida e a urgência missionária.",
            keyPassages = listOf(
                TheologicalReferenceLink(56, 2, 13, "Tito 2:13", "Aguardando a bendita esperança e a manifestação da glória do nosso grande Deus e Salvador Cristo Jesus."),
                TheologicalReferenceLink(52, 4, 16, "1 Tessalonicenses 4:16", "Porquanto o Senhor mesmo, dada a sua palavra de ordem, descerá dos céus, e os mortos em Cristo ressuscitarão primeiro."),
                TheologicalReferenceLink(66, 21, 3, "Apocalipse 21:3", "Eis o tabernáculo de Deus com os homens. Deus habitará com eles, e eles serão povos de Deus."),
                TheologicalReferenceLink(44, 1, 11, "Atos 1:11", "Esse Jesus, que dentre vós foi assunto ao céu, virá do modo como o vistes subir.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "fe_emunah_pistis",
            termPt = "Fé e Fidelidade Confiança (Emunah / Pistis)",
            category = "Salvação (Soteriologia)",
            originalTerms = "אֱמוּנָה (Emunah) • πίστις (Pistis)",
            strongCodes = listOf("H0530", "H0539", "G4102", "G4100"),
            summary = "Confiança firme e entrega pessoal no caráter fiel de Deus e na obra consumada de Jesus Cristo — o instrumento pelo qual recebemos a justificação.",
            biblicalTheology = "Na Escritura, fé nunca é credulidade vazia: 'Emunah' (H0530) vem da raiz 'Aman' (ser firme, sustentado nos braços de Deus). No Novo Testamento, 'Pistis' (G4102) liga o pecador diretamente a Cristo ('crer em' = confiar e descansar nEle), produzindo obediência viva pelo amor.",
            homileticalApplication = "O valor da fé não está na força psicológica de quem crê, mas na fidelidade absoluta de Cristo, o Objeto da fé.",
            keyPassages = listOf(
                TheologicalReferenceLink(58, 11, 1, "Hebreus 11:1", "Ora, a fé é a certeza de coisas que se esperam, a convicção de fatos que se não veem."),
                TheologicalReferenceLink(35, 2, 4, "Habacuque 2:4", "Mas o justo viverá pela sua fé."),
                TheologicalReferenceLink(45, 10, 17, "Romanos 10:17", "E, assim, a fé vem pela pregação, e a pregação, pela palavra de Cristo.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "amor_ahavah_agape",
            termPt = "Amor Pactual e Sacrificial (Ahavah / Agape)",
            category = "Doutrina & Deus",
            originalTerms = "אַהֲבָה (Ahavah) • ἀγάπη (Agape)",
            strongCodes = listOf("H0157", "H0160", "G0026", "G0025"),
            summary = "O amor voluntário, sacrificial e incondicional que tem origem na própria essência de Deus e se revelou plenamente na entrega de Seu Filho na cruz.",
            biblicalTheology = "Diferente de mero afeto passageiro, 'Agape' (G0026) descreve a decisão soberana de buscar o bem supremo do amado mesmo quando este não merece (Rm 5:8). No AT, 'Ahavah' (H0160) expressa a eleição amorosa de Deus pelo Seu povo, refletida no mandamento supremo de amar a Deus e ao próximo.",
            homileticalApplication = "Amamos porque Ele nos amou primeiro: a cruz define o padrão real do amor cristão no lar, na igreja e diante dos inimigos.",
            keyPassages = listOf(
                TheologicalReferenceLink(43, 3, 16, "João 3:16", "Porque Deus amou o mundo de tal maneira que deu o seu Filho unigênito..."),
                TheologicalReferenceLink(62, 4, 8, "1 João 4:8", "Aquele que não ama não conhece a Deus, pois Deus é amor."),
                TheologicalReferenceLink(46, 13, 4, "1 Coríntios 13:4", "O amor é paciente, é benigno; o amor não arde em ciúmes, não se ufana.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "paz_shalom_eirene",
            termPt = "Paz e Integridade Restaurada (Shalom / Eirene)",
            category = "Vida Cristã & Aliança",
            originalTerms = "שָׁלוֹם (Shalom) • εἰρήνη (Eirene)",
            strongCodes = listOf("H7965", "G1515"),
            summary = "Reconciliação plena com Deus e restauração integral da criação — muito mais do que ausência de guerra, é bem-estar completo sob a bênção divina.",
            biblicalTheology = "'Shalom' (H7965) indica plenitude, harmonia e saúde espiritual diante do Criador. No Novo Testamento, 'Eirene' (G1515) é fruto direto da cruz ('fez a paz pelo sangue da sua cruz', Cl 1:20), encerrando a hostilidade do pecado e guardando o coração do crente.",
            homileticalApplication = "Antes de termos paz interior nas circunstâncias, Cristo conquistou nossa paz objetiva com Deus.",
            keyPassages = listOf(
                TheologicalReferenceLink(45, 5, 1, "Romanos 5:1", "Temos paz com Deus por meio de nosso Senhor Jesus Cristo."),
                TheologicalReferenceLink(43, 14, 27, "João 14:27", "Deixo-vos a paz, a minha paz vos dou; não vo-la dou como a dá o mundo."),
                TheologicalReferenceLink(50, 4, 7, "Filipenses 4:7", "E a paz de Deus, que excede todo o entendimento, guardará o vosso coração.")
            )
        ),
        TheologicalDictionaryEntry(
            id = "salvacao_yeshuah_soteria",
            termPt = "Salvação e Livramento (Yeshuah / Soteria)",
            category = "Salvação (Soteriologia)",
            originalTerms = "יְשׁוּעָה (Yeshuah) • σωτηρία (Soteria)",
            strongCodes = listOf("H3444", "H3467", "G4991", "G4982"),
            summary = "O livramento completo operado por Deus que resgata o ser humano da condenação, do domínio do pecado e da morte, conduzindo-o à vida eterna.",
            biblicalTheology = "Da raiz hebraica 'Yasha' (livrar, ampliar o espaço do oprimido) deriva o próprio nome Jesus ('Yeshua' — o Senhor salva). 'Soteria' (G4991) engloba o livramento passado (justificação), presente (santificação) e futuro (glorificação na vinda de Cristo).",
            homileticalApplication = "A salvação pertence integralmente ao Senhor: não somos co-autores do nosso resgate, mas recebedores gratos de Sua obra perfeita.",
            keyPassages = listOf(
                TheologicalReferenceLink(44, 4, 12, "Atos 4:12", "E não há salvação em nenhum outro; porque abaixo do céu não existe nenhum outro nome."),
                TheologicalReferenceLink(19, 3, 8, "Salmos 3:8", "Do Senhor é a salvação, e sobre o teu povo, a tua bênção."),
                TheologicalReferenceLink(49, 2, 8, "Efésios 2:8", "Porque pela graça sois salvos, mediante a fé.")
            )
        )
    )

    val dictionaryEntries: List<TheologicalDictionaryEntry> =
        coreDictionaryEntries +
            ExpandedTheologicalCatalog.extraDictionaryEntries +
            SupplementaryTheologicalCatalog.entries

    fun searchDictionary(query: String, categoryFilter: String = "Todos"): List<TheologicalDictionaryEntry> {
        val base = if (categoryFilter == "Todos") {
            dictionaryEntries
        } else {
            dictionaryEntries.filter { it.category.equals(categoryFilter, ignoreCase = true) }
        }
        val trimmed = query.trim().lowercase(Locale.ROOT)
        if (trimmed.isBlank()) return base
        return base.filter { entry ->
            entry.termPt.lowercase(Locale.ROOT).contains(trimmed) ||
                entry.originalTerms.lowercase(Locale.ROOT).contains(trimmed) ||
                entry.summary.lowercase(Locale.ROOT).contains(trimmed) ||
                entry.biblicalTheology.lowercase(Locale.ROOT).contains(trimmed) ||
                entry.strongCodes.any { it.lowercase(Locale.ROOT).contains(trimmed) } ||
                entry.keyPassages.any { it.label.lowercase(Locale.ROOT).contains(trimmed) }
        }
    }

    /**
     * Resolves rich clickable TSK Cross-References for any verse.
     * Combines database cross-references with intelligent canonical & thematic parallels
     * so every single verse studied has clickable parallel passages with preview text.
     */
    fun resolveTskCrossReferencesForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int,
        verseText: String,
        dbCrossRefs: List<CrossReference>
    ): List<CrossReference> {
        val combined = mutableListOf<CrossReference>()
        val existingTargets = mutableSetOf("$bookId:$chapter:$verse")

        // 1. Citações diretas AT ↔ NT e paralelos sinóticos reais (prioridade máxima)
        for (cit in BiblicalCitationsCatalog.findCitationsForVerse(bookId, chapter, verse)) {
            val key = "${cit.toBookId}:${cit.toChapter}:${cit.toVerse}"
            if (existingTargets.add(key)) {
                combined.add(cit)
            }
        }

        // 2. Referências cruzadas reais vindas do banco local / módulos baixados
        for (ref in dbCrossRefs) {
            val key = "${ref.toBookId}:${ref.toChapter}:${ref.toVerse}"
            if (existingTargets.add(key)) {
                combined.add(ref)
            }
        }

        fun addCandidate(toBook: Int, toCh: Int, toV: Int, category: String, note: String) {
            val key = "$toBook:$toCh:$toV"
            if (existingTargets.add(key)) {
                combined.add(
                    CrossReference(
                        id = -(combined.size + 1L),
                        fromBookId = bookId,
                        fromChapter = chapter,
                        fromVerse = verse,
                        toBookId = toBook,
                        toChapter = toCh,
                        toVerse = toV,
                        category = category,
                        note = note
                    )
                )
            }
        }

        val lower = verseText.lowercase(Locale.ROOT)

        // Keyword-driven TSK thematic connections
        if (lower.contains("princípio") || lower.contains("verbo") || lower.contains("criou") || (bookId == 1 && chapter == 1)) {
            addCandidate(1, 1, 1, "TSK • Criação & Origem", "No princípio, criou Deus os céus e a terra — paralelo inaugural da criação pela Palavra.")
            addCandidate(43, 1, 1, "TSK • Cristologia do Logos", "No princípio era o Verbo, e o Verbo estava com Deus, e o Verbo era Deus.")
            addCandidate(51, 1, 16, "TSK • Supremacia de Cristo", "Pois, nele, foram criadas todas as coisas, nos céus e sobre a terra... tudo foi criado por meio dele e para ele.")
            addCandidate(58, 1, 2, "TSK • Revelação Final", "Nestes últimos dias, nos falou pelo Filho, por quem também fez o universo.")
        }
        if (lower.contains("graça") || lower.contains("misericórdia") || lower.contains("benignidade") || lower.contains("amor")) {
            addCandidate(49, 2, 8, "TSK • Graça Salvadora", "Porque pela graça sois salvos, mediante a fé; e isto não vem de vós; é dom de Deus.")
            addCandidate(43, 3, 16, "TSK • Amor Redentor", "Porque Deus amou ao mundo de tal maneira que deu o seu Filho unigênito, para que todo o que nele crê não pereça.")
            addCandidate(45, 5, 8, "TSK • Prova do Amor Divino", "Mas Deus prova o seu próprio amor para conosco pelo fato de ter Cristo morrido por nós, sendo nós ainda pecadores.")
            addCandidate(25, 3, 22, "TSK • Fidelidade Pactual (Chesed)", "As misericórdias do Senhor são a causa de não sermos consumidos, porque as suas misericórdias não têm fim.")
        }
        if (lower.contains("fé") || lower.contains("crê") || lower.contains("crer") || lower.contains("justiça") || lower.contains("justo")) {
            addCandidate(45, 1, 17, "TSK • Justiça pela Fé", "Visto que a justiça de Deus se revela no evangelho, de fé em fé, como está escrito: O justo viverá por fé.")
            addCandidate(35, 2, 4, "TSK • Raiz Profética", "Eis o soberbo! Sua alma não é reta nele; mas o justo viverá pela sua fé.")
            addCandidate(58, 11, 1, "TSK • Natureza da Fé", "Ora, a fé é a certeza de coisas que se esperam, a convicção de fatos que se não veem.")
            addCandidate(45, 5, 1, "TSK • Paz com Deus", "Justificados, pois, mediante a fé, temos paz com Deus por meio de nosso Senhor Jesus Cristo.")
        }
        if (lower.contains("espírito") || lower.contains("consolador") || lower.contains("poder") || lower.contains("santo")) {
            addCandidate(44, 1, 8, "TSK • Poder do Espírito", "Mas recebereis poder, ao descer sobre vós o Espírito Santo, e sereis minhas testemunhas.")
            addCandidate(45, 8, 14, "TSK • Filiação pelo Espírito", "Pois todos os que são guiados pelo Espírito de Deus são filhos de Deus.")
            addCandidate(26, 36, 26, "TSK • Promessa da Nova Aliança", "Dar-vos-ei coração novo e porei dentro de vós espírito novo; tirarei de vós o coração de pedra.")
        }
        if (lower.contains("palavra") || lower.contains("lei") || lower.contains("mandamento") || lower.contains("verdade")) {
            addCandidate(19, 119, 105, "TSK • Autoridade das Escrituras", "Lâmpada para os meus pés é a tua palavra e, luz para os meus caminhos.")
            addCandidate(55, 3, 16, "TSK • Inspiração Divina (Theopneustos)", "Toda a Escritura é inspirada por Deus e útil para o ensino, para a repreensão, para a correção.")
            addCandidate(58, 4, 12, "TSK • Eficácia da Palavra", "Porque a palavra de Deus é viva, e eficaz, e mais cortante do que qualquer espada de dois gumes.")
        }
        if (lower.contains("pastor") || lower.contains("ovelha") || lower.contains("descanso") || lower.contains("paz")) {
            addCandidate(19, 23, 1, "TSK • O Pastor Divino", "O Senhor é o meu pastor; nada me faltará. Ele me faz repousar em pastos verdejantes.")
            addCandidate(43, 10, 11, "TSK • O Bom Pastor", "Eu sou o bom pastor. O bom pastor dá a vida pelas ovelhas.")
            addCandidate(40, 11, 28, "TSK • Descanso para a Alma", "Vinde a mim, todos os que estais cansados e sobrecarregados, e eu vos aliviarei.")
        }

        // Canonical book-division TSK fallbacks so every single verse has at least 3 clickable cross-references
        if (combined.size < 3) {
            when (bookId) {
                in 1..5 -> {
                    addCandidate(5, 6, 4, "TSK • Shemá & Aliança", "Ouve, ó Israel, o Senhor, nosso Deus, é o único Senhor.")
                    addCandidate(58, 3, 5, "TSK • Cumprimento em Cristo", "Moisés foi fiel, em toda a casa de Deus, como servo, para testemunho das coisas que haviam de ser anunciadas.")
                    addCandidate(42, 24, 27, "TSK • Hermenêutica Cristocêntrica", "E, começando por Moisés, discorrendo por todos os Profetas, expunha-lhes o que a seu respeito constava em todas as Escrituras.")
                }
                in 6..17 -> {
                    addCandidate(6, 1, 8, "TSK • Meditação na Lei", "Não cesses de falar deste Livro da Lei; antes, medita nele dia e noite, para que tenhas cuidado de fazer segundo tudo quanto nele está escrito.")
                    addCandidate(10, 7, 16, "TSK • Aliança Davídica", "Porém a tua casa e o teu reino serão firmados para sempre diante de ti; o teu trono será estabelecido para sempre.")
                    addCandidate(45, 15, 4, "TSK • Ensino Pedagógico do AT", "Pois tudo quanto, outrora, foi escrito para o nosso ensino foi escrito, a fim de que, pela paciência e pela consolação das Escrituras, tenhamos esperança.")
                }
                in 18..22 -> {
                    addCandidate(19, 1, 2, "TSK • Sabedoria & Devoção", "Antes, o seu prazer está na lei do Senhor, e na sua lei medita de dia e de noite.")
                    addCandidate(20, 3, 5, "TSK • Confiança Soberana", "Confia no Senhor de todo o teu coração e não te estribes no teu próprio entendimento.")
                    addCandidate(45, 8, 28, "TSK • Providência Divina", "Sabemos que todas as coisas cooperam para o bem daqueles que amam a Deus.")
                }
                in 23..39 -> {
                    addCandidate(23, 53, 5, "TSK • O Servo Sofredor", "Mas ele foi traspassado pelas nossas transgressões e moído pelas nossas iniquidades; o castigo que nos traz a paz estava sobre ele.")
                    addCandidate(24, 31, 31, "TSK • Promessa da Nova Aliança", "Eis aí vêm dias, diz o Senhor, em que firmarei nova aliança com a casa de Israel e com a casa de Judá.")
                    addCandidate(60, 1, 10, "TSK • Investigação dos Profetas", "Foi a respeito desta salvação que os profetas indagaram e inquiriram, os quais profetizaram acerca da graça a vós outros destinada.")
                }
                in 40..44 -> {
                    addCandidate(43, 20, 31, "TSK • Propósito dos Evangelhos", "Estes, porém, foram registrados para que creiais que Jesus é o Cristo, o Filho de Deus, e para que, crendo, tenhais vida em seu nome.")
                    addCandidate(23, 9, 6, "TSK • Raiz Messiânica", "Porque um menino nos nasceu, um filho se nos deu; o governo está sobre os seus ombros.")
                    addCandidate(50, 2, 8, "TSK • Humilhação e Exaltação", "A si mesmo se humilhou, tornando-se obediente até à morte e morte de cruz.")
                }
                else -> {
                    addCandidate(45, 11, 36, "TSK • Doxologia Apostólica", "Porque dele, e por meio dele, e para ele são todas as coisas. A ele, pois, a glória eternamente. Amém!")
                    addCandidate(49, 1, 3, "TSK • Bênçãos Espirituais em Cristo", "Bendito o Deus e Pai de nosso Senhor Jesus Cristo, que nos tem abençoado com toda sorte de bênção espiritual.")
                    addCandidate(66, 22, 20, "TSK • Consumação Escatológica", "Aquele que dá testemunho destas coisas diz: Certamente, venho sem demora. Amém! Vem, Senhor Jesus!")
                }
            }
        }

        return combined.take(8)
    }

    private val curatedDailyVerses = listOf(
        DailyVerseShowcase(
            bookId = 43, chapter = 1, verse = 1,
            referenceLabel = "João 1:1",
            defaultTextPt = "No princípio era o Verbo, e o Verbo estava com Deus, e o Verbo era Deus.",
            originalWord = "λόγος",
            transliteration = "Logos",
            strongCode = "G3056",
            originalMeaning = "A Palavra eterna, pessoal e reveladora do Pai",
            reflectionPt = "Cristo não apenas traz uma mensagem de Deus; Ele mesmo é a Palavra viva de Deus para a nossa vida.",
            targetWordInText = "Verbo"
        ),
        DailyVerseShowcase(
            bookId = 25, chapter = 3, verse = 22,
            referenceLabel = "Lamentações 3:22",
            defaultTextPt = "As misericórdias do Senhor são a causa de não sermos consumidos, porque as suas misericórdias não têm fim; renovam-se cada manhã.",
            originalWord = "חֶסֶד",
            transliteration = "Chesed",
            strongCode = "H2617",
            originalMeaning = "Amor leal e fidelidade pactual inabalável",
            reflectionPt = "Mesmo em meio às ruínas, a fidelidade da aliança de Deus fornece um novo suprimento de graça para o dia de hoje.",
            targetWordInText = "misericórdias"
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 23, verse = 1,
            referenceLabel = "Salmos 23:1",
            defaultTextPt = "O Senhor é o meu pastor; nada me faltará.",
            originalWord = "רָעָה",
            transliteration = "Ra'ah",
            strongCode = "H7462",
            originalMeaning = "Apascentar, cuidar com intimidade, guiar e proteger",
            reflectionPt = "Quando o Senhor é o nosso Pastor pessoal, a suficiência da nossa alma não depende das circunstâncias externas.",
            targetWordInText = "pastor"
        ),
        DailyVerseShowcase(
            bookId = 45, chapter = 5, verse = 1,
            referenceLabel = "Romanos 5:1",
            defaultTextPt = "Justificados, pois, mediante a fé, temos paz com Deus por meio de nosso Senhor Jesus Cristo.",
            originalWord = "δικαιόω",
            transliteration = "Dikaioo",
            strongCode = "G1344",
            originalMeaning = "Declarar justo no tribunal divino, absolver plenamente",
            reflectionPt = "A paz cristã nasce da certeza judicial de que nossa dívida foi paga na cruz e somos aceitos pelo Pai.",
            targetWordInText = "Justificados"
        ),
        DailyVerseShowcase(
            bookId = 19, chapter = 119, verse = 105,
            referenceLabel = "Salmos 119:105",
            defaultTextPt = "Lâmpada para os meus pés é a tua palavra e, luz para os meus caminhos.",
            originalWord = "דָּבָר",
            transliteration = "Davar",
            strongCode = "H1697",
            originalMeaning = "Palavra divina eficaz que realiza o que anuncia",
            reflectionPt = "A Escritura ilumina tanto o próximo passo imediato quanto a direção eterna da nossa caminhada.",
            targetWordInText = "palavra"
        ),
        DailyVerseShowcase(
            bookId = 49, chapter = 2, verse = 8,
            referenceLabel = "Efésios 2:8",
            defaultTextPt = "Porque pela graça sois salvos, mediante a fé; e isto não vem de vós; é dom de Deus.",
            originalWord = "χάρις",
            transliteration = "Charis",
            strongCode = "G5485",
            originalMeaning = "Favor imerecido e dom soberano que transforma o coração",
            reflectionPt = "Nossa salvação é 100% obra da graça divina, eliminando toda vanglória e gerando profunda gratidão.",
            targetWordInText = "graça"
        ),
        DailyVerseShowcase(
            bookId = 23, chapter = 40, verse = 31,
            referenceLabel = "Isaías 40:31",
            defaultTextPt = "Mas os que esperam no Senhor renovam as suas forças, sobem com asas como águias, correm e não se cansam, caminham e não se fatigam.",
            originalWord = "קָוָה",
            transliteration = "Qavah",
            strongCode = "H6960",
            originalMeaning = "Aguardar com expectativa confiante, entrelaçar-se como corda firme",
            reflectionPt = "Esperar no Senhor não é passividade, mas entrelaçar nossa fraqueza na força inesgotável do Criador.",
            targetWordInText = "esperam"
        ),
        DailyVerseShowcase(
            bookId = 58, chapter = 4, verse = 12,
            referenceLabel = "Hebreus 4:12",
            defaultTextPt = "Porque a palavra de Deus é viva, e eficaz, e mais cortante do que qualquer espada de dois gumes...",
            originalWord = "ἐνεργής",
            transliteration = "Energes",
            strongCode = "G1756",
            originalMeaning = "Ativa, operante, cheia de poder em ação",
            reflectionPt = "Quando abrimos a Bíblia, não apenas lemos um texto antigo — o próprio Deus sonda e transforma o nosso interior.",
            targetWordInText = "eficaz"
        )
    )

    private val allKeyVerses: List<DailyVerseShowcase> =
        curatedDailyVerses + ExpandedTheologicalCatalog.extraKeyVerses

    /**
     * Códigos Strong puramente gramaticais/funcionais (artigos, conjunções, preposições,
     * pronomes e verbos auxiliares muito comuns) que não devem gerar cartão de Sentido Teológico sozinhos.
     */
    private val functionalStrongCodes: Set<String> = setOf(
        // Hebraico funcional comum
        "H853", "H3588", "H413", "H5921", "H834", "H559", "H1961", "H3605", "H4480",
        "H1121", "H3808", "H1931", "H2088", "H859", "H595", "H589", "H5704", "H996",
        "H1571", "H6440", "H3117", "H376", "H582", "H3212", "H935", "H5414", "H6213",
        "H7200", "H1696", "H2009", "H3541", "H3651", "H4100", "H4310", "H518", "H6191",
        // Grego funcional comum
        "G3588", "G2532", "G846", "G1161", "G1722", "G1510", "G1519", "G3739", "G3778",
        "G3754", "G3004", "G1473", "G4771", "G3756", "G3361", "G1063", "G1909", "G4314",
        "G1537", "G575", "G1223", "G3326", "G2596", "G3956", "G2443", "G235", "G5100",
        "G5101", "G5613", "G1487", "G3767", "G3844", "G4012", "G5259", "G5228", "G1565",
        "G3568", "G5119", "G2228", "G2064", "G4160", "G2192", "G1096", "G1325", "G2983",
        "G1492", "G3708", "G4198", "G611", "G5346"
    )

    /**
     * Termos extremamente frequentes ("Deus", "Senhor", "palavra", "coração", "água", "fogo")
     * que possuem definição rica ao tocar diretamente na palavra, mas não devem disparar sozinhos
     * um cartão de Síntese Teológica genérico em versículos narrativos comuns.
     */
    private val verseLevelGenericStrongCodes: Set<String> = setOf(
        "H430", "H3068", "H136", "H1697", "H3820", "H3824", "H4325", "H784", "H3899", "H120",
        "G2316", "G2962", "G2588", "G5204", "G4442", "G740", "G444", "G5043"
    )

    fun isFunctionalStrongCode(code: String): Boolean {
        val norm = normalizeStrongCode(code) ?: return true
        return norm in functionalStrongCodes
    }

    /**
     * Define se uma palavra do interlinear pertence aos "Termos-chave" do versículo:
     * palavras com peso lexical/teológico (substantivos, verbos principais, adjetivos, nomes próprios
     * ou termos presentes no Dicionário Teológico), deixando artigos, conjunções, preposições e
     * partículas ocultos até o leitor alternar para "Todas".
     */
    fun isKeyInterlinearWord(word: InterlinearWord): Boolean {
        if (word.originalText.isBlank()) return false
        val norm = normalizeStrongCode(word.strongCode)
        if (norm != null && findDictionaryEntryByStrongCode(norm) != null) return true
        if (norm != null && norm in functionalStrongCodes) return false
        if (word.morphCode.isNotBlank() && !MorphologyDecoder.isKeyLexicalMorph(word.morphCode)) return false
        val glossLower = word.glossPt.trim().lowercase(Locale.ROOT)
        if (glossLower.isEmpty() || glossLower == "obj." || glossLower == "e" ||
            glossLower == "o" || glossLower == "a" || glossLower == "os" || glossLower == "as"
        ) {
            return false
        }
        return true
    }

    /**
     * Detecta se um comentário salvo no banco é apenas um panorama padronizado/genérico por capítulo
     * (em vez de uma nota exegética real e específica daquele versículo).
     */
    fun isTemplatedChapterCommentary(commentary: VerseCommentary): Boolean {
        val body = commentary.content.trim()
        if (body.length < 40) return true
        val lower = body.lowercase(Locale.ROOT)
        return lower.contains("1. contexto e tema central") ||
            lower.contains("1. exegese histórico-gramatical") ||
            lower.contains("contemplamos a revelação progressiva do caráter santo") ||
            lower.contains("consulte a aba interlinear e os códigos strong do capítulo") ||
            lower.contains("conecta-se organicamente à história da redenção, confirmando que toda a escritura")
    }

    /**
     * Escolhe automaticamente a palavra original mais relevante teologicamente em um versículo:
     * 1) Termo específico presente no Dicionário Teológico ampliado (priorizando termos não-genéricos)
     * 2) Termo de uma passagem-chave curada
     * 3) Qualquer termo-chave lexical (Substantivo/Verbo/Adjetivo)
     * 4) Primeira palavra válida
     */
    fun selectMostSignificantInterlinearWord(words: List<InterlinearWord>): InterlinearWord? {
        val valid = words.filter { it.originalText.isNotBlank() && it.strongCode.isNotBlank() }
        if (valid.isEmpty()) return null

        valid.firstOrNull { w ->
            val norm = normalizeStrongCode(w.strongCode)
            norm != null && norm !in verseLevelGenericStrongCodes && findDictionaryEntryByStrongCode(norm) != null
        }?.let { return it }

        valid.firstOrNull { findDailyHighlightByStrongCode(it.strongCode) != null }?.let { return it }
        valid.firstOrNull { findDictionaryEntryByStrongCode(it.strongCode) != null }?.let { return it }

        val keyWords = valid.filter { isKeyInterlinearWord(it) }
        return keyWords.firstOrNull() ?: valid.firstOrNull()
    }

    fun getDailyVerseForToday(): DailyVerseShowcase {
        val cal = Calendar.getInstance()
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val index = (dayOfYear - 1).mod(allKeyVerses.size)
        val verse = allKeyVerses[index]
        return if (verse.targetWordInText.isBlank()) {
            verse.copy(targetWordInText = verse.effectiveTargetWord)
        } else {
            verse
        }
    }

    fun findDailyHighlightByStrongCode(code: String): DailyVerseShowcase? {
        val normalized = normalizeStrongCode(code) ?: return null
        val verse = allKeyVerses.firstOrNull { normalizeStrongCode(it.strongCode) == normalized } ?: return null
        return if (verse.targetWordInText.isBlank()) verse.copy(targetWordInText = verse.effectiveTargetWord) else verse
    }

    fun findKeyVerseExact(bookId: Int, chapter: Int, verse: Int): DailyVerseShowcase? {
        val match = allKeyVerses.firstOrNull {
            it.bookId == bookId && it.chapter == chapter && it.verse == verse
        } ?: return null
        return if (match.targetWordInText.isBlank()) match.copy(targetWordInText = match.effectiveTargetWord) else match
    }

    fun findDictionaryEntryByStrongCode(code: String): TheologicalDictionaryEntry? {
        val normalized = normalizeStrongCode(code) ?: return null
        return dictionaryEntries.firstOrNull { dict ->
            dict.strongCodes.any { normalizeStrongCode(it) == normalized }
        }
    }

    /**
     * Resolve o Sentido Teológico de uma palavra Strong específica (Ficha Strong / Imagem Strong).
     * Retorna exclusivamente verbetes teológicos curados (Dicionário Teológico ou Passagem-Chave).
     * Quando o termo não possui curadoria teológica dedicada, retorna null para que a Ficha Strong
     * apresente apenas a definição léxica Strong limpa e organizada, sem duplicação.
     */
    fun resolveTheologicalSense(entry: StrongEntry?, code: String): StrongTheologicalSense? {
        val dict = findDictionaryEntryByStrongCode(code)
        val showcase = findDailyHighlightByStrongCode(code)

        if (dict != null) {
            val formattedCode = EmetRepository.canonicalStrongCode(code)
            val isHebrew = formattedCode.startsWith("H")
            val connections = dict.keyPassages
                .sortedByDescending { (it.bookId <= 39) != isHebrew }
                .take(4)
                .map { kp ->
                    val cross = (kp.bookId <= 39) != isHebrew
                    TestamentConnectionLink(
                        bookId = kp.bookId,
                        chapter = kp.chapter,
                        verse = kp.verse,
                        referenceLabel = kp.label,
                        relationLabel = if (cross) {
                            if (isHebrew) "Cumprimento / Eco no NT" else "Raiz no AT"
                        } else {
                            "Passagem-Chave"
                        },
                        summaryPt = kp.previewPt
                    )
                }
            return StrongTheologicalSense(
                title = dict.termPt,
                meaningSummary = dict.summary.trim().ifBlank {
                    showcase?.originalMeaning ?: ExegeticalFormatter.cleanStrongShortDef(entry?.shortDef.orEmpty())
                },
                theologicalInsight = dict.biblicalTheology,
                applicationOrContext = dict.homileticalApplication,
                relatedReferenceLabel = dict.keyPassages.firstOrNull()?.label,
                sourceLabel = "Dicionário Teológico · $formattedCode",
                testamentConnections = connections
            )
        }

        if (showcase != null) {
            return StrongTheologicalSense(
                title = "${showcase.transliteration} (${showcase.strongCode})",
                meaningSummary = showcase.originalMeaning,
                theologicalInsight = showcase.reflectionPt,
                relatedReferenceLabel = showcase.referenceLabel,
                sourceLabel = "Passagem-Chave · ${showcase.referenceLabel}",
                testamentConnections = listOf(
                    TestamentConnectionLink(
                        bookId = showcase.bookId,
                        chapter = showcase.chapter,
                        verse = showcase.verse,
                        referenceLabel = showcase.referenceLabel,
                        relationLabel = "Passagem-Chave",
                        summaryPt = showcase.reflectionPt
                    )
                )
            )
        }

        return null
    }

    private fun formatBookVerseRef(bookId: Int, chapter: Int, verse: Int): String {
        val bookName = EmetSeedCatalog.books.firstOrNull { it.id == bookId }?.name ?: "Livro $bookId"
        return "$bookName $chapter:$verse"
    }

    /**
     * Reúne todos os termos teológicos curados e distintos presentes no interlinear de um versículo
     * (evitando vocábulos funcionais/genéricos), permitindo sínteses combinadas e inspeção rápida.
     */
    fun resolveCombinedTermsForVerse(
        interlinearWords: List<InterlinearWord>,
        limit: Int = 5
    ): List<TheologicalWordHighlight> {
        if (interlinearWords.isEmpty()) return emptyList()
        val seenCodes = HashSet<String>()
        val result = mutableListOf<TheologicalWordHighlight>()

        for (w in interlinearWords) {
            if (w.strongCode.isBlank() || w.originalText.isBlank()) continue
            val norm = normalizeStrongCode(w.strongCode) ?: continue
            if (norm in functionalStrongCodes || norm in verseLevelGenericStrongCodes) continue
            val canonical = EmetRepository.canonicalStrongCode(w.strongCode)
            if (!seenCodes.add(canonical)) continue

            val dict = findDictionaryEntryByStrongCode(norm)
            val showcase = findDailyHighlightByStrongCode(norm)
            if (dict == null && showcase == null) continue

            val titlePt = dict?.termPt?.substringBefore(" (")?.trim()
                ?: showcase?.transliteration?.let { "$it ($canonical)" }
                ?: w.glossPt.trim()

            result.add(
                TheologicalWordHighlight(
                    strongCode = canonical,
                    originalText = w.originalText.trim(),
                    transliteration = w.transliteration.trim(),
                    termTitlePt = titlePt,
                    glossPt = w.glossPt.trim()
                )
            )
            if (result.size >= limit) break
        }
        return result
    }

    /**
     * Reúne conexões reais AT ↔ NT e paralelos canônicos para o versículo a partir de citações diretas
     * (BiblicalCitationsCatalog) e passagens-chave dos termos originais do versículo.
     */
    fun resolveTestamentConnectionsForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int,
        interlinearWords: List<InterlinearWord> = emptyList(),
        limit: Int = 4
    ): List<TestamentConnectionLink> {
        val currentIsOt = bookId in 1..39
        val seenTargets = HashSet<Triple<Int, Int, Int>>()
        seenTargets.add(Triple(bookId, chapter, verse))
        val connections = mutableListOf<TestamentConnectionLink>()

        // 1. Citações e ecos bidirecionais diretos do versículo
        val directCitations = BiblicalCitationsCatalog.findCitationsForVerse(bookId, chapter, verse)
            .sortedByDescending { (it.toBookId in 1..39) != currentIsOt }
        for (ref in directCitations) {
            val key = Triple(ref.toBookId, ref.toChapter, ref.toVerse)
            if (!seenTargets.add(key)) continue
            connections.add(
                TestamentConnectionLink(
                    bookId = ref.toBookId,
                    chapter = ref.toChapter,
                    verse = ref.toVerse,
                    referenceLabel = formatBookVerseRef(ref.toBookId, ref.toChapter, ref.toVerse),
                    relationLabel = ref.category,
                    summaryPt = ref.note
                )
            )
            if (connections.size >= limit) return connections
        }

        // 2. Conexões do outro testamento vindas dos verbetes teológicos dos termos do versículo
        val matchedDicts = interlinearWords
            .mapNotNull { w ->
                val norm = normalizeStrongCode(w.strongCode) ?: return@mapNotNull null
                if (norm in functionalStrongCodes || norm in verseLevelGenericStrongCodes) return@mapNotNull null
                findDictionaryEntryByStrongCode(norm)
            }
            .distinctBy { it.id }

        val candidatePassages = matchedDicts.flatMap { dict ->
            val shortTerm = dict.termPt.substringBefore(" (").trim()
            dict.keyPassages.map { kp -> dict to shortTerm to kp }
        }.sortedByDescending { (_, kp) -> (kp.bookId in 1..39) != currentIsOt }

        for ((meta, kp) in candidatePassages) {
            val (_, shortTerm) = meta
            val key = Triple(kp.bookId, kp.chapter, kp.verse)
            if (!seenTargets.add(key)) continue
            val isCross = (kp.bookId in 1..39) != currentIsOt
            val relation = when {
                isCross && currentIsOt -> "Cumprimento / Eco no NT · $shortTerm"
                isCross && !currentIsOt -> "Base no AT · $shortTerm"
                else -> "Paralelo Temático · $shortTerm"
            }
            connections.add(
                TestamentConnectionLink(
                    bookId = kp.bookId,
                    chapter = kp.chapter,
                    verse = kp.verse,
                    referenceLabel = kp.label,
                    relationLabel = relation,
                    summaryPt = kp.previewPt
                )
            )
            if (connections.size >= limit) break
        }

        return connections
    }

    /**
     * Motor unificado de Síntese Teológica do versículo — claramente separado da aba Comentários.
     * Ordem estrita de relevância doutrinária:
     * 1. Passagem-chave curada exata (livro + capítulo + versículo) com múltiplos termos & conexões AT↔NT
     * 2. Síntese doutrinária completa extraída de notas específicas do versículo (nunca truncada no meio da frase)
     * 3. Combinação de 1 ou mais termos teológicos distintivos presentes no original do versículo
     * 4. Citação direta / conexão AT ↔ NT curada do versículo (quando aplicável)
     * 5. Entrada Strong específica fornecida diretamente (quando rica e não-funcional)
     * 6. Retorna null (ocultando o card) quando não houver síntese doutrinária específica.
     */
    fun resolveVerseTheologicalSense(
        bookId: Int,
        chapter: Int,
        verse: Int,
        @Suppress("UNUSED_PARAMETER") verseText: String = "",
        interlinearWords: List<InterlinearWord> = emptyList(),
        commentaries: List<VerseCommentary> = emptyList(),
        primaryEntry: StrongEntry? = null
    ): StrongTheologicalSense? {
        val combinedTerms = resolveCombinedTermsForVerse(interlinearWords)
        val connections = resolveTestamentConnectionsForVerse(bookId, chapter, verse, interlinearWords)

        // 1. Passagem-chave curada exata (síntese doutrinária objetiva, integral e conectada)
        findKeyVerseExact(bookId, chapter, verse)?.let { kv ->
            val dict = findDictionaryEntryByStrongCode(kv.strongCode)
            val secondaryTerms = combinedTerms.filterNot {
                EmetRepository.canonicalStrongCode(it.strongCode) == EmetRepository.canonicalStrongCode(kv.strongCode)
            }
            val title = if (secondaryTerms.isNotEmpty() && dict != null) {
                "${dict.termPt.substringBefore(" (")} · ${secondaryTerms.first().termTitlePt}"
            } else {
                dict?.termPt ?: "${kv.transliteration} (${kv.strongCode})"
            }
            val insight = buildString {
                append("${kv.originalWord} (${kv.transliteration} · ${kv.strongCode}): ${kv.originalMeaning}.")
                if (dict != null && !kv.reflectionPt.contains(dict.biblicalTheology.take(28), ignoreCase = true)) {
                    append("\n\n").append(dict.biblicalTheology)
                }
            }
            return StrongTheologicalSense(
                title = title,
                meaningSummary = kv.reflectionPt,
                theologicalInsight = insight,
                applicationOrContext = dict?.homileticalApplication,
                relatedReferenceLabel = kv.referenceLabel,
                sourceLabel = "Síntese Teológica · ${kv.referenceLabel}",
                combinedTerms = combinedTerms,
                testamentConnections = connections
            )
        }

        // 2. Síntese doutrinária extraída de notas específicas deste versículo (nunca de perícopes e sem cortes)
        val verseOnlyCommentaries = commentaries
            .filter {
                it.bookId == bookId &&
                    it.chapter == chapter &&
                    it.verse == verse &&
                    !isTemplatedChapterCommentary(it) &&
                    !it.type.contains("PERICOPE", ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<VerseCommentary> { commentarySpecificityScore(it) }
                    .thenByDescending { it.content.length }
            )

        val fallbackTermTitle = combinedTerms.firstOrNull()?.termTitlePt
        for (note in verseOnlyCommentaries) {
            extractDoctrinalSynthesisFromNote(
                note = note,
                fallbackTitle = fallbackTermTitle,
                combinedTerms = combinedTerms,
                testamentConnections = connections
            )?.let { return it }
        }

        // 3. Termos teológicos distintivos presentes no interlinear deste versículo (combinando múltiplos termos!)
        val distinctDictMatches = mutableListOf<Pair<InterlinearWord, TheologicalDictionaryEntry>>()
        val seenDictIds = HashSet<String>()
        for (w in interlinearWords) {
            val norm = normalizeStrongCode(w.strongCode) ?: continue
            if (norm in functionalStrongCodes || norm in verseLevelGenericStrongCodes) continue
            val dict = findDictionaryEntryByStrongCode(norm) ?: continue
            if (seenDictIds.add(dict.id)) {
                distinctDictMatches.add(w to dict)
            }
        }

        if (distinctDictMatches.size >= 2) {
            val topMatches = distinctDictMatches.take(3)
            val combinedTitle = topMatches.joinToString(" · ") { (_, d) ->
                d.termPt.substringBefore(" (").trim()
            }
            val combinedSummary = topMatches.joinToString("\n\n") { (w, d) ->
                val wordLabel = buildString {
                    if (w.originalText.isNotBlank()) append(w.originalText).append(" ")
                    if (w.transliteration.isNotBlank()) append("(${w.transliteration})")
                }.trim()
                val glossDetail = w.glossPt.trim().takeIf { it.isNotBlank() }?.let { "“$it” — " }.orEmpty()
                if (wordLabel.isNotBlank()) "$wordLabel: $glossDetail${d.summary}" else "${d.termPt}: ${d.summary}"
            }
            val combinedInsight = topMatches.take(2).joinToString("\n\n") { (_, d) ->
                d.biblicalTheology
            }
            val codesLabel = topMatches.joinToString(" + ") { (w, _) ->
                EmetRepository.canonicalStrongCode(w.strongCode)
            }
            return StrongTheologicalSense(
                title = combinedTitle,
                meaningSummary = combinedSummary,
                theologicalInsight = combinedInsight,
                applicationOrContext = topMatches.first().second.homileticalApplication,
                relatedReferenceLabel = connections.firstOrNull()?.referenceLabel
                    ?: topMatches.first().second.keyPassages.firstOrNull()?.label,
                sourceLabel = "Síntese Combinada · $codesLabel",
                combinedTerms = combinedTerms,
                testamentConnections = connections
            )
        } else if (distinctDictMatches.size == 1) {
            val (w, dict) = distinctDictMatches.first()
            val formattedCode = EmetRepository.canonicalStrongCode(w.strongCode)
            val wordLabel = buildString {
                if (w.originalText.isNotBlank()) append(w.originalText).append(" ")
                if (w.transliteration.isNotBlank()) append("(${w.transliteration})")
            }.trim()
            val glossDetail = w.glossPt.trim().takeIf { it.isNotBlank() }?.let { "“$it” — " }.orEmpty()
            return StrongTheologicalSense(
                title = dict.termPt,
                meaningSummary = if (wordLabel.isNotBlank()) "$wordLabel: $glossDetail${dict.summary}" else dict.summary,
                theologicalInsight = dict.biblicalTheology,
                applicationOrContext = dict.homileticalApplication,
                relatedReferenceLabel = connections.firstOrNull()?.referenceLabel
                    ?: dict.keyPassages.firstOrNull()?.label,
                sourceLabel = "Termo-Chave · $formattedCode",
                combinedTerms = combinedTerms,
                testamentConnections = connections
            )
        }

        // 4. Citação direta ou eco AT ↔ NT curado quando houver conexão bíblica explícita neste versículo
        val directCitations = BiblicalCitationsCatalog.findCitationsForVerse(bookId, chapter, verse)
        if (directCitations.isNotEmpty()) {
            val firstCitation = directCitations.first()
            return StrongTheologicalSense(
                title = firstCitation.category,
                meaningSummary = directCitations.take(2).joinToString(" ") { it.note },
                theologicalInsight = "",
                relatedReferenceLabel = formatBookVerseRef(firstCitation.toBookId, firstCitation.toChapter, firstCitation.toVerse),
                sourceLabel = "Conexão Bíblica AT ↔ NT",
                combinedTerms = combinedTerms,
                testamentConnections = connections
            )
        }

        // 5. Entrada Strong primária fornecida diretamente (apenas se rica e não-funcional)
        if (primaryEntry != null) {
            resolveTheologicalSense(primaryEntry, primaryEntry.code)?.let { resolved ->
                return resolved.copy(
                    combinedTerms = combinedTerms,
                    testamentConnections = if (connections.isNotEmpty()) connections else resolved.testamentConnections
                )
            }
        }

        // 6. Sem síntese teológica específica: ocultar o card (as notas completas continuam na aba Comentários)
        return null
    }

    private val verseRefOnlyTitleRegex = Regex(
        """^(?:[123]\s+)?[A-Za-zÁÉÍÓÚÂÊÔÃÕÇáéíóúâêôãõç]{2,20}\s+\d+(?:[:.]\d+(?:[–\-]\d+(?:[:.]\d+)?)?)?$"""
    )

    private fun extractDoctrinalSynthesisFromNote(
        note: VerseCommentary,
        fallbackTitle: String? = null,
        combinedTerms: List<TheologicalWordHighlight> = emptyList(),
        testamentConnections: List<TestamentConnectionLink> = emptyList()
    ): StrongTheologicalSense? {
        val rawBody = ExegeticalFormatter.cleanCommentaryText(note.content)
        if (rawBody.length < 45) return null

        // Remove prefixo inicial que repete literalmente o texto do versículo antes de ":"
        val bodyWithoutLeadQuote = stripLeadingVerseQuotePrefix(rawBody)
        val sentences = splitIntoCleanSentences(bodyWithoutLeadQuote)
        if (sentences.isEmpty()) return null

        val doctrinalSentences = sentences.filter { s ->
            s.length >= 30 && !isNonDoctrinalTriviaSentence(s) && hasDoctrinalWeight(s)
        }
        if (doctrinalSentences.isEmpty()) return null

        // Preserva sentenças completas e íntegras sem truncamento no meio da frase
        val primary = doctrinalSentences.first()
        val secondary = doctrinalSentences
            .drop(1)
            .take(2)
            .filterNot { it.equals(primary, ignoreCase = true) }
            .joinToString(" ")
            .trim()

        val rawTitle = ExegeticalFormatter.normalizeHtmlPreservingParagraphs(note.title)
            .replace(Regex("(?i)^nota(?:s)?\\s+de\\s+estudo\\s*[:\\-·]?\\s*"), "")
            .trim()
        val cleanTitle = rawTitle.takeIf {
            it.length in 4..64 &&
                !it.contains("…") &&
                !verseRefOnlyTitleRegex.matches(it)
        }

        return StrongTheologicalSense(
            title = cleanTitle ?: fallbackTitle ?: "Síntese Teológica do Versículo",
            meaningSummary = primary,
            theologicalInsight = secondary,
            relatedReferenceLabel = testamentConnections.firstOrNull()?.referenceLabel,
            sourceLabel = if (combinedTerms.size >= 2) "Síntese Teológica · Termos Combinados" else "Síntese Teológica",
            combinedTerms = combinedTerms,
            testamentConnections = testamentConnections
        )
    }

    private fun truncateAtWordBoundary(text: String, maxChars: Int): String {
        val cleaned = text.trim()
        if (cleaned.length <= maxChars) return cleaned
        val cut = cleaned.substring(0, maxChars)
        val lastSpace = cut.lastIndexOf(' ')
        val base = if (lastSpace >= (maxChars * 0.65).toInt()) cut.substring(0, lastSpace) else cut
        return base.trimEnd(',', ';', ':', '-', ' ') + "…"
    }

    private fun stripLeadingVerseQuotePrefix(text: String): String {
        val colonIdx = text.indexOf(':')
        if (colonIdx in 8..110) {
            val before = text.substring(0, colonIdx)
            val after = text.substring(colonIdx + 1).trim()
            // Se o texto antes dos dois-pontos não tem ponto final e há uma frase completa depois, trata-se da citação do lema
            if (!before.contains('.') && after.length >= 40) {
                return after.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale("pt", "BR")) else ch.toString()
                }
            }
        }
        return text
    }

    private val triviaMarkers = listOf(
        "não há aspas",
        "sem aspas",
        "estes versos introduzem",
        "esses versos introduzem",
        "este verso introduz",
        "este versículo introduz",
        "o início deste prólogo",
        "neste prólogo",
        "os tradutores",
        "manuscritos mais antigos",
        "no texto grego",
        "no texto hebraico",
        "no original grego",
        "no original hebraico",
        "veja a nota",
        "veja também",
        "nota textual",
        "no antigo oriente",
        "medida de peso",
        "medida de comprimento",
        "quilômetro",
        "geograficamente",
        "neste capítulo",
        "este salmo é",
        "este livro"
    )

    private fun isNonDoctrinalTriviaSentence(sentence: String): Boolean {
        val lower = sentence.lowercase(Locale.ROOT)
        if (triviaMarkers.any { lower.contains(it) }) return true
        // Rejeita sentenças cheias de referências cruzadas secas "(cp. ...; ...; ...)"
        val parensLen = Regex("\\([^)]+\\)").findAll(sentence).sumOf { it.value.length }
        if (parensLen > sentence.length / 2) return true
        return false
    }

    private val doctrinalKeywords = listOf(
        "deus", "senhor", "cristo", "jesus", "espírito", "messias", "criador", "salvador",
        "graça", "salvação", "aliança", "pacto", "pecado", "perdão", "redenção", "expiação",
        "reino", "fé", "amor", "justiça", "misericórdia", "santidade", "santo", "glória",
        "criação", "eterno", "eterna", "eternidade", "vida eterna", "evangelho", "cruz",
        "ressurreição", "arrependimento", "obediência", "adoração", "oração", "promessa",
        "promete", "revela", "revelação", "juízo", "condenação", "justificação", "santificação",
        "reconciliação", "esperança", "verdade", "sabedoria", "paz", "bênção", "igreja",
        "sacrifício", "sacerdote", "cordeiro", "pastor", "soberan", "providência", "fidelidade",
        "filho de deus", "palavra de deus", "vontade de deus", "coração", "alma"
    )

    private fun hasDoctrinalWeight(sentence: String): Boolean {
        val lower = sentence.lowercase(Locale.ROOT)
        return doctrinalKeywords.any { lower.contains(it) }
    }

    private fun commentarySpecificityScore(commentary: VerseCommentary): Int {
        val typeUpper = commentary.type.uppercase(Locale.ROOT)
        return when {
            typeUpper.contains("AOSN_VERSO") -> 3
            typeUpper.contains("AOSN_PERICOPE") -> 1
            else -> 2
        }
    }

    private fun splitIntoCleanSentences(text: String): List<String> {
        val normalized = text
            .replace("•", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) return emptyList()
        return ExegeticalFormatter.splitSentencesSafely(normalized)
            .filter { it.length >= 12 }
    }

    fun conciseTheologicalSenseForImage(sense: StrongTheologicalSense?): String {
        if (sense == null) return ""
        val primary = sense.meaningSummary.trim()
        val secondary = sense.theologicalInsight
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val preferPrimary = sense.sourceLabel.startsWith("Síntese") ||
            sense.sourceLabel.startsWith("Estudo") ||
            sense.sourceLabel.startsWith("Termo-Chave")
        return if (preferPrimary) {
            when {
                primary.isNotBlank() && primary.length <= 165 -> primary
                primary.isNotBlank() -> truncateAtWordBoundary(primary, 162)
                secondary.isNotBlank() && secondary.length <= 165 -> secondary
                secondary.isNotBlank() -> truncateAtWordBoundary(secondary, 162)
                else -> ""
            }
        } else {
            when {
                secondary.isNotBlank() && secondary.length <= 165 -> secondary
                primary.isNotBlank() && primary.length <= 165 -> primary
                secondary.isNotBlank() -> truncateAtWordBoundary(secondary, 162)
                primary.isNotBlank() -> truncateAtWordBoundary(primary, 162)
                else -> ""
            }
        }
    }

    fun findDailyHighlightsMatchingQuery(query: String): List<DailyVerseShowcase> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyList()
        return allKeyVerses.filter { item ->
            item.strongCode.lowercase(Locale.ROOT).contains(q) ||
                item.transliteration.lowercase(Locale.ROOT).contains(q) ||
                item.originalWord.lowercase(Locale.ROOT).contains(q) ||
                item.originalMeaning.lowercase(Locale.ROOT).contains(q) ||
                item.referenceLabel.lowercase(Locale.ROOT).contains(q)
        }
    }

    private fun normalizeStrongCode(raw: String): String? {
        val clean = raw.trim().uppercase(Locale.ROOT)
        if (clean.length < 2) return null
        val prefix = clean.first()
        if (prefix != 'H' && prefix != 'G') return null
        val num = clean.drop(1).toIntOrNull() ?: return null
        return "$prefix$num"
    }

    fun computeReadingVisualStats(
        completedChapters: List<ChapterReadProgress>,
        books: List<BibleBook>
    ): ReadingVisualStats {
        val completedSet = completedChapters.map { it.bookId to it.chapter }.toSet()
        val millisPerDay = 86_400_000L

        fun toEpochDay(timestampMs: Long): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis / millisPerDay
        }

        val todayDay = toEpochDay(System.currentTimeMillis())
        val activeDays = completedChapters
            .filter { it.completedAt > 0L }
            .map { toEpochDay(it.completedAt) }
            .toSet()

        val chaptersReadToday = completedChapters.count {
            it.completedAt > 0L && toEpochDay(it.completedAt) == todayDay
        }

        // Calculate current streak (counting back from today or yesterday)
        var currentStreak = 0
        var checkDay = if (todayDay in activeDays) todayDay else todayDay - 1L
        while (checkDay in activeDays) {
            currentStreak++
            checkDay--
        }

        // Calculate best streak
        val sortedDays = activeDays.sorted()
        var bestStreak = 0
        var run = 0
        var prevDay: Long? = null
        for (d in sortedDays) {
            if (prevDay == null || d == prevDay + 1L) {
                run++
            } else {
                run = 1
            }
            if (run > bestStreak) bestStreak = run
            prevDay = d
        }
        if (currentStreak > bestStreak) bestStreak = currentStreak

        val completedBooksCount = books.count { book ->
            book.chapterCount > 0 && (1..book.chapterCount).all { ch -> (book.id to ch) in completedSet }
        }

        val completedOt = completedSet.count { it.first in 1..39 }
        val completedNt = completedSet.count { it.first in 40..66 }

        fun divisionProgress(name: String, rangeLabel: String, bookIds: IntRange, fallbackTotal: Int): BiblicalDivisionProgress {
            val totalCh = books.filter { it.id in bookIds }.sumOf { it.chapterCount }.takeIf { it > 0 } ?: fallbackTotal
            val doneCh = completedSet.count { it.first in bookIds }
            return BiblicalDivisionProgress(
                divisionName = name,
                bookRangeLabel = rangeLabel,
                completedChapters = doneCh,
                totalChapters = totalCh
            )
        }

        val divisions = listOf(
            divisionProgress("Pentateuco (Torá)", "Gênesis a Deuteronômio", 1..5, 187),
            divisionProgress("Livros Históricos", "Josué a Ester", 6..17, 249),
            divisionProgress("Poéticos e Sabedoria", "Jó a Cantares", 18..22, 243),
            divisionProgress("Profetas Maiores e Menores", "Isaías a Malaquias", 23..39, 250),
            divisionProgress("Evangelhos e Atos", "Mateus a Atos", 40..44, 117),
            divisionProgress("Epístolas Apostólicas", "Romanos a Judas", 45..65, 121),
            divisionProgress("Apocalipse", "Revelação Escatológica", 66..66, 22)
        )

        return ReadingVisualStats(
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            chaptersReadToday = chaptersReadToday,
            totalChaptersRead = completedSet.size,
            completedBooksCount = completedBooksCount,
            completedOtChapters = completedOt,
            completedNtChapters = completedNt,
            divisions = divisions
        )
    }
}
