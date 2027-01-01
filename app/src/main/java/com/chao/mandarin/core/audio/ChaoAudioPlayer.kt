package com.chao.mandarin.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight speech audio player supporting both TTS MP3 clips and local WAV user recordings.
 */
@Singleton
class ChaoAudioPlayer @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    fun playFile(
        id: String,
        file: File,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (!file.exists() || file.length() == 0L) {
            onError("Audio file missing")
            return
        }
        stop()

        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAttributes)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    stop()
                }
            }
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(speechAttributes)
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, what, extra ->
                    stop()
                    onError("Playback error ($what/$extra)")
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingId.value = id
        } catch (e: Exception) {
            stop()
            onError(e.message ?: "Playback failed")
        }
    }

    fun stopByPrefix(prefix: String) {
        val current = _playingId.value ?: return
        if (current.startsWith(prefix)) {
            stop()
        }
    }

    fun stop() {
        val player = mediaPlayer
        mediaPlayer = null
        runCatching {
            if (player?.isPlaying == true) player.stop()
        }
        runCatching { player?.release() }
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
        _playingId.value = null
    }
}
