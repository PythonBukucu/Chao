package com.chao.mandarin.ui.summary

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.backup.DriveOffloadManager
import com.chao.mandarin.data.backup.GoogleDriveAuthManager
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.MistakeDao
import com.chao.mandarin.data.local.db.MistakeLogEntity
import com.chao.mandarin.data.local.db.SessionDao
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.RolePlaySessionStateJson
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.CorrectionSeverity
import com.chao.mandarin.domain.model.GrammarCorrection
import com.chao.mandarin.domain.model.ScenarioTask
import com.chao.mandarin.domain.model.VoiceGender
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class SummaryCorrectionItem(
    val userHanzi: String,
    val correction: GrammarCorrection
)

data class SessionSummaryUiState(
    val isLoading: Boolean = true,
    val session: SessionEntity? = null,
    val messageCount: Int = 0,
    val tasks: List<ScenarioTask> = emptyList(),
    val corrections: List<SummaryCorrectionItem> = emptyList(),
    val toneMistakes: List<MistakeLogEntity> = emptyList(),
    val starredWords: Set<String> = emptySet(),
    val driveConnected: Boolean = false,
    val isArchiving: Boolean = false,
    val language: AppLanguage = AppLanguage.TURKISH,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
)

@HiltViewModel
class SessionSummaryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessionDao: SessionDao,
    private val mistakeDao: MistakeDao,
    private val vocabDao: VocabDao,
    private val dictionaryRepository: DictionaryRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val azureSpeechClient: AzureSpeechClient,
    private val audioPlayer: ChaoAudioPlayer,
    private val driveAuthManager: GoogleDriveAuthManager,
    private val driveOffloadManager: DriveOffloadManager,
    private val json: Json
) : ViewModel() {

    private val sessionId: String = savedStateHandle["sessionId"] ?: ""
    private var latestCreds = ApiCredentials()

    private val _uiState = MutableStateFlow(SessionSummaryUiState())
    val uiState: StateFlow<SessionSummaryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update {
                    it.copy(
                        language = prefs.language,
                        driveConnected = prefs.driveConnected
                    )
                }
            }
        }
        viewModelScope.launch {
            secretStoreRepository.credentials.collect { creds ->
                latestCreds = creds
            }
        }
        viewModelScope.launch {
            vocabDao.observeStarredCards().collect { cards ->
                _uiState.update { it.copy(starredWords = cards.map { c -> c.simplified }.toSet()) }
            }
        }
        loadSummary()
    }

    private fun loadSummary() {
        viewModelScope.launch {
            val session = sessionDao.getSession(sessionId)
            val messages = sessionDao.getMessages(sessionId)
            val mistakes = mistakeDao.getMistakesForSession(sessionId)

            val metaEntity = messages.firstOrNull { it.role == "system_prompt" }
            val meta = metaEntity?.segmentsJson?.let {
                runCatching { json.decodeFromString(RolePlaySessionStateJson.serializer(), it) }.getOrNull()
            }

            val chatMessages = messages.filter { it.role == "user" || it.role == "assistant" }
            val corrections = chatMessages
                .filter { it.role == "user" && !it.correctionJson.isNullOrBlank() }
                .mapNotNull { msg ->
                    val corr = runCatching {
                        json.decodeFromString(GrammarCorrection.serializer(), msg.correctionJson!!)
                    }.getOrNull() ?: return@mapNotNull null
                    if (corr.severity == CorrectionSeverity.NONE && corr.improvedHanzi.isBlank()) {
                        null
                    } else {
                        SummaryCorrectionItem(userHanzi = msg.hanzi, correction = corr)
                    }
                }

            val toneMistakes = mistakes
                .filter { it.category == "tone" }
                .distinctBy { it.targetText }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    session = session,
                    messageCount = chatMessages.size,
                    tasks = meta?.tasks.orEmpty(),
                    corrections = corrections,
                    toneMistakes = toneMistakes
                )
            }
        }
    }

    fun playChineseTts(text: String, slow: Boolean = false) {
        if (text.isBlank()) return
        if (!latestCreds.hasAzureSpeech) {
            _uiState.update { it.copy(messageRes = R.string.tts_needs_azure, messageText = null) }
            return
        }
        viewModelScope.launch {
            val res = azureSpeechClient.synthesizeToCachedFile(
                key = latestCreds.azureSpeechKey,
                region = latestCreds.azureSpeechRegion,
                text = text,
                gender = VoiceGender.FEMALE,
                slow = slow,
                tier = latestCreds.azureSpeechTier
            )
            res.onSuccess { file ->
                audioPlayer.playFile(
                    id = if (slow) "sum_slow" else "sum_normal",
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "TTS error", messageRes = null) }
            }
        }
    }

    fun toggleStar(word: String) {
        viewModelScope.launch {
            val existing = vocabDao.getCard(word)
            val dict = dictionaryRepository.lookup(word)
            val card = existing?.copy(starred = !existing.starred) ?: VocabCardEntity(
                simplified = word,
                pinyin = dict?.pinyin.orEmpty(),
                meaningTr = dict?.turkishGloss.orEmpty(),
                meaningEn = dict?.englishGloss.orEmpty(),
                hskLevel = dict?.hskLevel ?: 1,
                starred = true,
                createdAtEpochMs = System.currentTimeMillis()
            )
            vocabDao.upsertCard(card)
        }
    }

    fun archiveToDriveNow() {
        val currentSession = _uiState.value.session ?: return
        if (_uiState.value.isArchiving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isArchiving = true) }
            // Ensure endedAtEpochMs is set so DriveOffloadManager includes this session
            if (currentSession.endedAtEpochMs == null) {
                sessionDao.upsertSession(currentSession.copy(endedAtEpochMs = System.currentTimeMillis()))
            }
            val token = driveAuthManager.getSilentAccessToken()
            if (token == null) {
                _uiState.update {
                    it.copy(
                        isArchiving = false,
                        messageRes = R.string.drive_reconnect_needed,
                        messageText = null
                    )
                }
                return@launch
            }
            val res = driveOffloadManager.offloadPendingSessions(token)
            res.onSuccess { report ->
                _uiState.update {
                    it.copy(
                        isArchiving = false,
                        messageText = "Drive: ${report.sessionsOffloaded} session(s), ${report.audioFilesOffloaded} audio archived",
                        messageRes = null
                    )
                }
                loadSummary()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isArchiving = false,
                        messageText = err.message ?: "Drive upload failed",
                        messageRes = null
                    )
                }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(messageRes = null, messageText = null) }
    }

    override fun onCleared() {
        audioPlayer.stopByPrefix("sum_")
        super.onCleared()
    }
}
