package com.chao.mandarin.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.repository.GuidedLesson
import com.chao.mandarin.data.repository.GuidedLessonRepository
import com.chao.mandarin.domain.model.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PracticeHubUiState(
    val language: AppLanguage = AppLanguage.TURKISH,
    val lessons: List<GuidedLesson> = emptyList()
)

@HiltViewModel
class PracticeHubViewModel @Inject constructor(
    guidedLessonRepository: GuidedLessonRepository,
    preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private val lessons = guidedLessonRepository.getLessons()

    val uiState: StateFlow<PracticeHubUiState> = preferencesRepository.preferences
        .map { prefs -> PracticeHubUiState(language = prefs.language, lessons = lessons) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PracticeHubUiState(lessons = lessons)
        )
}
