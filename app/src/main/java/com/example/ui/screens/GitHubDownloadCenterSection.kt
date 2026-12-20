package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.BibleTranslation
import com.example.data.model.DatabaseStats
import com.example.domain.GitHubCatalogCategory
import com.example.domain.GitHubCatalogItem
import com.example.domain.GitHubLibraryDownloader
import com.example.domain.ImportOutcome
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.viewmodel.LibraryDownloadUiState

internal fun isLibraryItemInstalled(
    item: GitHubCatalogItem,
    verseCountById: Map<String, Int>,
    installedCommentarySources: Set<String>,
    stats: DatabaseStats,
    completedStudyItemIds: Set<String>
): Boolean {
    val normId = item.id.uppercase()
    if (normId in com.example.domain.BundledPortugueseStudyInstaller.getBundledCompletedStudyIds()) {
        return true
    }
    return when (item.category) {
        GitHubCatalogCategory.PT_BIBLES -> {
            (verseCountById[normId] ?: 0) >= item.completeVerseThreshold ||
                normId in completedStudyItemIds
        }
        GitHubCatalogCategory.ORIGINALS -> {
            (verseCountById[normId] ?: 0) >= 500 ||
                stats.interlinearWordCount >= 50_000 ||
                item.id in completedStudyItemIds
        }
        GitHubCatalogCategory.COMMENTARIES -> {
            val label = item.commentarySourceLabel ?: return false
            label in installedCommentarySources || item.id in completedStudyItemIds
        }
        GitHubCatalogCategory.LEXICONS_XREFS -> {
            when (item.id) {
                "LEX_HEB_FULL" -> stats.strongHebrewCount >= 7_000
                "LEX_GRK_FULL" -> stats.strongGreekCount >= 5_000
                "TSK_XREF_FULL" -> stats.crossRefCount >= 1_500 || item.id in completedStudyItemIds
                else -> item.id in completedStudyItemIds
            }
        }
    }
}

@Composable
fun LibraryDownloadCenterCard(
    translations: List<BibleTranslation>,
    stats: DatabaseStats,
    installedCommentarySources: Set<String>,
    completedStudyItemIds: Set<String>,
    downloadState: LibraryDownloadUiState,
    isImportingLocal: Boolean,
    importProgressText: String,
    lastImportOutcome: ImportOutcome?,
    onDownloadCatalogItem: (GitHubCatalogItem) -> Unit,
    onDownloadAllStudiesPack: () -> Unit,
    onActivateTranslation: (String) -> Unit,
    onLaunchLocalFileImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(GitHubCatalogCategory.PT_BIBLES) }
    val verseCountById = remember(translations) {
        translations.associate { it.id.uppercase() to it.verseCount }
    }
    val studiesPackRemaining = remember(verseCountById, installedCommentarySources, stats, completedStudyItemIds) {
        GitHubLibraryDownloader.officialCatalog.count { item ->
            item.isInStudiesPack && !isLibraryItemInstalled(
                item = item,
                verseCountById = verseCountById,
                installedCommentarySources = installedCommentarySources,
                stats = stats,
                completedStudyItemIds = completedStudyItemIds
            )
        }
    }
    val busy = downloadState.isDownloading || isImportingLocal

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Biblioteca & Estudos Adicionais",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "As traduções em português, originais, interlinear, léxico Strong, TSK e notas de estudo já fazem parte do acervo. Adicione comentários ou importe arquivos locais.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Active download progress banner
                if (downloadState.isDownloading || isImportingLocal) {
                    LibraryDownloadProgressBanner(
                        downloadState = downloadState,
                        fallbackProgressText = importProgressText
                    )
                }

                if (studiesPackRemaining == 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Acervo Principal Disponível",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "10 traduções em português, textos originais, interlinear (66 livros), léxico Strong, referências TSK e notas de estudo disponíveis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onDownloadAllStudiesPack,
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("download_all_studies_pack_button")
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Baixar Estudos Extras ($studiesPackRemaining módulos)",
                            maxLines = 2
                        )
                    }
                }

                // Category tabs (4 scrollable categories)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GitHubCatalogCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("library_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                // Catalog items
                val filteredItems = remember(selectedCategory) {
                    GitHubLibraryDownloader.officialCatalog.filter { it.category == selectedCategory }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredItems.forEach { item ->
                        val isInstalled = isLibraryItemInstalled(
                            item = item,
                            verseCountById = verseCountById,
                            installedCommentarySources = installedCommentarySources,
                            stats = stats,
                            completedStudyItemIds = completedStudyItemIds
                        )
                        val isDownloadingThis = downloadState.isDownloading && downloadState.activeItemId == item.id
                        val canOpenReader = item.category == GitHubCatalogCategory.PT_BIBLES ||
                            item.category == GitHubCatalogCategory.ORIGINALS

                        CatalogDownloadRow(
                            item = item,
                            isInstalled = isInstalled,
                            isDownloadingThis = isDownloadingThis,
                            busy = busy,
                            canOpenReader = canOpenReader,
                            onDownload = { onDownloadCatalogItem(item) },
                            onOpen = { onActivateTranslation(item.id) }
                        )
                    }
                }

                // Outcome feedback banner
                lastImportOutcome?.let { outcome ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (outcome.success) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (outcome.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (outcome.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(outcome.title, style = MaterialTheme.typography.labelLarge)
                                Text(outcome.details, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Optional local file import
                OutlinedButton(
                    onClick = onLaunchLocalFileImport,
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("import_local_db_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar base completa local (SQLite / JSON / ZIP)")
                }
            }
        }
    }
}

@Composable
internal fun LibraryDownloadProgressBanner(
    downloadState: LibraryDownloadUiState,
    fallbackProgressText: String = ""
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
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
                Text(
                    text = downloadState.queueLabel.ifBlank { "Download em andamento" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                downloadState.progressFraction?.let { frac ->
                    Text(
                        text = "${(frac * 100).toInt().coerceIn(0, 100)}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = downloadState.statusText.ifBlank { fallbackProgressText.ifBlank { "Processando..." } },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            val frac = downloadState.progressFraction
            if (frac != null) {
                LinearProgressIndicator(
                    progress = { frac.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun CatalogDownloadRow(
    item: GitHubCatalogItem,
    isInstalled: Boolean,
    isDownloadingThis: Boolean,
    busy: Boolean,
    canOpenReader: Boolean,
    onDownload: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            0.75.dp,
            if (isInstalled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.shortName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    val isBundled = item.id.uppercase() in com.example.domain.BundledPortugueseStudyInstaller.getBundledCompletedStudyIds()
                    Text(
                        text = if (isBundled) "Incluído" else item.approxSizeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBundled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isInstalled) {
                if (canOpenReader) {
                    OutlinedButton(
                        onClick = onOpen,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("library_open_${item.id}")
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ler")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Instalado",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = onDownload,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("library_download_${item.id}")
                ) {
                    if (isDownloadingThis) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baixar")
                    }
                }
            }
        }
    }
}
