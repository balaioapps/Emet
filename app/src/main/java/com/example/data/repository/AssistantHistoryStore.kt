package com.example.data.repository

import android.content.Context
import com.example.domain.AssistantActiveRef
import com.example.domain.AssistantAnswerPayload
import com.example.domain.AssistantCitationHit
import com.example.domain.AssistantCommentaryHit
import com.example.domain.AssistantConversationContext
import com.example.domain.AssistantDevotionalHit
import com.example.domain.AssistantDictHit
import com.example.domain.AssistantFollowUpIntent
import com.example.domain.AssistantHarmonyHit
import com.example.domain.AssistantMessage
import com.example.domain.AssistantPanoramaHit
import com.example.domain.AssistantPersonalNoteHit
import com.example.domain.AssistantStrongHit
import com.example.domain.AssistantStudyMode
import com.example.domain.AssistantTranslationComparison
import com.example.domain.AssistantVerseHit
import com.example.domain.LexicalDiffEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedAssistantSession(
    val id: String,
    val title: String,
    val updatedAtMs: Long,
    val messages: List<AssistantMessage>,
    val context: AssistantConversationContext = AssistantConversationContext()
)

data class AssistantHistorySnapshot(
    val activeSessionId: String? = null,
    val sessions: List<SavedAssistantSession> = emptyList()
)

class AssistantHistoryStore(private val context: Context) {

    private val fileMutex = Mutex()

    private fun historyFile(): File = File(context.filesDir, FILE_NAME)

    suspend fun load(): AssistantHistorySnapshot = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val file = historyFile()
            if (!file.exists()) return@withLock AssistantHistorySnapshot()
            runCatching {
                val root = JSONObject(file.readText(Charsets.UTF_8))
                val activeId = root.optString("activeSessionId", "").ifBlank { null }
                val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
                val sessions = buildList {
                    for (i in 0 until sessionsArr.length()) {
                        val obj = sessionsArr.optJSONObject(i) ?: continue
                        parseSession(obj)?.let { add(it) }
                    }
                }.sortedByDescending { it.updatedAtMs }.take(MAX_SESSIONS)
                AssistantHistorySnapshot(
                    activeSessionId = activeId?.takeIf { id -> sessions.any { it.id == id } },
                    sessions = sessions
                )
            }.getOrDefault(AssistantHistorySnapshot())
        }
    }

    suspend fun save(snapshot: AssistantHistorySnapshot) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            runCatching {
                val trimmedSessions = snapshot.sessions
                    .filter { it.messages.isNotEmpty() }
                    .sortedByDescending { it.updatedAtMs }
                    .take(MAX_SESSIONS)
                    .map { s ->
                        if (s.messages.size > MAX_MESSAGES_PER_SESSION) {
                            s.copy(messages = s.messages.takeLast(MAX_MESSAGES_PER_SESSION))
                        } else {
                            s
                        }
                    }

                val root = JSONObject().apply {
                    put("version", 1)
                    put("activeSessionId", snapshot.activeSessionId.orEmpty())
                    val arr = JSONArray()
                    trimmedSessions.forEach { arr.put(serializeSession(it)) }
                    put("sessions", arr)
                }

                val target = historyFile()
                val tmp = File(context.filesDir, "$FILE_NAME.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(root.toString(), Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            runCatching {
                historyFile().delete()
                File(context.filesDir, "$FILE_NAME.tmp").delete()
            }
        }
    }

    private fun serializeSession(session: SavedAssistantSession): JSONObject = JSONObject().apply {
        put("id", session.id)
        put("title", session.title)
        put("updatedAtMs", session.updatedAtMs)
        put("context", serializeContext(session.context))
        val msgArr = JSONArray()
        session.messages.forEach { msgArr.put(serializeMessage(it)) }
        put("messages", msgArr)
    }

    private fun parseSession(obj: JSONObject): SavedAssistantSession? {
        val id = obj.optString("id", "").trim()
        if (id.isBlank()) return null
        val msgArr = obj.optJSONArray("messages") ?: JSONArray()
        val messages = buildList {
            for (i in 0 until msgArr.length()) {
                val m = msgArr.optJSONObject(i) ?: continue
                parseMessage(m)?.let { add(it) }
            }
        }
        if (messages.isEmpty()) return null
        val title = obj.optString("title", "").ifBlank {
            messages.firstOrNull { it.isUser }?.text?.take(64) ?: "Estudo bíblico"
        }
        val updatedAtMs = obj.optLong("updatedAtMs", messages.last().timestampMs)
        val ctx = obj.optJSONObject("context")?.let(::parseContext) ?: AssistantConversationContext()
        return SavedAssistantSession(
            id = id,
            title = title,
            updatedAtMs = updatedAtMs,
            messages = messages,
            context = ctx
        )
    }

    private fun serializeMessage(msg: AssistantMessage): JSONObject = JSONObject().apply {
        put("id", msg.id)
        put("isUser", msg.isUser)
        put("text", msg.text)
        put("timestampMs", msg.timestampMs)
        msg.answer?.let { put("answer", serializeAnswer(it)) }
    }

    private fun parseMessage(obj: JSONObject): AssistantMessage? {
        val id = obj.optLong("id", 0L)
        if (id <= 0L) return null
        return AssistantMessage(
            id = id,
            isUser = obj.optBoolean("isUser", false),
            text = obj.optString("text", ""),
            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
            answer = obj.optJSONObject("answer")?.let(::parseAnswer)
        )
    }

    private fun serializeContext(ctx: AssistantConversationContext): JSONObject = JSONObject().apply {
        put("activeRefs", JSONArray().apply {
            ctx.activeRefs.forEach { ref ->
                put(JSONObject().apply {
                    put("bookId", ref.bookId)
                    put("chapter", ref.chapter)
                    ref.startVerse?.let { put("startVerse", it) }
                    ref.endVerse?.let { put("endVerse", it) }
                    put("label", ref.label)
                })
            }
        })
        put("activeStrongCodes", JSONArray(ctx.activeStrongCodes))
        put("activeTopicKeywords", JSONArray(ctx.activeTopicKeywords))
        put("activeTitleHint", ctx.activeTitleHint)
        put("lastIntent", ctx.lastIntent.name)
        put("activePersonId", ctx.activePersonId)
        put("activePersonName", ctx.activePersonName)
        put("lastPersonAspect", ctx.lastPersonAspect)
        put("studyMode", ctx.studyMode.name)
        put("isDeepAnalysis", ctx.isDeepAnalysis)
    }

    private fun parseContext(obj: JSONObject): AssistantConversationContext {
        val refsArr = obj.optJSONArray("activeRefs") ?: JSONArray()
        val refs = buildList {
            for (i in 0 until refsArr.length()) {
                val r = refsArr.optJSONObject(i) ?: continue
                add(
                    AssistantActiveRef(
                        bookId = r.optInt("bookId", 0),
                        chapter = r.optInt("chapter", 0),
                        startVerse = if (r.has("startVerse") && !r.isNull("startVerse")) r.optInt("startVerse") else null,
                        endVerse = if (r.has("endVerse") && !r.isNull("endVerse")) r.optInt("endVerse") else null,
                        label = r.optString("label", "")
                    )
                )
            }
        }
        return AssistantConversationContext(
            activeRefs = refs,
            activeStrongCodes = readStringList(obj.optJSONArray("activeStrongCodes")),
            activeTopicKeywords = readStringList(obj.optJSONArray("activeTopicKeywords")),
            activeTitleHint = obj.optString("activeTitleHint", ""),
            lastIntent = runCatching {
                AssistantFollowUpIntent.valueOf(obj.optString("lastIntent", "NONE"))
            }.getOrDefault(AssistantFollowUpIntent.NONE),
            activePersonId = obj.optString("activePersonId", ""),
            activePersonName = obj.optString("activePersonName", ""),
            lastPersonAspect = obj.optString("lastPersonAspect", ""),
            studyMode = runCatching {
                AssistantStudyMode.valueOf(obj.optString("studyMode", "BALANCED"))
            }.getOrDefault(AssistantStudyMode.BALANCED),
            isDeepAnalysis = obj.optBoolean("isDeepAnalysis", false)
        )
    }

    private fun serializeAnswer(a: AssistantAnswerPayload): JSONObject = JSONObject().apply {
        put("summary", a.summary)
        put("sourceBadges", JSONArray(a.sourceBadges))
        put("verses", serializeVerseHits(a.verses))
        put("expandedChapterVerses", serializeVerseHits(a.expandedChapterVerses))
        put("chapterExpandLabel", a.chapterExpandLabel)
        put("comparisonReferenceLabel", a.comparisonReferenceLabel)
        put("comparisonBookId", a.comparisonBookId)
        put("comparisonChapter", a.comparisonChapter)
        put("comparisonVerse", a.comparisonVerse)
        put("translationComparisons", JSONArray().apply {
            a.translationComparisons.forEach { tc ->
                put(JSONObject().apply {
                    put("translationId", tc.translationId)
                    put("shortName", tc.shortName)
                    put("fullName", tc.fullName)
                    put("text", tc.text)
                    put("isOriginal", tc.isOriginal)
                    put("diffTokens", JSONArray().apply {
                        tc.diffTokens.forEach { dt ->
                            put(JSONObject().apply {
                                put("t", dt.text)
                                put("d", dt.isDifferent)
                            })
                        }
                    })
                })
            }
        })
        put("personalNotes", JSONArray().apply {
            a.personalNotes.forEach { n ->
                put(JSONObject().apply {
                    put("bookId", n.bookId)
                    put("chapter", n.chapter)
                    put("verse", n.verse)
                    put("referenceLabel", n.referenceLabel)
                    put("title", n.title)
                    put("excerpt", n.excerpt)
                    put("tags", n.tags)
                    put("highlightThemeLabel", n.highlightThemeLabel)
                    put("highlightThemeId", n.highlightThemeId)
                    put("isHighlightOnly", n.isHighlightOnly)
                })
            }
        })
        put("strongEntries", JSONArray().apply {
            a.strongEntries.forEach { s ->
                put(JSONObject().apply {
                    put("code", s.code)
                    put("lemma", s.lemma)
                    put("transliteration", s.transliteration)
                    put("language", s.language)
                    put("shortDef", s.shortDef)
                    put("usageHint", s.usageHint)
                })
            }
        })
        put("dictionaryEntries", JSONArray().apply {
            a.dictionaryEntries.forEach { d ->
                put(JSONObject().apply {
                    put("termPt", d.termPt)
                    put("category", d.category)
                    put("originalTerms", d.originalTerms)
                    put("strongCodes", JSONArray(d.strongCodes))
                    put("summary", d.summary)
                    put("biblicalTheology", d.biblicalTheology)
                })
            }
        })
        put("commentaries", JSONArray().apply {
            a.commentaries.forEach { c ->
                put(JSONObject().apply {
                    put("source", c.source)
                    put("referenceLabel", c.referenceLabel)
                    put("title", c.title)
                    put("excerpt", c.excerpt)
                    put("bookId", c.bookId)
                    put("chapter", c.chapter)
                    put("verse", c.verse)
                    put("traditionLabel", c.traditionLabel)
                })
            }
        })
        put("bookPanoramas", JSONArray().apply {
            a.bookPanoramas.forEach { p ->
                put(JSONObject().apply {
                    put("bookId", p.bookId)
                    put("bookName", p.bookName)
                    put("divisionLabel", p.divisionLabel)
                    put("author", p.author)
                    put("dateRange", p.dateRange)
                    put("audienceAndContext", p.audienceAndContext)
                    put("centralTheme", p.centralTheme)
                    put("keyWordOriginal", p.keyWordOriginal)
                })
            }
        })
        put("harmonyEvents", JSONArray().apply {
            a.harmonyEvents.forEach { h ->
                put(JSONObject().apply {
                    put("periodLabel", h.periodLabel)
                    put("title", h.title)
                    put("summaryPt", h.summaryPt)
                    put("parallelLabels", JSONArray(h.parallelLabels))
                    put("bookId", h.bookId)
                    put("chapter", h.chapter)
                    put("verseStart", h.verseStart)
                })
            }
        })
        put("citations", JSONArray().apply {
            a.citations.forEach { c ->
                put(JSONObject().apply {
                    put("category", c.category)
                    put("targetReferenceLabel", c.targetReferenceLabel)
                    put("targetText", c.targetText)
                    put("note", c.note)
                    put("bookId", c.bookId)
                    put("chapter", c.chapter)
                    put("verse", c.verse)
                })
            }
        })
        put("crossReferences", serializeVerseHits(a.crossReferences))
        put("devotionals", JSONArray().apply {
            a.devotionals.forEach { dev ->
                put(JSONObject().apply {
                    put("dateLabelPt", dev.dateLabelPt)
                    put("periodLabelPt", dev.periodLabelPt)
                    put("titlePt", dev.titlePt)
                    put("scriptureRefPt", dev.scriptureRefPt)
                    put("excerpt", dev.excerpt)
                    put("bookId", dev.bookId)
                    put("chapter", dev.chapter)
                    put("verseStart", dev.verseStart)
                })
            }
        })
        put("followUpSuggestions", JSONArray(a.followUpSuggestions))
        put("updatedContext", serializeContext(a.updatedContext))
        put("studyMode", a.studyMode.name)
        put("isDeepAnalysis", a.isDeepAnalysis)
    }

    private fun parseAnswer(obj: JSONObject): AssistantAnswerPayload {
        val comparisonsArr = obj.optJSONArray("translationComparisons") ?: JSONArray()
        val comparisons = buildList {
            for (i in 0 until comparisonsArr.length()) {
                val c = comparisonsArr.optJSONObject(i) ?: continue
                val tokensArr = c.optJSONArray("diffTokens") ?: JSONArray()
                val diffTokens = buildList {
                    for (j in 0 until tokensArr.length()) {
                        val t = tokensArr.optJSONObject(j) ?: continue
                        add(LexicalDiffEngine.DiffToken(t.optString("t", ""), t.optBoolean("d", false)))
                    }
                }
                add(
                    AssistantTranslationComparison(
                        translationId = c.optString("translationId", ""),
                        shortName = c.optString("shortName", ""),
                        fullName = c.optString("fullName", ""),
                        text = c.optString("text", ""),
                        isOriginal = c.optBoolean("isOriginal", false),
                        diffTokens = diffTokens
                    )
                )
            }
        }

        val notesArr = obj.optJSONArray("personalNotes") ?: JSONArray()
        val notes = buildList {
            for (i in 0 until notesArr.length()) {
                val n = notesArr.optJSONObject(i) ?: continue
                add(
                    AssistantPersonalNoteHit(
                        bookId = n.optInt("bookId", 0),
                        chapter = n.optInt("chapter", 0),
                        verse = n.optInt("verse", 0),
                        referenceLabel = n.optString("referenceLabel", ""),
                        title = n.optString("title", ""),
                        excerpt = n.optString("excerpt", ""),
                        tags = n.optString("tags", ""),
                        highlightThemeLabel = n.optString("highlightThemeLabel", ""),
                        highlightThemeId = n.optString("highlightThemeId", ""),
                        isHighlightOnly = n.optBoolean("isHighlightOnly", false)
                    )
                )
            }
        }

        val strongArr = obj.optJSONArray("strongEntries") ?: JSONArray()
        val strongs = buildList {
            for (i in 0 until strongArr.length()) {
                val s = strongArr.optJSONObject(i) ?: continue
                add(
                    AssistantStrongHit(
                        code = s.optString("code", ""),
                        lemma = s.optString("lemma", ""),
                        transliteration = s.optString("transliteration", ""),
                        language = s.optString("language", ""),
                        shortDef = s.optString("shortDef", ""),
                        usageHint = s.optString("usageHint", "")
                    )
                )
            }
        }

        val dictArr = obj.optJSONArray("dictionaryEntries") ?: JSONArray()
        val dicts = buildList {
            for (i in 0 until dictArr.length()) {
                val d = dictArr.optJSONObject(i) ?: continue
                add(
                    AssistantDictHit(
                        termPt = d.optString("termPt", ""),
                        category = d.optString("category", ""),
                        originalTerms = d.optString("originalTerms", ""),
                        strongCodes = readStringList(d.optJSONArray("strongCodes")),
                        summary = d.optString("summary", ""),
                        biblicalTheology = d.optString("biblicalTheology", "")
                    )
                )
            }
        }

        val commArr = obj.optJSONArray("commentaries") ?: JSONArray()
        val comms = buildList {
            for (i in 0 until commArr.length()) {
                val c = commArr.optJSONObject(i) ?: continue
                add(
                    AssistantCommentaryHit(
                        source = c.optString("source", ""),
                        referenceLabel = c.optString("referenceLabel", ""),
                        title = c.optString("title", ""),
                        excerpt = c.optString("excerpt", ""),
                        bookId = c.optInt("bookId", 0),
                        chapter = c.optInt("chapter", 0),
                        verse = c.optInt("verse", 0),
                        traditionLabel = c.optString("traditionLabel", "")
                    )
                )
            }
        }

        val panoArr = obj.optJSONArray("bookPanoramas") ?: JSONArray()
        val panos = buildList {
            for (i in 0 until panoArr.length()) {
                val p = panoArr.optJSONObject(i) ?: continue
                add(
                    AssistantPanoramaHit(
                        bookId = p.optInt("bookId", 0),
                        bookName = p.optString("bookName", ""),
                        divisionLabel = p.optString("divisionLabel", ""),
                        author = p.optString("author", ""),
                        dateRange = p.optString("dateRange", ""),
                        audienceAndContext = p.optString("audienceAndContext", ""),
                        centralTheme = p.optString("centralTheme", ""),
                        keyWordOriginal = p.optString("keyWordOriginal", "")
                    )
                )
            }
        }

        val harmArr = obj.optJSONArray("harmonyEvents") ?: JSONArray()
        val harmonies = buildList {
            for (i in 0 until harmArr.length()) {
                val h = harmArr.optJSONObject(i) ?: continue
                add(
                    AssistantHarmonyHit(
                        periodLabel = h.optString("periodLabel", ""),
                        title = h.optString("title", ""),
                        summaryPt = h.optString("summaryPt", ""),
                        parallelLabels = readStringList(h.optJSONArray("parallelLabels")),
                        bookId = h.optInt("bookId", 0),
                        chapter = h.optInt("chapter", 0),
                        verseStart = h.optInt("verseStart", 0)
                    )
                )
            }
        }

        val citArr = obj.optJSONArray("citations") ?: JSONArray()
        val citations = buildList {
            for (i in 0 until citArr.length()) {
                val c = citArr.optJSONObject(i) ?: continue
                add(
                    AssistantCitationHit(
                        category = c.optString("category", ""),
                        targetReferenceLabel = c.optString("targetReferenceLabel", ""),
                        targetText = c.optString("targetText", ""),
                        note = c.optString("note", ""),
                        bookId = c.optInt("bookId", 0),
                        chapter = c.optInt("chapter", 0),
                        verse = c.optInt("verse", 0)
                    )
                )
            }
        }

        val devArr = obj.optJSONArray("devotionals") ?: JSONArray()
        val devotionals = buildList {
            for (i in 0 until devArr.length()) {
                val dev = devArr.optJSONObject(i) ?: continue
                add(
                    AssistantDevotionalHit(
                        dateLabelPt = dev.optString("dateLabelPt", ""),
                        periodLabelPt = dev.optString("periodLabelPt", ""),
                        titlePt = dev.optString("titlePt", ""),
                        scriptureRefPt = dev.optString("scriptureRefPt", ""),
                        excerpt = dev.optString("excerpt", ""),
                        bookId = dev.optInt("bookId", 0),
                        chapter = dev.optInt("chapter", 0),
                        verseStart = dev.optInt("verseStart", 0)
                    )
                )
            }
        }

        return AssistantAnswerPayload(
            summary = obj.optString("summary", ""),
            sourceBadges = readStringList(obj.optJSONArray("sourceBadges")),
            verses = parseVerseHits(obj.optJSONArray("verses")),
            expandedChapterVerses = parseVerseHits(obj.optJSONArray("expandedChapterVerses")),
            chapterExpandLabel = obj.optString("chapterExpandLabel", ""),
            comparisonReferenceLabel = obj.optString("comparisonReferenceLabel", ""),
            comparisonBookId = obj.optInt("comparisonBookId", 0),
            comparisonChapter = obj.optInt("comparisonChapter", 0),
            comparisonVerse = obj.optInt("comparisonVerse", 0),
            translationComparisons = comparisons,
            personalNotes = notes,
            strongEntries = strongs,
            dictionaryEntries = dicts,
            commentaries = comms,
            bookPanoramas = panos,
            harmonyEvents = harmonies,
            citations = citations,
            crossReferences = parseVerseHits(obj.optJSONArray("crossReferences")),
            devotionals = devotionals,
            followUpSuggestions = readStringList(obj.optJSONArray("followUpSuggestions")),
            updatedContext = obj.optJSONObject("updatedContext")?.let(::parseContext)
                ?: AssistantConversationContext(),
            studyMode = runCatching {
                AssistantStudyMode.valueOf(obj.optString("studyMode", "BALANCED"))
            }.getOrDefault(AssistantStudyMode.BALANCED),
            isDeepAnalysis = obj.optBoolean("isDeepAnalysis", false)
        )
    }

    private fun serializeVerseHits(hits: List<AssistantVerseHit>): JSONArray = JSONArray().apply {
        hits.forEach { v ->
            put(JSONObject().apply {
                put("bookId", v.bookId)
                put("chapter", v.chapter)
                put("verse", v.verse)
                put("referenceLabel", v.referenceLabel)
                put("text", v.text)
                put("translationShortName", v.translationShortName)
                put("badge", v.badge)
            })
        }
    }

    private fun parseVerseHits(arr: JSONArray?): List<AssistantVerseHit> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optJSONObject(i) ?: continue
                add(
                    AssistantVerseHit(
                        bookId = v.optInt("bookId", 0),
                        chapter = v.optInt("chapter", 0),
                        verse = v.optInt("verse", 0),
                        referenceLabel = v.optString("referenceLabel", ""),
                        text = v.optString("text", ""),
                        translationShortName = v.optString("translationShortName", ""),
                        badge = v.optString("badge", "")
                    )
                )
            }
        }
    }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    companion object {
        private const val FILE_NAME = "emet_assistant_history_v1.json"
        private const val MAX_SESSIONS = 20
        private const val MAX_MESSAGES_PER_SESSION = 40
    }
}
