package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.EmetSeedCatalog
import com.example.data.model.EmetAppTheme
import com.example.data.repository.ReaderPreferencesStore
import com.example.domain.DailyReadingReminderScheduler
import com.example.domain.TheologicalAndTskCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class EmetDailyVerseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, intArrayOf(appWidgetId))
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == ACTION_REFRESH_WIDGET
        ) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, EmetDailyVerseWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    updateWidgetsNow(appCtx, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val EXTRA_WIDGET_ACTION = "extra_emet_widget_action"
        const val WIDGET_ACTION_OPEN_DEVOTIONAL = "com.balaio.emet.WIDGET_OPEN_DEVOTIONAL"
        const val WIDGET_ACTION_CONTINUE_READING = "com.balaio.emet.WIDGET_CONTINUE_READING"
        const val WIDGET_ACTION_OPEN_DAILY_VERSE = "com.balaio.emet.WIDGET_OPEN_DAILY_VERSE"
        const val ACTION_REFRESH_WIDGET = "com.balaio.emet.ACTION_REFRESH_DAILY_VERSE_WIDGET"

        private const val REQUEST_CODE_OPEN_VERSE = 5101
        private const val REQUEST_CODE_OPEN_DEVOTIONAL = 5102
        private const val REQUEST_CODE_CONTINUE_READING = 5103

        fun getActiveWidgetCount(context: Context): Int {
            return runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, EmetDailyVerseWidgetProvider::class.java)
                manager.getAppWidgetIds(component).size
            }.getOrDefault(0)
        }

        fun isPinWidgetSupported(context: Context): Boolean {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                runCatching {
                    AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
                }.getOrDefault(false)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return runCatching {
                val manager = AppWidgetManager.getInstance(context)
                if (!manager.isRequestPinAppWidgetSupported) return false
                val provider = ComponentName(context, EmetDailyVerseWidgetProvider::class.java)
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        fun refreshAllWidgets(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = runCatching {
                manager.getAppWidgetIds(ComponentName(appCtx, EmetDailyVerseWidgetProvider::class.java))
            }.getOrNull() ?: return
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    updateWidgetsNow(appCtx, manager, ids)
                }
            }
        }

        private suspend fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefsStore = ReaderPreferencesStore(context)
            val prefs = runCatching { prefsStore.readerPreferences.first() }.getOrNull()
            val appTheme = prefs?.appTheme ?: EmetAppTheme.NOCTURNAL
            val lastBookId = prefs?.bookId ?: 43
            val lastChapter = prefs?.chapter ?: 1

            val lastBook = EmetSeedCatalog.books.firstOrNull { it.id == lastBookId }
            val continueLabel = if (lastBook != null) {
                "Ler · ${lastBook.abbreviation} $lastChapter"
            } else {
                context.getString(R.string.widget_action_continue_default)
            }

            val dailyVerse = TheologicalAndTskCatalog.getDailyVerseForToday()
            val palette = paletteForTheme(appTheme)

            val versePendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_VERSE,
                Intent(context, MainActivity::class.java).apply {
                    action = WIDGET_ACTION_OPEN_DAILY_VERSE
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_BOOK_ID, dailyVerse.bookId)
                    putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_CHAPTER, dailyVerse.chapter)
                    putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_VERSE, dailyVerse.verse)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val devotionalPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_DEVOTIONAL,
                Intent(context, MainActivity::class.java).apply {
                    action = WIDGET_ACTION_OPEN_DEVOTIONAL
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_WIDGET_ACTION, WIDGET_ACTION_OPEN_DEVOTIONAL)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val continuePendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_CONTINUE_READING,
                Intent(context, MainActivity::class.java).apply {
                    action = WIDGET_ACTION_CONTINUE_READING
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_WIDGET_ACTION, WIDGET_ACTION_CONTINUE_READING)
                    putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_BOOK_ID, lastBookId)
                    putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_CHAPTER, lastChapter)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val originalLine = buildString {
                if (dailyVerse.originalWord.isNotBlank()) {
                    append(dailyVerse.originalWord)
                    if (dailyVerse.transliteration.isNotBlank()) {
                        append(" (").append(dailyVerse.transliteration).append(")")
                    }
                    if (dailyVerse.originalMeaning.isNotBlank()) {
                        append(" · ").append(dailyVerse.originalMeaning)
                    }
                }
            }

            for (widgetId in appWidgetIds) {
                val options = appWidgetManager.getAppWidgetOptions(widgetId)
                val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                val isTall = minHeightDp == 0 || minHeightDp >= 150
                val maxVerseLines = when {
                    minHeightDp >= 210 -> 5
                    minHeightDp >= 165 -> 4
                    minHeightDp in 1..125 -> 2
                    else -> 3
                }

                val views = RemoteViews(context.packageName, R.layout.widget_emet_daily_verse).apply {
                    // Theme colors
                    setInt(R.id.widget_bg_surface, "setColorFilter", palette.surface)
                    setInt(R.id.widget_bg_stroke, "setColorFilter", palette.stroke)
                    setInt(R.id.widget_emblem_icon, "setColorFilter", palette.accent)
                    setTextColor(R.id.widget_header_label, palette.accent)
                    setTextColor(R.id.widget_reference_text, palette.onPrimaryPill)
                    setTextColor(R.id.widget_verse_text, palette.verseText)
                    setTextColor(R.id.widget_original_term_text, palette.mutedText)

                    setInt(R.id.widget_btn_devotional_bg, "setColorFilter", palette.primaryPillBg)
                    setInt(R.id.widget_btn_devotional_icon, "setColorFilter", palette.onPrimaryPill)
                    setTextColor(R.id.widget_btn_devotional_text, palette.onPrimaryPill)

                    setInt(R.id.widget_btn_continue_bg, "setColorFilter", palette.secondaryPillBg)
                    setInt(R.id.widget_btn_continue_icon, "setColorFilter", palette.onSecondaryPill)
                    setTextColor(R.id.widget_btn_continue_text, palette.onSecondaryPill)

                    // Content
                    setTextViewText(R.id.widget_reference_text, dailyVerse.referenceLabel)
                    setTextViewText(R.id.widget_verse_text, "“${dailyVerse.defaultTextPt}”")
                    setInt(R.id.widget_verse_text, "setMaxLines", maxVerseLines)
                    setTextViewText(R.id.widget_btn_continue_text, continueLabel)

                    if (isTall && originalLine.isNotBlank()) {
                        setViewVisibility(R.id.widget_original_term_text, View.VISIBLE)
                        setTextViewText(R.id.widget_original_term_text, originalLine)
                    } else {
                        setViewVisibility(R.id.widget_original_term_text, View.GONE)
                    }

                    // Click targets
                    setOnClickPendingIntent(R.id.widget_verse_area, versePendingIntent)
                    setOnClickPendingIntent(R.id.widget_btn_devotional, devotionalPendingIntent)
                    setOnClickPendingIntent(R.id.widget_btn_continue, continuePendingIntent)
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private data class WidgetPalette(
            val surface: Int,
            val stroke: Int,
            val accent: Int,
            val verseText: Int,
            val mutedText: Int,
            val primaryPillBg: Int,
            val onPrimaryPill: Int,
            val secondaryPillBg: Int,
            val onSecondaryPill: Int
        )

        private fun paletteForTheme(theme: EmetAppTheme): WidgetPalette = when (theme) {
            EmetAppTheme.NOCTURNAL -> WidgetPalette(
                surface = 0xFF141A24.toInt(),
                stroke = 0xFF2A3342.toInt(),
                accent = 0xFFD6A85A.toInt(),
                verseText = 0xFFEAE6DF.toInt(),
                mutedText = 0xFF9AA4B2.toInt(),
                primaryPillBg = 0xFF332713.toInt(),
                onPrimaryPill = 0xFFF5D8A0.toInt(),
                secondaryPillBg = 0xFF202837.toInt(),
                onSecondaryPill = 0xFFEAE6DF.toInt()
            )
            EmetAppTheme.AMOLED -> WidgetPalette(
                surface = 0xFF06080B.toInt(),
                stroke = 0xFF202834.toInt(),
                accent = 0xFFE2B665.toInt(),
                verseText = 0xFFF3EFE8.toInt(),
                mutedText = 0xFF9EA8B7.toInt(),
                primaryPillBg = 0xFF2D2210.toInt(),
                onPrimaryPill = 0xFFF5D8A0.toInt(),
                secondaryPillBg = 0xFF151B24.toInt(),
                onSecondaryPill = 0xFFF3EFE8.toInt()
            )
            EmetAppTheme.SEPIA -> WidgetPalette(
                surface = 0xFFF4EBDC.toInt(),
                stroke = 0xFFCBB898.toInt(),
                accent = 0xFF8A5A19.toInt(),
                verseText = 0xFF2B2218.toInt(),
                mutedText = 0xFF645544.toInt(),
                primaryPillBg = 0xFFE9D2A8.toInt(),
                onPrimaryPill = 0xFF3A2306.toInt(),
                secondaryPillBg = 0xFFE4D5BA.toInt(),
                onSecondaryPill = 0xFF2B2218.toInt()
            )
            EmetAppTheme.PAPER_LIGHT -> WidgetPalette(
                surface = 0xFFFAF9F6.toInt(),
                stroke = 0xFFCBC6B9.toInt(),
                accent = 0xFF1E3A5F.toInt(),
                verseText = 0xFF181C24.toInt(),
                mutedText = 0xFF545D6E.toInt(),
                primaryPillBg = 0xFFD6E3F4.toInt(),
                onPrimaryPill = 0xFF0E213A.toInt(),
                secondaryPillBg = 0xFFE4E1D8.toInt(),
                onSecondaryPill = 0xFF181C24.toInt()
            )
            EmetAppTheme.FOREST_NIGHT -> WidgetPalette(
                surface = 0xFF101D18.toInt(),
                stroke = 0xFF2B463C.toInt(),
                accent = 0xFFCDB46A.toInt(),
                verseText = 0xFFE8EFEA.toInt(),
                mutedText = 0xFF9AB0A4.toInt(),
                primaryPillBg = 0xFF332D17.toInt(),
                onPrimaryPill = 0xFFF2E2AF.toInt(),
                secondaryPillBg = 0xFF1E332B.toInt(),
                onSecondaryPill = 0xFFE8EFEA.toInt()
            )
            EmetAppTheme.MIDNIGHT_SAPPHIRE -> WidgetPalette(
                surface = 0xFF0F182C.toInt(),
                stroke = 0xFF2B3F66.toInt(),
                accent = 0xFF7CB7F2.toInt(),
                verseText = 0xFFEAF0FA.toInt(),
                mutedText = 0xFF99ABC9.toInt(),
                primaryPillBg = 0xFF1A3352.toInt(),
                onPrimaryPill = 0xFFCDE4FC.toInt(),
                secondaryPillBg = 0xFF1E2D4E.toInt(),
                onSecondaryPill = 0xFFEAF0FA.toInt()
            )
            EmetAppTheme.CLASSIC_BURGUNDY -> WidgetPalette(
                surface = 0xFF1F1117.toInt(),
                stroke = 0xFF4C2E3A.toInt(),
                accent = 0xFFE0AA64.toInt(),
                verseText = 0xFFF3EBE8.toInt(),
                mutedText = 0xFFC2A6AF.toInt(),
                primaryPillBg = 0xFF3E2914.toInt(),
                onPrimaryPill = 0xFFF9DBB0.toInt(),
                secondaryPillBg = 0xFF37202A.toInt(),
                onSecondaryPill = 0xFFF3EBE8.toInt()
            )
        }
    }
}
