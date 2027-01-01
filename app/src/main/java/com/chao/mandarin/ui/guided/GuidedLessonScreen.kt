package com.chao.mandarin.ui.guided

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.chao.mandarin.data.repository.FillChoice
import com.chao.mandarin.data.repository.GuidedStep
import com.chao.mandarin.data.repository.GuidedStepType
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.ui.components.MicActionBar
import com.chao.mandarin.ui.components.PronunciationDetailSheet
import com.chao.mandarin.ui.components.PronunciationScoreBadge
import com.chao.mandarin.ui.components.RubyChineseText
import com.chao.mandarin.ui.components.TalkieAvatarBadge
import com.chao.mandarin.ui.components.TalkieMascotImage
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.components.WordAnalysisSheet
import com.chao.mandarin.ui.components.WordPreviewPopover
import com.chao.mandarin.ui.theme.AmoledSurfaceElevated
import com.chao.mandarin.ui.theme.ChaoAiBubble
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoPopoverDark
import com.chao.mandarin.ui.theme.ChaoRed
import com.chao.mandarin.ui.theme.ChaoScoredBubble
import com.chao.mandarin.ui.theme.ChaoScoredBubbleDark
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedLessonScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GuidedLessonViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    val isDarkAmoled = isTalkieDarkTheme()
    val aiBubbleColor = if (isDarkAmoled) AmoledSurfaceElevated else ChaoAiBubble
    val scoredBubbleColor = if (isDarkAmoled) ChaoScoredBubbleDark else ChaoScoredBubble
    val fillChipBg = if (isDarkAmoled) ChaoBlue.copy(alpha = 0.16f) else Color(0xFFFFF1E2)

    LaunchedEffect(state.messageRes, state.messageText) {
        val text = state.messageRes?.let { context.getString(it) } ?: state.messageText
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
        }
    }

    val eval = state.currentEvaluation
    val allCharScores = remember(eval) {
        eval?.scoredSegments?.flatMap { it.charScores }.orEmpty()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    color = ChaoBlue,
                    trackColor = ChaoBlue.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.action_prev),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Dark pill "View text / Hide text" matching CHAO screenshot #1/#2
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (state.showPromptText) ChaoPopoverDark else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable(onClick = viewModel::togglePromptText)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = if (state.showPromptText) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (state.showPromptText) R.string.action_hide_text
                                    else R.string.action_view_text
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.showPromptText) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Translation toggle (中/A)
                    Surface(
                        shape = CircleShape,
                        color = if (state.showTranslation) ChaoBlue.copy(alpha = 0.14f) else Color.Transparent,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = viewModel::toggleTranslation)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = stringResource(R.string.home_toggle_translation),
                                tint = if (state.showTranslation) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Pinyin toggle (ā)
                    Surface(
                        shape = CircleShape,
                        color = if (state.showPinyin) ChaoBlue.copy(alpha = 0.14f) else Color.Transparent,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = viewModel::togglePinyin)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "ā",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.showPinyin) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Overflow menu for Female / Male voice
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${stringResource(R.string.voice_female)}" +
                                            if (state.voiceGender == VoiceGender.FEMALE) " ✓" else ""
                                    )
                                },
                                onClick = {
                                    viewModel.setVoiceGender(VoiceGender.FEMALE)
                                    showOverflowMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${stringResource(R.string.voice_male)}" +
                                            if (state.voiceGender == VoiceGender.MALE) " ✓" else ""
                                    )
                                },
                                onClick = {
                                    viewModel.setVoiceGender(VoiceGender.MALE)
                                    showOverflowMenu = false
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!state.isComplete && state.currentStep != null) {
                MicActionBar(
                    isRecording = state.isRecording,
                    isProcessing = state.isProcessing,
                    amplitude = state.amplitude,
                    micLiveState = state.micLiveState,
                    onStartRecording = viewModel::startRecording,
                    onStopRecording = viewModel::stopRecordingAndEvaluate,
                    onPermissionDenied = viewModel::onPermissionDenied,
                    onSkipOrNext = viewModel::nextOrSkipStep,
                    skipLabelRes = if (eval != null) R.string.action_next else R.string.action_skip,
                    micEnabled = state.canSpeakCurrentStep
                )
            }
        }
    ) { innerPadding ->
        if (state.isComplete) {
            LessonSummaryContent(
                state = state,
                onRetry = viewModel::retryLesson,
                onBackToHub = onBack,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
            return@Scaffold
        }

        val step = state.currentStep ?: return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // AI Teacher Prompt Bubble with Talkie avatar
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TalkieAvatarBadge(
                    size = 34.dp,
                    pose = TalkiePose.AVATAR
                )
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
                    color = aiBubbleColor,
                    modifier = Modifier.weight(1f)
                ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (state.showPromptText) {
                        RubyChineseText(
                            segments = step.promptHanziSegments,
                            showPinyin = state.showPinyin,
                            hanziFontSize = 19.sp,
                            pinyinFontSize = 11.sp
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.guided_hidden_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.showTranslation) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = step.promptText(state.language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        MiniAudioIcon(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = stringResource(R.string.action_listen),
                            onClick = { viewModel.playChineseText(step.promptPlainText, slow = false, isPrompt = true) }
                        )
                        MiniAudioIcon(
                            icon = Icons.Rounded.SlowMotionVideo,
                            label = stringResource(R.string.action_slow),
                            onClick = { viewModel.playChineseText(step.promptPlainText, slow = true, isPrompt = true) }
                        )
                        MiniAudioIcon(
                            icon = Icons.Rounded.Translate,
                            label = stringResource(R.string.home_toggle_translation),
                            onClick = viewModel::toggleTranslation
                        )
                    }
                }
                }
            }

            // Target / Fill-in-the-blank Card
            TargetSentenceCard(
                step = step,
                state = state,
                fillChipBg = fillChipBg,
                onChoiceClick = viewModel::selectFillChoice,
                onSegmentClick = { idx, seg ->
                    viewModel.selectWordForPopover("target_$idx", seg)
                },
                onPlayNormal = { viewModel.playChineseText(step.targetPlainText, slow = false) },
                onPlaySlow = { viewModel.playChineseText(step.targetPlainText, slow = true) }
            )

            // Post-recording user scored bubble (matching screenshot #1)
            if (eval != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
                        color = scoredBubbleColor,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            RubyChineseText(
                                segments = eval.scoredSegments,
                                showPinyin = state.showPinyin,
                                hanziFontSize = 23.sp,
                                pinyinFontSize = 12.sp,
                                onSegmentClick = { idx, seg ->
                                    viewModel.selectWordForPopover("scored_$idx", seg)
                                }
                            )
                            if (state.showTranslation) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = step.translation(state.language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MiniAudioIcon(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    label = stringResource(R.string.action_model),
                                    onClick = { viewModel.playChineseText(step.targetPlainText, slow = false) }
                                )
                                MiniAudioIcon(
                                    icon = Icons.Rounded.SlowMotionVideo,
                                    label = stringResource(R.string.action_slow),
                                    onClick = { viewModel.playChineseText(step.targetPlainText, slow = true) }
                                )
                                MiniAudioIcon(
                                    icon = Icons.Rounded.GraphicEq,
                                    label = stringResource(R.string.action_you),
                                    enabled = state.lastRecordingFile != null,
                                    onClick = viewModel::playUserRecording
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    if (eval.usedAzureSpeech) R.string.guided_audio_mode_azure
                                    else R.string.guided_audio_mode_local
                                ) + " · " + stringResource(R.string.guided_tap_badge_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))
                    PronunciationScoreBadge(
                        score = eval.overallScore,
                        modifier = Modifier.clickable { viewModel.openDetailSheet(0) }
                    )
                }
            }

            // Dark #1C1C1E dictionary popover (matching screenshot #4)
            AnimatedVisibility(visible = state.selectedPopoverSegment != null) {
                val seg = state.selectedPopoverSegment
                if (seg != null) {
                    WordPreviewPopover(
                        segment = seg,
                        language = state.language,
                        isStarred = seg.hanzi in state.starredWords,
                        onToggleStar = { viewModel.toggleStar(seg) },
                        onDismiss = viewModel::dismissPopover,
                        dictionaryEntry = state.popoverDictionaryEntry,
                        onSpeakClick = { viewModel.playChineseText(seg.hanzi, slow = false) },
                        onAiAnalysisClick = { viewModel.openWordAnalysis(seg) }
                    )
                }
            }
        }
    }

    if (state.showDetailSheet && allCharScores.isNotEmpty()) {
        PronunciationDetailSheet(
            charScores = allCharScores,
            initialIndex = state.detailInitialIndex,
            hasUserRecording = state.lastRecordingFile != null,
            onPlayModelNormal = {
                state.currentStep?.let { viewModel.playChineseText(it.targetPlainText, slow = false) }
            },
            onPlayModelSlow = {
                state.currentStep?.let { viewModel.playChineseText(it.targetPlainText, slow = true) }
            },
            onPlayUserRecording = viewModel::playUserRecording,
            onDismiss = viewModel::dismissDetailSheet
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
            onPlayText = { text, slow -> viewModel.playChineseText(text, slow) },
            onToggleStar = { viewModel.toggleStarByWord(word) },
            onRetry = viewModel::retryWordAnalysis,
            onDismiss = viewModel::dismissWordAnalysis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetSentenceCard(
    step: GuidedStep,
    state: GuidedLessonUiState,
    fillChipBg: Color,
    onChoiceClick: (FillChoice) -> Unit,
    onSegmentClick: (Int, ChineseSegment) -> Unit,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit
) {
    val showBlank = step.type == GuidedStepType.FILL_IN_AND_SPEAK &&
        step.blankSegmentIndex != null &&
        !state.isChoiceCorrect

    val renderedSegments = remember(step, showBlank) {
        if (!showBlank) {
            step.targetSegments
        } else {
            step.targetSegments.mapIndexed { idx, seg ->
                if (idx == step.blankSegmentIndex) {
                    ChineseSegment(hanzi = "　　", pinyin = "?", isPunctuation = false)
                } else {
                    seg
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RubyChineseText(
                segments = renderedSegments,
                showPinyin = state.showPinyin,
                hanziFontSize = 25.sp,
                pinyinFontSize = 13.sp,
                underlineColor = if (showBlank) ChaoBlue.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                onSegmentClick = { idx, seg ->
                    if (!showBlank || idx != step.blankSegmentIndex) {
                        onSegmentClick(idx, seg)
                    }
                }
            )

            if (state.showTranslation) {
                Text(
                    text = step.translation(state.language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (step.type == GuidedStepType.FILL_IN_AND_SPEAK && !state.isChoiceCorrect) {
                Text(
                    text = stringResource(R.string.guided_fill_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = ChaoBlue
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    step.choices.forEach { choice ->
                        val isWrongSelection = state.isChoiceWrong && state.selectedChoiceHanzi == choice.hanzi
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isWrongSelection) ChaoRed.copy(alpha = 0.14f) else fillChipBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isWrongSelection) ChaoRed else ChaoBlue.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.clickable { onChoiceClick(choice) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = choice.pinyin,
                                    fontSize = 12.sp,
                                    color = if (isWrongSelection) ChaoRed else ChaoBlue
                                )
                                Text(
                                    text = choice.hanzi,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isWrongSelection) ChaoRed else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MiniAudioIcon(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = stringResource(R.string.action_model),
                        onClick = onPlayNormal
                    )
                    MiniAudioIcon(
                        icon = Icons.Rounded.SlowMotionVideo,
                        label = stringResource(R.string.action_slow),
                        onClick = onPlaySlow
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniAudioIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonSummaryContent(
    state: GuidedLessonUiState,
    onRetry: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        TalkieMascotImage(
            pose = TalkiePose.CELEBRATE,
            modifier = Modifier.size(124.dp)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = TalkieJade.copy(alpha = 0.14f)
        ) {
            Text(
                text = stringResource(R.string.talkie_cheer_badge),
                style = MaterialTheme.typography.labelMedium,
                color = TalkieJade,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
        Text(
            text = stringResource(R.string.guided_summary_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        state.lesson?.let {
            Text(
                text = it.title(state.language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                PronunciationScoreBadge(score = state.averageScore)
                Text(
                    text = stringResource(R.string.guided_summary_avg, state.averageScore),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(
                        R.string.guided_summary_steps,
                        state.stepScores.size,
                        state.totalSteps
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                if (state.weakChars.isEmpty()) {
                    Text(
                        text = stringResource(R.string.guided_summary_all_great),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChaoGreen,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Text(
                        text = stringResource(R.string.guided_summary_weak_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.weakChars.forEach { weak ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ChaoRed.copy(alpha = 0.12f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = weak.pinyin,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChaoRed
                                    )
                                    Text(
                                        text = weak.char.toString(),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ChaoRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.action_retry))
            }
            Button(
                onClick = onBackToHub,
                colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.guided_back_to_hub))
            }
        }
    }
}
