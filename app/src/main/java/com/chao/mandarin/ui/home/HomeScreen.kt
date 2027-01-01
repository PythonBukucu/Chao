package com.chao.mandarin.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.ui.components.PronunciationScoreBadge
import com.chao.mandarin.ui.components.RubyChineseText
import com.chao.mandarin.ui.components.TalkieMascotImage
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.components.WordAnalysisSheet
import com.chao.mandarin.ui.components.WordPreviewPopover
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoScoredBubble
import com.chao.mandarin.ui.theme.ChaoScoredBubbleDark
import com.chao.mandarin.ui.theme.TalkieHeroGradEndDark
import com.chao.mandarin.ui.theme.TalkieHeroGradEndLight
import com.chao.mandarin.ui.theme.TalkieHeroGradStartDark
import com.chao.mandarin.ui.theme.TalkieHeroGradStartLight
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.TalkieTeal
import com.chao.mandarin.ui.theme.TalkieTerracotta
import com.chao.mandarin.ui.theme.TalkieTerracottaDark
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenToneCamp: () -> Unit,
    onOpenFirstLesson: () -> Unit,
    onOpenRolePlay: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isDark = isTalkieDarkTheme()

    LaunchedEffect(state.messageRes, state.messageText) {
        val msg = state.messageRes?.let { context.getString(it) } ?: state.messageText
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Interactive demo replicating Talkie live pronunciation scoring: 他爸爸是中国人吗？ (Score 60)
    val demoSegments = remember { buildScreenshotDemoSegments() }
    var showPinyin by remember(state.showPinyinDefault) { mutableStateOf(state.showPinyinDefault) }
    var showTranslation by remember(state.showTranslationDefault) { mutableStateOf(state.showTranslationDefault) }
    var selectedWordIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Concept 3 Talkie Fox Hero Companion Card
        item {
            val isReady = state.isMinimumReady
            val heroBrush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(TalkieHeroGradStartDark, TalkieHeroGradEndDark)
                } else {
                    listOf(TalkieHeroGradStartLight, TalkieHeroGradEndLight)
                }
            )
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, TalkieTerracotta.copy(alpha = if (isDark) 0.30f else 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Top pill badges
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TalkieTerracotta
                            ) {
                                Text(
                                    text = "Talkie · HSK 0 → 1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TalkieJade.copy(alpha = if (isDark) 0.22f else 0.16f)
                            ) {
                                Text(
                                    text = "你好! Nǐ hǎo!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TalkieJade,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (isReady) TalkieJade else ChaoAmber).copy(alpha = 0.18f),
                                modifier = Modifier.clickable(onClick = onOpenSettings)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isReady) R.string.home_status_ready_pill
                                        else R.string.home_status_setup_pill
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isReady) TalkieJade else ChaoAmber,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Greeting + speech bubble + hero fox
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_talkie_welcome_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 4.dp,
                                        topEnd = 16.dp,
                                        bottomEnd = 16.dp,
                                        bottomStart = 16.dp
                                    ),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.78f else 0.92f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_talkie_welcome_speech),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            TalkieMascotImage(
                                pose = TalkiePose.HERO,
                                modifier = Modifier.size(116.dp)
                            )
                        }

                        // Quick CTA row
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenRolePlay,
                                colors = ButtonDefaults.buttonColors(containerColor = TalkieTerracotta),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.home_hero_cta_roleplay),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TalkieJade.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, TalkieJade.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable(onClick = onOpenToneCamp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = TalkieJade,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.home_hero_cta_tones),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TalkieJade,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Show API Setup callout card only when keys are missing
        if (!state.isMinimumReady) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ChaoAmber.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(1.dp, ChaoAmber.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = ChaoAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_api_banner_missing_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.home_api_banner_missing_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onOpenSettings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TalkieTerracotta
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(text = stringResource(R.string.home_open_settings))
                            }
                        }
                    }
                }
            }
        }

        // Talkie Concept 3 Interactive Live Pronunciation Preview Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TalkieJade.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(R.string.home_live_preview_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = TalkieJade,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.home_demo_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_demo_section_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Toggle pills mirroring CHAO top bar ā and 中/A icons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = showPinyin,
                            onClick = { showPinyin = !showPinyin },
                            label = { Text("ā  ${stringResource(R.string.home_toggle_pinyin)}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                                selectedLabelColor = ChaoBlue
                            )
                        )
                        FilterChip(
                            selected = showTranslation,
                            onClick = { showTranslation = !showTranslation },
                            label = { Text(stringResource(R.string.home_toggle_translation)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                                selectedLabelColor = ChaoBlue
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Greenish scored bubble + circular "60" score badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) ChaoScoredBubbleDark else ChaoScoredBubble
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                RubyChineseText(
                                    segments = demoSegments,
                                    showPinyin = showPinyin,
                                    selectedSegmentIndex = selectedWordIndex,
                                    onSegmentClick = { idx, _ ->
                                        selectedWordIndex = if (selectedWordIndex == idx) null else idx
                                    }
                                )
                                if (showTranslation) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.home_demo_translation),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))
                        PronunciationScoreBadge(score = 60)
                    }

                    AnimatedVisibility(visible = selectedWordIndex != null) {
                        val segment = selectedWordIndex?.let { demoSegments.getOrNull(it) }
                        if (segment != null) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                WordPreviewPopover(
                                    segment = segment,
                                    language = state.language,
                                    isStarred = segment.hanzi in state.starredWords,
                                    onToggleStar = { viewModel.toggleStar(segment) },
                                    onDismiss = { selectedWordIndex = null },
                                    dictionaryEntry = remember(segment.hanzi) {
                                        viewModel.lookupDictionary(segment.hanzi)
                                    },
                                    onSpeakClick = { viewModel.playChineseText(segment.hanzi, slow = false) },
                                    onAiAnalysisClick = {
                                        viewModel.openWordAnalysis(segment, sentenceContext = "他爸爸是中国人吗？")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Roadmap Module Cards
        item {
            Text(
                text = stringResource(R.string.home_roadmap_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item {
            ModulePreviewCard(
                icon = Icons.Rounded.GraphicEq,
                accentColor = TalkieJade,
                badge = stringResource(R.string.phase_badge_1),
                title = stringResource(R.string.home_module_tone_camp_title),
                description = stringResource(R.string.home_module_tone_camp_desc),
                actionLabel = stringResource(R.string.home_start_now),
                onClick = onOpenToneCamp
            )
        }
        item {
            ModulePreviewCard(
                icon = Icons.Rounded.School,
                accentColor = TalkieTerracotta,
                badge = stringResource(R.string.phase_badge_1),
                title = stringResource(R.string.home_module_guided_title),
                description = stringResource(R.string.home_module_guided_desc),
                actionLabel = stringResource(R.string.home_start_now),
                onClick = onOpenFirstLesson
            )
        }
        item {
            ModulePreviewCard(
                icon = Icons.Rounded.RecordVoiceOver,
                accentColor = TalkieTerracottaDark,
                badge = stringResource(R.string.phase_badge_2),
                title = stringResource(R.string.home_module_roleplay_title),
                description = stringResource(R.string.home_module_roleplay_desc),
                actionLabel = stringResource(R.string.home_start_now),
                onClick = onOpenRolePlay
            )
        }
        item {
            ModulePreviewCard(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                accentColor = TalkieTeal,
                badge = stringResource(R.string.phase_badge_3),
                title = stringResource(R.string.home_module_dict_title),
                description = stringResource(R.string.home_module_dict_desc),
                actionLabel = stringResource(R.string.home_start_now),
                onClick = onOpenDictionary
            )
        }
        item {
            ModulePreviewCard(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                accentColor = TalkieJade,
                badge = "HSK 1–2",
                title = stringResource(R.string.home_module_library_title),
                description = stringResource(R.string.home_module_library_desc),
                actionLabel = stringResource(R.string.home_start_now),
                onClick = onOpenLibrary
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
            isStarred = word in state.starredWords,
            language = state.language,
            onPlayText = viewModel::playChineseText,
            onToggleStar = { viewModel.toggleStarByWord(word) },
            onRetry = viewModel::retryWordAnalysis,
            onDismiss = viewModel::dismissWordAnalysis
        )
    }
}

@Composable
private fun ModulePreviewCard(
    icon: ImageVector,
    accentColor: Color,
    badge: String,
    title: String,
    description: String,
    actionLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .background(accentColor.copy(alpha = 0.13f), RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (actionLabel != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun buildScreenshotDemoSegments(): List<ChineseSegment> = listOf(
    ChineseSegment(
        hanzi = "他",
        pinyin = "Tā",
        lexicalTones = listOf(1),
        glossTr = "o (erkek)",
        glossEn = "he / him",
        charScores = listOf(CharPronunciationScore('他', "tā", 1, 1, 1, 92, status = ScoreStatus.GOOD))
    ),
    ChineseSegment(
        hanzi = "爸爸",
        pinyin = "bàba",
        lexicalTones = listOf(4, 5),
        glossTr = "baba",
        glossEn = "father / dad",
        charScores = listOf(
            CharPronunciationScore('爸', "bà", 4, 4, 4, 88, status = ScoreStatus.GOOD),
            CharPronunciationScore('爸', "ba", 5, 5, 5, 86, status = ScoreStatus.GOOD)
        )
    ),
    ChineseSegment(
        hanzi = "是",
        pinyin = "shì",
        lexicalTones = listOf(4),
        glossTr = "olmak (isim cümlesi)",
        glossEn = "to be (is / am / are)",
        charScores = listOf(CharPronunciationScore('是', "shì", 4, 4, 2, 48, status = ScoreStatus.NEEDS_REVIEW))
    ),
    ChineseSegment(
        hanzi = "中国",
        pinyin = "Zhōngguó",
        lexicalTones = listOf(1, 2),
        glossTr = "Çin",
        glossEn = "China",
        charScores = listOf(
            CharPronunciationScore('中', "zhōng", 1, 1, 1, 90, status = ScoreStatus.GOOD),
            CharPronunciationScore('国', "guó", 2, 2, 2, 85, status = ScoreStatus.GOOD)
        )
    ),
    ChineseSegment(
        hanzi = "人",
        pinyin = "rén",
        lexicalTones = listOf(2),
        glossTr = "insan / kişi",
        glossEn = "person / people",
        charScores = listOf(CharPronunciationScore('人', "rén", 2, 2, 2, 89, status = ScoreStatus.GOOD))
    ),
    ChineseSegment(
        hanzi = "吗",
        pinyin = "ma",
        lexicalTones = listOf(5),
        glossTr = "soru eki (mi / mı)",
        glossEn = "yes/no question particle",
        charScores = listOf(CharPronunciationScore('吗', "ma", 5, 5, 1, 52, status = ScoreStatus.NEEDS_REVIEW))
    ),
    ChineseSegment(
        hanzi = "？",
        pinyin = "",
        isPunctuation = true
    )
)
