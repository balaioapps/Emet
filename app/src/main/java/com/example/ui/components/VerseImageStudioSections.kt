package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MiniOutlineCategorySeal
import com.example.domain.MiniOutlineTemplate
import com.example.domain.SavedStudioStyle
import com.example.domain.TheologicalSynthesisPayload
import com.example.domain.VerseImageBackgroundTheme
import com.example.domain.VerseImageContentMode
import com.example.domain.VerseImageFontStyle
import com.example.domain.VerseImageFrameStyle
import com.example.domain.VerseImageLineSpacing
import com.example.domain.VerseImageOrnamentStyle
import com.example.domain.VerseImagePreset
import com.example.domain.VerseImageQuoteStyle
import com.example.domain.VerseImageReferenceStyle
import com.example.domain.VerseImageTextAlignment
import com.example.domain.VerseImageTextShadowStyle
import com.example.domain.VerseImageTextureStyle
import com.example.domain.VerseImageVerticalPosition
import com.example.domain.VideoPaceMode
import com.example.domain.VideoQualityTier
import com.example.domain.VideoTransitionStyle
import com.example.domain.VideoWordAnimationStyle
import com.example.domain.WordMarkup
import com.example.domain.WordMarkupColor
import com.example.domain.WordMarkupStyle
import com.example.domain.WordSizeScale

enum class StudioSection {
    SYNTHESIS,
    MINI_OUTLINE,
    VIDEO,
    PRESETS,
    WORDS,
    TYPOGRAPHY,
    REFERENCE_ORNAMENTS,
    BACKGROUND_FRAME,
    FOOTER
}

@Composable
fun StudioAccordionSection(
    section: StudioSection,
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (expanded) 1.dp else 0.75.dp,
            color = if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("studio_section_${section.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (expanded) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (expanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Recolher $title" else "Expandir $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    content()
                }
            }
        }
    }
}

@Composable
fun TheologicalSynthesisSectionContent(
    payload: TheologicalSynthesisPayload,
    baseReferenceLabel: String,
    canResetToAuto: Boolean,
    onUpdatePayload: (TheologicalSynthesisPayload) -> Unit,
    onResetToAuto: () -> Unit
) {
    var topicsDraft by remember(payload.topics) {
        mutableStateOf(payload.topicsAsMultilineText())
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Resumo rápido da sequência narrativa
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sequência automática · $baseReferenceLabel",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Capa → Versículo → ${payload.activeTopics.size} tópicos → ${payload.activeOriginalTerms.size} originais${if (payload.hasActiveApplication) " → Aplicação" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canResetToAuto) {
                    TextButton(
                        onClick = onResetToAuto,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synthesis_reset_auto_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restaurar", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Título da Capa da Síntese
        OutlinedTextField(
            value = payload.title,
            onValueChange = { next ->
                onUpdatePayload(payload.copy(title = next.take(72)))
            },
            label = { Text("Título da Síntese (Capa)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("synthesis_title_input")
        )

        // Tópicos Doutrinários (1 por linha)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tópicos Doutrinários (1 cena por linha)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${payload.activeTopics.size} cenas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = topicsDraft,
                onValueChange = { raw ->
                    topicsDraft = raw.take(1200)
                    val parsed = raw
                        .split('\n')
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(8)
                    onUpdatePayload(payload.copy(topics = parsed))
                },
                placeholder = { Text("Cada linha vira uma cena de tópico no vídeo...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("synthesis_topics_input")
            )
        }

        // Termos no Original (Hebraico / Grego + Strong)
        if (payload.originalTerms.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Termos no Original (${payload.activeOriginalTerms.size}/${payload.originalTerms.size} no vídeo)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                payload.originalTerms.forEachIndexed { idx, term ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (term.included) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (term.included) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        val updatedTerms = payload.originalTerms.mapIndexed { i, item ->
                                            if (i == idx) item.copy(included = !item.included) else item
                                        }
                                        onUpdatePayload(payload.copy(originalTerms = updatedTerms))
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            if (term.originalText.isNotBlank()) append(term.originalText).append("  ")
                                            if (term.transliteration.isNotBlank()) append("(${term.transliteration})")
                                            if (term.strongCode.isNotBlank()) append(" · ${term.strongCode}")
                                        }.trim(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (term.included) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (term.termTitlePt.isNotBlank()) {
                                        Text(
                                            text = term.termTitlePt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = term.included,
                                    onCheckedChange = { checked ->
                                        val updatedTerms = payload.originalTerms.mapIndexed { i, item ->
                                            if (i == idx) item.copy(included = checked) else item
                                        }
                                        onUpdatePayload(payload.copy(originalTerms = updatedTerms))
                                    },
                                    modifier = Modifier.testTag("synthesis_term_toggle_$idx")
                                )
                            }

                            if (term.included) {
                                OutlinedTextField(
                                    value = term.meaningSummary,
                                    onValueChange = { nextMeaning ->
                                        val updatedTerms = payload.originalTerms.mapIndexed { i, item ->
                                            if (i == idx) item.copy(meaningSummary = nextMeaning.take(240)) else item
                                        }
                                        onUpdatePayload(payload.copy(originalTerms = updatedTerms))
                                    },
                                    label = { Text("Explicação na cena") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("synthesis_term_meaning_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Aplicação Prática (Cena de Encerramento)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        onUpdatePayload(payload.copy(includeApplication = !payload.includeApplication))
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cena de Aplicação Prática",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Encerra o vídeo com uma aplicação devocional ou homilética",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = payload.includeApplication,
                    onCheckedChange = { enabled ->
                        onUpdatePayload(payload.copy(includeApplication = enabled))
                    },
                    modifier = Modifier.testTag("synthesis_application_toggle")
                )
            }

            if (payload.includeApplication) {
                OutlinedTextField(
                    value = payload.applicationText,
                    onValueChange = { nextApp ->
                        onUpdatePayload(payload.copy(applicationText = nextApp.take(280)))
                    },
                    label = { Text("Texto da Aplicação Prática") },
                    placeholder = { Text("Ex.: Como aplicar esta verdade hoje...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("synthesis_application_input")
                )
            }
        }
    }
}


@Composable
fun PresetsSectionContent(
    customPhotoUri: Uri?,
    backgroundTheme: VerseImageBackgroundTheme,
    fontStyle: VerseImageFontStyle,
    textureStyle: VerseImageTextureStyle,
    textAlignment: VerseImageTextAlignment,
    frameStyle: VerseImageFrameStyle,
    quoteStyle: VerseImageQuoteStyle,
    referenceStyle: VerseImageReferenceStyle,
    ornamentStyle: VerseImageOrnamentStyle,
    savedStyles: List<SavedStudioStyle>,
    onSaveCurrentStyleClick: () -> Unit,
    onApplySavedStyle: (SavedStudioStyle) -> Unit,
    onDeleteSavedStyle: (SavedStudioStyle) -> Unit,
    onApplyPreset: (VerseImagePreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Meus Estilos (${savedStyles.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Combinações pessoais de tema, fonte e vídeo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalButton(
            onClick = onSaveCurrentStyleClick,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("save_custom_style_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.BookmarkAdd,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Salvar atual",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (savedStyles.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Toque em “Salvar atual” para guardar seu estilo favorito e aplicá-lo em 1 toque.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    } else {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(savedStyles, key = { it.id }) { style ->
                val resolvedTheme = VerseImageBackgroundTheme.fromName(style.themeName)
                val resolvedFont = VerseImageFontStyle.fromName(style.fontStyleName)
                val resolvedFrame = VerseImageFrameStyle.fromName(style.frameStyleName)
                val isStyleActive = customPhotoUri == null &&
                    backgroundTheme == resolvedTheme &&
                    fontStyle.name == style.fontStyleName &&
                    textureStyle.name == style.textureStyleName &&
                    frameStyle == resolvedFrame &&
                    textAlignment.name == style.textAlignmentName
                Surface(
                    onClick = { onApplySavedStyle(style) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isStyleActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isStyleActive) 1.25.dp else 0.75.dp,
                        color = if (isStyleActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }
                    ),
                    modifier = Modifier
                        .width(154.dp)
                        .testTag("saved_style_card_${style.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MiniStyleThumbnail(
                            theme = resolvedTheme,
                            fontStyle = resolvedFont,
                            frameStyle = resolvedFrame,
                            isEditorialLeft = style.textAlignmentName == VerseImageTextAlignment.EDITORIAL_LEFT.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp)
                                .height(54.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = style.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isStyleActive) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isStyleActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteSavedStyle(style) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("delete_saved_style_${style.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Excluir estilo ${style.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

    Text(
        text = "Modelos Prontos",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(VerseImagePreset.entries) { preset ->
            val isPresetActive = customPhotoUri == null &&
                backgroundTheme == preset.theme &&
                fontStyle == preset.fontStyle &&
                textureStyle == preset.textureStyle &&
                textAlignment == preset.textAlignment &&
                frameStyle == preset.frameStyle &&
                quoteStyle == preset.quoteStyle &&
                referenceStyle == preset.referenceStyle &&
                ornamentStyle == preset.ornamentStyle
            Surface(
                onClick = { onApplyPreset(preset) },
                shape = RoundedCornerShape(12.dp),
                color = if (isPresetActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isPresetActive) 1.25.dp else 0.75.dp,
                    color = if (isPresetActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    }
                ),
                modifier = Modifier
                    .width(106.dp)
                    .heightIn(min = 96.dp)
                    .testTag("image_preset_${preset.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniStyleThumbnail(
                        theme = preset.theme,
                        fontStyle = preset.fontStyle,
                        frameStyle = preset.frameStyle,
                        isEditorialLeft = preset.textAlignment == VerseImageTextAlignment.EDITORIAL_LEFT,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isPresetActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStyleThumbnail(
    theme: VerseImageBackgroundTheme,
    fontStyle: VerseImageFontStyle,
    frameStyle: VerseImageFrameStyle,
    isEditorialLeft: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = Color(theme.accentColor)
    val primary = Color(theme.primaryTextColor)
    val previewFamily = when (fontStyle) {
        VerseImageFontStyle.MODERN_SANS -> FontFamily.SansSerif
        VerseImageFontStyle.CALLIGRAPHIC -> FontFamily.Cursive
        else -> FontFamily.Serif
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(theme.bgStartColor),
                        Color(theme.bgEndColor)
                    )
                )
            )
            .border(
                width = if (frameStyle == VerseImageFrameStyle.NONE) 0.8.dp else 1.2.dp,
                color = if (frameStyle == VerseImageFrameStyle.NONE) {
                    accent.copy(alpha = 0.28f)
                } else {
                    accent.copy(alpha = 0.72f)
                },
                shape = RoundedCornerShape(8.dp)
            )
            .padding(5.dp),
        contentAlignment = if (isEditorialLeft) Alignment.CenterStart else Alignment.Center
    ) {
        if (frameStyle == VerseImageFrameStyle.DOUBLE || frameStyle == VerseImageFrameStyle.SACRED_ARCH) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
            )
        }
        Column(
            horizontalAlignment = if (isEditorialLeft) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = "Aa",
                fontFamily = previewFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = primary
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordMarkupSectionContent(
    words: List<String>,
    wordMarkups: Map<Int, WordMarkup>,
    selectedStyle: WordMarkupStyle,
    selectedColor: WordMarkupColor,
    selectedSizeScale: WordSizeScale,
    selectedBold: Boolean,
    isRangeSelectionMode: Boolean,
    rangeAnchorIndex: Int?,
    onSelectStyle: (WordMarkupStyle) -> Unit,
    onSelectColor: (WordMarkupColor) -> Unit,
    onSelectSizeScale: (WordSizeScale) -> Unit,
    onToggleBold: () -> Unit,
    onSetRangeSelectionMode: (Boolean) -> Unit,
    onSuggestSmartHighlights: () -> Unit,
    onClearMarkups: () -> Unit,
    onTapWord: (Int, WordMarkup?) -> Unit
) {
    Text(
        text = "1. Estilo visual da marcação:",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )

    val styles = listOf(
        WordMarkupStyle.CIRCLE to Icons.Rounded.RadioButtonUnchecked,
        WordMarkupStyle.UNDERLINE to Icons.Rounded.FormatUnderlined,
        WordMarkupStyle.DOUBLE_UNDERLINE to Icons.Rounded.LinearScale,
        WordMarkupStyle.HIGHLIGHT to Icons.Rounded.Highlight,
        WordMarkupStyle.SOFT_PILL to Icons.Rounded.RoundedCorner,
        WordMarkupStyle.TEXT_COLOR to Icons.Rounded.FormatColorText,
        WordMarkupStyle.NONE to Icons.Rounded.FormatSize
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        styles.forEach { (style, icon) ->
            val isSelected = selectedStyle == style
            Surface(
                onClick = { onSelectStyle(style) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 1.25.dp else 0.75.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("markup_style_${style.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Text(
        text = "2. Tamanho e ênfase da palavra:",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        WordSizeScale.entries.forEach { scaleOption ->
            val picked = selectedSizeScale == scaleOption
            FilterChip(
                selected = picked,
                onClick = { onSelectSizeScale(scaleOption) },
                label = {
                    Text(
                        text = scaleOption.label,
                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("word_size_${scaleOption.name.lowercase()}")
            )
        }
        FilterChip(
            selected = selectedBold,
            onClick = onToggleBold,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.FormatBold,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = "Negrito",
                    fontWeight = if (selectedBold) FontWeight.Bold else FontWeight.Normal
                )
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("word_bold_toggle")
        )
    }

    if (selectedStyle != WordMarkupStyle.NONE) {
        Text(
            text = "3. Cor da marcação:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(WordMarkupColor.entries) { colorOption ->
                val isPicked = selectedColor == colorOption
                val composeColor = Color(colorOption.colorInt)
                val isLightSwatch = colorOption == WordMarkupColor.PURE_WHITE ||
                    colorOption == WordMarkupColor.GOLD ||
                    colorOption == WordMarkupColor.CHAMPAGNE ||
                    colorOption == WordMarkupColor.OLIVE
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectColor(colorOption) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(composeColor)
                            .border(
                                width = if (isPicked) 2.5.dp else 1.dp,
                                color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPicked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Cor selecionada: ${colorOption.label}",
                                tint = if (isLightSwatch) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = colorOption.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Normal,
                        color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Modo de seleção nas palavras:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        if (wordMarkups.isNotEmpty()) {
            TextButton(
                onClick = onClearMarkups,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clear_word_markups_button")
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Limpar (${wordMarkups.size})", style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = !isRangeSelectionMode,
            onClick = { onSetRangeSelectionMode(false) },
            label = { Text("Palavra por palavra") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("word_mode_single_chip")
        )
        FilterChip(
            selected = isRangeSelectionMode,
            onClick = { onSetRangeSelectionMode(true) },
            label = { Text("Marcar trecho (início → fim)") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("word_mode_range_chip")
        )
        FilledTonalButton(
            onClick = onSuggestSmartHighlights,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("suggest_word_highlights_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Sugerir destaques",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (isRangeSelectionMode) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (rangeAnchorIndex == null) {
                    "Toque na primeira palavra do trecho e depois na última para marcar tudo junto."
                } else {
                    "Início em “${words.getOrNull(rangeAnchorIndex).orEmpty()}”. Agora toque na palavra final do trecho."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }

    val wordGroups = remember(words, wordMarkups) {
        val groups = mutableListOf<Pair<Pair<WordMarkupStyle, WordMarkupColor>?, List<IndexedValue<String>>>>()
        var i = 0
        while (i < words.size) {
            val firstMarkup = wordMarkups[i]
            val firstVisualKey = firstMarkup?.takeIf { it.style != WordMarkupStyle.NONE }
                ?.let { it.style to it.color }
            if (firstVisualKey == null) {
                groups.add(null to listOf(IndexedValue(i, words[i])))
                i++
            } else {
                val span = mutableListOf(IndexedValue(i, words[i]))
                var j = i + 1
                while (j < words.size) {
                    val nextKey = wordMarkups[j]?.takeIf { it.style != WordMarkupStyle.NONE }
                        ?.let { it.style to it.color }
                    if (nextKey == firstVisualKey) {
                        span.add(IndexedValue(j, words[j]))
                        j++
                    } else {
                        break
                    }
                }
                groups.add(firstVisualKey to span)
                i = j
            }
        }
        groups
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        wordGroups.forEach { (visualKey, groupItems) ->
            val markupColor = visualKey?.let { Color(it.second.colorInt) }
            val isAnyStyled = groupItems.any { wordMarkups[it.index] != null }
            val containsAnchor = rangeAnchorIndex != null && groupItems.any { it.index == rangeAnchorIndex }
            Surface(
                shape = when (visualKey?.first) {
                    WordMarkupStyle.CIRCLE, WordMarkupStyle.SOFT_PILL -> RoundedCornerShape(50)
                    else -> RoundedCornerShape(8.dp)
                },
                color = when (visualKey?.first) {
                    WordMarkupStyle.HIGHLIGHT -> markupColor?.copy(alpha = 0.28f) ?: MaterialTheme.colorScheme.surface
                    WordMarkupStyle.SOFT_PILL, WordMarkupStyle.CIRCLE -> markupColor?.copy(alpha = 0.14f) ?: MaterialTheme.colorScheme.surface
                    WordMarkupStyle.UNDERLINE, WordMarkupStyle.DOUBLE_UNDERLINE -> markupColor?.copy(alpha = 0.10f) ?: MaterialTheme.colorScheme.surface
                    WordMarkupStyle.TEXT_COLOR -> MaterialTheme.colorScheme.surface
                    WordMarkupStyle.NONE, null -> when {
                        containsAnchor -> MaterialTheme.colorScheme.secondaryContainer
                        isAnyStyled -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                },
                border = BorderStroke(
                    width = if (containsAnchor || visualKey != null || isAnyStyled) 1.8.dp else 1.dp,
                    color = when {
                        containsAnchor -> MaterialTheme.colorScheme.secondary
                        markupColor != null -> markupColor
                        isAnyStyled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    groupItems.forEachIndexed { inGroupIdx, indexedWord ->
                        val idx = indexedWord.index
                        val word = indexedWord.value
                        val existing = wordMarkups[idx]
                        val chipFontSize = when (existing?.sizeScale) {
                            WordSizeScale.LARGE -> 16.sp
                            WordSizeScale.XLARGE -> 18.sp
                            else -> 14.sp
                        }
                        Text(
                            text = if (inGroupIdx < groupItems.lastIndex) "$word " else word,
                            fontSize = chipFontSize,
                            fontWeight = if (existing?.isBold == true || rangeAnchorIndex == idx) FontWeight.Bold else FontWeight.Normal,
                            textDecoration = if (
                                existing?.style == WordMarkupStyle.HIGHLIGHT ||
                                existing?.style == WordMarkupStyle.UNDERLINE ||
                                existing?.style == WordMarkupStyle.DOUBLE_UNDERLINE
                            ) {
                                TextDecoration.Underline
                            } else {
                                TextDecoration.None
                            },
                            color = if (existing?.style == WordMarkupStyle.TEXT_COLOR && markupColor != null) {
                                markupColor
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onTapWord(idx, existing) }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("verse_word_chip_$idx")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypographySectionContent(
    fontStyle: VerseImageFontStyle,
    textScale: Float,
    lineSpacing: VerseImageLineSpacing,
    textAlignment: VerseImageTextAlignment,
    verticalPosition: VerseImageVerticalPosition,
    quoteStyle: VerseImageQuoteStyle,
    textShadowStyle: VerseImageTextShadowStyle,
    onSelectFontStyle: (VerseImageFontStyle) -> Unit,
    onChangeTextScale: (Float) -> Unit,
    onSelectLineSpacing: (VerseImageLineSpacing) -> Unit,
    onSelectTextAlignment: (VerseImageTextAlignment) -> Unit,
    onSelectVerticalPosition: (VerseImageVerticalPosition) -> Unit,
    onSelectQuoteStyle: (VerseImageQuoteStyle) -> Unit,
    onSelectTextShadowStyle: (VerseImageTextShadowStyle) -> Unit
) {
    Text(
        text = "Família Tipográfica",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageFontStyle.entries.forEach { fontOption ->
            FilterChip(
                selected = fontStyle == fontOption,
                onClick = { onSelectFontStyle(fontOption) },
                label = { Text(fontOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("font_style_${fontOption.name.lowercase()}")
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tamanho do texto do versículo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(textScale * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = textScale,
            onValueChange = onChangeTextScale,
            valueRange = 0.80f..1.25f,
            modifier = Modifier.testTag("verse_image_text_scale_slider")
        )
    }

    Text(
        text = "Espaçamento entre linhas",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageLineSpacing.entries.forEach { spacingOption ->
            FilterChip(
                selected = lineSpacing == spacingOption,
                onClick = { onSelectLineSpacing(spacingOption) },
                label = { Text(spacingOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("line_spacing_${spacingOption.name.lowercase()}")
            )
        }
    }

    Text(
        text = "Alinhamento & Posição Vertical",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageTextAlignment.entries.forEach { alignOption ->
            FilterChip(
                selected = textAlignment == alignOption,
                onClick = { onSelectTextAlignment(alignOption) },
                label = { Text(alignOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("text_align_${alignOption.name.lowercase()}")
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageVerticalPosition.entries.forEach { posOption ->
            FilterChip(
                selected = verticalPosition == posOption,
                onClick = { onSelectVerticalPosition(posOption) },
                label = { Text("Posição: ${posOption.label}") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vertical_pos_${posOption.name.lowercase()}")
            )
        }
    }

    Text(
        text = "Aspas Decorativas",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageQuoteStyle.entries.forEach { quoteOption ->
            FilterChip(
                selected = quoteStyle == quoteOption,
                onClick = { onSelectQuoteStyle(quoteOption) },
                label = { Text(quoteOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quote_style_${quoteOption.name.lowercase()}")
            )
        }
    }

    Text(
        text = "Sombra & Nitidez do Texto",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageTextShadowStyle.entries.forEach { shadowOption ->
            FilterChip(
                selected = textShadowStyle == shadowOption,
                onClick = { onSelectTextShadowStyle(shadowOption) },
                label = { Text(shadowOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("text_shadow_${shadowOption.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferenceAndOrnamentSectionContent(
    referenceStyle: VerseImageReferenceStyle,
    showTranslationCode: Boolean,
    ornamentStyle: VerseImageOrnamentStyle,
    onSelectReferenceStyle: (VerseImageReferenceStyle) -> Unit,
    onToggleShowTranslationCode: (Boolean) -> Unit,
    onSelectOrnamentStyle: (VerseImageOrnamentStyle) -> Unit
) {
    Text(
        text = "Estilo da Referência Bíblica",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageReferenceStyle.entries.forEach { refOption ->
            FilterChip(
                selected = referenceStyle == refOption,
                onClick = { onSelectReferenceStyle(refOption) },
                label = { Text(refOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reference_style_${refOption.name.lowercase()}")
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Mostrar sigla da tradução",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Exibe a versão bíblica ao lado da referência",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = showTranslationCode,
            onCheckedChange = onToggleShowTranslationCode,
            modifier = Modifier.testTag("show_translation_code_switch")
        )
    }

    Text(
        text = "Selo & Ornamento Discreto",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerseImageOrnamentStyle.entries.forEach { ornOption ->
            FilterChip(
                selected = ornamentStyle == ornOption,
                onClick = { onSelectOrnamentStyle(ornOption) },
                label = { Text(ornOption.label) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ornament_style_${ornOption.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackgroundAndFrameSectionContent(
    backgroundTheme: VerseImageBackgroundTheme,
    customPhotoUri: Uri?,
    dimOverlayAlpha: Float,
    textureStyle: VerseImageTextureStyle,
    frameStyle: VerseImageFrameStyle,
    onSelectTheme: (VerseImageBackgroundTheme) -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onClearCustomPhoto: () -> Unit,
    onChangeDimAlpha: (Float) -> Unit,
    onSelectTextureStyle: (VerseImageTextureStyle) -> Unit,
    onSelectFrameStyle: (VerseImageFrameStyle) -> Unit
) {
    Text(
        text = "Temas & Degradês (${VerseImageBackgroundTheme.entries.size})",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VerseImageBackgroundTheme.entries.forEach { themeOption ->
            val isSelected = customPhotoUri == null && backgroundTheme == themeOption
            Surface(
                onClick = { onSelectTheme(themeOption) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(themeOption.bgStartColor),
                                        Color(themeOption.bgEndColor)
                                    )
                                )
                            )
                            .border(1.dp, Color(themeOption.accentColor), CircleShape)
                    )
                    Text(
                        text = themeOption.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Text(
        text = "Foto da Galeria do Celular",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPickGalleryPhoto,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("pick_gallery_background_button")
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (customPhotoUri != null) "Trocar foto da galeria" else "Escolher foto da galeria")
        }

        if (customPhotoUri != null) {
            TextButton(
                onClick = onClearCustomPhoto,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Usar tema")
            }
        }
    }

    if (customPhotoUri != null) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Escurecimento da foto para leitura",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(dimOverlayAlpha * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = dimOverlayAlpha,
                onValueChange = onChangeDimAlpha,
                valueRange = 0.10f..0.85f
            )
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Text(
        text = "Textura & Luz Atmosférica (${VerseImageTextureStyle.entries.size})",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    TexturePreviewGrid(
        selectedTexture = textureStyle,
        theme = backgroundTheme,
        hasCustomPhoto = customPhotoUri != null,
        onSelectTexture = onSelectTextureStyle
    )

    Text(
        text = "Moldura Decorativa (${VerseImageFrameStyle.entries.size})",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    FramePreviewGrid(
        selectedFrame = frameStyle,
        theme = backgroundTheme,
        hasCustomPhoto = customPhotoUri != null,
        onSelectFrame = onSelectFrameStyle
    )
}

@Composable
fun FooterSectionContent(
    footerText: String,
    onFooterChange: (String) -> Unit
) {
    Text(
        text = "Assinatura, Igreja ou Frase Curta",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    OutlinedTextField(
        value = footerText,
        onValueChange = { onFooterChange(it.take(65)) },
        placeholder = { Text("Opcional: ex. @suaigreja ou uma frase curta") },
        singleLine = true,
        supportingText = {
            Text("${footerText.length}/65 caracteres · salvo automaticamente")
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verse_image_footer_input")
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "A assinatura discreta “EMET · BÍBLIA & EXEGESE” acompanha todas as imagens.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySealEditorSection(
    title: String = "Selo e Badge (Passaporte / Mini Esboço)",
    subtitle: String = "Edite o texto do selo para os vídeos e artes, ou remova completamente",
    categorySeal: MiniOutlineCategorySeal,
    customCategorySealText: String,
    onSelectCategorySeal: (MiniOutlineCategorySeal) -> Unit,
    onCustomCategorySealTextChange: (String) -> Unit,
    testTagPrefix: String = "category_seal"
) {
    val isSealActive = categorySeal != MiniOutlineCategorySeal.NONE || customCategorySealText.isNotBlank()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSealActive) {
                TextButton(
                    onClick = {
                        onSelectCategorySeal(MiniOutlineCategorySeal.NONE)
                        onCustomCategorySealTextChange("")
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_remove_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remover selo",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remover", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniOutlineCategorySeal.entries.forEach { seal ->
                val selected = if (seal == MiniOutlineCategorySeal.NONE) {
                    categorySeal == MiniOutlineCategorySeal.NONE && customCategorySealText.isBlank()
                } else {
                    categorySeal == seal && (customCategorySealText.isBlank() || customCategorySealText.equals(seal.badgeText, ignoreCase = true))
                }
                FilterChip(
                    selected = selected,
                    onClick = {
                        onSelectCategorySeal(seal)
                        if (seal == MiniOutlineCategorySeal.NONE) {
                            onCustomCategorySealTextChange("")
                        } else {
                            onCustomCategorySealTextChange(seal.badgeText)
                        }
                    },
                    label = {
                        Text(
                            text = if (seal == MiniOutlineCategorySeal.NONE) "Sem selo (Remover)" else seal.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_${seal.name.lowercase()}")
                )
            }
        }

        if (isSealActive) {
            OutlinedTextField(
                value = customCategorySealText,
                onValueChange = onCustomCategorySealTextChange,
                label = { Text("Texto do selo nos vídeos e artes") },
                placeholder = { Text(categorySeal.badgeText.ifBlank { "Ex: PASSAPORTE · MINI ESBOÇO" }) },
                singleLine = true,
                trailingIcon = {
                    if (customCategorySealText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                onCustomCategorySealTextChange("")
                                onSelectCategorySeal(MiniOutlineCategorySeal.NONE)
                            },
                            modifier = Modifier.testTag("${testTagPrefix}_clear_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpar texto do selo",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_text_input")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiniOutlineSectionContent(
    baseReferenceLabel: String,
    baseVerseText: String,
    canChangeBaseVerse: Boolean,
    showBaseVerseText: Boolean,
    categorySeal: MiniOutlineCategorySeal,
    passportStyleEnabled: Boolean,
    customCategorySealText: String = "",
    titleText: String,
    bodyText: String,
    onChangeBaseVerseClick: () -> Unit,
    onToggleShowBaseVerse: (Boolean) -> Unit,
    onSelectCategorySeal: (MiniOutlineCategorySeal) -> Unit,
    onCustomCategorySealTextChange: (String) -> Unit = {},
    onTogglePassportStyle: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onApplyTemplate: (MiniOutlineTemplate) -> Unit
) {
    var pendingTemplate by remember { mutableStateOf<MiniOutlineTemplate?>(null) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Versículo-Base",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = baseReferenceLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (canChangeBaseVerse) {
                    FilledTonalButton(
                        onClick = onChangeBaseVerseClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mini_outline_change_verse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Trocar versículo",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (baseVerseText.isNotBlank()) {
                Text(
                    text = "“$baseVerseText”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggleShowBaseVerse(!showBaseVerseText) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Exibir versículo completo na imagem",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (showBaseVerseText) {
                            "Referência + texto bíblico em destaque discreto"
                        } else {
                            "Apenas a referência bíblica ($baseReferenceLabel)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showBaseVerseText,
                    onCheckedChange = onToggleShowBaseVerse,
                    modifier = Modifier.testTag("mini_outline_show_base_verse_switch")
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Roteiros Prontos (1 toque)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MiniOutlineTemplate.entries) { tpl ->
                OutlinedButton(
                    onClick = {
                        if (titleText.isBlank() && bodyText.isBlank()) {
                            onApplyTemplate(tpl)
                        } else {
                            pendingTemplate = tpl
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mini_outline_template_${tpl.name.lowercase()}")
                ) {
                    Text(
                        text = tpl.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    pendingTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { pendingTemplate = null },
            title = { Text("Aplicar roteiro “${tpl.shortLabel}”?") },
            text = {
                Text("Isso substituirá o título e os tópicos digitados no momento por uma estrutura pronta editável.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyTemplate(tpl)
                        pendingTemplate = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Substituir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingTemplate = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Título do Mini Esboço (opcional)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = titleText,
            onValueChange = { onTitleChange(it.take(70)) },
            placeholder = { Text("Ex.: O Amor que Transforma") },
            singleLine = true,
            supportingText = { Text("${titleText.length}/70 caracteres") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_outline_title_input")
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Sua Mensagem, Frase ou Tópicos Curtos",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = bodyText,
            onValueChange = { onBodyChange(it.take(420)) },
            placeholder = {
                Text("Escreva sua reflexão livre ou use tópicos:\n• 1º Ponto\n• 2º Ponto\n• Aplicação")
            },
            minLines = 3,
            maxLines = 7,
            supportingText = {
                Text("${bodyText.length}/420 caracteres · quebras de linha preservadas na imagem")
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_outline_body_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val trimmedEnd = bodyText.trimEnd()
                    val next = if (trimmedEnd.isEmpty()) {
                        "• "
                    } else {
                        "$trimmedEnd\n• "
                    }
                    onBodyChange(next.take(420))
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mini_outline_add_bullet_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("• Novo tópico", style = MaterialTheme.typography.labelMedium)
            }

            if (bodyText.isNotEmpty() || titleText.isNotEmpty()) {
                TextButton(
                    onClick = {
                        onTitleChange("")
                        onBodyChange("")
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mini_outline_clear_body_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Limpar texto")
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onTogglePassportStyle(!passportStyleEnabled) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Estilo Passaporte (Numeração 01, 02 + Selo)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Adiciona selo de categoria e badges numerados nos tópicos",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = passportStyleEnabled,
            onCheckedChange = onTogglePassportStyle,
            modifier = Modifier.testTag("mini_outline_passport_style_switch")
        )
    }

    CategorySealEditorSection(
        title = "Selo de Categoria & Badge",
        subtitle = "Edite o texto do selo para o mini esboço ou remova completamente",
        categorySeal = categorySeal,
        customCategorySealText = customCategorySealText,
        onSelectCategorySeal = onSelectCategorySeal,
        onCustomCategorySealTextChange = onCustomCategorySealTextChange,
        testTagPrefix = "mini_outline_seal"
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoStudioSectionContent(
    contentMode: VerseImageContentMode,
    videoPace: VideoPaceMode,
    videoTransition: VideoTransitionStyle,
    videoQuality: VideoQualityTier,
    videoKenBurnsEnabled: Boolean,
    videoWordAnimation: VideoWordAnimationStyle,
    categorySeal: MiniOutlineCategorySeal,
    customCategorySealText: String = "",
    onSelectVideoPace: (VideoPaceMode) -> Unit,
    onSelectVideoTransition: (VideoTransitionStyle) -> Unit,
    onSelectVideoQuality: (VideoQualityTier) -> Unit,
    onToggleKenBurns: (Boolean) -> Unit,
    onSelectWordAnimation: (VideoWordAnimationStyle) -> Unit,
    onSelectCategorySeal: (MiniOutlineCategorySeal) -> Unit,
    onCustomCategorySealTextChange: (String) -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Ritmo das Cenas",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VideoPaceMode.entries.forEach { opt ->
                    val selected = videoPace == opt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectVideoPace(opt) },
                        label = {
                            Text(
                                text = opt.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_pace_${opt.name.lowercase()}")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Transição de Cena",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VideoTransitionStyle.entries.forEach { opt ->
                    val selected = videoTransition == opt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectVideoTransition(opt) },
                        label = {
                            Text(
                                text = opt.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_transition_${opt.name.lowercase()}")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Animação das Palavras",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Escolha como as palavras surgem ou ganham destaque na cena",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VideoWordAnimationStyle.entries.forEach { opt ->
                    val selected = videoWordAnimation == opt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectWordAnimation(opt) },
                        label = {
                            Text(
                                text = opt.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_word_anim_${opt.name.lowercase()}")
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggleKenBurns(!videoKenBurnsEnabled) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Movimento Suave no Fundo (Ken Burns)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Zoom e deriva sutil na arte mantendo a moldura nítida",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = videoKenBurnsEnabled,
                onCheckedChange = onToggleKenBurns,
                modifier = Modifier.testTag("video_ken_burns_switch")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Resolução de Exportação",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VideoQualityTier.entries.forEach { opt ->
                    val selected = videoQuality == opt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectVideoQuality(opt) },
                        label = {
                            Text(
                                text = opt.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_quality_${opt.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        CategorySealEditorSection(
            title = "Selo do Vídeo (Passaporte / Mini Esboço)",
            subtitle = "Edite o texto de abertura no vídeo ou remova para exibir sem selo",
            categorySeal = categorySeal,
            customCategorySealText = customCategorySealText,
            onSelectCategorySeal = onSelectCategorySeal,
            onCustomCategorySealTextChange = onCustomCategorySealTextChange,
            testTagPrefix = "video_seal"
        )
    }
}


