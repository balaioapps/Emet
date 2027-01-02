package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BibleBook
import com.example.data.model.BibleVerse
import com.example.data.model.OutlineWithTopics
import com.example.data.model.StrongEntry
import com.example.data.repository.EmetRepository
import com.example.domain.ExegeticalFormatter
import com.example.domain.StrongFamilyCatalog
import com.example.domain.StrongFilterEngine
import com.example.domain.StrongPosFilter
import com.example.domain.TheologicalAndTskCatalog
import com.example.domain.TheologicalDictionaryEntry
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import com.example.ui.viewmodel.LexiconSearchState
import com.example.ui.viewmodel.ReferenceTab
import java.text.Normalizer
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LexiconScreen(
    searchState: LexiconSearchState,
    activeTranslationName: String,
    allEntriesFallback: List<StrongEntry>,
    books: List<BibleBook>,
    favoriteStrongCodes: Set<String> = emptySet(),
    recentStrongCodes: List<String> = emptyList(),
    recentSearchQueries: List<String> = emptyList(),
    onRecordRecentQuery: (String) -> Unit = {},
    onClearRecentQueries: () -> Unit = {},
    outlines: List<OutlineWithTopics> = emptyList(),
    onSelectTab: (ReferenceTab) -> Unit,
    onQueryChange: (String) -> Unit,
    onTestamentFilterChange: (String) -> Unit,
    onDivisionFilterChange: (String) -> Unit = {},
    onBookFilterChange: (Int?) -> Unit = {},
    onToggleIgnorePunctuation: () -> Unit,
    onLanguageFilterChange: (String) -> Unit,
    onToggleOnlyFavoriteStrongs: () -> Unit = {},
    onPosFilterChange: (String) -> Unit = {},
    onToggleOnlyTheologicalStrongs: () -> Unit = {},
    onToggleOnlyDetailedStrongs: () -> Unit = {},
    onToggleDeduplicateStrongCodes: () -> Unit = {},
    onClearStrongFilters: () -> Unit = {},
    onToggleFavoriteStrong: (String) -> Unit = {},
    onTheologicalCategoryChange: (String) -> Unit = {},
    onSelectStrong: (String) -> Unit,
    onJumpToVerse: (Int, Int, Int?) -> Unit,
    onSendVerseToOutline: ((Long, BibleVerse) -> Unit)? = null,
    onOpenStrongComparison: () -> Unit = {},
    onOpenStrongComparisonPair: ((String, String) -> Unit)? = null,
    onSendDictionaryEntryToOutline: ((Long, TheologicalDictionaryEntry) -> Unit)? = null,
    onCreateVideoFromDictionaryEntry: ((TheologicalDictionaryEntry) -> Unit)? = null,
    assistantMessages: List<com.example.domain.AssistantMessage> = emptyList(),
    assistantBusy: Boolean = false,
    assistantContext: com.example.domain.AssistantConversationContext = com.example.domain.AssistantConversationContext(),
    assistantSavedSessions: List<com.example.data.repository.SavedAssistantSession> = emptyList(),
    activeAssistantSessionId: String? = null,
    assistantModelStatus: com.example.domain.AssistantModelStatus = com.example.domain.AssistantModelStatus.UNINITIALIZED,
    graniteModelState: com.example.domain.GraniteModelDownloadState = com.example.domain.GraniteModelDownloadState(),
    graniteIndexProgress: Float = 0f,
    onDownloadGraniteModel: (Boolean) -> Unit = { _ -> },
    onPauseGraniteDownload: () -> Unit = {},
    onDismissGraniteMeteredWarning: () -> Unit = {},
    onDiscardGranitePartialDownload: () -> Unit = {},
    onUninstallGraniteModel: () -> Unit = {},
    onAskAssistant: (String) -> Unit = {},
    onClearAssistant: () -> Unit = {},
    onSelectAssistantSession: (String) -> Unit = {},
    onDeleteAssistantSession: (String) -> Unit = {},
    onClearAllAssistantHistory: () -> Unit = {},
    onClearAssistantContext: () -> Unit = {},
    onConvertAssistantToOutline: (String, com.example.domain.AssistantAnswerPayload) -> Unit = { _, _ -> },
    onBuildAssistantNoteDraft: (String, com.example.domain.AssistantAnswerPayload) -> com.example.domain.AssistantNoteDraft = { q, a ->
        com.example.domain.AssistantOutlineConverter.buildNoteDraftFromAnswer(q, a)
    },
    onSaveAssistantAsNote: (title: String, folder: String, tags: String, bookId: Int, chapter: Int, verse: Int, contentRich: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onSaveAssistantPdf: (String, com.example.domain.AssistantAnswerPayload) -> Unit = { _, _ -> },
    onShareAssistantPdf: (String, com.example.domain.AssistantAnswerPayload) -> Unit = { _, _ -> },
    onCompareVerseFromAssistant: (Int, Int) -> Unit = { _, _ -> },
    onAssistantCopied: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showBookFilterDialog by remember { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var verseIdForOutlinePicker by remember { mutableStateOf<Long?>(null) }
    var pendingDictEntryForOutline by remember { mutableStateOf<TheologicalDictionaryEntry?>(null) }

    BackHandler(enabled = filtersExpanded || searchState.query.isNotEmpty() || searchState.activeTab != ReferenceTab.VERSES) {
        when {
            filtersExpanded -> filtersExpanded = false
            searchState.query.isNotEmpty() -> onQueryChange("")
            else -> onSelectTab(ReferenceTab.VERSES)
        }
    }

    val booksById = remember(books) { books.associateBy { it.id } }

    val strongItems = remember(
        searchState.query,
        searchState.strongResults,
        searchState.languageFilter,
        searchState.onlyFavoriteStrongs,
        searchState.posFilter,
        searchState.onlyTheological,
        searchState.onlyDetailed,
        searchState.deduplicateCodes,
        allEntriesFallback,
        favoriteStrongCodes
    ) {
        val hasStrongConstraint = searchState.query.isNotBlank() ||
            searchState.onlyFavoriteStrongs ||
            searchState.posFilter != StrongPosFilter.ALL.id ||
            searchState.onlyTheological ||
            searchState.onlyDetailed ||
            !searchState.deduplicateCodes
        if (!hasStrongConstraint && searchState.strongResults.isEmpty()) {
            StrongFilterEngine.applyFilters(
                entries = allEntriesFallback,
                query = "",
                languageFilter = searchState.languageFilter,
                onlyFavorites = false,
                favoriteCodes = favoriteStrongCodes,
                posFilter = StrongPosFilter.ALL.id,
                onlyTheological = false,
                onlyDetailed = false,
                deduplicateCodes = true
            )
        } else {
            searchState.strongResults
        }
    }

    val theologicalEntries = remember(searchState.query, searchState.theologicalCategoryFilter, searchState.theologicalResults) {
        if (searchState.theologicalResults.isNotEmpty() || searchState.query.isNotBlank()) {
            searchState.theologicalResults
        } else {
            TheologicalAndTskCatalog.searchDictionary("", searchState.theologicalCategoryFilter)
        }
    }

    if (showBookFilterDialog) {
        BookSearchFilterDialog(
            books = books,
            selectedBookId = searchState.bookFilterId,
            onSelectBook = { bookId ->
                onBookFilterChange(bookId)
                showBookFilterDialog = false
            },
            onDismiss = { showBookFilterDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Consulta Exegética",
                    fontFamily = EditorialSerifFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (searchState.activeTab != ReferenceTab.ASSISTANT) {
                OutlinedTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            when (searchState.activeTab) {
                                ReferenceTab.VERSES -> "Buscar palavra ou frase em $activeTranslationName..."
                                ReferenceTab.LEXICONS -> "Buscar Strong (H2617, G25 + G4102), domínio ou família..."
                                ReferenceTab.THEOLOGICAL_DICTIONARY -> "Buscar tema ou doutrina (Graça, Aliança, Logos)..."
                                ReferenceTab.ASSISTANT -> ""
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchState.query.trim().length >= 2) {
                                onRecordRecentQuery(searchState.query)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lexicon_search_input")
                )

                if (searchState.query.isBlank() && recentSearchQueries.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recent_search_queries_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(recentSearchQueries, key = { "recent_q_$it" }) { recentQuery ->
                            Surface(
                                onClick = {
                                    onQueryChange(recentQuery)
                                    onRecordRecentQuery(recentQuery)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = recentQuery,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        item(key = "clear_recent_queries") {
                            TextButton(
                                onClick = onClearRecentQueries,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("clear_recent_queries_button")
                            ) {
                                Text("Limpar")
                            }
                        }
                    }
                }
                }

                // Unified Segmented Reference Tab Track
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ReferenceTab.entries.forEach { tab ->
                            val selected = searchState.activeTab == tab
                            Surface(
                                onClick = { onSelectTab(tab) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ref_tab_${tab.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Filter Summary + Collapsible Filter Drawer Toggle
                if (searchState.activeTab != ReferenceTab.ASSISTANT) {
                val activeFilterSummary = when (searchState.activeTab) {
                    ReferenceTab.VERSES -> buildList {
                        searchState.bookFilterId?.let { id -> add(booksById[id]?.name ?: "Livro") }
                        if (searchState.divisionFilter != "ALL") add(divisionDisplayName(searchState.divisionFilter))
                        if (searchState.testamentFilter != "ALL" && searchState.bookFilterId == null && searchState.divisionFilter == "ALL") {
                            add(if (searchState.testamentFilter == "AT") "Antigo Testamento" else "Novo Testamento")
                        }
                        if (!searchState.ignorePunctuation) add("Acentuação exata")
                    }
                    ReferenceTab.LEXICONS -> buildList {
                        if (searchState.languageFilter == "HEBREW") add("Hebraico (H)")
                        if (searchState.languageFilter == "GREEK") add("Grego (G)")
                        if (searchState.onlyFavoriteStrongs) add("Favoritos")
                        if (searchState.posFilter != StrongPosFilter.ALL.id) {
                            StrongPosFilter.entries.firstOrNull { it.id == searchState.posFilter }?.let { add(it.label) }
                        }
                        if (searchState.onlyTheological) add("Sentido teológico")
                        if (searchState.onlyDetailed) add("Detalhado")
                        if (!searchState.deduplicateCodes) add("Com duplicatas")
                    }
                    ReferenceTab.THEOLOGICAL_DICTIONARY -> buildList {
                        if (searchState.theologicalCategoryFilter != "Todos") add(searchState.theologicalCategoryFilter)
                    }
                    ReferenceTab.ASSISTANT -> emptyList()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeFilterSummary.isEmpty()) {
                            when (searchState.activeTab) {
                                ReferenceTab.VERSES -> "Escopo: Toda a Bíblia ($activeTranslationName)"
                                ReferenceTab.LEXICONS -> "Escopo: Todos os léxicos Strong"
                                ReferenceTab.THEOLOGICAL_DICTIONARY -> "Categoria: Todas as doutrinas"
                                ReferenceTab.ASSISTANT -> ""
                            }
                        } else {
                            "Filtros: ${activeFilterSummary.joinToString(" · ")}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeFilterSummary.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = { filtersExpanded = !filtersExpanded },
                        shape = RoundedCornerShape(10.dp),
                        color = if (filtersExpanded || activeFilterSummary.isNotEmpty()) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 36.dp)
                            .testTag("lexicon_toggle_filters_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = null,
                                tint = if (filtersExpanded || activeFilterSummary.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (activeFilterSummary.isNotEmpty()) {
                                    "Filtros (${activeFilterSummary.size})"
                                } else {
                                    "Filtros"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (filtersExpanded || activeFilterSummary.isNotEmpty()) FontWeight.Bold else FontWeight.Medium,
                                color = if (filtersExpanded || activeFilterSummary.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Icon(
                                imageVector = if (filtersExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (filtersExpanded) "Ocultar filtros" else "Mostrar filtros",
                                tint = if (filtersExpanded || activeFilterSummary.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Contextual sub-filters inside clean collapsible drawer
                AnimatedVisibility(visible = filtersExpanded) {
                    when (searchState.activeTab) {
                        ReferenceTab.LEXICONS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        items = listOf(
                                            "ALL" to "Todos",
                                            "HEBREW" to "Hebraico (H)",
                                            "GREEK" to "Grego (G)"
                                        ),
                                        key = { (id, _) -> id }
                                    ) { (id, label) ->
                                        FilterChip(
                                            selected = searchState.languageFilter == id,
                                            onClick = { onLanguageFilterChange(id) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("lexicon_lang_${id.lowercase()}")
                                        )
                                    }
                                    item(key = "strong_favorites_filter") {
                                        FilterChip(
                                            selected = searchState.onlyFavoriteStrongs,
                                            onClick = onToggleOnlyFavoriteStrongs,
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (searchState.onlyFavoriteStrongs) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (favoriteStrongCodes.isNotEmpty()) {
                                                        "Favoritos (${favoriteStrongCodes.size})"
                                                    } else {
                                                        "Favoritos"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("lexicon_favorites_filter_chip")
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(StrongPosFilter.entries, key = { "pos_${it.id}" }) { pos ->
                                        FilterChip(
                                            selected = searchState.posFilter == pos.id,
                                            onClick = { onPosFilterChange(pos.id) },
                                            label = { Text(pos.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.testTag("lexicon_pos_${pos.id.lowercase()}")
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "strong_theological_filter") {
                                        FilterChip(
                                            selected = searchState.onlyTheological,
                                            onClick = onToggleOnlyTheologicalStrongs,
                                            leadingIcon = if (searchState.onlyTheological) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            label = { Text("Sentido teológico", style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("lexicon_theological_filter_chip")
                                        )
                                    }
                                    item(key = "strong_detailed_filter") {
                                        FilterChip(
                                            selected = searchState.onlyDetailed,
                                            onClick = onToggleOnlyDetailedStrongs,
                                            leadingIcon = if (searchState.onlyDetailed) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            label = { Text("Definição detalhada", style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("lexicon_detailed_filter_chip")
                                        )
                                    }
                                    item(key = "strong_dedupe_filter") {
                                        FilterChip(
                                            selected = searchState.deduplicateCodes,
                                            onClick = onToggleDeduplicateStrongCodes,
                                            leadingIcon = if (searchState.deduplicateCodes) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            label = { Text("Ocultar duplicatas", style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.testTag("lexicon_deduplicate_filter_chip")
                                        )
                                    }
                                }
                            }
                        }

                        ReferenceTab.THEOLOGICAL_DICTIONARY -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TheologicalAndTskCatalog.categories, key = { it }) { cat ->
                                    FilterChip(
                                        selected = searchState.theologicalCategoryFilter == cat,
                                        onClick = { onTheologicalCategoryChange(cat) },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier.testTag("theological_cat_${cat.lowercase()}")
                                    )
                                }
                            }
                        }

                        ReferenceTab.VERSES -> {
                            val selectedBook = searchState.bookFilterId?.let { booksById[it] }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val testaments = listOf(
                                        "ALL" to "Toda a Bíblia",
                                        "AT" to "Antigo Testamento",
                                        "NT" to "Novo Testamento"
                                    )
                                    items(testaments, key = { (id, _) -> id }) { (id, label) ->
                                        FilterChip(
                                            selected = searchState.testamentFilter == id &&
                                                searchState.divisionFilter == "ALL" &&
                                                searchState.bookFilterId == null,
                                            onClick = { onTestamentFilterChange(id) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("verse_testament_${id.lowercase()}")
                                        )
                                    }
                                    item(key = "verse_book_picker_chip") {
                                        FilterChip(
                                            selected = selectedBook != null,
                                            onClick = { showBookFilterDialog = true },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.FilterList,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = selectedBook?.let { "Livro: ${it.name}" } ?: "Escolher livro",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.testTag("verse_book_filter_chip")
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val divisions = listOf(
                                        "PENTATEUCH" to "Pentateuco",
                                        "HISTORICAL" to "Históricos",
                                        "WISDOM" to "Poéticos",
                                        "PROPHETS" to "Profetas",
                                        "GOSPELS" to "Evangelhos",
                                        "EPISTLES" to "Atos & Epístolas",
                                        "REVELATION" to "Apocalipse"
                                    )
                                    items(divisions, key = { (divId, _) -> divId }) { (divId, divLabel) ->
                                        FilterChip(
                                            selected = searchState.divisionFilter == divId,
                                            onClick = { onDivisionFilterChange(divId) },
                                            label = { Text(divLabel, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("verse_division_${divId.lowercase()}")
                                        )
                                    }
                                    item(key = "ignore_punctuation_chip") {
                                        FilterChip(
                                            selected = searchState.ignorePunctuation,
                                            onClick = onToggleIgnorePunctuation,
                                            leadingIcon = if (searchState.ignorePunctuation) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            label = {
                                                Text(
                                                    "Ignorar acentos/pontuação",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.testTag("verse_ignore_punctuation_chip")
                                        )
                                    }
                                }
                            }
                        }
                        ReferenceTab.ASSISTANT -> Unit
                    }
                }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        when (searchState.activeTab) {
            ReferenceTab.LEXICONS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (recentStrongCodes.isNotEmpty()) {
                        item(key = "lexicon_recent_strong_strip") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item(key = "recent_label_icon") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(end = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Recentes:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                items(recentStrongCodes, key = { "recent_$it" }) { code ->
                                    val isHeb = code.startsWith("H")
                                    Surface(
                                        onClick = { onSelectStrong(code) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isHeb) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .testTag("recent_strong_chip_$code")
                                    ) {
                                        Text(
                                            text = code,
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "lexicon_compare_banner") {
                        Surface(
                            onClick = onOpenStrongComparison,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lexicon_open_comparison_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CompareArrows,
                                        contentDescription = "Comparador Semântico",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .padding(9.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Comparador Semântico & Coocorrência",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Compare 2 códigos Strong lado a lado e veja versículos em comum",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Abrir comparador",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (searchState.query.isBlank()) {
                        item(key = "multi_strong_quick_examples") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Busca combinada:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                listOf("G25 + G4102", "H2617 + H571").forEach { sampleQuery ->
                                    Surface(
                                        onClick = { onQueryChange(sampleQuery) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("multi_strong_sample_${sampleQuery.replace(" ", "")}")
                                    ) {
                                        Text(
                                            text = sampleQuery,
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    searchState.multiStrongPair?.let { (codeA, codeB) ->
                        item(key = "multi_strong_cooccurrence_card") {
                            val isCrossTestament = !codeA.first().equals(codeB.first(), ignoreCase = true)
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("multi_strong_cooccurrence_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Coocorrência: $codeA + $codeB",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = when {
                                                    isCrossTestament -> "Códigos de testamentos diferentes (AT vs NT) não ocorrem no mesmo versículo."
                                                    searchState.multiStrongCooccurrenceTotal == 0 -> "Nenhum versículo encontrado com ambos os termos juntos."
                                                    else -> "${searchState.multiStrongCooccurrenceTotal} versículo(s) com ambos os termos no texto original"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (onOpenStrongComparisonPair != null) {
                                            FilledTonalButton(
                                                onClick = { onOpenStrongComparisonPair(codeA, codeB) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("multi_strong_open_compare_button")
                                            ) {
                                                Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Comparar", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }

                                    searchState.multiStrongCooccurrences.take(12).forEach { hit ->
                                        Surface(
                                            onClick = { onJumpToVerse(hit.bookId, hit.chapter, hit.verse) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("multi_strong_hit_${hit.bookId}_${hit.chapter}_${hit.verse}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = hit.referenceLabel,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = "${hit.originalTextA} · ${hit.originalTextB}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                                if (hit.verseText.isNotBlank()) {
                                                    Text(
                                                        text = "“${hit.verseText}”",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (strongItems.isEmpty()) {
                        item(key = "strong_empty_state") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = if (searchState.onlyFavoriteStrongs) Icons.Rounded.StarBorder else Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = if (searchState.onlyFavoriteStrongs) {
                                            "Nenhum termo Strong favoritado ainda."
                                        } else {
                                            "Nenhum verbete Strong encontrado para “${searchState.query}”."
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (searchState.onlyFavoriteStrongs) {
                                            "Toque na estrela (★) em qualquer verbete ou ficha Strong para montar sua biblioteca exegética pessoal."
                                        } else {
                                            "Experimente buscar pelo código (ex.: H2617, G3056), transliteração ou termo em português, ou limpar os filtros ativos."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val hasAnyStrongFilter = searchState.query.isNotBlank() ||
                                        searchState.languageFilter != "ALL" ||
                                        searchState.onlyFavoriteStrongs ||
                                        searchState.posFilter != StrongPosFilter.ALL.id ||
                                        searchState.onlyTheological ||
                                        searchState.onlyDetailed ||
                                        !searchState.deduplicateCodes
                                    if (hasAnyStrongFilter) {
                                        OutlinedButton(
                                            onClick = onClearStrongFilters,
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .heightIn(min = 48.dp)
                                                .testTag("lexicon_clear_filters_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Limpar filtros")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(strongItems, key = { it.code }) { entry ->
                            val isHebrew = entry.language == "HEBREW"
                            val isFavorite = EmetRepository.canonicalStrongCode(entry.code) in favoriteStrongCodes
                            Card(
                                onClick = { onSelectStrong(entry.code) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(
                                    width = if (isFavorite) 1.dp else 0.75.dp,
                                    color = if (isFavorite) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.testTag("strong_card_${entry.code}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isHebrew) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = entry.code,
                                                    fontFamily = ScholarMonoFamily,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isHebrew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = entry.lemma,
                                                    fontSize = if (isHebrew) 22.sp else 19.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (entry.transliteration.isNotBlank()) {
                                                    Text(
                                                        text = entry.transliteration,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { onToggleFavoriteStrong(entry.code) },
                                            modifier = Modifier.testTag("strong_card_fav_${entry.code}")
                                        ) {
                                            Icon(
                                                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = if (isFavorite) "Remover ${entry.code} dos favoritos" else "Favoritar ${entry.code}",
                                                tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val dictHighlight = remember(entry.code) {
                                        TheologicalAndTskCatalog.findDictionaryEntryByStrongCode(entry.code)
                                    }
                                    val cleanShortDef = remember(entry.code, entry.shortDef) {
                                        ExegeticalFormatter.cleanStrongShortDef(entry.shortDef)
                                    }
                                    val familyCount = remember(entry.code, entry.relatedStrongs) {
                                        StrongFamilyCatalog.resolveRelatedCodes(entry.code, entry.relatedStrongs).size
                                    }
                                    Text(
                                        text = cleanShortDef.ifBlank { entry.shortDef },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.semanticDomain.isNotBlank() || dictHighlight != null || familyCount > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (entry.semanticDomain.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                                ) {
                                                    Text(
                                                        text = entry.semanticDomain,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (dictHighlight != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                ) {
                                                    Text(
                                                        text = "Tema: ${dictHighlight.termPt}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (familyCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                ) {
                                                    Text(
                                                        text = "Família ($familyCount)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ReferenceTab.THEOLOGICAL_DICTIONARY -> {
                var expandedEntryId by remember { mutableStateOf<String?>(theologicalEntries.firstOrNull()?.id) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "theological_dict_intro") {
                        Text(
                            text = "Temas Teológicos & Dicionário Bíblico (${theologicalEntries.size} verbetes). Toque para abrir explicações, Strong e passagens:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (theologicalEntries.isEmpty()) {
                        item(key = "theological_dict_empty") {
                            Text(
                                text = "Nenhum verbete teológico encontrado para “${searchState.query}” nesta categoria.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(theologicalEntries, key = { it.id }) { entry ->
                            TheologicalDictionaryEntryCard(
                                entry = entry,
                                isExpanded = expandedEntryId == entry.id,
                                onToggleExpand = {
                                    expandedEntryId = if (expandedEntryId == entry.id) null else entry.id
                                },
                                onSelectStrong = onSelectStrong,
                                onJumpToVerse = onJumpToVerse,
                                onSendToOutline = if (onSendDictionaryEntryToOutline != null) {
                                    { pendingDictEntryForOutline = entry }
                                } else null,
                                onCreateVideo = if (onCreateVideoFromDictionaryEntry != null) {
                                    { onCreateVideoFromDictionaryEntry(entry) }
                                } else null
                            )
                        }
                    }
                }
            }

            ReferenceTab.VERSES -> {
                val highlightBg = MaterialTheme.colorScheme.primaryContainer
                val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (searchState.query.trim().length < 2) {
                        item {
                            val scopeLabel = when {
                                searchState.bookFilterId != null -> booksById[searchState.bookFilterId]?.name ?: "Livro selecionado"
                                searchState.divisionFilter != "ALL" -> divisionDisplayName(searchState.divisionFilter)
                                searchState.testamentFilter == "AT" -> "Antigo Testamento"
                                searchState.testamentFilter == "NT" -> "Novo Testamento"
                                else -> "Antigo e Novo Testamento"
                            }
                            Text(
                                text = "Digite pelo menos 2 letras para pesquisar em $activeTranslationName ($scopeLabel). " +
                                    if (searchState.ignorePunctuation) "A busca ignora acentos e sinais de pontuação automaticamente."
                                    else "A busca considera pontuação e acentuação exatas.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (searchState.verseResults.isEmpty()) {
                        item {
                            Text(
                                text = "Nenhum versículo encontrado para “${searchState.query}” em $activeTranslationName com os filtros selecionados.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        item(key = "verse_results_count") {
                            val scopeSuffix = when {
                                searchState.bookFilterId != null -> " em ${booksById[searchState.bookFilterId]?.name.orEmpty()}"
                                searchState.divisionFilter != "ALL" -> " em ${divisionDisplayName(searchState.divisionFilter)}"
                                searchState.testamentFilter == "AT" -> " no AT"
                                searchState.testamentFilter == "NT" -> " no NT"
                                else -> ""
                            }
                            Text(
                                text = "${searchState.verseResults.size} resultado(s) em $activeTranslationName$scopeSuffix",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(searchState.verseResults, key = { it.id }) { verse ->
                            val book = booksById[verse.bookId]
                            val isOutlinePickerOpen = verseIdForOutlinePicker == verse.id
                            val highlightedText = remember(verse.text, searchState.query, searchState.ignorePunctuation, highlightBg, highlightFg) {
                                buildHighlightedSearchSnippet(
                                    text = verse.text,
                                    query = searchState.query,
                                    ignoreAccents = searchState.ignorePunctuation,
                                    highlightBackground = highlightBg,
                                    highlightForeground = highlightFg
                                )
                            }
                            Card(
                                onClick = { onJumpToVerse(verse.bookId, verse.chapter, verse.verse) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "${book?.name ?: "Livro"} ${verse.chapter}:${verse.verse}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = book?.testament ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        if (outlines.isNotEmpty() && onSendVerseToOutline != null) {
                                            Surface(
                                                onClick = {
                                                    verseIdForOutlinePicker = if (isOutlinePickerOpen) null else verse.id
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isOutlinePickerOpen) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainer,
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .testTag("search_verse_send_outline_${verse.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.BookmarkAdd,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "+ Esboço",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = highlightedText,
                                        fontFamily = EditorialSerifFamily,
                                        fontSize = 16.sp,
                                        lineHeight = 23.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    AnimatedVisibility(visible = isOutlinePickerOpen && onSendVerseToOutline != null) {
                                        Column(
                                            modifier = Modifier.padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Text(
                                                text = "Enviar para a Caixinha do Esboço:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            outlines.forEach { outlineItem ->
                                                OutlinedButton(
                                                    onClick = {
                                                        onSendVerseToOutline?.invoke(outlineItem.outline.id, verse)
                                                        verseIdForOutlinePicker = null
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = outlineItem.outline.title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ReferenceTab.ASSISTANT -> {
                OfflineAssistantScreen(
                    messages = assistantMessages,
                    isBusy = assistantBusy,
                    activeTranslationName = activeTranslationName,
                    conversationContext = assistantContext,
                    savedSessions = assistantSavedSessions,
                    activeSessionId = activeAssistantSessionId,
                    modelStatus = assistantModelStatus,
                    graniteModelState = graniteModelState,
                    graniteIndexProgress = graniteIndexProgress,
                    onDownloadGraniteModel = onDownloadGraniteModel,
                    onPauseGraniteDownload = onPauseGraniteDownload,
                    onDismissGraniteMeteredWarning = onDismissGraniteMeteredWarning,
                    onDiscardGranitePartialDownload = onDiscardGranitePartialDownload,
                    onUninstallGraniteModel = onUninstallGraniteModel,
                    onAskQuestion = onAskAssistant,
                    onClearConversation = onClearAssistant,
                    onSelectSavedSession = onSelectAssistantSession,
                    onDeleteSavedSession = onDeleteAssistantSession,
                    onClearAllSavedSessions = onClearAllAssistantHistory,
                    onClearContext = onClearAssistantContext,
                    onJumpToVerse = onJumpToVerse,
                    onSelectStrong = onSelectStrong,
                    onConvertToOutline = onConvertAssistantToOutline,
                    onBuildNoteDraft = onBuildAssistantNoteDraft,
                    onSaveAsNote = onSaveAssistantAsNote,
                    onSavePdf = onSaveAssistantPdf,
                    onSharePdf = onShareAssistantPdf,
                    onCompareVerse = onCompareVerseFromAssistant,
                    onCopiedMessage = onAssistantCopied
                )
            }
        }
    }

    pendingDictEntryForOutline?.let { dictEntry ->
        AlertDialog(
            onDismissRequest = { pendingDictEntryForOutline = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Guardar Verbete no Esboço",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${dictEntry.termPt} (${dictEntry.category})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FilledTonalButton(
                        onClick = {
                            onSendDictionaryEntryToOutline?.invoke(0L, dictEntry)
                            pendingDictEntryForOutline = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dict_entry_create_new_outline_button")
                    ) {
                        Text(
                            text = "+ Criar novo esboço com este verbete",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (outlines.isNotEmpty()) {
                        outlines.forEach { outlineItem ->
                            OutlinedButton(
                                onClick = {
                                    onSendDictionaryEntryToOutline?.invoke(outlineItem.outline.id, dictEntry)
                                    pendingDictEntryForOutline = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = outlineItem.outline.title.ifBlank { "Esboço sem título" },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingDictEntryForOutline = null }) {
                    Text("Fechar")
                }
            }
        )
    }
}

private fun divisionDisplayName(divisionId: String): String = when (divisionId) {
    "PENTATEUCH" -> "Pentateuco"
    "HISTORICAL" -> "Livros Históricos"
    "WISDOM" -> "Poéticos & Sapienciais"
    "PROPHETS" -> "Profetas"
    "GOSPELS" -> "Evangelhos"
    "EPISTLES" -> "Atos & Epístolas"
    "REVELATION" -> "Apocalipse"
    else -> "Toda a Bíblia"
}

private fun buildHighlightedSearchSnippet(
    text: String,
    query: String,
    ignoreAccents: Boolean,
    highlightBackground: Color,
    highlightForeground: Color
): AnnotatedString {
    val needleRaw = query.trim()
    if (needleRaw.length < 2) return AnnotatedString(text)

    if (!ignoreAccents) {
        val lowerText = text.lowercase(Locale.ROOT)
        val lowerNeedle = needleRaw.lowercase(Locale.ROOT)
        return buildAnnotatedString {
            append(text)
            var searchStart = 0
            while (searchStart < lowerText.length) {
                val idx = lowerText.indexOf(lowerNeedle, searchStart)
                if (idx < 0) break
                addStyle(
                    style = SpanStyle(
                        background = highlightBackground,
                        color = highlightForeground,
                        fontWeight = FontWeight.Bold
                    ),
                    start = idx,
                    end = (idx + lowerNeedle.length).coerceAtMost(text.length)
                )
                searchStart = idx + lowerNeedle.length
            }
        }
    }

    // Accent-insensitive mapping from normalized index back to original character offsets
    val normalizedChars = StringBuilder(text.length)
    val origStartIndex = mutableListOf<Int>()
    for (i in text.indices) {
        val decomposed = Normalizer.normalize(text[i].toString(), Normalizer.Form.NFD)
        for (ch in decomposed) {
            val type = Character.getType(ch)
            if (type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            if (Character.isLetterOrDigit(ch)) {
                normalizedChars.append(ch.lowercaseChar())
                origStartIndex.add(i)
            } else {
                if (normalizedChars.isNotEmpty() && normalizedChars.last() != ' ') {
                    normalizedChars.append(' ')
                    origStartIndex.add(i)
                }
            }
        }
    }

    val normalizedNeedle = Normalizer.normalize(needleRaw, Normalizer.Form.NFD)
        .filter { ch ->
            val type = Character.getType(ch)
            type != Character.NON_SPACING_MARK.toInt() &&
                type != Character.COMBINING_SPACING_MARK.toInt() &&
                type != Character.ENCLOSING_MARK.toInt()
        }
        .map { if (Character.isLetterOrDigit(it)) it.lowercaseChar() else ' ' }
        .joinToString("")
        .replace(Regex("\\s+"), " ")
        .trim()

    if (normalizedNeedle.isEmpty()) return AnnotatedString(text)

    val normStr = normalizedChars.toString()
    return buildAnnotatedString {
        append(text)
        var pos = 0
        while (pos < normStr.length) {
            val matchIdx = normStr.indexOf(normalizedNeedle, pos)
            if (matchIdx < 0) break
            val endNormIdx = (matchIdx + normalizedNeedle.length - 1).coerceAtMost(origStartIndex.lastIndex)
            val startOrig = origStartIndex[matchIdx]
            val endOrig = (origStartIndex[endNormIdx] + 1).coerceAtMost(text.length)
            if (startOrig < endOrig) {
                addStyle(
                    style = SpanStyle(
                        background = highlightBackground,
                        color = highlightForeground,
                        fontWeight = FontWeight.Bold
                    ),
                    start = startOrig,
                    end = endOrig
                )
            }
            pos = matchIdx + normalizedNeedle.length
        }
    }
}

@Composable
private fun BookSearchFilterDialog(
    books: List<BibleBook>,
    selectedBookId: Int?,
    onSelectBook: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filteredBooks = remember(books, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) books else books.filter {
            it.name.lowercase(Locale.ROOT).contains(q) || it.abbreviation.lowercase(Locale.ROOT).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Filtrar busca por livro",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Filtrar livro (ex.: Salmos, João, Romanos)...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedBookId != null) {
                        item(key = "clear_book_filter") {
                            OutlinedButton(
                                onClick = { onSelectBook(null) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Mostrar todos os livros")
                            }
                        }
                    }
                    items(filteredBooks, key = { it.id }) { book ->
                        val isPicked = book.id == selectedBookId
                        Surface(
                            onClick = { onSelectBook(book.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = book.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = book.testament,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TheologicalDictionaryEntryCard(
    entry: TheologicalDictionaryEntry,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectStrong: (String) -> Unit,
    onJumpToVerse: (Int, Int, Int?) -> Unit,
    onSendToOutline: (() -> Unit)? = null,
    onCreateVideo: (() -> Unit)? = null
) {
    Card(
        onClick = onToggleExpand,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = if (isExpanded) 1.dp else 0.75.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theological_entry_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = entry.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (entry.originalTerms.isNotBlank()) {
                            Text(
                                text = entry.originalTerms,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = entry.termPt,
                        fontFamily = EditorialSerifFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Recolher verbete" else "Expandir verbete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        text = "SENTIDO TEOLÓGICO & EXEGÉTICO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = entry.biblicalTheology,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f)
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "APLICAÇÃO HOMILÉTICA & EXEGÉTICA",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = entry.homileticalApplication,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Clickable Strong Codes & Scripture References
                    if (entry.strongCodes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Léxicos Strong Relacionados (toque para inspecionar):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                entry.strongCodes.forEach { code ->
                                    Surface(
                                        onClick = { onSelectStrong(code) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "Strong $code ➔",
                                            fontFamily = ScholarMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (entry.keyPassages.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Passagens-Chave (toque para abrir no Leitor):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                entry.keyPassages.forEach { ref ->
                                    Surface(
                                        onClick = { onJumpToVerse(ref.bookId, ref.chapter, ref.verse) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = ref.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = "Abrir ${ref.label}",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (onSendToOutline != null || onCreateVideo != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onSendToOutline != null) {
                                OutlinedButton(
                                    onClick = onSendToOutline,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dict_send_outline_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "+ Esboço",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (onCreateVideo != null) {
                                FilledTonalButton(
                                    onClick = onCreateVideo,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dict_create_video_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Movie,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Criar Vídeo / Arte",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
