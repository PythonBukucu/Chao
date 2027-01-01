package com.chao.mandarin.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.core.audio.MicVadPhase
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ReplySuggestion
import com.chao.mandarin.ui.components.PronunciationDetailSheet
import com.chao.mandarin.ui.components.RolePlayCorrectionBubble
import com.chao.mandarin.ui.components.RubyChineseText
import com.chao.mandarin.ui.components.TalkieAvatarBadge
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.components.VoiceActivityStatusBanner
import com.chao.mandarin.ui.components.WordAnalysisSheet
import com.chao.mandarin.ui.components.WordPreviewPopover
import com.chao.mandarin.ui.theme.AmoledSurfaceElevated
import com.chao.mandarin.ui.theme.ChaoAiBubble
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed
import com.chao.mandarin.ui.theme.TalkieTerracotta
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RolePlayScreen(
    onBack: () -> Unit,
    onOpenSummary: (sessionId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RolePlayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val isDarkAmoled = isTalkieDarkTheme()
    val aiBubbleColor = if (isDarkAmoled) AmoledSurfaceElevated else ChaoAiBubble

    val chineseMicPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startChineseMic() else viewModel.onPermissionDenied()
    }
    val nativeMicPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startNativeHelperMic() else viewModel.onPermissionDenied()
    }

    LaunchedEffect(state.messageRes, state.messageText) {
        val text = state.messageRes?.let { context.getString(it) } ?: state.messageText
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(state.messages.size, state.isAiTyping) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TalkieAvatarBadge(
                                size = 26.dp,
                                pose = TalkiePose.AVATAR,
                                accentColor = TalkieTerracotta
                            )
                            Text(
                                text = stringResource(R.string.rp_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${state.config.scene} · ${state.config.userRole} ↔ ${state.config.aiRole}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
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
                    // Finish & Summary icon
                    IconButton(
                        onClick = { viewModel.finalizeAndOpenSummary { onOpenSummary(state.sessionId) } },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = stringResource(R.string.summary_title),
                            tint = ChaoBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Checklist icon with task count badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.setChecklistSheetVisible(true) }
                            .padding(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = stringResource(R.string.rp_checklist_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            if (state.tasks.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "${state.completedTasksCount}/${state.tasks.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.completedTasksCount == state.tasks.size) ChaoGreen else ChaoBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Global Translation toggle
                    IconButton(
                        onClick = viewModel::toggleGlobalTranslation,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = stringResource(R.string.home_toggle_translation),
                            tint = if (state.showGlobalTranslation) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Global Pinyin toggle (ā)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (state.showPinyin) ChaoBlue.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable(onClick = viewModel::togglePinyin)
                    ) {
                        Text(
                            text = "ā",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.showPinyin) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                // Locked 💡 target sentence chip above mic
                AnimatedVisibility(visible = state.lockedTarget != null) {
                    state.lockedTarget?.let { target ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ChaoBlue.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.rp_locked_target_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChaoBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    RubyChineseText(
                                        segments = target.segments,
                                        showPinyin = true,
                                        hanziFontSize = 16.sp,
                                        pinyinFontSize = 10.sp
                                    )
                                }
                                IconButton(onClick = { viewModel.lockTargetSuggestion(null) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable 💡 Quick Reply Suggestions panel
                AnimatedVisibility(visible = state.showSuggestionsPanel) {
                    SuggestionsPanel(
                        suggestions = state.suggestions,
                        language = state.language,
                        showPinyin = state.showPinyin,
                        onPlay = { viewModel.playChineseTts(it, slow = false) },
                        onLockTarget = { viewModel.lockTargetSuggestion(it) },
                        onSendDirect = { viewModel.sendTypedMandarinTurn(it.hanzi) },
                        onClose = viewModel::toggleSuggestionsPanel
                    )
                }

                // Live VAD voice detection banner & waveform
                AnimatedVisibility(
                    visible = state.isRecordingChinese,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    VoiceActivityStatusBanner(
                        micLiveState = if (state.micLiveState.isRecording) state.micLiveState else MicLiveState(
                            isRecording = true,
                            phase = MicVadPhase.WAITING_FOR_VOICE,
                            visualLevel = state.amplitude
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // CHAO Role Play Bottom Bar (Screenshot #5): [A/中]  [Mic]  [💡]
                RolePlayBottomBar(
                    isRecording = state.isRecordingChinese,
                    isProcessing = state.isRecognizingStt,
                    amplitude = state.amplitude,
                    micLiveState = state.micLiveState,
                    suggestionsOpen = state.showSuggestionsPanel,
                    onNativeHelperClick = { viewModel.setNativeHelperVisible(true) },
                    onMicClick = {
                        if (state.isRecordingChinese) {
                            viewModel.stopChineseMicAndSendTurn()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) viewModel.startChineseMic()
                            else chineseMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSuggestionsClick = viewModel::toggleSuggestionsPanel
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    val showTranslation = msg.showTranslationOverride ?: state.showGlobalTranslation
                    if (msg.isUser) {
                        val selectedIdx = state.selectedPopoverKey
                            ?.takeIf { it.startsWith("${msg.id}_u_") }
                            ?.substringAfterLast("_")
                            ?.toIntOrNull()
                        RolePlayCorrectionBubble(
                            segments = msg.segments,
                            translation = msg.translation(state.language),
                            showPinyin = state.showPinyin,
                            showTranslation = showTranslation,
                            language = state.language,
                            overallScore = msg.overallScore,
                            correction = msg.correction,
                            hasAudioFile = !msg.localAudioPath.isNullOrBlank() || !msg.driveAudioFileId.isNullOrBlank(),
                            isEvaluatingAudio = msg.isEvaluatingAudio,
                            isCoachingLoading = msg.isCoachingLoading,
                            selectedSegmentIndex = selectedIdx,
                            onSegmentClick = { idx, seg ->
                                viewModel.selectWordForPopover("${msg.id}_u_$idx", seg, msg.hanzi)
                            },
                            onImprovedSegmentClick = { idx, seg ->
                                viewModel.selectWordForPopover(
                                    "${msg.id}_imp_$idx",
                                    seg,
                                    msg.correction?.improvedHanzi.orEmpty().ifBlank { msg.hanzi }
                                )
                            },
                            onPlayUserAudio = { viewModel.playMessageAudio(msg) },
                            onPlayImprovedAudio = { viewModel.playChineseTts(it, slow = false) },
                            onToggleBubbleTranslation = { viewModel.toggleBubbleTranslation(msg.id) },
                            onOpenScoreDetail = { viewModel.openScoreDetail(msg) }
                        )
                    } else {
                        val isLatestAi = state.latestAiMessage?.id == msg.id
                        val selectedIdx = state.selectedPopoverKey
                            ?.takeIf { it.startsWith("${msg.id}_a_") }
                            ?.substringAfterLast("_")
                            ?.toIntOrNull()
                        AiRolePlayBubble(
                            message = msg,
                            bubbleColor = aiBubbleColor,
                            showPinyin = state.showPinyin,
                            showTranslation = showTranslation,
                            translationText = msg.translation(state.language),
                            selectedSegmentIndex = selectedIdx,
                            isLatestAi = isLatestAi,
                            feedbackThumb = state.latestFeedbackThumb,
                            onSegmentClick = { idx, seg ->
                                viewModel.selectWordForPopover("${msg.id}_a_$idx", seg, msg.hanzi)
                            },
                            onPlayNormal = { viewModel.playChineseTts(msg.hanzi, slow = false) },
                            onPlaySlow = { viewModel.playChineseTts(msg.hanzi, slow = true) },
                            onToggleTranslation = { viewModel.toggleBubbleTranslation(msg.id) },
                            onThumbUp = { viewModel.setFeedbackThumb(1) },
                            onThumbDown = { viewModel.setFeedbackThumb(-1) },
                            onRegenerate = viewModel::regenerateLatestAiReply
                        )
                    }
                }

                if (state.isAiTyping) {
                    item(key = "ai_typing") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TalkieAvatarBadge(
                                size = 32.dp,
                                pose = TalkiePose.AVATAR
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = aiBubbleColor
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = ChaoBlue,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.rp_ai_thinking),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dark #1C1C1E dictionary popover (Screenshot #4)
            AnimatedVisibility(visible = state.selectedPopoverSegment != null) {
                state.selectedPopoverSegment?.let { seg ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        WordPreviewPopover(
                            segment = seg,
                            language = state.language,
                            isStarred = seg.hanzi in state.starredWords,
                            onToggleStar = { viewModel.toggleStar(seg) },
                            onDismiss = viewModel::dismissPopover,
                            dictionaryEntry = state.popoverDictionaryEntry,
                            onSpeakClick = { viewModel.playChineseTts(seg.hanzi, slow = false) },
                            onAiAnalysisClick = { viewModel.openWordAnalysis(seg) }
                        )
                    }
                }
            }
        }
    }

    // Mission Checklist Bottom Sheet
    if (state.showChecklistSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setChecklistSheetVisible(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.rp_checklist_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                state.tasks.forEach { task ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (task.isCompleted) ChaoGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = task.title(state.language),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (task.isCompleted) ChaoGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    // A/中 Native Language (TR/EN) & Keyboard Helper Sheet
    if (state.showNativeHelperSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setNativeHelperVisible(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.rp_helper_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.rp_helper_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnimatedVisibility(
                    visible = state.isRecordingNative,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    VoiceActivityStatusBanner(
                        micLiveState = if (state.micLiveState.isRecording) state.micLiveState else MicLiveState(
                            isRecording = true,
                            phase = MicVadPhase.WAITING_FOR_VOICE,
                            visualLevel = state.amplitude
                        )
                    )
                }

                OutlinedTextField(
                    value = state.nativeHelperInput,
                    onValueChange = viewModel::updateNativeHelperInput,
                    placeholder = { Text(stringResource(R.string.rp_helper_placeholder)) },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (state.isRecordingNative) {
                                    viewModel.stopNativeHelperMic()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) viewModel.startNativeHelperMic()
                                    else nativeMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (state.isRecordingNative) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.rp_helper_mic_label),
                                tint = if (state.isRecordingNative) ChaoRed else ChaoBlue
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::translateNativeHelperText,
                        enabled = state.nativeHelperInput.isNotBlank() && !state.isNativeHelperLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (state.isNativeHelperLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(stringResource(R.string.rp_helper_translate_btn), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.sendTypedMandarinTurn(state.nativeHelperInput) },
                        enabled = state.nativeHelperInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.rp_helper_send_direct), maxLines = 1)
                    }
                }

                state.nativeHelperResult?.let { helper ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ChaoBlue.copy(alpha = 0.09f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RubyChineseText(
                                segments = helper.segments,
                                showPinyin = true,
                                hanziFontSize = 20.sp,
                                pinyinFontSize = 11.sp
                            )
                            val tr = if (state.language == com.chao.mandarin.domain.model.AppLanguage.TURKISH) {
                                helper.translationTr.ifBlank { helper.translationEn }
                            } else {
                                helper.translationEn.ifBlank { helper.translationTr }
                            }
                            if (tr.isNotBlank()) {
                                Text(text = tr, style = MaterialTheme.typography.bodyMedium)
                            }
                            val note = if (state.language == com.chao.mandarin.domain.model.AppLanguage.TURKISH) {
                                helper.noteTr.ifBlank { helper.noteEn }
                            } else {
                                helper.noteEn.ifBlank { helper.noteTr }
                            }
                            if (note.isNotBlank()) {
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.playChineseTts(helper.mandarinHanzi, slow = false) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.lockTargetSuggestion(
                                            ReplySuggestion(
                                                id = "helper_${helper.mandarinHanzi.hashCode()}",
                                                hanzi = helper.mandarinHanzi,
                                                segments = helper.segments,
                                                translationTr = helper.translationTr,
                                                translationEn = helper.translationEn
                                            )
                                        )
                                        viewModel.setNativeHelperVisible(false)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.rp_suggestion_target), maxLines = 1)
                                }
                                Button(
                                    onClick = { viewModel.sendTypedMandarinTurn(helper.mandarinHanzi) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Tone & F0 Detail Bottom Sheet
    if (state.showDetailSheet && state.detailCharScores.isNotEmpty()) {
        PronunciationDetailSheet(
            charScores = state.detailCharScores,
            initialIndex = 0,
            hasUserRecording = !state.detailAudioPath.isNullOrBlank(),
            onPlayModelNormal = { viewModel.playChineseTts(state.detailReferenceText, slow = false) },
            onPlayModelSlow = { viewModel.playChineseTts(state.detailReferenceText, slow = true) },
            onPlayUserRecording = { viewModel.playLocalAudio(state.detailAudioPath) },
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
            onPlayText = viewModel::playChineseTts,
            onToggleStar = { viewModel.toggleStarByWord(word) },
            onRetry = viewModel::retryWordAnalysis,
            onDismiss = viewModel::dismissWordAnalysis
        )
    }
}

@Composable
private fun AiRolePlayBubble(
    message: RolePlayMessageUi,
    bubbleColor: Color,
    showPinyin: Boolean,
    showTranslation: Boolean,
    translationText: String,
    selectedSegmentIndex: Int?,
    isLatestAi: Boolean,
    feedbackThumb: Int,
    onSegmentClick: (Int, ChineseSegment) -> Unit,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
    onToggleTranslation: () -> Unit,
    onThumbUp: () -> Unit,
    onThumbDown: () -> Unit,
    onRegenerate: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TalkieAvatarBadge(
            size = 34.dp,
            pose = TalkiePose.AVATAR
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 18.dp,
                    bottomEnd = 18.dp,
                    bottomStart = 18.dp
                ),
                color = bubbleColor,
                modifier = Modifier.fillMaxWidth(0.96f)
            ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RubyChineseText(
                    segments = message.segments,
                    showPinyin = showPinyin,
                    selectedSegmentIndex = selectedSegmentIndex,
                    hanziFontSize = 23.sp,
                    pinyinFontSize = 12.sp,
                    onSegmentClick = onSegmentClick
                )

                if (showTranslation && translationText.isNotBlank()) {
                    Text(
                        text = translationText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Audio row: 🔊  🐢 0.6×  中/A
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TalkieTerracotta.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPlayNormal)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.action_listen),
                                tint = TalkieTerracotta,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_listen),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TalkieTerracotta
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPlaySlow)
                    ) {
                        Text(
                            text = "🐢 0.6×",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleTranslation)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = stringResource(R.string.home_toggle_translation),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (isLatestAi) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeedbackCircleButton(
                    selected = feedbackThumb == 1,
                    onClick = onThumbUp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = null,
                        tint = if (feedbackThumb == 1) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                FeedbackCircleButton(
                    selected = feedbackThumb == -1,
                    onClick = onThumbDown
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbDown,
                        contentDescription = null,
                        tint = if (feedbackThumb == -1) ChaoAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                FeedbackCircleButton(
                    selected = false,
                    onClick = onRegenerate
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.rp_regenerate),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun FeedbackCircleButton(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (selected) ChaoBlue.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            )
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun SuggestionsPanel(
    suggestions: List<ReplySuggestion>,
    language: com.chao.mandarin.domain.model.AppLanguage,
    showPinyin: Boolean,
    onPlay: (String) -> Unit,
    onLockTarget: (ReplySuggestion) -> Unit,
    onSendDirect: (ReplySuggestion) -> Unit,
    onClose: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.rp_suggestions_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ChaoBlue
                )
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            if (suggestions.isEmpty()) {
                Text(
                    text = stringResource(R.string.rp_suggestions_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                suggestions.forEach { sug ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RubyChineseText(
                                segments = sug.segments,
                                showPinyin = showPinyin,
                                hanziFontSize = 18.sp,
                                pinyinFontSize = 10.sp
                            )
                            Text(
                                text = sug.translation(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onPlay(sug.hanzi) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.action_model),
                                        tint = ChaoBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                TextButton(onClick = { onLockTarget(sug) }) {
                                    Text(stringResource(R.string.rp_suggestion_target), fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                TextButton(onClick = { onSendDirect(sug) }) {
                                    Text(stringResource(R.string.rp_suggestion_send), fontSize = 12.sp, color = ChaoBlue)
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
private fun RolePlayBottomBar(
    isRecording: Boolean,
    isProcessing: Boolean,
    amplitude: Float,
    micLiveState: MicLiveState,
    suggestionsOpen: Boolean,
    onNativeHelperClick: () -> Unit,
    onMicClick: () -> Unit,
    onSuggestionsClick: () -> Unit
) {
    val effectiveLevel = if (micLiveState.isRecording) micLiveState.visualLevel else amplitude
    val isSpeaking = isRecording && micLiveState.phase == MicVadPhase.SPEAKING
    val ringColor by animateColorAsState(
        targetValue = if (isSpeaking) ChaoGreen else ChaoRed,
        animationSpec = tween(durationMillis = 120),
        label = "rpMicRingColor"
    )
    val outerRingScale by animateFloatAsState(
        targetValue = if (isRecording) 1.0f + (effectiveLevel * 0.48f) else 1.0f,
        animationSpec = tween(durationMillis = 80),
        label = "rpMicOuterRing"
    )
    val innerRingScale by animateFloatAsState(
        targetValue = if (isRecording) 1.0f + (effectiveLevel * 0.28f) else 1.0f,
        animationSpec = tween(durationMillis = 80),
        label = "rpMicInnerRing"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 16.dp)
    ) {
        // Left A/中 Native helper button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = !isRecording && !isProcessing, onClick = onNativeHelperClick)
        ) {
            Text(
                text = "A中",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Center big mic button with dual voice-reactive pulsing rings
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(92.dp)
        ) {
            if (isRecording) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(outerRingScale)
                        .clip(CircleShape)
                        .background(ringColor.copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .scale(innerRingScale)
                        .clip(CircleShape)
                        .background(ringColor.copy(alpha = 0.28f))
                )
            } else if (!isProcessing) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(ChaoBlue.copy(alpha = 0.15f))
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) ringColor else ChaoBlue)
                    .clickable(enabled = !isProcessing, onClick = onMicClick)
            ) {
                when {
                    isProcessing -> CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    isRecording && micLiveState.hasDetectedSpeech -> Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.mic_stop),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    isRecording -> Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = stringResource(R.string.mic_stop),
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.mic_speak_chinese),
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        // Right 💡 Quick reply suggestions button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    if (suggestionsOpen) ChaoAmber.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .clickable(enabled = !isRecording && !isProcessing, onClick = onSuggestionsClick)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = stringResource(R.string.rp_suggestions_title),
                tint = if (suggestionsOpen) ChaoAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
