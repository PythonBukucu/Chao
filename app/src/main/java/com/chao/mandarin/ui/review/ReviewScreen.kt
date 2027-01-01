package com.chao.mandarin.ui.review

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.usecase.FsrsRating
import com.chao.mandarin.ui.components.PronunciationScoreBadge
import com.chao.mandarin.ui.components.TalkieEmptyStateCard
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.components.WordAnalysisSheet
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(
    onOpenDictionary: () -> Unit,
    onOpenToneCamp: () -> Unit,
    onOpenSessionSummary: (sessionId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReviewViewModel = hiltViewModel()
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

    val tabTitles = listOf(
        R.string.review_tab_cards,
        R.string.review_tab_mistakes,
        R.string.review_tab_sessions
    )

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.review_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.review_due_summary,
                        state.dueCards.size,
                        state.starredCards.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PrimaryTabRow(
                selectedTabIndex = state.selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ChaoBlue,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(state.selectedTab, matchContentSize = false),
                        color = ChaoBlue
                    )
                }
            ) {
                tabTitles.forEachIndexed { idx, labelRes ->
                    Tab(
                        selected = state.selectedTab == idx,
                        onClick = { viewModel.selectTab(idx) },
                        text = { Text(stringResource(labelRes), maxLines = 1) }
                    )
                }
            }

            when (state.selectedTab) {
                0 -> FlashcardsTab(
                    state = state,
                    onReveal = viewModel::revealAnswer,
                    onRate = viewModel::rateActiveCard,
                    onPlay = viewModel::playChineseTts,
                    onOpenAnalysis = { card -> viewModel.openWordAnalysis(card.simplified, card.pinyin) },
                    onToggleStar = viewModel::toggleStar,
                    onOpenDictionary = onOpenDictionary
                )
                1 -> MistakesMemoryTab(
                    state = state,
                    onRefreshCoachAnalysis = viewModel::refreshCoachAnalysis,
                    onOpenToneCamp = onOpenToneCamp
                )
                else -> SessionsArchiveTab(
                    sessions = state.sessions,
                    onOpenSessionSummary = onOpenSessionSummary
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    state.analysisWord?.let { word ->
        WordAnalysisSheet(
            simplified = word,
            dictionaryEntry = state.analysisEntry,
            analysis = state.analysisResult,
            isLoading = state.isAnalysisLoading,
            errorMessage = state.analysisError,
            isStarred = state.starredCards.any { it.simplified == word },
            language = state.language,
            onPlayText = viewModel::playChineseTts,
            onToggleStar = { viewModel.toggleStar(word) },
            onRetry = { viewModel.openWordAnalysis(word, forceRefresh = true) },
            onDismiss = viewModel::dismissWordAnalysis
        )
    }
}

@Composable
private fun FlashcardsTab(
    state: ReviewUiState,
    onReveal: () -> Unit,
    onRate: (FsrsRating) -> Unit,
    onPlay: (String, Boolean) -> Unit,
    onOpenAnalysis: (VocabCardEntity) -> Unit,
    onToggleStar: (String) -> Unit,
    onOpenDictionary: () -> Unit
) {
    val snapshot = state.memorySnapshot
    val masteryFraction = if (snapshot != null && snapshot.totalHsk1Count > 0) {
        snapshot.hsk1MasteredCount.toFloat() / snapshot.totalHsk1Count.toFloat()
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // HSK 1 mastery progress bar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.review_hsk_mastery_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${snapshot?.hsk1MasteredCount ?: 0} / ${snapshot?.totalHsk1Count ?: 160}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChaoBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { masteryFraction },
                        color = ChaoGreen,
                        trackColor = ChaoBlue.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }
            }
        }

        val activeCard = state.activeFlashcard
        if (activeCard != null) {
            item(key = "active_card") {
                FsrsActiveCard(
                    card = activeCard,
                    language = state.language,
                    isAnswerRevealed = state.isAnswerRevealed,
                    previews = state.intervalPreviews,
                    onReveal = onReveal,
                    onRate = onRate,
                    onPlay = onPlay,
                    onOpenAnalysis = { onOpenAnalysis(activeCard) }
                )
            }
        } else {
            item {
                val deckEmpty = state.starredCards.isEmpty()
                TalkieEmptyStateCard(
                    pose = if (deckEmpty) TalkiePose.HERO else TalkiePose.CELEBRATE,
                    badgeText = if (deckEmpty) null else stringResource(R.string.talkie_cheer_badge),
                    title = stringResource(
                        if (deckEmpty) R.string.review_empty_deck_title
                        else R.string.review_caught_up_title
                    ),
                    body = stringResource(
                        if (deckEmpty) R.string.review_empty_deck
                        else R.string.review_all_caught_up
                    ),
                    action = {
                        OutlinedButton(onClick = onOpenDictionary, shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(R.string.practice_hub_dict_cta))
                        }
                    }
                )
            }
        }

        if (state.starredCards.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.review_all_starred_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(state.starredCards, key = { it.simplified }) { card ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAnalysis(card) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(card.simplified, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(card.pinyin, fontSize = 12.sp, color = ChaoBlue)
                            }
                            Text(
                                text = if (state.language == AppLanguage.TURKISH) {
                                    card.meaningTr.ifBlank { card.meaningEn }
                                } else {
                                    card.meaningEn.ifBlank { card.meaningTr }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onPlay(card.simplified, false) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = ChaoBlue, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onToggleStar(card.simplified) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Star, null, tint = ChaoAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FsrsActiveCard(
    card: VocabCardEntity,
    language: AppLanguage,
    isAnswerRevealed: Boolean,
    previews: Map<FsrsRating, String>,
    onReveal: () -> Unit,
    onRate: (FsrsRating) -> Unit,
    onPlay: (String, Boolean) -> Unit,
    onOpenAnalysis: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Text(
                text = card.simplified,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onPlay(card.simplified, false) }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_model))
                }
                OutlinedButton(onClick = { onPlay(card.simplified, true) }, shape = RoundedCornerShape(10.dp)) {
                    Text("🐢 0.6×")
                }
            }

            if (!isAnswerRevealed) {
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.review_show_answer))
                }
            } else {
                Text(
                    text = card.pinyin,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ChaoBlue
                )
                Text(
                    text = if (language == AppLanguage.TURKISH) {
                        card.meaningTr.ifBlank { card.meaningEn }
                    } else {
                        card.meaningEn.ifBlank { card.meaningTr }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                if (card.exampleHanzi.isNotBlank()) {
                    Text(
                        text = card.exampleHanzi,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(onClick = onOpenAnalysis, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = ChaoBlue)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.home_demo_ai_analysis))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FsrsRatingButton(
                        label = stringResource(R.string.fsrs_again),
                        interval = previews[FsrsRating.AGAIN].orEmpty(),
                        color = ChaoRed,
                        onClick = { onRate(FsrsRating.AGAIN) },
                        modifier = Modifier.weight(1f)
                    )
                    FsrsRatingButton(
                        label = stringResource(R.string.fsrs_hard),
                        interval = previews[FsrsRating.HARD].orEmpty(),
                        color = ChaoAmber,
                        onClick = { onRate(FsrsRating.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                    FsrsRatingButton(
                        label = stringResource(R.string.fsrs_good),
                        interval = previews[FsrsRating.GOOD].orEmpty(),
                        color = ChaoGreen,
                        onClick = { onRate(FsrsRating.GOOD) },
                        modifier = Modifier.weight(1f)
                    )
                    FsrsRatingButton(
                        label = stringResource(R.string.fsrs_easy),
                        interval = previews[FsrsRating.EASY].orEmpty(),
                        color = ChaoBlue,
                        onClick = { onRate(FsrsRating.EASY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FsrsRatingButton(
    label: String,
    interval: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(interval, fontSize = 10.sp, color = color)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MistakesMemoryTab(
    state: ReviewUiState,
    onRefreshCoachAnalysis: () -> Unit,
    onOpenToneCamp: () -> Unit
) {
    val snapshot = state.memorySnapshot
    val summary = state.coachSummary
    val recurringPairs = snapshot?.topTonePairs?.filter { it.occurrences >= 2 }.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Holistic Talkie AI Coach Analysis (NO raw individual mistake rows!)
        if (!state.hasMistakeData || summary == null) {
            item {
                TalkieEmptyStateCard(
                    pose = TalkiePose.CELEBRATE,
                    badgeText = stringResource(R.string.coach_badge_silent),
                    title = stringResource(R.string.coach_empty_title),
                    body = stringResource(R.string.coach_empty_body)
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        com.chao.mandarin.ui.theme.TalkieTerracotta.copy(alpha = 0.28f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.chao.mandarin.ui.components.TalkieAvatarBadge(
                                size = 44.dp,
                                pose = TalkiePose.HERO,
                                accentColor = com.chao.mandarin.ui.theme.TalkieTerracotta
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = (if (summary.isAiGenerated) com.chao.mandarin.ui.theme.TalkieJade else com.chao.mandarin.ui.theme.TalkieTeal)
                                        .copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (summary.isAiGenerated) R.string.coach_badge_ai
                                            else R.string.coach_badge_local
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (summary.isAiGenerated) com.chao.mandarin.ui.theme.TalkieJade else com.chao.mandarin.ui.theme.TalkieTeal,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = summary.headline(state.language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (state.isCoachAnalyzing) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    color = ChaoBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = onRefreshCoachAnalysis,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Rounded.AutoAwesome,
                                        contentDescription = stringResource(R.string.coach_refresh_btn),
                                        tint = ChaoBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        CoachInsightBlock(
                            title = stringResource(R.string.coach_section_tone),
                            body = summary.toneAnalysis(state.language),
                            accent = com.chao.mandarin.ui.theme.TalkieJade
                        )
                        CoachInsightBlock(
                            title = stringResource(R.string.coach_section_grammar),
                            body = summary.grammarAnalysis(state.language),
                            accent = com.chao.mandarin.ui.theme.TalkieTeal
                        )
                        CoachInsightBlock(
                            title = stringResource(R.string.coach_section_next),
                            body = summary.nextFocus(state.language),
                            accent = com.chao.mandarin.ui.theme.TalkieTerracotta
                        )

                        Button(
                            onClick = onOpenToneCamp,
                            colors = ButtonDefaults.buttonColors(containerColor = com.chao.mandarin.ui.theme.TalkieJade),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.practice_hub_tone_camp_cta))
                        }
                    }
                }
            }
        }

        // Recurring tone-pair trends only (isolated 1-off slips stay hidden)
        if (recurringPairs.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.review_tone_pairs_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recurringPairs.forEach { stat ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ChaoRed.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = stat.pair,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChaoRed,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active i+1 AI Memory preview
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ChaoBlue.copy(alpha = 0.09f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Psychology, null, tint = ChaoBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.review_memory_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = stringResource(R.string.review_memory_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!snapshot?.targetVocab.isNullOrEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            snapshot!!.targetVocab.forEach { word ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = word,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ChaoBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

@Composable
private fun CoachInsightBlock(
    title: String,
    body: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SessionsArchiveTab(
    sessions: List<SessionEntity>,
    onOpenSessionSummary: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (sessions.isEmpty()) {
            item {
                TalkieEmptyStateCard(
                    pose = TalkiePose.HERO,
                    title = stringResource(R.string.review_no_sessions_title),
                    body = stringResource(R.string.review_no_sessions)
                )
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                val dateLabel = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(session.createdAtEpochMs))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSessionSummary(session.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        PronunciationScoreBadge(score = session.averageScore ?: 0)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = session.sceneTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${session.mode} · HSK ${session.hskLevel} · $dateLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (session.isOffloadedToDrive) Icons.Rounded.CloudDone else Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = if (session.isOffloadedToDrive) ChaoGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
