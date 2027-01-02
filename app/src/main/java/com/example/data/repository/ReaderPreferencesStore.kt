package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.EmetAppTheme
import com.example.data.model.ReaderFontStyle
import com.example.data.model.ReaderHorizontalMargin
import com.example.data.model.ReaderLayoutStyle
import com.example.data.model.ReaderLineSpacing
import com.example.data.model.ReaderTextAlignment
import com.example.data.model.ReadingMode
import com.example.domain.DevotionalPeriod
import com.example.domain.LuminaTokenCipher
import com.example.domain.OwnVoiceCatalog
import com.example.domain.ReadingPlanCatalog
import com.example.domain.ReadingPlanScheduleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

internal val Context.emetDataStore by preferencesDataStore(name = "emet_study_prefs")

internal class ReaderPreferencesStore(private val context: Context) {

    private object PrefKeys {
        val PRIMARY_TRANSLATION = stringPreferencesKey("primary_translation")
        val SECONDARY_TRANSLATION = stringPreferencesKey("secondary_translation")
        val USER_SELECTED_PRIMARY = booleanPreferencesKey("user_selected_primary_translation")
        val BOOK_ID = intPreferencesKey("book_id")
        val CHAPTER = intPreferencesKey("chapter")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val APP_THEME = stringPreferencesKey("app_theme")
        val FIRST_LAUNCH_PROMPT_SEEN = booleanPreferencesKey("first_launch_prompt_seen")
        val INITIAL_SETUP_COMPLETED = booleanPreferencesKey("initial_setup_completed")
        val COLLABORATOR_NAME = stringPreferencesKey("collaborator_name")
        val ACTIVE_READING_PLAN_ID = stringPreferencesKey("active_reading_plan_id")
        val INTERLINEAR_COMPACT_MODE = booleanPreferencesKey("interlinear_compact_mode")
        val INTERLINEAR_GRAMMAR_COLORS = booleanPreferencesKey("interlinear_grammar_colors")
        val INTERLINEAR_SHOW_TRANSLIT = booleanPreferencesKey("interlinear_show_translit_v2")
        val INTERLINEAR_SHOW_MORPH_TAGS = booleanPreferencesKey("interlinear_show_morph_tags")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val VERSE_OF_DAY_NOTIF_ENABLED = booleanPreferencesKey("verse_of_day_notif_enabled")
        val VERSE_OF_DAY_NOTIF_HOUR = intPreferencesKey("verse_of_day_notif_hour")
        val VERSE_OF_DAY_NOTIF_MINUTE = intPreferencesKey("verse_of_day_notif_minute")
        val VERSE_OF_DAY_PROMPT_SEEN = booleanPreferencesKey("verse_of_day_prompt_seen")
        val TTS_OWN_VOICE_ID = stringPreferencesKey("tts_own_voice_id")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_ANNOUNCE_VERSE_NUMBERS = booleanPreferencesKey("tts_announce_verse_numbers")
        val TTS_VERSE_PAUSE_MS = longPreferencesKey("tts_verse_pause_ms")
        val TTS_AUTO_ADVANCE_CHAPTER = booleanPreferencesKey("tts_auto_advance_chapter")
        val READER_FONT_STYLE = stringPreferencesKey("reader_font_style")
        val READER_LINE_SPACING = stringPreferencesKey("reader_line_spacing")
        val READER_TEXT_ALIGNMENT = stringPreferencesKey("reader_text_alignment")
        val READER_HORIZONTAL_MARGIN = stringPreferencesKey("reader_horizontal_margin")
        val READER_LAYOUT_STYLE = stringPreferencesKey("reader_layout_style")
        val SHOW_VERSE_STUDY_CHIPS = booleanPreferencesKey("show_verse_study_chips")
        val KEEP_READER_SCREEN_ON = booleanPreferencesKey("keep_reader_screen_on")
        val FAVORITE_STRONG_CODES = stringPreferencesKey("favorite_strong_codes")
        val RECENT_STRONG_CODES = stringPreferencesKey("recent_strong_codes")
        val DEVOTIONAL_READ_KEYS = stringPreferencesKey("devotional_read_date_keys")
        val DEVOTIONAL_EVENING_READ_KEYS = stringPreferencesKey("devotional_evening_read_date_keys")
        val DEVOTIONAL_NIGHT_VIGIL_ENABLED = booleanPreferencesKey("devotional_night_vigil_enabled")
        val DEVOTIONAL_NIGHT_VIGIL_PROMPT_DISMISSED = booleanPreferencesKey("devotional_night_vigil_prompt_dismissed")
        val DEVOTIONAL_FONT_SIZE_SP = floatPreferencesKey("devotional_font_size_sp")
        val IMG_ASPECT_RATIO = stringPreferencesKey("img_studio_aspect_ratio")
        val IMG_THEME = stringPreferencesKey("img_studio_theme")
        val IMG_FONT_STYLE = stringPreferencesKey("img_studio_font_style")
        val IMG_LINE_SPACING = stringPreferencesKey("img_studio_line_spacing")
        val IMG_TEXTURE_STYLE = stringPreferencesKey("img_studio_texture_style")
        val IMG_TEXT_ALIGNMENT = stringPreferencesKey("img_studio_text_alignment")
        val IMG_FRAME_STYLE = stringPreferencesKey("img_studio_frame_style")
        val IMG_QUOTE_STYLE = stringPreferencesKey("img_studio_quote_style")
        val IMG_VERTICAL_POS = stringPreferencesKey("img_studio_vertical_pos")
        val IMG_REFERENCE_STYLE = stringPreferencesKey("img_studio_reference_style")
        val IMG_SHOW_TRANSLATION_CODE = booleanPreferencesKey("img_studio_show_translation_code")
        val IMG_ORNAMENT_STYLE = stringPreferencesKey("img_studio_ornament_style")
        val IMG_TEXT_SCALE = floatPreferencesKey("img_studio_text_scale")
        val IMG_SHOW_WATERMARK = booleanPreferencesKey("img_studio_show_watermark")
        val IMG_DEFAULT_FOOTER = stringPreferencesKey("img_studio_default_footer")
        val IMG_VIDEO_PACE = stringPreferencesKey("img_studio_video_pace")
        val IMG_VIDEO_TRANSITION = stringPreferencesKey("img_studio_video_transition")
        val IMG_VIDEO_QUALITY = stringPreferencesKey("img_studio_video_quality")
        val IMG_VIDEO_KEN_BURNS = booleanPreferencesKey("img_studio_video_ken_burns")
        val IMG_VIDEO_WORD_SPOTLIGHT = booleanPreferencesKey("img_studio_video_word_spotlight")
        val IMG_TEXT_SHADOW = stringPreferencesKey("img_studio_text_shadow")
        val IMG_SAVED_STYLES_JSON = stringPreferencesKey("img_studio_saved_styles_json")
        val IMG_VIDEO_WORD_ANIMATION = stringPreferencesKey("img_studio_video_word_animation")
        val LUMINA_SERVER_URL = stringPreferencesKey("lumina_server_url")
        val LUMINA_AUTO_CONNECT = booleanPreferencesKey("lumina_auto_connect")
        val LUMINA_CLIENT_ID = stringPreferencesKey("lumina_client_id")
        val LUMINA_AUTH_TOKEN = stringPreferencesKey("lumina_auth_token")
        val LUMINA_DEVICE_NAME = stringPreferencesKey("lumina_device_name")
        val LAST_PDF_STYLE = stringPreferencesKey("last_pdf_style")
        val LAST_REFERENCE_TAB = stringPreferencesKey("last_reference_tab")
        val LAST_OUTLINES_HUB_TAB = stringPreferencesKey("last_outlines_hub_tab")
        val RECENT_SEARCH_QUERIES = stringPreferencesKey("recent_search_queries")
        val PINNED_OUTLINE_IDS = stringPreferencesKey("pinned_outline_ids")
        val LAST_FULL_BACKUP_EPOCH_MS = longPreferencesKey("last_full_backup_epoch_ms")
        val LAST_FULL_BACKUP_ITEM_COUNT = intPreferencesKey("last_full_backup_item_count")
        val BACKUP_REMINDER_DISMISSED_AT_MS = longPreferencesKey("backup_reminder_dismissed_at_ms")
        val READING_PLAN_START_DATES = stringPreferencesKey("reading_plan_start_dates")
    }

    val readerPreferences: Flow<ReaderPreferences> = context.emetDataStore.data.map { prefs ->
        val rawPrimary = prefs[PrefKeys.PRIMARY_TRANSLATION]
        val rawSecondary = prefs[PrefKeys.SECONDARY_TRANSLATION]
        val userSelectedPrimary = prefs[PrefKeys.USER_SELECTED_PRIMARY] ?: false
        val currentBookId = prefs[PrefKeys.BOOK_ID] ?: 43
        val defaultSecondaryForBook = if (currentBookId <= 39) EmetSeedCatalog.WLC_ID else EmetSeedCatalog.SBLGNT_ID

        val primary = when {
            !userSelectedPrimary -> EmetSeedCatalog.DEFAULT_TRANSLATION_ID
            rawPrimary == null || rawPrimary == "PT_ALM" || rawPrimary == "BLIVRE" -> EmetSeedCatalog.DEFAULT_TRANSLATION_ID
            else -> rawPrimary
        }
        val secondary = when (rawSecondary) {
            null, "ORIG_HEB_GRK", "BLIVRE" -> defaultSecondaryForBook
            EmetSeedCatalog.SBLGNT_ID, EmetSeedCatalog.WLC_ID -> defaultSecondaryForBook
            else -> rawSecondary
        }
        ReaderPreferences(
            primaryTranslationId = primary,
            secondaryTranslationId = secondary,
            bookId = currentBookId,
            chapter = prefs[PrefKeys.CHAPTER] ?: 1,
            readingMode = prefs[PrefKeys.READING_MODE]?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() }
                ?: ReadingMode.INTERLINEAR,
            fontSizeSp = prefs[PrefKeys.FONT_SIZE] ?: 18f,
            appTheme = EmetAppTheme.fromId(prefs[PrefKeys.APP_THEME]),
            hasSeenFirstLaunchPrompt = prefs[PrefKeys.FIRST_LAUNCH_PROMPT_SEEN] ?: false,
            initialSetupCompleted = prefs[PrefKeys.INITIAL_SETUP_COMPLETED] ?: false,
            hasUserSelectedPrimary = userSelectedPrimary,
            collaboratorName = prefs[PrefKeys.COLLABORATOR_NAME].orEmpty(),
            activeReadingPlanId = prefs[PrefKeys.ACTIVE_READING_PLAN_ID] ?: ReadingPlanCatalog.PLAN_BIBLE_365,
            interlinearCompactMode = prefs[PrefKeys.INTERLINEAR_COMPACT_MODE] ?: false,
            interlinearGrammarColors = prefs[PrefKeys.INTERLINEAR_GRAMMAR_COLORS] ?: true,
            interlinearShowTranslit = prefs[PrefKeys.INTERLINEAR_SHOW_TRANSLIT] ?: true,
            interlinearShowMorphTags = prefs[PrefKeys.INTERLINEAR_SHOW_MORPH_TAGS] ?: true,
            dailyReminderEnabled = prefs[PrefKeys.DAILY_REMINDER_ENABLED] ?: false,
            dailyReminderHour = (prefs[PrefKeys.DAILY_REMINDER_HOUR] ?: 7).coerceIn(0, 23),
            dailyReminderMinute = (prefs[PrefKeys.DAILY_REMINDER_MINUTE] ?: 30).coerceIn(0, 59),
            verseOfDayNotificationEnabled = prefs[PrefKeys.VERSE_OF_DAY_NOTIF_ENABLED] ?: false,
            verseOfDayNotificationHour = (prefs[PrefKeys.VERSE_OF_DAY_NOTIF_HOUR] ?: 8).coerceIn(0, 23),
            verseOfDayNotificationMinute = (prefs[PrefKeys.VERSE_OF_DAY_NOTIF_MINUTE] ?: 0).coerceIn(0, 59),
            hasSeenVerseOfDayNotificationPrompt = prefs[PrefKeys.VERSE_OF_DAY_PROMPT_SEEN] ?: false,
            ttsOwnVoiceId = prefs[PrefKeys.TTS_OWN_VOICE_ID] ?: OwnVoiceCatalog.DEFAULT_PROFILE_ID,
            ttsPitch = (prefs[PrefKeys.TTS_PITCH] ?: 1.0f).coerceIn(0.75f, 1.35f),
            ttsSpeechRate = (prefs[PrefKeys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            ttsAnnounceVerseNumbers = prefs[PrefKeys.TTS_ANNOUNCE_VERSE_NUMBERS] ?: false,
            ttsVersePauseMs = (prefs[PrefKeys.TTS_VERSE_PAUSE_MS] ?: 450L).coerceIn(0L, 1200L),
            ttsAutoAdvanceChapter = prefs[PrefKeys.TTS_AUTO_ADVANCE_CHAPTER] ?: true,
            readerFontStyle = ReaderFontStyle.fromId(prefs[PrefKeys.READER_FONT_STYLE]),
            readerLineSpacing = ReaderLineSpacing.fromId(prefs[PrefKeys.READER_LINE_SPACING]),
            readerTextAlignment = ReaderTextAlignment.fromId(prefs[PrefKeys.READER_TEXT_ALIGNMENT]),
            readerHorizontalMargin = ReaderHorizontalMargin.fromId(prefs[PrefKeys.READER_HORIZONTAL_MARGIN]),
            readerLayoutStyle = ReaderLayoutStyle.fromId(prefs[PrefKeys.READER_LAYOUT_STYLE]),
            showVerseStudyChips = prefs[PrefKeys.SHOW_VERSE_STUDY_CHIPS] ?: false,
            keepReaderScreenOn = prefs[PrefKeys.KEEP_READER_SCREEN_ON] ?: false,
            favoriteStrongCodes = prefs[PrefKeys.FAVORITE_STRONG_CODES]
                ?.split(",")
                ?.map { BibleSearchNormalizer.canonicalStrongCode(it) }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            recentStrongCodes = prefs[PrefKeys.RECENT_STRONG_CODES]
                ?.split(",")
                ?.map { BibleSearchNormalizer.canonicalStrongCode(it) }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.take(12)
                ?: emptyList(),
            readDevotionalKeys = prefs[PrefKeys.DEVOTIONAL_READ_KEYS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.length == 5 && it[2] == '-' }
                ?.toSet()
                ?: emptySet(),
            readEveningDevotionalKeys = prefs[PrefKeys.DEVOTIONAL_EVENING_READ_KEYS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.length == 5 && it[2] == '-' }
                ?.toSet()
                ?: emptySet(),
            nightVigilEnabled = prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_ENABLED] ?: false,
            nightVigilPromptDismissed = prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_PROMPT_DISMISSED] ?: false,
            devotionalFontSizeSp = (prefs[PrefKeys.DEVOTIONAL_FONT_SIZE_SP] ?: 18f).coerceIn(15f, 24f),
            imageStudio = ImageStudioPreferences(
                aspectRatioName = prefs[PrefKeys.IMG_ASPECT_RATIO] ?: "STORY_9_16",
                themeName = prefs[PrefKeys.IMG_THEME] ?: "DARK_SCHOLAR",
                fontStyleName = prefs[PrefKeys.IMG_FONT_STYLE] ?: "EDITORIAL_SERIF",
                lineSpacingName = prefs[PrefKeys.IMG_LINE_SPACING] ?: "COMFORTABLE",
                textureStyleName = prefs[PrefKeys.IMG_TEXTURE_STYLE] ?: "VIGNETTE",
                textAlignmentName = prefs[PrefKeys.IMG_TEXT_ALIGNMENT] ?: "CENTER",
                frameStyleName = prefs[PrefKeys.IMG_FRAME_STYLE] ?: "THIN",
                quoteStyleName = prefs[PrefKeys.IMG_QUOTE_STYLE] ?: "CLASSIC",
                verticalPositionName = prefs[PrefKeys.IMG_VERTICAL_POS] ?: "CENTER",
                referenceStyleName = prefs[PrefKeys.IMG_REFERENCE_STYLE] ?: "CLASSIC_RULE",
                showTranslationCode = prefs[PrefKeys.IMG_SHOW_TRANSLATION_CODE] ?: true,
                ornamentStyleName = prefs[PrefKeys.IMG_ORNAMENT_STYLE] ?: "NONE",
                textScale = (prefs[PrefKeys.IMG_TEXT_SCALE] ?: 1.0f).coerceIn(0.80f, 1.25f),
                textShadowStyleName = prefs[PrefKeys.IMG_TEXT_SHADOW] ?: "NONE",
                showWatermark = true,
                defaultFooter = prefs[PrefKeys.IMG_DEFAULT_FOOTER].orEmpty(),
                videoPaceName = prefs[PrefKeys.IMG_VIDEO_PACE] ?: "BALANCED",
                videoTransitionName = prefs[PrefKeys.IMG_VIDEO_TRANSITION] ?: "EDITORIAL_SLIDE",
                videoQualityName = prefs[PrefKeys.IMG_VIDEO_QUALITY] ?: "HD_720",
                videoKenBurnsEnabled = prefs[PrefKeys.IMG_VIDEO_KEN_BURNS] ?: true,
                videoWordSpotlightEnabled = prefs[PrefKeys.IMG_VIDEO_WORD_SPOTLIGHT] ?: true,
                videoWordAnimationName = prefs[PrefKeys.IMG_VIDEO_WORD_ANIMATION]
                    ?: if (prefs[PrefKeys.IMG_VIDEO_WORD_SPOTLIGHT] != false) "SPOTLIGHT" else "NONE",
                savedStylesJson = prefs[PrefKeys.IMG_SAVED_STYLES_JSON] ?: "[]"
            ),
            luminaServerUrl = prefs[PrefKeys.LUMINA_SERVER_URL].orEmpty(),
            luminaAutoConnect = prefs[PrefKeys.LUMINA_AUTO_CONNECT] ?: true,
            luminaClientId = prefs[PrefKeys.LUMINA_CLIENT_ID].orEmpty(),
            luminaAuthToken = LuminaTokenCipher.decrypt(prefs[PrefKeys.LUMINA_AUTH_TOKEN].orEmpty()),
            luminaDeviceName = prefs[PrefKeys.LUMINA_DEVICE_NAME].orEmpty(),
            lastPdfStyle = prefs[PrefKeys.LAST_PDF_STYLE] ?: "DAILY_MESSAGE",
            lastReferenceTab = prefs[PrefKeys.LAST_REFERENCE_TAB] ?: "VERSES",
            lastOutlinesHubTab = prefs[PrefKeys.LAST_OUTLINES_HUB_TAB] ?: "OUTLINES",
            recentSearchQueries = prefs[PrefKeys.RECENT_SEARCH_QUERIES]
                ?.split("\u001F")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.take(10)
                ?: emptyList(),
            pinnedOutlineIds = prefs[PrefKeys.PINNED_OUTLINE_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.toSet()
                ?: emptySet(),
            lastFullBackupEpochMs = prefs[PrefKeys.LAST_FULL_BACKUP_EPOCH_MS] ?: 0L,
            lastFullBackupItemCount = prefs[PrefKeys.LAST_FULL_BACKUP_ITEM_COUNT] ?: 0,
            backupReminderDismissedAtMs = prefs[PrefKeys.BACKUP_REMINDER_DISMISSED_AT_MS] ?: 0L,
            readingPlanStartEpochDays = ReadingPlanScheduleHelper.parseStartDates(prefs[PrefKeys.READING_PLAN_START_DATES])
        )
    }

    suspend fun markFirstLaunchPromptSeen(seen: Boolean = true) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.FIRST_LAUNCH_PROMPT_SEEN] = seen }
    }

    suspend fun markInitialSetupCompleted(completed: Boolean = true) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.INITIAL_SETUP_COMPLETED] = completed }
    }

    suspend fun updateReaderLocation(bookId: Int, chapter: Int) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.BOOK_ID] = bookId
            prefs[PrefKeys.CHAPTER] = chapter
        }
    }

    suspend fun updateReadingMode(mode: ReadingMode) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.READING_MODE] = mode.name }
    }

    suspend fun updateTranslations(primaryId: String, secondaryId: String, userInitiated: Boolean = false) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.PRIMARY_TRANSLATION] = primaryId
            prefs[PrefKeys.SECONDARY_TRANSLATION] = secondaryId
            if (userInitiated) {
                prefs[PrefKeys.USER_SELECTED_PRIMARY] = true
            }
        }
    }

    suspend fun updateFontSize(sizeSp: Float) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.FONT_SIZE] = sizeSp.coerceIn(14f, 30f) }
    }

    suspend fun updateReaderFontStyle(style: ReaderFontStyle) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.READER_FONT_STYLE] = style.id }
    }

    suspend fun updateReaderLineSpacing(spacing: ReaderLineSpacing) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.READER_LINE_SPACING] = spacing.id }
    }

    suspend fun updateReaderTextAlignment(alignment: ReaderTextAlignment) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.READER_TEXT_ALIGNMENT] = alignment.id }
    }

    suspend fun updateReaderHorizontalMargin(margin: ReaderHorizontalMargin) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.READER_HORIZONTAL_MARGIN] = margin.id }
    }

    suspend fun updateReaderLayoutStyle(style: ReaderLayoutStyle) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.READER_LAYOUT_STYLE] = style.id }
    }

    suspend fun updateShowVerseStudyChips(show: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.SHOW_VERSE_STUDY_CHIPS] = show }
    }

    suspend fun updateKeepReaderScreenOn(keepOn: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.KEEP_READER_SCREEN_ON] = keepOn }
    }

    suspend fun updateAppTheme(theme: EmetAppTheme) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.APP_THEME] = theme.id }
    }

    suspend fun updateLastPdfStyle(styleName: String) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.LAST_PDF_STYLE] = styleName }
    }

    suspend fun updateLastReferenceTab(tabName: String) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.LAST_REFERENCE_TAB] = tabName }
    }

    suspend fun updateLastOutlinesHubTab(tabName: String) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.LAST_OUTLINES_HUB_TAB] = tabName }
    }

    suspend fun recordRecentSearchQuery(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.length < 2) return
        context.emetDataStore.edit { prefs ->
            val current = prefs[PrefKeys.RECENT_SEARCH_QUERIES]
                ?.split("\u001F")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(clean) + current).take(10)
            prefs[PrefKeys.RECENT_SEARCH_QUERIES] = updated.joinToString("\u001F")
        }
    }

    suspend fun clearRecentSearchQueries() {
        context.emetDataStore.edit { prefs ->
            prefs.remove(PrefKeys.RECENT_SEARCH_QUERIES)
        }
    }

    suspend fun togglePinnedOutlineId(outlineId: Long): Boolean {
        if (outlineId <= 0L) return false
        var nowPinned = false
        context.emetDataStore.edit { prefs ->
            val current = prefs[PrefKeys.PINNED_OUTLINE_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf()
            nowPinned = if (current.contains(outlineId)) {
                current.remove(outlineId)
                false
            } else {
                current.add(outlineId)
                true
            }
            prefs[PrefKeys.PINNED_OUTLINE_IDS] = current.sorted().joinToString(",")
        }
        return nowPinned
    }

    suspend fun recordFullBackupCompleted(itemCount: Int, timestampMs: Long = System.currentTimeMillis()) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.LAST_FULL_BACKUP_EPOCH_MS] = timestampMs
            prefs[PrefKeys.LAST_FULL_BACKUP_ITEM_COUNT] = itemCount.coerceAtLeast(0)
        }
    }

    suspend fun dismissBackupReminder(timestampMs: Long = System.currentTimeMillis()) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.BACKUP_REMINDER_DISMISSED_AT_MS] = timestampMs
        }
    }

    suspend fun updateCollaboratorName(name: String) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.COLLABORATOR_NAME] = name.trim() }
    }

    suspend fun updateActiveReadingPlan(planId: String) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.ACTIVE_READING_PLAN_ID] = planId }
    }

    suspend fun setReadingPlanStartEpochDay(planId: String, startDayIndex: Long?) {
        val cleanId = planId.trim()
        if (cleanId.isEmpty()) return
        context.emetDataStore.edit { prefs ->
            val current = ReadingPlanScheduleHelper.parseStartDates(prefs[PrefKeys.READING_PLAN_START_DATES]).toMutableMap()
            if (startDayIndex == null || startDayIndex <= 0L) {
                current.remove(cleanId)
            } else {
                current[cleanId] = startDayIndex
            }
            if (current.isEmpty()) {
                prefs.remove(PrefKeys.READING_PLAN_START_DATES)
            } else {
                prefs[PrefKeys.READING_PLAN_START_DATES] = ReadingPlanScheduleHelper.serializeStartDates(current)
            }
        }
    }

    suspend fun ensureReadingPlanStartEpochDayIfMissing(planId: String, fallbackStartDayIndex: Long) {
        val cleanId = planId.trim()
        if (cleanId.isEmpty() || fallbackStartDayIndex <= 0L) return
        context.emetDataStore.edit { prefs ->
            val current = ReadingPlanScheduleHelper.parseStartDates(prefs[PrefKeys.READING_PLAN_START_DATES]).toMutableMap()
            if (!current.containsKey(cleanId)) {
                current[cleanId] = fallbackStartDayIndex
                prefs[PrefKeys.READING_PLAN_START_DATES] = ReadingPlanScheduleHelper.serializeStartDates(current)
            }
        }
    }

    suspend fun clearAllReadingPlanStartDates() {
        context.emetDataStore.edit { prefs ->
            prefs.remove(PrefKeys.READING_PLAN_START_DATES)
        }
    }

    suspend fun updateInterlinearCompactMode(compact: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.INTERLINEAR_COMPACT_MODE] = compact }
    }

    suspend fun updateInterlinearGrammarColors(enabled: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.INTERLINEAR_GRAMMAR_COLORS] = enabled }
    }

    suspend fun updateInterlinearShowTranslit(show: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.INTERLINEAR_SHOW_TRANSLIT] = show }
    }

    suspend fun updateInterlinearShowMorphTags(show: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.INTERLINEAR_SHOW_MORPH_TAGS] = show }
    }

    suspend fun updateDailyReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.DAILY_REMINDER_ENABLED] = enabled
            prefs[PrefKeys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[PrefKeys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateVerseOfDayNotificationSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        markPromptSeen: Boolean = true
    ) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.VERSE_OF_DAY_NOTIF_ENABLED] = enabled
            prefs[PrefKeys.VERSE_OF_DAY_NOTIF_HOUR] = hour.coerceIn(0, 23)
            prefs[PrefKeys.VERSE_OF_DAY_NOTIF_MINUTE] = minute.coerceIn(0, 59)
            if (markPromptSeen) {
                prefs[PrefKeys.VERSE_OF_DAY_PROMPT_SEEN] = true
            }
        }
    }

    suspend fun markVerseOfDayPromptSeen(seen: Boolean = true) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.VERSE_OF_DAY_PROMPT_SEEN] = seen }
    }

    suspend fun updateTtsOwnVoiceId(profileId: String) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.TTS_OWN_VOICE_ID] = profileId }
    }

    suspend fun updateTtsPitch(pitch: Float) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.TTS_PITCH] = pitch.coerceIn(0.75f, 1.35f) }
    }

    suspend fun updateTtsSpeechRate(rate: Float) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.TTS_SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }

    suspend fun updateTtsAnnounceVerseNumbers(announce: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.TTS_ANNOUNCE_VERSE_NUMBERS] = announce }
    }

    suspend fun updateTtsVersePauseMs(pauseMs: Long) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.TTS_VERSE_PAUSE_MS] = pauseMs.coerceIn(0L, 1200L) }
    }

    suspend fun updateTtsAutoAdvanceChapter(autoAdvance: Boolean) {
        context.emetDataStore.edit { prefs -> prefs[PrefKeys.TTS_AUTO_ADVANCE_CHAPTER] = autoAdvance }
    }

    suspend fun toggleFavoriteStrongCode(rawCode: String): Boolean {
        val code = BibleSearchNormalizer.canonicalStrongCode(rawCode)
        if (code.isBlank()) return false
        var nowFavorite = false
        context.emetDataStore.edit { prefs ->
            val current = prefs[PrefKeys.FAVORITE_STRONG_CODES]
                ?.split(",")
                ?.map { BibleSearchNormalizer.canonicalStrongCode(it) }
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (code in current) {
                current.remove(code)
                nowFavorite = false
            } else {
                current.add(code)
                nowFavorite = true
            }
            prefs[PrefKeys.FAVORITE_STRONG_CODES] = current.sorted().joinToString(",")
        }
        return nowFavorite
    }

    suspend fun recordRecentStrongCode(rawCode: String) {
        val code = BibleSearchNormalizer.canonicalStrongCode(rawCode)
        if (code.isBlank()) return
        context.emetDataStore.edit { prefs ->
            val current = prefs[PrefKeys.RECENT_STRONG_CODES]
                ?.split(",")
                ?.map { BibleSearchNormalizer.canonicalStrongCode(it) }
                ?.filter { it.isNotBlank() && it != code }
                .orEmpty()
            val updated = (listOf(code) + current).take(12)
            prefs[PrefKeys.RECENT_STRONG_CODES] = updated.joinToString(",")
        }
    }

    suspend fun toggleDevotionalDayRead(
        dateKey: String,
        period: DevotionalPeriod = DevotionalPeriod.MORNING
    ): Boolean {
        val normalized = dateKey.trim()
        if (normalized.length != 5 || normalized[2] != '-') return false
        val prefKey = if (period == DevotionalPeriod.EVENING) {
            PrefKeys.DEVOTIONAL_EVENING_READ_KEYS
        } else {
            PrefKeys.DEVOTIONAL_READ_KEYS
        }
        var nowRead = false
        context.emetDataStore.edit { prefs ->
            val current = prefs[prefKey]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.length == 5 && it[2] == '-' }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (normalized in current) {
                current.remove(normalized)
                nowRead = false
            } else {
                current.add(normalized)
                nowRead = true
            }
            prefs[prefKey] = current.sorted().joinToString(",")
        }
        return nowRead
    }

    suspend fun setNightVigilEnabled(enabled: Boolean) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_ENABLED] = enabled
        }
    }

    suspend fun setNightVigilPromptDismissed(dismissed: Boolean) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_PROMPT_DISMISSED] = dismissed
        }
    }

    suspend fun updateDevotionalFontSize(sizeSp: Float) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.DEVOTIONAL_FONT_SIZE_SP] = sizeSp.coerceIn(15f, 24f)
        }
    }

    suspend fun updateImageStudioPreferences(studioPrefs: ImageStudioPreferences) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.IMG_ASPECT_RATIO] = studioPrefs.aspectRatioName
            prefs[PrefKeys.IMG_THEME] = studioPrefs.themeName
            prefs[PrefKeys.IMG_FONT_STYLE] = studioPrefs.fontStyleName
            prefs[PrefKeys.IMG_LINE_SPACING] = studioPrefs.lineSpacingName
            prefs[PrefKeys.IMG_TEXTURE_STYLE] = studioPrefs.textureStyleName
            prefs[PrefKeys.IMG_TEXT_ALIGNMENT] = studioPrefs.textAlignmentName
            prefs[PrefKeys.IMG_FRAME_STYLE] = studioPrefs.frameStyleName
            prefs[PrefKeys.IMG_QUOTE_STYLE] = studioPrefs.quoteStyleName
            prefs[PrefKeys.IMG_VERTICAL_POS] = studioPrefs.verticalPositionName
            prefs[PrefKeys.IMG_REFERENCE_STYLE] = studioPrefs.referenceStyleName
            prefs[PrefKeys.IMG_SHOW_TRANSLATION_CODE] = studioPrefs.showTranslationCode
            prefs[PrefKeys.IMG_ORNAMENT_STYLE] = studioPrefs.ornamentStyleName
            prefs[PrefKeys.IMG_TEXT_SCALE] = studioPrefs.textScale.coerceIn(0.80f, 1.25f)
            prefs[PrefKeys.IMG_TEXT_SHADOW] = studioPrefs.textShadowStyleName
            prefs[PrefKeys.IMG_SHOW_WATERMARK] = true
            prefs[PrefKeys.IMG_DEFAULT_FOOTER] = studioPrefs.defaultFooter.take(65)
            prefs[PrefKeys.IMG_VIDEO_PACE] = studioPrefs.videoPaceName
            prefs[PrefKeys.IMG_VIDEO_TRANSITION] = studioPrefs.videoTransitionName
            prefs[PrefKeys.IMG_VIDEO_QUALITY] = studioPrefs.videoQualityName
            prefs[PrefKeys.IMG_VIDEO_KEN_BURNS] = studioPrefs.videoKenBurnsEnabled
            prefs[PrefKeys.IMG_VIDEO_WORD_SPOTLIGHT] = studioPrefs.videoWordSpotlightEnabled
            prefs[PrefKeys.IMG_VIDEO_WORD_ANIMATION] = studioPrefs.videoWordAnimationName
            prefs[PrefKeys.IMG_SAVED_STYLES_JSON] = studioPrefs.savedStylesJson
        }
    }

    suspend fun updateLuminaServerUrl(url: String) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.LUMINA_SERVER_URL] = url.trim()
        }
    }

    suspend fun updateLuminaAutoConnect(autoConnect: Boolean) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.LUMINA_AUTO_CONNECT] = autoConnect
        }
    }

    suspend fun ensureLuminaClientId(): String {
        var resolved = ""
        context.emetDataStore.edit { prefs ->
            val existing = prefs[PrefKeys.LUMINA_CLIENT_ID]?.trim().orEmpty()
            if (existing.isNotBlank()) {
                resolved = existing
            } else {
                val created = "emet-${UUID.randomUUID()}"
                prefs[PrefKeys.LUMINA_CLIENT_ID] = created
                resolved = created
            }
        }
        return resolved
    }

    suspend fun updateLuminaAuthToken(token: String) {
        val clean = token.trim()
        val encryptedOrEmpty = if (clean.isEmpty()) "" else LuminaTokenCipher.encrypt(clean)
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.LUMINA_AUTH_TOKEN] = encryptedOrEmpty
        }
    }

    suspend fun updateLuminaDeviceName(deviceName: String) {
        context.emetDataStore.edit { prefs ->
            prefs[PrefKeys.LUMINA_DEVICE_NAME] = deviceName.trim().take(60)
        }
    }

    suspend fun clearDevotionalProgress() {
        context.emetDataStore.edit { prefs ->
            prefs.remove(PrefKeys.DEVOTIONAL_READ_KEYS)
            prefs.remove(PrefKeys.DEVOTIONAL_EVENING_READ_KEYS)
            prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_PROMPT_DISMISSED] = false
        }
    }

    suspend fun clearRecentStrongCodes() {
        context.emetDataStore.edit { prefs ->
            prefs.remove(PrefKeys.RECENT_STRONG_CODES)
        }
    }

    suspend fun resetStudyPreferencesToDefaults() {
        context.emetDataStore.edit { prefs ->
            prefs.remove(PrefKeys.FAVORITE_STRONG_CODES)
            prefs.remove(PrefKeys.COLLABORATOR_NAME)
            prefs.remove(PrefKeys.READING_PLAN_START_DATES)
            prefs[PrefKeys.ACTIVE_READING_PLAN_ID] = ReadingPlanCatalog.PLAN_BIBLE_365
            prefs[PrefKeys.BOOK_ID] = 43
            prefs[PrefKeys.CHAPTER] = 1
            prefs[PrefKeys.READING_MODE] = ReadingMode.INTERLINEAR.name
            prefs[PrefKeys.FONT_SIZE] = 18f
            prefs[PrefKeys.APP_THEME] = EmetAppTheme.SEPIA.id
            prefs[PrefKeys.INTERLINEAR_COMPACT_MODE] = false
            prefs[PrefKeys.INTERLINEAR_GRAMMAR_COLORS] = true
            prefs[PrefKeys.INTERLINEAR_SHOW_TRANSLIT] = true
            prefs[PrefKeys.INTERLINEAR_SHOW_MORPH_TAGS] = true
            prefs[PrefKeys.READER_FONT_STYLE] = ReaderFontStyle.NEWSREADER.id
            prefs[PrefKeys.READER_LINE_SPACING] = ReaderLineSpacing.COMFORTABLE.id
            prefs[PrefKeys.READER_TEXT_ALIGNMENT] = ReaderTextAlignment.START.id
            prefs[PrefKeys.READER_HORIZONTAL_MARGIN] = ReaderHorizontalMargin.MEDIUM.id
            prefs[PrefKeys.READER_LAYOUT_STYLE] = ReaderLayoutStyle.CLEAN_VERSES.id
            prefs[PrefKeys.SHOW_VERSE_STUDY_CHIPS] = false
            prefs[PrefKeys.KEEP_READER_SCREEN_ON] = false
            prefs[PrefKeys.DAILY_REMINDER_ENABLED] = false
            prefs[PrefKeys.VERSE_OF_DAY_NOTIF_ENABLED] = false
            prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_ENABLED] = false
            prefs[PrefKeys.DEVOTIONAL_NIGHT_VIGIL_PROMPT_DISMISSED] = false
            prefs[PrefKeys.DEVOTIONAL_FONT_SIZE_SP] = 18f
        }
    }
}

