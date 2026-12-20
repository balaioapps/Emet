package com.example.domain

import com.example.data.local.EmetSeedCatalog
import com.example.data.model.BibleBook
import com.example.data.model.ChapterReadProgress
import com.example.data.model.ReadingPlanDay
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Deterministic generator for 9 complete, zero-gap biblical reading plans:
 * Whole-Bible plans across multiple speeds:
 * 1. Bíblia Inteira em 30 Dias (1 Mês · ~40 capítulos/dia)
 * 2. Bíblia Inteira em 60 Dias (2 Meses · ~20 capítulos/dia)
 * 3. Bíblia Inteira em 90 Dias (3 Meses · ~13 capítulos/dia)
 * 4. Bíblia Inteira em 120 Dias (4 Meses · ~10 capítulos/dia)
 * 5. Bíblia Inteira em 180 Dias (6 Meses · ~7 capítulos/dia)
 * 6. Bíblia Inteira em 365 Dias (1 Ano · ~3–4 capítulos/dia)
 * Focused plans:
 * 7. Novo Testamento em 90 Dias (260 capítulos)
 * 8. Evangelhos em 30 Dias (89 capítulos)
 * 9. Salmos e Provérbios em 60 Dias (181 capítulos)
 */
object ReadingPlanCatalog {

    const val PLAN_BIBLE_30 = "bible_30"
    const val PLAN_BIBLE_60 = "bible_60"
    const val PLAN_BIBLE_90 = "bible_90"
    const val PLAN_BIBLE_120 = "bible_120"
    const val PLAN_BIBLE_180 = "bible_180"
    const val PLAN_BIBLE_365 = "bible_365"
    const val PLAN_NT_90 = "nt_90"
    const val PLAN_GOSPELS_30 = "gospels_30"
    const val PLAN_PSALMS_PROVERBS_60 = "psalms_proverbs_60"

    const val TOTAL_BIBLE_CHAPTERS = 1189
    const val EXPECTED_TOTAL_DAYS = 30 + 60 + 90 + 120 + 180 + 365 + 90 + 30 + 60 // 1025 days across 9 complete plans

    data class PlanMeta(
        val id: String,
        val title: String,
        val shortLabel: String,
        val description: String,
        val totalDays: Int,
        val totalChapters: Int,
        val isWholeBible: Boolean = false,
        val dailyPaceLabel: String = ""
    )

    val plans: List<PlanMeta> = listOf(
        PlanMeta(
            id = PLAN_BIBLE_365,
            title = "Bíblia Inteira em 365 Dias (1 Ano)",
            shortLabel = "Bíblia 1 Ano",
            description = "Leitura completa de todos os 1.189 capítulos das Escrituras em um ano, de Gênesis a Apocalipse.",
            totalDays = 365,
            totalChapters = 1189,
            isWholeBible = true,
            dailyPaceLabel = "~3–4 cap/dia"
        ),
        PlanMeta(
            id = PLAN_BIBLE_180,
            title = "Bíblia Inteira em 180 Dias (6 Meses)",
            shortLabel = "Bíblia 6 Meses",
            description = "Leia toda a Bíblia em 6 meses com ritmo equilibrado de Gênesis a Apocalipse.",
            totalDays = 180,
            totalChapters = 1189,
            isWholeBible = true,
            dailyPaceLabel = "~7 cap/dia"
        ),
        PlanMeta(
            id = PLAN_BIBLE_120,
            title = "Bíblia Inteira em 120 Dias (4 Meses)",
            shortLabel = "Bíblia 4 Meses",
            description = "Jornada firme de 4 meses para completar todos os 1.189 capítulos das Escrituras.",
            totalDays = 120,
            totalChapters = 1189,
            isWholeBible = true,
            dailyPaceLabel = "~10 cap/dia"
        ),
        PlanMeta(
            id = PLAN_BIBLE_90,
            title = "Bíblia Inteira em 90 Dias (3 Meses)",
            shortLabel = "Bíblia 3 Meses",
            description = "Leia toda a Bíblia em 3 meses de imersão diária de Gênesis a Apocalipse.",
            totalDays = 90,
            totalChapters = 1189,
            isWholeBible = true,
            dailyPaceLabel = "~13 cap/dia"
        ),
        PlanMeta(
            id = PLAN_BIBLE_60,
            title = "Bíblia Inteira em 60 Dias (2 Meses)",
            shortLabel = "Bíblia 2 Meses",
            description = "Imersão acelerada para ler toda a Bíblia em 2 meses.",
            totalDays = 60,
            totalChapters = 1189,
            isWholeBible = true,
            dailyPaceLabel = "~20 cap/dia"
        ),
        PlanMeta(
            id = PLAN_BIBLE_30,
            title = "Bíblia Inteira em 30 Dias (1 Mês)",
            shortLabel = "Bíblia 30 Dias",
            description = "Desafio intensivo: toda a Bíblia (1.189 capítulos) em apenas 30 dias.",
            totalDays = 30,
            totalChapters = 1189,
            isWholeBible = true,
            dailyPaceLabel = "~40 cap/dia"
        ),
        PlanMeta(
            id = PLAN_NT_90,
            title = "Novo Testamento em 90 Dias",
            shortLabel = "NT 90d",
            description = "Todos os 260 capítulos do Novo Testamento em três meses de imersão diária.",
            totalDays = 90,
            totalChapters = 260,
            isWholeBible = false,
            dailyPaceLabel = "~3 cap/dia"
        ),
        PlanMeta(
            id = PLAN_GOSPELS_30,
            title = "Evangelhos em 30 Dias",
            shortLabel = "Evangelhos 30d",
            description = "Os 89 capítulos de Mateus, Marcos, Lucas e João em 30 dias contínuos.",
            totalDays = 30,
            totalChapters = 89,
            isWholeBible = false,
            dailyPaceLabel = "~3 cap/dia"
        ),
        PlanMeta(
            id = PLAN_PSALMS_PROVERBS_60,
            title = "Salmos e Provérbios em 60 Dias",
            shortLabel = "Salmos & Pv 60d",
            description = "Todos os 150 Salmos e os 31 capítulos de Provérbios para devoção e sabedoria diária.",
            totalDays = 60,
            totalChapters = 181,
            isWholeBible = false,
            dailyPaceLabel = "~3 cap/dia"
        )
    )

    fun buildAllCompletePlanDays(books: List<BibleBook> = EmetSeedCatalog.books): List<ReadingPlanDay> {
        val booksById = books.associateBy { it.id }
        val result = ArrayList<ReadingPlanDay>(EXPECTED_TOTAL_DAYS)

        val wholeBibleChapters = expandBookRange(books, 1..66)
        val ntChapters = expandBookRange(books, 40..66)
        val gospelsChapters = expandBookRange(books, 40..43)
        val psalmsProverbsChapters = expandBookRange(books, 19..20)

        plans.forEach { meta ->
            val chapters = when (meta.id) {
                PLAN_NT_90 -> ntChapters
                PLAN_GOSPELS_30 -> gospelsChapters
                PLAN_PSALMS_PROVERBS_60 -> psalmsProverbsChapters
                else -> wholeBibleChapters
            }
            result += distributeChaptersIntoPlan(
                meta = meta,
                chapters = chapters,
                booksById = booksById
            )
        }

        return result
    }

    private fun expandBookRange(books: List<BibleBook>, range: IntRange): List<Pair<Int, Int>> {
        val list = mutableListOf<Pair<Int, Int>>()
        books.filter { it.id in range }.sortedBy { it.id }.forEach { book ->
            for (ch in 1..book.chapterCount) {
                list.add(book.id to ch)
            }
        }
        return list
    }

    private fun distributeChaptersIntoPlan(
        meta: PlanMeta,
        chapters: List<Pair<Int, Int>>,
        booksById: Map<Int, BibleBook>
    ): List<ReadingPlanDay> {
        val totalChapters = chapters.size
        val totalDays = meta.totalDays
        val days = ArrayList<ReadingPlanDay>(totalDays)

        for (day in 1..totalDays) {
            val startIdx = (((day - 1).toDouble() * totalChapters) / totalDays).roundToInt()
                .coerceIn(0, totalChapters - 1)
            val endIdxExclusive = ((day.toDouble() * totalChapters) / totalDays).roundToInt()
                .coerceIn(startIdx + 1, totalChapters)

            val slice = chapters.subList(startIdx, endIdxExclusive)
            val first = slice.first()
            val last = slice.last()
            val spec = slice.joinToString(";") { "${it.first}:${it.second}" }
            val readableRange = formatChapterSlice(slice, booksById)
            val chapterCountLabel = if (slice.size == 1) "1 capítulo" else "${slice.size} capítulos"

            days.add(
                ReadingPlanDay(
                    id = "${meta.id}_day_${day.toString().padStart(3, '0')}",
                    planId = meta.id,
                    planTitle = meta.title,
                    planDescription = meta.description,
                    dayNumber = day,
                    title = readableRange,
                    bookId = first.first,
                    chapter = first.second,
                    chapterEnd = if (first.first == last.first) last.second else first.second,
                    passagesSpec = spec,
                    summaryPt = "Dia $day de $totalDays · $chapterCountLabel"
                )
            )
        }
        return days
    }

    fun formatChapterSlice(
        slice: List<Pair<Int, Int>>,
        booksById: Map<Int, BibleBook>
    ): String {
        if (slice.isEmpty()) return ""
        val segments = mutableListOf<String>()
        var currentBookId = slice.first().first
        var rangeStart = slice.first().second
        var rangeEnd = rangeStart

        fun flush() {
            val name = booksById[currentBookId]?.name ?: "Livro $currentBookId"
            segments.add(if (rangeStart == rangeEnd) "$name $rangeStart" else "$name $rangeStart–$rangeEnd")
        }

        for (i in 1 until slice.size) {
            val (b, c) = slice[i]
            if (b == currentBookId && c == rangeEnd + 1) {
                rangeEnd = c
            } else {
                flush()
                currentBookId = b
                rangeStart = c
                rangeEnd = c
            }
        }
        flush()
        return segments.joinToString(" · ")
    }

    fun parsePassagesSpec(day: ReadingPlanDay): List<Pair<Int, Int>> {
        if (day.passagesSpec.isNotBlank()) {
            val parsed = day.passagesSpec.split(";").mapNotNull { token ->
                val parts = token.split(":")
                if (parts.size >= 2) {
                    val b = parts[0].toIntOrNull()
                    val c = parts[1].toIntOrNull()
                    if (b != null && c != null) b to c else null
                } else null
            }
            if (parsed.isNotEmpty()) return parsed
        }
        val end = day.chapterEnd.coerceAtLeast(day.chapter)
        return (day.chapter..end).map { ch -> day.bookId to ch }
    }

    /**
     * Calculates consecutive days with at least one completed chapter or reading plan day.
     */
    fun computeReadingStreakDays(
        completedChapters: List<ChapterReadProgress>,
        completedDays: List<ReadingPlanDay>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val activeDayIndices = mutableSetOf<Int>()
        completedChapters.forEach {
            if (it.completedAt > 0L) activeDayIndices.add(epochDayLocal(it.completedAt))
        }
        completedDays.forEach {
            if (it.isCompleted && it.completedAt > 0L) activeDayIndices.add(epochDayLocal(it.completedAt))
        }
        if (activeDayIndices.isEmpty()) return 0

        val today = epochDayLocal(nowMillis)
        var cursor = when {
            today in activeDayIndices -> today
            (today - 1) in activeDayIndices -> today - 1
            else -> return 0
        }
        var streak = 0
        while (cursor in activeDayIndices) {
            streak++
            cursor--
        }
        return streak
    }

    private fun epochDayLocal(timestampMillis: Long): Int {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (cal.timeInMillis / 86_400_000L).toInt()
    }
}
