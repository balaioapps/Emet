package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyResetSelection

data class StudyResetSummaryCounts(
    val completedChaptersCount: Int = 0,
    val completedPlanDaysCount: Int = 0,
    val devotionalReadCount: Int = 0,
    val historyCount: Int = 0,
    val notesCount: Int = 0,
    val highlightsCount: Int = 0,
    val bookmarksCount: Int = 0,
    val outlinesCount: Int = 0,
    val seriesCount: Int = 0,
    val scheduleCount: Int = 0
)

@Composable
fun ResetProgressAndDataSettingsCard(
    counts: StudyResetSummaryCounts,
    onOpenResetDialog: (StudyResetSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("settings_reset_center_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reiniciar Progresso & Dados",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Zere leitura da Bíblia, planos, devocional, histórico ou todo o caderno. Bíblias, léxicos, comentários e IA offline são mantidos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    text = "${counts.completedChaptersCount} cap. lidos · ${counts.completedPlanDaysCount} dias de planos · ${counts.devotionalReadCount} devocionais · ${counts.notesCount} notas · ${counts.outlinesCount} esboços",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onOpenResetDialog(StudyResetSelection.progressOnly()) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_open_reset_progress_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Reiniciar Progresso",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { onOpenResetDialog(StudyResetSelection.all()) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_open_reset_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Resetar Tudo",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResetProgressAndDataDialog(
    initialSelection: StudyResetSelection,
    counts: StudyResetSummaryCounts,
    onConfirmReset: (StudyResetSelection) -> Unit,
    onDismiss: () -> Unit
) {
    var selection by remember(initialSelection) { mutableStateOf(initialSelection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (selection.hasDestructiveStudyContent) Icons.Rounded.WarningAmber else Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = if (selection.hasDestructiveStudyContent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Reiniciar Progresso & Dados",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Escolha exatamente o que deseja zerar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selection == StudyResetSelection.progressOnly(),
                        onClick = { selection = StudyResetSelection.progressOnly() },
                        label = { Text("Só Progresso") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_preset_progress_only")
                    )
                    FilterChip(
                        selected = selection.isAllSelected,
                        onClick = { selection = StudyResetSelection.all() },
                        label = { Text("Selecionar Tudo") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_preset_select_all")
                    )
                }

                Text(
                    text = "PROGRESSO & HISTÓRICO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetBibleProgress,
                    title = "Progresso de leitura da Bíblia",
                    subtitle = "Zera ${counts.completedChaptersCount} capítulo(s) lido(s), sequência e meta diária",
                    isDestructive = false,
                    onToggle = { selection = selection.copy(resetBibleProgress = !selection.resetBibleProgress) },
                    testTag = "reset_option_bible_progress"
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetReadingPlans,
                    title = "Todos os planos de leitura",
                    subtitle = "Reinicia todos os planos para o Dia 1 (${counts.completedPlanDaysCount} dia(s) concluído(s))",
                    isDestructive = false,
                    onToggle = { selection = selection.copy(resetReadingPlans = !selection.resetReadingPlans) },
                    testTag = "reset_option_reading_plans"
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetDevotionalProgress,
                    title = "Devocionais (Manhã e Vigília)",
                    subtitle = "Limpa ${counts.devotionalReadCount} registro(s) de devocionais lidos",
                    isDestructive = false,
                    onToggle = { selection = selection.copy(resetDevotionalProgress = !selection.resetDevotionalProgress) },
                    testTag = "reset_option_devotional"
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetHistoryAndRecents,
                    title = "Histórico de passagens e Strong",
                    subtitle = "Limpa ${counts.historyCount} passagem(ns) recente(s) e conversa do assistente",
                    isDestructive = false,
                    onToggle = { selection = selection.copy(resetHistoryAndRecents = !selection.resetHistoryAndRecents) },
                    testTag = "reset_option_history"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "CADERNO, PÚLPITO & AJUSTES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetNotesAndHighlights,
                    title = "Notas, destaques e favoritos",
                    subtitle = "Apaga ${counts.notesCount} nota(s), ${counts.highlightsCount} destaque(s) e ${counts.bookmarksCount} favorito(s)",
                    isDestructive = true,
                    onToggle = { selection = selection.copy(resetNotesAndHighlights = !selection.resetNotesAndHighlights) },
                    testTag = "reset_option_notes_highlights"
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetOutlinesAndSchedule,
                    title = "Esboços, séries e agenda",
                    subtitle = "Apaga ${counts.outlinesCount} esboço(s), ${counts.seriesCount} série(s) e ${counts.scheduleCount} agenda(s)",
                    isDestructive = true,
                    onToggle = { selection = selection.copy(resetOutlinesAndSchedule = !selection.resetOutlinesAndSchedule) },
                    testTag = "reset_option_outlines_schedule"
                )

                ResetOptionCheckboxRow(
                    checked = selection.resetFavoritesAndPreferences,
                    title = "Preferências, tema e lembretes",
                    subtitle = "Restaura visual padrão, Strongs favoritos, nome e desativa notificações",
                    isDestructive = true,
                    onToggle = { selection = selection.copy(resetFavoritesAndPreferences = !selection.resetFavoritesAndPreferences) },
                    testTag = "reset_option_preferences"
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selection.hasDestructiveStudyContent) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (selection.hasDestructiveStudyContent) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (selection.hasDestructiveStudyContent) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (selection.hasDestructiveStudyContent) {
                                "Atenção: notas, destaques, esboços ou favoritos selecionados serão apagados permanentemente. Bíblias, léxicos, comentários e modelos offline continuam instalados."
                            } else {
                                "Suas anotações, destaques, esboços, Bíblias e comentários instalados não serão afetados."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selection.hasDestructiveStudyContent) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReset(selection) },
                enabled = selection.hasAnySelection,
                colors = if (selection.hasDestructiveStudyContent) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_study_reset_button")
            ) {
                Text(if (selection.isAllSelected) "Resetar Tudo" else "Reiniciar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_study_reset_button")
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun ResetOptionCheckboxRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    isDestructive: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val activeColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val containerColor = when {
        checked && isDestructive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        checked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (checked) 1.dp else 0.5.dp,
            color = if (checked) activeColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = activeColor
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (checked && isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
