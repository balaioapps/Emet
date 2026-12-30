package com.example.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.VerseCommentary
import com.example.data.repository.EmetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class GitHubCatalogCategory(val label: String) {
    PT_BIBLES("Bíblias PT-BR"),
    COMMENTARIES("Comentários"),
    ORIGINALS("Originais & Interlinear"),
    LEXICONS_XREFS("Léxicos & Referências")
}

data class GitHubCatalogItem(
    val id: String,
    val shortName: String,
    val title: String,
    val subtitle: String,
    val category: GitHubCatalogCategory,
    val approxSizeLabel: String,
    val directUrls: List<String> = emptyList(),
    val multiPartUrlGroups: List<List<String>> = emptyList(),
    val repoDirectoryHint: String? = null,
    val repoSearchSpecs: List<RepoSearchSpec> = emptyList(),
    val forcedPreset: KnownBiblePreset? = null,
    val isInStarterPack: Boolean = false,
    val isInStudiesPack: Boolean = false,
    val isMultiPartCollection: Boolean = false,
    val completeVerseThreshold: Int = 28_000,
    val helloAoTranslationSlug: String? = null,
    val translationSearchKeywords: List<String> = emptyList(),
    val helloAoCommentarySlug: String? = null,
    val commentarySearchKeywords: List<String> = emptyList(),
    val commentarySourceLabel: String? = null
) {
    val isMandatoryCompletePack: Boolean
        get() = isInStarterPack
}

data class RepoSearchSpec(
    val ownerRepo: String,
    val preferredExtensions: List<String>,
    val nameMatchers: List<String>
)

data class GitHubRepoFile(
    val path: String,
    val fileName: String,
    val sizeBytes: Long,
    val rawUrl: String,
    val extension: String
)

object GitHubLibraryDownloader {

    private const val USER_AGENT = "EmetBibleStudyApp/3.1 (Android)"
    private val supportedExtensions = setOf("sqlite", "sqlite3", "db", "bblx", "json", "tsv", "txt", "csv", "zip", "gz")

    // Standard USFM / HelloAO 3-letter book codes -> canonical 1..66 bookId
    private val usfmBookMap: Map<String, Int> = mapOf(
        "GEN" to 1, "EXO" to 2, "LEV" to 3, "NUM" to 4, "DEU" to 5, "JOS" to 6, "JDG" to 7, "RUT" to 8,
        "1SA" to 9, "2SA" to 10, "1KI" to 11, "2KI" to 12, "1CH" to 13, "2CH" to 14, "EZR" to 15, "NEH" to 16,
        "EST" to 17, "JOB" to 18, "PSA" to 19, "PRO" to 20, "ECC" to 21, "SNG" to 22, "ISA" to 23, "JER" to 24,
        "LAM" to 25, "EZK" to 26, "DAN" to 27, "HOS" to 28, "JOL" to 29, "AMO" to 30, "OBA" to 31, "JON" to 32,
        "MIC" to 33, "NAM" to 34, "HAB" to 35, "ZEP" to 36, "HAG" to 37, "ZEC" to 38, "MAL" to 39,
        "MAT" to 40, "MRK" to 41, "LUK" to 42, "JHN" to 43, "ACT" to 44, "ROM" to 45, "1CO" to 46, "2CO" to 47,
        "GAL" to 48, "EPH" to 49, "PHP" to 50, "COL" to 51, "1TH" to 52, "2TH" to 53, "1TI" to 54, "2TI" to 55,
        "TIT" to 56, "PHM" to 57, "HEB" to 58, "JAS" to 59, "1PE" to 60, "2PE" to 61, "1JN" to 62, "2JN" to 63,
        "3JN" to 64, "JUD" to 65, "REV" to 66
    )

    private fun stepBibleOriginalPartUrls(prefix: String, range: String, description: String): List<String> {
        val folder = "Translators%20Amalgamated%20OT%2BNT"
        val baseFile = "$prefix%20$range%20-%20$description%20-%20STEPBible.org"
        return listOf(
            "https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master/$folder/$baseFile%20CC-BY.txt",
            "https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master/$folder/$baseFile%20CC%20BY.txt",
            "https://cdn.jsdelivr.net/gh/STEPBible/STEPBible-Data@master/$folder/$baseFile%20CC-BY.txt",
            "https://cdn.jsdelivr.net/gh/STEPBible/STEPBible-Data@master/$folder/$baseFile%20CC%20BY.txt"
        )
    }

    val officialCatalog: List<GitHubCatalogItem> = listOf(
        // --- BÍBLIAS EM PORTUGUÊS ---
        GitHubCatalogItem(
            id = EmetSeedCatalog.KJF_ID,
            shortName = "King James Fiel",
            title = "King James Fiel 1611 (KJF · Padrão)",
            subtitle = "66 livros completos · edição fiel ao texto de 1611 em português (padrão do app)",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,6 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sql/KJF.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/inst/sql/KJF.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/KJF.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/KJF.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/KJF.sqlite",
                "https://cdn.jsdelivr.net/gh/damarals/biblias@master/inst/sql/KJF.sqlite",
                "https://cdn.jsdelivr.net/gh/damarals/biblias@master/sqlite/KJF.sqlite"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("kjf"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "KJF" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "NVI",
            shortName = "NVI",
            title = "Nova Versão Internacional (NVI)",
            subtitle = "66 livros completos · 31.102 versículos em português contemporâneo",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,5 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/thiagobodruk/biblia/master/json/nvi.json",
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/NVI.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/NVI.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/NVI.sqlite"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("nvi")),
                RepoSearchSpec("thiagobodruk/biblia", listOf("json"), listOf("nvi"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "NVI" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "NVT",
            shortName = "NVT",
            title = "Nova Versão Transformadora (NVT)",
            subtitle = "66 livros completos · clareza e fidelidade para leitura e púlpito",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,6 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/NVT.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/NVT.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/NVT.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/json/NVT.json",
                "https://raw.githubusercontent.com/barretogustavo/smart-bible-versions/main/versions/pt/nvt.json"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("nvt")),
                RepoSearchSpec("barretogustavo/smart-bible-versions", listOf("json", "sqlite"), listOf("nvt"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "NVT" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "ARA",
            shortName = "ARA",
            title = "Almeida Revista e Atualizada (ARA)",
            subtitle = "66 livros completos · clássico brasileiro de estudo exegético",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,7 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/ARA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/ARA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/ARA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/json/ARA.json"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("ara")),
                RepoSearchSpec("develop4God/bible_versions", listOf("gz", "sqlite3", "sqlite"), listOf("ara"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "ARA" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "ARC",
            shortName = "ARC",
            title = "Almeida Revista e Corrigida (ARC)",
            subtitle = "66 livros completos · edição tradicional amplamente usada no Brasil",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,6 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/ARC.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/ARC.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/ARC.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/json/ARC.json"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("arc")),
                RepoSearchSpec("develop4God/bible_versions", listOf("gz", "sqlite3", "sqlite"), listOf("arc"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "ARC" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "ACF",
            shortName = "ACF",
            title = "Almeida Corrigida Fiel (ACF)",
            subtitle = "66 livros completos · baseada no Texto Recebido e Massorético",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,5 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/thiagobodruk/biblia/master/json/acf.json",
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/ACF.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/ACF.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/ACF.sqlite"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("acf")),
                RepoSearchSpec("thiagobodruk/biblia", listOf("json"), listOf("acf"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "ACF" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "KJA",
            shortName = "King James Atualizada",
            title = "King James Atualizada (KJA)",
            subtitle = "66 livros completos · edição em português inspirada na tradição King James",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,8 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/KJA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/KJA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/KJA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/json/KJA.json"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("kja", "king")),
                RepoSearchSpec("MaatheusGois/bible", listOf("json"), listOf("kja"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "KJA" },
            isInStarterPack = false
        ),
        GitHubCatalogItem(
            id = "NAA",
            shortName = "NAA",
            title = "Nova Almeida Atualizada (NAA)",
            subtitle = "66 livros completos · revisão contemporânea da tradução de Almeida",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,6 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/NAA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/NAA.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/NAA.sqlite"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("naa"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "NAA" }
        ),
        GitHubCatalogItem(
            id = "NTLH",
            shortName = "NTLH",
            title = "Nova Tradução na Linguagem de Hoje",
            subtitle = "66 livros completos · equivalência dinâmica e leitura acessível",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,5 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/damarals/biblias/master/sqlite/NTLH.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/main/sqlite/NTLH.sqlite",
                "https://raw.githubusercontent.com/damarals/biblias/master/inst/sqlite/NTLH.sqlite"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("damarals/biblias", listOf("sqlite", "json"), listOf("ntlh"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "NTLH" }
        ),
        GitHubCatalogItem(
            id = "AA",
            shortName = "Almeida Antiga",
            title = "Almeida Revisada Imprensa Bíblica (AA)",
            subtitle = "66 livros completos · texto clássico em domínio público",
            category = GitHubCatalogCategory.PT_BIBLES,
            approxSizeLabel = "~4,4 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/thiagobodruk/biblia/master/json/aa.json"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("thiagobodruk/biblia", listOf("json"), listOf("aa"))
            ),
            forcedPreset = OfflineDbImporter.knownPortuguesePresets.first { it.id == "AA" }
        ),

        // --- COMENTÁRIOS TEOLÓGICOS VERSÍCULO A VERSÍCULO ---
        GitHubCatalogItem(
            id = "COMM_MATTHEW_HENRY",
            shortName = "Matthew Henry",
            title = "Comentário Bíblico de Matthew Henry",
            subtitle = "65 livros versículo a versículo · clássico puritano (tradução automática p/ PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "65 livros",
            helloAoCommentarySlug = "matthew-henry",
            commentarySearchKeywords = listOf("matthew", "henry"),
            commentarySourceLabel = "Matthew Henry (Versículo a Versículo)",
            isInStudiesPack = true
        ),
        GitHubCatalogItem(
            id = "COMM_JFB",
            shortName = "Jamieson-Fausset-Brown",
            title = "Comentário Crítico Jamieson, Fausset & Brown",
            subtitle = "66 livros versículo a versículo · exegese histórico-gramatical (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "66 livros",
            helloAoCommentarySlug = "jamieson-fausset-brown",
            commentarySearchKeywords = listOf("jamieson", "fausset", "jfb"),
            commentarySourceLabel = "Jamieson-Fausset-Brown (Versículo a Versículo)",
            isInStudiesPack = true
        ),
        GitHubCatalogItem(
            id = "COMM_JOHN_CALVIN",
            shortName = "João Calvino",
            title = "Comentários de João Calvino (CCEL)",
            subtitle = "48 livros · exegese reformada clássica em domínio público (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "48 livros",
            helloAoCommentarySlug = "john-calvin",
            commentarySearchKeywords = listOf("john-calvin", "calvin"),
            commentarySourceLabel = "João Calvino (Exegese Reformada)"
        ),
        GitHubCatalogItem(
            id = "COMM_SCOFIELD",
            shortName = "Scofield (1917)",
            title = "Notas de Referência Scofield (1917)",
            subtitle = "66 livros · notas clássicas de referência em domínio público (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "66 livros",
            helloAoCommentarySlug = "scofield",
            commentarySearchKeywords = listOf("scofield"),
            commentarySourceLabel = "Scofield 1917 (Notas de Referência)"
        ),
        GitHubCatalogItem(
            id = "COMM_GENEVA",
            shortName = "Bíblia de Genebra (1599)",
            title = "Notas da Bíblia de Genebra (1599)",
            subtitle = "63 livros · notas históricas da Reforma em domínio público (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "63 livros",
            helloAoCommentarySlug = "geneva",
            commentarySearchKeywords = listOf("geneva"),
            commentarySourceLabel = "Bíblia de Genebra 1599 (Notas Históricas)"
        ),
        GitHubCatalogItem(
            id = "COMM_BARNES",
            shortName = "Albert Barnes (NT)",
            title = "Notas do Novo Testamento de Albert Barnes",
            subtitle = "27 livros do NT · exegese prática versículo a versículo (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "27 livros (NT)",
            helloAoCommentarySlug = "barnes",
            commentarySearchKeywords = listOf("barnes"),
            commentarySourceLabel = "Albert Barnes (Novo Testamento)"
        ),
        GitHubCatalogItem(
            id = "COMM_CATENA_AUREA",
            shortName = "Catena Aurea",
            title = "Catena Aurea (Tomás de Aquino)",
            subtitle = "4 Evangelhos · síntese dos Pais da Igreja em domínio público (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "4 Evangelhos",
            helloAoCommentarySlug = "catena",
            commentarySearchKeywords = listOf("catena"),
            commentarySourceLabel = "Catena Aurea (Tomás de Aquino)"
        ),
        GitHubCatalogItem(
            id = "COMM_LUTHER",
            shortName = "Martinho Lutero",
            title = "Comentários Selecionados de Martinho Lutero",
            subtitle = "48 livros · exposições da Reforma em domínio público (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "48 livros",
            helloAoCommentarySlug = "luther",
            commentarySearchKeywords = listOf("luther"),
            commentarySourceLabel = "Martinho Lutero (Notas da Reforma)"
        ),
        GitHubCatalogItem(
            id = "COMM_JOHN_GILL",
            shortName = "John Gill",
            title = "Exposição Bíblica Completa de John Gill",
            subtitle = "66 livros versículo a versículo · tradição reformada e contexto rabínico (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "66 livros",
            helloAoCommentarySlug = "john-gill",
            commentarySearchKeywords = listOf("gill"),
            commentarySourceLabel = "John Gill (Versículo a Versículo)"
        ),
        GitHubCatalogItem(
            id = "COMM_ADAM_CLARKE",
            shortName = "Adam Clarke",
            title = "Comentário Filológico de Adam Clarke",
            subtitle = "66 livros versículo a versículo · análise crítica e histórica (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "66 livros",
            helloAoCommentarySlug = "adam-clarke",
            commentarySearchKeywords = listOf("clarke"),
            commentarySourceLabel = "Adam Clarke (Versículo a Versículo)"
        ),
        GitHubCatalogItem(
            id = "COMM_KEIL_DELITZSCH",
            shortName = "Keil & Delitzsch",
            title = "Comentário do AT de Keil & Delitzsch",
            subtitle = "39 livros do Antigo Testamento · referência acadêmica em hebraico (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "39 livros (AT)",
            helloAoCommentarySlug = "keil-delitzsch",
            commentarySearchKeywords = listOf("keil", "delitzsch"),
            commentarySourceLabel = "Keil & Delitzsch (Exegese do AT)"
        ),
        GitHubCatalogItem(
            id = "COMM_TYNDALE",
            shortName = "Notas Tyndale",
            title = "Notas de Estudo Bíblico Tyndale",
            subtitle = "Notas expositivas e panoramas teológicos versículo a versículo (EN → PT-BR)",
            category = GitHubCatalogCategory.COMMENTARIES,
            approxSizeLabel = "66 livros",
            helloAoCommentarySlug = "tyndale",
            commentarySearchKeywords = listOf("tyndale"),
            commentarySourceLabel = "Notas de Estudo Tyndale"
        ),

        // --- TEXTOS ORIGINAIS COMPLETOS + INTERLINEAR ---
        GitHubCatalogItem(
            id = EmetSeedCatalog.SBLGNT_ID,
            shortName = "Grego NT + Interlinear",
            title = "Novo Testamento Grego Completo (SBLGNT)",
            subtitle = "Todos os 27 livros (7.957 versículos) + interlinear palavra por palavra com Strong e morfologia",
            category = GitHubCatalogCategory.ORIGINALS,
            approxSizeLabel = "~14 MB",
            multiPartUrlGroups = listOf(
                stepBibleOriginalPartUrls("TAGNT", "Mat-Jhn", "Translators%20Amalgamated%20Greek%20NT"),
                stepBibleOriginalPartUrls("TAGNT", "Act-Rev", "Translators%20Amalgamated%20Greek%20NT")
            ),
            repoDirectoryHint = "Translators Amalgamated OT+NT",
            repoSearchSpecs = listOf(
                RepoSearchSpec("STEPBible/STEPBible-Data", listOf("txt", "tsv"), listOf("tagnt"))
            ),
            isMultiPartCollection = true,
            isInStudiesPack = true,
            completeVerseThreshold = 7_500
        ),
        GitHubCatalogItem(
            id = EmetSeedCatalog.WLC_ID,
            shortName = "Hebraico AT + Interlinear",
            title = "Antigo Testamento Hebraico Completo (WLC)",
            subtitle = "Todos os 39 livros (23.145 versículos) + interlinear palavra por palavra com Strong e morfologia",
            category = GitHubCatalogCategory.ORIGINALS,
            approxSizeLabel = "~36 MB",
            multiPartUrlGroups = listOf(
                stepBibleOriginalPartUrls("TAHOT", "Gen-Deu", "Translators%20Amalgamated%20Hebrew%20OT"),
                stepBibleOriginalPartUrls("TAHOT", "Jos-Est", "Translators%20Amalgamated%20Hebrew%20OT"),
                stepBibleOriginalPartUrls("TAHOT", "Job-Sng", "Translators%20Amalgamated%20Hebrew%20OT") +
                    stepBibleOriginalPartUrls("TAHOT", "Job-Song", "Translators%20Amalgamated%20Hebrew%20OT"),
                stepBibleOriginalPartUrls("TAHOT", "Isa-Mal", "Translators%20Amalgamated%20Hebrew%20OT")
            ),
            repoDirectoryHint = "Translators Amalgamated OT+NT",
            repoSearchSpecs = listOf(
                RepoSearchSpec("STEPBible/STEPBible-Data", listOf("txt", "tsv"), listOf("tahot"))
            ),
            isMultiPartCollection = true,
            isInStudiesPack = true,
            completeVerseThreshold = 22_000
        ),

        // --- LÉXICOS STRONG & REFERÊNCIAS CRUZADAS ---
        GitHubCatalogItem(
            id = "LEX_HEB_FULL",
            shortName = "Strong Hebraico",
            title = "Léxico Hebraico Completo (Strong + BDB)",
            subtitle = "Mais de 8.600 verbetes hebraicos e aramaicos completos",
            category = GitHubCatalogCategory.LEXICONS_XREFS,
            approxSizeLabel = "~4,0 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master/Lexicons/TBESH%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Hebrew%20-%20STEPBible.org%20CC%20BY.txt",
                "https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master/Lexicons/TBESH%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Hebrew%20-%20STEPBible.org%20CC-BY.txt",
                "https://cdn.jsdelivr.net/gh/STEPBible/STEPBible-Data@master/Lexicons/TBESH%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Hebrew%20-%20STEPBible.org%20CC%20BY.txt",
                "https://cdn.jsdelivr.net/gh/STEPBible/STEPBible-Data@master/Lexicons/TBESH%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Hebrew%20-%20STEPBible.org%20CC-BY.txt"
            ),
            repoDirectoryHint = "Lexicons",
            repoSearchSpecs = listOf(
                RepoSearchSpec("STEPBible/STEPBible-Data", listOf("txt", "tsv"), listOf("tbesh"))
            ),
            isInStudiesPack = true
        ),
        GitHubCatalogItem(
            id = "LEX_GRK_FULL",
            shortName = "Strong Grego",
            title = "Léxico Grego Completo (Strong + Abbott-Smith)",
            subtitle = "Mais de 5.600 verbetes gregos do Novo Testamento",
            category = GitHubCatalogCategory.LEXICONS_XREFS,
            approxSizeLabel = "~2,5 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master/Lexicons/TBESG%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Greek%20-%20STEPBible.org%20CC%20BY.txt",
                "https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master/Lexicons/TBESG%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Greek%20-%20STEPBible.org%20CC-BY.txt",
                "https://cdn.jsdelivr.net/gh/STEPBible/STEPBible-Data@master/Lexicons/TBESG%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Greek%20-%20STEPBible.org%20CC%20BY.txt",
                "https://cdn.jsdelivr.net/gh/STEPBible/STEPBible-Data@master/Lexicons/TBESG%20-%20Translators%20Brief%20lexicon%20of%20Extended%20Strongs%20for%20Greek%20-%20STEPBible.org%20CC-BY.txt"
            ),
            repoDirectoryHint = "Lexicons",
            repoSearchSpecs = listOf(
                RepoSearchSpec("STEPBible/STEPBible-Data", listOf("txt", "tsv"), listOf("tbesg"))
            ),
            isInStudiesPack = true
        ),
        GitHubCatalogItem(
            id = "TSK_XREF_FULL",
            shortName = "TSK Cruzadas",
            title = "Referências Cruzadas Massivas (TSK)",
            subtitle = "Até 40.000 conexões temáticas do Tesouro de Conhecimento das Escrituras",
            category = GitHubCatalogCategory.LEXICONS_XREFS,
            approxSizeLabel = "~5,5 MB",
            directUrls = listOf(
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/master/sources/extras/cross_references.txt",
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/2025/sources/extras/cross_references.txt"
            ),
            repoSearchSpecs = listOf(
                RepoSearchSpec("scrollmapper/bible_databases", listOf("txt", "tsv", "csv", "sqlite"), listOf("cross_reference"))
            ),
            isInStudiesPack = true
        )
    )

    fun hasNetworkConnection(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun downloadCatalogItem(
        context: Context,
        item: GitHubCatalogItem,
        repository: EmetRepository,
        onProgress: (String, Float?) -> Unit
    ): ImportOutcome = withContext(Dispatchers.IO) {
        // Guard: All 10 PT-BR Bibles are bundled offline in assets — never hit the network for them
        if (item.id.uppercase() in BundledPortugueseStudyInstaller.bundledBibleIds) {
            onProgress("Preparando ${item.shortName}...", 0.5f)
            val ready = repository.ensureBundledTranslationReady(item.id)
            return@withContext ImportOutcome(
                success = ready,
                title = if (ready) "${item.shortName} pronta para leitura!" else "Não foi possível abrir ${item.shortName}",
                details = if (ready) {
                    "Tradução pronta para leitura no aplicativo."
                } else {
                    "Tente novamente."
                },
                importedTranslationIds = if (ready) listOf(item.id.uppercase()) else emptyList()
            )
        }

        if (!hasNetworkConnection(context)) {
            return@withContext ImportOutcome(
                success = false,
                title = "Sem conexão com a internet",
                details = "Conecte-se ao Wi-Fi ou dados móveis para baixar ${item.shortName}."
            )
        }

        if (item.category != GitHubCatalogCategory.PT_BIBLES) {
            onProgress("Preparando tradução automática para Português (PT-BR)...", 0.02f)
            PortugueseTranslator.ensureModelReady(allowNetworkDownload = true)
        }

        // A. Verse-by-verse Theological Commentary downloader
        if (item.helloAoCommentarySlug != null) {
            return@withContext downloadVerseByVerseCommentary(item, repository, onProgress)
        }

        // B. Multi-part collection (Hebrew AT 4 parts or Greek NT 2 parts)
        if (item.isMultiPartCollection) {
            return@withContext downloadMultiPartCatalogItem(context, item, repository, onProgress)
        }

        // C. Direct raw URLs first (fast single-file mirrors)
        for (url in item.directUrls) {
            onProgress("Conectando para baixar ${item.shortName}...", null)
            val fileName = extractFileNameFromUrl(url, "${item.id}.json")
            val downloaded = tryDownloadToCache(context, url, fileName) { downloadedBytes, totalBytes ->
                val frac = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.85f) else null
                val mb = String.format(Locale.US, "%.1f MB", downloadedBytes / (1024.0 * 1024.0))
                val totalLabel = if (totalBytes > 0) String.format(Locale.US, " / %.1f MB", totalBytes / (1024.0 * 1024.0)) else ""
                onProgress("Baixando ${item.shortName} ($mb$totalLabel)...", frac)
            }
            if (downloaded != null) {
                try {
                    onProgress("Salvando ${item.shortName} na biblioteca local...", 0.88f)
                    val outcome = OfflineDbImporter.importDownloadedFile(
                        context = context,
                        file = downloaded,
                        displayName = fileName,
                        repository = repository,
                        sourceTag = "Biblioteca Emet",
                        forcedMeta = item.forcedPreset,
                        onProgress = { stepMsg -> onProgress(stepMsg, 0.92f) }
                    )
                    val meetsThreshold = if (item.category == GitHubCatalogCategory.PT_BIBLES) {
                        repository.getTranslationVerseCount(item.id) >= item.completeVerseThreshold
                    } else {
                        true
                    }
                    if (outcome.success && meetsThreshold) return@withContext outcome
                } finally {
                    downloaded.delete()
                }
            }
        }

        // C2. Static CDN translation fallback (unthrottled, complete 66 books)
        if (item.helloAoTranslationSlug != null) {
            val cdnOutcome = downloadHelloAoTranslation(item, repository, onProgress)
            if (cdnOutcome.success) return@withContext cdnOutcome
        }

        // D. Silent auto-discovery fallback
        for (spec in item.repoSearchSpecs) {
            onProgress("Localizando ${item.shortName}...", null)
            val dirFiles = item.repoDirectoryHint?.let { fetchDirectoryFilesSilently(spec.ownerRepo, it) }.orEmpty()
            val files = dirFiles.ifEmpty { fetchRepoFileListSilently(spec.ownerRepo) }
            val bestMatch = findBestRepoMatch(files, spec)
            if (bestMatch != null) {
                val downloaded = tryDownloadToCache(context, bestMatch.rawUrl, bestMatch.fileName) { downloadedBytes, totalBytes ->
                    val frac = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.85f) else null
                    val mb = String.format(Locale.US, "%.1f MB", downloadedBytes / (1024.0 * 1024.0))
                    onProgress("Baixando ${item.shortName} ($mb)...", frac)
                }
                if (downloaded != null) {
                    try {
                        onProgress("Salvando ${item.shortName} na biblioteca local...", 0.88f)
                        val outcome = OfflineDbImporter.importDownloadedFile(
                            context = context,
                            file = downloaded,
                            displayName = bestMatch.fileName,
                            repository = repository,
                            sourceTag = "Biblioteca Emet",
                            forcedMeta = item.forcedPreset,
                            onProgress = { stepMsg -> onProgress(stepMsg, 0.92f) }
                        )
                        val meetsThreshold = if (item.category == GitHubCatalogCategory.PT_BIBLES) {
                            repository.getTranslationVerseCount(item.id) >= item.completeVerseThreshold
                        } else {
                            true
                        }
                        if (outcome.success && meetsThreshold) return@withContext outcome
                    } finally {
                        downloaded.delete()
                    }
                }
            }
        }

        ImportOutcome(
            success = false,
            title = "Não foi possível baixar ${item.shortName}",
            details = "Verifique sua conexão com a internet e tente novamente em instantes."
        )
    }

    private suspend fun downloadHelloAoTranslation(
        item: GitHubCatalogItem,
        repository: EmetRepository,
        onProgress: (String, Float?) -> Unit
    ): ImportOutcome = coroutineScope {
        val baseUrl = "https://bible.helloao.org"
        val preset = item.forcedPreset
        val translationId = preset?.id ?: item.id
        val shortName = preset?.shortName ?: item.shortName
        val fullName = preset?.fullName ?: item.title
        val language = preset?.language ?: "pt-BR"

        onProgress("Localizando $shortName completa (66 livros)...", 0.02f)

        val resolvedSlug = resolveHelloAoTranslationSlug(
            preferredSlug = item.helloAoTranslationSlug.orEmpty(),
            keywords = item.translationSearchKeywords
        ) ?: item.helloAoTranslationSlug.orEmpty()

        val booksJsonText = fetchText("$baseUrl/api/$resolvedSlug/books.json")
            ?: return@coroutineScope ImportOutcome(
                success = false,
                title = "$shortName indisponível no momento",
                details = "Não foi possível acessar o índice de livros de $shortName. Tente novamente em instantes."
            )

        val booksRoot = runCatching { JSONObject(booksJsonText) }.getOrNull()
        val booksArr = booksRoot?.optJSONArray("books") ?: JSONArray()
        data class TranslationBookTask(val usfmId: String, val bookId: Int, val chapters: Int)

        val bookTasks = mutableListOf<TranslationBookTask>()
        for (i in 0 until booksArr.length()) {
            val bObj = booksArr.optJSONObject(i) ?: continue
            val usfmId = bObj.optString("id").uppercase(Locale.ROOT)
            val bookId = usfmBookMap[usfmId] ?: bObj.optInt("order", 0)
            val chapterCount = bObj.optInt("numberOfChapters", 0)
            if (bookId in 1..66 && chapterCount > 0) {
                bookTasks.add(TranslationBookTask(usfmId, bookId, chapterCount))
            }
        }

        if (bookTasks.size < 66) {
            return@coroutineScope ImportOutcome(
                success = false,
                title = "Índice incompleto para $shortName",
                details = "A fonte remota retornou apenas ${bookTasks.size} de 66 livros."
            )
        }

        repository.importTranslationHeader(
            BibleTranslation(
                id = translationId,
                shortName = shortName,
                fullName = fullName,
                language = language,
                sourceLabel = "Biblioteca Emet",
                isOriginal = preset?.isOriginal ?: false,
                verseCount = 0
            )
        )

        val totalChapters = bookTasks.sumOf { it.chapters }.coerceAtLeast(1)
        var completedChapters = 0
        var totalVersesSaved = 0
        val semaphore = Semaphore(8)
        val pendingBuffer = ArrayList<BibleVerse>(800)

        for ((bookIdx, task) in bookTasks.withIndex()) {
            val chapterDeferreds = (1..task.chapters).map { ch ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val json = fetchText("$baseUrl/api/$resolvedSlug/${task.usfmId}/$ch.json")
                            ?: fetchText("$baseUrl/api/$resolvedSlug/${task.usfmId}/$ch.simple.json")
                        if (json != null) {
                            parseHelloAoChapterVerses(json, translationId, task.bookId, ch)
                        } else {
                            emptyList()
                        }
                    }
                }
            }
            val bookResults = chapterDeferreds.awaitAll()
            bookResults.forEach { list ->
                pendingBuffer.addAll(list)
                completedChapters++
            }
            if (pendingBuffer.size >= 600) {
                repository.insertVersesChunk(pendingBuffer)
                totalVersesSaved += pendingBuffer.size
                pendingBuffer.clear()
            }
            val pct = (completedChapters.toFloat() / totalChapters.toFloat()).coerceIn(0.04f, 0.98f)
            onProgress(
                "Baixando $shortName: ${(pct * 100).toInt()}% (${bookIdx + 1}/${bookTasks.size} livros · $totalVersesSaved versículos)",
                pct
            )
        }

        if (pendingBuffer.isNotEmpty()) {
            repository.insertVersesChunk(pendingBuffer)
            totalVersesSaved += pendingBuffer.size
            pendingBuffer.clear()
        }

        repository.finalizeTranslationImport(translationId)
        val finalCount = repository.getTranslationVerseCount(translationId)
        if (finalCount >= item.completeVerseThreshold) {
            ImportOutcome(
                success = true,
                title = "$shortName instalada!",
                details = "$finalCount versículos salvos para leitura.",
                importedTranslationIds = listOf(translationId)
            )
        } else {
            ImportOutcome(
                success = false,
                title = "Download incompleto de $shortName",
                details = "Apenas $finalCount versículos foram recebidos. Verifique sua conexão e tente novamente."
            )
        }
    }

    private suspend fun resolveHelloAoTranslationSlug(preferredSlug: String, keywords: List<String>): String? {
        val listJson = fetchText("https://bible.helloao.org/api/available_translations.json") ?: return preferredSlug
        val root = runCatching { JSONObject(listJson) }.getOrNull() ?: return preferredSlug
        val arr = root.optJSONArray("translations") ?: return preferredSlug
        var fallbackMatch: String? = null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val idLower = id.lowercase(Locale.ROOT)
            if (idLower == preferredSlug.lowercase(Locale.ROOT)) return id

            val lang = obj.optString("language").lowercase(Locale.ROOT)
            if (lang.startsWith("por") || lang.startsWith("pt")) {
                val name = obj.optString("name").lowercase(Locale.ROOT)
                val englishName = obj.optString("englishName").lowercase(Locale.ROOT)
                val shortName = obj.optString("shortName").lowercase(Locale.ROOT)
                if (fallbackMatch == null && keywords.any { kw ->
                        idLower.contains(kw) || name.contains(kw) || englishName.contains(kw) || shortName.contains(kw)
                    }
                ) {
                    fallbackMatch = id
                }
            }
        }
        return fallbackMatch ?: preferredSlug
    }

    private fun parseHelloAoChapterVerses(
        jsonText: String,
        translationId: String,
        bookId: Int,
        chapter: Int
    ): List<BibleVerse> {
        val out = mutableListOf<BibleVerse>()
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return out
        val chObj = root.optJSONObject("chapter") ?: return out
        val contentArr = chObj.optJSONArray("content") ?: return out

        for (i in 0 until contentArr.length()) {
            val item = contentArr.optJSONObject(i) ?: continue
            if (!item.optString("type").equals("verse", ignoreCase = true)) continue
            val verseNum = item.optInt("number", 0)
            if (verseNum <= 0) continue
            val rawText = extractVerseContent(item.opt("content"))
            val cleaned = cleanText(rawText)
            if (cleaned.isNotEmpty()) {
                out.add(
                    BibleVerse(
                        translationId = translationId,
                        bookId = bookId,
                        chapter = chapter,
                        verse = verseNum,
                        text = cleaned
                    )
                )
            }
        }
        return out
    }

    private fun extractVerseContent(node: Any?): String {
        return when (node) {
            is String -> node
            is JSONArray -> {
                val sb = StringBuilder()
                for (i in 0 until node.length()) {
                    val part = extractVerseContent(node.opt(i))
                    if (part.isNotEmpty()) {
                        if (sb.isNotEmpty() && !sb.endsWith(" ") && !part.startsWith(" ") &&
                            part[0] !in setOf('.', ',', ';', ':', '!', '?', ')', ']', '”', '"')
                        ) {
                            sb.append(' ')
                        }
                        sb.append(part)
                    }
                }
                sb.toString()
            }
            is JSONObject -> {
                when {
                    node.has("noteId") && !node.has("text") -> ""
                    node.optBoolean("lineBreak", false) && !node.has("text") -> " "
                    node.has("text") -> node.optString("text")
                    node.has("content") -> extractVerseContent(node.opt("content"))
                    else -> ""
                }
            }
            else -> ""
        }
    }

    private suspend fun downloadVerseByVerseCommentary(
        item: GitHubCatalogItem,
        repository: EmetRepository,
        onProgress: (String, Float?) -> Unit
    ): ImportOutcome = coroutineScope {
        val baseUrl = "https://bible.helloao.org"
        val sourceLabel = item.commentarySourceLabel ?: item.title
        onProgress("Localizando ${item.shortName}...", 0.02f)

        // 1. Resolve exact slug against available_commentaries.json
        val resolvedSlug = resolveHelloAoCommentarySlug(
            preferredSlug = item.helloAoCommentarySlug.orEmpty(),
            keywords = item.commentarySearchKeywords
        ) ?: item.helloAoCommentarySlug.orEmpty()

        val booksJsonText = fetchText("$baseUrl/api/c/$resolvedSlug/books.json")
            ?: return@coroutineScope ImportOutcome(
                success = false,
                title = "Comentário ${item.shortName} indisponível no momento",
                details = "Não foi possível obter o índice deste comentário. Tente novamente em instantes."
            )

        val booksRoot = runCatching { JSONObject(booksJsonText) }.getOrNull()
        val booksArr = booksRoot?.optJSONArray("books") ?: JSONArray()
        data class CommentaryBookTask(val usfmId: String, val bookId: Int, val chapters: Int)

        val bookTasks = mutableListOf<CommentaryBookTask>()
        for (i in 0 until booksArr.length()) {
            val bObj = booksArr.optJSONObject(i) ?: continue
            val usfmId = bObj.optString("id").uppercase(Locale.ROOT)
            val bookId = usfmBookMap[usfmId] ?: bObj.optInt("order", 0)
            val chapterCount = bObj.optInt("numberOfChapters", 0)
            if (bookId in 1..66 && chapterCount > 0) {
                bookTasks.add(CommentaryBookTask(usfmId, bookId, chapterCount))
            }
        }

        if (bookTasks.isEmpty()) {
            return@coroutineScope ImportOutcome(
                success = false,
                title = "Índice vazio para ${item.shortName}",
                details = "Nenhum livro encontrado neste módulo de comentário."
            )
        }

        val totalChapters = bookTasks.sumOf { it.chapters }.coerceAtLeast(1)
        var completedChapters = 0
        var totalNotesSaved = 0
        repository.clearCommentariesForSource(sourceLabel)

        val semaphore = Semaphore(6)
        val pendingBuffer = ArrayList<VerseCommentary>(500)

        for ((bookIdx, task) in bookTasks.withIndex()) {
            val chapterDeferreds = (1..task.chapters).map { ch ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val url = "$baseUrl/api/c/$resolvedSlug/${task.usfmId}/$ch.json"
                        val text = fetchText(url)
                        if (text != null) {
                            parseHelloAoChapterCommentaries(text, task.bookId, ch, sourceLabel)
                        } else {
                            emptyList()
                        }
                    }
                }
            }
            val bookResults = chapterDeferreds.awaitAll()
            bookResults.forEach { list ->
                pendingBuffer.addAll(list)
                completedChapters++
            }
            if (pendingBuffer.size >= 400) {
                repository.importCommentariesBatch(pendingBuffer)
                totalNotesSaved += pendingBuffer.size
                pendingBuffer.clear()
            }
            val pct = (completedChapters.toFloat() / totalChapters.toFloat()).coerceIn(0.05f, 0.98f)
            onProgress(
                "Baixando ${item.shortName}: ${(pct * 100).toInt()}% (${bookIdx + 1}/${bookTasks.size} livros · $totalNotesSaved notas)",
                pct
            )
        }

        if (pendingBuffer.isNotEmpty()) {
            repository.importCommentariesBatch(pendingBuffer)
            totalNotesSaved += pendingBuffer.size
            pendingBuffer.clear()
        }

        if (totalNotesSaved > 0) {
            ImportOutcome(
                success = true,
                title = "${item.shortName} instalado!",
                details = "$totalNotesSaved notas versículo a versículo adicionadas à biblioteca.",
            )
        } else {
            ImportOutcome(
                success = false,
                title = "Não foi possível importar ${item.shortName}",
                details = "Nenhuma nota pôde ser baixada agora. Verifique sua conexão e tente novamente."
            )
        }
    }

    private suspend fun resolveHelloAoCommentarySlug(preferredSlug: String, keywords: List<String>): String? {
        val listJson = fetchText("https://bible.helloao.org/api/available_commentaries.json") ?: return preferredSlug
        val root = runCatching { JSONObject(listJson) }.getOrNull() ?: return preferredSlug
        val arr = root.optJSONArray("commentaries") ?: return preferredSlug
        var fallbackMatch: String? = null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val name = obj.optString("name").lowercase(Locale.ROOT)
            val idLower = id.lowercase(Locale.ROOT)
            if (idLower == preferredSlug.lowercase(Locale.ROOT)) return id
            if (fallbackMatch == null && keywords.any { kw -> idLower.contains(kw) || name.contains(kw) }) {
                fallbackMatch = id
            }
        }
        return fallbackMatch ?: preferredSlug
    }

    private fun parseHelloAoChapterCommentaries(
        jsonText: String,
        bookId: Int,
        chapter: Int,
        sourceLabel: String
    ): List<VerseCommentary> {
        val out = mutableListOf<VerseCommentary>()
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return out
        val chObj = root.optJSONObject("chapter") ?: return out

        val intro = chObj.optString("introduction").trim()
        if (intro.isNotBlank()) {
            out.add(
                VerseCommentary(
                    bookId = bookId,
                    chapter = chapter,
                    verse = 1,
                    source = sourceLabel,
                    type = "COMENTARIO",
                    title = "Introdução ao Capítulo $chapter",
                    content = cleanText(intro)
                )
            )
        }

        val contentArr = chObj.optJSONArray("content") ?: return out
        var currentHeading = ""
        for (i in 0 until contentArr.length()) {
            val item = contentArr.optJSONObject(i) ?: continue
            val type = item.optString("type").lowercase(Locale.ROOT)
            if (type == "heading") {
                currentHeading = extractMixedContent(item.opt("content")).trim()
                continue
            }
            val verseStart = when {
                item.has("number") -> item.optInt("number", 0)
                item.has("verse_start") -> item.optInt("verse_start", 0)
                item.has("verse") -> item.optInt("verse", 0)
                else -> 0
            }
            val verseEnd = item.optInt("verse_end", verseStart)
            if (verseStart > 0) {
                val body = item.optString("text").ifBlank {
                    extractMixedContent(item.opt("content"))
                }.trim()
                val cleaned = cleanText(body)
                if (cleaned.isNotEmpty()) {
                    val rangeLabel = if (verseEnd > verseStart) "v. $verseStart–$verseEnd" else "v. $verseStart"
                    val title = if (currentHeading.isNotBlank()) "$currentHeading ($rangeLabel)" else "Comentário · $chapter:$verseStart"
                    out.add(
                        VerseCommentary(
                            bookId = bookId,
                            chapter = chapter,
                            verse = verseStart,
                            source = sourceLabel,
                            type = "COMENTARIO",
                            title = title.take(120),
                            content = cleaned
                        )
                    )
                }
            }
        }
        return out
    }

    private fun extractMixedContent(node: Any?): String {
        return when (node) {
            is String -> node
            is JSONArray -> {
                val sb = StringBuilder()
                for (i in 0 until node.length()) {
                    val part = extractMixedContent(node.opt(i))
                    if (part.isNotEmpty()) {
                        if (sb.isNotEmpty() && !sb.endsWith(" ") && !part.startsWith(" ")) sb.append(' ')
                        sb.append(part)
                    }
                }
                sb.toString()
            }
            is JSONObject -> {
                node.optString("text").ifBlank { extractMixedContent(node.opt("content")) }
            }
            else -> ""
        }
    }

    private fun cleanText(raw: String): String =
        ExegeticalFormatter.normalizeHtmlPreservingParagraphs(raw)

    private suspend fun downloadMultiPartCatalogItem(
        context: Context,
        item: GitHubCatalogItem,
        repository: EmetRepository,
        onProgress: (String, Float?) -> Unit
    ): ImportOutcome {
        val partGroups: List<List<String>> = if (item.multiPartUrlGroups.isNotEmpty()) {
            item.multiPartUrlGroups
        } else {
            item.directUrls.map { listOf(it) }
        }

        val totalParts = partGroups.size.coerceAtLeast(1)
        var partsOk = 0
        val importedIds = mutableListOf<String>()
        val importedFileKeys = mutableSetOf<String>()

        suspend fun downloadAndImportSinglePart(
            partIndex: Int,
            partTotal: Int,
            candidateUrls: List<String>
        ): Boolean {
            val partPrefix = "Parte ${partIndex + 1}/$partTotal"
            for (url in candidateUrls) {
                val fileName = extractFileNameFromUrl(url, "${item.id}_${partIndex + 1}.txt")
                onProgress("$partPrefix · Conectando para baixar ${item.shortName}...", partIndex.toFloat() / partTotal.toFloat())
                val downloaded = tryDownloadToCache(context, url, fileName) { bytes, total ->
                    val partFrac = if (total > 0) (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.5f
                    val overall = ((partIndex + partFrac * 0.85f) / partTotal.toFloat()).coerceIn(0f, 0.98f)
                    val mb = String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
                    onProgress("$partPrefix · Baixando ${item.shortName} ($mb)...", overall)
                }
                if (downloaded != null) {
                    try {
                        onProgress(
                            "$partPrefix · Indexando versículos e interlinear...",
                            ((partIndex + 0.9f) / partTotal.toFloat()).coerceIn(0f, 0.99f)
                        )
                        val outcome = OfflineDbImporter.importDownloadedFile(
                            context = context,
                            file = downloaded,
                            displayName = fileName,
                            repository = repository,
                            sourceTag = "Biblioteca Emet",
                            forcedMeta = item.forcedPreset,
                            onProgress = { msg -> onProgress("$partPrefix · $msg", null) }
                        )
                        if (outcome.success) {
                            importedIds.addAll(outcome.importedTranslationIds)
                            importedFileKeys.add(fileName.lowercase(Locale.ROOT).substringBefore(" - "))
                            return true
                        }
                    } finally {
                        downloaded.delete()
                    }
                }
            }
            return false
        }

        partGroups.forEachIndexed { idx, urlsForPart ->
            if (downloadAndImportSinglePart(idx, totalParts, urlsForPart)) {
                partsOk++
            }
        }

        // Fallback discovery if any part failed or verse count is still below complete threshold
        val countAfterDirect = repository.getTranslationVerseCount(item.id)
        if ((partsOk < totalParts || countAfterDirect < item.completeVerseThreshold) && item.repoSearchSpecs.isNotEmpty()) {
            val spec = item.repoSearchSpecs.first()
            onProgress("Localizando partes restantes de ${item.shortName}...", null)
            val dirFiles = item.repoDirectoryHint?.let { fetchDirectoryFilesSilently(spec.ownerRepo, it) }.orEmpty()
            val files = dirFiles.ifEmpty { fetchRepoFileListSilently(spec.ownerRepo) }
            val matches = files.filter { f ->
                spec.preferredExtensions.any { ext -> f.extension.equals(ext, ignoreCase = true) } &&
                    spec.nameMatchers.any { token -> f.fileName.lowercase(Locale.ROOT).contains(token) } &&
                    f.fileName.lowercase(Locale.ROOT).substringBefore(" - ") !in importedFileKeys
            }.sortedBy { it.fileName }

            matches.forEachIndexed { idx, match ->
                val mirrorUrls = listOf(
                    match.rawUrl,
                    match.rawUrl.replace(
                        "https://raw.githubusercontent.com/${spec.ownerRepo}/master/",
                        "https://cdn.jsdelivr.net/gh/${spec.ownerRepo}@master/"
                    )
                ).distinct()
                if (downloadAndImportSinglePart(idx, matches.size, mirrorUrls)) {
                    partsOk++
                }
            }
        }

        val finalVerseCount = repository.getTranslationVerseCount(item.id)
        return if (finalVerseCount >= item.completeVerseThreshold) {
            ImportOutcome(
                success = true,
                title = "${item.shortName} completo instalado!",
                details = "$finalVerseCount versículos originais e interlinear palavra por palavra adicionados à biblioteca.",
                importedTranslationIds = (importedIds + item.id).distinct()
            )
        } else if (finalVerseCount > 0 || partsOk > 0) {
            ImportOutcome(
                success = false,
                title = "Download incompleto de ${item.shortName}",
                details = "Foram salvos $finalVerseCount versículos ($partsOk de $totalParts partes). Toque novamente com conexão estável para concluir."
            )
        } else {
            ImportOutcome(
                success = false,
                title = "Não foi possível baixar ${item.shortName}",
                details = "Verifique sua conexão com a internet e tente novamente."
            )
        }
    }

    private suspend fun fetchDirectoryFilesSilently(ownerRepo: String, directoryPath: String): List<GitHubRepoFile> {
        val encodedDir = directoryPath.split('/').joinToString("/") { segment ->
            java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
        val url = "https://api.github.com/repos/$ownerRepo/contents/$encodedDir"
        val jsonText = fetchText(url) ?: return emptyList()
        val arr = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
        val files = mutableListOf<GitHubRepoFile>()
        for (i in 0 until arr.length()) {
            val node = arr.optJSONObject(i) ?: continue
            if (node.optString("type") != "file") continue
            val fileName = node.optString("name")
            val path = node.optString("path", fileName)
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val rawUrl = node.optString("download_url")
            if (ext in supportedExtensions && rawUrl.isNotBlank()) {
                files.add(
                    GitHubRepoFile(
                        path = path,
                        fileName = fileName,
                        sizeBytes = node.optLong("size", 0L),
                        rawUrl = rawUrl,
                        extension = ext.uppercase(Locale.ROOT)
                    )
                )
            }
        }
        return files
    }

    private suspend fun fetchRepoFileListSilently(ownerRepo: String): List<GitHubRepoFile> {
        val defaultBranch = fetchDefaultBranch(ownerRepo) ?: "main"
        val branchesToTry = listOf(defaultBranch, "master", "main").distinct()

        for (branch in branchesToTry) {
            val treeUrl = "https://api.github.com/repos/$ownerRepo/git/trees/$branch?recursive=1"
            val jsonText = fetchText(treeUrl) ?: continue
            val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: continue
            val tree = root.optJSONArray("tree") ?: continue
            val files = mutableListOf<GitHubRepoFile>()
            for (i in 0 until tree.length()) {
                val node = tree.optJSONObject(i) ?: continue
                if (node.optString("type") != "blob") continue
                val path = node.optString("path")
                val fileName = path.substringAfterLast('/')
                val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext in supportedExtensions && !fileName.startsWith(".") && !path.contains("test", ignoreCase = true)) {
                    val size = node.optLong("size", 0L)
                    val encodedPath = path.split('/').joinToString("/") { segment ->
                        java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                    }
                    files.add(
                        GitHubRepoFile(
                            path = path,
                            fileName = fileName,
                            sizeBytes = size,
                            rawUrl = "https://raw.githubusercontent.com/$ownerRepo/$branch/$encodedPath",
                            extension = ext.uppercase(Locale.ROOT)
                        )
                    )
                }
            }
            if (files.isNotEmpty()) return files
        }
        return emptyList()
    }

    private fun findBestRepoMatch(files: List<GitHubRepoFile>, spec: RepoSearchSpec): GitHubRepoFile? {
        for (ext in spec.preferredExtensions) {
            val match = files.firstOrNull { f ->
                f.extension.equals(ext, ignoreCase = true) &&
                    spec.nameMatchers.any { token ->
                        val base = f.fileName.substringBeforeLast('.').lowercase(Locale.ROOT)
                        val normalized = base.replace(Regex("[^a-z0-9]+"), "_")
                        val parts = normalized.split('_').toSet()
                        token == normalized || token in parts || normalized.contains(token)
                    }
            }
            if (match != null) return match
        }
        return null
    }

    private suspend fun fetchDefaultBranch(ownerRepo: String): String? {
        val text = fetchText("https://api.github.com/repos/$ownerRepo") ?: return null
        return runCatching { JSONObject(text).optString("default_branch").ifBlank { null } }.getOrNull()
    }

    private const val MAX_TEXT_RESPONSE_BYTES = 20L * 1024 * 1024
    private const val MAX_LIBRARY_DOWNLOAD_BYTES = 250L * 1024 * 1024

    private suspend fun fetchText(urlString: String): String? {
        repeat(2) { attempt ->
            var conn: HttpURLConnection? = null
            try {
                conn = openFollowingRedirects(urlString, connectTimeoutMs = 15_000, readTimeoutMs = 30_000, accept = "application/json")
                val code = conn.responseCode
                if (code in 200..299) {
                    val out = java.io.ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        OfflineDbImporter.copyBounded(input, out, MAX_TEXT_RESPONSE_BYTES, "resposta JSON")
                    }
                    return out.toString(Charsets.UTF_8.name())
                }
                // Fail fast on client errors (404/403/410)
                if (code in 400..499 && code != 429) return null
            } catch (_: Exception) {
                // Retry once on transient network error
            } finally {
                conn?.disconnect()
            }
            if (attempt == 0) delay(600L)
        }
        return null
    }

    private suspend fun tryDownloadToCache(
        context: Context,
        urlString: String,
        fileName: String,
        onBytesProgress: (Long, Long) -> Unit
    ): File? {
        val safeName = OfflineDbImporter.sanitizeTempFilename(fileName, "library.bin")
        repeat(2) { attempt ->
            var conn: HttpURLConnection? = null
            val target = File(context.cacheDir, "lib_${System.nanoTime()}_$safeName")
            try {
                conn = openFollowingRedirects(urlString, connectTimeoutMs = 25_000, readTimeoutMs = 90_000)
                val code = conn.responseCode
                if (code !in 200..299) {
                    target.delete()
                    // Fail fast on 404/403/410 so fallback URLs try immediately
                    if (code in 400..499 && code != 429) return null
                    if (attempt == 0) delay(1200L)
                    return@repeat
                }
                val totalLength = conn.contentLengthLong
                if (totalLength > MAX_LIBRARY_DOWNLOAD_BYTES) {
                    target.delete()
                    return null
                }
                var downloaded = 0L
                var lastReported = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var read = input.read(buffer)
                        while (read != -1) {
                            downloaded += read
                            if (downloaded > MAX_LIBRARY_DOWNLOAD_BYTES) {
                                throw IllegalStateException("Download excede o limite de segurança de 250 MB.")
                            }
                            output.write(buffer, 0, read)
                            if (downloaded - lastReported >= 65_536 || read < buffer.size) {
                                onBytesProgress(downloaded, totalLength)
                                lastReported = downloaded
                            }
                            read = input.read(buffer)
                        }
                    }
                }
                if (downloaded > 0) {
                    return target
                } else {
                    target.delete()
                }
            } catch (_: Exception) {
                target.delete()
                if (attempt == 0) delay(1500L)
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    private fun openFollowingRedirects(
        initialUrl: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        accept: String? = null
    ): HttpURLConnection {
        var currentUrl = NetworkSecurityValidator.validateHttpsUrl(initialUrl)
        repeat(6) { hop ->
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                if (accept != null) setRequestProperty("Accept", accept)
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank() || hop >= 5) {
                    throw IllegalStateException("Redirecionamento inválido ou limite excedido ($code).")
                }
                currentUrl = NetworkSecurityValidator.resolveSafeRedirectUrl(currentUrl, location)
            } else {
                return conn
            }
        }
        throw IllegalStateException("Limite de redirecionamentos excedido.")
    }

    private fun extractFileNameFromUrl(url: String, fallback: String): String {
        val rawName = url.substringBefore('?').substringAfterLast('/')
        val decoded = runCatching { java.net.URLDecoder.decode(rawName, "UTF-8") }.getOrDefault(rawName)
        return decoded.ifBlank { fallback }
    }
}
