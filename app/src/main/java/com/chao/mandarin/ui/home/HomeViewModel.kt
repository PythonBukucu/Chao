package com.chao.mandarin.ui.home

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.ChaoAudioPlayer
import com.chao.mandarin.core.chinese.DictionaryEntry
import com.chao.mandarin.data.ai.AzureSpeechClient
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.SecretStoreRepository
import com.chao.mandarin.data.local.db.VocabCardEntity
import com.chao.mandarin.data.local.db.VocabDao
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.WordAnalysisRepository
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.VoiceGender
import com.chao.mandarin.domain.model.WordAiAnalysis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val language: AppLanguage = AppLanguage.TURKISH,
    val showPinyinDefault: Boolean = true,
    val showTranslationDefault: Boolean = true,
    val hasAzureSpeech: Boolean = false,
    val hasAzureFoundry: Boolean = false,
    val hasGemini: Boolean = false,
    val isMinimumReady: Boolean = false,
    val starredWords: Set<String> = emptySet(),
    val analysisWord: String? = null,
    val analysisEntry: DictionaryEntry? = null,
    val analysisResult: WordAiAnalysis? = null,
    val isAnalysisLoading: Boolean = false,
    val analysisError: String? = null,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val wordAnalysisRepository: WordAnalysisRepository,
    private val vocabDao: VocabDao,
    private val azureSpeechClient: AzureSpeechClient,
    private val audioPlayer: ChaoAudioPlayer
) : ViewModel() {

    private var latestCreds = ApiCredentials()
    private var lastAnalysisPinyinHint: String = ""
    private var lastAnalysisContext: String = ""

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                preferencesRepository.preferences,
                secretStoreRepository.credentials,
                vocabDao.observeStarredCards()
            ) { prefs, creds, cards ->
                latestCreds = creds
                Triple(prefs, creds, cards.map { it.simplified }.toSet())
            }.collect { (prefs, creds, starred) ->
                _uiState.update {
                    it.copy(
                        language = prefs.language,
                        showPinyinDefault = prefs.showPinyinDefault,
                        showTranslationDefault = prefs.showTranslationDefault,
                        hasAzureSpeech = creds.hasAzureSpeech,
                        hasAzureFoundry = creds.hasAzureFoundry,
                        hasGemini = creds.hasGemini,
                        isMinimumReady = creds.isMinimumReady,
                        starredWords = starred
                    )
                }
            }
        }
    }

    fun lookupDictionary(simplified: String): DictionaryEntry? =
        dictionaryRepository.lookupInstant(simplified)

    fun toggleStar(segment: ChineseSegment) {
        viewModelScope.launch {
            val existing = vocabDao.getCard(segment.hanzi)
            val dict = dictionaryRepository.lookup(segment.hanzi)
            val card = existing?.copy(starred = !existing.starred) ?: VocabCardEntity(
                simplified = segment.hanzi,
                pinyin = segment.pinyin.ifBlank { dict?.pinyin.orEmpty() },
                meaningTr = segment.glossTr.ifBlank { dict?.turkishGloss.orEmpty() },
                meaningEn = segment.glossEn.ifBlank { dict?.englishGloss.orEmpty() },
                hskLevel = dict?.hskLevel ?: 1,
                exampleHanzi = "他爸爸是中国人吗？",
                starred = true,
                createdAtEpochMs = System.currentTimeMillis()
            )
            vocabDao.upsertCard(card)
        }
    }

    fun toggleStarByWord(simplified: String) {
        val entry = dictionaryRepository.lookupInstant(simplified)
        toggleStar(
            ChineseSegment(
                hanzi = simplified,
                pinyin = entry?.pinyin.orEmpty(),
                glossTr = entry?.turkishGloss.orEmpty(),
                glossEn = entry?.englishGloss.orEmpty()
            )
        )
    }

    fun playChineseText(text: String, slow: Boolean) {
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
                    id = if (slow) "home_slow" else "home_normal",
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "TTS error", messageRes = null) }
            }
        }
    }

    fun openWordAnalysis(segment: ChineseSegment, sentenceContext: String) {
        lastAnalysisPinyinHint = segment.pinyin
        lastAnalysisContext = sentenceContext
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

    fun clearMessage() {
        _uiState.update { it.copy(messageRes = null, messageText = null) }
    }

    override fun onCleared() {
        audioPlayer.stopByPrefix("home_")
        super.onCleared()
    }
}
