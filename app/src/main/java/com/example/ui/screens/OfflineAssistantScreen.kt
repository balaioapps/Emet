package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.domain.AssistantAnswerPayload
import com.example.domain.AssistantConversationContext
import com.example.domain.AssistantFollowUpIntent
import com.example.domain.AssistantMessage
import com.example.domain.AssistantModelStatus
import com.example.domain.E5ModelDownloadState
import com.example.domain.E5SemanticModelManager
import com.example.domain.EmbeddingGemmaModelManager
import com.example.domain.GemmaModelDownloadState
import com.example.domain.VerseShareFormatter
import com.example.ui.theme.EditorialSerifFamily

private val QuickAssistantPrompts = listOf(
    "Explique João 3:16",
    "O que significa graça no grego?",
    "Compare Romanos 8:28 nas traduções",
    "Versículos sobre ansiedade",
    "Como vencer o desânimo?",
    "O que diz H2617?"
)

@Composable
fun OfflineAssistantScreen(
    messages: List<AssistantMessage>,
    isBusy: Boolean,
    activeTranslationName: String,
    conversationContext: AssistantConversationContext = AssistantConversationContext(),
    modelStatus: AssistantModelStatus = AssistantModelStatus.READY_LITERT,
    e5ModelState: E5ModelDownloadState = E5ModelDownloadState(),
    e5IndexProgress: Float = 0f,
    gemmaModelState: GemmaModelDownloadState = GemmaModelDownloadState(),
    gemmaIndexProgress: Float = 0f,
    onDownloadE5Model: () -> Unit = {},
    onUninstallE5Model: () -> Unit = {},
    onDownloadGemmaModel: (String) -> Unit = {},
    onImportGemmaLocalFiles: (Uri, Uri) -> Unit = { _, _ -> },
    onUninstallGemmaModel: () -> Unit = {},
    onAskQuestion: (String) -> Unit,
    onClearConversation: () -> Unit,
    onClearContext: () -> Unit = {},
    onJumpToVerse: (Int, Int, Int?) -> Unit,
    onSelectStrong: (String) -> Unit,
    onConvertToOutline: (String, AssistantAnswerPayload) -> Unit = { _, _ -> },
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var showModelDialog by rememberSaveable { mutableStateOf(false) }
    // Keep personal HF token strictly in memory (never saved to Bundle/disk)
    var hfTokenInput by remember { mutableStateOf("") }
    var pickedGemmaModelUri by remember { mutableStateOf<Uri?>(null) }
    var pickedGemmaTokenizerUri by remember { mutableStateOf<Uri?>(null) }
    val listState = rememberLazyListState()

    val pickGemmaModelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pickedGemmaModelUri = uri
    }
    val pickGemmaTokenizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pickedGemmaTokenizerUri = uri
    }

    fun resolveDisplayName(uri: Uri?): String? {
        if (uri == null) return null
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    LaunchedEffect(messages.size, isBusy) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun submit(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank() || isBusy) return
        inputText = ""
        onAskQuestion(clean)
    }

    val lastFollowUps = messages
        .lastOrNull { !it.isUser && it.answer != null }
        ?.answer
        ?.followUpSuggestions
        .orEmpty()
    val suggestionStrip = if (lastFollowUps.isNotEmpty()) lastFollowUps else QuickAssistantPrompts

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Offline honesty bar
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showModelDialog = true }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("assistant_model_status_bar")
                ) {
                    if (modelStatus == AssistantModelStatus.INDEXING ||
                        modelStatus == AssistantModelStatus.DOWNLOADING_E5 ||
                        modelStatus == AssistantModelStatus.DOWNLOADING_GEMMA ||
                        e5ModelState.isDownloading ||
                        gemmaModelState.isDownloading
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 1.8.dp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = when {
                            gemmaModelState.isDownloading && !gemmaModelState.statusMessage.isNullOrBlank() ->
                                gemmaModelState.statusMessage
                            e5ModelState.isDownloading && !e5ModelState.statusMessage.isNullOrBlank() ->
                                e5ModelState.statusMessage
                            else -> "100% offline · ${modelStatus.barLabel} · $activeTranslationName"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showModelDialog = true },
                    modifier = Modifier.testTag("assistant_e5_model_button")
                ) {
                    val anyInstalled = gemmaModelState.isInstalled || e5ModelState.isInstalled
                    Icon(
                        imageVector = if (anyInstalled) Icons.Rounded.Tune else Icons.Rounded.Download,
                        contentDescription = if (anyInstalled) {
                            "Gerenciar modelos neurais offline"
                        } else {
                            "Escolher modelo neural offline"
                        },
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearConversation,
                        modifier = Modifier.testTag("assistant_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Limpar conversa",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (showModelDialog) {
            val anyBusy = e5ModelState.isDownloading || gemmaModelState.isDownloading
            AlertDialog(
                onDismissRequest = {
                    hfTokenInput = ""
                    showModelDialog = false
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = {
                    Text(
                        text = "Motor semântico offline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = when (modelStatus) {
                                AssistantModelStatus.READY_EMBEDDING_GEMMA ->
                                    "Ativo: EmbeddingGemma-300M (768-dim, máxima precisão PT-BR)."
                                AssistantModelStatus.READY_E5_NEURAL ->
                                    "Ativo: E5-Small Neural INT8 (~${E5SemanticModelManager.ESTIMATED_SIZE_MB} MB)."
                                else -> "Ativo: ${modelStatus.barLabel} (embutido e leve)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Section 1: EmbeddingGemma-300M
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (modelStatus == AssistantModelStatus.READY_EMBEDDING_GEMMA) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "EmbeddingGemma-300M (~${EmbeddingGemmaModelManager.ESTIMATED_SIZE_MB} MB)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Melhor compreensão de português, sinônimos e personagens bíblicos. Requer aceitar os termos do Gemma em huggingface.co/litert-community/embeddinggemma-300m.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (gemmaModelState.isDownloading) {
                                    LinearProgressIndicator(
                                        progress = { gemmaModelState.progressFraction.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = gemmaModelState.statusMessage ?: "Preparando EmbeddingGemma…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (modelStatus == AssistantModelStatus.INDEXING && gemmaModelState.isInstalled) {
                                    LinearProgressIndicator(
                                        progress = { gemmaIndexProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = gemmaModelState.statusMessage ?: "Indexando acervo no EmbeddingGemma…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                gemmaModelState.errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                if (!gemmaModelState.isInstalled) {
                                    OutlinedTextField(
                                        value = hfTokenInput,
                                        onValueChange = { hfTokenInput = it },
                                        label = { Text("Token Hugging Face (opcional)") },
                                        placeholder = { Text("hf_...") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        enabled = !anyBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("assistant_gemma_token_input")
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            val token = hfTokenInput
                                            hfTokenInput = ""
                                            onDownloadGemmaModel(token)
                                        },
                                        enabled = !anyBusy && hfTokenInput.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("assistant_gemma_download_button")
                                    ) {
                                        Text("Baixar Gemma com token")
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    Text(
                                        text = "Ou importe os arquivos locais:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { pickGemmaModelLauncher.launch(arrayOf("*/*")) },
                                        enabled = !anyBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("assistant_gemma_pick_tflite_button")
                                    ) {
                                        val name = resolveDisplayName(pickedGemmaModelUri)
                                        Text(
                                            text = if (name != null) "1. $name" else "1. Selecionar .tflite",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { pickGemmaTokenizerLauncher.launch(arrayOf("*/*")) },
                                        enabled = !anyBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("assistant_gemma_pick_tokenizer_button")
                                    ) {
                                        val name = resolveDisplayName(pickedGemmaTokenizerUri)
                                        Text(
                                            text = if (name != null) "2. $name" else "2. Selecionar sentencepiece.model",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val mUri = pickedGemmaModelUri
                                    val tUri = pickedGemmaTokenizerUri
                                    if (mUri != null && tUri != null) {
                                        FilledTonalButton(
                                            onClick = {
                                                onImportGemmaLocalFiles(mUri, tUri)
                                                pickedGemmaModelUri = null
                                                pickedGemmaTokenizerUri = null
                                            },
                                            enabled = !anyBusy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("assistant_gemma_activate_button")
                                        ) {
                                            Text("Importar e ativar Gemma")
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onUninstallGemmaModel() },
                                        enabled = !anyBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("assistant_gemma_remove_button")
                                    ) {
                                        Text("Remover EmbeddingGemma")
                                    }
                                }
                            }
                        }

                        // Section 2: E5-Small (1-click, no login)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (modelStatus == AssistantModelStatus.READY_E5_NEURAL) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "E5-Small Neural INT8 (~${E5SemanticModelManager.ESTIMATED_SIZE_MB} MB)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Opção rápida em 1 toque, sem login ou token. Roda 100% offline após o download.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (e5ModelState.isDownloading) {
                                    LinearProgressIndicator(
                                        progress = { e5ModelState.progressFraction.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = e5ModelState.statusMessage ?: "Baixando modelo…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (modelStatus == AssistantModelStatus.INDEXING && e5ModelState.isInstalled && !gemmaModelState.isInstalled) {
                                    LinearProgressIndicator(
                                        progress = { e5IndexProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = e5ModelState.statusMessage ?: "Indexando acervo neural…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                e5ModelState.errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (!e5ModelState.isInstalled) {
                                    OutlinedButton(
                                        onClick = onDownloadE5Model,
                                        enabled = !anyBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("assistant_e5_download_button")
                                    ) {
                                        Text(
                                            if (e5ModelState.isDownloading) "Baixando…"
                                            else "Baixar E5-Small (~${E5SemanticModelManager.ESTIMATED_SIZE_MB} MB)"
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onUninstallE5Model() },
                                        enabled = !anyBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("assistant_e5_remove_button")
                                    ) {
                                        Text("Remover E5-Small")
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            hfTokenInput = ""
                            showModelDialog = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Fechar")
                    }
                }
            )
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item(key = "assistant_welcome") {
                    AssistantWelcomeCard(
                        activeTranslationName = activeTranslationName,
                        onSelectPrompt = { submit(it) }
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    if (msg.isUser) {
                        UserQuestionBubble(text = msg.text)
                    } else {
                        val lastUserQuestion = messages
                            .takeWhile { it.id != msg.id }
                            .lastOrNull { it.isUser }
                            ?.text
                            .orEmpty()
                        AssistantAnswerCard(
                            messageId = msg.id,
                            text = msg.text,
                            answer = msg.answer,
                            onJumpToVerse = onJumpToVerse,
                            onSelectStrong = onSelectStrong,
                            onConvertToOutline = {
                                msg.answer?.let { payload ->
                                    onConvertToOutline(lastUserQuestion, payload)
                                }
                            },
                            onCopySummary = {
                                val plain = msg.answer?.toPlainText(lastUserQuestion) ?: msg.text
                                VerseShareFormatter.copyToClipboard(context, "Resposta Emet", plain)
                                onCopiedMessage("Resposta copiada para a área de transferência!")
                            }
                        )
                    }
                }
                if (isBusy) {
                    item(key = "assistant_loading") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Consultando traduções, Strong, comentários, panorama e Caderno...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active conversation context bar
        if (!conversationContext.isEmpty && messages.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assistant_active_context_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Contexto ativo: ${conversationContext.summaryLabel()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClearContext,
                        modifier = Modifier.testTag("assistant_clear_context_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Limpar contexto ativo",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Quick / contextual follow-up chips strip when conversation is active
        if (messages.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestionStrip, key = { it }) { prompt ->
                    SuggestionChip(
                        onClick = { submit(prompt) },
                        label = {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("assistant_prompt_chip")
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        // Input composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it.take(500) },
                placeholder = {
                    Text(
                        text = if (!conversationContext.isEmpty) {
                            "Continue sobre o contexto ou faça nova pergunta..."
                        } else {
                            "Pergunte sobre um versículo, tema ou Strong..."
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit(inputText) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_input_field")
            )
            Surface(
                shape = CircleShape,
                color = if (inputText.isNotBlank() && !isBusy) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = { submit(inputText) },
                    enabled = inputText.isNotBlank() && !isBusy,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("assistant_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Enviar pergunta",
                        tint = if (inputText.isNotBlank() && !isBusy) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantWelcomeCard(
    activeTranslationName: String,
    onSelectPrompt: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Assistente Bíblico Offline",
                        fontFamily = EditorialSerifFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "100% no aparelho · Zero alucinação · Multi-turno",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Text(
                text = "Pergunte sobre passagens, compare traduções, investigue o grego/hebraico, cruze com seu Caderno pessoal e transforme respostas em esboços com 1 toque — tudo direto da base local ($activeTranslationName, Strong, Aquifer, Patrística, TSK, Panorama e Spurgeon).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Experimente começar com:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickAssistantPrompts.forEach { prompt ->
                    Surface(
                        onClick = { onSelectPrompt(prompt) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("assistant_welcome_prompt")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserQuestionBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.padding(start = 48.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

private enum class AssistantSectionKind(val shortLabel: String) {
    VERSES("Versículos"),
    TRANSLATIONS("Traduções"),
    PERSONAL_NOTES("Caderno"),
    STRONG("Original (Strong)"),
    DICTIONARY("Dicionário"),
    COMMENTARIES("Comentários"),
    PANORAMA("Panorama & Citações"),
    CROSS_REFS("TSK"),
    DEVOTIONALS("Devocionais")
}

@Composable
private fun RenderAssistantSection(
    messageId: Long,
    kind: AssistantSectionKind,
    answer: AssistantAnswerPayload,
    intent: AssistantFollowUpIntent,
    onJumpToVerse: (Int, Int, Int?) -> Unit,
    onSelectStrong: (String) -> Unit
) {
    when (kind) {
        AssistantSectionKind.VERSES -> {
            val canExpandChapter = answer.expandedChapterVerses.size > answer.verses.size
            var showFullChapter by rememberSaveable(messageId) { mutableStateOf(false) }
            val displayedVerses = if (canExpandChapter && showFullChapter) {
                answer.expandedChapterVerses
            } else {
                answer.verses
            }
            AssistantSectionLabel(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                label = if (canExpandChapter && !showFullChapter) {
                    "Versículos-chave (${answer.verses.size} de ${answer.expandedChapterVerses.size})"
                } else {
                    "Versículos"
                }
            )
            displayedVerses.forEach { hit ->
                AssistantVerseHitRow(hit = hit, onClick = { onJumpToVerse(hit.bookId, hit.chapter, hit.verse) })
            }
            if (canExpandChapter) {
                TextButton(
                    onClick = { showFullChapter = !showFullChapter },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("assistant_toggle_full_chapter_button")
                ) {
                    Icon(
                        imageVector = if (showFullChapter) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showFullChapter) {
                            "Mostrar apenas destaques (${answer.verses.size})"
                        } else {
                            "Ver capítulo completo (${answer.expandedChapterVerses.size} versículos)"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        AssistantSectionKind.TRANSLATIONS -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.CompareArrows,
                label = "Comparação entre Traduções"
            )
            TranslationComparisonBlock(
                referenceLabel = answer.comparisonReferenceLabel,
                comparisons = answer.translationComparisons,
                expandByDefault = intent == AssistantFollowUpIntent.TRANSLATIONS,
                onJumpToAnchor = {
                    if (answer.comparisonBookId > 0) {
                        onJumpToVerse(answer.comparisonBookId, answer.comparisonChapter, answer.comparisonVerse)
                    }
                },
                messageId = messageId
            )
        }
        AssistantSectionKind.PERSONAL_NOTES -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.Bookmark,
                label = "Do seu Caderno (Notas & Destaques)"
            )
            answer.personalNotes.forEach { note ->
                PersonalNoteHitRow(
                    hit = note,
                    onClick = { onJumpToVerse(note.bookId, note.chapter, note.verse) }
                )
            }
        }
        AssistantSectionKind.STRONG -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.Translate,
                label = "Original (Léxico Strong)"
            )
            answer.strongEntries.forEach { hit ->
                AssistantStrongHitRow(hit = hit, onClick = { onSelectStrong(hit.code) })
            }
        }
        AssistantSectionKind.DICTIONARY -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.AutoAwesome,
                label = "Dicionário Teológico"
            )
            answer.dictionaryEntries.forEach { d ->
                AssistantDictHitRow(hit = d, onSelectStrong = onSelectStrong)
            }
        }
        AssistantSectionKind.COMMENTARIES -> {
            AssistantSectionLabel(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                label = "Comentários (Aquifer & Patrística)"
            )
            answer.commentaries.forEach { c ->
                AssistantCommentaryHitRow(hit = c, onClick = { onJumpToVerse(c.bookId, c.chapter, c.verse) })
            }
        }
        AssistantSectionKind.PANORAMA -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.HistoryEdu,
                label = "Panorama, Harmonia & Citações AT↔NT"
            )
            PanoramaAndHarmonyBlock(
                panoramas = answer.bookPanoramas,
                harmonyEvents = answer.harmonyEvents,
                citations = answer.citations,
                expandByDefault = intent == AssistantFollowUpIntent.PANORAMA_CONTEXT ||
                    intent == AssistantFollowUpIntent.CROSS_REFS,
                onJumpToVerse = onJumpToVerse,
                messageId = messageId
            )
        }
        AssistantSectionKind.CROSS_REFS -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.Link,
                label = "Referências Cruzadas (TSK)"
            )
            answer.crossReferences.forEach { xr ->
                AssistantVerseHitRow(hit = xr, onClick = { onJumpToVerse(xr.bookId, xr.chapter, xr.verse) })
            }
        }
        AssistantSectionKind.DEVOTIONALS -> {
            AssistantSectionLabel(
                icon = Icons.Rounded.WbSunny,
                label = "Devocionais (Spurgeon)"
            )
            answer.devotionals.forEach { d ->
                AssistantDevotionalHitRow(hit = d, onClick = { onJumpToVerse(d.bookId, d.chapter, d.verseStart) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantAnswerCard(
    messageId: Long,
    text: String,
    answer: AssistantAnswerPayload?,
    onJumpToVerse: (Int, Int, Int?) -> Unit,
    onSelectStrong: (String) -> Unit,
    onConvertToOutline: () -> Unit,
    onCopySummary: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val summaryParagraphs = (answer?.summary ?: text)
                .split("\n\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summaryParagraphs.forEach { paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (answer != null && answer.sourceBadges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    answer.sourceBadges.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (answer != null) {
                val intent = answer.updatedContext.lastIntent
                val defaultOrder = listOf(
                    AssistantSectionKind.VERSES,
                    AssistantSectionKind.TRANSLATIONS,
                    AssistantSectionKind.PERSONAL_NOTES,
                    AssistantSectionKind.DICTIONARY,
                    AssistantSectionKind.STRONG,
                    AssistantSectionKind.COMMENTARIES,
                    AssistantSectionKind.PANORAMA,
                    AssistantSectionKind.CROSS_REFS,
                    AssistantSectionKind.DEVOTIONALS
                )
                val present = defaultOrder.filter { kind ->
                    when (kind) {
                        AssistantSectionKind.VERSES -> answer.verses.isNotEmpty()
                        AssistantSectionKind.TRANSLATIONS -> answer.translationComparisons.size > 1
                        AssistantSectionKind.PERSONAL_NOTES -> answer.personalNotes.isNotEmpty()
                        AssistantSectionKind.STRONG -> answer.strongEntries.isNotEmpty()
                        AssistantSectionKind.DICTIONARY -> answer.dictionaryEntries.isNotEmpty()
                        AssistantSectionKind.COMMENTARIES -> answer.commentaries.isNotEmpty()
                        AssistantSectionKind.PANORAMA ->
                            answer.bookPanoramas.isNotEmpty() ||
                                answer.harmonyEvents.isNotEmpty() ||
                                answer.citations.isNotEmpty()
                        AssistantSectionKind.CROSS_REFS -> answer.crossReferences.isNotEmpty()
                        AssistantSectionKind.DEVOTIONALS -> answer.devotionals.isNotEmpty()
                    }
                }

                val requestedOrder = when (intent) {
                    AssistantFollowUpIntent.ORIGINAL ->
                        listOf(AssistantSectionKind.STRONG, AssistantSectionKind.DICTIONARY)
                    AssistantFollowUpIntent.DICTIONARY ->
                        listOf(AssistantSectionKind.DICTIONARY, AssistantSectionKind.STRONG, AssistantSectionKind.VERSES)
                    AssistantFollowUpIntent.TRANSLATIONS ->
                        listOf(AssistantSectionKind.TRANSLATIONS, AssistantSectionKind.VERSES)
                    AssistantFollowUpIntent.PERSONAL_NOTES ->
                        listOf(AssistantSectionKind.PERSONAL_NOTES)
                    AssistantFollowUpIntent.PANORAMA_CONTEXT ->
                        listOf(AssistantSectionKind.PANORAMA, AssistantSectionKind.VERSES)
                    AssistantFollowUpIntent.COMMENTARIES ->
                        listOf(AssistantSectionKind.COMMENTARIES)
                    AssistantFollowUpIntent.CROSS_REFS ->
                        listOf(AssistantSectionKind.CROSS_REFS, AssistantSectionKind.PANORAMA)
                    AssistantFollowUpIntent.DEVOTIONALS ->
                        listOf(AssistantSectionKind.DEVOTIONALS)
                    AssistantFollowUpIntent.NONE -> emptyList()
                }

                val primarySections = if (intent != AssistantFollowUpIntent.NONE) {
                    requestedOrder.filter { it in present }
                        .ifEmpty { present }
                } else {
                    present
                }
                val secondarySections = if (intent != AssistantFollowUpIntent.NONE) {
                    present.filter { it !in primarySections }
                } else {
                    emptyList()
                }

                primarySections.forEach { kind ->
                    RenderAssistantSection(
                        messageId = messageId,
                        kind = kind,
                        answer = answer,
                        intent = intent,
                        onJumpToVerse = onJumpToVerse,
                        onSelectStrong = onSelectStrong
                    )
                }

                if (secondarySections.isNotEmpty()) {
                    var showSecondary by rememberSaveable(messageId) { mutableStateOf(false) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.65.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showSecondary = !showSecondary }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("assistant_secondary_sections_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (showSecondary) {
                                            "Ocultar evidências complementares"
                                        } else {
                                            "Ver mais evidências do acervo (${secondarySections.size})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = secondarySections.joinToString(" · ") { it.shortLabel },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (showSecondary) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (showSecondary) "Recolher evidências complementares" else "Expandir evidências complementares",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            AnimatedVisibility(visible = showSecondary) {
                                Column(
                                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    secondarySections.forEach { kind ->
                                        RenderAssistantSection(
                                            messageId = messageId,
                                            kind = kind,
                                            answer = answer,
                                            intent = intent,
                                            onJumpToVerse = onJumpToVerse,
                                            onSelectStrong = onSelectStrong
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (answer.totalEvidenceCount > 0) {
                        FilledTonalButton(
                            onClick = onConvertToOutline,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_convert_outline_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NoteAdd,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Virar Esboço", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    TextButton(
                        onClick = onCopySummary,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("assistant_copy_answer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copiar resposta")
                    }
                }
            }
        }
    }
}
