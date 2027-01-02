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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.remember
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
import com.example.data.repository.SavedAssistantSession
import com.example.domain.AssistantAnswerPayload
import com.example.domain.AssistantConversationContext
import com.example.domain.AssistantFollowUpIntent
import com.example.domain.AssistantMessage
import com.example.domain.AssistantModelStatus
import com.example.domain.AssistantNoteDraft
import com.example.domain.AssistantOutlineConverter
import com.example.domain.AssistantStudyMode
import com.example.domain.GraniteModelDownloadState
import com.example.domain.GraniteModelManager
import com.example.domain.VerseShareFormatter
import com.example.ui.components.AssistantHistoryBottomSheet
import com.example.ui.components.appendDictatedText
import com.example.ui.components.rememberVoiceDictationLauncher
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
    savedSessions: List<SavedAssistantSession> = emptyList(),
    activeSessionId: String? = null,
    modelStatus: AssistantModelStatus = AssistantModelStatus.READY_LITERT,
    graniteModelState: GraniteModelDownloadState = GraniteModelDownloadState(),
    graniteIndexProgress: Float = 0f,
    onDownloadGraniteModel: (Boolean) -> Unit = { _ -> },
    onPauseGraniteDownload: () -> Unit = {},
    onDismissGraniteMeteredWarning: () -> Unit = {},
    onDiscardGranitePartialDownload: () -> Unit = {},
    onUninstallGraniteModel: () -> Unit = {},
    onAskQuestion: (String) -> Unit,
    onClearConversation: () -> Unit,
    onSelectSavedSession: (String) -> Unit = {},
    onDeleteSavedSession: (String) -> Unit = {},
    onClearAllSavedSessions: () -> Unit = {},
    onClearContext: () -> Unit = {},
    onJumpToVerse: (Int, Int, Int?) -> Unit,
    onSelectStrong: (String) -> Unit,
    onConvertToOutline: (String, AssistantAnswerPayload) -> Unit = { _, _ -> },
    onBuildNoteDraft: (String, AssistantAnswerPayload) -> AssistantNoteDraft = { q, a ->
        AssistantOutlineConverter.buildNoteDraftFromAnswer(q, a)
    },
    onSaveAsNote: (title: String, folder: String, tags: String, bookId: Int, chapter: Int, verse: Int, contentRich: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onSavePdf: (String, AssistantAnswerPayload) -> Unit = { _, _ -> },
    onSharePdf: (String, AssistantAnswerPayload) -> Unit = { _, _ -> },
    onCompareVerse: (Int, Int) -> Unit = { _, _ -> },
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var showModelDialog by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var pendingNoteDraft by remember { mutableStateOf<AssistantNoteDraft?>(null) }
    var pendingPdfExport by remember { mutableStateOf<Pair<String, AssistantAnswerPayload>?>(null) }
    val listState = rememberLazyListState()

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

    val launchAssistantVoiceInput = rememberVoiceDictationLauncher(
        prompt = "Pergunte ao Assistente Bíblico...",
        onTextRecognized = { spoken ->
            inputText = appendDictatedText(inputText, spoken, maxLength = 500)
        },
        onUnavailable = {
            onCopiedMessage("Ditado por voz indisponível neste aparelho.")
        }
    )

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
                    val isAnyBusy = modelStatus == AssistantModelStatus.INDEXING ||
                        modelStatus == AssistantModelStatus.DOWNLOADING_GRANITE ||
                        graniteModelState.isDownloading
                    if (isAnyBusy) {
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
                    val statusText = when {
                        graniteModelState.isDownloading && !graniteModelState.statusMessage.isNullOrBlank() ->
                            graniteModelState.statusMessage
                        graniteModelState.hasPartialDownload ->
                            "100% offline · ${modelStatus.barLabel} · Granite ${graniteModelState.downloadedMb} MB salvos"
                        else ->
                            "100% offline · ${modelStatus.barLabel} · $activeTranslationName"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.testTag("assistant_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Histórico de conversas (${savedSessions.size})",
                        tint = if (savedSessions.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
                IconButton(
                    onClick = { showModelDialog = true },
                    modifier = Modifier.testTag("assistant_granite_model_button")
                ) {
                    Icon(
                        imageVector = if (graniteModelState.isInstalled) Icons.Rounded.Tune else Icons.Rounded.Download,
                        contentDescription = if (graniteModelState.isInstalled) {
                            "Gerenciar Granite 311M offline"
                        } else {
                            "Baixar Granite 311M offline"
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
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = "Nova conversa (salva a atual no histórico)",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (showHistorySheet) {
            AssistantHistoryBottomSheet(
                sessions = savedSessions,
                activeSessionId = activeSessionId,
                onSelectSession = onSelectSavedSession,
                onStartNewConversation = onClearConversation,
                onDeleteSession = onDeleteSavedSession,
                onClearAllSessions = onClearAllSavedSessions,
                onDismiss = { showHistorySheet = false }
            )
        }

        if (showModelDialog) {
            AlertDialog(
                onDismissRequest = { showModelDialog = false },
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
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (modelStatus == AssistantModelStatus.READY_GRANITE_NEURAL) {
                                "Ativo: Granite 311M Neural R2 (nível Gemma-3 em PT-BR, sem chave)."
                            } else {
                                "Ativo: ${modelStatus.barLabel} (embutido e leve)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Modelo 100% público da IBM (sem API key, token ou login). Baixe com 1 toque e use offline para entender sinônimos, perguntas amplas e passagens complexas sem inventar dados bíblicos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Option 1 (Recommended): IBM Granite 311M Multilingual R2 (~368 MB)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Granite 311M R2 (Nível Gemma)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = when {
                                                modelStatus == AssistantModelStatus.READY_GRANITE_NEURAL -> "Ativo"
                                                graniteModelState.isBundledAssetPack -> "Incluído"
                                                else -> "Recomendado"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (graniteModelState.isBundledAssetPack) {
                                        "~${GraniteModelManager.ESTIMATED_SIZE_MB} MB · Apache 2.0 · Incluído no pacote do app (Play Asset Delivery)."
                                    } else {
                                        "~${GraniteModelManager.ESTIMATED_SIZE_MB} MB · Apache 2.0 · Sem chave/login · vocabulário Gemma-3 em 51 idiomas."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (graniteModelState.isDownloading) {
                                    LinearProgressIndicator(
                                        progress = { graniteModelState.progressFraction.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = graniteModelState.statusMessage ?: "Baixando Granite 311M…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (modelStatus == AssistantModelStatus.INDEXING && graniteModelState.isInstalled) {
                                    LinearProgressIndicator(
                                        progress = { graniteIndexProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = graniteModelState.statusMessage ?: "Indexando no Granite 311M…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (graniteModelState.hasPartialDownload) {
                                    LinearProgressIndicator(
                                        progress = { graniteModelState.progressFraction.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "${graniteModelState.downloadedMb} / ${GraniteModelManager.ESTIMATED_SIZE_MB} MB salvos · ~${graniteModelState.remainingEstimatedMb} MB restantes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                graniteModelState.errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (graniteModelState.requiresMeteredConfirmation && !graniteModelState.isInstalled) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("assistant_granite_metered_warning")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WarningAmber,
                                                    contentDescription = "Aviso de rede móvel",
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Você está usando dados móveis",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                            Text(
                                                text = if (graniteModelState.hasPartialDownload) {
                                                    "Restam cerca de ${graniteModelState.remainingEstimatedMb} MB (${graniteModelState.downloadedMb} MB já salvos). Deseja consumir dados móveis ou aguardar o Wi-Fi?"
                                                } else {
                                                    "O download do Granite 311M tem ~${GraniteModelManager.ESTIMATED_SIZE_MB} MB. Deseja baixar usando dados móveis ou aguardar o Wi-Fi?"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            FilledTonalButton(
                                                onClick = { onDownloadGraniteModel(true) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("assistant_granite_confirm_metered_button")
                                            ) {
                                                Text("Baixar assim mesmo")
                                            }
                                            OutlinedButton(
                                                onClick = onDismissGraniteMeteredWarning,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("assistant_granite_wait_wifi_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Wifi,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Aguardar Wi-Fi")
                                            }
                                        }
                                    }
                                }
                                when {
                                    graniteModelState.isBundledAssetPack -> {
                                        Text(
                                            text = "Modelo já instalado junto com o aplicativo e pronto para uso 100% offline.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    graniteModelState.isDownloading -> {
                                        OutlinedButton(
                                            onClick = onPauseGraniteDownload,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("assistant_granite_pause_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Pause,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Pausar download")
                                        }
                                    }
                                    !graniteModelState.isInstalled && !graniteModelState.requiresMeteredConfirmation -> {
                                        FilledTonalButton(
                                            onClick = { onDownloadGraniteModel(false) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("assistant_granite_download_button")
                                        ) {
                                            Icon(
                                                imageVector = if (graniteModelState.hasPartialDownload) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (graniteModelState.hasPartialDownload) {
                                                    "Retomar download (~${graniteModelState.remainingEstimatedMb} MB restantes)"
                                                } else {
                                                    "Baixar Granite 311M (~${GraniteModelManager.ESTIMATED_SIZE_MB} MB)"
                                                }
                                            )
                                        }
                                        if (graniteModelState.hasPartialDownload) {
                                            TextButton(
                                                onClick = onDiscardGranitePartialDownload,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("assistant_granite_discard_partial_button")
                                            ) {
                                                Text("Descartar arquivos parciais")
                                            }
                                        }
                                    }
                                    !graniteModelState.isInstalled -> Unit
                                    else -> {
                                        OutlinedButton(
                                            onClick = { onUninstallGraniteModel() },
                                            enabled = !graniteModelState.isDownloading,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("assistant_granite_remove_button")
                                        ) {
                                            Text("Remover Granite (~${GraniteModelManager.ESTIMATED_SIZE_MB} MB)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showModelDialog = false },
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
                            onCompareVerse = onCompareVerse,
                            onSelectStrong = onSelectStrong,
                            onDeepenStudy = { submit("Aprofundar estudo") },
                            onConvertToOutline = {
                                msg.answer?.let { payload ->
                                    onConvertToOutline(lastUserQuestion, payload)
                                }
                            },
                            onSaveAsNote = {
                                msg.answer?.let { payload ->
                                    pendingNoteDraft = onBuildNoteDraft(lastUserQuestion, payload)
                                }
                            },
                            onExportPdf = {
                                msg.answer?.let { payload ->
                                    pendingPdfExport = lastUserQuestion to payload
                                }
                            },
                            onCopySummary = {
                                val plain = msg.answer?.toPlainText(lastUserQuestion) ?: msg.text
                                VerseShareFormatter.copyToClipboard(context, "Resposta Emet", plain)
                                onCopiedMessage("Resposta copiada para a área de transferência!")
                            },
                            onCopiedItem = onCopiedMessage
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
                trailingIcon = {
                    IconButton(
                        onClick = launchAssistantVoiceInput,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("assistant_voice_dictation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Ditar pergunta por voz",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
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

    pendingNoteDraft?.let { draft ->
        SaveAssistantNoteDialog(
            initialDraft = draft,
            onDismiss = { pendingNoteDraft = null },
            onConfirmSave = { title, folder, tags, content ->
                onSaveAsNote(
                    title,
                    folder,
                    tags,
                    draft.bookId,
                    draft.chapter,
                    draft.verse,
                    content
                )
                pendingNoteDraft = null
            }
        )
    }

    pendingPdfExport?.let { (question, payload) ->
        ExportAssistantPdfDialog(
            studyMode = payload.studyMode,
            onDismiss = { pendingPdfExport = null },
            onSavePdf = {
                pendingPdfExport = null
                onSavePdf(question, payload)
            },
            onSharePdf = {
                pendingPdfExport = null
                onSharePdf(question, payload)
            }
        )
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
    onCompareVerse: (Int, Int) -> Unit,
    onSelectStrong: (String) -> Unit,
    onCopiedItem: (String) -> Unit
) {
    val context = LocalContext.current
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
                AssistantVerseHitRow(
                    hit = hit,
                    onClick = { onJumpToVerse(hit.bookId, hit.chapter, hit.verse) },
                    onCompareVerse = { onCompareVerse(hit.bookId, hit.chapter) },
                    onCopyVerse = {
                        VerseShareFormatter.copyToClipboard(
                            context,
                            hit.referenceLabel,
                            "${hit.referenceLabel} (${hit.translationShortName}): ${hit.text}"
                        )
                        onCopiedItem("Versículo copiado!")
                    }
                )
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
                AssistantStrongHitRow(
                    hit = hit,
                    onClick = { onSelectStrong(hit.code) },
                    onCopyStrong = {
                        VerseShareFormatter.copyToClipboard(
                            context,
                            hit.code,
                            "${hit.code} — ${hit.lemma} (${hit.transliteration}, ${hit.language}): ${hit.shortDef}"
                        )
                        onCopiedItem("Termo ${hit.code} copiado!")
                    }
                )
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
                AssistantCommentaryHitRow(
                    hit = c,
                    onClick = { onJumpToVerse(c.bookId, c.chapter, c.verse) },
                    onCopyCommentary = {
                        VerseShareFormatter.copyToClipboard(
                            context,
                            "${c.source} ${c.referenceLabel}",
                            "${c.source} · ${c.referenceLabel}: ${c.excerpt}"
                        )
                        onCopiedItem("Comentário copiado!")
                    }
                )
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
                AssistantVerseHitRow(
                    hit = xr,
                    onClick = { onJumpToVerse(xr.bookId, xr.chapter, xr.verse) },
                    onCompareVerse = { onCompareVerse(xr.bookId, xr.chapter) },
                    onCopyVerse = {
                        VerseShareFormatter.copyToClipboard(
                            context,
                            xr.referenceLabel,
                            "${xr.referenceLabel} (${xr.translationShortName}): ${xr.text}"
                        )
                        onCopiedItem("Referência copiada!")
                    }
                )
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
    onCompareVerse: (Int, Int) -> Unit,
    onSelectStrong: (String) -> Unit,
    onDeepenStudy: () -> Unit,
    onConvertToOutline: () -> Unit,
    onSaveAsNote: () -> Unit,
    onExportPdf: () -> Unit,
    onCopySummary: () -> Unit,
    onCopiedItem: (String) -> Unit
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
            if (answer != null && (answer.studyMode != AssistantStudyMode.BALANCED || answer.isDeepAnalysis)) {
                val modeText = buildString {
                    append(answer.studyMode.badgeLabel)
                    if (answer.isDeepAnalysis) append(" · Análise aprofundada")
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.testTag("assistant_study_mode_badge")
                ) {
                    Text(
                        text = modeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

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
                val modeOrdered = when (answer.studyMode) {
                    AssistantStudyMode.EXEGESIS -> listOf(
                        AssistantSectionKind.VERSES,
                        AssistantSectionKind.STRONG,
                        AssistantSectionKind.COMMENTARIES,
                        AssistantSectionKind.TRANSLATIONS,
                        AssistantSectionKind.DICTIONARY,
                        AssistantSectionKind.PERSONAL_NOTES,
                        AssistantSectionKind.PANORAMA,
                        AssistantSectionKind.CROSS_REFS,
                        AssistantSectionKind.DEVOTIONALS
                    )
                    AssistantStudyMode.DEVOTIONAL -> listOf(
                        AssistantSectionKind.VERSES,
                        AssistantSectionKind.DEVOTIONALS,
                        AssistantSectionKind.PERSONAL_NOTES,
                        AssistantSectionKind.COMMENTARIES,
                        AssistantSectionKind.DICTIONARY,
                        AssistantSectionKind.STRONG,
                        AssistantSectionKind.TRANSLATIONS,
                        AssistantSectionKind.PANORAMA,
                        AssistantSectionKind.CROSS_REFS
                    )
                    AssistantStudyMode.SERMON -> listOf(
                        AssistantSectionKind.VERSES,
                        AssistantSectionKind.PANORAMA,
                        AssistantSectionKind.DICTIONARY,
                        AssistantSectionKind.COMMENTARIES,
                        AssistantSectionKind.CROSS_REFS,
                        AssistantSectionKind.STRONG,
                        AssistantSectionKind.TRANSLATIONS,
                        AssistantSectionKind.PERSONAL_NOTES,
                        AssistantSectionKind.DEVOTIONALS
                    )
                    AssistantStudyMode.DOCTRINE -> listOf(
                        AssistantSectionKind.DICTIONARY,
                        AssistantSectionKind.VERSES,
                        AssistantSectionKind.STRONG,
                        AssistantSectionKind.CROSS_REFS,
                        AssistantSectionKind.COMMENTARIES,
                        AssistantSectionKind.PERSONAL_NOTES,
                        AssistantSectionKind.TRANSLATIONS,
                        AssistantSectionKind.PANORAMA,
                        AssistantSectionKind.DEVOTIONALS
                    )
                    AssistantStudyMode.PANORAMA -> listOf(
                        AssistantSectionKind.PANORAMA,
                        AssistantSectionKind.VERSES,
                        AssistantSectionKind.COMMENTARIES,
                        AssistantSectionKind.CROSS_REFS,
                        AssistantSectionKind.DICTIONARY,
                        AssistantSectionKind.TRANSLATIONS,
                        AssistantSectionKind.PERSONAL_NOTES,
                        AssistantSectionKind.STRONG,
                        AssistantSectionKind.DEVOTIONALS
                    )
                    AssistantStudyMode.BALANCED -> listOf(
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
                }
                val present = modeOrdered.filter { kind ->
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
                        onCompareVerse = onCompareVerse,
                        onSelectStrong = onSelectStrong,
                        onCopiedItem = onCopiedItem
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
                                            onCompareVerse = onCompareVerse,
                                            onSelectStrong = onSelectStrong,
                                            onCopiedItem = onCopiedItem
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!answer.isDeepAnalysis && answer.totalEvidenceCount > 0) {
                        OutlinedButton(
                            onClick = onDeepenStudy,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_deepen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aprofundar", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (answer.totalEvidenceCount > 0) {
                        FilledTonalButton(
                            onClick = onConvertToOutline,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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
                        FilledTonalButton(
                            onClick = onSaveAsNote,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_save_note_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salvar Nota", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onExportPdf,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF", style = MaterialTheme.typography.labelMedium)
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
                        Text("Copiar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveAssistantNoteDialog(
    initialDraft: AssistantNoteDraft,
    onDismiss: () -> Unit,
    onConfirmSave: (title: String, folder: String, tags: String, content: String) -> Unit
) {
    var title by remember(initialDraft) { mutableStateOf(initialDraft.title) }
    var folder by remember(initialDraft) { mutableStateOf(initialDraft.folder) }
    var tags by remember(initialDraft) { mutableStateOf(initialDraft.tags) }
    var content by remember(initialDraft) { mutableStateOf(initialDraft.contentRich) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Salvar no Caderno",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Passagem vinculada: ${initialDraft.referenceLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Título da nota") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_note_title_input")
                )
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it.take(50) },
                    label = { Text("Pasta") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_note_folder_input")
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it.take(80) },
                    label = { Text("Tags (separadas por vírgula)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_note_tags_input")
                )
                val launchNoteDictation = rememberVoiceDictationLauncher(
                    prompt = "Ditar conteúdo da nota...",
                    onTextRecognized = { spoken ->
                        content = appendDictatedText(content, spoken)
                    }
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Conteúdo da anotação") },
                    trailingIcon = {
                        IconButton(
                            onClick = launchNoteDictation,
                            modifier = Modifier.testTag("assistant_note_voice_dictation_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Ditar conteúdo da anotação",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_note_content_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSave(title, folder, tags, content) },
                enabled = content.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("assistant_note_confirm_button")
            ) {
                Text("Salvar no Caderno")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun ExportAssistantPdfDialog(
    studyMode: AssistantStudyMode,
    onDismiss: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Exportar Estudo em PDF",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Gere um documento A4 formatado com versículos, termos Strong, comentários e conexões (${studyMode.labelPt}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onSavePdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("assistant_pdf_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salvar arquivo PDF")
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("assistant_pdf_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartilhar PDF")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Fechar")
            }
        }
    )
}
