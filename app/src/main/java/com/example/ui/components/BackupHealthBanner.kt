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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DAY_MS = 86_400_000L
private const val REMINDER_AGE_DAYS = 14L
private const val REMINDER_NEW_ITEMS_THRESHOLD = 8
private const val REMINDER_SNOOZE_DAYS = 7L
private const val MIN_ITEMS_FOR_REMINDER = 3

fun shouldShowBackupReminder(
    lastFullBackupEpochMs: Long,
    lastFullBackupItemCount: Int,
    backupReminderDismissedAtMs: Long,
    currentStudyItemCount: Int,
    nowMs: Long = System.currentTimeMillis()
): Boolean {
    if (currentStudyItemCount < MIN_ITEMS_FOR_REMINDER) return false
    if (backupReminderDismissedAtMs > 0L && (nowMs - backupReminderDismissedAtMs) < REMINDER_SNOOZE_DAYS * DAY_MS) {
        return false
    }
    if (lastFullBackupEpochMs <= 0L) return true
    val daysSince = ((nowMs - lastFullBackupEpochMs) / DAY_MS).coerceAtLeast(0L)
    val newItems = (currentStudyItemCount - lastFullBackupItemCount).coerceAtLeast(0)
    return daysSince >= REMINDER_AGE_DAYS || newItems >= REMINDER_NEW_ITEMS_THRESHOLD
}

@Composable
fun BackupStatusStrip(
    lastFullBackupEpochMs: Long,
    lastFullBackupItemCount: Int,
    currentStudyItemCount: Int,
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val hasBackup = lastFullBackupEpochMs > 0L
    val daysSince = if (hasBackup) ((nowMs - lastFullBackupEpochMs) / DAY_MS).coerceAtLeast(0L) else -1L
    val newItems = if (hasBackup) (currentStudyItemCount - lastFullBackupItemCount).coerceAtLeast(0) else currentStudyItemCount
    val needsAttention = !hasBackup || daysSince >= REMINDER_AGE_DAYS || newItems >= REMINDER_NEW_ITEMS_THRESHOLD

    val containerColor = when {
        !hasBackup -> MaterialTheme.colorScheme.surfaceContainerHigh
        needsAttention -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
    }
    val contentTint = when {
        !hasBackup -> MaterialTheme.colorScheme.onSurfaceVariant
        needsAttention -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    val icon = when {
        !hasBackup -> Icons.Rounded.Info
        needsAttention -> Icons.Rounded.Schedule
        else -> Icons.Rounded.CheckCircle
    }

    val statusText = if (!hasBackup) {
        "Nenhum backup completo salvo ainda neste aparelho."
    } else {
        val ptBr = Locale("pt", "BR")
        val timeFmt = SimpleDateFormat("HH:mm", ptBr).format(Date(lastFullBackupEpochMs))
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", ptBr).format(Date(lastFullBackupEpochMs))
        val agePart = when (daysSince) {
            0L -> "hoje às $timeFmt"
            1L -> "ontem ($dateFmt)"
            else -> "há $daysSince dias ($dateFmt)"
        }
        val deltaPart = if (newItems > 0) {
            val plural = if (newItems == 1) "novo item" else "novos itens"
            " · +$newItems $plural desde então"
        } else {
            " · tudo atualizado"
        }
        "Último backup: $agePart$deltaPart"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("full_vault_backup_status_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun BackupGentleReminderBanner(
    lastFullBackupEpochMs: Long,
    lastFullBackupItemCount: Int,
    currentStudyItemCount: Int,
    onBackupNow: () -> Unit,
    onDismissReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val hasBackup = lastFullBackupEpochMs > 0L
    val daysSince = if (hasBackup) ((nowMs - lastFullBackupEpochMs) / DAY_MS).coerceAtLeast(0L) else 0L
    val newItems = if (hasBackup) (currentStudyItemCount - lastFullBackupItemCount).coerceAtLeast(0) else currentStudyItemCount

    val title = if (!hasBackup) {
        "Proteja seus estudos com um backup"
    } else {
        "Que tal atualizar seu backup?"
    }

    val body = if (!hasBackup) {
        "Você já acumulou $currentStudyItemCount itens entre esboços, notas, destaques e favoritos. Salve uma cópia completa (.json) para nunca perder nada."
    } else {
        val parts = buildList {
            if (daysSince >= REMINDER_AGE_DAYS) add("último backup há $daysSince dias")
            if (newItems > 0) add("+$newItems ${if (newItems == 1) "novo item" else "novos itens"} desde então")
        }.joinToString(" · ")
        "Seu acervo cresceu ($parts). Salve uma cópia atualizada em 1 toque."
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("backup_gentle_reminder_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismissReminder,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("backup_reminder_dismiss_button")
                ) {
                    Text("Depois")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onBackupNow,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("backup_reminder_action_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Backup,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Fazer backup")
                }
            }
        }
    }
}
