package com.example.domain

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleTranslation
import com.example.data.model.BibleVerse
import com.example.data.model.CrossReference
import com.example.data.model.InterlinearWord
import com.example.data.model.StrongEntry
import com.example.data.model.VerseCommentary
import com.example.data.repository.EmetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

data class ImportOutcome(
    val success: Boolean,
    val title: String,
    val details: String,
    val importedTranslationIds: List<String> = emptyList()
)

data class KnownBiblePreset(
    val id: String,
    val shortName: String,
    val fullName: String,
    val matchTokens: List<String>,
    val language: String = "pt-BR",
    val isOriginal: Boolean = false
)

object OfflineDbImporter {

    private const val MAX_IMPORT_DECOMPRESSED_BYTES = 250L * 1024 * 1024
    private const val MAX_ZIP_TOTAL_BYTES = 500L * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 64

    internal fun quoteSqlIdentifier(identifier: String): String {
        require(identifier.isNotEmpty() && !identifier.contains('\u0000')) {
            "Identificador SQL inválido."
        }
        return "\"${identifier.replace("\"", "\"\"")}\""
    }

    internal fun sanitizeTempFilename(rawName: String, fallback: String = "item.bin"): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace("..", "_")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_', '.')
        return base.ifBlank { fallback }.take(80)
    }

    internal fun copyBounded(
        input: InputStream,
        output: OutputStream,
        maxBytes: Long,
        label: String = "arquivo"
    ): Long {
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("O $label excede o limite de segurança de ${maxBytes / (1024 * 1024)} MB.")
            }
            output.write(buffer, 0, read)
        }
        return total
    }

    val knownPortuguesePresets: List<KnownBiblePreset> = listOf(
        KnownBiblePreset("NVI", "NVI", "Nova Versão Internacional (NVI)", listOf("nvi")),
        KnownBiblePreset("NVT", "NVT", "Nova Versão Transformadora (NVT)", listOf("nvt")),
        KnownBiblePreset("ARA", "ARA", "Almeida Revista e Atualizada (ARA)", listOf("ara", "ra")),
        KnownBiblePreset("ARC", "ARC", "Almeida Revista e Corrigida (ARC)", listOf("arc", "rc")),
        KnownBiblePreset("ACF", "ACF", "Almeida Corrigida Fiel (ACF)", listOf("acf")),
        KnownBiblePreset("KJA", "King James", "King James Atualizada (KJA)", listOf("kja", "king_james", "kingjames", "kjv_pt", "kj")),
        KnownBiblePreset("KJF", "King James Fiel", "King James Fiel 1611 (KJF)", listOf("kjf", "kj1611")),
        KnownBiblePreset("NAA", "NAA", "Nova Almeida Atualizada (NAA)", listOf("naa")),
        KnownBiblePreset("NTLH", "NTLH", "Nova Tradução na Linguagem de Hoje (NTLH)", listOf("ntlh")),
        KnownBiblePreset("AS21", "Almeida Séc. 21", "Almeida Século 21 (AS21)", listOf("as21")),
        KnownBiblePreset("NBV", "NBV", "Nova Bíblia Viva (NBV)", listOf("nbv")),
        KnownBiblePreset("JFAA", "Almeida Atual.", "João Ferreira de Almeida Atualizada (JFAA)", listOf("jfaa")),
        KnownBiblePreset("AA", "Almeida Antiga", "Almeida Revisada Imprensa Bíblica (AA)", listOf("aa")),
        KnownBiblePreset("VFL", "VFL", "Bíblia Fácil de Ler (VFL)", listOf("vfl")),
        KnownBiblePreset(EmetSeedCatalog.WLC_ID, "Hebraico WLC", "Códice de Leningrado Massorético (WLC)", listOf("wlc", "oshb", "tahot", "hebrew"), language = "he", isOriginal = true),
        KnownBiblePreset(EmetSeedCatalog.SBLGNT_ID, "Grego SBLGNT", "Novo Testamento Grego Crítico (SBLGNT)", listOf("sblgnt", "tagnt", "nestle", "na28"), language = "el", isOriginal = true)
    )

    // Official MyBible book_number -> canonical 1..66 bookId mapping
    private val myBibleBookMap: Map<Int, Int> = mapOf(
        10 to 1, 20 to 2, 30 to 3, 40 to 4, 50 to 5, 60 to 6, 70 to 7, 80 to 8,
        90 to 9, 100 to 10, 110 to 11, 120 to 12, 130 to 13, 140 to 14, 150 to 15,
        160 to 16, 190 to 17, 220 to 18, 230 to 19, 240 to 20, 250 to 21, 260 to 22,
        290 to 23, 300 to 24, 310 to 25, 330 to 26, 340 to 27, 350 to 28, 360 to 29,
        370 to 30, 380 to 31, 390 to 32, 400 to 33, 410 to 34, 420 to 35, 430 to 36,
        440 to 37, 450 to 38, 460 to 39,
        470 to 40, 480 to 41, 490 to 42, 500 to 43, 510 to 44, 520 to 45, 530 to 46,
        540 to 47, 550 to 48, 560 to 49, 570 to 50, 580 to 51, 590 to 52, 600 to 53,
        610 to 54, 620 to 55, 630 to 56, 640 to 57, 650 to 58, 660 to 59, 670 to 60,
        680 to 61, 690 to 62, 700 to 63, 710 to 64, 720 to 65, 730 to 66
    )

    // Standard OSIS / English / Portuguese book abbreviations -> 1..66 (for TSK & STEPBible)
    private val bookAbbrevMap: Map<String, Int> = mapOf(
        "gen" to 1, "gn" to 1, "exod" to 2, "ex" to 2, "exo" to 2, "lev" to 3, "lv" to 3,
        "num" to 4, "nm" to 4, "deut" to 5, "dt" to 5, "deu" to 5, "josh" to 6, "jos" to 6, "js" to 6,
        "judg" to 7, "jdg" to 7, "jz" to 7, "ruth" to 8, "rut" to 8, "rt" to 8,
        "1sam" to 9, "1sa" to 9, "1sm" to 9, "2sam" to 10, "2sa" to 10, "2sm" to 10,
        "1kgs" to 11, "1ki" to 11, "1rs" to 11, "2kgs" to 12, "2ki" to 12, "2rs" to 12,
        "1chr" to 13, "1ch" to 13, "1cr" to 13, "2chr" to 14, "2ch" to 14, "2cr" to 14,
        "ezra" to 15, "ezr" to 15, "ed" to 15, "neh" to 16, "ne" to 16, "esth" to 17, "est" to 17, "et" to 17,
        "job" to 18, "jb" to 18, "ps" to 19, "psa" to 19, "sl" to 19, "prov" to 20, "pro" to 20, "pv" to 20,
        "eccl" to 21, "ecc" to 21, "ec" to 21, "song" to 22, "sng" to 22, "sol" to 22, "sos" to 22, "cant" to 22, "ct" to 22,
        "isa" to 23, "is" to 23, "jer" to 24, "jr" to 24, "lam" to 25, "lm" to 25,
        "ezek" to 26, "ezk" to 26, "eze" to 26, "ez" to 26, "dan" to 27, "dn" to 27, "hos" to 28, "os" to 28,
        "joel" to 29, "jol" to 29, "joe" to 29, "jl" to 29, "amos" to 30, "amo" to 30, "am" to 30,
        "obad" to 31, "oba" to 31, "ob" to 31, "jonah" to 32, "jon" to 32, "jn" to 32,
        "mic" to 33, "mq" to 33, "nah" to 34, "nam" to 34, "na" to 34, "hab" to 35, "hc" to 35,
        "zeph" to 36, "zep" to 36, "sf" to 36, "hag" to 37, "ag" to 37, "zech" to 38, "zec" to 38, "zc" to 38,
        "mal" to 39, "ml" to 39,
        "matt" to 40, "mat" to 40, "mt" to 40, "mark" to 41, "mrk" to 41, "mc" to 41,
        "luke" to 42, "luk" to 42, "lc" to 42, "john" to 43, "jhn" to 43, "jo" to 43,
        "acts" to 44, "act" to 44, "at" to 44, "rom" to 45, "rm" to 45,
        "1cor" to 46, "1co" to 46, "2cor" to 47, "2co" to 47, "gal" to 48, "gl" to 48,
        "eph" to 49, "ef" to 49, "phil" to 50, "php" to 50, "fp" to 50, "col" to 51, "cl" to 51,
        "1thess" to 52, "1th" to 52, "1ts" to 52, "2thess" to 53, "2th" to 53, "2ts" to 53,
        "1tim" to 54, "1ti" to 54, "1tm" to 54, "2tim" to 55, "2ti" to 55, "2tm" to 55,
        "titus" to 56, "tit" to 56, "tt" to 56, "phlm" to 57, "phm" to 57, "fm" to 57,
        "heb" to 58, "hb" to 58, "jas" to 59, "jam" to 59, "tg" to 59,
        "1pet" to 60, "1pe" to 60, "2pet" to 61, "2pe" to 61,
        "1john" to 62, "1jn" to 62, "1jo" to 62, "2john" to 63, "2jn" to 63, "2jo" to 63,
        "3john" to 64, "3jn" to 64, "3jo" to 64, "jude" to 65, "jud" to 65, "jd" to 65,
        "rev" to 66, "ap" to 66
    )

    suspend fun importBundledAssetsIfAny(
        context: Context,
        repository: EmetRepository
    ): Int = withContext(Dispatchers.IO) {
        val assetFiles = runCatching { context.assets.list("biblias")?.toList().orEmpty() }
            .getOrDefault(emptyList())
            .filter { name ->
                val l = name.lowercase(Locale.ROOT)
                l.endsWith(".sqlite") || l.endsWith(".sqlite3") || l.endsWith(".db") ||
                    l.endsWith(".bblx") || l.endsWith(".json") || l.endsWith(".tsv") ||
                    l.endsWith(".zip") || l.endsWith(".gz")
            }

        var importedCount = 0
        for (fileName in assetFiles) {
            val resolved = resolveTranslationMeta(fileName)
            if (repository.getTranslationVerseCount(resolved.id) >= 500) {
                continue
            }
            val tempFile = File(context.cacheDir, "asset_import_${System.nanoTime()}_${sanitizeTempFilename(fileName)}")
            try {
                context.assets.open("biblias/$fileName").use { input ->
                    FileOutputStream(tempFile).use { output ->
                        copyBounded(input, output, MAX_IMPORT_DECOMPRESSED_BYTES, "recurso interno")
                    }
                }
                val outcome = importDownloadedFile(
                    context = context,
                    file = tempFile,
                    displayName = fileName,
                    repository = repository,
                    sourceTag = "Biblioteca Emet"
                )
                if (outcome.success) importedCount++
            } catch (_: Exception) {
                // Skip invalid asset silently
            } finally {
                tempFile.delete()
            }
        }
        importedCount
    }

    suspend fun importDownloadedFile(
        context: Context,
        file: File,
        displayName: String,
        repository: EmetRepository,
        sourceTag: String = "Biblioteca Emet",
        forcedMeta: KnownBiblePreset? = null,
        onProgress: (String) -> Unit = {}
    ): ImportOutcome = withContext(Dispatchers.IO) {
        val lower = displayName.lowercase(Locale.ROOT)
        try {
            when {
                lower.endsWith(".zip") -> {
                    importZipFromFile(context, file, displayName, repository, sourceTag, onProgress)
                }
                lower.endsWith(".gz") -> {
                    val innerName = displayName.dropLast(3)
                    onProgress("Descompactando $innerName...")
                    val extracted = File(context.cacheDir, "gz_${System.nanoTime()}_${sanitizeTempFilename(innerName)}")
                    try {
                        GZIPInputStream(FileInputStream(file)).use { gzis ->
                            FileOutputStream(extracted).use { out ->
                                copyBounded(gzis, out, MAX_IMPORT_DECOMPRESSED_BYTES, "arquivo compactado")
                            }
                        }
                        importTempFile(extracted, innerName, repository, sourceTag, forcedMeta, onProgress)
                    } finally {
                        extracted.delete()
                    }
                }
                else -> {
                    importTempFile(file, displayName, repository, sourceTag, forcedMeta, onProgress)
                }
            }
        } catch (e: Exception) {
            ImportOutcome(
                success = false,
                title = "Falha ao processar $displayName",
                details = e.message ?: "Formato de arquivo incompatível ou corrompido."
            )
        }
    }

    suspend fun importMultipleLocalFiles(
        context: Context,
        uris: List<Uri>,
        repository: EmetRepository,
        onProgress: (String) -> Unit = {}
    ): ImportOutcome = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) {
            return@withContext ImportOutcome(false, "Nenhum arquivo selecionado", "Selecione um ou mais arquivos .sqlite, .json, .tsv, .gz ou .zip.")
        }
        if (uris.size == 1) {
            val name = resolveDisplayName(context, uris.first())
            onProgress("Importando $name...")
            return@withContext importLocalFile(context, uris.first(), repository, onProgress)
        }

        val successes = mutableListOf<String>()
        val failures = mutableListOf<String>()
        val importedIds = mutableListOf<String>()

        uris.forEachIndexed { idx, uri ->
            val name = resolveDisplayName(context, uri)
            onProgress("Importando ${idx + 1} de ${uris.size}: $name")
            val res = importLocalFile(context, uri, repository, onProgress)
            if (res.success) {
                successes.add("$name (${res.title})")
                importedIds.addAll(res.importedTranslationIds)
            } else {
                failures.add("$name: ${res.details}")
            }
        }

        val allOk = successes.isNotEmpty()
        val title = when {
            failures.isEmpty() -> "${successes.size} arquivo(s) importado(s) com sucesso!"
            successes.isNotEmpty() -> "${successes.size} importado(s) e ${failures.size} com aviso"
            else -> "Falha ao importar os arquivos selecionados"
        }
        val details = buildString {
            if (successes.isNotEmpty()) append("Concluídos: ${successes.joinToString("; ")}.")
            if (failures.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append("Avisos: ${failures.joinToString("; ")}")
            }
        }
        ImportOutcome(
            success = allOk,
            title = title,
            details = details,
            importedTranslationIds = importedIds.distinct()
        )
    }

    suspend fun importLocalFile(
        context: Context,
        uri: Uri,
        repository: EmetRepository,
        onProgress: (String) -> Unit = {}
    ): ImportOutcome = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val tempFile = copyToTemp(context, uri, "import_${System.nanoTime()}.bin")
        try {
            importDownloadedFile(
                context = context,
                file = tempFile,
                displayName = displayName,
                repository = repository,
                sourceTag = "Arquivo local",
                onProgress = onProgress
            )
        } finally {
            tempFile.delete()
        }
    }

    private suspend fun importZipFromFile(
        context: Context,
        zipFile: File,
        zipDisplayName: String,
        repository: EmetRepository,
        sourceTag: String,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val importedNames = mutableListOf<String>()
        val importedIds = mutableListOf<String>()
        var totalVerses = 0

        var totalExtractedBytes = 0L
        var entryCount = 0

        FileInputStream(zipFile).use { rawStream ->
            ZipInputStream(rawStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        throw IllegalStateException("O arquivo ZIP excede o limite de $MAX_ZIP_ENTRIES entradas.")
                    }
                    if (!entry.isDirectory) {
                        val entryFileName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                        val lower = entryFileName.lowercase(Locale.ROOT)
                        val isSupported = !entryFileName.startsWith(".") &&
                            !entry.name.contains("__MACOSX") &&
                            (lower.endsWith(".sqlite") || lower.endsWith(".sqlite3") ||
                                lower.endsWith(".db") || lower.endsWith(".bblx") ||
                                lower.endsWith(".json") || lower.endsWith(".tsv") ||
                                lower.endsWith(".txt") || lower.endsWith(".csv"))
                        if (isSupported) {
                            onProgress("Extraindo $entryFileName...")
                            val temp = File(context.cacheDir, "zip_entry_${System.nanoTime()}_${sanitizeTempFilename(entryFileName)}")
                            try {
                                val remainingBudget = (MAX_ZIP_TOTAL_BYTES - totalExtractedBytes)
                                    .coerceAtMost(MAX_IMPORT_DECOMPRESSED_BYTES)
                                if (remainingBudget <= 0L) {
                                    throw IllegalStateException("O conteúdo extraído do ZIP excede o limite de segurança.")
                                }
                                totalExtractedBytes += FileOutputStream(temp).use { out ->
                                    copyBounded(zis, out, remainingBudget, "item '$entryFileName'")
                                }
                                val res = importTempFile(temp, entryFileName, repository, sourceTag, null, onProgress)
                                if (res.success) {
                                    importedNames.add(entryFileName.substringBeforeLast('.'))
                                    importedIds.addAll(res.importedTranslationIds)
                                    val countMatch = Regex("""(\d+)\s+vers""").find(res.details)
                                    totalVerses += countMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                                }
                            } finally {
                                temp.delete()
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        return if (importedNames.isNotEmpty()) {
            ImportOutcome(
                success = true,
                title = "${importedNames.size} módulo(s) extraído(s) do ZIP!",
                details = "Importados de '$zipDisplayName': ${importedNames.joinToString(", ")}" +
                    if (totalVerses > 0) " ($totalVerses versículos no total)." else ".",
                importedTranslationIds = importedIds.distinct()
            )
        } else {
            ImportOutcome(
                success = false,
                title = "Nenhum módulo compatível no ZIP",
                details = "O arquivo '$zipDisplayName' não continha bancos .sqlite, .json, .tsv ou TSK reconhecíveis."
            )
        }
    }

    private suspend fun importTempFile(
        file: File,
        displayName: String,
        repository: EmetRepository,
        sourceTag: String,
        forcedMeta: KnownBiblePreset?,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val lower = displayName.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".sqlite") || lower.endsWith(".sqlite3") || lower.endsWith(".db") || lower.endsWith(".bblx") -> {
                importSqliteFile(file, displayName, repository, sourceTag, forcedMeta, onProgress)
            }
            lower.endsWith(".json") -> {
                importJsonFile(file, displayName, repository, sourceTag, forcedMeta, onProgress)
            }
            lower.endsWith(".tsv") || lower.endsWith(".txt") || lower.endsWith(".csv") -> {
                importDelimitedFile(file, displayName, repository, onProgress)
            }
            else -> {
                val header = file.inputStream().use { stream ->
                    val bytes = ByteArray(16)
                    val count = stream.read(bytes)
                    if (count > 0) String(bytes, 0, count) else ""
                }
                when {
                    header.startsWith("SQLite format 3") ->
                        importSqliteFile(file, displayName, repository, sourceTag, forcedMeta, onProgress)
                    header.trimStart().startsWith("[") || header.trimStart().startsWith("{") ->
                        importJsonFile(file, displayName, repository, sourceTag, forcedMeta, onProgress)
                    else ->
                        importDelimitedFile(file, displayName, repository, onProgress)
                }
            }
        }
    }

    private suspend fun importSqliteFile(
        sqliteFile: File,
        displayName: String,
        repository: EmetRepository,
        sourceTag: String,
        forcedMeta: KnownBiblePreset?,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val db = SQLiteDatabase.openDatabase(sqliteFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        db.use { sqlite ->
            val tables = mutableListOf<String>()
            sqlite.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) tables.add(c.getString(0))
            }

            // 1. Bible verses table (damarals/biblias, OpenLP, Scrollmapper t_*, CrossWire/MyBible, e-Sword)
            val verseTable = tables.firstOrNull { name ->
                val l = name.lowercase(Locale.ROOT)
                l == "verses" || l == "verse" || l == "bible" || l.endsWith("_verses") || l.startsWith("t_")
            }
            if (verseTable != null) {
                val cols = getColumnNames(sqlite, verseTable)
                val bookCol = findCol(cols, "book_id", "book", "book_number", "b", "bookid", "livro")
                val chCol = findCol(cols, "chapter", "ch", "c", "chapter_number", "capitulo")
                val vsCol = findCol(cols, "verse", "v", "vs", "verse_number", "versiculo")
                val textCol = findCol(cols, "text", "t", "scripture", "content", "verse_text", "texto")
                if (bookCol != null && chCol != null && vsCol != null && textCol != null) {
                    val meta = forcedMeta?.toResolvedMeta() ?: resolveTranslationMeta(displayName)
                    onProgress("Indexando ${meta.shortName} no banco local...")
                    repository.importTranslationHeader(
                        BibleTranslation(
                            id = meta.id,
                            shortName = meta.shortName,
                            fullName = meta.fullName,
                            language = meta.language,
                            sourceLabel = "$sourceTag ($displayName)",
                            isOriginal = meta.isOriginal,
                            verseCount = 0
                        )
                    )
                    val buffer = ArrayList<BibleVerse>(1000)
                    var totalInserted = 0
                    val qTable = quoteSqlIdentifier(verseTable)
                    val qBook = quoteSqlIdentifier(bookCol)
                    val qCh = quoteSqlIdentifier(chCol)
                    val qVs = quoteSqlIdentifier(vsCol)
                    val qText = quoteSqlIdentifier(textCol)
                    sqlite.rawQuery("SELECT $qBook, $qCh, $qVs, $qText FROM $qTable", null).use { c ->
                        while (c.moveToNext()) {
                            val rawBook = c.getInt(0)
                            val bookId = normalizeBookId(rawBook)
                            val ch = c.getInt(1)
                            val vs = c.getInt(2)
                            val txt = cleanBibleText(c.getString(3).orEmpty())
                            if (bookId in 1..66 && ch > 0 && vs > 0 && txt.isNotEmpty()) {
                                buffer.add(
                                    BibleVerse(
                                        translationId = meta.id,
                                        bookId = bookId,
                                        chapter = ch,
                                        verse = vs,
                                        text = txt
                                    )
                                )
                                if (buffer.size >= 1000) {
                                    repository.insertVersesChunk(buffer)
                                    totalInserted += buffer.size
                                    buffer.clear()
                                    if (totalInserted % 5000 == 0) {
                                        onProgress("Indexando ${meta.shortName}: $totalInserted versículos...")
                                    }
                                }
                            }
                        }
                    }
                    if (buffer.isNotEmpty()) {
                        repository.insertVersesChunk(buffer)
                        totalInserted += buffer.size
                        buffer.clear()
                    }
                    if (totalInserted > 0) {
                        repository.finalizeTranslationImport(meta.id)
                        return ImportOutcome(
                            success = true,
                            title = "${meta.shortName} instalada!",
                            details = "$totalInserted versículos adicionados à biblioteca.",
                            importedTranslationIds = listOf(meta.id)
                        )
                    }
                }
            }

            // 2. Cross-references table (Scrollmapper / OpenBible)
            val xrefTable = tables.firstOrNull { name ->
                val l = name.lowercase(Locale.ROOT)
                l.contains("cross_ref") || l.contains("tsk") || l == "references"
            }
            if (xrefTable != null) {
                val cols = getColumnNames(sqlite, xrefTable)
                val fromBook = findCol(cols, "from_book", "frombook", "b1", "vid")
                val toBook = findCol(cols, "to_book", "tobook", "b2", "sv")
                if (fromBook != null && toBook != null) {
                    val fCh = findCol(cols, "from_chapter", "c1")
                    val fVs = findCol(cols, "from_verse", "v1")
                    val tCh = findCol(cols, "to_chapter", "c2")
                    val tVs = findCol(cols, "to_verse", "v2")
                    val xrefs = ArrayList<CrossReference>(1000)
                    var totalXrefs = 0
                    if (fCh != null && fVs != null && tCh != null && tVs != null) {
                        val qXrefTable = quoteSqlIdentifier(xrefTable)
                        val qFromBook = quoteSqlIdentifier(fromBook)
                        val qFCh = quoteSqlIdentifier(fCh)
                        val qFVs = quoteSqlIdentifier(fVs)
                        val qToBook = quoteSqlIdentifier(toBook)
                        val qTCh = quoteSqlIdentifier(tCh)
                        val qTVs = quoteSqlIdentifier(tVs)
                        sqlite.rawQuery("SELECT $qFromBook, $qFCh, $qFVs, $qToBook, $qTCh, $qTVs FROM $qXrefTable LIMIT 40000", null).use { c ->
                            while (c.moveToNext()) {
                                val b1 = normalizeBookId(c.getInt(0))
                                val c1 = c.getInt(1)
                                val v1 = c.getInt(2)
                                val b2 = normalizeBookId(c.getInt(3))
                                val c2 = c.getInt(4)
                                val v2 = c.getInt(5)
                                if (b1 in 1..66 && b2 in 1..66 && c1 > 0 && v1 > 0 && c2 > 0 && v2 > 0) {
                                    xrefs.add(
                                        CrossReference(
                                            fromBookId = b1,
                                            fromChapter = c1,
                                            fromVerse = v1,
                                            toBookId = b2,
                                            toChapter = c2,
                                            toVerse = v2,
                                            category = "TSK",
                                            note = "Referência paralela do Tesouro de Conhecimento das Escrituras (TSK)."
                                        )
                                    )
                                    if (xrefs.size >= 1000) {
                                        repository.importCrossReferencesBatch(xrefs)
                                        totalXrefs += xrefs.size
                                        xrefs.clear()
                                        if (totalXrefs % 5000 == 0) {
                                            onProgress("Importando referências TSK: $totalXrefs...")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (xrefs.isNotEmpty()) {
                        repository.importCrossReferencesBatch(xrefs)
                        totalXrefs += xrefs.size
                    }
                    if (totalXrefs > 0) {
                        return ImportOutcome(
                            success = true,
                            title = "Referências Cruzadas TSK instaladas!",
                            details = "$totalXrefs conexões bíblicas adicionadas à biblioteca."
                        )
                    }
                }
            }

            // 3. Strong's lexicon table
            val strongTable = tables.firstOrNull { name ->
                val l = name.lowercase(Locale.ROOT)
                l.contains("strong") || l.contains("lexicon") || l.contains("dictionary")
            }
            if (strongTable != null) {
                val cols = getColumnNames(sqlite, strongTable)
                val codeCol = findCol(cols, "code", "topic", "strong", "strongs", "number", "id")
                val defCol = findCol(cols, "definition", "def", "short_definition", "text", "description")
                val lemmaCol = findCol(cols, "lemma", "word", "lexeme", "original")
                val translitCol = findCol(cols, "transliteration", "translit", "pronunciation")
                if (codeCol != null && defCol != null) {
                    val entries = mutableListOf<StrongEntry>()
                    val qStrongTable = quoteSqlIdentifier(strongTable)
                    val qCode = quoteSqlIdentifier(codeCol)
                    val qDef = quoteSqlIdentifier(defCol)
                    val query = buildString {
                        append("SELECT $qCode, $qDef")
                        append(if (lemmaCol != null) ", ${quoteSqlIdentifier(lemmaCol)}" else ", ''")
                        append(if (translitCol != null) ", ${quoteSqlIdentifier(translitCol)}" else ", ''")
                        append(" FROM $qStrongTable")
                    }
                    sqlite.rawQuery(query, null).use { c ->
                        while (c.moveToNext()) {
                            val rawCode = c.getString(0).orEmpty().trim().uppercase(Locale.ROOT)
                            val def = cleanBibleText(c.getString(1).orEmpty())
                            val lemma = c.getString(2).orEmpty().trim()
                            val translit = c.getString(3).orEmpty().trim()
                            if (rawCode.isNotEmpty() && def.isNotEmpty()) {
                                entries.add(
                                    StrongEntry(
                                        code = rawCode,
                                        language = if (rawCode.startsWith("H")) "HEBREW" else "GREEK",
                                        lemma = lemma.ifEmpty { rawCode },
                                        transliteration = translit.ifEmpty { rawCode },
                                        pronunciation = translit,
                                        shortDef = def.take(120),
                                        detailedDef = def,
                                        etymology = "Importado de $displayName",
                                        usageSummary = "Base local ($strongTable)"
                                    )
                                )
                            }
                        }
                    }
                    if (entries.isNotEmpty()) {
                        onProgress("Indexando ${entries.size} verbetes Strong...")
                        repository.importStrongBatch(entries)
                        return ImportOutcome(
                            success = true,
                            title = "Léxico Strong importado!",
                            details = "${entries.size} verbetes importados de '$displayName'."
                        )
                    }
                }
            }

            // 4. Bible Commentaries table (MyBible .commentaries.SQLite3, e-Sword .cmtx, GitHub commentary DBs)
            val commentaryTable = tables.firstOrNull { name ->
                val l = name.lowercase(Locale.ROOT)
                l == "commentaries" || l == "commentary" || l == "comments" || l == "notes"
            }
            if (commentaryTable != null) {
                val cols = getColumnNames(sqlite, commentaryTable)
                val bookCol = findCol(cols, "book_number", "book_id", "book", "b", "livro")
                val chCol = findCol(cols, "chapter_number_from", "chapter", "ch", "c", "capitulo")
                val vsCol = findCol(cols, "verse_number_from", "verse", "v", "vs", "versiculo")
                val textCol = findCol(cols, "text", "comments", "commentary", "content", "note", "body", "texto")
                val titleCol = findCol(cols, "title", "heading", "marker", "topic")
                if (bookCol != null && chCol != null && textCol != null) {
                    val sourceTitle = displayName.substringBeforeLast('.')
                        .replace('_', ' ')
                        .replace('.', ' ')
                        .trim()
                        .ifBlank { "Comentário Importado" }
                    val buffer = ArrayList<VerseCommentary>(500)
                    var totalComments = 0
                    val qCommentaryTable = quoteSqlIdentifier(commentaryTable)
                    val qBook = quoteSqlIdentifier(bookCol)
                    val qCh = quoteSqlIdentifier(chCol)
                    val qText = quoteSqlIdentifier(textCol)
                    val query = buildString {
                        append("SELECT $qBook, $qCh")
                        append(if (vsCol != null) ", ${quoteSqlIdentifier(vsCol)}" else ", 1")
                        append(", $qText")
                        append(if (titleCol != null) ", ${quoteSqlIdentifier(titleCol)}" else ", ''")
                        append(" FROM $qCommentaryTable")
                    }
                    sqlite.rawQuery(query, null).use { c ->
                        while (c.moveToNext()) {
                            val bookId = normalizeBookId(c.getInt(0))
                            val ch = c.getInt(1)
                            val vs = c.getInt(2).coerceAtLeast(1)
                            val body = cleanBibleText(c.getString(3).orEmpty())
                            val heading = cleanBibleText(c.getString(4).orEmpty())
                            if (bookId in 1..66 && ch > 0 && body.isNotEmpty()) {
                                buffer.add(
                                    VerseCommentary(
                                        bookId = bookId,
                                        chapter = ch,
                                        verse = vs,
                                        source = sourceTitle,
                                        type = "COMENTARIO",
                                        title = heading.ifBlank { "Nota sobre $ch:$vs" },
                                        content = body
                                    )
                                )
                                if (buffer.size >= 500) {
                                    repository.importCommentariesBatch(buffer)
                                    totalComments += buffer.size
                                    buffer.clear()
                                    if (totalComments % 2500 == 0) {
                                        onProgress("Indexando comentários: $totalComments notas...")
                                    }
                                }
                            }
                        }
                    }
                    if (buffer.isNotEmpty()) {
                        repository.importCommentariesBatch(buffer)
                        totalComments += buffer.size
                        buffer.clear()
                    }
                    if (totalComments > 0) {
                        return ImportOutcome(
                            success = true,
                            title = "Comentários bíblicos instalados!",
                            details = "$totalComments notas de comentário de '$sourceTitle' adicionadas à biblioteca."
                        )
                    }
                }
            }

            return ImportOutcome(
                success = false,
                title = "Esquema SQLite não reconhecido",
                details = "Tabelas encontradas: ${tables.joinToString(", ")}. Esperadas tabelas de versículos, comentários, referências ou Strong."
            )
        }
    }

    private suspend fun importJsonFile(
        file: File,
        displayName: String,
        repository: EmetRepository,
        sourceTag: String,
        forcedMeta: KnownBiblePreset?,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        onProgress("Lendo $displayName...")
        val raw = file.readText(Charsets.UTF_8)
        val trimmed = raw.trimStart('\uFEFF').trim()
        val meta = forcedMeta?.toResolvedMeta() ?: resolveTranslationMeta(displayName)

        // Pattern A: Array of books (thiagobodruk/biblia, damarals/biblias, maatheusgois/bible) OR flat array of verses
        if (trimmed.startsWith("[")) {
            val array = JSONArray(trimmed)
            val verses = parseBooksOrFlatJsonArray(array, meta.id)
            if (verses.isNotEmpty()) {
                return saveVersesInChunks(meta, verses, "$sourceTag ($displayName)", repository, onProgress)
            }
        }

        // Pattern B: Root JSON object (either { "books": [...] } OR Strong's dictionary)
        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            val booksArr = root.optJSONArray("books") ?: root.optJSONArray("livros") ?: root.optJSONArray("verses")
            if (booksArr != null) {
                val verses = parseBooksOrFlatJsonArray(booksArr, meta.id)
                if (verses.isNotEmpty()) {
                    return saveVersesInChunks(meta, verses, "$sourceTag ($displayName)", repository, onProgress)
                }
            }

            // Strong's Dictionary JSON Object
            val entries = mutableListOf<StrongEntry>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                val def = obj.optString("strongs_def")
                    .ifBlank { obj.optString("def") }
                    .ifBlank { obj.optString("definition") }
                if (def.isNotBlank()) {
                    val code = key.uppercase(Locale.ROOT)
                    entries.add(
                        StrongEntry(
                            code = code,
                            language = if (code.startsWith("H")) "HEBREW" else "GREEK",
                            lemma = obj.optString("lemma", code),
                            transliteration = obj.optString("xlit", obj.optString("translit", code)),
                            pronunciation = obj.optString("pron", ""),
                            shortDef = def.take(120),
                            detailedDef = def,
                            etymology = obj.optString("derivation", "Léxico Strong JSON"),
                            usageSummary = obj.optString("kjv_def", "Importado de $displayName")
                        )
                    )
                }
            }
            if (entries.isNotEmpty()) {
                onProgress("Indexando ${entries.size} verbetes Strong...")
                repository.importStrongBatch(entries)
                return ImportOutcome(
                    success = true,
                    title = "Dicionário Strong importado!",
                    details = "${entries.size} verbetes Strong adicionados ao léxico local."
                )
            }
        }

        return ImportOutcome(
            success = false,
            title = "JSON não reconhecido",
            details = "Esperado formato padrão de Bíblia em JSON ou dicionário Strong."
        )
    }

    private suspend fun saveVersesInChunks(
        meta: ResolvedMeta,
        verses: List<BibleVerse>,
        sourceLabel: String,
        repository: EmetRepository,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        repository.importTranslationHeader(
            BibleTranslation(
                id = meta.id,
                shortName = meta.shortName,
                fullName = meta.fullName,
                language = meta.language,
                sourceLabel = sourceLabel,
                isOriginal = meta.isOriginal,
                verseCount = 0
            )
        )
        var done = 0
        verses.chunked(1000).forEach { chunk ->
            repository.insertVersesChunk(chunk)
            done += chunk.size
            if (done % 5000 == 0 || done == verses.size) {
                onProgress("Salvando ${meta.shortName}: $done de ${verses.size} versículos...")
            }
        }
        repository.finalizeTranslationImport(meta.id)
        return ImportOutcome(
            success = true,
            title = "${meta.shortName} instalada!",
            details = "${verses.size} versículos adicionados à biblioteca.",
            importedTranslationIds = listOf(meta.id)
        )
    }

    private fun parseBooksOrFlatJsonArray(array: JSONArray, translationId: String): List<BibleVerse> {
        val verses = mutableListOf<BibleVerse>()
        if (array.length() == 0) return verses

        // Flat array of verse objects [{ "book": 1, "chapter": 1, "verse": 1, "text": "..." }]
        val firstObj = array.optJSONObject(0)
        if (firstObj != null && (firstObj.has("text") || firstObj.has("scripture") || firstObj.has("texto")) && firstObj.has("chapter")) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val bookId = normalizeBookId(
                    obj.optInt("book_id", obj.optInt("book", obj.optInt("book_number", 0)))
                )
                val ch = obj.optInt("chapter", 0)
                val vs = obj.optInt("verse", 0)
                val txt = cleanBibleText(obj.optString("text", obj.optString("scripture", obj.optString("texto", ""))))
                if (bookId in 1..66 && ch > 0 && vs > 0 && txt.isNotEmpty()) {
                    verses.add(BibleVerse(translationId = translationId, bookId = bookId, chapter = ch, verse = vs, text = txt))
                }
            }
            if (verses.isNotEmpty()) return verses
        }

        // Standard array of 66 book objects with "chapters"
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val chapters = obj.optJSONArray("chapters") ?: obj.optJSONArray("capitulos") ?: continue
            val bookId = i + 1
            if (bookId !in 1..66) continue

            for (cIdx in 0 until chapters.length()) {
                val rawChapter = chapters.opt(cIdx)
                when (rawChapter) {
                    is JSONArray -> {
                        for (vIdx in 0 until rawChapter.length()) {
                            val txt = cleanBibleText(rawChapter.optString(vIdx))
                            if (txt.isNotEmpty()) {
                                verses.add(
                                    BibleVerse(
                                        translationId = translationId,
                                        bookId = bookId,
                                        chapter = cIdx + 1,
                                        verse = vIdx + 1,
                                        text = txt
                                    )
                                )
                            }
                        }
                    }
                    is JSONObject -> {
                        val chNum = rawChapter.optInt("chapter", rawChapter.optInt("number", cIdx + 1))
                        val vArr = rawChapter.optJSONArray("verses") ?: rawChapter.optJSONArray("versiculos") ?: continue
                        for (vIdx in 0 until vArr.length()) {
                            val vItem = vArr.opt(vIdx)
                            if (vItem is JSONObject) {
                                val vsNum = vItem.optInt("verse", vItem.optInt("number", vIdx + 1))
                                val txt = cleanBibleText(vItem.optString("text", vItem.optString("texto", "")))
                                if (txt.isNotEmpty()) {
                                    verses.add(BibleVerse(translationId = translationId, bookId = bookId, chapter = chNum, verse = vsNum, text = txt))
                                }
                            } else if (vItem is String) {
                                val txt = cleanBibleText(vItem)
                                if (txt.isNotEmpty()) {
                                    verses.add(BibleVerse(translationId = translationId, bookId = bookId, chapter = chNum, verse = vIdx + 1, text = txt))
                                }
                            }
                        }
                    }
                }
            }
        }
        return verses
    }

    private suspend fun importDelimitedFile(
        file: File,
        displayName: String,
        repository: EmetRepository,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val lower = displayName.lowercase(Locale.ROOT)
        // 1. STEPBible Lexicons (TBESH Hebrew / TBESG Greek)
        if (lower.contains("tbesh") || lower.contains("tbesg")) {
            return importStepBibleLexicon(file, displayName, repository, onProgress)
        }
        // 1b. STEPBible Tagged Original Texts + Interlinear (TAHOT Hebrew OT / TAGNT Greek NT)
        if (lower.contains("tahot") || lower.contains("tagnt")) {
            return importStepBibleTaggedText(file, displayName, repository, onProgress)
        }
        // 2. Cross-references TSK / OpenBible (cross_references.txt / .tsv / .csv)
        if (lower.contains("cross_ref") || lower.contains("tsk") || lower.contains("reference")) {
            val xrefOutcome = importCrossReferencesText(file, displayName, repository, onProgress)
            if (xrefOutcome.success) return xrefOutcome
        }

        // 3. Interlinear TSV (custom 8-column format or STEPBible TAHOT/TAGNT)
        val interlinear = ArrayList<InterlinearWord>(500)
        val strongEntries = ArrayList<StrongEntry>(250)
        val xrefs = ArrayList<CrossReference>(500)
        var totalInterlinear = 0
        var totalStrong = 0
        var totalXrefs = 0
        var wordOrder = 1
        var lastRef = ""

        BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("=") && !trimmed.startsWith("From Verse")) {
                    val cols = line.split('\t')
                    if (cols.size >= 8 && cols[0].trim().toIntOrNull() != null) {
                        // Standard 8-column Emet TSV
                        val bookId = cols[0].trim().toInt()
                        val ch = cols[1].trim().toIntOrNull()
                        val vs = cols[2].trim().toIntOrNull()
                        if (bookId in 1..66 && ch != null && vs != null) {
                            val refKey = "$bookId:$ch:$vs"
                            if (refKey != lastRef) {
                                wordOrder = 1
                                lastRef = refKey
                            }
                            interlinear.add(
                                InterlinearWord(
                                    bookId = bookId,
                                    chapter = ch,
                                    verse = vs,
                                    wordOrder = wordOrder++,
                                    originalText = cols[3].trim(),
                                    transliteration = cols[4].trim(),
                                    strongCode = cols[5].trim().uppercase(Locale.ROOT),
                                    morphCode = cols[6].trim(),
                                    lemma = cols[3].trim(),
                                    glossPt = cols[7].trim()
                                )
                            )
                            if (interlinear.size >= 500) {
                                repository.importInterlinearBatch(interlinear)
                                totalInterlinear += interlinear.size
                                interlinear.clear()
                                if (totalInterlinear % 5000 == 0) {
                                    onProgress("Importando interlinear: $totalInterlinear palavras...")
                                }
                            }
                        }
                    } else if (cols.size >= 6 && (cols[0].startsWith("H") || cols[0].startsWith("G")) && cols[0].length in 2..7) {
                        // Generic STEPBible Lexicon row fallback
                        val code = cols[0].trim().uppercase(Locale.ROOT)
                        val lemma = cols.getOrNull(3).orEmpty().trim()
                        val translit = cols.getOrNull(4).orEmpty().trim()
                        val gloss = cols.getOrNull(6).orEmpty().trim()
                        val meaning = cleanBibleText(cols.getOrNull(7).orEmpty())
                        if (gloss.isNotBlank() || meaning.isNotBlank()) {
                            strongEntries.add(
                                StrongEntry(
                                    code = code,
                                    language = if (code.startsWith("H")) "HEBREW" else "GREEK",
                                    lemma = lemma.ifEmpty { code },
                                    transliteration = translit.ifEmpty { code },
                                    pronunciation = translit,
                                    shortDef = gloss.ifBlank { meaning.take(100) },
                                    detailedDef = meaning.ifBlank { gloss },
                                    etymology = "Base Léxica ($displayName)",
                                    usageSummary = "Léxico Strong integrado"
                                )
                            )
                            if (strongEntries.size >= 250) {
                                repository.importStrongBatch(strongEntries)
                                totalStrong += strongEntries.size
                                strongEntries.clear()
                                if (totalStrong % 1000 == 0) {
                                    onProgress("Importando léxico Strong: $totalStrong verbetes...")
                                }
                            }
                        }
                    } else if (cols.size >= 2) {
                        // Try OpenBible TSK line: Gen.1.1\tJohn.1.1\t100
                        val fromParsed = parseOsisRef(cols[0])
                        val toParsed = parseOsisRef(cols[1].substringBefore('-'))
                        if (fromParsed != null && toParsed != null) {
                            xrefs.add(
                                CrossReference(
                                    fromBookId = fromParsed.first,
                                    fromChapter = fromParsed.second,
                                    fromVerse = fromParsed.third,
                                    toBookId = toParsed.first,
                                    toChapter = toParsed.second,
                                    toVerse = toParsed.third,
                                    category = "TSK",
                                    note = "Referência cruzada do Tesouro de Conhecimento das Escrituras (TSK)."
                                )
                            )
                            if (xrefs.size >= 1000) {
                                repository.importCrossReferencesBatch(xrefs)
                                totalXrefs += xrefs.size
                                xrefs.clear()
                                if (totalXrefs % 5000 == 0) {
                                    onProgress("Importando referências TSK: $totalXrefs...")
                                }
                            }
                        }
                    }
                }
                line = reader.readLine()
            }
        }

        if (interlinear.isNotEmpty()) {
            repository.importInterlinearBatch(interlinear)
            totalInterlinear += interlinear.size
        }
        if (strongEntries.isNotEmpty()) {
            repository.importStrongBatch(strongEntries)
            totalStrong += strongEntries.size
        }
        if (xrefs.isNotEmpty()) {
            repository.importCrossReferencesBatch(xrefs)
            totalXrefs += xrefs.size
        }

        return when {
            totalInterlinear > 0 -> ImportOutcome(
                success = true,
                title = "Interlinear TSV importado!",
                details = "$totalInterlinear palavras originais com Strong e morfologia importadas de '$displayName'."
            )
            totalStrong > 0 -> ImportOutcome(
                success = true,
                title = "Léxico Strong completo importado!",
                details = "$totalStrong verbetes adicionados de '$displayName'."
            )
            totalXrefs > 0 -> ImportOutcome(
                success = true,
                title = "Referências Cruzadas TSK importadas!",
                details = "$totalXrefs conexões bíblicas salvas de '$displayName'."
            )
            else -> ImportOutcome(
                success = false,
                title = "Arquivo de texto incompatível",
                details = "Não foi possível identificar estrutura de Bíblia, Léxico Strong, Interlinear ou Referências TSK em '$displayName'."
            )
        }
    }

    private suspend fun importStepBibleLexicon(
        file: File,
        displayName: String,
        repository: EmetRepository,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val isHebrew = displayName.lowercase(Locale.ROOT).contains("tbesh")
        val lang = if (isHebrew) "HEBREW" else "GREEK"
        val sourceLabel = if (isHebrew) "Léxico Hebraico Completo (BDB + Strong)" else "Léxico Grego Completo (Abbott-Smith + Strong)"
        val buffer = ArrayList<StrongEntry>(250)
        var total = 0

        BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                val cols = line.split('\t')
                if (cols.size >= 7) {
                    val rawCode = cols[0].trim().uppercase(Locale.ROOT)
                    if (Regex("^[HG]\\d{3,5}[A-Z]?$").matches(rawCode)) {
                        val lemma = cols.getOrNull(3).orEmpty().trim()
                        val translit = cols.getOrNull(4).orEmpty().trim()
                        val morphInfo = cols.getOrNull(5).orEmpty().trim()
                        val shortGloss = PortugueseTranslator.translateOfflineDeterministic(cleanBibleText(cols.getOrNull(6).orEmpty()))
                        val longDef = PortugueseTranslator.translateOfflineDeterministic(cleanBibleText(cols.getOrNull(7).orEmpty()))
                        if (shortGloss.isNotBlank() || longDef.isNotBlank()) {
                            buffer.add(
                                StrongEntry(
                                    code = rawCode,
                                    language = lang,
                                    lemma = lemma.ifEmpty { rawCode },
                                    transliteration = translit.ifEmpty { rawCode },
                                    pronunciation = translit,
                                    shortDef = shortGloss.ifBlank { longDef.take(100) },
                                    detailedDef = longDef.ifBlank { shortGloss },
                                    bdbThayerDef = "",
                                    etymology = sourceLabel,
                                    usageSummary = if (morphInfo.isNotBlank()) "Morfologia: $morphInfo · $sourceLabel" else sourceLabel
                                )
                            )
                            if (buffer.size >= 250) {
                                repository.importStrongBatch(buffer)
                                total += buffer.size
                                buffer.clear()
                                if (total % 1000 == 0) {
                                    onProgress("Indexando léxico ${if (isHebrew) "Hebraico" else "Grego"}: $total verbetes...")
                                }
                            }
                        }
                    }
                }
                line = reader.readLine()
            }
        }
        if (buffer.isNotEmpty()) {
            repository.importStrongBatch(buffer)
            total += buffer.size
        }
        return if (total > 0) {
            ImportOutcome(
                success = true,
                title = "Léxico ${if (isHebrew) "Hebraico Completo" else "Grego Completo"} instalado!",
                details = "$total verbetes completos adicionados à biblioteca."
            )
        } else {
            ImportOutcome(
                success = false,
                title = "Nenhum verbete encontrado",
                details = "O arquivo '$displayName' não continha linhas válidas de léxico Strong."
            )
        }
    }

    private suspend fun importStepBibleTaggedText(
        file: File,
        displayName: String,
        repository: EmetRepository,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val isHebrew = displayName.lowercase(Locale.ROOT).contains("tahot")
        val translationId = if (isHebrew) EmetSeedCatalog.WLC_ID else EmetSeedCatalog.SBLGNT_ID
        val shortName = if (isHebrew) "Hebraico WLC" else "Grego SBLGNT"
        val fullName = if (isHebrew) {
            "Códice de Leningrado Massorético Completo (WLC)"
        } else {
            "Novo Testamento Grego Crítico Completo (SBLGNT)"
        }
        val existingInterlinearChapters = repository.getExistingInterlinearChapterSet()

        repository.importTranslationHeader(
            BibleTranslation(
                id = translationId,
                shortName = shortName,
                fullName = fullName,
                language = if (isHebrew) "he" else "el",
                sourceLabel = "Originais",
                isOriginal = true,
                verseCount = 0
            )
        )

        val verseBuffer = ArrayList<BibleVerse>(500)
        val wordBuffer = ArrayList<InterlinearWord>(2500)
        var totalVerses = 0
        var totalWords = 0

        var currentRef: Triple<Int, Int, Int>? = null
        val currentVerseTokens = StringBuilder()
        var currentWordOrder = 1

        suspend fun flushCurrentVerse() {
            val ref = currentRef ?: return
            val assembled = currentVerseTokens.toString().trim()
            if (assembled.isNotEmpty()) {
                verseBuffer.add(
                    BibleVerse(
                        translationId = translationId,
                        bookId = ref.first,
                        chapter = ref.second,
                        verse = ref.third,
                        text = assembled
                    )
                )
                if (verseBuffer.size >= 500) {
                    repository.insertVersesChunk(verseBuffer)
                    totalVerses += verseBuffer.size
                    verseBuffer.clear()
                    onProgress("Indexando $shortName: $totalVerses versículos · $totalWords palavras...")
                }
            }
            currentVerseTokens.clear()
            currentWordOrder = 1
        }

        val strongRegex = Regex("""([HG]\d{3,5})""")

        BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                val cols = line.split('\t')
                if (cols.size >= 4 && cols[0].contains('#') && cols[0].contains('.')) {
                    val osisPart = cols[0].substringBefore('#').substringBefore('(').trim()
                    val ref = parseOsisRef(osisPart)
                    if (ref != null) {
                        if (currentRef != ref) {
                            flushCurrentVerse()
                            currentRef = ref
                        }

                        val originalWord: String
                        val translit: String
                        val gloss: String
                        val strongCode: String
                        val morphCode: String
                        val lemma: String

                        if (isHebrew) {
                            originalWord = cols.getOrNull(1).orEmpty().replace("/", "").trim()
                            translit = cols.getOrNull(2).orEmpty().replace("/", "").trim()
                            gloss = cleanBibleText(cols.getOrNull(3).orEmpty().replace("/", " "))
                            val rawStrongs = cols.getOrNull(4).orEmpty()
                            val allMatches = strongRegex.findAll(rawStrongs).map { it.groupValues[1] }.toList()
                            strongCode = allMatches.firstOrNull { !it.startsWith("H9") }
                                ?: allMatches.firstOrNull()
                                ?: ""
                            morphCode = cols.getOrNull(5).orEmpty().trim().take(24)
                            lemma = originalWord
                        } else {
                            val rawGreekCol = cols.getOrNull(1).orEmpty().trim()
                            val parenStart = rawGreekCol.indexOf('(')
                            val parenEnd = rawGreekCol.indexOf(')', startIndex = (parenStart + 1).coerceAtLeast(0))
                            originalWord = if (parenStart > 0) rawGreekCol.substring(0, parenStart).trim() else rawGreekCol
                            translit = if (parenStart >= 0 && parenEnd > parenStart) {
                                rawGreekCol.substring(parenStart + 1, parenEnd).trim()
                            } else {
                                ""
                            }
                            gloss = cleanBibleText(cols.getOrNull(2).orEmpty())
                            val strongMorph = cols.getOrNull(3).orEmpty().trim()
                            val rawStrongPart = strongMorph.substringBefore('=')
                            strongCode = strongRegex.find(rawStrongPart)?.groupValues?.get(1).orEmpty()
                            morphCode = strongMorph.substringAfter('=', "").trim().take(24)
                            val dictCol = cols.getOrNull(4).orEmpty().trim()
                            lemma = dictCol.substringBefore('=').trim().ifBlank { originalWord }
                        }

                        if (originalWord.isNotBlank()) {
                            if (currentVerseTokens.isNotEmpty()) currentVerseTokens.append(' ')
                            currentVerseTokens.append(originalWord)

                            // Preserve curated Portuguese glosses on already-populated chapters; fill all remaining chapters!
                            if ((ref.first to ref.second) !in existingInterlinearChapters && strongCode.isNotBlank()) {
                                wordBuffer.add(
                                    InterlinearWord(
                                        bookId = ref.first,
                                        chapter = ref.second,
                                        verse = ref.third,
                                        wordOrder = currentWordOrder++,
                                        originalText = originalWord,
                                        transliteration = translit.ifBlank { originalWord },
                                        strongCode = strongCode,
                                        morphCode = morphCode.ifBlank { if (isHebrew) "HEB" else "GRK" },
                                        lemma = lemma,
                                        glossPt = PortugueseTranslator.translateOfflineDeterministic(gloss).ifBlank { translit }.take(40)
                                    )
                                )
                                if (wordBuffer.size >= 2500) {
                                    repository.importInterlinearBatch(wordBuffer)
                                    totalWords += wordBuffer.size
                                    wordBuffer.clear()
                                }
                            }
                        }
                    }
                }
                line = reader.readLine()
            }
        }

        flushCurrentVerse()
        if (verseBuffer.isNotEmpty()) {
            repository.insertVersesChunk(verseBuffer)
            totalVerses += verseBuffer.size
            verseBuffer.clear()
        }
        if (wordBuffer.isNotEmpty()) {
            repository.importInterlinearBatch(wordBuffer)
            totalWords += wordBuffer.size
            wordBuffer.clear()
        }

        if (totalVerses > 0) {
            repository.finalizeTranslationImport(translationId)
            return ImportOutcome(
                success = true,
                title = "$shortName atualizado!",
                details = "$totalVerses versículos originais e $totalWords palavras interlineares com Strong e morfologia salvas de '$displayName'.",
                importedTranslationIds = listOf(translationId)
            )
        }

        return ImportOutcome(
            success = false,
            title = "Nenhum texto original encontrado",
            details = "O arquivo '$displayName' não continha linhas de texto original interlinear reconhecíveis."
        )
    }

    private suspend fun importCrossReferencesText(
        file: File,
        displayName: String,
        repository: EmetRepository,
        onProgress: (String) -> Unit
    ): ImportOutcome {
        val buffer = ArrayList<CrossReference>(1000)
        var total = 0
        // Cap at 40,000 highest-relevance links so first-time indexing finishes quickly on all devices
        val maxLinks = 40_000

        BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8)).use { reader ->
            var line = reader.readLine()
            while (line != null && total < maxLinks) {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("From")) {
                    val sep = if (trimmed.contains('\t')) '\t' else ','
                    val cols = trimmed.split(sep)
                    if (cols.size >= 2) {
                        val fromRef = parseOsisRef(cols[0])
                        val toRef = parseOsisRef(cols[1].substringBefore('-'))
                        if (fromRef != null && toRef != null) {
                            buffer.add(
                                CrossReference(
                                    fromBookId = fromRef.first,
                                    fromChapter = fromRef.second,
                                    fromVerse = fromRef.third,
                                    toBookId = toRef.first,
                                    toChapter = toRef.second,
                                    toVerse = toRef.third,
                                    category = "TSK",
                                    note = "Referência paralela do Tesouro de Conhecimento das Escrituras (TSK)."
                                )
                            )
                            if (buffer.size >= 1000) {
                                repository.importCrossReferencesBatch(buffer)
                                total += buffer.size
                                buffer.clear()
                                if (total % 5000 == 0) {
                                    onProgress("Indexando referências TSK: $total...")
                                }
                            }
                        }
                    }
                }
                line = reader.readLine()
            }
        }
        if (buffer.isNotEmpty()) {
            repository.importCrossReferencesBatch(buffer)
            total += buffer.size
        }
        return if (total > 0) {
            ImportOutcome(
                success = true,
                title = "Referências Cruzadas TSK instaladas!",
                details = "$total conexões temáticas salvas localmente de '$displayName'."
            )
        } else {
            ImportOutcome(false, "Formato TSK não reconhecido", "Nenhuma referência válida encontrada em '$displayName'.")
        }
    }

    private fun parseOsisRef(raw: String): Triple<Int, Int, Int>? {
        val clean = raw.trim().replace("\"", "").substringBefore('(').trim()
        val parts = clean.split('.')
        if (parts.size < 3) return null
        val bookKey = parts[0].lowercase(Locale.ROOT)
        val bookId = bookAbbrevMap[bookKey] ?: parts[0].toIntOrNull()?.let { normalizeBookId(it) } ?: return null
        val ch = parts[1].filter { it.isDigit() }.toIntOrNull() ?: return null
        val vs = parts[2].filter { it.isDigit() }.toIntOrNull() ?: return null
        return if (bookId in 1..66 && ch > 0 && vs > 0) Triple(bookId, ch, vs) else null
    }

    private data class ResolvedMeta(
        val id: String,
        val shortName: String,
        val fullName: String,
        val language: String = "pt-BR",
        val isOriginal: Boolean = false
    )

    private fun KnownBiblePreset.toResolvedMeta() = ResolvedMeta(
        id = id,
        shortName = shortName,
        fullName = fullName,
        language = language,
        isOriginal = isOriginal
    )

    private fun resolveTranslationMeta(displayName: String): ResolvedMeta {
        val baseName = displayName.substringBeforeLast('.').trim().ifBlank { "Bíblia Importada" }
        val normalized = baseName.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        val tokens = normalized.split('_').filter { it.isNotBlank() }.toSet()

        val matched = knownPortuguesePresets.firstOrNull { preset ->
            preset.matchTokens.any { tok ->
                tok == normalized || tok in tokens || normalized.startsWith("${tok}_") || normalized.endsWith("_$tok")
            }
        }
        if (matched != null) {
            return matched.toResolvedMeta()
        }
        val cleanId = "IMP_" + baseName.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]+"), "_").take(18)
        return ResolvedMeta(
            id = cleanId,
            shortName = baseName.take(14),
            fullName = baseName
        )
    }

    private fun normalizeBookId(raw: Int): Int {
        if (raw in 1..66) return raw
        return myBibleBookMap[raw] ?: if (raw >= 10 && raw % 10 == 0) (raw / 10).coerceIn(1, 66) else raw
    }

    private fun getColumnNames(db: SQLiteDatabase, table: String): Set<String> {
        val result = mutableSetOf<String>()
        val quotedTable = quoteSqlIdentifier(table)
        db.rawQuery("PRAGMA table_info($quotedTable)", null).use { c ->
            while (c.moveToNext()) {
                result.add(c.getString(1).lowercase(Locale.ROOT))
            }
        }
        return result
    }

    private fun findCol(cols: Set<String>, vararg candidates: String): String? =
        candidates.firstOrNull { it in cols }

    private fun cleanBibleText(raw: String): String =
        ExegeticalFormatter.normalizeHtmlPreservingParagraphs(raw)

    private fun copyToTemp(context: Context, uri: Uri, filename: String): File {
        val file = File(context.cacheDir, sanitizeTempFilename(filename))
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                copyBounded(input, output, MAX_IMPORT_DECOMPRESSED_BYTES, "arquivo selecionado")
            }
        }
        return file
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: "arquivo_local"
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "arquivo_local"
    }
}
