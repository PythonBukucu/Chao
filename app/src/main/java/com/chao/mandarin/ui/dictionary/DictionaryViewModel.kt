package com.chao.mandarin.ui.dictionary

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.AudioRecorderManager
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.core.chinese.ChineseSegmentNormalizer
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.core.chinese.RawSegmentInput
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.HskUnitInfo
import com.chao.mandarin.data.repository.WordAnalysisRepository
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.domain.model.WordAiAnalysis
import com.chao.mandarin.domain.usecase.EvaluateSpeechUseCase
import com.chao.mandarin.domain.usecase.SpeechEvaluationOutput
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class DictionaryUiState(
    val query: String = "",
    val selectedUnit: Int? = null,
    val units: List<HskUnitInfo> = emptyList(),
    val results: List<DictionaryEntry> = emptyList(),
    val totalCedictCount: Int = 0,
    val isLoadingDict: Boolean = true,
    val starredWords: Set<String> = emptySet(),
    val language: AppLanguage = AppLanguage.TURKISH,
    val sheetEntry: DictionaryEntry? = null,
    val sheetAnalysis: WordAiAnalysis? = null,
    val isSheetLoading: Boolean = false,
    val sheetError: String? = null,
    val practiceEntry: DictionaryEntry? = null,
    val practiceSegments: List<ChineseSegment> = emptyList(),
    val isRecordingWord: Boolean = false,
    val isEvaluatingWord: Boolean = false,
    val amplitude: Float = 0f,
    val micLiveState: MicLiveState = MicLiveState(),
    val wordEvaluation: SpeechEvaluationOutput? = null,
    val lastWordRecordingFile: File? = null,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
)

@HiltViewModel
class DictionaryViewModel @Inject constructor(
    private val dictionaryRepository: DictionaryRepository,
    private val wordAnalysisRepository: WordAnalysisRepository,
    private val vocabDao: VocabDao,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val azureSpeechClient: AzureSpeechClient,
    private val audioRecorderManager: AudioRecorderManager,
    private val evaluateSpeechUseCase: EvaluateSpeechUseCase,
    private val audioPlayer: ChaoAudioPlayer
) : ViewModel() {

    private var latestPrefs = AppPreferences()
    private var latestCreds = ApiCredentials()
    private var searchJob: Job? = null
    private var recordingActive = false

    private val _uiState = MutableStateFlow(
        DictionaryUiState(units = dictionaryRepository.hskUnits)
    )
    val uiState: StateFlow<DictionaryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                latestPrefs = prefs
                _uiState.update { it.copy(language = prefs.language) }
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
        viewModelScope.launch {
            audioRecorderManager.isRecording.collect { rec ->
                _uiState.update { it.copy(isRecordingWord = rec) }
            }
        }
        viewModelScope.launch {
            audioRecorderManager.amplitude.collect { amp ->
                _uiState.update { it.copy(amplitude = amp) }
            }
        }
        viewModelScope.launch {
            audioRecorderManager.micLiveState.collect { live ->
                _uiState.update { it.copy(micLiveState = live) }
            }
        }
        viewModelScope.launch {
            dictionaryRepository.ensureLoaded()
            _uiState.update {
                it.copy(
                    isLoadingDict = false,
                    totalCedictCount = dictionaryRepository.entryCount(),
                    results = dictionaryRepository.wordsForHskUnit(it.selectedUnit)
                )
            }
        }
    }

    fun updateQuery(value: String) {
        _uiState.update { it.copy(query = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (value.isBlank()) {
                _uiState.update {
                    it.copy(results = dictionaryRepository.wordsForHskUnit(it.selectedUnit))
                }
            } else {
                delay(120)
                val hits = dictionaryRepository.search(value, limit = 40)
                _uiState.update { it.copy(results = hits) }
            }
        }
    }

    fun selectUnit(unitNumber: Int?) {
        _uiState.update {
            it.copy(
                selectedUnit = unitNumber,
                query = "",
                results = dictionaryRepository.wordsForHskUnit(unitNumber)
            )
        }
    }

    fun openAnalysis(entry: DictionaryEntry, forceRefresh: Boolean = false) {
        _uiState.update {
            it.copy(
                sheetEntry = entry,
                sheetAnalysis = if (forceRefresh) null else it.sheetAnalysis?.takeIf { a -> a.simplified == entry.simplified },
                isSheetLoading = true,
                sheetError = null
            )
        }
        viewModelScope.launch {
            val res = wordAnalysisRepository.analyzeWord(
                simplified = entry.simplified,
                pinyinHint = entry.pinyin,
                forceRefresh = forceRefresh
            )
            res.onSuccess { analysis ->
                _uiState.update {
                    it.copy(sheetAnalysis = analysis, isSheetLoading = false, sheetError = null)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSheetLoading = false,
                        sheetError = err.message ?: "AI analysis unavailable"
                    )
                }
            }
        }
    }

    fun dismissSheet() {
        _uiState.update {
            it.copy(sheetEntry = null, sheetAnalysis = null, isSheetLoading = false, sheetError = null)
        }
    }

    fun openPronunciationPractice(entry: DictionaryEntry) {
        audioPlayer.stopByPrefix("dict_")
        recordingActive = false
        audioRecorderManager.cancelRecording()
        val segments = ChineseSegmentNormalizer.normalizeSegments(
            fullHanzi = entry.simplified,
            rawSegments = listOf(
                RawSegmentInput(
                    hanzi = entry.simplified,
                    pinyin = entry.pinyin,
                    glossTr = entry.turkishGloss,
                    glossEn = entry.englishGloss
                )
            )
        )
        _uiState.update {
            it.copy(
                sheetEntry = null,
                practiceEntry = entry,
                practiceSegments = segments,
                wordEvaluation = null,
                lastWordRecordingFile = null,
                isEvaluatingWord = false
            )
        }
    }

    fun dismissPronunciationPractice() {
        recordingActive = false
        audioRecorderManager.cancelRecording()
        audioPlayer.stopByPrefix("dict_")
        _uiState.update {
            it.copy(
                practiceEntry = null,
                practiceSegments = emptyList(),
                wordEvaluation = null,
                lastWordRecordingFile = null,
                isEvaluatingWord = false
            )
        }
    }

    fun startWordRecording() {
        if (recordingActive) return
        audioPlayer.stopByPrefix("dict_")
        val started = audioRecorderManager.startRecording(
            sourceMode = latestPrefs.audioSourceMode,
            onAutoStop = ::stopWordRecordingAndEvaluate,
            onNoSpeechTimeout = {
                recordingActive = false
                _uiState.update { it.copy(messageRes = R.string.mic_no_speech_timeout, messageText = null) }
            }
        )
        if (started) {
            recordingActive = true
        } else {
            _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
        }
    }

    fun stopWordRecordingAndEvaluate() {
        if (!recordingActive) return
        recordingActive = false
        val targetSegs = _uiState.value.practiceSegments
        if (targetSegs.isEmpty()) {
            audioRecorderManager.cancelRecording()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isEvaluatingWord = true) }
            val recorded = audioRecorderManager.stopRecording()
            if (recorded == null) {
                _uiState.update { it.copy(isEvaluatingWord = false) }
                return@launch
            }
            val output = evaluateSpeechUseCase(recorded, targetSegs)
            _uiState.update {
                it.copy(
                    isEvaluatingWord = false,
                    wordEvaluation = output,
                    lastWordRecordingFile = output.localAudioFile
                )
            }
        }
    }

    fun playUserWordRecording() {
        val file = _uiState.value.lastWordRecordingFile ?: return
        audioPlayer.playFile(
            id = "dict_user",
            file = file,
            onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
        )
    }

    fun onMicPermissionDenied() {
        _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
    }

    fun toggleStar(entry: DictionaryEntry) {
        viewModelScope.launch {
            val existing = vocabDao.getCard(entry.simplified)
            val card = existing?.copy(starred = !existing.starred) ?: VocabCardEntity(
                simplified = entry.simplified,
                pinyin = entry.pinyin,
                meaningTr = entry.turkishGloss,
                meaningEn = entry.englishGloss,
                hskLevel = entry.hskLevel ?: 1,
                starred = true,
                createdAtEpochMs = System.currentTimeMillis()
            )
            vocabDao.upsertCard(card)
        }
    }

    fun playChineseTts(text: String, slow: Boolean) {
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
                    id = if (slow) "dict_slow" else "dict_normal",
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "TTS error", messageRes = null) }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(messageRes = null, messageText = null) }
    }

    override fun onCleared() {
        audioPlayer.stopByPrefix("dict_")
        audioRecorderManager.cancelRecording()
        super.onCleared()
    }
}
