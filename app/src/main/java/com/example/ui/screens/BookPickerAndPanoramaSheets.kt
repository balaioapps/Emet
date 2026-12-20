package com.example.ui.screens

import com.example.ui.components.FullScreenModalSurface

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BibleBook
import com.example.domain.BiblicalDivision
import com.example.domain.BookPanoramaAndHarmonyCatalog
import com.example.domain.GospelHarmonyEvent
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ScholarMonoFamily
import java.text.Normalizer
import java.util.Locale

private enum class PassagePickerStep {
    BOOK,
    CHAPTER,
    VERSE
}

private fun normalizeSearchText(raw: String): String {
    val nfd = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
    return nfd.replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
}

/**
 * 3-Step Passage Selector (1. Livro -> 2. Capítulo -> 3. Versículo)
 * featuring a top quick-search & reference jump bar, AT/NT tabs, canonical division chips,
 * a 2-column Book grid, and clean 5-column numeric grids for Chapters and Verses.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookChapterVersePickerSheet(
    books: List<BibleBook>,
    currentBookId: Int,
    currentChapter: Int,
    completedChaptersSet: Set<Pair<Int, Int>> = emptySet(),
    onSelectPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onOpenPanoramaForBook: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val initialBook = remember(books, currentBookId) {
        books.firstOrNull { it.id == currentBookId } ?: books.firstOrNull()
    }
    var step by remember { mutableStateOf(PassagePickerStep.BOOK) }
    var searchQuery by remember { mutableStateOf("") }
    var testamentTab by remember {
        mutableStateOf(initialBook?.testament ?: "ALL")
    }
    var selectedDivisionId by remember { mutableStateOf<String?>(null) }
    var pickedBook by remember { mutableStateOf(initialBook) }
    var pickedChapter by remember { mutableIntStateOf(currentChapter.coerceAtLeast(1)) }

    val quickRefTarget = remember(searchQuery, books) {
        BookPanoramaAndHarmonyCatalog.parseQuickReference(searchQuery, books)
    }

    val filteredBooks = remember(books, testamentTab, selectedDivisionId, searchQuery) {
        val normQuery = normalizeSearchText(searchQuery)
        // If user typed a reference like "Jo 3:16", still filter by the book prefix before the number
        val bookQueryPart = normQuery.substringBefore(" ").trim()
        books.filter { book ->
            val matchesTestament = when {
                normQuery.isNotBlank() -> true // Search across all 66 books when typing
                testamentTab == "AT" -> book.testament == "AT"
                testamentTab == "NT" -> book.testament == "NT"
                else -> true
            }
            val division = BiblicalDivision.forBook(book.id)
            val matchesDivision = normQuery.isNotBlank() || selectedDivisionId == null || division.id == selectedDivisionId
            val matchesSearch = if (normQuery.isBlank()) {
                true
            } else {
                val nameNorm = normalizeSearchText(book.name)
                val abbrNorm = normalizeSearchText(book.abbreviation)
                val divNorm = normalizeSearchText(division.label)
                nameNorm.contains(normQuery) ||
                    abbrNorm.contains(normQuery) ||
                    divNorm.contains(normQuery) ||
                    (bookQueryPart.isNotEmpty() && (nameNorm.startsWith(bookQueryPart) || abbrNorm.startsWith(bookQueryPart)))
            }
            matchesTestament && matchesDivision && matchesSearch
        }
    }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Title + Optional Panorama Shortcut + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Navegação Bíblica",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Livro → Capítulo → Versículo ou digite uma referência",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val activeBook = pickedBook
                    if (onOpenPanoramaForBook != null && activeBook != null) {
                        Surface(
                            onClick = {
                                onDismiss()
                                onOpenPanoramaForBook(activeBook.id)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("picker_open_panorama_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoStories,
                                    contentDescription = "Panorama de ${activeBook.name}",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Panorama (${activeBook.abbreviation})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Fechar seletor de livros",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Search & Quick Reference Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { query ->
                    searchQuery = query
                    if (query.isNotBlank() && step != PassagePickerStep.BOOK) {
                        step = PassagePickerStep.BOOK
                    }
                },
                placeholder = { Text("Buscar livro ou digitar ex: Jo 3:16, Sl 23, Rm 8...") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("book_picker_search_input")
            )

            // Instant Reference Jump Banner when user types e.g. "Jo 3:16" or "Sl 23"
            if (quickRefTarget != null) {
                Surface(
                    onClick = {
                        if (quickRefTarget.verse != null) {
                            onSelectPassage(quickRefTarget.book.id, quickRefTarget.chapter, quickRefTarget.verse)
                        } else {
                            // If only Book + Chapter was typed, jump straight to Step 3 (Verse) for that chapter
                            pickedBook = quickRefTarget.book
                            pickedChapter = quickRefTarget.chapter
                            searchQuery = ""
                            step = PassagePickerStep.VERSE
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_ref_jump_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (quickRefTarget.verse != null) {
                                    "IR DIRETO PARA O VERSÍCULO"
                                } else {
                                    "ESCOLHER VERSÍCULO EM ${quickRefTarget.displayLabel.uppercase(Locale.ROOT)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = quickRefTarget.displayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Surface(
                            onClick = {
                                onSelectPassage(
                                    quickRefTarget.book.id,
                                    quickRefTarget.chapter,
                                    quickRefTarget.verse ?: 1
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Abrir agora",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Interactive 3-Step Stepper Breadcrumb (1. Livro -> 2. Capítulo -> 3. Versículo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperPill(
                    stepNumber = 1,
                    label = pickedBook?.name ?: "Livro",
                    isActive = step == PassagePickerStep.BOOK,
                    isCompleted = step != PassagePickerStep.BOOK,
                    onClick = { step = PassagePickerStep.BOOK },
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("picker_step_book")
                )
                StepperPill(
                    stepNumber = 2,
                    label = "Cap. $pickedChapter",
                    isActive = step == PassagePickerStep.CHAPTER,
                    isCompleted = step == PassagePickerStep.VERSE,
                    onClick = {
                        if (pickedBook != null) {
                            step = PassagePickerStep.CHAPTER
                        }
                    },
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("picker_step_chapter")
                )
                StepperPill(
                    stepNumber = 3,
                    label = "Versículo",
                    isActive = step == PassagePickerStep.VERSE,
                    isCompleted = false,
                    onClick = {
                        if (pickedBook != null) {
                            step = PassagePickerStep.VERSE
                        }
                    },
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("picker_step_verse")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Step Content Area
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "passage_picker_step_content"
            ) { currentStep ->
                when (currentStep) {
                    PassagePickerStep.BOOK -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Testament Tabs: AT (39) | NT (27) | Todos (66)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "AT" to "Antigo Test. (39)",
                                    "NT" to "Novo Test. (27)",
                                    "ALL" to "Todos (66)"
                                ).forEach { (id, label) ->
                                    val selected = testamentTab == id && searchQuery.isBlank()
                                    Surface(
                                        onClick = {
                                            testamentTab = id
                                            selectedDivisionId = null
                                            searchQuery = ""
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .testTag("picker_testament_$id")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Canonical Division Filter Chips
                            val visibleDivisions = remember(testamentTab) {
                                when (testamentTab) {
                                    "AT" -> BiblicalDivision.entries.filter { it.testament == "AT" }
                                    "NT" -> BiblicalDivision.entries.filter { it.testament == "NT" }
                                    else -> BiblicalDivision.entries
                                }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                item(key = "div_all") {
                                    FilterChip(
                                        selected = selectedDivisionId == null,
                                        onClick = { selectedDivisionId = null },
                                        label = { Text("Todas as divisões", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                items(visibleDivisions, key = { it.id }) { div ->
                                    FilterChip(
                                        selected = selectedDivisionId == div.id,
                                        onClick = {
                                            selectedDivisionId = if (selectedDivisionId == div.id) null else div.id
                                        },
                                        label = { Text(div.shortLabel, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            // 2-Column Book Grid inside LazyColumn
                            if (filteredBooks.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Nenhum livro encontrado para \"$searchQuery\".",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                val bookPairs = remember(filteredBooks) { filteredBooks.chunked(2) }
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    items(bookPairs, key = { pair -> pair.first().id }) { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { book ->
                                                val isSelected = pickedBook?.id == book.id
                                                val readChaptersInBook = completedChaptersSet.count { it.first == book.id }
                                                BookGridCard(
                                                    book = book,
                                                    isSelected = isSelected,
                                                    readChaptersCount = readChaptersInBook,
                                                    onClick = {
                                                        pickedBook = book
                                                        pickedChapter = if (book.id == currentBookId) {
                                                            currentChapter.coerceIn(1, book.chapterCount)
                                                        } else {
                                                            1
                                                        }
                                                        step = PassagePickerStep.CHAPTER
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("picker_book_${book.id}")
                                                )
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PassagePickerStep.CHAPTER -> {
                        val book = pickedBook ?: books.first()
                        val chapters = remember(book.id, book.chapterCount) {
                            (1..book.chapterCount).toList()
                        }
                        val chapterRows = remember(chapters) { chapters.chunked(5) }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${book.name} · Passo 2 de 3",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = EditorialSerifFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${BiblicalDivision.forBook(book.id).label} · Escolha um dos ${book.chapterCount} capítulos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { step = PassagePickerStep.BOOK }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Trocar livro")
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(chapterRows, key = { row -> row.first() }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { ch ->
                                            val isCurrent = book.id == currentBookId && ch == currentChapter
                                            val isPicked = ch == pickedChapter
                                            val isRead = (book.id to ch) in completedChaptersSet
                                            NumericGridCell(
                                                number = ch,
                                                isHighlighted = isCurrent || isPicked,
                                                isCompleted = isRead,
                                                onClick = {
                                                    pickedChapter = ch
                                                    step = PassagePickerStep.VERSE
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("picker_chapter_$ch")
                                            )
                                        }
                                        repeat(5 - row.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PassagePickerStep.VERSE -> {
                        val book = pickedBook ?: books.first()
                        val verseCount = remember(book.id, pickedChapter) {
                            BookPanoramaAndHarmonyCatalog.getCanonicalVerseCount(book.id, pickedChapter)
                        }
                        val verses = remember(verseCount) { (1..verseCount).toList() }
                        val verseRows = remember(verses) { verses.chunked(5) }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${book.name} $pickedChapter · Passo 3 de 3",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = EditorialSerifFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Toque no versículo (1 a $verseCount) para abrir exatamente nele",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { step = PassagePickerStep.CHAPTER }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Capítulos")
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(verseRows, key = { row -> row.first() }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { v ->
                                            NumericGridCell(
                                                number = v,
                                                isHighlighted = v == 1,
                                                isCompleted = false,
                                                onClick = {
                                                    onSelectPassage(book.id, pickedChapter, v)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("picker_verse_$v")
                                            )
                                        }
                                        repeat(5 - row.size) {
                                            Spacer(modifier = Modifier.weight(1f))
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
}

@Composable
private fun StepperPill(
    stepNumber: Int,
    label: String,
    isActive: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = when {
            isActive -> MaterialTheme.colorScheme.primaryContainer
            isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isActive) 1.25.dp else 0.75.dp,
            color = when {
                isActive -> MaterialTheme.colorScheme.primary
                isCompleted -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isActive -> MaterialTheme.colorScheme.primary
                            isCompleted -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isActive -> MaterialTheme.colorScheme.onPrimary
                        isCompleted -> MaterialTheme.colorScheme.onSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                    isCompleted -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookGridCard(
    book: BibleBook,
    isSelected: Boolean,
    readChaptersCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBookComplete = readChaptersCount >= book.chapterCount && book.chapterCount > 0
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 1.25.dp else 0.75.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(width = 40.dp, height = 34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = book.abbreviation,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = ScholarMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (readChaptersCount > 0) {
                        "$readChaptersCount/${book.chapterCount} lidos"
                    } else {
                        "${book.chapterCount} cap."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (readChaptersCount > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isBookComplete) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Livro concluído",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun NumericGridCell(
    number: Int,
    isHighlighted: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = when {
            isHighlighted -> MaterialTheme.colorScheme.primary
            isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 0.75.dp,
            color = when {
                isHighlighted -> MaterialTheme.colorScheme.primary
                isCompleted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = ScholarMonoFamily,
                fontWeight = if (isHighlighted || isCompleted) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isHighlighted -> MaterialTheme.colorScheme.onPrimary
                    isCompleted -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            if (isCompleted && !isHighlighted) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }
        }
    }
}

/**
 * Compact Gospel Harmony Ribbon displayed inside BibleReaderScreen when reading a chapter
 * in Matthew, Mark, Luke, or John that has parallel Gospel accounts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GospelHarmonyChapterBanner(
    currentBookId: Int,
    currentChapter: Int,
    harmonyEvents: List<GospelHarmonyEvent>,
    onJumpToParallel: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onOpenFullHarmony: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (harmonyEvents.isEmpty()) return
    var expanded by remember(currentBookId, currentChapter) { mutableStateOf(false) }

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Harmonia dos Evangelhos (${harmonyEvents.size} paralelo${if (harmonyEvents.size > 1) "s" else ""})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (expanded) "Ocultar ▴" else "Ver paralelos ▾",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                harmonyEvents.forEach { event ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            event.passages.forEach { p ->
                                val isCurrentChapter = p.bookId == currentBookId && p.chapter == currentChapter
                                Surface(
                                    onClick = { onJumpToParallel(p.bookId, p.chapter, p.verseStart) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrentChapter) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrentChapter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = if (isCurrentChapter) "${p.label} (Atual)" else p.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = ScholarMonoFamily,
                                        color = if (isCurrentChapter) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = onOpenFullHarmony,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text("Abrir Tabela Completa da Harmonia dos 4 Evangelhos →", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Exegetical Panorama of all 66 Bible books + Complete 4-Gospel Harmony Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookPanoramaAndHarmonySheet(
    books: List<BibleBook>,
    initialBookId: Int,
    currentChapter: Int,
    initialTab: Int = 0, // 0 = Panorama do Livro, 1 = Harmonia dos Evangelhos
    onJumpToPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(initialTab) }
    var inspectedBookId by remember { mutableIntStateOf(initialBookId.coerceIn(1, 66)) }
    val booksById = remember(books) { books.associateBy { it.id } }
    val inspectedBook = booksById[inspectedBookId] ?: books.firstOrNull()
    val panorama = remember(inspectedBookId) {
        BookPanoramaAndHarmonyCatalog.getBookPanorama(inspectedBookId)
    }
    val chapterParallels = remember(inspectedBookId, currentChapter) {
        BookPanoramaAndHarmonyCatalog.getHarmonyEventsForChapter(inspectedBookId, currentChapter)
    }

    FullScreenModalSurface(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Panorama & Harmonia",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_panorama_sheet_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar panorama bíblico")
                }
            }
            // Top Mode Switcher: Panorama dos 66 Livros vs. Harmonia dos Evangelhos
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
                    listOf(
                        0 to "Panorama dos 66 Livros",
                        1 to "Harmonia dos Evangelhos"
                    ).forEach { (tabIdx, label) ->
                        val selected = activeTab == tabIdx
                        Surface(
                            onClick = { activeTab = tabIdx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("panorama_sheet_tab_$tabIdx")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (activeTab == 0) {
                // Quick 66-book horizontal switcher so the user can inspect any book's panorama
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(books, key = { it.id }) { book ->
                        val selected = book.id == inspectedBookId
                        FilterChip(
                            selected = selected,
                            onClick = { inspectedBookId = book.id },
                            label = {
                                Text(
                                    text = "${book.abbreviation} · ${book.name}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 360.dp, max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    // 1. Header & Academic Metadata Card
                    item(key = "panorama_header_card") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${panorama.division.label.uppercase(Locale.ROOT)} · ${if (inspectedBook?.originalLanguage == "HEBREW") "HEBRAICO / ARAMAICO" else "GREGO KOINÉ"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = inspectedBook?.name ?: "Livro $inspectedBookId",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontFamily = EditorialSerifFamily
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onJumpToPassage(inspectedBookId, 1, 1)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Abrir Cap. 1",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                PanoramaMetaRow(label = "Autoria:", value = panorama.author)
                                PanoramaMetaRow(label = "Data aproximada:", value = panorama.dateRange)
                                PanoramaMetaRow(label = "Termo-chave no original:", value = panorama.keyWordOriginal, isMono = true)
                                PanoramaMetaRow(label = "Público e contexto:", value = panorama.audienceAndContext)
                                PanoramaMetaRow(label = "Tema central:", value = panorama.centralTheme)
                            }
                        }
                    }

                    // 2. Key Verse Card (clickable to jump straight to that verse)
                    item(key = "panorama_key_verse") {
                        val bookName = inspectedBook?.name ?: "Livro $inspectedBookId"
                        val keyRefLabel = "$bookName ${panorama.keyVerseChapter}:${panorama.keyVerseNumber}"
                        Card(
                            onClick = {
                                onDismiss()
                                onJumpToPassage(inspectedBookId, panorama.keyVerseChapter, panorama.keyVerseNumber)
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(
                                        text = "VERSÍCULO-CHAVE · $keyRefLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Toque para abrir →",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "“${panorama.keyVerseTextPt}”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = EditorialSerifFamily,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 3. Literary Structure & Outline of the Book
                    item(key = "panorama_structure_title") {
                        Text(
                            text = "ESTRUTURA LITERÁRIA E DIVISÕES DO LIVRO",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(panorama.sections, key = { "${it.chapterStart}_${it.title}" }) { section ->
                        Surface(
                            onClick = {
                                onDismiss()
                                onJumpToPassage(inspectedBookId, section.chapterStart, 1)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = section.rangeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = ScholarMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = section.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = section.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Abrir ${section.rangeLabel}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // If viewing one of the 4 Gospels, show a direct bridge to Gospel Harmony
                    if (BookPanoramaAndHarmonyCatalog.isGospelBook(inspectedBookId)) {
                        item(key = "gospel_bridge_button") {
                            OutlinedButton(
                                onClick = { activeTab = 1 },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ver Paralelos na Harmonia dos 4 Evangelhos")
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Complete 4-Gospel Harmony (Matthew, Mark, Luke, John)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 360.dp, max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    if (chapterParallels.isNotEmpty()) {
                        item(key = "current_chapter_harmony_header") {
                            Text(
                                text = "PARALELOS DO CAPÍTULO ATUAL (${inspectedBook?.abbreviation} $currentChapter)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(chapterParallels, key = { "cur_${it.id}" }) { event ->
                            HarmonyEventCard(
                                event = event,
                                activeBookId = inspectedBookId,
                                activeChapter = currentChapter,
                                isHighlighted = true,
                                onSelectPassage = { b, c, v ->
                                    onDismiss()
                                    onJumpToPassage(b, c, v)
                                }
                            )
                        }
                    }

                    item(key = "all_harmony_header") {
                        Text(
                            text = "CRONOLOGIA E PARALELOS DOS 4 EVANGELHOS (MT · MC · LC · JO)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(BookPanoramaAndHarmonyCatalog.gospelHarmonyEvents, key = { it.id }) { event ->
                        HarmonyEventCard(
                            event = event,
                            activeBookId = inspectedBookId,
                            activeChapter = currentChapter,
                            isHighlighted = false,
                            onSelectPassage = { b, c, v ->
                                onDismiss()
                                onJumpToPassage(b, c, v)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanoramaMetaRow(
    label: String,
    value: String,
    isMono: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (isMono) ScholarMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HarmonyEventCard(
    event: GospelHarmonyEvent,
    activeBookId: Int,
    activeChapter: Int,
    isHighlighted: Boolean,
    onSelectPassage: (bookId: Int, chapter: Int, verse: Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isHighlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = event.periodLabel.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = event.summaryPt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                event.passages.forEach { p ->
                    val isCurrent = p.bookId == activeBookId && p.chapter == activeChapter
                    Surface(
                        onClick = { onSelectPassage(p.bookId, p.chapter, p.verseStart) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = ScholarMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Abrir ${p.label}",
                                tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
