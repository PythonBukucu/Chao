package com.chao.mandarin.ui.library

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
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
import com.chao.mandarin.data.repository.BookProgressState
import com.chao.mandarin.data.repository.DictionaryRepository
import com.chao.mandarin.data.repository.GradedBook
import com.chao.mandarin.data.repository.GradedBooksRepository
import com.chao.mandarin.data.repository.SegmentedBookPage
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class BookReaderUiState(
    val book: GradedBook? = null,
    val pages: List<SegmentedBookPage> = emptyList(),
    val currentPageIndex: Int = 0,
    val isLoading: Boolean = true,
    val isCompleted: Boolean = false,
    val showPinyin: Boolean = true,
    val showTranslation: Boolean = true,
    val language: AppLanguage = AppLanguage.TURKISH,
    val starredWords: Set<String> = emptySet(),
    val selectedSegmentIndex: Int? = null,
    val analysisWord: String? = null,
    val analysisEntry: DictionaryEntry? = null,
    val analysisResult: WordAiAnalysis? = null,
    val isAnalysisLoading: Boolean = false,
    val analysisError: String? = null,
    val isSpeaking: Boolean = false,
    @param:StringRes val messageRes: Int? = null,
    val messageText: String? = null
) {
    val currentPage: SegmentedBookPage? get() = pages.getOrNull(currentPageIndex)
    val pageCount: Int get() = pages.size.coerceAtLeast(book?.pages?.size ?: 10)
}

@HiltViewModel
class BookReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gradedBooksRepository: GradedBooksRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val wordAnalysisRepository: WordAnalysisRepository,
    private val vocabDao: VocabDao,
    private val preferencesRepository: AppPreferencesRepository,
    private val secretStoreRepository: SecretStoreRepository,
    private val azureSpeechClient: AzureSpeechClient,
    private val audioPlayer: ChaoAudioPlayer
) : ViewModel() {

    private val bookId: String = checkNotNull(savedStateHandle["bookId"])
    private val json = Json { ignoreUnknownKeys = true }
    private val mapSerializer = MapSerializer(String.serializer(), BookProgressState.serializer())

    private var latestCreds = ApiCredentials()
    private var analysisSentenceContext: String = ""
    private var analysisPinyinHint: String = ""
    private var progressMap: MutableMap<String, BookProgressState> = mutableMapOf()

    private val _uiState = MutableStateFlow(BookReaderUiState())
    val uiState: StateFlow<BookReaderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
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
            audioPlayer.playingId.collect { playingId ->
                _uiState.update { it.copy(isSpeaking = playingId?.startsWith("book_") == true) }
            }
        }
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val rawProgress = preferencesRepository.bookProgressJsonFlow.first()
            if (rawProgress.isNotBlank()) {
                progressMap = runCatching {
                    json.decodeFromString(mapSerializer, rawProgress).toMutableMap()
                }.getOrDefault(mutableMapOf())
            }
            val book = gradedBooksRepository.getBook(bookId)
            if (book == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            dictionaryRepository.ensureLoaded()
            val segmentedPages = gradedBooksRepository.segmentBook(book, dictionaryRepository)
            val saved = progressMap[book.id]
            val startIndex = if (saved != null && !saved.completed) {
                (saved.currentPage - 1).coerceIn(0, (segmentedPages.size - 1).coerceAtLeast(0))
            } else {
                0
            }
            _uiState.update {
                it.copy(
                    book = book,
                    pages = segmentedPages,
                    currentPageIndex = startIndex,
                    isCompleted = saved?.completed == true,
                    showPinyin = prefs.showPinyinDefault,
                    showTranslation = prefs.showTranslationDefault,
                    isLoading = false
                )
            }
            persistPageProgress(book.id, startIndex + 1, completed = saved?.completed == true)
        }
    }

    fun togglePinyin() {
        _uiState.update { it.copy(showPinyin = !it.showPinyin) }
    }

    fun toggleTranslation() {
        _uiState.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun selectSegment(index: Int?) {
        _uiState.update {
            it.copy(selectedSegmentIndex = if (it.selectedSegmentIndex == index) null else index)
        }
    }

    fun goToPreviousPage() {
        val current = _uiState.value.currentPageIndex
        if (current > 0) goToPageIndex(current - 1)
    }

    fun goToNextPage() {
        val state = _uiState.value
        val next = state.currentPageIndex + 1
        if (next < state.pages.size) {
            goToPageIndex(next)
        } else {
            finishBook()
        }
    }

    private fun goToPageIndex(index: Int) {
        val book = _uiState.value.book ?: return
        val safeIdx = index.coerceIn(0, (_uiState.value.pages.size - 1).coerceAtLeast(0))
        audioPlayer.stopByPrefix("book_")
        _uiState.update {
            it.copy(
                currentPageIndex = safeIdx,
                selectedSegmentIndex = null
            )
        }
        viewModelScope.launch {
            persistPageProgress(
                bookId = book.id,
                pageNumber = safeIdx + 1,
                completed = _uiState.value.isCompleted
            )
        }
    }

    fun finishBook() {
        val book = _uiState.value.book ?: return
        val lastPage = _uiState.value.pageCount
        _uiState.update {
            it.copy(
                isCompleted = true,
                messageRes = R.string.reader_book_finished_toast,
                messageText = null
            )
        }
        viewModelScope.launch {
            persistPageProgress(bookId = book.id, pageNumber = lastPage, completed = true)
        }
    }

    private suspend fun persistPageProgress(bookId: String, pageNumber: Int, completed: Boolean) {
        progressMap[bookId] = BookProgressState(
            currentPage = pageNumber,
            completed = completed || (progressMap[bookId]?.completed == true),
            lastReadEpochMs = System.currentTimeMillis()
        )
        val encoded = json.encodeToString(mapSerializer, progressMap)
        preferencesRepository.saveBookProgressJson(encoded)
    }

    fun lookupDictionary(hanzi: String): DictionaryEntry? = dictionaryRepository.lookupInstant(hanzi)

    fun toggleStar(segment: ChineseSegment) {
        val page = _uiState.value.currentPage
        val book = _uiState.value.book
        val dict = dictionaryRepository.lookupInstant(segment.hanzi)
        viewModelScope.launch {
            val existing = vocabDao.getCard(segment.hanzi)
            val card = existing?.copy(starred = !existing.starred) ?: VocabCardEntity(
                simplified = segment.hanzi,
                pinyin = segment.pinyin.ifBlank { dict?.pinyin.orEmpty() },
                meaningTr = segment.glossTr.ifBlank { dict?.turkishGloss.orEmpty() },
                meaningEn = segment.glossEn.ifBlank { dict?.englishGloss.orEmpty() },
                hskLevel = dict?.hskLevel ?: (book?.hskLevel ?: 1),
                exampleHanzi = page?.hanzi.orEmpty(),
                starred = true,
                createdAtEpochMs = System.currentTimeMillis()
            )
            vocabDao.upsertCard(card)
        }
    }

    fun toggleStarByWord(word: String) {
        val seg = _uiState.value.currentPage?.segments?.firstOrNull { it.hanzi == word }
        val entry = dictionaryRepository.lookupInstant(word)
        if (seg != null) {
            toggleStar(seg)
            return
        }
        val page = _uiState.value.currentPage
        val book = _uiState.value.book
        viewModelScope.launch {
            val existing = vocabDao.getCard(word)
            val card = existing?.copy(starred = !existing.starred) ?: VocabCardEntity(
                simplified = word,
                pinyin = entry?.pinyin.orEmpty(),
                meaningTr = entry?.turkishGloss.orEmpty(),
                meaningEn = entry?.englishGloss.orEmpty(),
                hskLevel = entry?.hskLevel ?: (book?.hskLevel ?: 1),
                exampleHanzi = page?.hanzi.orEmpty(),
                starred = true,
                createdAtEpochMs = System.currentTimeMillis()
            )
            vocabDao.upsertCard(card)
        }
    }

    fun playChineseText(text: String, slow: Boolean, idPrefix: String = "book_") {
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
                    id = "${idPrefix}${if (slow) "slow" else "normal"}",
                    file = file,
                    onError = { msg -> _uiState.update { it.copy(messageText = msg, messageRes = null) } }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(messageText = err.message ?: "TTS error", messageRes = null) }
            }
        }
    }

    fun openWordAnalysis(segment: ChineseSegment, forceRefresh: Boolean = false) {
        val pageHanzi = _uiState.value.currentPage?.hanzi.orEmpty()
        analysisSentenceContext = pageHanzi
        analysisPinyinHint = segment.pinyin
        val dictEntry = dictionaryRepository.lookupInstant(segment.hanzi)
        _uiState.update {
            it.copy(
                analysisWord = segment.hanzi,
                analysisEntry = dictEntry,
                analysisResult = if (forceRefresh) null else it.analysisResult?.takeIf { a -> a.simplified == segment.hanzi },
                isAnalysisLoading = true,
                analysisError = null
            )
        }
        viewModelScope.launch {
            val res = wordAnalysisRepository.analyzeWord(
                simplified = segment.hanzi,
                pinyinHint = segment.pinyin,
                sentenceContext = pageHanzi,
                forceRefresh = forceRefresh
            )
            res.onSuccess { analysis ->
                _uiState.update {
                    it.copy(analysisResult = analysis, isAnalysisLoading = false, analysisError = null)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAnalysisLoading = false,
                        analysisError = err.message ?: "AI analysis unavailable"
                    )
                }
            }
        }
    }

    fun retryWordAnalysis() {
        val word = _uiState.value.analysisWord ?: return
        val fakeSeg = ChineseSegment(hanzi = word, pinyin = analysisPinyinHint)
        openWordAnalysis(fakeSeg, forceRefresh = true)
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
        audioPlayer.stopByPrefix("book_")
        super.onCleared()
    }
}
