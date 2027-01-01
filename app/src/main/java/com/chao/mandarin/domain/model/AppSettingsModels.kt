package com.chao.mandarin.domain.model

enum class AppLanguage(val tag: String) {
    TURKISH("tr"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: TURKISH
    }
}

enum class ThemeMode {
    LIGHT,
    DARK_AMOLED,
    SYSTEM
}

enum class LlmProviderType {
    AUTO_HYBRID,
    AZURE_FOUNDRY,
    GEMINI_FREE
}

enum class AzureSpeechTier {
    STANDARD_S0,
    FREE_F0
}

enum class AudioSourceMode {
    VOICE_RECOGNITION,
    UNPROCESSED
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.TURKISH,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val llmProvider: LlmProviderType = LlmProviderType.GEMINI_FREE,
    val showPinyinDefault: Boolean = true,
    val showTranslationDefault: Boolean = true,
    val slowPlaybackRate: Float = 0.7f,
    val audioSourceMode: AudioSourceMode = AudioSourceMode.VOICE_RECOGNITION,
    val learnerHskLevel: Int = 0,
    val driveConnected: Boolean = false,
    val driveAutoOffloadWifiOnly: Boolean = false,
    val lastDriveSyncEpochMs: Long = 0L,
    val ttsNormalRatePercent: Int = DEFAULT_TTS_NORMAL_RATE_PERCENT
) {
    companion object {
        const val DEFAULT_TTS_NORMAL_RATE_PERCENT = -20
        val TTS_RATE_OPTIONS = listOf(-30, -20, -10, 0)
    }
}

data class ApiCredentials(
    val azureSpeechKey: String = "",
    val azureSpeechRegion: String = "swedencentral",
    val azureSpeechTier: AzureSpeechTier = AzureSpeechTier.STANDARD_S0,
    val azureFoundryEndpoint: String = "",
    val azureFoundryKey: String = "",
    val azureFoundryDeployment: String = "gpt-4.1-mini",
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash-lite"
) {
    val hasAzureSpeech: Boolean
        get() = azureSpeechKey.isNotBlank() && azureSpeechRegion.isNotBlank()

    val hasAzureFoundry: Boolean
        get() = azureFoundryEndpoint.isNotBlank() && azureFoundryKey.isNotBlank() && azureFoundryDeployment.isNotBlank()

    val hasGemini: Boolean
        get() = geminiApiKey.isNotBlank() && geminiModel.isNotBlank()

    val isMinimumReady: Boolean
        get() = hasAzureSpeech && (hasAzureFoundry || hasGemini)
}
