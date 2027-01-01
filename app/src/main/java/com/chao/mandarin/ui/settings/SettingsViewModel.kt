package com.chao.mandarin.ui.settings

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.data.ai.ConnectionTestResult
import com.chao.mandarin.data.ai.ConnectionTester
import com.chao.mandarin.data.backup.DriveAuthResult
import com.chao.mandarin.data.backup.DriveOffloadManager
import com.chao.mandarin.data.backup.DriveWorkScheduler
import com.chao.mandarin.data.backup.GoogleDriveAuthManager
import com.chao.mandarin.data.backup.LocalBackupManager
import com.chao.mandarin.data.backup.StorageStats
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.domain.model.AudioSourceMode
import com.chao.mandarin.domain.model.AzureSpeechTier
import com.chao.mandarin.domain.model.LlmProviderType
import com.chao.mandarin.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isLoaded: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val credentials: ApiCredentials = ApiCredentials(),
    val azureSpeechTesting: Boolean = false,
    val azureSpeechResult: ConnectionTestResult? = null,
    val foundryTesting: Boolean = false,
    val foundryResult: ConnectionTestResult? = null,
    val geminiTesting: Boolean = false,
    val geminiResult: ConnectionTestResult? = null,
    val storageStats: StorageStats = StorageStats(),
    val isDriveBusy: Boolean = false,
    val pendingDriveConsent: PendingIntent? = null,
    @param:StringRes val driveMessageRes: Int? = null,
    val driveMessageText: String? = null,
    val savedBannerCounter: Int = 0
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val connectionTester: ConnectionTester,
    private val localBackupManager: LocalBackupManager,
    private val driveAuthManager: GoogleDriveAuthManager,
    private val driveOffloadManager: DriveOffloadManager
) : ViewModel() {

    private var pendingOffloadAfterConsent = false

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val creds = secretStoreRepository.credentials.first()
            val stats = localBackupManager.calculateStorageStats()
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    preferences = prefs,
                    credentials = creds,
                    storageStats = stats
                )
            }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = localBackupManager.calculateStorageStats()
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(preferences = it.preferences.copy(language = language)) }
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(language.tag)
            )
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        _uiState.update { it.copy(preferences = it.preferences.copy(themeMode = themeMode)) }
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun setTtsNormalRatePercent(ratePercent: Int) {
        val clamped = ratePercent.coerceIn(-40, 10)
        _uiState.update { it.copy(preferences = it.preferences.copy(ttsNormalRatePercent = clamped)) }
        viewModelScope.launch {
            preferencesRepository.setTtsNormalRatePercent(clamped)
        }
    }

    fun setShowPinyinDefault(enabled: Boolean) {
        _uiState.update { it.copy(preferences = it.preferences.copy(showPinyinDefault = enabled)) }
    }

    fun setShowTranslationDefault(enabled: Boolean) {
        _uiState.update { it.copy(preferences = it.preferences.copy(showTranslationDefault = enabled)) }
    }

    fun setLlmProvider(provider: LlmProviderType) {
        _uiState.update { it.copy(preferences = it.preferences.copy(llmProvider = provider)) }
    }

    fun setAudioSourceMode(mode: AudioSourceMode) {
        _uiState.update { it.copy(preferences = it.preferences.copy(audioSourceMode = mode)) }
    }

    fun updateAzureSpeechKey(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(azureSpeechKey = value),
                azureSpeechResult = null
            )
        }
    }

    fun updateAzureSpeechRegion(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(azureSpeechRegion = value),
                azureSpeechResult = null
            )
        }
    }

    fun updateAzureSpeechTier(tier: AzureSpeechTier) {
        _uiState.update {
            it.copy(credentials = it.credentials.copy(azureSpeechTier = tier))
        }
    }

    fun updateFoundryEndpoint(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(azureFoundryEndpoint = value),
                foundryResult = null
            )
        }
    }

    fun updateFoundryKey(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(azureFoundryKey = value),
                foundryResult = null
            )
        }
    }

    fun updateFoundryDeployment(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(azureFoundryDeployment = value),
                foundryResult = null
            )
        }
    }

    fun updateGeminiApiKey(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(geminiApiKey = value),
                geminiResult = null
            )
        }
    }

    fun updateGeminiModel(value: String) {
        _uiState.update {
            it.copy(
                credentials = it.credentials.copy(geminiModel = value),
                geminiResult = null
            )
        }
    }

    fun saveAll() {
        val current = _uiState.value
        viewModelScope.launch {
            preferencesRepository.save(current.preferences)
            secretStoreRepository.save(current.credentials)
            _uiState.update { it.copy(savedBannerCounter = it.savedBannerCounter + 1) }
        }
    }

    fun testAzureSpeech() {
        val creds = _uiState.value.credentials
        _uiState.update { it.copy(azureSpeechTesting = true, azureSpeechResult = null) }
        viewModelScope.launch {
            val result = connectionTester.testAzureSpeech(
                key = creds.azureSpeechKey,
                region = creds.azureSpeechRegion
            )
            _uiState.update { it.copy(azureSpeechTesting = false, azureSpeechResult = result) }
        }
    }

    fun testAzureFoundry() {
        val creds = _uiState.value.credentials
        _uiState.update { it.copy(foundryTesting = true, foundryResult = null) }
        viewModelScope.launch {
            val result = connectionTester.testAzureFoundry(
                endpoint = creds.azureFoundryEndpoint,
                key = creds.azureFoundryKey,
                deployment = creds.azureFoundryDeployment
            )
            _uiState.update { it.copy(foundryTesting = false, foundryResult = result) }
        }
    }

    fun testGemini() {
        val creds = _uiState.value.credentials
        _uiState.update { it.copy(geminiTesting = true, geminiResult = null) }
        viewModelScope.launch {
            val result = connectionTester.testGemini(
                apiKey = creds.geminiApiKey,
                model = creds.geminiModel
            )
            _uiState.update { it.copy(geminiTesting = false, geminiResult = result) }
        }
    }

    // --- Google Drive (drive.file) & Local Backup ---

    fun connectDrive(activityContext: Context, runOffloadImmediately: Boolean = false) {
        pendingOffloadAfterConsent = runOffloadImmediately
        viewModelScope.launch {
            _uiState.update { it.copy(isDriveBusy = true, pendingDriveConsent = null) }
            when (val auth = driveAuthManager.requestAuthorization(activityContext)) {
                is DriveAuthResult.Authorized -> {
                    driveAuthManager.markConnected(true)
                    _uiState.update {
                        it.copy(
                            preferences = it.preferences.copy(driveConnected = true),
                            isDriveBusy = false,
                            driveMessageRes = R.string.drive_connected_toast,
                            driveMessageText = null
                        )
                    }
                    if (runOffloadImmediately) {
                        executeOffloadWithToken(auth.accessToken)
                    }
                }
                is DriveAuthResult.NeedsConsent -> {
                    _uiState.update {
                        it.copy(isDriveBusy = false, pendingDriveConsent = auth.pendingIntent)
                    }
                }
                is DriveAuthResult.Failed -> {
                    pendingOffloadAfterConsent = false
                    _uiState.update {
                        it.copy(isDriveBusy = false, driveMessageText = auth.message, driveMessageRes = null)
                    }
                }
            }
        }
    }

    fun consumePendingConsent() {
        _uiState.update { it.copy(pendingDriveConsent = null) }
    }

    fun onDriveConsentResult(activityContext: Context, data: Intent?) {
        val result = driveAuthManager.extractAccessTokenFromIntent(activityContext, data)
        result.onSuccess { token ->
            viewModelScope.launch {
                driveAuthManager.markConnected(true)
                _uiState.update {
                    it.copy(
                        preferences = it.preferences.copy(driveConnected = true),
                        driveMessageRes = R.string.drive_connected_toast,
                        driveMessageText = null
                    )
                }
                if (pendingOffloadAfterConsent) {
                    pendingOffloadAfterConsent = false
                    executeOffloadWithToken(token)
                }
            }
        }.onFailure { err ->
            pendingOffloadAfterConsent = false
            _uiState.update {
                it.copy(driveMessageText = err.message ?: "Drive sign-in canceled", driveMessageRes = null)
            }
        }
    }

    fun disconnectDrive() {
        viewModelScope.launch {
            driveAuthManager.disconnect()
            DriveWorkScheduler.cancelPeriodicOffload(appContext)
            _uiState.update {
                it.copy(
                    preferences = it.preferences.copy(
                        driveConnected = false,
                        driveAutoOffloadWifiOnly = false
                    ),
                    driveMessageRes = R.string.drive_disconnected_toast,
                    driveMessageText = null
                )
            }
        }
    }

    fun setDriveAutoOffload(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDriveAutoOffload(enabled)
            if (enabled) DriveWorkScheduler.schedulePeriodicOffload(appContext)
            else DriveWorkScheduler.cancelPeriodicOffload(appContext)
            _uiState.update {
                it.copy(preferences = it.preferences.copy(driveAutoOffloadWifiOnly = enabled))
            }
        }
    }

    fun archiveToDriveNow(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDriveBusy = true) }
            val token = driveAuthManager.getSilentAccessToken()
            if (token != null) {
                executeOffloadWithToken(token)
            } else {
                _uiState.update { it.copy(isDriveBusy = false) }
                connectDrive(activityContext, runOffloadImmediately = true)
            }
        }
    }

    private suspend fun executeOffloadWithToken(token: String) {
        _uiState.update { it.copy(isDriveBusy = true) }
        val res = driveOffloadManager.offloadPendingSessions(token)
        val stats = localBackupManager.calculateStorageStats()
        res.onSuccess { report ->
            val freedKb = report.bytesFreedOnDevice / 1024L
            val now = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isDriveBusy = false,
                    storageStats = stats,
                    preferences = it.preferences.copy(lastDriveSyncEpochMs = now),
                    driveMessageText = "Drive: ${report.sessionsOffloaded} session(s), ${report.audioFilesOffloaded} audio, ${freedKb} KB freed",
                    driveMessageRes = null
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isDriveBusy = false,
                    storageStats = stats,
                    driveMessageText = err.message ?: "Drive archive failed",
                    driveMessageRes = null
                )
            }
        }
    }

    fun exportLocalJson(uri: Uri) {
        viewModelScope.launch {
            val res = localBackupManager.exportToUri(uri)
            res.onSuccess { st ->
                _uiState.update {
                    it.copy(
                        driveMessageText = "Exported ${st.sessions} sessions, ${st.vocabCards} words, ${st.mistakes} mistakes",
                        driveMessageRes = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(driveMessageText = err.message ?: "Export failed", driveMessageRes = null)
                }
            }
        }
    }

    fun importLocalJson(uri: Uri) {
        viewModelScope.launch {
            val res = localBackupManager.importFromUri(uri)
            val stats = localBackupManager.calculateStorageStats()
            res.onSuccess { st ->
                _uiState.update {
                    it.copy(
                        storageStats = stats,
                        driveMessageText = "Imported ${st.sessions} sessions, ${st.vocabCards} words, ${st.mistakes} mistakes",
                        driveMessageRes = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(driveMessageText = err.message ?: "Import failed", driveMessageRes = null)
                }
            }
        }
    }

    fun clearCaches() {
        viewModelScope.launch {
            val freed = localBackupManager.clearTtsCache() + localBackupManager.clearRestoredAudioCache()
            val stats = localBackupManager.calculateStorageStats()
            _uiState.update {
                it.copy(
                    storageStats = stats,
                    driveMessageText = "Cleared ${freed / 1024L} KB cache",
                    driveMessageRes = null
                )
            }
        }
    }

    fun clearDriveMessage() {
        _uiState.update { it.copy(driveMessageRes = null, driveMessageText = null) }
    }
}
