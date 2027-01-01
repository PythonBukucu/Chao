package com.chao.mandarin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.domain.usecase.SpeechEvaluationOutput
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.TalkieTerracotta

/**
 * Interactive Dictionary word pronunciation & tone scoring bottom sheet powered by
 * Smart VAD + Azure Pronunciation Assessment + Kotlin pYIN F0 pitch contour.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordPronunciationSheet(
    entry: DictionaryEntry,
    defaultSegments: List<ChineseSegment>,
    language: AppLanguage,
    isStarred: Boolean,
    isRecording: Boolean,
    isProcessing: Boolean,
    amplitude: Float,
    micLiveState: MicLiveState,
    evaluation: SpeechEvaluationOutput?,
    hasUserRecording: Boolean,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPermissionDenied: () -> Unit,
    onPlayModelNormal: () -> Unit,
    onPlayModelSlow: () -> Unit,
    onPlayUserRecording: () -> Unit,
    onToggleStar: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val charScores = remember(evaluation) {
        evaluation?.scoredSegments?.flatMap { it.charScores }.orEmpty()
    }
    var selectedCharIdx by remember(charScores.size, entry.simplified) {
        mutableIntStateOf(0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Talkie listening badge, HSK badge, and star toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TalkieAvatarBadge(
                    size = 38.dp,
                    pose = TalkiePose.LISTENING,
                    accentColor = TalkieJade
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dict_practice_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    entry.hskLevel?.let { lvl ->
                        Text(
                            text = "HSK $lvl",
                            style = MaterialTheme.typography.labelSmall,
                            color = TalkieTerracotta,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (isStarred) ChaoAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Main word display with per-character coloring once evaluated
            val displaySegments = evaluation?.scoredSegments ?: defaultSegments
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 14.dp)
                ) {
                    RubyChineseText(
                        segments = displaySegments,
                        showPinyin = true,
                        hanziFontSize = 42.sp,
                        pinyinFontSize = 17.sp
                    )
                    Text(
                        text = entry.localizedMeaning(language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    if (language == AppLanguage.TURKISH && entry.turkishGloss.isNotBlank() && entry.englishGloss.isNotBlank()) {
                        Text(
                            text = entry.englishGloss,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Audio playback row: Model | 0.6x | You
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onPlayModelNormal,
                    colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_model), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPlayModelSlow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SlowMotionVideo, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_slow), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPlayUserRecording,
                    enabled = hasUserRecording,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_you), maxLines = 1)
                }
            }

            // Evaluation results + F0 contour chart
            if (evaluation != null && charScores.isNotEmpty()) {
                val safeIdx = selectedCharIdx.coerceIn(0, charScores.lastIndex)
                val selected = charScores[safeIdx]
                val toneColor = when (selected.status) {
                    ScoreStatus.GOOD -> ChaoGreen
                    ScoreStatus.UNCERTAIN -> ChaoAmber
                    ScoreStatus.NEEDS_REVIEW -> ChaoRed
                    ScoreStatus.UNSCORED -> ChaoBlue
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = stringResource(
                                        R.string.detail_expected_tone,
                                        toneBadgeText(selected.expectedSpokenTone, selected.isHalfThird)
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val heardLabel = selected.heardTone?.let { toneBadgeText(it, false) }
                                    ?: stringResource(R.string.detail_tone_unclear)
                                val mismatch = selected.heardTone != null &&
                                    selected.heardTone != selected.expectedSpokenTone
                                Text(
                                    text = stringResource(R.string.detail_heard_tone, heardLabel),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (mismatch) ChaoRed else ChaoGreen,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = stringResource(
                                        if (evaluation.usedAzureSpeech) R.string.guided_audio_mode_azure
                                        else R.string.guided_audio_mode_local
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PronunciationScoreBadge(score = evaluation.overallScore)
                        }

                        if (charScores.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(charScores) { idx, cs ->
                                    val cColor = when (cs.status) {
                                        ScoreStatus.GOOD -> ChaoGreen
                                        ScoreStatus.UNCERTAIN -> ChaoAmber
                                        ScoreStatus.NEEDS_REVIEW -> ChaoRed
                                        ScoreStatus.UNSCORED -> ChaoBlue
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (idx == safeIdx) cColor.copy(alpha = 0.24f)
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .clickable { selectedCharIdx = idx }
                                    ) {
                                        Text(
                                            text = cs.char.toString(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cColor
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            selected.accuracyScore?.let {
                                Surface(shape = RoundedCornerShape(8.dp), color = toneColor.copy(alpha = 0.14f)) {
                                    Text(
                                        text = stringResource(R.string.detail_accuracy_short, it),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = toneColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            selected.toneScore?.let {
                                Surface(shape = RoundedCornerShape(8.dp), color = toneColor.copy(alpha = 0.14f)) {
                                    Text(
                                        text = stringResource(R.string.detail_tone_short, it),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = toneColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (selected.contourPoints.isNotEmpty() || selected.idealContourPoints.isNotEmpty()) {
                            ToneContourChart(
                                userContour = selected.contourPoints,
                                idealContour = selected.idealContourPoints,
                                status = selected.status,
                                sandhiBadge = selected.sandhiRuleApplied?.let(::sandhiShortTag)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Smart VAD Mic Action Bar
            MicActionBar(
                isRecording = isRecording,
                isProcessing = isProcessing,
                amplitude = amplitude,
                micLiveState = micLiveState,
                onStartRecording = onStartRecording,
                onStopRecording = onStopRecording,
                onPermissionDenied = onPermissionDenied
            )
        }
    }
}
