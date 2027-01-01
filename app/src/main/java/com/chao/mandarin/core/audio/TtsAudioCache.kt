package com.chao.mandarin.core.audio

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 25 MB LRU disk cache for synthesized Azure Neural TTS clips.
 * Replays cost 0 quota and 0 network latency.
 */
@Singleton
class TtsAudioCache private constructor(
    private val cacheDirProvider: () -> File
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        cacheDirProvider = { File(context.cacheDir, "tts_cache") }
    )

    internal constructor(cacheDirectory: File) : this(
        cacheDirProvider = { cacheDirectory }
    )

    private val cacheDir: File by lazy {
        cacheDirProvider().apply { mkdirs() }
    }

    fun cacheKey(text: String, voiceName: String, ratePercent: Int): String {
        val input = "$voiceName|rate=$ratePercent|$text"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun cacheKey(text: String, voiceName: String, slow: Boolean): String =
        cacheKey(text, voiceName, if (slow) -42 else -20)

    @Synchronized
    fun get(key: String): File? {
        val file = File(cacheDir, "$key.mp3")
        return if (file.exists() && file.length() > 0L) {
            file.setLastModified(System.currentTimeMillis())
            file
        } else {
            null
        }
    }

    @Synchronized
    fun put(key: String, bytes: ByteArray): File {
        val file = File(cacheDir, "$key.mp3")
        file.writeBytes(bytes)
        file.setLastModified(System.currentTimeMillis())
        evictIfNeeded()
        return file
    }

    private fun evictIfNeeded() {
        val files = cacheDir.listFiles()?.filter { it.isFile } ?: return
        var totalBytes = files.sumOf { it.length() }
        if (totalBytes <= MAX_CACHE_BYTES) return

        val sortedOldestFirst = files.sortedBy { it.lastModified() }
        for (oldFile in sortedOldestFirst) {
            if (totalBytes <= MAX_CACHE_BYTES) break
            val size = oldFile.length()
            if (oldFile.delete()) {
                totalBytes -= size
            }
        }
    }

    @Synchronized
    fun totalBytes(): Long = cacheDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    @Synchronized
    fun clearAll(): Long {
        val files = cacheDir.listFiles()?.filter { it.isFile } ?: return 0L
        var freed = 0L
        for (file in files) {
            val size = file.length()
            if (file.delete()) freed += size
        }
        return freed
    }

    companion object {
        const val MAX_CACHE_BYTES = 25L * 1024L * 1024L
    }
}
