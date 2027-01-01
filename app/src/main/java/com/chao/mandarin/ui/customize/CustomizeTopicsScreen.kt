package com.chao.mandarin.ui.customize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.domain.model.RegisterStyle
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.ui.components.TalkieMascotImage
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.theme.AmoledSurfaceElevated
import com.chao.mandarin.ui.theme.ChaoAiBubble
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.TalkieTerracotta
import com.chao.mandarin.ui.theme.isTalkieDarkTheme
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizeTopicsScreen(
    onBack: () -> Unit,
    onSessionReady: (sessionId: String) -> Unit,
    onOpenSummary: (sessionId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomizeTopicsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isDarkAmoled = isTalkieDarkTheme()
    val inputBg = if (isDarkAmoled) AmoledSurfaceElevated else ChaoAiBubble
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottomPx > 0
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = stringResource(R.string.customize_title),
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
                    IconButton(onClick = { viewModel.setHistorySheetVisible(true) }) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.customize_history_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (!isKeyboardOpen) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StartConversationButton(
                        enabled = state.canStart,
                        isCreating = state.isCreating,
                        onClick = { viewModel.startConversation(onSessionReady) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .height(54.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Compact Talkie Scene Director banner (auto-hidden when keyboard is open so inputs stay unobstructed)
            if (!isKeyboardOpen) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TalkieTerracotta.copy(alpha = if (isDarkAmoled) 0.14f else 0.09f),
                    border = BorderStroke(1.dp, TalkieTerracotta.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        TalkieMascotImage(
                            pose = TalkiePose.HERO,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = stringResource(R.string.customize_talkie_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick-pick preset chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.presets, key = { it.id }) { preset ->
                    val selected = state.matchedPreset?.id == preset.id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.applyPreset(preset) },
                        label = {
                            Text(
                                text = "${preset.scene} · ${preset.sceneTitle(state.language)}",
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                            selectedLabelColor = ChaoBlue
                        )
                    )
                }
            }

            // 1. Scene card (CHAO screenshot #6)
            TopicInputSection(
                label = stringResource(R.string.customize_scene_label),
                value = state.scene,
                onValueChange = viewModel::updateScene,
                placeholder = stringResource(R.string.customize_scene_placeholder),
                hint = state.matchedPreset?.sceneTitle(state.language),
                inputBg = inputBg,
                imeBottomPx = imeBottomPx,
                imeAction = ImeAction.Next,
                onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                trailingAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = viewModel::pickRandomPreset)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.customize_random),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            // 2. Your role card
            TopicInputSection(
                label = stringResource(R.string.customize_user_role_label),
                value = state.userRole,
                onValueChange = viewModel::updateUserRole,
                placeholder = stringResource(R.string.customize_role_placeholder),
                hint = state.matchedPreset?.userRoleHint(state.language),
                inputBg = inputBg,
                imeBottomPx = imeBottomPx,
                imeAction = ImeAction.Next,
                onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
            )

            // 3. AI's role card + voice toggle
            TopicInputSection(
                label = stringResource(R.string.customize_ai_role_label),
                value = state.aiRole,
                onValueChange = viewModel::updateAiRole,
                placeholder = stringResource(R.string.customize_role_placeholder),
                hint = state.matchedPreset?.aiRoleHint(state.language),
                inputBg = inputBg,
                imeBottomPx = imeBottomPx,
                imeAction = ImeAction.Done,
                onImeAction = { focusManager.clearFocus() },
                trailingAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = viewModel::toggleVoiceGender)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (state.voiceGender == VoiceGender.MALE) R.string.customize_male_voice
                                else R.string.customize_female_voice
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            // Beginner coaching style & HSK level bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.customize_style_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val styles = listOf(
                        RegisterStyle.KOUYU_CASUAL to R.string.style_kouyu_casual,
                        RegisterStyle.KOUYU_POLITE to R.string.style_kouyu_polite,
                        RegisterStyle.FORMAL_SHUMIAN to R.string.style_formal
                    )
                    styles.forEach { (style, labelRes) ->
                        FilterChip(
                            selected = state.registerStyle == style,
                            onClick = { viewModel.selectRegisterStyle(style) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                                selectedLabelColor = ChaoBlue
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2).forEach { lvl ->
                        FilterChip(
                            selected = state.hskLevel == lvl,
                            onClick = { viewModel.selectHskLevel(lvl) },
                            label = { Text("HSK $lvl") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChaoBlue.copy(alpha = 0.14f),
                                selectedLabelColor = ChaoBlue
                            )
                        )
                    }
                }
            }

            if (isKeyboardOpen) {
                StartConversationButton(
                    enabled = state.canStart,
                    isCreating = state.isCreating,
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.startConversation(onSessionReady)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.setHistorySheetVisible(false) },
            sheetState = sheetState,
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
                    text = stringResource(R.string.customize_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (state.historySessions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.customize_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.historySessions, key = { it.id }) { session ->
                            HistorySessionCard(
                                session = session,
                                onResume = {
                                    viewModel.setHistorySheetVisible(false)
                                    onSessionReady(session.id)
                                },
                                onReuse = { viewModel.reuseFromHistory(session) },
                                onSummary = {
                                    viewModel.setHistorySheetVisible(false)
                                    onOpenSummary(session.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartConversationButton(
    enabled: Boolean,
    isCreating: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        if (isCreating) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = stringResource(R.string.customize_start_conversation),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun TopicInputSection(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    hint: String?,
    inputBg: Color,
    imeBottomPx: Int,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val extraBottomPadPx = with(LocalDensity.current) { 24.dp.toPx() }
    var isFocused by remember { mutableStateOf(false) }
    var cardHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(isFocused, imeBottomPx, value, cardHeightPx) {
        if (isFocused && cardHeightPx > 0) {
            bringIntoViewRequester.bringIntoView(
                Rect(0f, 0f, 1f, cardHeightPx.toFloat() + extraBottomPadPx)
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onSizeChanged { cardHeightPx = it.height }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (isFocused) ChaoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal
            )
            trailingAction?.invoke()
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = inputBg,
            border = if (isFocused) BorderStroke(1.5.dp, ChaoBlue) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = false,
                        maxLines = 2,
                        keyboardOptions = KeyboardOptions(imeAction = imeAction),
                        keyboardActions = KeyboardActions(
                            onNext = { onImeAction() },
                            onDone = { onImeAction() }
                        ),
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(ChaoBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused },
                        decorationBox = { innerTextField ->
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    fontSize = 16.sp
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (!hint.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isFocused && value.isNotEmpty()) {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.customize_clear_field),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySessionCard(
    session: SessionEntity,
    onResume: () -> Unit,
    onReuse: () -> Unit,
    onSummary: () -> Unit
) {
    val dateLabel = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        .format(Date(session.createdAtEpochMs))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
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
                    text = session.sceneTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${session.userRole} ↔ ${session.aiRole} · HSK ${session.hskLevel} · ${session.tasksCompleted}/${session.tasksTotal}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.customize_history_resume), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSummary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.summary_short_btn), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReuse,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.customize_history_reuse), maxLines = 1)
                }
            }
        }
    }
}
