package com.chao.mandarin.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.data.repository.BookProgressState
import com.chao.mandarin.data.repository.GradedBook
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.ui.components.TalkieAvatarBadge
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.TalkieTeal
import com.chao.mandarin.ui.theme.TalkieTerracotta

@Composable
fun LibraryScreen(
    onOpenBook: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header card with Talkie mascot badge + reading progress
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    TalkieAvatarBadge(
                        size = 48.dp,
                        pose = TalkiePose.HERO,
                        accentColor = TalkieTeal
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.library_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.library_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = TalkieJade.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.library_progress_summary,
                                    state.completedCount,
                                    state.allBooks.size
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TalkieJade,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // HSK Filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedHskLevel == null,
                        onClick = { viewModel.selectHskFilter(null) },
                        label = { Text(stringResource(R.string.library_filter_all, state.allBooks.size)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TalkieTerracotta.copy(alpha = 0.16f),
                            selectedLabelColor = TalkieTerracotta
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = state.selectedHskLevel == 1,
                        onClick = { viewModel.selectHskFilter(1) },
                        label = { Text(stringResource(R.string.library_filter_hsk1, state.hsk1Count)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TalkieJade.copy(alpha = 0.16f),
                            selectedLabelColor = TalkieJade
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = state.selectedHskLevel == 2,
                        onClick = { viewModel.selectHskFilter(2) },
                        label = { Text(stringResource(R.string.library_filter_hsk2, state.hsk2Count)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TalkieTeal.copy(alpha = 0.16f),
                            selectedLabelColor = TalkieTeal
                        )
                    )
                }
            }
        }

        items(state.filteredBooks, key = { it.id }) { book ->
            BookLibraryCard(
                book = book,
                language = state.language,
                progress = state.progressMap[book.id],
                onClick = { onOpenBook(book.id) }
            )
        }
    }
}

@Composable
private fun BookLibraryCard(
    book: GradedBook,
    language: AppLanguage,
    progress: BookProgressState?,
    onClick: () -> Unit
) {
    val accent = if (book.hskLevel == 1) TalkieJade else TalkieTeal
    val currentPage = (progress?.currentPage ?: 0).coerceIn(0, book.pages.size)
    val completed = progress?.completed == true
    val fraction = if (completed) 1f else (currentPage.toFloat() / book.pages.size.coerceAtLeast(1))

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            BookSceneBanner(
                theme = book.illustrationTheme,
                compact = true
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "HSK ${book.hskLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (completed) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TalkieJade.copy(alpha = 0.16f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = TalkieJade,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.library_book_completed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TalkieJade,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (currentPage > 0) {
                        Text(
                            text = stringResource(R.string.library_book_pages, currentPage, book.pages.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = book.titleHanzi,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.titlePinyin,
                    fontSize = 12.sp,
                    color = TalkieTerracotta,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.title(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.summary(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (currentPage > 0 || completed) {
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = if (completed) TalkieJade else TalkieTerracotta,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
