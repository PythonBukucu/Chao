package com.chao.mandarin.ui.chat

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.AudioRecorderManager
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.core.audio.RecordedAudio
import com.chao.mandarin.core.chinese.ChineseSegmentNormalizer
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.core.chinese.MandarinMiniLexicon
import com.chao.mandarin.core.chinese.TranslationSanitizer
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.ai.ChatHistoryTurn
import com.chao.mandarin.data.ai.GeminiLlmClient
import com.chao.mandarin.data.ai.LlmPrompts
import com.chao.mandarin.data.ai.NativeHelperResponse
import com.chao.mandarin.data.ai.SmartFreeLlmRouter
import com.chao.mandarin.data.backup.DriveOffloadManager
import com.chao.mandarin.data.backup.GoogleDriveAuthManager
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.MessageEntity
import com.chao.mandarin.data.local.db.SessionDao
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.MemoryRepository
import com.chao.mandarin.data.repository.RolePlayScenarioRepository
import com.chao.mandarin.data.repository.RolePlaySessionStateJson
import com.chao.mandarin.data.repository.WordAnalysisRepository
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.domain.model.CharPronunciationScore
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.CorrectionSeverity
import com.chao.mandarin.domain.model.GrammarCorrection
import com.chao.mandarin.domain.model.RegisterStyle
import com.chao.mandarin.domain.model.ReplySuggestion
import com.chao.mandarin.domain.model.RolePlayScenarioConfig
import com.chao.mandarin.domain.model.ScenarioTask
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.domain.model.WordAiAnalysis
import com.chao.mandarin.domain.usecase.EvaluateSpeechUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt

data class RolePlayMessageUi(
    val id: String,
    val isUser: Boolean,
    val hanzi: String,
    val segments: List<ChineseSegment>,
    val translationTr: String = "",
    val translationEn: String = "",
    val overallScore: Int? = null,
    val correction: GrammarCorrection? = null,
    val localAudioPath: String? = null,
    val driveAudioFileId: String? = null,
    val showTranslationOverride: Boolean? = null,
    val isEvaluatingAudio: Boolean = false,
    val isCoachingLoading: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    fun translation(language: AppLanguage): String =
        TranslationSanitizer.selectCleanTranslation(
            tr = translationTr,
            en = translationEn,
            language = language,
            sourceHanzi = hanzi
        )
}

enum class ActiveMicPurpose {
    NONE,
    CHINESE_TURN,
    NATIVE_HELPER
}

data class RolePlayUiState(
    val sessionId: String = "",
    val config: RolePlayScenarioConfig = RolePlayScenarioConfig(
        scene = "问路",
        userRole = "游客",
        aiRole = "行人"
    ),
    val messages: List<RolePlayMessageUi> = emptyList(),
    val tasks: List<ScenarioTask> = emptyList(),
    val suggestions: List<ReplySuggestion> = emptyList(),
    val lockedTarget: ReplySuggestion? = null,
    val showChecklistSheet: Boolean = false,
    val showSuggestionsPanel: Boolean = false,
    val showNativeHelperSheet: Boolean = false,
    val nativeHelperInput: String = "",
    val nativeHelperResult: NativeHelperResponse? = null,
    val isNativeHelperLoading: Boolean = false,
    val showPinyin: Boolean = true,
    val showGlobalTranslation: Boolean = true,
    val isRecordingChinese: Boolean = false,
    val isRecordingNative: Boolean = false,
    val amplitude: Float = 0f,
    val micLiveState: MicLiveState = MicLiveState(),
    val isRecognizingStt: Boolean = false,
    val isAiTyping: Boolean = false,
    val isSynthesizingTts: Boolean = false,
    val latestFeedbackThumb: Int = 0, // 0 none, 1 up, -1 down
    val selectedPopoverKey: String? = null,
    val selectedPopoverSegment: ChineseSegment? = null,
    val popoverDictionaryEntry: DictionaryEntry? = null,
    val analysisWord: String? = null,
    val analysisEntry: DictionaryEntry? = null,
    val analysisResult: WordAiAnalysis? = null,
    val isAnalysisLoading: Boolean = false,
    val analysisError: String? = null,
    val starredWords: Set<String> = emptySet(),
    val detailCharScores: List<CharPronunciationScore> = emptyList(),
    val detailAudioPath: String? = null,
    val detailReferenceText: String = "",
    val showDetailSheet: Boolean = false,
    val hasAzureSpeech: Boolean = false,
    val hasAnyLlm: Boolean = false,
    val language: AppLanguage = AppLanguage.TURKISH,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
) {
    val completedTasksCount: Int get() = tasks.count { it.isCompleted }
    val latestAiMessage: RolePlayMessageUi? get() = messages.lastOrNull { !it.isUser }
}

@HiltViewModel
class RolePlayViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val sessionDao: SessionDao,
    private val vocabDao: VocabDao,
    private val memoryRepository: MemoryRepository,
    private val driveOffloadManager: DriveOffloadManager,
    private val driveAuthManager: GoogleDriveAuthManager,
    private val scenarioRepository: RolePlayScenarioRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val wordAnalysisRepository: WordAnalysisRepository,
    private val audioRecorderManager: AudioRecorderManager,
    private val audioPlayer: ChaoAudioPlayer,
    private val azureSpeechClient: AzureSpeechClient,
    private val evaluateSpeechUseCase: EvaluateSpeechUseCase,
    private val llmRouter: SmartFreeLlmRouter,
    private val geminiClient: GeminiLlmClient,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val json: Json
) : ViewModel() {

    private val sessionId: String = savedStateHandle["sessionId"] ?: ""
    private var latestPrefs = AppPreferences()
    private var latestCreds = ApiCredentials()
    private var currentSessionEntity: SessionEntity? = null
    private var activeMicPurpose = ActiveMicPurpose.NONE
    private var lastAnalysisPinyinHint: String = ""
    private var lastAnalysisContext: String = ""
    private var lastPopoverSentenceContext: String = ""
    private var learnerMemoryBlock: String = ""
    private var sessionLoaded = false
    private var hasAutoSpokenOpening = false

    private val _uiState = MutableStateFlow(RolePlayUiState(sessionId = sessionId))
    val uiState: StateFlow<RolePlayUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val isFirst = latestPrefs == AppPreferences() && _uiState.value.messages.isEmpty()
                latestPrefs = prefs
                _uiState.update {
                    it.copy(
                        language = prefs.language,
                        showPinyin = if (isFirst) prefs.showPinyinDefault else it.showPinyin,
                        showGlobalTranslation = if (isFirst) prefs.showTranslationDefault else it.showGlobalTranslation
                    )
                }
            }
        }
        viewModelScope.launch {
            secretStoreRepository.credentials.collect { creds ->
                latestCreds = creds
                _uiState.update {
                    it.copy(
                        hasAzureSpeech = creds.hasAzureSpeech,
                        hasAnyLlm = creds.hasAzureFoundry || creds.hasGemini
                    )
                }
                maybeAutoSpeakInitialAiTurn()
            }
        }
        viewModelScope.launch {
            vocabDao.observeStarredCards().collect { cards ->
                _uiState.update { it.copy(starredWords = cards.map { c -> c.simplified }.toSet()) }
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
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val creds = secretStoreRepository.credentials.first()
            latestPrefs = prefs
            latestCreds = creds

            val session = sessionDao.getSession(sessionId)
            currentSessionEntity = session
            val rawMessages = sessionDao.getMessages(sessionId)

            val metaEntity = rawMessages.firstOrNull { it.role == "system_prompt" }
            val meta = metaEntity?.segmentsJson?.let {
                runCatching { json.decodeFromString(RolePlaySessionStateJson.serializer(), it) }.getOrNull()
            }

            val config = meta?.config ?: if (session != null) {
                RolePlayScenarioConfig(
                    scene = session.sceneTitle,
                    userRole = session.userRole.ifBlank { "游客" },
                    aiRole = session.aiRole.ifBlank { "行人" },
                    voiceGender = if (session.voiceGender.equals("male", ignoreCase = true)) {
                        VoiceGender.MALE
                    } else {
                        VoiceGender.FEMALE
                    },
                    registerStyle = RegisterStyle.fromDb(session.registerStyle),
                    hskLevel = session.hskLevel.coerceIn(1, 2),
                    tasks = scenarioRepository.defaultTasksForCustomTopic()
                )
            } else {
                RolePlayScenarioConfig(scene = "问路", userRole = "游客", aiRole = "行人")
            }

            val tasks = meta?.tasks?.ifEmpty { config.tasks } ?: config.tasks
            learnerMemoryBlock = memoryRepository.buildPromptMemoryBlock()
            val chatMessages = rawMessages
                .filter { it.role == "user" || it.role == "assistant" }
                .map { entity ->
                    val segs = runCatching {
                        json.decodeFromString(ListSerializer(ChineseSegment.serializer()), entity.segmentsJson)
                    }.getOrNull().orEmpty().ifEmpty { MandarinMiniLexicon.segmentOffline(entity.hanzi) }
                    val corr = entity.correctionJson?.let {
                        runCatching { json.decodeFromString(GrammarCorrection.serializer(), it) }.getOrNull()
                    }
                    RolePlayMessageUi(
                        id = entity.id,
                        isUser = entity.role == "user",
                        hanzi = entity.hanzi,
                        segments = segs,
                        translationTr = entity.translationTr,
                        translationEn = entity.translationEn,
                        overallScore = entity.overallScore,
                        correction = corr,
                        localAudioPath = entity.localAudioPath,
                        driveAudioFileId = entity.driveAudioFileId,
                        createdAtEpochMs = entity.createdAtEpochMs
                    )
                }

            _uiState.update {
                it.copy(
                    config = config,
                    tasks = tasks,
                    messages = chatMessages,
                    suggestions = meta?.latestSuggestions.orEmpty(),
                    showPinyin = prefs.showPinyinDefault,
                    showGlobalTranslation = prefs.showTranslationDefault,
                    language = prefs.language,
                    hasAzureSpeech = creds.hasAzureSpeech,
                    hasAnyLlm = creds.hasAzureFoundry || creds.hasGemini
                )
            }

            sessionLoaded = true
            if (chatMessages.isEmpty()) {
                generateOpeningAiTurn(config)
            } else {
                maybeAutoSpeakInitialAiTurn()
                if (creds.hasGemini || creds.hasAzureFoundry) {
                    repairCorruptedMessageTranslations(chatMessages)
                }
            }
        }
    }

    private fun maybeAutoSpeakInitialAiTurn() {
        if (!sessionLoaded || hasAutoSpokenOpening || !latestCreds.hasAzureSpeech || _uiState.value.isAiTyping) {
            return
        }
        val aiToSpeak = _uiState.value.latestAiMessage ?: return
        if (aiToSpeak.hanzi.isNotBlank()) {
            hasAutoSpokenOpening = true
            playChineseTts(aiToSpeak.hanzi, slow = false)
        }
    }

    private fun repairCorruptedMessageTranslations(messages: List<RolePlayMessageUi>) {
        val corrupted = messages.filter { msg ->
            msg.hanzi.isNotBlank() &&
                TranslationSanitizer.sanitizeSentenceTranslation(msg.translationTr, msg.hanzi).isBlank()
        }
        if (corrupted.isEmpty()) return
        viewModelScope.launch {
            for (msg in corrupted) {
                val repaired = llmRouter.translateMandarinSentence(
                    providerMode = latestPrefs.llmProvider,
                    credentials = latestCreds,
                    hanzi = msg.hanzi
                ).getOrNull() ?: continue
                val (newTr, newEn) = repaired
                if (newTr.isBlank() && newEn.isBlank()) continue
                var patched: RolePlayMessageUi? = null
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.map { cur ->
                            if (cur.id == msg.id) {
                                val finalTr = TranslationSanitizer
                                    .sanitizeSentenceTranslation(cur.translationTr, cur.hanzi)
                                    .ifBlank { newTr }
                                val finalEn = TranslationSanitizer
                                    .sanitizeSentenceTranslation(cur.translationEn, cur.hanzi)
                                    .ifBlank { newEn }
                                cur.copy(
                                    translationTr = finalTr,
                                    translationEn = finalEn
                                ).also { patched = it }
                            } else cur
                        }
                    )
                }
                patched?.let { persistMessage(it) }
            }
        }
    }

    private fun generateOpeningAiTurn(config: RolePlayScenarioConfig) {
        if (!latestCreds.hasAzureFoundry && !latestCreds.hasGemini) {
            // Friendly offline starter when user hasn't added an LLM key yet
            val fallbackText = "你好！请问你要说什么？"
            val msg = RolePlayMessageUi(
                id = "ai_${UUID.randomUUID().toString().take(8)}",
                isUser = false,
                hanzi = fallbackText,
                segments = MandarinMiniLexicon.segmentOffline(fallbackText),
                translationTr = "Merhaba! Affedersiniz, ne söylemek istersiniz?",
                translationEn = "Hello! What would you like to say?"
            )
            _uiState.update {
                it.copy(
                    messages = listOf(msg),
                    messageRes = R.string.rp_needs_llm_key,
                    messageText = null
                )
            }
            persistMessage(msg)
            if (latestCreds.hasAzureSpeech) {
                hasAutoSpokenOpening = true
                playChineseTts(fallbackText, slow = false)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAiTyping = true) }
            val result = llmRouter.generateOpeningTurn(
                providerMode = latestPrefs.llmProvider,
                credentials = latestCreds,
                config = config,
                memoryPromptBlock = learnerMemoryBlock
            )
            _uiState.update { it.copy(isAiTyping = false) }
            result.onSuccess { opening ->
                val aiMsg = RolePlayMessageUi(
                    id = "ai_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    hanzi = opening.aiHanzi,
                    segments = opening.aiSegments,
                    translationTr = opening.translationTr,
                    translationEn = opening.translationEn
                )
                _uiState.update {
                    it.copy(
                        messages = it.messages + aiMsg,
                        suggestions = opening.suggestions
                    )
                }
                persistMessage(aiMsg)
                persistMetaState()
                if (latestCreds.hasAzureSpeech) {
                    hasAutoSpokenOpening = true
                    playChineseTts(aiMsg.hanzi, slow = false)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(messageText = err.message ?: "Opening turn failed", messageRes = null)
                }
            }
        }
    }

    fun togglePinyin() {
        _uiState.update { it.copy(showPinyin = !it.showPinyin) }
    }

    fun toggleGlobalTranslation() {
        _uiState.update { it.copy(showGlobalTranslation = !it.showGlobalTranslation) }
    }

    fun toggleBubbleTranslation(msgId: String) {
        val global = _uiState.value.showGlobalTranslation
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == msgId) {
                        val currentShown = msg.showTranslationOverride ?: global
                        msg.copy(showTranslationOverride = !currentShown)
                    } else {
                        msg
                    }
                }
            )
        }
    }

    fun setChecklistSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showChecklistSheet = visible) }
    }

    fun toggleSuggestionsPanel() {
        _uiState.update { it.copy(showSuggestionsPanel = !it.showSuggestionsPanel) }
    }

    fun lockTargetSuggestion(suggestion: ReplySuggestion?) {
        _uiState.update {
            it.copy(lockedTarget = suggestion, showSuggestionsPanel = false)
        }
    }

    fun setNativeHelperVisible(visible: Boolean) {
        if (!visible && activeMicPurpose == ActiveMicPurpose.NATIVE_HELPER) {
            audioRecorderManager.cancelRecording()
            activeMicPurpose = ActiveMicPurpose.NONE
            _uiState.update { it.copy(isRecordingNative = false) }
        }
        _uiState.update { it.copy(showNativeHelperSheet = visible) }
    }

    fun updateNativeHelperInput(value: String) {
        _uiState.update { it.copy(nativeHelperInput = value) }
    }

    fun startChineseMic() {
        if (activeMicPurpose != ActiveMicPurpose.NONE) return
        audioPlayer.stop()
        val started = audioRecorderManager.startRecording(
            sourceMode = latestPrefs.audioSourceMode,
            onAutoStop = ::stopChineseMicAndSendTurn,
            onNoSpeechTimeout = ::onMicNoSpeechTimeout
        )
        if (started) {
            activeMicPurpose = ActiveMicPurpose.CHINESE_TURN
            _uiState.update { it.copy(isRecordingChinese = true) }
        } else {
            _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
        }
    }

    private fun onMicNoSpeechTimeout() {
        activeMicPurpose = ActiveMicPurpose.NONE
        _uiState.update {
            it.copy(
                isRecordingChinese = false,
                isRecordingNative = false,
                messageRes = R.string.mic_no_speech_timeout,
                messageText = null
            )
        }
    }

    fun stopChineseMicAndSendTurn() {
        if (activeMicPurpose != ActiveMicPurpose.CHINESE_TURN) return
        activeMicPurpose = ActiveMicPurpose.NONE
        _uiState.update { it.copy(isRecordingChinese = false, isRecognizingStt = true) }

        val locked = _uiState.value.lockedTarget
        viewModelScope.launch {
            val recorded = audioRecorderManager.stopRecording()
            if (recorded == null) {
                _uiState.update { it.copy(isRecognizingStt = false) }
                return@launch
            }

            val msgId = "u_${UUID.randomUUID().toString().take(8)}"
            val savedWavFile = savePerMessageWav(msgId, recorded.wavBytes)
            val savedRecorded = recorded.copy(localWavFile = savedWavFile)

            // Step 0: Determine zh-CN transcript (locked target bypasses extra STT wait!)
            val transcript: String
            if (locked != null) {
                transcript = locked.hanzi
            } else if (!latestCreds.hasAzureSpeech) {
                _uiState.update {
                    it.copy(
                        isRecognizingStt = false,
                        messageRes = R.string.tts_needs_azure,
                        messageText = null
                    )
                }
                return@launch
            } else {
                val sttResult = azureSpeechClient.recognizeSpeech(
                    key = latestCreds.azureSpeechKey,
                    region = latestCreds.azureSpeechRegion,
                    wavBytes = recorded.wavBytes,
                    language = "zh-CN"
                )
                if (sttResult.isFailure) {
                    _uiState.update {
                        it.copy(
                            isRecognizingStt = false,
                            messageText = sttResult.exceptionOrNull()?.message ?: "STT failed",
                            messageRes = null
                        )
                    }
                    return@launch
                }
                transcript = sttResult.getOrThrow().trim()
            }

            if (transcript.isBlank()) {
                _uiState.update {
                    it.copy(
                        isRecognizingStt = false,
                        messageRes = R.string.rp_stt_empty,
                        messageText = null
                    )
                }
                return@launch
            }

            val initialSegments = locked?.segments ?: MandarinMiniLexicon.segmentOffline(transcript)
            val previousAiLine = _uiState.value.latestAiMessage?.hanzi.orEmpty()
            val userMsg = RolePlayMessageUi(
                id = msgId,
                isUser = true,
                hanzi = transcript,
                segments = initialSegments,
                translationTr = locked?.translationTr.orEmpty(),
                translationEn = locked?.translationEn.orEmpty(),
                localAudioPath = savedWavFile.absolutePath,
                isEvaluatingAudio = true,
                isCoachingLoading = latestCreds.hasAzureFoundry || latestCreds.hasGemini
            )

            _uiState.update {
                it.copy(
                    isRecognizingStt = false,
                    lockedTarget = null,
                    showSuggestionsPanel = false,
                    messages = it.messages + userMsg
                )
            }
            persistMessage(userMsg)

            // Launch 3-lane ultra-low-latency pipeline:
            // Lane 1 (parallel): Azure Pronunciation Assessment + Kotlin YIN F0 + Sandhi
            launchLane1AudioEvaluation(userMsg.id, savedRecorded, initialSegments)

            // Lane 2 (parallel): Fast AI reply + TTS autoplay -> Lane 3 background coaching
            launchLane2AndLane3(
                userMsgId = userMsg.id,
                userHanzi = transcript,
                previousAiLine = previousAiLine,
                wavBytesForToneCheck = recorded.wavBytes
            )
        }
    }

    fun sendTypedMandarinTurn(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val previousAiLine = _uiState.value.latestAiMessage?.hanzi.orEmpty()
        val msgId = "u_${UUID.randomUUID().toString().take(8)}"
        val userMsg = RolePlayMessageUi(
            id = msgId,
            isUser = true,
            hanzi = clean,
            segments = MandarinMiniLexicon.segmentOffline(clean),
            isEvaluatingAudio = false,
            isCoachingLoading = latestCreds.hasAzureFoundry || latestCreds.hasGemini
        )
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                showNativeHelperSheet = false,
                showSuggestionsPanel = false,
                nativeHelperInput = "",
                nativeHelperResult = null,
                lockedTarget = null
            )
        }
        persistMessage(userMsg)
        launchLane2AndLane3(
            userMsgId = msgId,
            userHanzi = clean,
            previousAiLine = previousAiLine,
            wavBytesForToneCheck = null
        )
    }

    fun regenerateLatestAiReply() {
        val state = _uiState.value
        val lastUserIdx = state.messages.indexOfLast { it.isUser }
        if (lastUserIdx < 0) {
            generateOpeningAiTurn(state.config)
            return
        }
        val lastUser = state.messages[lastUserIdx]
        val trimmedHistory = state.messages.take(lastUserIdx + 1)
        _uiState.update { it.copy(messages = trimmedHistory, latestFeedbackThumb = 0) }
        launchLane2Only(lastUser.hanzi, trimmedHistory.map { ChatHistoryTurn(it.isUser, it.hanzi) })
    }

    fun setFeedbackThumb(thumb: Int) {
        _uiState.update {
            it.copy(latestFeedbackThumb = if (it.latestFeedbackThumb == thumb) 0 else thumb)
        }
    }

    // --- Native A/中 Helper Mic & Translation ---

    fun startNativeHelperMic() {
        if (activeMicPurpose != ActiveMicPurpose.NONE) return
        audioPlayer.stop()
        val started = audioRecorderManager.startRecording(
            sourceMode = latestPrefs.audioSourceMode,
            onAutoStop = ::stopNativeHelperMic,
            onNoSpeechTimeout = ::onMicNoSpeechTimeout
        )
        if (started) {
            activeMicPurpose = ActiveMicPurpose.NATIVE_HELPER
            _uiState.update { it.copy(isRecordingNative = true) }
        } else {
            _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
        }
    }

    fun stopNativeHelperMic() {
        if (activeMicPurpose != ActiveMicPurpose.NATIVE_HELPER) return
        activeMicPurpose = ActiveMicPurpose.NONE
        _uiState.update { it.copy(isRecordingNative = false, isNativeHelperLoading = true) }

        val langCode = if (_uiState.value.language == AppLanguage.TURKISH) "tr-TR" else "en-US"
        viewModelScope.launch {
            val recorded = audioRecorderManager.stopRecording()
            if (recorded == null || !latestCreds.hasAzureSpeech) {
                _uiState.update {
                    it.copy(
                        isNativeHelperLoading = false,
                        messageRes = if (!latestCreds.hasAzureSpeech) R.string.tts_needs_azure else null
                    )
                }
                return@launch
            }
            val sttResult = azureSpeechClient.recognizeSpeech(
                key = latestCreds.azureSpeechKey,
                region = latestCreds.azureSpeechRegion,
                wavBytes = recorded.wavBytes,
                language = langCode
            )
            sttResult.onSuccess { text ->
                if (text.isNotBlank()) {
                    _uiState.update { it.copy(nativeHelperInput = text) }
                    translateNativeHelperText()
                } else {
                    _uiState.update {
                        it.copy(isNativeHelperLoading = false, messageRes = R.string.rp_stt_empty)
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isNativeHelperLoading = false,
                        messageText = err.message ?: "Native STT failed",
                        messageRes = null
                    )
                }
            }
        }
    }

    fun translateNativeHelperText() {
        val text = _uiState.value.nativeHelperInput.trim()
        if (text.isEmpty()) return
        if (!latestCreds.hasAzureFoundry && !latestCreds.hasGemini) {
            _uiState.update { it.copy(messageRes = R.string.rp_needs_llm_key, messageText = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isNativeHelperLoading = true) }
            val result = llmRouter.generateNativeHelperPrompt(
                providerMode = latestPrefs.llmProvider,
                credentials = latestCreds,
                config = _uiState.value.config,
                language = _uiState.value.language,
                nativeText = text,
                latestAiLine = _uiState.value.latestAiMessage?.hanzi.orEmpty()
            )
            _uiState.update { it.copy(isNativeHelperLoading = false) }
            result.onSuccess { helper ->
                _uiState.update { it.copy(nativeHelperResult = helper) }
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "Helper failed", messageRes = null) }
            }
        }
    }

    // --- Audio playback, Popover, Vocabulary Starring, Detail Sheet ---

    fun playChineseTts(text: String, slow: Boolean) {
        if (text.isBlank()) return
        if (!latestCreds.hasAzureSpeech) {
            _uiState.update { it.copy(messageRes = R.string.tts_needs_azure, messageText = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSynthesizingTts = true) }
            val result = azureSpeechClient.synthesizeToCachedFile(
                key = latestCreds.azureSpeechKey,
                region = latestCreds.azureSpeechRegion,
                text = text,
                gender = _uiState.value.config.voiceGender,
                slow = slow,
                tier = latestCreds.azureSpeechTier
            )
            _uiState.update { it.copy(isSynthesizingTts = false) }
            result.onSuccess { file ->
                audioPlayer.playFile(
                    id = if (slow) "rp_slow" else "rp_normal",
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "TTS error", messageRes = null) }
            }
        }
    }

    fun playLocalAudio(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        audioPlayer.playFile(
            id = "rp_user_${file.name}",
            file = file,
            onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
        )
    }

    fun playMessageAudio(msg: RolePlayMessageUi) {
        val local = msg.localAudioPath?.let { File(it) }
        if (local != null && local.exists()) {
            playLocalAudio(local.absolutePath)
            return
        }
        val driveId = msg.driveAudioFileId
        if (driveId.isNullOrBlank()) return
        viewModelScope.launch {
            val token = driveAuthManager.getSilentAccessToken()
            if (token == null) {
                _uiState.update {
                    it.copy(messageRes = R.string.drive_reconnect_needed, messageText = null)
                }
                return@launch
            }
            val restored = driveOffloadManager.restoreMessageAudioOnDemand(
                accessToken = token,
                messageId = msg.id,
                driveAudioFileId = driveId
            )
            restored.onSuccess { file ->
                audioPlayer.playFile(
                    id = "rp_restored_${msg.id}",
                    file = file,
                    onError = { err -> _uiState.update { it.copy(messageText = err, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(messageText = err.message ?: "Could not restore audio from Drive", messageRes = null)
                }
            }
        }
    }

    fun finalizeAndOpenSummary(onReady: () -> Unit) {
        val base = currentSessionEntity
        val state = _uiState.value
        viewModelScope.launch {
            if (base != null) {
                val scores = state.messages.mapNotNull { it.overallScore }
                val avg = if (scores.isNotEmpty()) scores.average().roundToInt() else base.averageScore
                val finalized = base.copy(
                    averageScore = avg,
                    tasksCompleted = state.completedTasksCount,
                    tasksTotal = state.tasks.size,
                    endedAtEpochMs = base.endedAtEpochMs ?: System.currentTimeMillis()
                )
                currentSessionEntity = finalized
                sessionDao.upsertSession(finalized)
            }
            onReady()
        }
    }

    fun selectWordForPopover(key: String, segment: ChineseSegment, sentenceContext: String = "") {
        val dictEntry = dictionaryRepository.lookupInstant(segment.hanzi)
        _uiState.update {
            if (it.selectedPopoverKey == key) {
                lastPopoverSentenceContext = ""
                it.copy(
                    selectedPopoverKey = null,
                    selectedPopoverSegment = null,
                    popoverDictionaryEntry = null
                )
            } else {
                lastPopoverSentenceContext = sentenceContext
                it.copy(
                    selectedPopoverKey = key,
                    selectedPopoverSegment = segment,
                    popoverDictionaryEntry = dictEntry
                )
            }
        }
    }

    fun dismissPopover() {
        lastPopoverSentenceContext = ""
        _uiState.update {
            it.copy(
                selectedPopoverKey = null,
                selectedPopoverSegment = null,
                popoverDictionaryEntry = null
            )
        }
    }

    fun openWordAnalysis(segment: ChineseSegment) {
        lastAnalysisPinyinHint = segment.pinyin
        lastAnalysisContext = lastPopoverSentenceContext.ifBlank {
            _uiState.value.latestAiMessage?.hanzi.orEmpty()
        }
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
        viewModelScope.launch {
            val existing = vocabDao.getCard(segment.hanzi)
            val dict = dictionaryRepository.lookup(segment.hanzi)
            val card = if (existing != null) {
                existing.copy(starred = !existing.starred)
            } else {
                VocabCardEntity(
                    simplified = segment.hanzi,
                    pinyin = segment.pinyin.ifBlank { dict?.pinyin.orEmpty() },
                    meaningTr = segment.glossTr.ifBlank { dict?.turkishGloss.orEmpty() },
                    meaningEn = segment.glossEn.ifBlank { dict?.englishGloss.orEmpty() },
                    hskLevel = dict?.hskLevel ?: _uiState.value.config.hskLevel,
                    exampleHanzi = lastPopoverSentenceContext.ifBlank { _uiState.value.latestAiMessage?.hanzi.orEmpty() },
                    starred = true,
                    createdAtEpochMs = System.currentTimeMillis()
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

    fun openScoreDetail(msg: RolePlayMessageUi) {
        val scores = msg.segments.flatMap { it.charScores }
        if (scores.isEmpty()) return
        _uiState.update {
            it.copy(
                detailCharScores = scores,
                detailAudioPath = msg.localAudioPath,
                detailReferenceText = msg.hanzi,
                showDetailSheet = true,
                selectedPopoverKey = null,
                selectedPopoverSegment = null,
                popoverDictionaryEntry = null
            )
        }
    }

    fun dismissDetailSheet() {
        _uiState.update { it.copy(showDetailSheet = false) }
    }

    fun onPermissionDenied() {
        _uiState.update { it.copy(messageRes = R.string.mic_permission_denied, messageText = null) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(messageRes = null, messageText = null) }
    }

    // --- 3-Lane Implementations ---

    private fun launchLane1AudioEvaluation(
        userMsgId: String,
        recorded: RecordedAudio,
        targetSegments: List<ChineseSegment>
    ) {
        viewModelScope.launch {
            val eval = evaluateSpeechUseCase(recorded, targetSegments)
            var updatedMsg: RolePlayMessageUi? = null
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id == userMsgId) {
                            val merged = ChineseSegmentNormalizer.mergePreservingCharScores(
                                scoredSegments = eval.scoredSegments,
                                enrichedSegments = msg.segments
                            )
                            msg.copy(
                                segments = merged,
                                overallScore = eval.overallScore,
                                isEvaluatingAudio = false
                            ).also { updatedMsg = it }
                        } else {
                            msg
                        }
                    }
                )
            }
            updatedMsg?.let { persistMessage(it) }
            updateSessionAggregates()

            // Log weak tone characters (< 70) to deduplicated MemoryRepository
            eval.scoredSegments.flatMap { it.charScores }
                .filter { (it.toneScore ?: it.accuracyScore ?: 100) < 70 || it.status == ScoreStatus.NEEDS_REVIEW }
                .distinctBy { it.char }
                .forEach { weak ->
                    val pair = weak.heardTone?.takeIf { it != weak.expectedSpokenTone }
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

            // Optional Layer-3 Gemini multimodal tone cross-check when uncertain chars exist
            val hasUncertain = eval.scoredSegments.flatMap { it.charScores }
                .any { it.status == ScoreStatus.UNCERTAIN || it.status == ScoreStatus.NEEDS_REVIEW }
            if (hasUncertain && latestCreds.hasGemini && recorded.wavBytes.size <= GeminiLlmClient.MAX_INLINE_WAV_BYTES) {
                val targetHanzi = targetSegments.joinToString("") { it.hanzi }
                val prompt = LlmPrompts.buildAudioToneCheckPrompt(targetHanzi, _uiState.value.language)
                val toneCheck = geminiClient.verifyAudioToneNuance(
                    apiKey = latestCreds.geminiApiKey,
                    model = latestCreds.geminiModel,
                    wavBytes = recorded.wavBytes,
                    prompt = prompt
                )
                toneCheck.onSuccess { dto ->
                    val note = if (_uiState.value.language == AppLanguage.TURKISH) {
                        dto.noteTr.ifBlank { dto.noteEn }
                    } else {
                        dto.noteEn.ifBlank { dto.noteTr }
                    }.trim()
                    if (note.isNotEmpty()) {
                        var patched: RolePlayMessageUi? = null
                        _uiState.update { state ->
                            state.copy(
                                messages = state.messages.map { msg ->
                                    if (msg.id == userMsgId) {
                                        val corr = (msg.correction ?: GrammarCorrection()).copy(audioToneNote = note)
                                        msg.copy(correction = corr).also { patched = it }
                                    } else msg
                                }
                            )
                        }
                        patched?.let { persistMessage(it) }
                    }
                }
            }
        }
    }

    private fun launchLane2AndLane3(
        userMsgId: String,
        userHanzi: String,
        previousAiLine: String,
        wavBytesForToneCheck: ByteArray?
    ) {
        if (!latestCreds.hasAzureFoundry && !latestCreds.hasGemini) {
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map {
                        if (it.id == userMsgId) it.copy(isCoachingLoading = false) else it
                    },
                    messageRes = R.string.rp_needs_llm_key,
                    messageText = null
                )
            }
            return
        }

        val history = _uiState.value.messages.map { ChatHistoryTurn(it.isUser, it.hanzi) }
        viewModelScope.launch {
            _uiState.update { it.copy(isAiTyping = true, latestFeedbackThumb = 0) }
            val replyResult = llmRouter.generateRolePlayReply(
                providerMode = latestPrefs.llmProvider,
                credentials = latestCreds,
                config = _uiState.value.config,
                tasks = _uiState.value.tasks,
                history = history,
                userLatestHanzi = userHanzi,
                memoryPromptBlock = learnerMemoryBlock
            )
            _uiState.update { it.copy(isAiTyping = false) }

            val latestAiLine = replyResult.getOrNull()?.aiHanzi.orEmpty()
            replyResult.onSuccess { reply ->
                val aiMsg = RolePlayMessageUi(
                    id = "ai_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    hanzi = reply.aiHanzi,
                    segments = reply.aiSegments,
                    translationTr = reply.translationTr,
                    translationEn = reply.translationEn
                )
                val completedSet = reply.completedTaskIds.toSet()
                val updatedTasks = _uiState.value.tasks.map { task ->
                    if (task.id in completedSet) task.copy(isCompleted = true) else task
                }
                _uiState.update {
                    it.copy(
                        messages = it.messages + aiMsg,
                        tasks = updatedTasks
                    )
                }
                persistMessage(aiMsg)
                persistMetaState()
                updateSessionAggregates()

                if (latestCreds.hasAzureSpeech) {
                    playChineseTts(reply.aiHanzi, slow = false)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(messageText = err.message ?: "Reply failed", messageRes = null)
                }
            }

            // Lane 3 (non-blocking background while AI TTS plays!)
            val coachingResult = llmRouter.generateTurnCoaching(
                providerMode = latestPrefs.llmProvider,
                credentials = latestCreds,
                config = _uiState.value.config,
                previousAiLine = previousAiLine,
                userUtterance = userHanzi,
                latestAiLine = latestAiLine.ifBlank { previousAiLine },
                memoryPromptBlock = learnerMemoryBlock
            )
            coachingResult.onSuccess { coaching ->
                var patched: RolePlayMessageUi? = null
                _uiState.update { state ->
                    state.copy(
                        suggestions = coaching.suggestions.ifEmpty { state.suggestions },
                        messages = state.messages.map { msg ->
                            if (msg.id == userMsgId) {
                                val mergedSegs = ChineseSegmentNormalizer.mergePreservingCharScores(
                                    scoredSegments = msg.segments,
                                    enrichedSegments = coaching.userSegments
                                )
                                val mergedCorr = coaching.correction.copy(
                                    audioToneNote = msg.correction?.audioToneNote
                                )
                                msg.copy(
                                    segments = mergedSegs,
                                    translationTr = coaching.userTranslationTr,
                                    translationEn = coaching.userTranslationEn,
                                    correction = mergedCorr,
                                    isCoachingLoading = false
                                ).also { patched = it }
                            } else msg
                        }
                    )
                }
                patched?.let { persistMessage(it) }
                persistMetaState()

                if (coaching.correction.severity == CorrectionSeverity.ERROR) {
                    memoryRepository.recordMistake(
                        sessionId = sessionId,
                        category = "grammar",
                        targetText = userHanzi,
                        noteTr = coaching.correction.explanationTr,
                        noteEn = coaching.correction.explanationEn
                    )
                }
            }.onFailure {
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.map {
                            if (it.id == userMsgId) it.copy(isCoachingLoading = false) else it
                        }
                    )
                }
            }
        }
    }

    private fun launchLane2Only(userHanzi: String, history: List<ChatHistoryTurn>) {
        if (!latestCreds.hasAzureFoundry && !latestCreds.hasGemini) {
            _uiState.update { it.copy(messageRes = R.string.rp_needs_llm_key, messageText = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAiTyping = true) }
            val result = llmRouter.generateRolePlayReply(
                providerMode = latestPrefs.llmProvider,
                credentials = latestCreds,
                config = _uiState.value.config,
                tasks = _uiState.value.tasks,
                history = history,
                userLatestHanzi = userHanzi,
                memoryPromptBlock = learnerMemoryBlock
            )
            _uiState.update { it.copy(isAiTyping = false) }
            result.onSuccess { reply ->
                val aiMsg = RolePlayMessageUi(
                    id = "ai_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    hanzi = reply.aiHanzi,
                    segments = reply.aiSegments,
                    translationTr = reply.translationTr,
                    translationEn = reply.translationEn
                )
                _uiState.update { it.copy(messages = it.messages + aiMsg) }
                persistMessage(aiMsg)
                if (latestCreds.hasAzureSpeech) playChineseTts(reply.aiHanzi, slow = false)
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "Regenerate failed", messageRes = null) }
            }
        }
    }

    // --- Persistence & WAV Cache ---

    private fun savePerMessageWav(msgId: String, wavBytes: ByteArray): File {
        val dir = File(context.cacheDir, "recordings").apply { mkdirs() }
        val file = File(dir, "rp_$msgId.wav")
        file.writeBytes(wavBytes)
        // Prune oldest recordings above 40 files to keep Galaxy S23 storage light
        val rpFiles = dir.listFiles { _, name -> name.startsWith("rp_") && name.endsWith(".wav") }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
        if (rpFiles.size > MAX_CACHED_RECORDINGS) {
            rpFiles.take(rpFiles.size - MAX_CACHED_RECORDINGS).forEach { runCatching { it.delete() } }
        }
        return file
    }

    private fun persistMessage(msg: RolePlayMessageUi) {
        viewModelScope.launch {
            sessionDao.upsertMessage(
                MessageEntity(
                    id = msg.id,
                    sessionId = sessionId,
                    role = if (msg.isUser) "user" else "assistant",
                    hanzi = msg.hanzi,
                    segmentsJson = json.encodeToString(ListSerializer(ChineseSegment.serializer()), msg.segments),
                    translationTr = msg.translationTr,
                    translationEn = msg.translationEn,
                    overallScore = msg.overallScore,
                    correctionJson = msg.correction?.let {
                        json.encodeToString(GrammarCorrection.serializer(), it)
                    },
                    explanationTr = msg.correction?.explanationTr,
                    explanationEn = msg.correction?.explanationEn,
                    localAudioPath = msg.localAudioPath,
                    driveAudioFileId = msg.driveAudioFileId,
                    createdAtEpochMs = msg.createdAtEpochMs
                )
            )
        }
    }

    private fun persistMetaState() {
        val state = _uiState.value
        val meta = RolePlaySessionStateJson(
            config = state.config,
            tasks = state.tasks,
            latestSuggestions = state.suggestions
        )
        viewModelScope.launch {
            sessionDao.upsertMessage(
                MessageEntity(
                    id = "${sessionId}_meta",
                    sessionId = sessionId,
                    role = "system_prompt",
                    hanzi = state.config.scene,
                    segmentsJson = json.encodeToString(RolePlaySessionStateJson.serializer(), meta),
                    createdAtEpochMs = currentSessionEntity?.createdAtEpochMs ?: System.currentTimeMillis()
                )
            )
        }
    }

    private fun updateSessionAggregates() {
        val base = currentSessionEntity ?: return
        val state = _uiState.value
        val scores = state.messages.mapNotNull { it.overallScore }
        val avg = if (scores.isNotEmpty()) scores.average().roundToInt() else base.averageScore
        val updated = base.copy(
            averageScore = avg,
            tasksCompleted = state.completedTasksCount,
            tasksTotal = state.tasks.size,
            endedAtEpochMs = System.currentTimeMillis()
        )
        currentSessionEntity = updated
        viewModelScope.launch {
            sessionDao.upsertSession(updated)
        }
    }

    override fun onCleared() {
        audioPlayer.stopByPrefix("rp_")
        audioRecorderManager.cancelRecording()
        super.onCleared()
    }

    companion object {
        private const val MAX_CACHED_RECORDINGS = 40
    }
}
