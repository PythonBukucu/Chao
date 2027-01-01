package com.chao.mandarin.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chao.mandarin.core.security.CryptoEngine
import com.chao.mandarin.domain.model.ApiCredentials
import com.chao.mandarin.domain.model.AzureSpeechTier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.secretDataStore: DataStore<Preferences> by preferencesDataStore(name = "chao_secrets")

@Singleton
class SecretStoreRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val cryptoEngine: CryptoEngine
) {
    private object Keys {
        val AZURE_SPEECH_KEY = stringPreferencesKey("azure_speech_key")
        val AZURE_SPEECH_REGION = stringPreferencesKey("azure_speech_region")
        val AZURE_SPEECH_TIER = stringPreferencesKey("azure_speech_tier")
        val AZURE_FOUNDRY_ENDPOINT = stringPreferencesKey("azure_foundry_endpoint")
        val AZURE_FOUNDRY_KEY = stringPreferencesKey("azure_foundry_key")
        val AZURE_FOUNDRY_DEPLOYMENT = stringPreferencesKey("azure_foundry_deployment")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
    }

    val credentials: Flow<ApiCredentials> = context.secretDataStore.data.map { prefs ->
        ApiCredentials(
            azureSpeechKey = prefs[Keys.AZURE_SPEECH_KEY]?.let(cryptoEngine::decrypt).orEmpty(),
            azureSpeechRegion = prefs[Keys.AZURE_SPEECH_REGION].orEmpty().ifBlank { "swedencentral" },
            azureSpeechTier = prefs[Keys.AZURE_SPEECH_TIER]
                ?.let { runCatching { AzureSpeechTier.valueOf(it) }.getOrNull() }
                ?: AzureSpeechTier.STANDARD_S0,
            azureFoundryEndpoint = prefs[Keys.AZURE_FOUNDRY_ENDPOINT].orEmpty(),
            azureFoundryKey = prefs[Keys.AZURE_FOUNDRY_KEY]?.let(cryptoEngine::decrypt).orEmpty(),
            azureFoundryDeployment = prefs[Keys.AZURE_FOUNDRY_DEPLOYMENT].orEmpty()
                .ifBlank { "gpt-4.1-mini" },
            geminiApiKey = prefs[Keys.GEMINI_API_KEY]?.let(cryptoEngine::decrypt).orEmpty(),
            geminiModel = prefs[Keys.GEMINI_MODEL].orEmpty().ifBlank { "gemini-3.5-flash-lite" }
        )
    }

    suspend fun save(credentials: ApiCredentials) {
        context.secretDataStore.edit { prefs ->
            prefs[Keys.AZURE_SPEECH_KEY] = cryptoEngine.encrypt(credentials.azureSpeechKey.trim())
            prefs[Keys.AZURE_SPEECH_REGION] = credentials.azureSpeechRegion.trim().lowercase()
            prefs[Keys.AZURE_SPEECH_TIER] = credentials.azureSpeechTier.name
            prefs[Keys.AZURE_FOUNDRY_ENDPOINT] = credentials.azureFoundryEndpoint.trim()
            prefs[Keys.AZURE_FOUNDRY_KEY] = cryptoEngine.encrypt(credentials.azureFoundryKey.trim())
            prefs[Keys.AZURE_FOUNDRY_DEPLOYMENT] = credentials.azureFoundryDeployment.trim()
            prefs[Keys.GEMINI_API_KEY] = cryptoEngine.encrypt(credentials.geminiApiKey.trim())
            prefs[Keys.GEMINI_MODEL] = credentials.geminiModel.trim()
        }
    }
}
