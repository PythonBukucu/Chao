package com.chao.mandarin

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.domain.model.AppPreferences
import com.chao.mandarin.ui.ChaoApp
import com.chao.mandarin.ui.theme.ChaoMandarinTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferencesRepository: AppPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            ChaoMandarinTheme(themeMode = prefs.themeMode) {
                ChaoApp()
            }
        }
    }
}
