package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.domain.DailyReadingReminderScheduler
import com.example.ui.EmetApp
import com.example.widget.EmetDailyVerseWidgetProvider

class MainActivity : ComponentActivity() {

    private var incomingStudyUri by mutableStateOf<Uri?>(null)
    private var incomingReminderTarget by mutableStateOf<Triple<Int, Int, Int?>?>(null)
    private var incomingWidgetAction by mutableStateOf<String?>(null)
    private var incomingSharedText by mutableStateOf<Pair<String, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingStudyUri = extractStudyUri(intent)
        incomingReminderTarget = extractReminderTarget(intent)
        incomingWidgetAction = extractWidgetAction(intent)
        if (incomingStudyUri == null) {
            incomingSharedText = extractSharedText(intent)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        applyImmersiveFullscreenMode()

        setContent {
            EmetApp(
                incomingStudyUri = incomingStudyUri,
                onConsumeIncomingStudyUri = { incomingStudyUri = null },
                incomingReminderTarget = incomingReminderTarget,
                onConsumeIncomingReminderTarget = { incomingReminderTarget = null },
                incomingWidgetAction = incomingWidgetAction,
                onConsumeIncomingWidgetAction = { incomingWidgetAction = null },
                incomingSharedText = incomingSharedText,
                onConsumeIncomingSharedText = { incomingSharedText = null },
                onThemeChanged = { isLightTheme ->
                    val style = if (isLightTheme) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = style,
                        navigationBarStyle = style
                    )
                    applyImmersiveFullscreenMode()
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveFullscreenMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreenMode()
        }
    }

    private fun applyImmersiveFullscreenMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val uri = extractStudyUri(intent)
        if (uri != null) {
            incomingStudyUri = uri
        } else {
            extractSharedText(intent)?.let { shared ->
                incomingSharedText = shared
            }
        }
        extractReminderTarget(intent)?.let { target ->
            incomingReminderTarget = target
        }
        extractWidgetAction(intent)?.let { widgetAction ->
            incomingWidgetAction = widgetAction
        }
    }

    private fun extractSharedText(intent: Intent?): Pair<String, String>? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        val mime = intent.type?.lowercase().orEmpty()
        if (!mime.startsWith("text/")) return null
        val rawText = (
            intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            )?.trim().orEmpty()
        if (rawText.isBlank()) return null
        val subject = (
            intent.getStringExtra(Intent.EXTRA_SUBJECT)
                ?: intent.getStringExtra(Intent.EXTRA_TITLE)
            )?.trim().orEmpty().take(120)
        return subject to rawText.take(120_000)
    }

    private fun extractWidgetAction(intent: Intent?): String? {
        if (intent == null) return null
        val explicit = intent.getStringExtra(EmetDailyVerseWidgetProvider.EXTRA_WIDGET_ACTION)
        if (!explicit.isNullOrBlank()) return explicit
        return when (intent.action) {
            EmetDailyVerseWidgetProvider.WIDGET_ACTION_OPEN_DEVOTIONAL,
            EmetDailyVerseWidgetProvider.WIDGET_ACTION_CONTINUE_READING -> intent.action
            else -> null
        }
    }

    private fun extractReminderTarget(intent: Intent?): Triple<Int, Int, Int?>? {
        if (intent == null) return null
        val bookId = intent.getIntExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_BOOK_ID, -1)
        val chapter = intent.getIntExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_CHAPTER, -1)
        val verse = intent.getIntExtra(DailyReadingReminderScheduler.EXTRA_REMINDER_VERSE, -1).takeIf { it > 0 }
        return if (bookId > 0 && chapter > 0) Triple(bookId, chapter, verse) else null
    }

    @Suppress("DEPRECATION")
    private fun extractStudyUri(intent: Intent?): Uri? {
        if (intent == null) return null
        val candidate = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        } ?: return null

        val scheme = candidate.scheme?.lowercase() ?: return null
        if (scheme == "content") return candidate
        if (scheme == "file") {
            val rawPath = candidate.path ?: return null
            val canonical = runCatching { java.io.File(rawPath).canonicalPath }.getOrNull() ?: return null
            val privateDataDir = runCatching { applicationInfo.dataDir }.getOrNull()
            if (!privateDataDir.isNullOrBlank()) {
                val canonicalPrivate = runCatching { java.io.File(privateDataDir).canonicalPath }.getOrNull()
                if (canonicalPrivate != null && canonical.startsWith(canonicalPrivate)) {
                    return null
                }
            }
            if (canonical.startsWith("/data/data/") || canonical.startsWith("/data/user/")) {
                return null
            }
            return candidate
        }
        return null
    }
}
