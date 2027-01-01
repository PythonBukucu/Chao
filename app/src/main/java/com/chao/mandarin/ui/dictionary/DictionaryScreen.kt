package com.chao.mandarin.ui.dictionary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.ui.components.WordAnalysisSheet
import com.chao.mandarin.ui.components.WordPronunciationSheet
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.TalkieTerracotta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DictionaryViewModel = hiltViewModel()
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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.dict_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (state.totalCedictCount > 0) {
                            Text(
                                text = stringResource(R.string.dict_count_badge, state.totalCedictCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoadingDict) {
                LinearProgressIndicator(
                    color = ChaoBlue,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Search bar
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text(stringResource(R.string.dict_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            // 12-Unit HSK 1 Explorer Chips (visible when query is blank)
            if (state.query.isBlank()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedUnit == null,
                            onClick = { viewModel.selectUnit(null) },
                            label = { Text(stringResource(R.string.dict_unit_all)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                                selectedLabelColor = ChaoBlue
                            )
                        )
                    }
                    items(state.units, key = { it.unitNumber }) { unit ->
                        FilterChip(
                            selected = state.selectedUnit == unit.unitNumber,
                            onClick = { viewModel.selectUnit(unit.unitNumber) },
                            label = { Text("${unit.unitNumber} · ${unit.title(state.language)}", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                                selectedLabelColor = ChaoBlue
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (state.results.isEmpty() && !state.isLoadingDict) {
                    item {
                        com.chao.mandarin.ui.components.TalkieEmptyStateCard(
                            pose = com.chao.mandarin.ui.components.TalkiePose.AVATAR,
                            title = stringResource(R.string.dict_title),
                            body = stringResource(R.string.dict_no_results),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                items(state.results, key = { it.simplified }) { entry ->
                    DictionaryWordCard(
                        entry = entry,
                        language = state.language,
                        isStarred = entry.simplified in state.starredWords,
                        onSpeak = { viewModel.playChineseTts(entry.simplified, slow = false) },
                        onPractice = { viewModel.openPronunciationPractice(entry) },
                        onToggleStar = { viewModel.toggleStar(entry) },
                        onOpenAnalysis = { viewModel.openAnalysis(entry) }
                    )
                }
            }
        }
    }

    state.sheetEntry?.let { entry ->
        WordAnalysisSheet(
            simplified = entry.simplified,
            dictionaryEntry = entry,
            analysis = state.sheetAnalysis,
            isLoading = state.isSheetLoading,
            errorMessage = state.sheetError,
            isStarred = entry.simplified in state.starredWords,
            language = state.language,
            onPlayText = viewModel::playChineseTts,
            onToggleStar = { viewModel.toggleStar(entry) },
            onRetry = { viewModel.openAnalysis(entry, forceRefresh = true) },
            onDismiss = viewModel::dismissSheet,
            onPracticePronunciation = { viewModel.openPronunciationPractice(entry) }
        )
    }

    state.practiceEntry?.let { entry ->
        WordPronunciationSheet(
            entry = entry,
            defaultSegments = state.practiceSegments,
            language = state.language,
            isStarred = entry.simplified in state.starredWords,
            isRecording = state.isRecordingWord,
            isProcessing = state.isEvaluatingWord,
            amplitude = state.amplitude,
            micLiveState = state.micLiveState,
            evaluation = state.wordEvaluation,
            hasUserRecording = state.lastWordRecordingFile != null,
            onStartRecording = viewModel::startWordRecording,
            onStopRecording = viewModel::stopWordRecordingAndEvaluate,
            onPermissionDenied = viewModel::onMicPermissionDenied,
            onPlayModelNormal = { viewModel.playChineseTts(entry.simplified, slow = false) },
            onPlayModelSlow = { viewModel.playChineseTts(entry.simplified, slow = true) },
            onPlayUserRecording = viewModel::playUserWordRecording,
            onToggleStar = { viewModel.toggleStar(entry) },
            onDismiss = viewModel::dismissPronunciationPractice
        )
    }
}

@Composable
private fun DictionaryWordCard(
    entry: DictionaryEntry,
    language: AppLanguage,
    isStarred: Boolean,
    onSpeak: () -> Unit,
    onPractice: () -> Unit,
    onToggleStar: () -> Unit,
    onOpenAnalysis: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAnalysis)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.simplified,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = entry.pinyin,
                        fontSize = 13.sp,
                        color = ChaoBlue,
                        fontWeight = FontWeight.Medium
                    )
                    entry.hskLevel?.let { lvl ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ChaoBlue.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "HSK $lvl",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChaoBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.localizedMeaning(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (language == AppLanguage.TURKISH &&
                    entry.turkishGloss.isNotBlank() &&
                    entry.englishGloss.isNotBlank()
                ) {
                    Text(
                        text = entry.englishGloss,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            IconButton(onClick = onOpenAnalysis, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChaoBlue, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onPractice, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.dict_practice_title),
                    tint = TalkieTerracotta,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onSpeak, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onToggleStar, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = if (isStarred) ChaoAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
