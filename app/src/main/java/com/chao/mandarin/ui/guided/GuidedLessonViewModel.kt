package com.chao.mandarin.ui.guided

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.AudioRecorderManager
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.SessionDao
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.FillChoice
import com.chao.mandarin.data.repository.GuidedLesson
import com.chao.mandarin.data.repository.GuidedLessonRepository
import com.chao.mandarin.data.repository.GuidedStep
import com.chao.mandarin.data.repository.GuidedStepType
import com.chao.mandarin.data.repository.MemoryRepository
import com.chao.mandarin.data.repository.WordAnalysisRepository
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.domain.model.WordAiAnalysis
import com.chao.mandarin.domain.usecase.EvaluateSpeechUseCase
import com.chao.mandarin.domain.usecase.SpeechEvaluationOutput
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt

data class GuidedLessonUiState(
    val lesson: GuidedLesson? = null,
    val stepIndex: Int = 0,
    val isComplete: Boolean = false,
    val showPromptText: Boolean = true,
    val showPinyin: Boolean = true,
    val showTranslation: Boolean = true,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val selectedChoiceHanzi: String? = null,
    val isChoiceCorrect: Boolean = false,
    val isChoiceWrong: Boolean = false,
    val isRecording: Boolean = false,
    val amplitude: Float = 0f,
    val micLiveState: MicLiveState = MicLiveState(),
    val isProcessing: Boolean = false,
    val isSynthesizing: Boolean = false,
    val currentEvaluation: SpeechEvaluationOutput? = null,
    val lastRecordingFile: File? = null,
    val stepScores: Map<String, Int> = emptyMap(),
    val weakChars: List<CharPronunciationScore> = emptyList(),
    val selectedPopoverSegment: ChineseSegment? = null,
    val selectedPopoverKey: String? = null,
    val popoverDictionaryEntry: DictionaryEntry? = null,
    val analysisWord: String? = null,
    val analysisEntry: DictionaryEntry? = null,
    val analysisResult: WordAiAnalysis? = null,
    val isAnalysisLoading: Boolean = false,
    val analysisError: String? = null,
    val starredWords: Set<String> = emptySet(),
    val showDetailSheet: Boolean = false,
    val detailInitialIndex: Int = 0,
    val hasAzureSpeech: Boolean = false,
    val language: AppLanguage = AppLanguage.TURKISH,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
) {
    val currentStep: GuidedStep? get() = lesson?.steps?.getOrNull(stepIndex)
    val totalSteps: Int get() = lesson?.steps?.size ?: 0
    val averageScore: Int
        get() = if (stepScores.isEmpty()) 0 else stepScores.values.average().roundToInt()
    val progress: Float
        get() = when {
            totalSteps == 0 -> 0f
            isComplete -> 1f
            else -> (stepIndex + 1f) / totalSteps.toFloat()
        }
    val canSpeakCurrentStep: Boolean
        get() = currentStep?.let { step ->
            step.type != GuidedStepType.FILL_IN_AND_SPEAK || isChoiceCorrect
        } ?: false
}

@HiltViewModel
class GuidedLessonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val guidedLessonRepository: GuidedLessonRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val wordAnalysisRepository: WordAnalysisRepository,
    private val memoryRepository: MemoryRepository,
    private val audioRecorderManager: AudioRecorderManager,
    private val audioPlayer: ChaoAudioPlayer,
    private val azureSpeechClient: AzureSpeechClient,
    private val evaluateSpeechUseCase: EvaluateSpeechUseCase,
    private val secretStoreRepository: SecretStoreRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val sessionDao: SessionDao,
    private val vocabDao: VocabDao
) : ViewModel() {

    private val lessonId: String = savedStateHandle["lessonId"] ?: "hsk1_l1"
    private val sessionId: String = "guided_${lessonId}_${UUID.randomUUID().toString().take(8)}"
    private val startedAtEpochMs: Long = System.currentTimeMillis()
    private var sessionSaved = false

    private var latestPrefs = AppPreferences()
    private var latestCreds = ApiCredentials()
    private var lastAnalysisPinyinHint: String = ""
    private var lastAnalysisContext: String = ""
    private val collectedWeakChars = mutableListOf<CharPronunciationScore>()
    private var recordingActive = false
    private var lastAutoSpokenStepId: String? = null

    private val _uiState = MutableStateFlow(
        GuidedLessonUiState(
            lesson = guidedLessonRepository.getLesson(lessonId)
        )
    )
    val uiState: StateFlow<GuidedLessonUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                latestPrefs = prefs
                _uiState.update {
                    it.copy(
                        language = prefs.language,
                        showPinyin = prefs.showPinyinDefault,
                        showTranslation = prefs.showTranslationDefault
                    )
                }
            }
        }
        viewModelScope.launch {
            secretStoreRepository.credentials.collect { creds ->
                latestCreds = creds
                _uiState.update { it.copy(hasAzureSpeech = creds.hasAzureSpeech) }
                maybeAutoSpeakCurrentStepPrompt()
            }
        }
        viewModelScope.launch {
            vocabDao.observeStarredCards().collect { cards ->
                _uiState.update { it.copy(starredWords = cards.map { c -> c.simplified }.toSet()) }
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
    }

    fun togglePromptText() {
        _uiState.update { it.copy(showPromptText = !it.showPromptText) }
    }

    fun togglePinyin() {
        _uiState.update { it.copy(showPinyin = !it.showPinyin) }
    }

    fun toggleTranslation() {
        _uiState.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun setVoiceGender(gender: VoiceGender) {
        _uiState.update { it.copy(voiceGender = gender) }
    }

    fun selectFillChoice(choice: FillChoice) {
        if (choice.isCorrect) {
            _uiState.update {
                it.copy(
                    selectedChoiceHanzi = choice.hanzi,
                    isChoiceCorrect = true,
                    isChoiceWrong = false
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    selectedChoiceHanzi = choice.hanzi,
                    isChoiceCorrect = false,
                    isChoiceWrong = true,
                    messageRes = R.string.guided_choice_wrong,
                    messageText = null
                )
            }
        }
    }

    private fun maybeAutoSpeakCurrentStepPrompt() {
        val state = _uiState.value
        val step = state.currentStep ?: return
        if (state.isComplete || !latestCreds.hasAzureSpeech || lastAutoSpokenStepId == step.id) return
        val prompt = step.promptPlainText.trim()
        if (prompt.isEmpty()) return
        lastAutoSpokenStepId = step.id
        playChineseText(prompt, slow = false, isPrompt = true)
    }

    fun playChineseText(text: String, slow: Boolean, isPrompt: Boolean = false) {
        if (text.isBlank()) return
        if (!latestCreds.hasAzureSpeech) {
            if (!isPrompt) {
                _uiState.update { it.copy(messageRes = R.string.tts_needs_azure, messageText = null) }
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizing = true) }
            val result = azureSpeechClient.synthesizeToCachedFile(
                key = latestCreds.azureSpeechKey,
                region = latestCreds.azureSpeechRegion,
                text = text,
                gender = _uiState.value.voiceGender,
                slow = slow,
                tier = latestCreds.azureSpeechTier
            )
            _uiState.update { it.copy(isSynthesizing = false) }
            result.onSuccess { file ->
                val playbackId = when {
                    isPrompt && slow -> "guided_prompt_slow"
                    isPrompt -> "guided_prompt"
                    slow -> "guided_slow"
                    else -> "guided_normal"
                }
                audioPlayer.playFile(
                    id = playbackId,
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "TTS error", messageRes = null) }
            }
        }
    }

    fun playUserRecording() {
        val file = _uiState.value.lastRecordingFile ?: return
        audioPlayer.playFile(
            id = "guided_user",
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
            _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
        }
    }

    fun stopRecordingAndEvaluate() {
        if (!recordingActive) return
        recordingActive = false
        val step = _uiState.value.currentStep ?: run {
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
            val output = evaluateSpeechUseCase(recorded, step.targetSegments)
            val weakInStep = output.scoredSegments
                .flatMap { it.charScores }
                .filter { (it.toneScore ?: it.accuracyScore ?: 100) < 70 || it.status == com.chao.mandarin.domain.model.ScoreStatus.NEEDS_REVIEW }
            collectedWeakChars.addAll(weakInStep)

            _uiState.update {
                it.copy(
                    isProcessing = false,
                    currentEvaluation = output,
                    lastRecordingFile = output.localAudioFile,
                    stepScores = it.stepScores + (step.id to output.overallScore),
                    weakChars = collectedWeakChars.distinctBy { c -> c.char }
                )
            }
        }
    }

    fun onPermissionDenied() {
        _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
    }

    fun nextOrSkipStep() {
        val state = _uiState.value
        val lesson = state.lesson ?: return
        audioPlayer.stop()
        if (state.stepIndex < lesson.steps.lastIndex) {
            _uiState.update {
                it.copy(
                    stepIndex = it.stepIndex + 1,
                    selectedChoiceHanzi = null,
                    isChoiceCorrect = false,
                    isChoiceWrong = false,
                    currentEvaluation = null,
                    lastRecordingFile = null,
                    selectedPopoverSegment = null,
                    selectedPopoverKey = null,
                    showDetailSheet = false,
                    detailInitialIndex = 0
                )
            }
            maybeAutoSpeakCurrentStepPrompt()
        } else {
            _uiState.update {
                it.copy(
                    isComplete = true,
                    selectedPopoverSegment = null,
                    selectedPopoverKey = null,
                    showDetailSheet = false
                )
            }
            persistLessonSummaryIfNeeded()
        }
    }

    fun retryLesson() {
        audioPlayer.stopByPrefix("guided_")
        audioRecorderManager.cancelRecording()
        collectedWeakChars.clear()
        sessionSaved = false
        lastAutoSpokenStepId = null
        _uiState.update {
            it.copy(
                stepIndex = 0,
                isComplete = false,
                selectedChoiceHanzi = null,
                isChoiceCorrect = false,
                isChoiceWrong = false,
                currentEvaluation = null,
                lastRecordingFile = null,
                stepScores = emptyMap(),
                weakChars = emptyList(),
                selectedPopoverSegment = null,
                selectedPopoverKey = null,
                showDetailSheet = false
            )
        }
        maybeAutoSpeakCurrentStepPrompt()
    }

    fun selectWordForPopover(key: String, segment: ChineseSegment) {
        val dictEntry = dictionaryRepository.lookupInstant(segment.hanzi)
        _uiState.update {
            if (it.selectedPopoverKey == key) {
                it.copy(
                    selectedPopoverSegment = null,
                    selectedPopoverKey = null,
                    popoverDictionaryEntry = null
                )
            } else {
                it.copy(
                    selectedPopoverSegment = segment,
                    selectedPopoverKey = key,
                    popoverDictionaryEntry = dictEntry
                )
            }
        }
    }

    fun dismissPopover() {
        _uiState.update {
            it.copy(
                selectedPopoverSegment = null,
                selectedPopoverKey = null,
                popoverDictionaryEntry = null
            )
        }
    }

    fun openWordAnalysis(segment: ChineseSegment) {
        lastAnalysisPinyinHint = segment.pinyin
        lastAnalysisContext = _uiState.value.currentStep?.targetPlainText.orEmpty()
        runWordAnalysis(segment.hanzi, forceRefresh = false)
    }

    fun retryWordAnalysis() {
        val word = _uiState.value.analysisWord ?: return
        runWordAnalysis(word, forceRefresh = true)
    }

    private fun runWordAnalysis(simplified: String, forceRefresh: Boolean) {
        val entryInstant = dictionaryRepository.lookupInstant(simplified)
        _uiState.update {
            it.copy(
                analysisWord = simplified,
                analysisEntry = entryInstant,
                analysisResult = if (forceRefresh) null else it.analysisResult?.takeIf { a -> a.simplified == simplified },
                isAnalysisLoading = true,
                analysisError = null
            )
        }
        viewModelScope.launch {
            val loadedEntry = dictionaryRepository.lookup(simplified)
            if (loadedEntry != null) {
                _uiState.update { state ->
                    if (state.analysisWord == simplified) state.copy(analysisEntry = loadedEntry) else state
                }
            }
            val res = wordAnalysisRepository.analyzeWord(
                simplified = simplified,
                pinyinHint = lastAnalysisPinyinHint,
                sentenceContext = lastAnalysisContext,
                forceRefresh = forceRefresh
            )
            res.onSuccess { analysis ->
                _uiState.update { state ->
                    if (state.analysisWord == simplified) {
                        state.copy(analysisResult = analysis, isAnalysisLoading = false, analysisError = null)
                    } else state
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    if (state.analysisWord == simplified) {
                        state.copy(isAnalysisLoading = false, analysisError = err.message ?: "AI analysis unavailable")
                    } else state
                }
            }
        }
    }

    fun dismissWordAnalysis() {
        _uiState.update {
            it.copy(
                analysisWord = null,
                analysisEntry = null,
                analysisResult = null,
                isAnalysisLoading = false,
                analysisError = null
            )
        }
    }

    fun toggleStar(segment: ChineseSegment) {
        val step = _uiState.value.currentStep
        val lesson = _uiState.value.lesson
        viewModelScope.launch {
            val existing = vocabDao.getCard(segment.hanzi)
            val dict = dictionaryRepository.lookup(segment.hanzi)
            val now = System.currentTimeMillis()
            val card = if (existing != null) {
                existing.copy(starred = !existing.starred)
            } else {
                VocabCardEntity(
                    simplified = segment.hanzi,
                    pinyin = segment.pinyin.ifBlank { dict?.pinyin.orEmpty() },
                    meaningTr = segment.glossTr.ifBlank { dict?.turkishGloss.orEmpty() },
                    meaningEn = segment.glossEn.ifBlank { dict?.englishGloss.orEmpty() },
                    hskLevel = dict?.hskLevel ?: lesson?.hskLevel ?: 1,
                    exampleHanzi = step?.targetPlainText.orEmpty(),
                    starred = true,
                    createdAtEpochMs = now
                )
            }
            vocabDao.upsertCard(card)
        }
    }

    fun toggleStarByWord(simplified: String) {
        val dict = dictionaryRepository.lookupInstant(simplified)
        toggleStar(
            ChineseSegment(
                hanzi = simplified,
                pinyin = dict?.pinyin.orEmpty(),
                glossTr = dict?.turkishGloss.orEmpty(),
                glossEn = dict?.englishGloss.orEmpty()
            )
        )
    }

    fun openDetailSheet(initialIndex: Int = 0) {
        if (_uiState.value.currentEvaluation == null) return
        _uiState.update {
            it.copy(
                showDetailSheet = true,
                detailInitialIndex = initialIndex,
                selectedPopoverSegment = null,
                selectedPopoverKey = null,
                popoverDictionaryEntry = null
            )
        }
    }

    fun dismissDetailSheet() {
        _uiState.update { it.copy(showDetailSheet = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(messageRes = null, messageText = null) }
    }

    private fun persistLessonSummaryIfNeeded() {
        if (sessionSaved) return
        val state = _uiState.value
        val lesson = state.lesson ?: return
        sessionSaved = true
        val now = System.currentTimeMillis()

        viewModelScope.launch {
            sessionDao.upsertSession(
                SessionEntity(
                    id = sessionId,
                    mode = "guided",
                    sceneTitle = lesson.title(state.language),
                    voiceGender = state.voiceGender.name.lowercase(),
                    hskLevel = lesson.hskLevel,
                    averageScore = if (state.stepScores.isNotEmpty()) state.averageScore else null,
                    tasksCompleted = state.stepScores.size,
                    tasksTotal = lesson.steps.size,
                    createdAtEpochMs = startedAtEpochMs,
                    endedAtEpochMs = now
                )
            )
            val uniqueWeak = collectedWeakChars.distinctBy { it.char }
            uniqueWeak.forEach { weak ->
                val pair = weak.heardTone
                    ?.takeIf { it != weak.expectedSpokenTone }
                    ?.let { "T${weak.expectedSpokenTone}->T$it" }
                memoryRepository.recordMistake(
                    sessionId = sessionId,
                    category = "tone",
                    targetText = weak.char.toString(),
                    toneErrorPair = pair,
                    noteTr = "${weak.pinyin} · Beklenen ${weak.expectedSpokenTone}. ton",
                    noteEn = "${weak.pinyin} · Expected tone ${weak.expectedSpokenTone}"
                )
            }
        }
    }

    override fun onCleared() {
        audioPlayer.stopByPrefix("guided_")
        audioRecorderManager.cancelRecording()
        super.onCleared()
    }
}
