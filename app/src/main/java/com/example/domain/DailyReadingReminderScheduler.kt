package com.example.domain

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.EmetDatabase
import com.example.data.local.EmetSeedCatalog
import com.example.data.repository.EmetRepository
import com.example.widget.EmetDailyVerseWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object DailyReadingReminderScheduler {

    const val CHANNEL_ID = "emet_daily_reading"
    const val NOTIFICATION_ID = 4107
    const val ACTION_DAILY_REMINDER = "com.balaio.emet.ACTION_DAILY_READING_REMINDER"

    const val VERSE_OF_DAY_CHANNEL_ID = "emet_verse_of_day"
    const val VERSE_OF_DAY_NOTIFICATION_ID = 4108
    const val ACTION_VERSE_OF_DAY_REMINDER = "com.balaio.emet.ACTION_VERSE_OF_DAY_REMINDER"

    const val EXTRA_REMINDER_BOOK_ID = "extra_reminder_book_id"
    const val EXTRA_REMINDER_CHAPTER = "extra_reminder_chapter"
    const val EXTRA_REMINDER_VERSE = "extra_reminder_verse"
    private const val REQUEST_CODE = 4107
    private const val VERSE_OF_DAY_REQUEST_CODE = 4108

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Lembrete Diário de Leitura",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Lembretes diários com a leitura bíblica do seu plano ativo no Emet."
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(VERSE_OF_DAY_CHANNEL_ID) == null) {
                val votdChannel = NotificationChannel(
                    VERSE_OF_DAY_CHANNEL_ID,
                    "Versículo do Dia",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notificação diária com o Versículo do Dia e o significado do termo original."
                }
                manager.createNotificationChannel(votdChannel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        scheduleDailyAlarm(context, buildAlarmPendingIntent(context), hour, minute)
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    fun scheduleVerseOfDayNotification(context: Context, hour: Int, minute: Int) {
        scheduleDailyAlarm(context, buildVerseOfDayPendingIntent(context), hour, minute)
    }

    fun cancelVerseOfDayNotification(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildVerseOfDayPendingIntent(context))
    }

    private fun scheduleDailyAlarm(
        context: Context,
        pendingIntent: PendingIntent,
        hour: Int,
        minute: Int
    ) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            target.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReadingReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildVerseOfDayPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReadingReminderReceiver::class.java).apply {
            action = ACTION_VERSE_OF_DAY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            VERSE_OF_DAY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class DailyReadingReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = EmetDatabase.getInstance(context)
                val repo = EmetRepository(context, db.emetDao())
                val prefs = repo.readerPreferences.first()

                when (action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED -> {
                        if (prefs.dailyReminderEnabled) {
                            DailyReadingReminderScheduler.scheduleDailyReminder(
                                context = context,
                                hour = prefs.dailyReminderHour,
                                minute = prefs.dailyReminderMinute
                            )
                        }
                        if (prefs.verseOfDayNotificationEnabled) {
                            DailyReadingReminderScheduler.scheduleVerseOfDayNotification(
                                context = context,
                                hour = prefs.verseOfDayNotificationHour,
                                minute = prefs.verseOfDayNotificationMinute
                            )
                        }
                        EmetDailyVerseWidgetProvider.refreshAllWidgets(context)
                    }

                    DailyReadingReminderScheduler.ACTION_DAILY_REMINDER -> {
                        if (!prefs.dailyReminderEnabled) return@launch
                        if (!DailyReadingReminderScheduler.hasNotificationPermission(context)) return@launch

                        DailyReadingReminderScheduler.ensureNotificationChannel(context)
                        val days = db.emetDao().getReadingPlanDaysOnce(prefs.activeReadingPlanId)
                        val nextDay = days.firstOrNull { !it.isCompleted } ?: days.firstOrNull()

                        val bookId = nextDay?.bookId ?: prefs.bookId
                        val chapter = nextDay?.chapter ?: prefs.chapter
                        val bookName = EmetSeedCatalog.books.firstOrNull { it.id == bookId }?.name ?: "Bíblia"

                        val title = if (nextDay != null) {
                            "Dia ${nextDay.dayNumber} · ${nextDay.planTitle}"
                        } else {
                            "Hora da sua leitura bíblica"
                        }
                        val bodyText = if (nextDay != null) {
                            "Leitura de hoje: ${nextDay.title} ($bookName $chapter). Toque para abrir."
                        } else {
                            "Continue sua leitura em $bookName $chapter."
                        }

                        val launchIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_BOOK_ID, bookId)
                            putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_CHAPTER, chapter)
                        }
                        val contentIntent = PendingIntent.getActivity(
                            context,
                            DailyReadingReminderScheduler.NOTIFICATION_ID,
                            launchIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )

                        val notification = NotificationCompat.Builder(
                            context,
                            DailyReadingReminderScheduler.CHANNEL_ID
                        )
                            .setSmallIcon(R.drawable.ic_emet_reminder)
                            .setContentTitle(title)
                            .setContentText(bodyText)
                            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                            .setAutoCancel(true)
                            .setContentIntent(contentIntent)
                            .build()

                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            try {
                                NotificationManagerCompat.from(context).notify(
                                    DailyReadingReminderScheduler.NOTIFICATION_ID,
                                    notification
                                )
                            } catch (_: SecurityException) {
                                // Permission revoked concurrently by user
                            }
                        }
                    }

                    DailyReadingReminderScheduler.ACTION_VERSE_OF_DAY_REMINDER -> {
                        EmetDailyVerseWidgetProvider.refreshAllWidgets(context)
                        if (!prefs.verseOfDayNotificationEnabled) return@launch
                        if (!DailyReadingReminderScheduler.hasNotificationPermission(context)) return@launch

                        DailyReadingReminderScheduler.ensureNotificationChannel(context)
                        val dailyVerse = TheologicalAndTskCatalog.getDailyVerseForToday()

                        val title = "Versículo do Dia · ${dailyVerse.referenceLabel}"
                        val bodyText = "“${dailyVerse.defaultTextPt}”\nTermo original: ${dailyVerse.originalWord} (${dailyVerse.transliteration}) — ${dailyVerse.originalMeaning}"

                        val launchIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_BOOK_ID, dailyVerse.bookId)
                            putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_CHAPTER, dailyVerse.chapter)
                            putExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_VERSE, dailyVerse.verse)
                        }
                        val contentIntent = PendingIntent.getActivity(
                            context,
                            DailyReadingReminderScheduler.VERSE_OF_DAY_NOTIFICATION_ID,
                            launchIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )

                        val notification = NotificationCompat.Builder(
                            context,
                            DailyReadingReminderScheduler.VERSE_OF_DAY_CHANNEL_ID
                        )
                            .setSmallIcon(R.drawable.ic_emet_reminder)
                            .setContentTitle(title)
                            .setContentText("“${dailyVerse.defaultTextPt}”")
                            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                            .setAutoCancel(true)
                            .setContentIntent(contentIntent)
                            .build()

                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            try {
                                NotificationManagerCompat.from(context).notify(
                                    DailyReadingReminderScheduler.VERSE_OF_DAY_NOTIFICATION_ID,
                                    notification
                                )
                            } catch (_: SecurityException) {
                                // Permission revoked concurrently by user
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
