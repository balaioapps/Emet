package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ReadingPlanScheduleHelper
import com.example.ui.theme.EditorialSerifFamily

/**
 * Displays the active plan's calendar span (start date + projected completion date)
 * and overall pacing status right below the progress bar.
 */
@Composable
fun ReadingPlanScheduleInfoRow(
    summary: ReadingPlanScheduleHelper.PlanScheduleSummary,
    modifier: Modifier = Modifier
) {
    val startText = ReadingPlanScheduleHelper.formatShortDate(summary.startDayIndex)
    val endText = ReadingPlanScheduleHelper.formatFullDate(summary.projectedEndDayIndex)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = "Início: $startText · Término previsto: $endText",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Encouraging catch-up banner displayed inside the active Reading Plan card when
 * one or more pending days are overdue — or a subtle alignment banner when the
 * user is ahead of schedule.
 */
@Composable
fun ReadingPlanCatchUpBanner(
    summary: ReadingPlanScheduleHelper.PlanScheduleSummary,
    completedDaysCount: Int,
    onCatchUpToday: () -> Unit,
    onOpenRescheduleOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextPending = summary.nextPendingDay ?: return

    if (summary.overdueCount > 0) {
        val overdueLabel = if (summary.overdueCount == 1) {
            "1 dia atrasado no cronograma"
        } else {
            "${summary.overdueCount} dias atrasados no cronograma"
        }
        val preserveCopy = if (completedDaysCount > 0) {
            val doneLabel = if (completedDaysCount == 1) "1 dia já concluído" else "$completedDaysCount dias já concluídos"
            "Reajuste as datas a partir de hoje sem perder $doneLabel."
        } else {
            "Traga o Dia ${nextPending.dayNumber} para hoje e continue no seu ritmo."
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("reading_plan_catch_up_banner")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = overdueLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = preserveCopy,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCatchUpToday,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reading_plan_catch_up_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Colocar em dia", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenRescheduleOptions,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reading_plan_reschedule_more_button")
                    ) {
                        Text("Opções", maxLines = 1)
                    }
                }
            }
        }
    } else if (summary.isAheadOfSchedule && summary.nextPendingScheduledDayIndex != null) {
        val nextDateText = ReadingPlanScheduleHelper.formatShortDate(summary.nextPendingScheduledDayIndex)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("reading_plan_ahead_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Adiantado! Dia ${nextPending.dayNumber} previsto para $nextDateText.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onCatchUpToday,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reading_plan_bring_to_today_button")
                ) {
                    Text("Trazer p/ hoje", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Compact date pill shown on the Next Reading card and on each day row in the checklist.
 */
@Composable
fun ReadingPlanDayDateBadge(
    scheduledDayIndex: Long,
    todayDayIndex: Long,
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    val label = ReadingPlanScheduleHelper.formatDayScheduleBadge(
        scheduledDayIndex = scheduledDayIndex,
        todayDayIndex = todayDayIndex,
        isCompleted = isCompleted
    )
    val isOverdue = !isCompleted && scheduledDayIndex < todayDayIndex
    val isToday = !isCompleted && scheduledDayIndex == todayDayIndex

    val containerColor = when {
        isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        isOverdue -> MaterialTheme.colorScheme.tertiaryContainer
        isToday -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = when {
        isCompleted -> MaterialTheme.colorScheme.onSecondaryContainer
        isOverdue -> MaterialTheme.colorScheme.onTertiaryContainer
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isOverdue || isToday) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Dialog giving the user full control over rescheduling dates of the active reading plan
 * (align next pending day to Today or Tomorrow) without losing any completed days.
 */
@Composable
fun RescheduleReadingPlanDialog(
    planTitle: String,
    totalDays: Int,
    completedDaysCount: Int,
    summary: ReadingPlanScheduleHelper.PlanScheduleSummary,
    onRescheduleToday: () -> Unit,
    onRescheduleTomorrow: () -> Unit,
    onDismiss: () -> Unit
) {
    val nextPending = summary.nextPendingDay
    val todayIndex = summary.todayDayIndex
    val newEndIfToday = if (nextPending != null) {
        val newStart = ReadingPlanScheduleHelper.computeStartDayIndexForTargetDay(nextPending.dayNumber, todayIndex)
        ReadingPlanScheduleHelper.formatFullDate(
            ReadingPlanScheduleHelper.scheduledDayIndexFor(newStart, totalDays.coerceAtLeast(1))
        )
    } else {
        ReadingPlanScheduleHelper.formatFullDate(summary.projectedEndDayIndex)
    }
    val newEndIfTomorrow = if (nextPending != null) {
        val newStart = ReadingPlanScheduleHelper.computeStartDayIndexForTargetDay(nextPending.dayNumber, todayIndex + 1L)
        ReadingPlanScheduleHelper.formatFullDate(
            ReadingPlanScheduleHelper.scheduledDayIndexFor(newStart, totalDays.coerceAtLeast(1))
        )
    } else {
        ReadingPlanScheduleHelper.formatFullDate(summary.projectedEndDayIndex)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EventRepeat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Reajustar datas do plano",
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (nextPending != null) {
                        "Ajuste o cronograma de \"$planTitle\" mantendo intactos os $completedDaysCount dias que você já concluiu."
                    } else {
                        "Todos os dias de \"$planTitle\" já foram concluídos."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (nextPending != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Próxima leitura: Dia ${nextPending.dayNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = if (summary.overdueCount > 0) {
                                    "Situação atual: ${summary.overdueCount} dia(s) atrasado(s)."
                                } else if (summary.isAlignedToToday) {
                                    "Situação atual: em dia (prevista para hoje)."
                                } else {
                                    "Prevista para ${summary.nextPendingScheduledDayIndex?.let { ReadingPlanScheduleHelper.formatShortDate(it) } ?: "hoje"}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onRescheduleToday,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dialog_reschedule_today_button")
                    ) {
                        Text("Colocar em dia (Dia ${nextPending.dayNumber} = Hoje)")
                    }
                    Text(
                        text = "Novo término previsto: $newEndIfToday",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onRescheduleTomorrow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dialog_reschedule_tomorrow_button")
                    ) {
                        Text("Retomar amanhã (Dia ${nextPending.dayNumber} = Amanhã)")
                    }
                    Text(
                        text = "Novo término previsto: $newEndIfTomorrow",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dialog_reschedule_cancel_button")
            ) {
                Text("Fechar")
            }
        }
    )
}
