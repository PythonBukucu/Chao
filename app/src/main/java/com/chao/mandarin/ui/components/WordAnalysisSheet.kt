package com.chao.mandarin.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chao.mandarin.R
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.WordAiAnalysis
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.TalkieTerracotta

/**
 * Reusable cached AI Analysis > modal bottom sheet showing instant offline CC-CEDICT info,
 * Room-cached deep AI breakdown (radicals, sentence role, synonym nuance, 2 examples), and TTS.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordAnalysisSheet(
    simplified: String,
    dictionaryEntry: DictionaryEntry?,
    analysis: WordAiAnalysis?,
    isLoading: Boolean,
    errorMessage: String?,
    isStarred: Boolean,
    language: AppLanguage,
    onPlayText: (text: String, slow: Boolean) -> Unit,
    onToggleStar: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onPracticePronunciation: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pinyin = analysis?.pinyin?.ifBlank { null } ?: dictionaryEntry?.pinyin.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Pinyin + Big Hanzi + Audio + Star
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
                            text = pinyin,
                            fontSize = 15.sp,
                            color = ChaoBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        dictionaryEntry?.hskLevel?.let { lvl ->
                            BadgePill("HSK $lvl", ChaoBlue)
                        }
                        if (analysis?.cachedFromDb == true) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ChaoGreen.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.OfflinePin,
                                        contentDescription = null,
                                        tint = ChaoGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = stringResource(R.string.analysis_cached_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChaoGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = simplified,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = { onPlayText(simplified, false) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.action_model),
                        tint = ChaoBlue
                    )
                }
                OutlinedButton(
                    onClick = { onPlayText(simplified, true) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(text = "🐢 0.6×", fontSize = 11.sp)
                }
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (isStarred) ChaoAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Instant offline dictionary card (always visible)
            if (dictionaryEntry != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.analysis_offline_dict_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChaoBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (dictionaryEntry.turkishGloss.isNotBlank()) {
                            Text(
                                text = dictionaryEntry.turkishGloss,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (dictionaryEntry.englishGloss.isNotBlank()) {
                            Text(
                                text = "CC-CEDICT: ${dictionaryEntry.englishGloss}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (onPracticePronunciation != null) {
                Button(
                    onClick = onPracticePronunciation,
                    colors = ButtonDefaults.buttonColors(containerColor = TalkieTerracotta),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dict_practice_btn),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Loading / Error / AI Analysis Sections
            if (isLoading) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ChaoBlue.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ChaoBlue,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.analysis_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (errorMessage != null && analysis == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ChaoAmber.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }

            if (analysis != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = ChaoBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.analysis_core_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    val pos = analysis.partOfSpeech(language)
                    if (pos.isNotBlank()) BadgePill(pos, ChaoBlue)
                }

                val core = analysis.coreMeaning(language)
                if (core.isNotBlank()) {
                    Text(text = core, style = MaterialTheme.typography.bodyMedium)
                }

                val role = analysis.roleInSentence(language)
                if (role.isNotBlank()) {
                    AnalysisSectionCard(
                        title = stringResource(R.string.analysis_role_title),
                        body = role
                    )
                }

                if (analysis.components.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.analysis_components_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        analysis.components.forEach { comp ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = comp.char,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Column {
                                            Text(comp.pinyin, fontSize = 11.sp, color = ChaoBlue)
                                            if (comp.radical.isNotBlank()) {
                                                Text(
                                                    text = "${stringResource(R.string.analysis_radical_label)}: ${comp.radical}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = comp.meaning(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                val syn = analysis.synonymNote(language)
                if (syn.isNotBlank()) {
                    AnalysisSectionCard(
                        title = stringResource(R.string.analysis_synonym_title),
                        body = syn
                    )
                }

                if (analysis.examples.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.analysis_examples_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    analysis.examples.forEach { ex ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(ex.pinyin, fontSize = 11.sp, color = ChaoBlue)
                                    Text(ex.hanzi, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = ex.translation(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onPlayText(ex.hanzi, false) }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.action_model),
                                        tint = ChaoBlue
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.analysis_refresh_btn))
                }
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AnalysisSectionCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ChaoBlue.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = ChaoBlue,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
