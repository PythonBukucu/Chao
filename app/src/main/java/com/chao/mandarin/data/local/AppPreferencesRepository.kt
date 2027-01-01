package com.chao.mandarin.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.domain.model.AudioSourceMode
import com.chao.mandarin.domain.model.LlmProviderType
import com.chao.mandarin.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.prefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "chao_prefs")

@Singleton
class AppPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LLM_PROVIDER = stringPreferencesKey("llm_provider")
        val SHOW_PINYIN_DEFAULT = booleanPreferencesKey("show_pinyin_default")
        val SHOW_TRANSLATION_DEFAULT = booleanPreferencesKey("show_translation_default")
        val SLOW_PLAYBACK_RATE = floatPreferencesKey("slow_playback_rate")
        val AUDIO_SOURCE_MODE = stringPreferencesKey("audio_source_mode")
        val LEARNER_HSK_LEVEL = intPreferencesKey("learner_hsk_level")
        val DRIVE_CONNECTED = booleanPreferencesKey("drive_connected")
        val DRIVE_AUTO_OFFLOAD = booleanPreferencesKey("drive_auto_offload_wifi_only")
        val LAST_DRIVE_SYNC_MS = longPreferencesKey("last_drive_sync_ms")
        val TTS_NORMAL_RATE_PERCENT = intPreferencesKey("tts_normal_rate_percent")
        val CACHED_COACH_SUMMARY_JSON = stringPreferencesKey("cached_coach_summary_json")
        val CACHED_COACH_FINGERPRINT = stringPreferencesKey("cached_coach_fingerprint")
        val BOOK_PROGRESS_JSON = stringPreferencesKey("book_progress_json")
    }

    @Volatile
    var latestTtsNormalRatePercent: Int = AppPreferences.DEFAULT_TTS_NORMAL_RATE_PERCENT
        private set

    val cachedCoachSummaryFlow: Flow<Pair<String, String>> = context.prefsDataStore.data.map { prefs ->
        (prefs[Keys.CACHED_COACH_FINGERPRINT].orEmpty()) to (prefs[Keys.CACHED_COACH_SUMMARY_JSON].orEmpty())
    }

    val bookProgressJsonFlow: Flow<String> = context.prefsDataStore.data.map { prefs ->
        prefs[Keys.BOOK_PROGRESS_JSON].orEmpty()
    }

    val preferences: Flow<AppPreferences> = context.prefsDataStore.data.map { prefs ->
        val ttsRate = (prefs[Keys.TTS_NORMAL_RATE_PERCENT] ?: AppPreferences.DEFAULT_TTS_NORMAL_RATE_PERCENT)
            .coerceIn(-40, 10)
        latestTtsNormalRatePercent = ttsRate
        AppPreferences(
            language = AppLanguage.fromTag(prefs[Keys.LANGUAGE]),
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT,
            llmProvider = prefs[Keys.LLM_PROVIDER]
                ?.let { runCatching { LlmProviderType.valueOf(it) }.getOrNull() }
                ?: LlmProviderType.GEMINI_FREE,
            showPinyinDefault = prefs[Keys.SHOW_PINYIN_DEFAULT] ?: true,
            showTranslationDefault = prefs[Keys.SHOW_TRANSLATION_DEFAULT] ?: true,
            slowPlaybackRate = prefs[Keys.SLOW_PLAYBACK_RATE] ?: 0.7f,
            audioSourceMode = prefs[Keys.AUDIO_SOURCE_MODE]
                ?.let { runCatching { AudioSourceMode.valueOf(it) }.getOrNull() }
                ?: AudioSourceMode.VOICE_RECOGNITION,
            learnerHskLevel = prefs[Keys.LEARNER_HSK_LEVEL] ?: 0,
            driveConnected = prefs[Keys.DRIVE_CONNECTED] ?: false,
            driveAutoOffloadWifiOnly = prefs[Keys.DRIVE_AUTO_OFFLOAD] ?: false,
            lastDriveSyncEpochMs = prefs[Keys.LAST_DRIVE_SYNC_MS] ?: 0L,
            ttsNormalRatePercent = ttsRate
        )
    }

    suspend fun save(appPreferences: AppPreferences) {
        val clampedRate = appPreferences.ttsNormalRatePercent.coerceIn(-40, 10)
        latestTtsNormalRatePercent = clampedRate
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = appPreferences.language.tag
            prefs[Keys.THEME_MODE] = appPreferences.themeMode.name
            prefs[Keys.LLM_PROVIDER] = appPreferences.llmProvider.name
            prefs[Keys.SHOW_PINYIN_DEFAULT] = appPreferences.showPinyinDefault
            prefs[Keys.SHOW_TRANSLATION_DEFAULT] = appPreferences.showTranslationDefault
            prefs[Keys.SLOW_PLAYBACK_RATE] = appPreferences.slowPlaybackRate
            prefs[Keys.AUDIO_SOURCE_MODE] = appPreferences.audioSourceMode.name
            prefs[Keys.LEARNER_HSK_LEVEL] = appPreferences.learnerHskLevel
            prefs[Keys.DRIVE_CONNECTED] = appPreferences.driveConnected
            prefs[Keys.DRIVE_AUTO_OFFLOAD] = appPreferences.driveAutoOffloadWifiOnly
            prefs[Keys.LAST_DRIVE_SYNC_MS] = appPreferences.lastDriveSyncEpochMs
            prefs[Keys.TTS_NORMAL_RATE_PERCENT] = clampedRate
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.tag
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun setTtsNormalRatePercent(ratePercent: Int) {
        val clamped = ratePercent.coerceIn(-40, 10)
        latestTtsNormalRatePercent = clamped
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.TTS_NORMAL_RATE_PERCENT] = clamped
        }
    }

    suspend fun setDriveConnected(connected: Boolean) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = connected
        }
    }

    suspend fun setDriveAutoOffload(enabled: Boolean) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_AUTO_OFFLOAD] = enabled
        }
    }

    suspend fun setLastDriveSync(epochMs: Long) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.LAST_DRIVE_SYNC_MS] = epochMs
        }
    }

    suspend fun saveCachedCoachSummary(fingerprint: String, summaryJson: String) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.CACHED_COACH_FINGERPRINT] = fingerprint
            prefs[Keys.CACHED_COACH_SUMMARY_JSON] = summaryJson
        }
    }

    suspend fun saveBookProgressJson(progressJson: String) {
        context.prefsDataStore.edit { prefs ->
            prefs[Keys.BOOK_PROGRESS_JSON] = progressJson
        }
    }
}
