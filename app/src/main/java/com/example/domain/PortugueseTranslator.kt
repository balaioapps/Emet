package com.example.domain

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.model.VerseCommentary
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Tradutor neural 100% no dispositivo (EN -> PT-BR) com:
 * - Cache persistente em SharedPreferences (nunca retraduz Strong, comentários ou capítulos já traduzidos)
 * - Cache em memória por frase/glosa (evita traduzir a mesma glosa interlinear repetidas vezes)
 * - Glossário bíblico instantâneo (< 1ms)
 * - Preservação de quebras de parágrafo e sentidos léxicos numerados
 */
object PortugueseTranslator {

    private const val PREFS_NAME = "emet_pt_translation_registry_v2"
    private const val KEY_STRONG_CODES = "translated_strong_codes"
    private const val KEY_COMMENTARY_IDS = "translated_commentary_ids"
    private const val KEY_CHAPTERS = "translated_chapters"

    private val modelMutex = Mutex()
    private val translateMutex = Mutex()
    private val modelReady = AtomicBoolean(false)
    private val clientLock = Any()

    @Volatile
    private var prefs: SharedPreferences? = null

    private const val MAX_PHRASE_CACHE_SIZE = 2000

    private val translatedStrongCodes: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val translatedCommentaryIds: MutableSet<Long> = ConcurrentHashMap.newKeySet()
    private val translatedChapters: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val phraseCache: MutableMap<String, String> = Collections.synchronizedMap(
        object : LinkedHashMap<String, String>(512, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
                return size > MAX_PHRASE_CACHE_SIZE
            }
        }
    )

    @Volatile
    private var translatorInstance: Translator? = null

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(clientLock) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.getStringSet(KEY_STRONG_CODES, emptySet())?.let { translatedStrongCodes.addAll(it) }
            sp.getStringSet(KEY_COMMENTARY_IDS, emptySet())?.forEach { raw ->
                raw.toLongOrNull()?.let { translatedCommentaryIds.add(it) }
            }
            sp.getStringSet(KEY_CHAPTERS, emptySet())?.let { translatedChapters.addAll(it) }
        }
    }

    fun isStrongTranslated(code: String): Boolean =
        code.trim().uppercase(Locale.ROOT) in translatedStrongCodes

    fun markStrongTranslated(code: String) {
        val norm = code.trim().uppercase(Locale.ROOT)
        if (translatedStrongCodes.add(norm)) {
            prefs?.edit()?.putStringSet(KEY_STRONG_CODES, HashSet(translatedStrongCodes))?.apply()
        }
    }

    fun markStrongCodesTranslatedBatch(codes: Collection<String>) {
        var addedAny = false
        for (c in codes) {
            val norm = c.trim().uppercase(Locale.ROOT)
            if (norm.isNotEmpty() && translatedStrongCodes.add(norm)) {
                addedAny = true
            }
        }
        if (addedAny) {
            prefs?.edit()?.putStringSet(KEY_STRONG_CODES, HashSet(translatedStrongCodes))?.apply()
        }
    }

    fun isCommentaryTranslated(id: Long): Boolean =
        id > 0L && id in translatedCommentaryIds

    fun markCommentaryTranslated(id: Long) {
        if (id > 0L && translatedCommentaryIds.add(id)) {
            val asStrings = translatedCommentaryIds.map { it.toString() }.toHashSet()
            prefs?.edit()?.putStringSet(KEY_COMMENTARY_IDS, asStrings)?.apply()
        }
    }

    fun isChapterTranslated(bookId: Int, chapter: Int): Boolean =
        "$bookId:$chapter" in translatedChapters

    fun markChapterTranslated(bookId: Int, chapter: Int) {
        val key = "$bookId:$chapter"
        if (translatedChapters.add(key)) {
            prefs?.edit()?.putStringSet(KEY_CHAPTERS, HashSet(translatedChapters))?.apply()
        }
    }

    fun markChaptersTranslatedBatch(chapters: Collection<Pair<Int, Int>>) {
        var addedAny = false
        for ((b, c) in chapters) {
            if (translatedChapters.add("$b:$c")) {
                addedAny = true
            }
        }
        if (addedAny) {
            prefs?.edit()?.putStringSet(KEY_CHAPTERS, HashSet(translatedChapters))?.apply()
        }
    }

    private fun getOrCreateTranslator(): Translator = synchronized(clientLock) {
        translatorInstance ?: run {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.PORTUGUESE)
                .build()
            Translation.getClient(options).also { translatorInstance = it }
        }
    }

    fun close() = synchronized(clientLock) {
        runCatching { translatorInstance?.close() }
        translatorInstance = null
    }

    // Strict Portuguese-only diacritics (excluding macron/transliteration marks)
    private val strictPtDiacritics = Regex("[ãõçÃÕÇ]")
    private val generalPtDiacritics = Regex("[áéíóúâêôàÁÉÍÓÚÂÊÔÀ]")

    // Typical Portuguese word endings that rarely occur in English
    private val portugueseSuffixRegex = Regex(
        "\\b[a-zà-ÿ]{3,}(?:ção|ções|mente|dade|dades|ismo|ista|istas|eiro|eira|eiros|eiras|oso|osa|osos|osas|inho|inha|inhos|inhas|ando|endo|indo|aram|eram|iram|avam|iam|asse|esse|isse)\\b",
        RegexOption.IGNORE_CASE
    )

    private val englishMarkers = setOf(
        "the", "and", "that", "with", "from", "which", "this", "shall", "lord", "god",
        "unto", "verse", "chapter", "spirit", "says", "said", "his", "their",
        "they", "have", "were", "been", "into", "upon", "through", "because", "between",
        "against", "thereof", "wherein", "also", "people", "heart", "heaven",
        "earth", "word", "words", "light", "life", "truth", "love", "faith", "grace",
        "law", "sin", "death", "righteousness", "kingdom", "son", "father", "mother",
        "brother", "house", "day", "night", "water", "fire", "king", "prophet", "priest",
        "covenant", "promise", "blessing", "glory", "power", "mercy", "peace", "salvation",
        "not", "but", "for", "are", "was", "will", "would", "should", "could", "must",
        "who", "whom", "whose", "what", "when", "where", "why", "how", "all", "one",
        "two", "three", "first", "last", "beginning", "end", "created", "made", "spoken",
        "given", "written", "meaning", "literally", "figuratively", "properly",
        "specifically", "especially", "generally", "primitive", "root", "noun", "verb",
        "adjective", "preposition", "conjunction", "pronoun", "adverb", "particle",
        "masculine", "feminine", "hebrew", "greek", "testament",
        "scripture", "scriptures", "apostle", "disciples", "church", "gospel", "holy",
        "eternal", "everlasting", "almighty", "savior", "redeemer", "shepherd", "lamb",
        "blood", "cross", "resurrection", "judgment", "repentance", "forgiveness",
        "worship", "prayer", "praise", "thank", "thanksgiving", "wicked", "righteous",
        "evil", "good", "great", "small", "many", "much", "more", "most", "very",
        "before", "after", "under", "over", "above", "below", "without", "within",
        "about", "around", "among", "toward", "towards", "until", "while", "since",
        "although", "though", "therefore", "however", "moreover", "nevertheless",
        "behold", "verily", "truly", "surely", "here", "there", "now", "then", "thus",
        "man", "men", "woman", "women", "child", "children", "hand", "hands", "eye", "eyes",
        "face", "voice", "name", "way", "path", "work", "works", "thing", "things", "place",
        "city", "land", "nation", "nations", "world", "time", "times", "year", "years",
        "being", "having", "doing", "saying", "coming", "going", "making", "taking", "giving",
        "speaking", "hearing", "seeing", "knowing", "standing", "sitting", "walking", "living",
        "dying", "calling", "sending", "bringing", "keeping", "holding", "bearing", "seeking",
        "finding", "loving", "hating", "fearing", "trusting", "hoping", "praying", "praising",
        "blessing", "cursing", "judging", "saving", "healing", "teaching", "preaching", "writing",
        "reading", "eating", "drinking", "sleeping", "waking", "weeping", "rejoicing",
        "according", "concerning", "regarding", "denotes", "signifies", "implies", "refers",
        "derived", "unused", "comparative", "superlative", "apparently", "probably", "perhaps",
        "usually", "commonly", "frequently", "sometimes", "always", "never", "often", "still",
        "even", "only", "just", "such", "other", "another", "each", "every", "both", "either",
        "neither", "none", "nothing", "something", "anything", "everything", "someone", "anyone",
        "himself", "herself", "itself", "themselves", "ourselves", "yourself", "yourselves",
        "them", "him", "her", "its", "our", "your", "out", "off", "down", "away", "back",
        "forth", "hence", "thence", "whence", "hither", "thither", "whither", "wherefore",
        "herein", "therein", "hereby", "thereby", "hereof", "thou", "thee", "thy",
        "thine", "ye", "hath", "doth", "shalt", "wilt", "art", "wert", "canst", "mayest"
    )

    // Instant biblical glossary for common 1-4 word interlinear glosses & Strong short defs
    private val quickBiblicalGlossary: Map<String, String> = mapOf(
        "and" to "e",
        "the" to "o / a",
        "a" to "um / uma",
        "an" to "um / uma",
        "in" to "em",
        "of" to "de",
        "to" to "para",
        "for" to "pois / para",
        "from" to "de / desde",
        "with" to "com",
        "by" to "por",
        "on" to "sobre",
        "upon" to "sobre",
        "into" to "para dentro de",
        "unto" to "até / para",
        "out of" to "para fora de",
        "not" to "não",
        "no" to "não",
        "but" to "mas",
        "or" to "ou",
        "if" to "se",
        "that" to "que / aquele",
        "this" to "este",
        "these" to "estes",
        "those" to "aqueles",
        "who" to "quem",
        "whom" to "a quem",
        "which" to "o qual",
        "what" to "o que",
        "when" to "quando",
        "where" to "onde",
        "all" to "todo / todos",
        "every" to "cada / todo",
        "god" to "Deus",
        "lord" to "Senhor",
        "yahweh" to "SENHOR (YHWH)",
        "jesus" to "Jesus",
        "christ" to "Cristo",
        "spirit" to "Espírito",
        "holy" to "santo",
        "word" to "palavra / Verbo",
        "words" to "palavras",
        "beginning" to "princípio",
        "in the beginning" to "no princípio",
        "created" to "criou",
        "create" to "criar",
        "made" to "fez",
        "make" to "fazer",
        "heaven" to "céu",
        "heavens" to "céus",
        "earth" to "terra",
        "land" to "terra",
        "light" to "luz",
        "darkness" to "trevas",
        "life" to "vida",
        "death" to "morte",
        "truth" to "verdade",
        "grace" to "graça",
        "love" to "amor",
        "faith" to "fé",
        "peace" to "paz",
        "joy" to "alegria",
        "hope" to "esperança",
        "glory" to "glória",
        "power" to "poder",
        "kingdom" to "reino",
        "righteousness" to "justiça",
        "justice" to "justiça",
        "mercy" to "misericórdia",
        "sin" to "pecado",
        "sins" to "pecados",
        "law" to "lei",
        "covenant" to "aliança",
        "salvation" to "salvação",
        "blood" to "sangue",
        "flesh" to "carne",
        "soul" to "alma",
        "heart" to "coração",
        "father" to "Pai",
        "son" to "Filho",
        "sons" to "filhos",
        "daughter" to "filha",
        "man" to "homem",
        "men" to "homens",
        "woman" to "mulher",
        "child" to "criança / filho",
        "children" to "filhos",
        "people" to "povo",
        "nation" to "nação",
        "nations" to "nações",
        "world" to "mundo",
        "king" to "rei",
        "kings" to "reis",
        "servant" to "servo",
        "servants" to "servos",
        "prophet" to "profeta",
        "priest" to "sacerdote",
        "angel" to "anjo",
        "shepherd" to "pastor",
        "lamb" to "cordeiro",
        "house" to "casa",
        "city" to "cidade",
        "temple" to "templo",
        "way" to "caminho",
        "path" to "vereda",
        "name" to "nome",
        "day" to "dia",
        "days" to "dias",
        "night" to "noite",
        "water" to "água",
        "waters" to "águas",
        "fire" to "fogo",
        "sea" to "mar",
        "mountain" to "monte",
        "said" to "disse",
        "say" to "dizer",
        "saying" to "dizendo",
        "spoke" to "falou",
        "speak" to "falar",
        "saw" to "viu",
        "see" to "ver",
        "heard" to "ouviu",
        "hear" to "ouvir",
        "knew" to "conheceu",
        "know" to "conhecer",
        "came" to "veio",
        "come" to "vir",
        "went" to "foi",
        "go" to "ir",
        "gave" to "deu",
        "give" to "dar",
        "took" to "tomou",
        "take" to "tomar",
        "sent" to "enviou",
        "send" to "enviar",
        "called" to "chamou",
        "call" to "chamar",
        "was" to "era / estava",
        "were" to "eram / estavam",
        "is" to "é / está",
        "are" to "são / estão",
        "be" to "ser / estar",
        "became" to "tornou-se",
        "good" to "bom",
        "evil" to "mau",
        "wicked" to "ímpio",
        "righteous" to "justo",
        "great" to "grande",
        "small" to "pequeno",
        "eternal" to "eterno",
        "behold" to "eis",
        "amen" to "amém",
        "truly" to "em verdade",
        "therefore" to "portanto",
        "because" to "porque",
        "until" to "até",
        "before" to "antes / diante",
        "after" to "depois",
        "he" to "ele",
        "him" to "ele",
        "his" to "seu / dele",
        "she" to "ela",
        "her" to "dela / ela",
        "they" to "eles",
        "them" to "eles",
        "their" to "seu / deles",
        "we" to "nós",
        "us" to "nós",
        "our" to "nosso",
        "you" to "tu / vós",
        "your" to "teu / vosso",
        "i" to "eu",
        "me" to "mim",
        "my" to "meu",
        "one" to "um",
        "two" to "dois",
        "three" to "três",
        "seven" to "sete",
        "brother" to "irmão",
        "brothers" to "irmãos",
        "church" to "igreja",
        "gospel" to "evangelho",
        "cross" to "cruz",
        "prayer" to "oração",
        "praise" to "louvor",
        "blessed" to "bem-aventurado",
        "blessing" to "bênção",
        "promise" to "promessa",
        "wisdom" to "sabedoria",
        "fear" to "temor",
        "eye" to "olho",
        "eyes" to "olhos",
        "hand" to "mão",
        "hands" to "mãos",
        "voice" to "voz",
        "face" to "rosto",
        "mouth" to "boca",
        "time" to "tempo",
        "work" to "obra",
        "works" to "obras",
        "place" to "lugar",
        "bread" to "pão",
        "wine" to "vinho",
        "oil" to "azeite",
        "gold" to "ouro",
        "silver" to "prata",
        "stone" to "pedra",
        "tree" to "árvore",
        "fruit" to "fruto",
        "seed" to "semente",
        "sword" to "espada",
        "throne" to "trono",
        "crown" to "coroa",
        "judgment" to "juízo",
        "repentance" to "arrependimento",
        "forgiveness" to "perdão",
        "resurrection" to "ressurreição",
        "redemption" to "redenção",
        "sanctification" to "santificação",
        "abide" to "permanecer",
        "dwell" to "habitar",
        "witness" to "testemunho",
        "disciple" to "discípulo",
        "disciples" to "discípulos",
        "apostle" to "apóstolo",
        "answered" to "respondeu",
        "answer" to "responder",
        "asked" to "perguntou",
        "commanded" to "ordenou",
        "written" to "escrito",
        "fulfilled" to "cumprido",
        "believed" to "creu",
        "believe" to "crer",
        "loved" to "amou",
        "received" to "recebeu",
        "receive" to "receber",
        "walked" to "andou",
        "walk" to "andar",
        "entered" to "entrou",
        "departed" to "partiu",
        "returned" to "voltou",
        "died" to "morreu",
        "rose" to "ressuscitou / levantou-se",
        "lifted" to "ergueu",
        "opened" to "abriu",
        "blessed be" to "bendito seja",
        "son of man" to "Filho do Homem",
        "son of god" to "Filho de Deus",
        "kingdom of god" to "Reino de Deus",
        "kingdom of heaven" to "Reino dos Céus",
        "holy spirit" to "Espírito Santo",
        "most high" to "Altíssimo",
        "almighty" to "Todo-Poderoso"
    )

    private val portugueseMarkers: Set<String> = buildSet {
        addAll(
            listOf(
                "que", "para", "com", "uma", "uns", "umas", "dos", "das", "pelo", "pela", "pelos", "pelas",
                "como", "mais", "mas", "também", "tambem", "sobre", "entre", "deus", "senhor", "cristo",
                "jesus", "espírito", "espirito", "palavra", "palavras", "verbo", "reino", "graça", "graca",
                "fé", "amor", "pecado", "pecados", "salvação", "salvacao", "aliança", "alianca", "versículo",
                "versiculo", "capítulo", "capitulo", "escritura", "profeta", "igreja", "evangelho", "santo",
                "eterno", "poder", "glória", "gloria", "justiça", "justica", "misericórdia", "misericordia",
                "coração", "coracao", "alma", "céu", "ceu", "céus", "ceus", "terra", "luz", "trevas", "vida",
                "morte", "verdade", "caminho", "vereda", "filho", "filhos", "filha", "pai", "irmão", "irmao",
                "irmãos", "irmaos", "casa", "cidade", "templo", "dia", "dias", "noite", "água", "agua",
                "águas", "aguas", "fogo", "mar", "monte", "rei", "reis", "povo", "homem", "homens", "mulher",
                "quando", "onde", "porque", "pois", "assim", "então", "entao", "aqui", "deste", "desta",
                "neste", "nesta", "nesse", "nessa", "aquele", "aquela", "aqueles", "todos", "todas", "todo",
                "toda", "cada", "muito", "muitos", "sempre", "nunca", "antes", "depois", "diante", "contra",
                "através", "atraves", "isto", "isso", "aquilo", "não", "nao", "são", "sao", "está", "esta",
                "estão", "estao", "foram", "seja", "sejam", "era", "eram", "estava", "estavam", "ser", "estar",
                "tornou", "significa", "refere", "indica", "designa", "expressão", "sentido", "literalmente",
                "figuradamente", "propriamente", "originalmente", "derivado", "raiz", "substantivo", "adjetivo",
                "advérbio", "preposição", "conjunção", "partícula", "pronome", "masculino", "feminino",
                "hebraico", "grego", "léxico", "morfologia", "origem", "uso", "nota", "comentário", "completo",
                "criou", "criar", "fez", "fazer", "disse", "dizer", "dizendo", "falou", "falar", "viu", "ver",
                "ouviu", "ouvir", "conheceu", "conhecer", "veio", "vir", "foi", "ir", "deu", "dar", "tomou",
                "tomar", "enviou", "enviar", "chamou", "chamar", "bom", "mau", "ímpio", "justo", "grande",
                "pequeno", "eis", "amém", "portanto", "até", "ele", "ela", "eles", "elas", "nós", "nosso",
                "nossa", "teu", "tua", "vosso", "vossa", "eu", "mim", "meu", "minha", "um", "dois", "três",
                "sete", "servo", "servos", "sacerdote", "anjo", "pastor", "cordeiro", "nome", "sangue", "carne",
                "nação", "nações", "mundo", "oração", "louvor", "bênção", "promessa", "sabedoria", "temor",
                "olho", "olhos", "mão", "mãos", "voz", "rosto", "boca", "tempo", "obra", "obras", "lugar",
                "pão", "vinho", "azeite", "ouro", "prata", "pedra", "árvore", "fruto", "semente", "espada",
                "trono", "coroa", "juízo", "arrependimento", "perdão", "ressurreição", "redenção",
                "santificação", "permanecer", "habitar", "testemunho", "discípulo", "discípulos", "apóstolo",
                "respondeu", "responder", "perguntou", "ordenou", "escrito", "cumprido", "creu", "crer",
                "amou", "recebeu", "receber", "andou", "andar", "entrou", "partiu", "voltou", "morreu",
                "ergueu", "abriu", "desde", "dentro", "fora", "qual", "quem", "este", "estes"
            )
        )
        // Also add all words present in Portuguese values of quickBiblicalGlossary
        quickBiblicalGlossary.values.forEach { ptVal ->
            ptVal.lowercase(Locale.ROOT)
                .split(Regex("[^a-zà-ÿ]+"))
                .filter { it.length >= 2 }
                .forEach { add(it) }
        }
    }

    // Ambiguous 1-2 letter keys that exist in both PT and EN
    private val ambiguousShortKeys = setOf("a", "no", "in", "or", "me", "i")

    private val nonWordSplitRegex = Regex("[^a-zà-ÿ]+")
    private val labelPrefixRegex = Regex(
        "^(?:Comentário|Nota|Definição|Etimologia|Uso|Glossário|Fonte|Resumo|Morfologia|Introdução)\\s*[:\\-]\\s*",
        RegexOption.IGNORE_CASE
    )
    private val tokenWordRegex = Regex("[A-Za-z']+")
    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+")
    private val deterministicPhraseRules: List<Pair<Regex, String>> = listOf(
        Regex("\\bin the beginning\\b", RegexOption.IGNORE_CASE) to "no princípio",
        Regex("\\bson of man\\b", RegexOption.IGNORE_CASE) to "Filho do Homem",
        Regex("\\bson of god\\b", RegexOption.IGNORE_CASE) to "Filho de Deus",
        Regex("\\bchildren of israel\\b", RegexOption.IGNORE_CASE) to "filhos de Israel",
        Regex("\\bholy spirit\\b", RegexOption.IGNORE_CASE) to "Espírito Santo",
        Regex("\\bkingdom of god\\b", RegexOption.IGNORE_CASE) to "Reino de Deus",
        Regex("\\bkingdom of heaven\\b", RegexOption.IGNORE_CASE) to "Reino dos Céus",
        Regex("\\bmost high\\b", RegexOption.IGNORE_CASE) to "Altíssimo",
        Regex("\\blord of hosts\\b", RegexOption.IGNORE_CASE) to "Senhor dos Exércitos",
        Regex("\\bword of the lord\\b", RegexOption.IGNORE_CASE) to "palavra do Senhor",
        Regex("\\ba primitive root\\b", RegexOption.IGNORE_CASE) to "raiz primitiva",
        Regex("\\bproperly,\\b", RegexOption.IGNORE_CASE) to "propriamente,",
        Regex("\\bfiguratively,\\b", RegexOption.IGNORE_CASE) to "figuradamente,",
        Regex("\\bliterally,\\b", RegexOption.IGNORE_CASE) to "literalmente,",
        Regex("\\bby implication\\b", RegexOption.IGNORE_CASE) to "por implicação",
        Regex("\\bi\\.e\\.\\b", RegexOption.IGNORE_CASE) to "isto é",
        Regex("\\be\\.g\\.\\b", RegexOption.IGNORE_CASE) to "por exemplo",
        Regex("\\bfrom\\s+([HG]\\d{1,5})\\b", RegexOption.IGNORE_CASE) to "derivado de $1",
        Regex("\\bsee\\s+([HG]\\d{1,5})\\b", RegexOption.IGNORE_CASE) to "ver $1",
        Regex("\\bcompare\\s+([HG]\\d{1,5})\\b", RegexOption.IGNORE_CASE) to "comparar com $1",
        Regex("\\bto\\s+be\\s+", RegexOption.IGNORE_CASE) to "ser "
    )

    // Common English suffixes/patterns rarely appearing in Portuguese
    private val englishPatternRegex = Regex(
        "\\b(?:[a-z]{3,}(?:ing|tion|sion|ment|ness|ship|less|ful|ward|wards|ously|ingly|edly|ght|ough|wh[a-z]+)|th[aeiou][a-z]*)\\b",
        RegexOption.IGNORE_CASE
    )

    fun looksLikeEnglish(text: String): Boolean {
        val clean = text.trim()
        if (clean.length < 2) return false
        if (!clean.any { it in 'a'..'z' || it in 'A'..'Z' }) return false

        val lower = clean.lowercase(Locale.ROOT)
        // If the exact string is an unambiguous English glossary entry and NOT already a Portuguese word
        if (lower in quickBiblicalGlossary && lower !in ambiguousShortKeys && lower !in portugueseMarkers) {
            return true
        }

        // Strip common Portuguese label prefixes before analyzing the body
        val body = clean.replace(labelPrefixRegex, "").trim()
        if (body.length < 2) return false

        val tokens = body.lowercase(Locale.ROOT).split(nonWordSplitRegex).filter { it.length >= 2 }
        if (tokens.isEmpty()) return false

        var enHits = 0
        var ptHits = 0
        for (t in tokens) {
            if (t in portugueseMarkers) ptHits++
            if (t in englishMarkers && t !in portugueseMarkers) enHits++
        }
        val enPatternHits = englishPatternRegex.findAll(body).count()
        val ptSuffixHits = portugueseSuffixRegex.findAll(body).count()
        val hasStrictPt = strictPtDiacritics.containsMatchIn(body)
        val hasGeneralPt = generalPtDiacritics.containsMatchIn(body)

        // If it has Portuguese diacritics or Portuguese suffixes/markers, and Portuguese outweighs English
        if ((hasStrictPt || hasGeneralPt || ptSuffixHits > 0) && (ptHits + ptSuffixHits >= enHits)) {
            return false
        }
        if (ptHits > 0 && ptHits >= enHits && enPatternHits == 0) {
            return false
        }

        // Clear English dominance
        if (enHits >= 2 && enHits > ptHits + ptSuffixHits) return true
        if (enHits + enPatternHits >= 3 && ptHits == 0 && !hasStrictPt) return true
        if (!hasStrictPt && !hasGeneralPt && enPatternHits >= 2 && ptHits == 0) return true

        // Short phrases / interlinear glosses (1-5 words): only treat as English if it has explicit English markers/patterns
        if (tokens.size <= 5 && !hasStrictPt && !hasGeneralPt && ptHits == 0 && ptSuffixHits == 0) {
            if (enHits >= 1 || enPatternHits >= 1) return true
        }
        return false
    }

    suspend fun ensureModelReady(allowNetworkDownload: Boolean = false): Boolean {
        if (modelReady.get()) return true
        return modelMutex.withLock {
            if (modelReady.get()) return@withLock true

            val alreadyDownloaded = isModelDownloadedLocally(TranslateLanguage.PORTUGUESE) &&
                isModelDownloadedLocally(TranslateLanguage.ENGLISH)
            if (alreadyDownloaded) {
                modelReady.set(true)
                return@withLock true
            }

            // Never trigger an automatic network download on app startup or normal offline reading
            if (!allowNetworkDownload) {
                return@withLock false
            }

            repeat(2) { attempt ->
                val ok = withContext(Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(45_000L) {
                        suspendCancellableCoroutine<Boolean> { cont ->
                            val conditions = DownloadConditions.Builder().build()
                            getOrCreateTranslator().downloadModelIfNeeded(conditions)
                                .addOnSuccessListener {
                                    if (cont.isActive) cont.resume(true)
                                }
                                .addOnFailureListener {
                                    if (cont.isActive) cont.resume(false)
                                }
                        }
                    } ?: false
                }
                if (ok) {
                    modelReady.set(true)
                    return@withLock true
                }
                if (attempt == 0) delay(600L)
            }
            false
        }
    }

    private suspend fun isModelDownloadedLocally(languageCode: String): Boolean = withContext(Dispatchers.IO) {
        kotlinx.coroutines.withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val model = TranslateRemoteModel.Builder(languageCode).build()
                RemoteModelManager.getInstance().isModelDownloaded(model)
                    .addOnSuccessListener { downloaded ->
                        if (cont.isActive) cont.resume(downloaded)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(false)
                    }
            }
        } ?: false
    }

    /**
     * Tradutor determinístico offline instantâneo (0ms, zero rede/ML Kit) para glosas,
     * verbetes léxicos Strong e notas exegéticas caso o modelo neural ML Kit não esteja baixado.
     */
    fun translateOfflineDeterministic(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return raw

        val lower = text.lowercase(Locale.ROOT)
        if (lower !in ambiguousShortKeys) {
            quickBiblicalGlossary[lower]?.let { return it }
        }
        phraseCache[text]?.let { return it }

        var working = text
        for ((pattern, replacement) in deterministicPhraseRules) {
            working = pattern.replace(working, replacement)
        }

        val result = tokenWordRegex.replace(working) { matchResult ->
            val word = matchResult.value
            val lWord = word.lowercase(Locale.ROOT)
            val mapped = quickBiblicalGlossary[lWord]
                ?: extraLexicalDictionary[lWord]
                ?: stripSuffixAndLookup(lWord)
            if (mapped != null) {
                val cleanPt = mapped.substringBefore(" / ").trim()
                if (word[0].isUpperCase() && cleanPt.isNotEmpty()) {
                    cleanPt.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                } else {
                    cleanPt
                }
            } else {
                word
            }
        }
        if (text.length <= 240 && result != text) {
            phraseCache[text] = result
        }
        return result
    }

    private fun stripSuffixAndLookup(lWord: String): String? {
        if (lWord.length > 4 && lWord.endsWith("s")) {
            val base = lWord.dropLast(1)
            (quickBiblicalGlossary[base] ?: extraLexicalDictionary[base])?.let { return it }
        }
        if (lWord.length > 5 && lWord.endsWith("ing")) {
            val base = lWord.dropLast(3)
            (quickBiblicalGlossary[base] ?: extraLexicalDictionary[base]
                ?: quickBiblicalGlossary["${base}e"] ?: extraLexicalDictionary["${base}e"])?.let { return it }
        }
        if (lWord.length > 4 && lWord.endsWith("ed")) {
            val base = lWord.dropLast(2)
            (quickBiblicalGlossary[base] ?: extraLexicalDictionary[base]
                ?: quickBiblicalGlossary["${base}e"] ?: extraLexicalDictionary["${base}e"])?.let { return it }
        }
        return null
    }

    private val extraLexicalDictionary: Map<String, String> = mapOf(
        "chief" to "chefe",
        "leader" to "líder",
        "ruler" to "governante",
        "prince" to "príncipe",
        "judge" to "juiz",
        "elder" to "ancião",
        "master" to "mestre",
        "teacher" to "mestre",
        "rabbi" to "rabi",
        "scribe" to "escriba",
        "pharisee" to "fariseu",
        "witness" to "testemunha",
        "enemy" to "inimigo",
        "friend" to "amigo",
        "neighbor" to "próximo",
        "stranger" to "estrangeiro",
        "widow" to "viúva",
        "fatherless" to "órfão",
        "poor" to "pobre",
        "rich" to "rico",
        "wise" to "sábio",
        "fool" to "insensato",
        "foolish" to "insensato",
        "sinner" to "pecador",
        "saint" to "santo",
        "believer" to "crente",
        "head" to "cabeça",
        "ear" to "ouvido",
        "ears" to "ouvidos",
        "lip" to "lábio",
        "lips" to "lábios",
        "tongue" to "língua",
        "neck" to "pescoço",
        "arm" to "braço",
        "arms" to "braços",
        "finger" to "dedo",
        "foot" to "pé",
        "feet" to "pés",
        "knee" to "joelho",
        "bone" to "osso",
        "bones" to "ossos",
        "mind" to "mente",
        "breath" to "fôlego",
        "life" to "vida",
        "strength" to "força",
        "might" to "força",
        "mighty" to "poderoso",
        "strong" to "forte",
        "weak" to "fraco",
        "sun" to "sol",
        "moon" to "lua",
        "star" to "estrela",
        "stars" to "estrelas",
        "cloud" to "nuvem",
        "clouds" to "nuvens",
        "wind" to "vento",
        "rain" to "chuva",
        "storm" to "tempestade",
        "river" to "rio",
        "brook" to "ribeiro",
        "well" to "poço",
        "fountain" to "fonte",
        "spring" to "manancial",
        "hill" to "colina",
        "valley" to "vale",
        "wilderness" to "deserto",
        "desert" to "deserto",
        "field" to "campo",
        "garden" to "jardim",
        "vine" to "videira",
        "vineyard" to "vinha",
        "rock" to "rocha",
        "dust" to "pó",
        "sand" to "areia",
        "ground" to "solo",
        "iron" to "ferro",
        "bronze" to "bronze",
        "brass" to "bronze",
        "wood" to "madeira",
        "tent" to "tenda",
        "tabernacle" to "tabernáculo",
        "sanctuary" to "santuário",
        "altar" to "altar",
        "ark" to "arca",
        "gate" to "porta",
        "door" to "porta",
        "wall" to "muro",
        "tower" to "torre",
        "palace" to "palácio",
        "prison" to "prisão",
        "tomb" to "sepulcro",
        "grave" to "sepultura",
        "sheol" to "Seol",
        "hades" to "Hades",
        "offering" to "oferta",
        "sacrifice" to "sacrifício",
        "incense" to "incenso",
        "sabbath" to "sábado",
        "passover" to "Páscoa",
        "feast" to "festa",
        "fast" to "jejum",
        "oath" to "juramento",
        "vow" to "voto",
        "sign" to "sinal",
        "wonder" to "prodígio",
        "miracle" to "milagre",
        "vision" to "visão",
        "dream" to "sonho",
        "prophecy" to "profecia",
        "parable" to "parábola",
        "psalm" to "salmo",
        "song" to "cântico",
        "hymn" to "hino",
        "epistle" to "epístola",
        "letter" to "carta",
        "scroll" to "rolo",
        "book" to "livro",
        "commandment" to "mandamento",
        "commandments" to "mandamentos",
        "statute" to "estatuto",
        "ordinance" to "ordenança",
        "precept" to "preceito",
        "decree" to "decreto",
        "testimony" to "testemunho",
        "iniquity" to "iniquidade",
        "transgression" to "transgressão",
        "guilt" to "culpa",
        "shame" to "vergonha",
        "wrath" to "ira",
        "anger" to "ira",
        "vengeance" to "vingança",
        "punishment" to "castigo",
        "curse" to "maldição",
        "grace" to "graça",
        "favor" to "favor",
        "kindness" to "bondade",
        "lovingkindness" to "benignidade",
        "compassion" to "compaixão",
        "pity" to "piedade",
        "patience" to "paciência",
        "longsuffering" to "longanimidade",
        "goodness" to "bondade",
        "faithfulness" to "fidelidade",
        "meekness" to "mansidão",
        "humility" to "humildade",
        "holiness" to "santidade",
        "purity" to "pureza",
        "knowledge" to "conhecimento",
        "understanding" to "entendimento",
        "counsel" to "conselho",
        "honor" to "honra",
        "majesty" to "majestade",
        "splendor" to "esplendor",
        "beauty" to "formosura",
        "riches" to "riquezas",
        "wealth" to "riqueza",
        "inheritance" to "herança",
        "portion" to "porção",
        "reward" to "galardão",
        "gift" to "dom",
        "rest" to "descanso",
        "comfort" to "consolo",
        "deliverance" to "livramento",
        "victory" to "vitória",
        "healing" to "cura",
        "liberty" to "liberdade",
        "freedom" to "liberdade",
        "reconcile" to "reconciliar",
        "justify" to "justificar",
        "redeem" to "redimir",
        "save" to "salvar",
        "heal" to "curar",
        "cleanse" to "purificar",
        "forgive" to "perdoar",
        "bless" to "abençoar",
        "praise" to "louvar",
        "worship" to "adorar",
        "pray" to "orar",
        "rejoice" to "regozijar-se",
        "trust" to "confiar",
        "obey" to "obedecer",
        "keep" to "guardar",
        "serve" to "servir",
        "follow" to "seguir",
        "seek" to "buscar",
        "find" to "achar",
        "ask" to "pedir",
        "knock" to "bater",
        "open" to "abrir",
        "shut" to "fechar",
        "close" to "fechar",
        "bind" to "atar",
        "loose" to "desatar",
        "build" to "edificar",
        "plant" to "plantar",
        "sow" to "semear",
        "reap" to "ceifar",
        "gather" to "ajuntar",
        "scatter" to "espalhar",
        "lead" to "guiar",
        "guide" to "guiar",
        "feed" to "apascentar",
        "teach" to "ensinar",
        "preach" to "pregar",
        "proclaim" to "proclamar",
        "declare" to "declarar",
        "testify" to "testificar",
        "write" to "escrever",
        "read" to "ler",
        "judge" to "julgar",
        "rule" to "governar",
        "reign" to "reinar",
        "fight" to "pelejar",
        "overcome" to "vencer",
        "conquer" to "conquistar",
        "destroy" to "destruir",
        "kill" to "matar",
        "slay" to "matar",
        "smite" to "ferir",
        "strike" to "ferir",
        "cast" to "lançar",
        "throw" to "lançar",
        "fall" to "cair",
        "rise" to "levantar-se",
        "arise" to "levantar-se",
        "stand" to "permanecer",
        "sit" to "assentar-se",
        "lie" to "deitar-se",
        "sleep" to "dormir",
        "awake" to "despertar",
        "weep" to "chorar",
        "mourn" to "prantear",
        "cry" to "clamar",
        "shout" to "bradar",
        "sing" to "cantar",
        "eat" to "comer",
        "drink" to "beber",
        "live" to "viver",
        "die" to "morrer",
        "bear" to "dar à luz / suportar",
        "beget" to "gerar",
        "born" to "nascido",
        "turn" to "converter-se / voltar",
        "return" to "retornar",
        "depart" to "partir",
        "flee" to "fugir",
        "enter" to "entrar",
        "pass" to "passar",
        "ascend" to "subir",
        "descend" to "descer",
        "lift" to "erguer",
        "bring" to "trazer",
        "carry" to "levar",
        "put" to "colocar",
        "set" to "pôr",
        "place" to "colocar",
        "hold" to "segurar",
        "touch" to "tocar",
        "look" to "olhar",
        "behold" to "contemplar",
        "watch" to "vigiar",
        "listen" to "escutar",
        "remember" to "lembrar",
        "forget" to "esquecer",
        "think" to "pensar",
        "consider" to "considerar",
        "understand" to "compreender",
        "hate" to "odiar",
        "desire" to "desejar",
        "delight" to "deleitar-se",
        "choose" to "escolher",
        "elect" to "eleito",
        "chosen" to "escolhido",
        "anoint" to "ungir",
        "anointed" to "ungido",
        "baptize" to "batizar",
        "baptism" to "batismo",
        "crucify" to "crucificar",
        "suffer" to "sofrer",
        "endure" to "perseverar",
        "wait" to "esperar",
        "tarry" to "aguardar",
        "remain" to "permanecer",
        "continue" to "continuar",
        "finish" to "consumar",
        "complete" to "completar",
        "fulfill" to "cumprir",
        "true" to "verdadeiro",
        "false" to "falso",
        "faithful" to "fiel",
        "just" to "justo",
        "pure" to "puro",
        "clean" to "limpo",
        "unclean" to "impuro",
        "new" to "novo",
        "old" to "antigo",
        "ancient" to "antigo",
        "first" to "primeiro",
        "last" to "último",
        "high" to "alto",
        "low" to "baixo",
        "deep" to "profundo",
        "wide" to "amplo",
        "narrow" to "estreito",
        "long" to "longo",
        "short" to "curto",
        "full" to "cheio",
        "empty" to "vazio",
        "dead" to "morto",
        "alive" to "vivo",
        "living" to "vivente",
        "blessed" to "bem-aventurado",
        "cursed" to "maldito",
        "beloved" to "amado",
        "only" to "único",
        "begotten" to "unigênito",
        "heavenly" to "celestial",
        "earthly" to "terreno",
        "spiritual" to "espiritual",
        "carnal" to "carnal",
        "divine" to "divino",
        "human" to "humano",
        "royal" to "real",
        "sacred" to "sagrado",
        "secret" to "secreto",
        "hidden" to "oculto",
        "revealed" to "revelado",
        "known" to "conhecido",
        "unknown" to "desconhecido"
    )

    suspend fun translateToPortuguese(
        raw: String,
        force: Boolean = false,
        allowNetworkDownload: Boolean = false
    ): String {
        val text = raw.trim()
        if (text.isEmpty()) return raw

        val lower = text.lowercase(Locale.ROOT)
        if (lower !in ambiguousShortKeys) {
            quickBiblicalGlossary[lower]?.let { return it }
        }
        phraseCache[text]?.let { return it }

        if (!force && !looksLikeEnglish(text)) return raw
        if (!ensureModelReady(allowNetworkDownload = allowNetworkDownload)) {
            return translateOfflineDeterministic(text)
        }

        return withContext(Dispatchers.Default) {
            val chunks = splitIntoChunks(text, maxChars = 900)
            val out = StringBuilder()
            var anySuccess = false
            for (chunk in chunks) {
                val cachedChunk = phraseCache[chunk]
                val translated = cachedChunk ?: translateChunkWithRetry(chunk)?.also {
                    if (chunk.length <= 240) {
                        phraseCache[chunk] = it
                    }
                }
                if (translated != null) {
                    anySuccess = true
                    if (out.isNotEmpty()) out.append('\n')
                    out.append(translated)
                } else {
                    if (out.isNotEmpty()) out.append('\n')
                    out.append(translateOfflineDeterministic(chunk))
                }
            }
            val result = out.toString().trim()
            if (anySuccess && result.isNotEmpty()) {
                if (text.length <= 240) {
                    phraseCache[text] = result
                }
                result
            } else {
                translateOfflineDeterministic(text)
            }
        }
    }

    private suspend fun translateChunkWithRetry(chunk: String): String? {
        val trimmed = chunk.trim()
        if (trimmed.isEmpty()) return ""
        repeat(2) { attempt ->
            val translated = translateMutex.withLock {
                kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                    suspendCancellableCoroutine<String?> { cont ->
                        getOrCreateTranslator().translate(trimmed)
                            .addOnSuccessListener { result ->
                                if (cont.isActive) cont.resume(result.takeIf { it.isNotBlank() })
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }
            }
            if (translated != null) return translated
            if (attempt == 0) delay(200L)
        }
        return null
    }

    private fun splitIntoChunks(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = mutableListOf<String>()
        val paragraphs = text.split("\n")
        val current = StringBuilder()
        for (para in paragraphs) {
            if (para.length > maxChars) {
                if (current.isNotEmpty()) {
                    result.add(current.toString())
                    current.clear()
                }
                val sentences = para.split(sentenceSplitRegex)
                for (sent in sentences) {
                    if (current.length + sent.length + 1 > maxChars && current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(sent)
                }
            } else {
                if (current.length + para.length + 1 > maxChars && current.isNotEmpty()) {
                    result.add(current.toString())
                    current.clear()
                }
                if (current.isNotEmpty()) current.append('\n')
                current.append(para)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    suspend fun translateCommentaryIfNeeded(
        item: VerseCommentary,
        force: Boolean = false,
        allowNetworkDownload: Boolean = false
    ): Pair<VerseCommentary, Boolean> {
        if (!force && (isCommentaryTranslated(item.id) || item.type.endsWith("_PT"))) {
            return item to false
        }
        val needsTitle = force || looksLikeEnglish(item.title)
        val needsContent = force || looksLikeEnglish(item.content)
        if (!needsTitle && !needsContent) {
            markCommentaryTranslated(item.id)
            return item to false
        }

        val newTitle = if (needsTitle) {
            translateToPortuguese(item.title, force = force, allowNetworkDownload = allowNetworkDownload)
        } else {
            item.title
        }
        val newContent = if (needsContent) {
            translateToPortuguese(item.content, force = force, allowNetworkDownload = allowNetworkDownload)
        } else {
            item.content
        }
        val nextType = if (item.type.endsWith("_PT")) item.type else "${item.type}_PT"
        val changed = newTitle != item.title || newContent != item.content || nextType != item.type
        if (changed) {
            markCommentaryTranslated(item.id)
        }
        return item.copy(title = newTitle, content = newContent, type = nextType) to changed
    }

    suspend fun translateStrongEntryIfNeeded(
        entry: StrongEntry,
        force: Boolean = false,
        allowNetworkDownload: Boolean = false
    ): Pair<StrongEntry, Boolean> {
        if (!force && isStrongTranslated(entry.code)) {
            return entry to false
        }
        val needsShort = force || looksLikeEnglish(entry.shortDef)
        val needsDetail = force || looksLikeEnglish(entry.detailedDef)
        val bdbSameAsDetail = entry.bdbThayerDef.trim() == entry.detailedDef.trim()
        val needsBdb = !bdbSameAsDetail && (force || looksLikeEnglish(entry.bdbThayerDef))
        val needsEtym = force || looksLikeEnglish(entry.etymology)
        val needsUsage = force || looksLikeEnglish(entry.usageSummary)

        if (!needsShort && !needsDetail && !needsBdb && !needsEtym && !needsUsage) {
            markStrongTranslated(entry.code)
            return entry to false
        }

        val nextShort = if (needsShort) {
            translateToPortuguese(entry.shortDef, force = force, allowNetworkDownload = allowNetworkDownload)
        } else {
            entry.shortDef
        }
        val nextDetail = if (needsDetail) {
            translateToPortuguese(entry.detailedDef, force = force, allowNetworkDownload = allowNetworkDownload)
        } else {
            entry.detailedDef
        }
        val nextBdb = when {
            bdbSameAsDetail -> nextDetail
            needsBdb -> translateToPortuguese(entry.bdbThayerDef, force = force, allowNetworkDownload = allowNetworkDownload)
            else -> entry.bdbThayerDef
        }
        val nextEtym = if (needsEtym) {
            translateToPortuguese(entry.etymology, force = force, allowNetworkDownload = allowNetworkDownload)
        } else {
            entry.etymology
        }
        val nextUsage = if (needsUsage) {
            translateToPortuguese(entry.usageSummary, force = force, allowNetworkDownload = allowNetworkDownload)
        } else {
            entry.usageSummary
        }

        val changed = nextShort != entry.shortDef ||
            nextDetail != entry.detailedDef ||
            nextBdb != entry.bdbThayerDef ||
            nextEtym != entry.etymology ||
            nextUsage != entry.usageSummary

        markStrongTranslated(entry.code)

        return entry.copy(
            shortDef = nextShort,
            detailedDef = nextDetail,
            bdbThayerDef = nextBdb,
            etymology = nextEtym,
            usageSummary = nextUsage
        ) to changed
    }

    suspend fun translateInterlinearWordIfNeeded(
        word: InterlinearWord,
        allowNetworkDownload: Boolean = false
    ): Pair<InterlinearWord, Boolean> {
        val rawGloss = word.glossPt.trim()
        if (rawGloss.isEmpty()) return word to false

        val lower = rawGloss.lowercase(Locale.ROOT)
        if (lower !in ambiguousShortKeys) {
            quickBiblicalGlossary[lower]?.let { quick ->
                return word.copy(glossPt = quick) to (quick != word.glossPt)
            }
        }
        phraseCache[rawGloss]?.let { cached ->
            return word.copy(glossPt = cached) to (cached != word.glossPt)
        }

        if (!looksLikeEnglish(rawGloss)) return word to false

        val translated = translateToPortuguese(rawGloss, allowNetworkDownload = allowNetworkDownload).take(44)
        phraseCache[rawGloss] = translated
        return word.copy(glossPt = translated) to (translated != word.glossPt)
    }
}
