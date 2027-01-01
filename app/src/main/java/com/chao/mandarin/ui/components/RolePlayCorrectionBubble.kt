package com.chao.mandarin.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.CorrectionSeverity
import com.chao.mandarin.domain.model.GrammarCorrection
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoUserBubble
import com.chao.mandarin.ui.theme.TalkieTeal
import com.chao.mandarin.ui.theme.TalkieUserBubbleDark
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

/**
 * Right-aligned Talkie user Role Play bubble with:
 * - Amber "!" badge for genuine errors or Teal "✦" badge for naturalness polish
 * - Optional circular 0–100 pronunciation score badge
 * - Improvement suggestions + expandable "Detailed explanation ⌄" accordion
 */
@Composable
fun RolePlayCorrectionBubble(
    segments: List<ChineseSegment>,
    translation: String,
    showPinyin: Boolean,
    showTranslation: Boolean,
    language: AppLanguage,
    overallScore: Int?,
    correction: GrammarCorrection?,
    hasAudioFile: Boolean,
    isEvaluatingAudio: Boolean,
    isCoachingLoading: Boolean,
    selectedSegmentIndex: Int?,
    onSegmentClick: (Int, ChineseSegment) -> Unit,
    onImprovedSegmentClick: (Int, ChineseSegment) -> Unit,
    onPlayUserAudio: () -> Unit,
    onPlayImprovedAudio: (String) -> Unit,
    onToggleBubbleTranslation: () -> Unit,
    onOpenScoreDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bubbleColor = if (isTalkieDarkTheme()) TalkieUserBubbleDark else ChaoUserBubble
    var explanationExpanded by remember(correction) { mutableStateOf(false) }

    val showCorrectionCard = correction != null &&
        correction.severity != CorrectionSeverity.NONE &&
        correction.improvedHanzi.isNotBlank()

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.End,
        modifier = modifier.fillMaxWidth()
    ) {
        // Outside left indicators: "!" / "✦" badge and pronunciation score badge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp, end = 8.dp)
        ) {
            if (showCorrectionCard) {
                val isError = correction.severity == CorrectionSeverity.ERROR
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isError) ChaoAmber else TalkieTeal)
                        .clickable { explanationExpanded = !explanationExpanded }
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Rounded.PriorityHigh else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (overallScore != null) {
                PronunciationScoreBadge(
                    score = overallScore,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onOpenScoreDetail)
                )
            } else if (isEvaluatingAudio) {
                CircularProgressIndicator(
                    color = ChaoBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Light blue user bubble
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 4.dp,
                bottomEnd = 18.dp,
                bottomStart = 18.dp
            ),
            color = bubbleColor,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RubyChineseText(
                    segments = segments,
                    showPinyin = showPinyin,
                    selectedSegmentIndex = selectedSegmentIndex,
                    hanziFontSize = 21.sp,
                    pinyinFontSize = 11.sp,
                    onSegmentClick = onSegmentClick
                )

                if (showTranslation && translation.isNotBlank()) {
                    Text(
                        text = translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Compact action row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasAudioFile) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onPlayUserAudio)
                                .padding(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = stringResource(R.string.action_you),
                                tint = ChaoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleBubbleTranslation)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = stringResource(R.string.home_toggle_translation),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    if (overallScore != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenScoreDetail)
                                .padding(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                contentDescription = stringResource(R.string.detail_sheet_title),
                                tint = ChaoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (isCoachingLoading) {
                        Spacer(modifier = Modifier.width(2.dp))
                        CircularProgressIndicator(
                            color = ChaoBlue.copy(alpha = 0.7f),
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Optional Gemini multimodal audio tone nuance note
                val toneNote = correction?.audioToneNote?.takeIf { it.isNotBlank() }
                if (toneNote != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ChaoAmber.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = toneNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Improvement suggestions section
                if (showCorrectionCard) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (correction.severity == CorrectionSeverity.ERROR) R.string.rp_improvement_suggestions
                                else R.string.rp_natural_polish_title
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (correction.severity == CorrectionSeverity.ERROR) ChaoAmber else TalkieTeal,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.action_model),
                            tint = ChaoBlue,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onPlayImprovedAudio(correction.improvedHanzi) }
                        )
                    }

                    RubyChineseText(
                        segments = correction.improvedSegments,
                        showPinyin = showPinyin,
                        hanziFontSize = 20.sp,
                        pinyinFontSize = 11.sp,
                        onSegmentClick = onImprovedSegmentClick
                    )

                    val improvedTr = correction.improvedTranslation(language)
                    if (improvedTr.isNotBlank()) {
                        Text(
                            text = improvedTr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Expandable Detailed explanation accordion
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { explanationExpanded = !explanationExpanded }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.rp_detailed_explanation),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (explanationExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = explanationExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            val exp = correction.explanation(language)
                            if (exp.isNotBlank()) {
                                Text(
                                    text = exp,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (correction.grammarFormula.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ChaoBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.rp_formula_label)}: ${correction.grammarFormula}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChaoBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val svb = correction.spokenVsBookish(language)
                            if (svb.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = stringResource(R.string.rp_spoken_vs_bookish),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChaoBlue,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = svb,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (correction.examples.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    correction.examples.forEach { ex ->
                                        Text(
                                            text = "• $ex",
                                            style = MaterialTheme.typography.bodySmall,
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
    }
}
