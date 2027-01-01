package com.chao.mandarin.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.R
import com.chao.mandarin.data.ai.ConnectionTestResult
import com.chao.mandarin.data.ai.ConnectionTester
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AudioSourceMode
import com.chao.mandarin.domain.model.AzureSpeechTier
import com.chao.mandarin.domain.model.LlmProviderType
import com.chao.mandarin.domain.model.ThemeMode
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val savedMessage = stringResource(R.string.settings_saved_toast)
    var foundryExpanded by remember(state.credentials.hasAzureFoundry) {
        mutableStateOf(state.credentials.hasAzureFoundry)
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveConsentResult(context, result.data)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportLocalJson(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLocalJson(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshStorageStats()
    }

    LaunchedEffect(state.savedBannerCounter) {
        if (state.savedBannerCounter > 0) {
            Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(state.pendingDriveConsent) {
        val pending = state.pendingDriveConsent ?: return@LaunchedEffect
        viewModel.consumePendingConsent()
        driveConsentLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
    }

    LaunchedEffect(state.driveMessageRes, state.driveMessageText) {
        val msg = state.driveMessageRes?.let { context.getString(it) } ?: state.driveMessageText
        if (msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearDriveMessage()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.chao.mandarin.ui.components.TalkieAvatarBadge(
                    size = 50.dp,
                    pose = com.chao.mandarin.ui.components.TalkiePose.HERO,
                    accentColor = com.chao.mandarin.ui.theme.TalkieTerracotta
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ChaoGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Language & Appearance
        item {
            SettingsCard(title = stringResource(R.string.settings_section_general)) {
                Text(
                    text = stringResource(R.string.settings_language_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChaoChoiceChip(
                        selected = state.preferences.language == AppLanguage.TURKISH,
                        label = stringResource(R.string.settings_language_tr),
                        onClick = { viewModel.setLanguage(AppLanguage.TURKISH) }
                    )
                    ChaoChoiceChip(
                        selected = state.preferences.language == AppLanguage.ENGLISH,
                        label = stringResource(R.string.settings_language_en),
                        onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChaoChoiceChip(
                        selected = state.preferences.themeMode == ThemeMode.LIGHT,
                        label = stringResource(R.string.settings_theme_light),
                        onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) }
                    )
                    ChaoChoiceChip(
                        selected = state.preferences.themeMode == ThemeMode.DARK_AMOLED,
                        label = stringResource(R.string.settings_theme_dark),
                        onClick = { viewModel.setThemeMode(ThemeMode.DARK_AMOLED) }
                    )
                    ChaoChoiceChip(
                        selected = state.preferences.themeMode == ThemeMode.SYSTEM,
                        label = stringResource(R.string.settings_theme_system),
                        onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_tts_speed_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val speedOptions = listOf(
                        -30 to R.string.settings_tts_speed_slow,
                        -20 to R.string.settings_tts_speed_relaxed,
                        -10 to R.string.settings_tts_speed_smooth,
                        0 to R.string.settings_tts_speed_native
                    )
                    speedOptions.forEach { (rate, labelRes) ->
                        ChaoChoiceChip(
                            selected = state.preferences.ttsNormalRatePercent == rate,
                            label = stringResource(labelRes),
                            onClick = { viewModel.setTtsNormalRatePercent(rate) }
                        )
                    }
                }

                ToggleRow(
                    label = stringResource(R.string.settings_show_pinyin_default),
                    checked = state.preferences.showPinyinDefault,
                    onCheckedChange = viewModel::setShowPinyinDefault
                )
                ToggleRow(
                    label = stringResource(R.string.settings_show_translation_default),
                    checked = state.preferences.showTranslationDefault,
                    onCheckedChange = viewModel::setShowTranslationDefault
                )
            }
        }

        // 1. Azure AI Speech (Required)
        item {
            SettingsCard(
                title = stringResource(R.string.settings_section_azure_speech),
                configured = state.credentials.hasAzureSpeech
            ) {
                Text(
                    text = stringResource(R.string.settings_azure_speech_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SecretTextField(
                    value = state.credentials.azureSpeechKey,
                    onValueChange = viewModel::updateAzureSpeechKey,
                    label = stringResource(R.string.settings_azure_key_label)
                )
                OutlinedTextField(
                    value = state.credentials.azureSpeechRegion,
                    onValueChange = viewModel::updateAzureSpeechRegion,
                    label = { Text(stringResource(R.string.settings_azure_region_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ConnectionTester.RECOMMENDED_AZURE_REGIONS.forEach { region ->
                        ChaoChoiceChip(
                            selected = state.credentials.azureSpeechRegion.equals(region, ignoreCase = true),
                            label = region,
                            onClick = { viewModel.updateAzureSpeechRegion(region) }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_azure_tier_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChaoChoiceChip(
                        selected = state.credentials.azureSpeechTier == AzureSpeechTier.STANDARD_S0,
                        label = stringResource(R.string.settings_azure_tier_s0),
                        onClick = { viewModel.updateAzureSpeechTier(AzureSpeechTier.STANDARD_S0) }
                    )
                    ChaoChoiceChip(
                        selected = state.credentials.azureSpeechTier == AzureSpeechTier.FREE_F0,
                        label = stringResource(R.string.settings_azure_tier_f0),
                        onClick = { viewModel.updateAzureSpeechTier(AzureSpeechTier.FREE_F0) }
                    )
                }
                TestConnectionRow(
                    testing = state.azureSpeechTesting,
                    result = state.azureSpeechResult,
                    onTest = viewModel::testAzureSpeech
                )
            }
        }

        // 2. Google AI Studio — Gemini Free (Option B Primary LLM)
        item {
            SettingsCard(
                title = stringResource(R.string.settings_section_gemini),
                configured = state.credentials.hasGemini
            ) {
                Text(
                    text = stringResource(R.string.settings_gemini_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SecretTextField(
                    value = state.credentials.geminiApiKey,
                    onValueChange = viewModel::updateGeminiApiKey,
                    label = stringResource(R.string.settings_gemini_key_label)
                )
                OutlinedTextField(
                    value = state.credentials.geminiModel,
                    onValueChange = viewModel::updateGeminiModel,
                    label = { Text(stringResource(R.string.settings_gemini_model_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConnectionTester.RECOMMENDED_GEMINI_MODELS.forEach { model ->
                        ChaoChoiceChip(
                            selected = state.credentials.geminiModel.equals(model, ignoreCase = true),
                            label = model,
                            onClick = { viewModel.updateGeminiModel(model) }
                        )
                    }
                }
                TestConnectionRow(
                    testing = state.geminiTesting,
                    result = state.geminiResult,
                    onTest = viewModel::testGemini
                )
            }
        }

        // 3. AI Routing & Galaxy S23 Audio Source
        item {
            SettingsCard(title = stringResource(R.string.settings_section_routing)) {
                Text(
                    text = stringResource(R.string.settings_llm_mode_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChaoChoiceChip(
                        selected = state.preferences.llmProvider == LlmProviderType.GEMINI_FREE,
                        label = stringResource(R.string.settings_llm_gemini),
                        onClick = { viewModel.setLlmProvider(LlmProviderType.GEMINI_FREE) }
                    )
                    ChaoChoiceChip(
                        selected = state.preferences.llmProvider == LlmProviderType.AUTO_HYBRID,
                        label = stringResource(R.string.settings_llm_auto),
                        onClick = { viewModel.setLlmProvider(LlmProviderType.AUTO_HYBRID) }
                    )
                    ChaoChoiceChip(
                        selected = state.preferences.llmProvider == LlmProviderType.AZURE_FOUNDRY,
                        label = stringResource(R.string.settings_llm_foundry),
                        onClick = { viewModel.setLlmProvider(LlmProviderType.AZURE_FOUNDRY) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_audio_source_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = stringResource(R.string.settings_audio_source_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChaoChoiceChip(
                        selected = state.preferences.audioSourceMode == AudioSourceMode.VOICE_RECOGNITION,
                        label = stringResource(R.string.settings_audio_voice_rec),
                        onClick = { viewModel.setAudioSourceMode(AudioSourceMode.VOICE_RECOGNITION) }
                    )
                    ChaoChoiceChip(
                        selected = state.preferences.audioSourceMode == AudioSourceMode.UNPROCESSED,
                        label = stringResource(R.string.settings_audio_unprocessed),
                        onClick = { viewModel.setAudioSourceMode(AudioSourceMode.UNPROCESSED) }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ChaoBlue.copy(alpha = 0.09f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = ChaoBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_latency_architecture),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 4. Google Drive (2 TB Google One) Backup & Local Storage
        item {
            SettingsCard(
                title = stringResource(R.string.settings_section_drive_backup),
                configured = state.preferences.driveConnected
            ) {
                Text(
                    text = stringResource(R.string.drive_section_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val st = state.storageStats
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.drive_storage_summary,
                                formatBytes(st.recordingsBytes),
                                formatBytes(st.ttsCacheBytes + st.restoredCacheBytes),
                                formatBytes(st.databaseBytes)
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = stringResource(R.string.drive_pending_sessions, st.pendingOffloadSessions),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChaoBlue
                        )
                        if (state.preferences.lastDriveSyncEpochMs > 0L) {
                            val dateStr = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                .format(Date(state.preferences.lastDriveSyncEpochMs))
                            Text(
                                text = stringResource(R.string.drive_last_sync, dateStr),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChaoGreen
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!state.preferences.driveConnected) {
                        Button(
                            onClick = { viewModel.connectDrive(context) },
                            enabled = !state.isDriveBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CloudDone, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.drive_connect_btn), maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = viewModel::disconnectDrive,
                            enabled = !state.isDriveBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.drive_disconnect_btn), maxLines = 1)
                        }
                        Button(
                            onClick = { viewModel.archiveToDriveNow(context) },
                            enabled = !state.isDriveBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (state.isDriveBusy) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.drive_archive_now_btn), maxLines = 1)
                            }
                        }
                    }
                }

                ToggleRow(
                    label = stringResource(R.string.drive_auto_offload_label),
                    checked = state.preferences.driveAutoOffloadWifiOnly,
                    onCheckedChange = viewModel::setDriveAutoOffload
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportJsonLauncher.launch("chao_backup.json") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.backup_export_json), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.backup_import_json), maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = viewModel::clearCaches,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.backup_clear_cache))
                }
            }
        }

        // 5. Optional / Advanced: Azure AI Foundry (collapsible)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { foundryExpanded = !foundryExpanded }
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_azure_foundry),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (foundryExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = foundryExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.settings_azure_foundry_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = state.credentials.azureFoundryEndpoint,
                                onValueChange = viewModel::updateFoundryEndpoint,
                                label = { Text(stringResource(R.string.settings_foundry_endpoint_label)) },
                                placeholder = { Text("https://xxx.services.ai.azure.com/openai/v1") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SecretTextField(
                                value = state.credentials.azureFoundryKey,
                                onValueChange = viewModel::updateFoundryKey,
                                label = stringResource(R.string.settings_foundry_key_label)
                            )
                            OutlinedTextField(
                                value = state.credentials.azureFoundryDeployment,
                                onValueChange = viewModel::updateFoundryDeployment,
                                label = { Text(stringResource(R.string.settings_foundry_deployment_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ConnectionTester.RECOMMENDED_FOUNDRY_MODELS.forEach { model ->
                                    ChaoChoiceChip(
                                        selected = state.credentials.azureFoundryDeployment.equals(model, ignoreCase = true),
                                        label = model,
                                        onClick = { viewModel.updateFoundryDeployment(model) }
                                    )
                                }
                            }
                            TestConnectionRow(
                                testing = state.foundryTesting,
                                result = state.foundryResult,
                                onTest = viewModel::testAzureFoundry
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = viewModel::saveAll,
                colors = ButtonDefaults.buttonColors(containerColor = ChaoBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_save),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.settings_device_footer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) "%.0f KB".format(kb) else "%.1f MB".format(kb / 1024.0)
}

@Composable
private fun SettingsCard(
    title: String,
    configured: Boolean? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (configured != null) {
                    val badgeColor = if (configured) ChaoGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(
                                if (configured) R.string.settings_status_configured
                                else R.string.settings_status_missing
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun SecretTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(
                        if (visible) R.string.settings_hide_secret else R.string.settings_show_secret
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ChaoChoiceChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ChaoBlue.copy(alpha = 0.15f),
            selectedLabelColor = ChaoBlue
        )
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TestConnectionRow(
    testing: Boolean,
    result: ConnectionTestResult?,
    onTest: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onTest,
            enabled = !testing,
            shape = RoundedCornerShape(10.dp)
        ) {
            if (testing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = ChaoBlue
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_testing))
            } else {
                Text(stringResource(R.string.settings_test_connection))
            }
        }
        if (result != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (result.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (result.success) ChaoGreen else ChaoRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (result.success) R.string.settings_test_ok else R.string.settings_test_fail,
                        result.latencyMs,
                        result.detail
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (result.success) ChaoGreen else ChaoRed
                )
            }
        }
    }
}
