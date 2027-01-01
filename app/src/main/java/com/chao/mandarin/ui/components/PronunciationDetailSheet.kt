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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chao.mandarin.R
import com.chao.mandarin.core.chinese.ToneSandhiEngine
import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PronunciationDetailSheet(
    charScores: List<CharPronunciationScore>,
    initialIndex: Int = 0,
    hasUserRecording: Boolean,
    onPlayModelNormal: () -> Unit,
    onPlayModelSlow: () -> Unit,
    onPlayUserRecording: () -> Unit,
    onDismiss: () -> Unit
) {
    if (charScores.isEmpty()) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIdx by remember(initialIndex, charScores.size) {
        mutableIntStateOf(initialIndex.coerceIn(0, charScores.lastIndex))
    }
    val selected = charScores[selectedIdx]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.detail_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Horizontal character selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(charScores) { idx, item ->
                    val statusColor = scoreColor(item.status)
                    val isSel = idx == selectedIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSel) statusColor.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedIdx = idx }
                    ) {
                        Text(
                            text = item.char.toString(),
                            fontSize = 22.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = statusColor
                        )
                    }
                }
            }

            // Selected character diagnosis card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = selected.pinyin,
                            fontSize = 14.sp,
                            color = ChaoBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = selected.char.toString(),
                            fontSize = 38.sp,
                            color = scoreColor(selected.status),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.detail_expected_tone,
                                toneBadgeText(selected.expectedSpokenTone, selected.isHalfThird)
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val heardLabel = selected.heardTone?.let { toneBadgeText(it, false) }
                            ?: stringResource(R.string.detail_tone_unclear)
                        val mismatch = selected.heardTone != null && selected.heardTone != selected.expectedSpokenTone
                        Text(
                            text = stringResource(R.string.detail_heard_tone, heardLabel),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (mismatch) ChaoRed else ChaoGreen,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            selected.accuracyScore?.let {
                                ScoreMiniPill(stringResource(R.string.detail_accuracy_short, it), it)
                            }
                            selected.toneScore?.let {
                                ScoreMiniPill(stringResource(R.string.detail_tone_short, it), it)
                            }
                        }
                    }
                }
            }

            // Sandhi explanation if applied
            sandhiLabel(selected.sandhiRuleApplied, selected.isHalfThird)?.let { note ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ChaoBlue.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChaoBlue,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // F0 contour chart
            if (selected.contourPoints.isNotEmpty() || selected.idealContourPoints.isNotEmpty()) {
                ToneContourChart(
                    userContour = selected.contourPoints,
                    idealContour = selected.idealContourPoints,
                    status = selected.status,
                    sandhiBadge = selected.sandhiRuleApplied?.let { sandhiShortTag(it) }
                )
            } else {
                Text(
                    text = stringResource(R.string.detail_no_f0_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Side-by-side playback controls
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
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_model), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPlayModelSlow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_slow), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPlayUserRecording,
                    enabled = hasUserRecording,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_you), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ScoreMiniPill(label: String, score: Int) {
    val color = when {
        score >= 80 -> ChaoGreen
        score >= 60 -> ChaoAmber
        else -> ChaoRed
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun scoreColor(status: ScoreStatus): Color = when (status) {
    ScoreStatus.GOOD -> ChaoGreen
    ScoreStatus.UNCERTAIN -> ChaoAmber
    ScoreStatus.NEEDS_REVIEW -> ChaoRed
    ScoreStatus.UNSCORED -> ChaoBlue
}

fun toneBadgeText(tone: Int, isHalfThird: Boolean): String = when (tone) {
    1 -> "1 →"
    2 -> "2 ↗"
    3 -> if (isHalfThird) "3 (21 ↘)" else "3 ↘↗"
    4 -> "4 ↘"
    5 -> "5 ·"
    else -> "?"
}

internal fun sandhiShortTag(rule: String): String = when (rule) {
    ToneSandhiEngine.RULE_THIRD_TONE_SANDHI -> "3+3 → 2+3"
    ToneSandhiEngine.RULE_BU_SANDHI -> "不 → bú"
    ToneSandhiEngine.RULE_YI_BEFORE_T4 -> "一 → yí"
    ToneSandhiEngine.RULE_YI_BEFORE_T123 -> "一 → yì"
    else -> rule
}

@Composable
private fun sandhiLabel(rule: String?, isHalfThird: Boolean): String? = when {
    rule == ToneSandhiEngine.RULE_THIRD_TONE_SANDHI -> stringResource(R.string.sandhi_33)
    rule == ToneSandhiEngine.RULE_BU_SANDHI -> stringResource(R.string.sandhi_bu)
    rule == ToneSandhiEngine.RULE_YI_BEFORE_T4 -> stringResource(R.string.sandhi_yi_t4)
    rule == ToneSandhiEngine.RULE_YI_BEFORE_T123 -> stringResource(R.string.sandhi_yi_t123)
    isHalfThird -> stringResource(R.string.sandhi_half_third)
    else -> null
}
