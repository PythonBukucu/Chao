package com.chao.mandarin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chao.mandarin.R
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoPopoverDark
import com.chao.mandarin.ui.theme.ChaoRed

/**
 * Core CHAO-style Chinese text renderer:
 * - Aligns Pinyin above each Hanzi word group (toggleable).
 * - Renders per-character green / amber / red pronunciation coloring.
 * - Draws a subtle dashed underline beneath clickable word segments.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RubyChineseText(
    segments: List<ChineseSegment>,
    showPinyin: Boolean,
    modifier: Modifier = Modifier,
    selectedSegmentIndex: Int? = null,
    hanziFontSize: TextUnit = 22.sp,
    pinyinFontSize: TextUnit = 12.sp,
    defaultHanziColor: Color = MaterialTheme.colorScheme.onSurface,
    pinyinColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    underlineColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
    onSegmentClick: ((index: Int, segment: ChineseSegment) -> Unit)? = null
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        segments.forEachIndexed { index, segment ->
            val isSelected = selectedSegmentIndex == index
            val isClickable = !segment.isPunctuation && onSegmentClick != null

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isSelected) ChaoBlue.copy(alpha = 0.16f) else Color.Transparent
                    )
                    .then(
                        if (isClickable) {
                            Modifier.clickable { onSegmentClick.invoke(index, segment) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = if (segment.isPunctuation) 1.dp else 3.dp, vertical = 2.dp)
                    .drawBehind {
                        if (!segment.isPunctuation) {
                            val y = size.height - 1.dp.toPx()
                            drawLine(
                                color = if (isSelected) ChaoBlue else underlineColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = if (isSelected) 1.6.dp.toPx() else 1.1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                                    0f
                                )
                            )
                        }
                    }
            ) {
                if (showPinyin) {
                    Text(
                        text = if (segment.isPunctuation) " " else segment.pinyin,
                        fontSize = pinyinFontSize,
                        lineHeight = (pinyinFontSize.value + 3).sp,
                        color = if (isSelected) ChaoBlue else pinyinColor,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    segment.hanzi.forEachIndexed { charIndex, ch ->
                        val charScore = segment.charScores.getOrNull(charIndex)
                        val color = when (charScore?.status) {
                            ScoreStatus.GOOD -> ChaoGreen
                            ScoreStatus.UNCERTAIN -> ChaoAmber
                            ScoreStatus.NEEDS_REVIEW -> ChaoRed
                            ScoreStatus.UNSCORED, null -> defaultHanziColor
                        }
                        Text(
                            text = ch.toString(),
                            fontSize = hanziFontSize,
                            lineHeight = (hanziFontSize.value + 4).sp,
                            color = color,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Circular pronunciation/tone score badge shown beside scored user bubbles (e.g. "60").
 */
@Composable
fun PronunciationScoreBadge(
    score: Int,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        score >= 80 -> ChaoGreen
        score >= 60 -> ChaoAmber
        else -> ChaoRed
    }
    val bgColor = badgeColor.copy(alpha = 0.16f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
    ) {
        Text(
            text = score.toString(),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor
        )
    }
}

/**
 * Dark #1C1C1E dictionary preview popover inspired by CHAO screenshot #4.
 */
@Composable
fun WordPreviewPopover(
    segment: ChineseSegment,
    language: AppLanguage,
    isStarred: Boolean,
    onToggleStar: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dictionaryEntry: com.chao.mandarin.core.chinese.DictionaryEntry? = null,
    onSpeakClick: (() -> Unit)? = null,
    onAiAnalysisClick: (() -> Unit)? = null
) {
    val primaryPinyin = segment.pinyin.ifBlank { dictionaryEntry?.pinyin.orEmpty() }
    val primaryMeaning = segment.localizedGloss(language)
        .ifBlank { dictionaryEntry?.localizedMeaning(language).orEmpty() }
    val extraEnglish = if (language == AppLanguage.TURKISH &&
        !dictionaryEntry?.englishGloss.isNullOrBlank() &&
        dictionaryEntry?.englishGloss != primaryMeaning
    ) {
        dictionaryEntry?.englishGloss
    } else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ChaoPopoverDark,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = primaryPinyin,
                            fontSize = 13.sp,
                            color = ChaoBlue,
                            fontWeight = FontWeight.Medium
                        )
                        dictionaryEntry?.hskLevel?.let { lvl ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ChaoBlue.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "HSK $lvl",
                                    fontSize = 10.sp,
                                    color = ChaoBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = segment.hanzi,
                        fontSize = 26.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(onClick = { onSpeakClick?.invoke() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (isStarred) ChaoAmber else Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            if (primaryMeaning.isNotBlank()) {
                Text(
                    text = primaryMeaning,
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
            if (!extraEnglish.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "CC-CEDICT: $extraEnglish",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.62f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val starBg = if (isStarred) {
                    com.chao.mandarin.ui.theme.TalkieJade.copy(alpha = 0.24f)
                } else {
                    com.chao.mandarin.ui.theme.TalkieTerracotta.copy(alpha = 0.24f)
                }
                val starTint = if (isStarred) {
                    com.chao.mandarin.ui.theme.TalkieJade
                } else {
                    com.chao.mandarin.ui.theme.TalkieTerracotta
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(starBg)
                        .clickable(onClick = onToggleStar)
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = starTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(
                            if (isStarred) R.string.popover_in_flashcards
                            else R.string.popover_add_to_flashcards
                        ),
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable {
                            if (onAiAnalysisClick != null) onAiAnalysisClick() else onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ChaoBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.home_demo_ai_analysis),
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = stringResource(R.string.home_demo_popover_hint),
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.45f)
            )
        }
    }
}
