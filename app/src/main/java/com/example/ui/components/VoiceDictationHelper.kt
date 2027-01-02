package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Reusable zero-permission voice dictation launcher backed by Android's built-in
 * RecognizerIntent.ACTION_RECOGNIZE_SPEECH (configured for pt-BR).
 */
@Composable
fun rememberVoiceDictationLauncher(
    prompt: String = "Fale agora para ditar...",
    onTextRecognized: (String) -> Unit,
    onUnavailable: (() -> Unit)? = null
): () -> Unit {
    val context = LocalContext.current
    val latestOnText by rememberUpdatedState(onTextRecognized)
    val latestOnUnavailable by rememberUpdatedState(onUnavailable)
    val latestPrompt by rememberUpdatedState(prompt)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull { it.isNotBlank() }?.trim()
            if (!spoken.isNullOrBlank()) {
                latestOnText(spoken)
            }
        }
    }

    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, latestPrompt)
        }
        try {
            launcher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            val customHandler = latestOnUnavailable
            if (customHandler != null) {
                customHandler()
            } else {
                Toast.makeText(
                    context,
                    "Ditado por voz indisponível neste aparelho.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}

fun insertDictatedText(current: TextFieldValue, spokenRaw: String): TextFieldValue {
    val spoken = spokenRaw.trim()
    if (spoken.isEmpty()) return current
    val text = current.text
    val start = current.selection.min.coerceIn(0, text.length)
    val end = current.selection.max.coerceIn(start, text.length)
    val before = text.substring(0, start)
    val after = text.substring(end)
    val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace()
    val needsTrailingSpace = after.isNotEmpty() && !after.first().isWhitespace()
    val inserted = buildString {
        if (needsLeadingSpace) append(' ')
        append(spoken)
        if (needsTrailingSpace) append(' ')
    }
    val newText = before + inserted + after
    val newCursor = (before.length + (if (needsLeadingSpace) 1 else 0) + spoken.length).coerceIn(0, newText.length)
    return current.copy(text = newText, selection = TextRange(newCursor))
}

fun appendDictatedText(current: String, spokenRaw: String, maxLength: Int = Int.MAX_VALUE): String {
    val spoken = spokenRaw.trim()
    if (spoken.isEmpty()) return current
    val combined = if (current.isBlank()) {
        spoken
    } else if (current.last().isWhitespace()) {
        current + spoken
    } else {
        "$current $spoken"
    }
    return combined.take(maxLength)
}
