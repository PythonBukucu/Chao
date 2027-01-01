package com.chao.mandarin.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.ui.components.RubyChineseText
import com.chao.mandarin.ui.components.WordAnalysisSheet
import com.chao.mandarin.ui.components.WordPreviewPopover
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.TalkieTerracotta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookReaderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.messageRes, state.messageText) {
        val text = state.messageRes?.let { context.getString(it) } ?: state.messageText
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
        }
    }

    val book = state.book
    val page = state.currentPage
    val isLastPage = state.pages.isNotEmpty() && state.currentPageIndex == state.pages.lastIndex

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = book?.title(state.language).orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.reader_page_counter,
                                (state.currentPageIndex + 1).coerceAtMost(state.pageCount),
                                state.pageCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_prev)
                        )
                    }
                },
                actions = {
                    Surface(
                        onClick = viewModel::togglePinyin,
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.showPinyin) TalkieTerracotta.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = "ā",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.showPinyin) TalkieTerracotta
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        onClick = viewModel::toggleTranslation,
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.showTranslation) TalkieJade.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = stringResource(R.string.home_toggle_translation),
                            tint = if (state.showTranslation) TalkieJade
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .size(18.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (book != null && page != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (state.currentPageIndex + 1).toFloat() / state.pageCount.coerceAtLeast(1) },
                            color = if (isLastPage && state.isCompleted) TalkieJade else TalkieTerracotta,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = viewModel::goToPreviousPage,
                                enabled = state.currentPageIndex > 0,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_prev), maxLines = 1)
                            }
                            Text(
                                text = "${state.currentPageIndex + 1} / ${state.pageCount}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = viewModel::goToNextPage,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLastPage) TalkieJade else TalkieTerracotta
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isLastPage) R.string.reader_finish_book
                                        else R.string.action_next
                                    ),
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isLastPage) Icons.Rounded.CheckCircle
                                    else Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                CircularProgressIndicator(color = TalkieTerracotta)
            }
        } else if (book == null || page == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Text(stringResource(R.string.dict_no_results))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Single minimalist illustration strictly at the very top of the page
                BookSceneBanner(
                    theme = book.illustrationTheme,
                    compact = false
                )

                // Clean reading surface
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TalkieTerracotta.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "HSK ${book.hskLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TalkieTerracotta,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = book.titleHanzi,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        RubyChineseText(
                            segments = page.segments,
                            showPinyin = state.showPinyin,
                            selectedSegmentIndex = state.selectedSegmentIndex,
                            hanziFontSize = 26.sp,
                            pinyinFontSize = 13.sp,
                            onSegmentClick = { idx, _ -> viewModel.selectSegment(idx) }
                        )

                        AnimatedVisibility(visible = state.showTranslation) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = page.translation(state.language),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        // Audio narration row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { viewModel.playChineseText(page.hanzi, slow = false) },
                                colors = ButtonDefaults.buttonColors(containerColor = TalkieTerracotta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.reader_listen_page),
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.playChineseText(page.hanzi, slow = true) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SlowMotionVideo,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("0.6×", maxLines = 1)
                            }
                        }

                        Text(
                            text = stringResource(R.string.reader_tap_word_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Inline word preview popover with explicit "+ Tekrar Kartına Ekle" button
                AnimatedVisibility(visible = state.selectedSegmentIndex != null) {
                    val seg = state.selectedSegmentIndex?.let { page.segments.getOrNull(it) }
                    if (seg != null && !seg.isPunctuation) {
                        val dictEntry = remember(seg.hanzi) { viewModel.lookupDictionary(seg.hanzi) }
                        WordPreviewPopover(
                            segment = seg,
                            language = state.language,
                            isStarred = seg.hanzi in state.starredWords,
                            onToggleStar = { viewModel.toggleStar(seg) },
                            onDismiss = { viewModel.selectSegment(null) },
                            dictionaryEntry = dictEntry,
                            onSpeakClick = {
                                viewModel.playChineseText(seg.hanzi, slow = false, idPrefix = "book_word_")
                            },
                            onAiAnalysisClick = { viewModel.openWordAnalysis(seg) }
                        )
                    }
                }
            }
        }
    }

    state.analysisWord?.let { word ->
        WordAnalysisSheet(
            simplified = word,
            dictionaryEntry = state.analysisEntry,
            analysis = state.analysisResult,
            isLoading = state.isAnalysisLoading,
            errorMessage = state.analysisError,
            isStarred = word in state.starredWords,
            language = state.language,
            onPlayText = { text, slow -> viewModel.playChineseText(text, slow, idPrefix = "book_word_") },
            onToggleStar = { viewModel.toggleStarByWord(word) },
            onRetry = viewModel::retryWordAnalysis,
            onDismiss = viewModel::dismissWordAnalysis
        )
    }
}
