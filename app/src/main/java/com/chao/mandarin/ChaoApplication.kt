package com.chao.mandarin

import android.app.Application
import com.chao.mandarin.data.repository.DictionaryRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ChaoApplication : Application() {

    @Inject
    lateinit var dictionaryRepository: DictionaryRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Pre-warm Simplified CC-CEDICT index asynchronously so word popovers open in < 1 ms
        appScope.launch {
            dictionaryRepository.ensureLoaded()
        }
    }
}
