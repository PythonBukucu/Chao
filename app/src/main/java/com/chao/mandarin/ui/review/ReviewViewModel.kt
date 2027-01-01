package com.chao.mandarin.ui.review

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.MistakeDao
import com.chao.mandarin.data.local.db.MistakeLogEntity
import com.chao.mandarin.data.local.db.SessionDao
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.LearnerMemorySnapshot
import com.chao.mandarin.data.repository.MemoryContextBuilder
import com.chao.mandarin.data.repository.MemoryRepository
import com.chao.mandarin.data.repository.WordAnalysisRepository
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.domain.model.WordAiAnalysis
import com.chao.mandarin.domain.usecase.FsrsRating
import com.chao.mandarin.domain.usecase.FsrsScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReviewUiState(
    val selectedTab: Int = 0,
    val language: AppLanguage = AppLanguage.TURKISH,
    val starredCards: List<VocabCardEntity> = emptyList(),
    val dueCards: List<VocabCardEntity> = emptyList(),
    val isAnswerRevealed: Boolean = false,
    val intervalPreviews: Map<FsrsRating, String> = emptyMap(),
    val mistakes: List<MistakeLogEntity> = emptyList(),
    val memorySnapshot: LearnerMemorySnapshot? = null,
    val sessions: List<SessionEntity> = emptyList(),
    val analysisWord: String? = null,
    val analysisEntry: DictionaryEntry? = null,
    val analysisResult: WordAiAnalysis? = null,
    val isAnalysisLoading: Boolean = false,
    val analysisError: String? = null,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
) {
    val activeFlashcard: VocabCardEntity? get() = dueCards.firstOrNull()
}

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val vocabDao: VocabDao,
    private val mistakeDao: MistakeDao,
    private val sessionDao: SessionDao,
    private val memoryRepository: MemoryRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val wordAnalysisRepository: WordAnalysisRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val azureSpeechClient: AzureSpeechClient,
    private val audioPlayer: ChaoAudioPlayer
) : ViewModel() {

    private var latestCreds = ApiCredentials()

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            secretStoreRepository.credentials.collect { latestCreds = it }
        }
        viewModelScope.launch {
            combine(
                preferencesRepository.preferences,
                vocabDao.observeStarredCards(),
                mistakeDao.observeRecentMistakes(),
                sessionDao.observeSessions()
            ) { prefs, starred, mistakes, sessions ->
                val now = System.currentTimeMillis()
                val due = starred.filter { it.nextReviewEpochMs <= now }
                val snapshot = MemoryContextBuilder.build(
                    starredCards = starred,
                    mistakes = mistakes,
                    hsk1Words = dictionaryRepository.hskWords,
                    nowEpochMs = now
                )
                val preview = due.firstOrNull()?.let {
                    FsrsScheduler.previewLabels(it, now, prefs.language)
                }.orEmpty()
                ReviewCombined(prefs.language, starred, due, mistakes, snapshot, sessions, preview)
            }.collect { combined ->
                _uiState.update { state ->
                    val sameCard = state.activeFlashcard?.simplified == combined.due.firstOrNull()?.simplified
                    state.copy(
                        language = combined.language,
                        starredCards = combined.starred,
                        dueCards = combined.due,
                        isAnswerRevealed = if (sameCard) state.isAnswerRevealed else false,
                        intervalPreviews = combined.preview,
                        mistakes = combined.mistakes,
                        memorySnapshot = combined.snapshot,
                        sessions = combined.sessions
                    )
                }
            }
        }
    }

    private data class ReviewCombined(
        val language: AppLanguage,
        val starred: List<VocabCardEntity>,
        val due: List<VocabCardEntity>,
        val mistakes: List<MistakeLogEntity>,
        val snapshot: LearnerMemorySnapshot,
        val sessions: List<SessionEntity>,
        val preview: Map<FsrsRating, String>
    )

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun revealAnswer() {
        _uiState.update { it.copy(isAnswerRevealed = true) }
    }

    fun rateActiveCard(rating: FsrsRating) {
        val card = _uiState.value.activeFlashcard ?: return
        viewModelScope.launch {
            memoryRepository.reviewVocabCard(card.simplified, rating)
            _uiState.update { it.copy(isAnswerRevealed = false) }
        }
    }

    fun toggleStar(word: String) {
        viewModelScope.launch {
            val existing = vocabDao.getCard(word) ?: return@launch
            vocabDao.upsertCard(existing.copy(starred = !existing.starred))
        }
    }

    fun dismissMistake(targetText: String) {
        viewModelScope.launch {
            memoryRepository.dismissMistakeTarget(targetText)
        }
    }

    fun openWordAnalysis(word: String, pinyinHint: String = "", forceRefresh: Boolean = false) {
        val instant = dictionaryRepository.lookupInstant(word)
        _uiState.update {
            it.copy(
                analysisWord = word,
                analysisEntry = instant,
                analysisResult = if (forceRefresh) null else it.analysisResult?.takeIf { a -> a.simplified == word },
                isAnalysisLoading = true,
                analysisError = null
            )
        }
        viewModelScope.launch {
            val loaded = dictionaryRepository.lookup(word)
            if (loaded != null) {
                _uiState.update { st ->
                    if (st.analysisWord == word) st.copy(analysisEntry = loaded) else st
                }
            }
            val res = wordAnalysisRepository.analyzeWord(
                simplified = word,
                pinyinHint = pinyinHint.ifBlank { loaded?.pinyin.orEmpty() },
                forceRefresh = forceRefresh
            )
            res.onSuccess { analysis ->
                _uiState.update { st ->
                    if (st.analysisWord == word) {
                        st.copy(analysisResult = analysis, isAnalysisLoading = false, analysisError = null)
                    } else st
                }
            }.onFailure { err ->
                _uiState.update { st ->
                    if (st.analysisWord == word) {
                        st.copy(isAnalysisLoading = false, analysisError = err.message ?: "AI analysis unavailable")
                    } else st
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
                    id = if (slow) "rev_slow" else "rev_normal",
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
        audioPlayer.stop()
        super.onCleared()
    }
}
