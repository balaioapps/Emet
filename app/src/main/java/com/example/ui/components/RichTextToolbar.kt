package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RichFormatAction
import com.example.domain.RichTextEngine

import androidx.compose.ui.focus.onFocusChanged

@Composable
fun RichTextEditorCard(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeightDp: Int = 120,
    testTagPrefix: String = "rich_editor",
    showInlineToolbar: Boolean = true,
    externalPreviewMode: Boolean? = null,
    onFocused: (() -> Unit)? = null
) {
    var internalPreviewMode by remember { mutableStateOf(false) }
    val previewMode = externalPreviewMode ?: internalPreviewMode
    val launchDictation = rememberVoiceDictationLauncher(
        prompt = "Ditar para $label",
        onTextRecognized = { spoken ->
            onFocused?.invoke()
            onValueChange(insertDictatedText(value, spoken))
        }
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!previewMode) {
                    Surface(
                        onClick = launchDictation,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${testTagPrefix}_voice_dictate")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Ditar por voz em $label",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.height(14.dp)
                            )
                            Text(
                                text = "Ditar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                if (externalPreviewMode == null) {
                    Surface(
                        onClick = { internalPreviewMode = !internalPreviewMode },
                        shape = RoundedCornerShape(8.dp),
                        color = if (previewMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${testTagPrefix}_toggle_preview")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (previewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                                contentDescription = if (previewMode) "Voltar à edição" else "Visualizar formatação",
                                tint = if (previewMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.height(14.dp)
                            )
                            Text(
                                text = if (previewMode) "Editar" else "Prévia",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (previewMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!previewMode) {
            if (showInlineToolbar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RichFormatAction.entries.forEach { action ->
                        Surface(
                            onClick = { onValueChange(RichTextEngine.applyFormat(value, action)) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("${testTagPrefix}_fmt_${action.name.lowercase()}")
                        ) {
                            Text(
                                text = action.shortLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (action == RichFormatAction.BOLD || action == RichFormatAction.HEADING) FontWeight.Bold else FontWeight.Medium,
                                    fontStyle = if (action == RichFormatAction.ITALIC) FontStyle.Italic else FontStyle.Normal,
                                    textDecoration = if (action == RichFormatAction.UNDERLINE) TextDecoration.Underline else TextDecoration.None
                                ),
                                color = when (action) {
                                    RichFormatAction.HIGHLIGHT -> MaterialTheme.colorScheme.primary
                                    RichFormatAction.STRONG -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeightDp.dp)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            onFocused?.invoke()
                        }
                    }
                    .testTag("${testTagPrefix}_input"),
                textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                shape = if (showInlineToolbar) {
                    RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                } else {
                    RoundedCornerShape(12.dp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeightDp.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                val rendered = RichTextEngine.renderAnnotated(
                    raw = value.text.ifBlank { placeholder },
                    baseTextColor = if (value.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    primaryAccent = MaterialTheme.colorScheme.primary,
                    secondaryAccent = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = rendered,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
fun UnifiedRichTextFormattingBar(
    activeTargetLabel: String,
    isPreviewMode: Boolean,
    onTogglePreviewMode: () -> Unit,
    onApplyFormat: (RichFormatAction) -> Unit,
    onDictatedText: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val launchDictation = rememberVoiceDictationLauncher(
        prompt = "Ditar para $activeTargetLabel",
        onTextRecognized = { spoken -> onDictatedText?.invoke(spoken) }
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Formatando: $activeTargetLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    onClick = onTogglePreviewMode,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPreviewMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isPreviewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (isPreviewMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(13.dp)
                        )
                        Text(
                            text = if (isPreviewMode) "Voltar a digitar" else "Ver prévia formatada",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPreviewMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!isPreviewMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDictatedText != null) {
                        Surface(
                            onClick = launchDictation,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("unified_fmt_voice_dictate")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Ditar por voz",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.height(14.dp)
                                )
                                Text(
                                    text = "Ditar",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    RichFormatAction.entries.forEach { action ->
                        Surface(
                            onClick = { onApplyFormat(action) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("unified_fmt_${action.name.lowercase()}")
                        ) {
                            Text(
                                text = action.shortLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (action == RichFormatAction.BOLD || action == RichFormatAction.HEADING) FontWeight.Bold else FontWeight.Medium,
                                    fontStyle = if (action == RichFormatAction.ITALIC) FontStyle.Italic else FontStyle.Normal,
                                    textDecoration = if (action == RichFormatAction.UNDERLINE) TextDecoration.Underline else TextDecoration.None
                                ),
                                color = when (action) {
                                    RichFormatAction.HIGHLIGHT -> MaterialTheme.colorScheme.primary
                                    RichFormatAction.STRONG -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

