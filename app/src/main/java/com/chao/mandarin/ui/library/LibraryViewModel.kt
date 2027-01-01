package com.chao.mandarin.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.repository.BookProgressState
import com.chao.mandarin.data.repository.GradedBook
import com.chao.mandarin.data.repository.GradedBooksRepository
import com.chao.mandarin.domain.model.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class LibraryUiState(
    val language: AppLanguage = AppLanguage.TURKISH,
    val selectedHskLevel: Int? = null,
    val allBooks: List<GradedBook> = emptyList(),
    val progressMap: Map<String, BookProgressState> = emptyMap()
) {
    val filteredBooks: List<GradedBook>
        get() = when (selectedHskLevel) {
            null -> allBooks
            else -> allBooks.filter { it.hskLevel == selectedHskLevel }
        }

    val hsk1Count: Int get() = allBooks.count { it.hskLevel == 1 }
    val hsk2Count: Int get() = allBooks.count { it.hskLevel == 2 }
    val completedCount: Int get() = progressMap.values.count { it.completed }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val gradedBooksRepository: GradedBooksRepository,
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }
    private val mapSerializer = MapSerializer(String.serializer(), BookProgressState.serializer())

    private val _uiState = MutableStateFlow(
        LibraryUiState(allBooks = gradedBooksRepository.getBooks())
    )
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(language = prefs.language) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.bookProgressJsonFlow.collect { raw ->
                val parsed = if (raw.isBlank()) emptyMap() else {
                    runCatching { json.decodeFromString(mapSerializer, raw) }.getOrDefault(emptyMap())
                }
                _uiState.update { it.copy(progressMap = parsed) }
            }
        }
    }

    fun selectHskFilter(level: Int?) {
        _uiState.update { it.copy(selectedHskLevel = level) }
    }
}
