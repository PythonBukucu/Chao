package com.chao.mandarin.ui.customize

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.db.MessageEntity
import com.chao.mandarin.data.local.db.SessionDao
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.repository.RolePlayPreset
import com.chao.mandarin.data.repository.RolePlayScenarioRepository
import com.chao.mandarin.data.repository.RolePlaySessionStateJson
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import com.chao.mandarin.domain.model.RegisterStyle
import com.chao.mandarin.domain.model.RolePlayScenarioConfig
import com.chao.mandarin.domain.model.VoiceGender
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

data class CustomizeTopicsUiState(
    val scene: String = "问路",
    val userRole: String = "游客",
    val aiRole: String = "行人",
    val voiceGender: VoiceGender = VoiceGender.MALE,
    val registerStyle: RegisterStyle = RegisterStyle.KOUYU_CASUAL,
    val hskLevel: Int = 1,
    val presets: List<RolePlayPreset> = emptyList(),
    val matchedPreset: RolePlayPreset? = null,
    val historySessions: List<SessionEntity> = emptyList(),
    val showHistorySheet: Boolean = false,
    val isCreating: Boolean = false,
    val language: AppLanguage = AppLanguage.TURKISH
) {
    val canStart: Boolean
        get() = scene.isNotBlank() && userRole.isNotBlank() && aiRole.isNotBlank() && !isCreating
}

@HiltViewModel
class CustomizeTopicsViewModel @Inject constructor(
    private val scenarioRepository: RolePlayScenarioRepository,
    private val sessionDao: SessionDao,
    private val preferencesRepository: AppPreferencesRepository,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CustomizeTopicsUiState(
            presets = scenarioRepository.presets,
            matchedPreset = scenarioRepository.presets.firstOrNull()
        )
    )
    val uiState: StateFlow<CustomizeTopicsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(language = prefs.language) }
            }
        }
        viewModelScope.launch {
            sessionDao.observeRolePlaySessions().collect { sessions ->
                _uiState.update { it.copy(historySessions = sessions) }
            }
        }
    }

    fun updateScene(value: String) {
        _uiState.update {
            it.copy(
                scene = value,
                matchedPreset = scenarioRepository.findMatchingPreset(value, it.userRole, it.aiRole)
            )
        }
    }

    fun updateUserRole(value: String) {
        _uiState.update {
            it.copy(
                userRole = value,
                matchedPreset = scenarioRepository.findMatchingPreset(it.scene, value, it.aiRole)
            )
        }
    }

    fun updateAiRole(value: String) {
        _uiState.update {
            it.copy(
                aiRole = value,
                matchedPreset = scenarioRepository.findMatchingPreset(it.scene, it.userRole, value)
            )
        }
    }

    fun toggleVoiceGender() {
        _uiState.update {
            it.copy(
                voiceGender = if (it.voiceGender == VoiceGender.MALE) VoiceGender.FEMALE else VoiceGender.MALE
            )
        }
    }

    fun selectRegisterStyle(style: RegisterStyle) {
        _uiState.update { it.copy(registerStyle = style) }
    }

    fun selectHskLevel(level: Int) {
        _uiState.update { it.copy(hskLevel = level.coerceIn(1, 2)) }
    }

    fun applyPreset(preset: RolePlayPreset) {
        _uiState.update {
            it.copy(
                scene = preset.scene,
                userRole = preset.userRole,
                aiRole = preset.aiRole,
                voiceGender = preset.defaultVoiceGender,
                hskLevel = preset.hskLevel,
                matchedPreset = preset
            )
        }
    }

    fun pickRandomPreset() {
        val next = scenarioRepository.randomPreset(_uiState.value.scene)
        applyPreset(next)
    }

    fun reuseFromHistory(session: SessionEntity) {
        val gender = if (session.voiceGender.equals("male", ignoreCase = true)) {
            VoiceGender.MALE
        } else {
            VoiceGender.FEMALE
        }
        val matched = scenarioRepository.findMatchingPreset(session.sceneTitle, session.userRole, session.aiRole)
        _uiState.update {
            it.copy(
                scene = session.sceneTitle,
                userRole = session.userRole,
                aiRole = session.aiRole,
                voiceGender = gender,
                registerStyle = RegisterStyle.fromDb(session.registerStyle),
                hskLevel = session.hskLevel.coerceIn(1, 2),
                matchedPreset = matched,
                showHistorySheet = false
            )
        }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun startConversation(onSessionCreated: (String) -> Unit) {
        val state = _uiState.value
        if (!state.canStart) return

        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true) }
            val sessionId = "rp_${UUID.randomUUID().toString().take(12)}"
            val now = System.currentTimeMillis()
            val preset = scenarioRepository.findMatchingPreset(state.scene, state.userRole, state.aiRole)
                ?: scenarioRepository.findByScene(state.scene)
            val tasks = preset?.tasks ?: scenarioRepository.defaultTasksForCustomTopic()

            val config = RolePlayScenarioConfig(
                presetId = preset?.id,
                scene = state.scene.trim(),
                sceneSubtitleTr = preset?.sceneTitleTr.orEmpty(),
                sceneSubtitleEn = preset?.sceneTitleEn.orEmpty(),
                userRole = state.userRole.trim(),
                aiRole = state.aiRole.trim(),
                voiceGender = state.voiceGender,
                registerStyle = state.registerStyle,
                hskLevel = state.hskLevel,
                tasks = tasks
            )

            val session = SessionEntity(
                id = sessionId,
                mode = "roleplay",
                sceneTitle = config.scene,
                userRole = config.userRole,
                aiRole = config.aiRole,
                voiceGender = config.voiceGender.name.lowercase(),
                registerStyle = config.registerStyle.dbValue,
                hskLevel = config.hskLevel,
                tasksCompleted = 0,
                tasksTotal = tasks.size,
                createdAtEpochMs = now
            )
            sessionDao.upsertSession(session)

            val metaState = RolePlaySessionStateJson(
                config = config,
                tasks = tasks,
                latestSuggestions = preset?.starterSuggestions.orEmpty()
            )
            sessionDao.upsertMessage(
                MessageEntity(
                    id = "${sessionId}_meta",
                    sessionId = sessionId,
                    role = "system_prompt",
                    hanzi = config.scene,
                    segmentsJson = json.encodeToString(RolePlaySessionStateJson.serializer(), metaState),
                    createdAtEpochMs = now
                )
            )

            // Instant 0 ms opening AI message for curated presets
            if (preset != null) {
                sessionDao.upsertMessage(
                    MessageEntity(
                        id = "${sessionId}_open",
                        sessionId = sessionId,
                        role = "assistant",
                        hanzi = preset.openingHanzi,
                        segmentsJson = json.encodeToString(
                            ListSerializer(ChineseSegment.serializer()),
                            preset.openingSegments
                        ),
                        translationTr = preset.openingTranslationTr,
                        translationEn = preset.openingTranslationEn,
                        createdAtEpochMs = now + 1L
                    )
                )
            }

            _uiState.update { it.copy(isCreating = false) }
            onSessionCreated(sessionId)
        }
    }
}
