package com.chao.mandarin.ui.tonecamp

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.AudioRecorderManager
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.repository.GuidedLessonRepository
import com.chao.mandarin.data.repository.ToneCampCard
import com.chao.mandarin.data.repository.ToneCampCategory
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.domain.usecase.EvaluateSpeechUseCase
import com.chao.mandarin.domain.usecase.SpeechEvaluationOutput
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ToneCampUiState(
    val selectedCategory: ToneCampCategory = ToneCampCategory.TONES_BASIC,
    val cards: List<ToneCampCard> = emptyList(),
    val cardIndex: Int = 0,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val isRecording: Boolean = false,
    val amplitude: Float = 0f,
    val micLiveState: MicLiveState = MicLiveState(),
    val isProcessing: Boolean = false,
    val isSynthesizing: Boolean = false,
    val evaluation: SpeechEvaluationOutput? = null,
    val lastRecordingFile: File? = null,
    val showDetailSheet: Boolean = false,
    val selectedCharIndex: Int = 0,
    val hasAzureSpeech: Boolean = false,
    val language: AppLanguage = AppLanguage.TURKISH,
    val playingId: String? = null,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
) {
    val currentCard: ToneCampCard? get() = cards.getOrNull(cardIndex)
}

@HiltViewModel
class ToneCampViewModel @Inject constructor(
    private val guidedLessonRepository: GuidedLessonRepository,
    private val audioRecorderManager: AudioRecorderManager,
    private val audioPlayer: ChaoAudioPlayer,
    private val azureSpeechClient: AzureSpeechClient,
    private val evaluateSpeechUseCase: EvaluateSpeechUseCase,
    private val secretStoreRepository: SecretStoreRepository,
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private var latestPrefs = AppPreferences()
    private var latestCreds = ApiCredentials()
    private var recordingActive = false

    private val _uiState = MutableStateFlow(
        ToneCampUiState(
            cards = guidedLessonRepository.getToneCampCards(ToneCampCategory.TONES_BASIC)
        )
    )
    val uiState: StateFlow<ToneCampUiState> = _uiState.asStateFlow()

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
                _uiState.update { it.copy(hasAzureSpeech = creds.hasAzureSpeech) }
            }
        }
        viewModelScope.launch {
            audioRecorderManager.isRecording.collect { recording ->
                _uiState.update { it.copy(isRecording = recording) }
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
            audioPlayer.playingId.collect { id ->
                _uiState.update { it.copy(playingId = id) }
            }
        }
    }

    fun selectCategory(category: ToneCampCategory) {
        if (_uiState.value.selectedCategory == category) return
        audioPlayer.stop()
        recordingActive = false
        audioRecorderManager.cancelRecording()
        val cards = guidedLessonRepository.getToneCampCards(category)
        _uiState.update {
            it.copy(
                selectedCategory = category,
                cards = cards,
                cardIndex = 0,
                evaluation = null,
                lastRecordingFile = null,
                showDetailSheet = false,
                selectedCharIndex = 0
            )
        }
    }

    fun nextCard() {
        val state = _uiState.value
        if (state.cardIndex < state.cards.lastIndex) {
            audioPlayer.stop()
            _uiState.update {
                it.copy(
                    cardIndex = it.cardIndex + 1,
                    evaluation = null,
                    lastRecordingFile = null,
                    showDetailSheet = false,
                    selectedCharIndex = 0
                )
            }
        }
    }

    fun prevCard() {
        val state = _uiState.value
        if (state.cardIndex > 0) {
            audioPlayer.stop()
            _uiState.update {
                it.copy(
                    cardIndex = it.cardIndex - 1,
                    evaluation = null,
                    lastRecordingFile = null,
                    showDetailSheet = false,
                    selectedCharIndex = 0
                )
            }
        }
    }

    fun toggleVoiceGender() {
        _uiState.update {
            it.copy(
                voiceGender = if (it.voiceGender == VoiceGender.FEMALE) VoiceGender.MALE else VoiceGender.FEMALE
            )
        }
    }

    fun playModel(slow: Boolean) {
        val card = _uiState.value.currentCard ?: return
        if (!latestCreds.hasAzureSpeech) {
            _uiState.update { it.copy(messageRes = R.string.tts_needs_azure, messageText = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizing = true) }
            val result = azureSpeechClient.synthesizeToCachedFile(
                key = latestCreds.azureSpeechKey,
                region = latestCreds.azureSpeechRegion,
                text = card.plainText,
                gender = _uiState.value.voiceGender,
                slow = slow,
                tier = latestCreds.azureSpeechTier
            )
            _uiState.update { it.copy(isSynthesizing = false) }
            result.onSuccess { file ->
                val tag = if (slow) "tc_slow" else "tc_normal"
                audioPlayer.playFile(
                    id = tag,
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(messageText = err.message ?: "TTS error", messageRes = null)
                }
            }
        }
    }

    fun playUserRecording() {
        val file = _uiState.value.lastRecordingFile ?: return
        audioPlayer.playFile(
            id = "tc_user",
            file = file,
            onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
        )
    }

    fun startRecording() {
        if (recordingActive) return
        audioPlayer.stop()
        val started = audioRecorderManager.startRecording(
            sourceMode = latestPrefs.audioSourceMode,
            onAutoStop = ::stopRecordingAndEvaluate,
            onNoSpeechTimeout = {
                recordingActive = false
                _uiState.update { it.copy(messageRes = R.string.mic_no_speech_timeout, messageText = null) }
            }
        )
        if (started) {
            recordingActive = true
        } else {
            _uiState.update {
                it.copy(messageRes = R.string.mic_permission_denied, messageText = null)
            }
        }
    }

    fun stopRecordingAndEvaluate() {
        if (!recordingActive) return
        recordingActive = false
        val card = _uiState.value.currentCard ?: run {
            audioRecorderManager.cancelRecording()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val recorded = audioRecorderManager.stopRecording()
            if (recorded == null) {
                _uiState.update { it.copy(isProcessing = false) }
                return@launch
            }
            val output = evaluateSpeechUseCase(recorded, card.segments)
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    evaluation = output,
                    lastRecordingFile = output.localAudioFile,
                    selectedCharIndex = 0
                )
            }
        }
    }

    fun onPermissionDenied() {
        _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
    }

    fun openDetailSheet(charIndex: Int = 0) {
        if (_uiState.value.evaluation == null) return
        _uiState.update {
            it.copy(showDetailSheet = true, selectedCharIndex = charIndex)
        }
    }

    fun dismissDetailSheet() {
        _uiState.update { it.copy(showDetailSheet = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(messageRes = null, messageText = null) }
    }

    override fun onCleared() {
        audioPlayer.stopByPrefix("tc_")
        audioRecorderManager.cancelRecording()
        super.onCleared()
    }
}
