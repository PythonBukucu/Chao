package com.chao.mandarin.ui.tonecamp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.data.repository.ToneCampCategory
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.ui.components.MicActionBar
import com.chao.mandarin.ui.components.PronunciationDetailSheet
import com.chao.mandarin.ui.components.PronunciationScoreBadge
import com.chao.mandarin.ui.components.RubyChineseText
import com.chao.mandarin.ui.components.TalkieAvatarBadge
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.components.ToneContourChart
import com.chao.mandarin.ui.components.sandhiShortTag
import com.chao.mandarin.ui.components.toneBadgeText
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed
import com.chao.mandarin.ui.theme.ChaoScoredBubble
import com.chao.mandarin.ui.theme.ChaoScoredBubbleDark
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.TalkieTerracotta
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToneCampScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ToneCampViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isDarkAmoled = isTalkieDarkTheme()

    LaunchedEffect(state.messageRes, state.messageText) {
        val text = state.messageRes?.let { context.getString(it) } ?: state.messageText
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
        }
    }

    val categories = ToneCampCategory.entries
    val selectedTabIndex = categories.indexOf(state.selectedCategory).coerceAtLeast(0)
    val card = state.currentCard
    val eval = state.evaluation
    val allCharScores = remember(eval) {
        eval?.scoredSegments?.flatMap { it.charScores }.orEmpty()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.tone_camp_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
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
                    TextButton(onClick = viewModel::toggleVoiceGender) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = ChaoBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (state.voiceGender == VoiceGender.FEMALE) R.string.voice_female
                                else R.string.voice_male
                            ),
                            color = ChaoBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            MicActionBar(
                isRecording = state.isRecording,
                isProcessing = state.isProcessing,
                amplitude = state.amplitude,
                micLiveState = state.micLiveState,
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecordingAndEvaluate,
                onPermissionDenied = viewModel::onPermissionDenied,
                onSkipOrNext = if (state.cardIndex < state.cards.lastIndex) viewModel::nextCard else null,
                skipLabelRes = R.string.action_next
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ChaoBlue,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTabIndex, matchContentSize = false),
                        color = ChaoBlue
                    )
                }
            ) {
                categories.forEachIndexed { idx, category ->
                    val labelRes = when (category) {
                        ToneCampCategory.TONES_BASIC -> R.string.tone_camp_tab_basic
                        ToneCampCategory.TONE_PAIRS -> R.string.tone_camp_tab_pairs
                        ToneCampCategory.TRICKY_SOUNDS -> R.string.tone_camp_tab_tricky
                    }
                    Tab(
                        selected = idx == selectedTabIndex,
                        onClick = { viewModel.selectCategory(category) },
                        text = {
                            Text(
                                text = stringResource(labelRes),
                                fontWeight = if (idx == selectedTabIndex) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!state.hasAzureSpeech) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ChaoBlue.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ChaoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.tone_camp_local_mode_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (card != null) {
                    // Prev / Counter / Next header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = viewModel::prevCard,
                            enabled = state.cardIndex > 0
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.action_prev)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.tone_camp_card_counter,
                                    state.cardIndex + 1,
                                    state.cards.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = viewModel::nextCard,
                            enabled = state.cardIndex < state.cards.lastIndex
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.action_next)
                            )
                        }
                    }

                    // Main drill card
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TalkieTerracotta
                            ) {
                                Text(
                                    text = card.patternLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                            val displaySegments = eval?.scoredSegments ?: card.segments
                            RubyChineseText(
                                segments = displaySegments,
                                showPinyin = true,
                                hanziFontSize = 44.sp,
                                pinyinFontSize = 18.sp,
                                onSegmentClick = { _, _ ->
                                    if (eval != null) viewModel.openDetailSheet(0)
                                }
                            )

                            Text(
                                text = card.translation(state.language),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Talkie coach tip pill with listening fox avatar
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = TalkieJade.copy(alpha = if (isDarkAmoled) 0.14f else 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    TalkieAvatarBadge(
                                        size = 36.dp,
                                        pose = TalkiePose.LISTENING,
                                        accentColor = TalkieJade
                                    )
                                    Text(
                                        text = card.tip(state.language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { viewModel.playModel(slow = false) },
                                    enabled = !state.isSynthesizing,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (state.isSynthesizing && state.playingId == null) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_model))
                                }
                                OutlinedButton(
                                    onClick = { viewModel.playModel(slow = true) },
                                    enabled = !state.isSynthesizing,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Rounded.SlowMotionVideo,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_slow))
                                }
                            }
                        }
                    }

                    // Evaluation score card + live F0 chart
                    if (eval != null && allCharScores.isNotEmpty()) {
                        val primary = allCharScores.first()
                        val bubbleColor = if (isDarkAmoled) ChaoScoredBubbleDark else ChaoScoredBubble
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = bubbleColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openDetailSheet(0) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val expected = toneBadgeText(primary.expectedSpokenTone, primary.isHalfThird)
                                        val heard = primary.heardTone?.let { toneBadgeText(it, false) }
                                            ?: stringResource(R.string.detail_tone_unclear)
                                        val mismatch = primary.heardTone != null &&
                                            primary.heardTone != primary.expectedSpokenTone
                                        Text(
                                            text = stringResource(R.string.detail_expected_tone, expected),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.detail_heard_tone, heard),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (mismatch) ChaoRed else ChaoGreen,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = stringResource(
                                                if (eval.usedAzureSpeech) R.string.guided_audio_mode_azure
                                                else R.string.guided_audio_mode_local
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    PronunciationScoreBadge(score = eval.overallScore)
                                }

                                ToneContourChart(
                                    userContour = primary.contourPoints,
                                    idealContour = primary.idealContourPoints,
                                    status = primary.status,
                                    sandhiBadge = primary.sandhiRuleApplied?.let(::sandhiShortTag)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = viewModel::playUserRecording,
                                        enabled = state.lastRecordingFile != null,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_you))
                                    }
                                    Text(
                                        text = stringResource(R.string.guided_tap_badge_hint),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showDetailSheet && allCharScores.isNotEmpty()) {
        PronunciationDetailSheet(
            charScores = allCharScores,
            initialIndex = state.selectedCharIndex,
            hasUserRecording = state.lastRecordingFile != null,
            onPlayModelNormal = { viewModel.playModel(slow = false) },
            onPlayModelSlow = { viewModel.playModel(slow = true) },
            onPlayUserRecording = viewModel::playUserRecording,
            onDismiss = viewModel::dismissDetailSheet
        )
    }
}
