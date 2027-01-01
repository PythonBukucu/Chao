package com.chao.mandarin.data.backup

import android.content.Context
import android.net.Uri
import com.chao.mandarin.core.audio.TtsAudioCache
import com.chao.mandarin.data.local.db.MistakeDao
import com.chao.mandarin.data.local.db.SessionDao
import com.chao.mandarin.data.local.db.VocabDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles local JSON export/import via Android SAF URIs and reports Galaxy S23 cache/DB usage.
 */
@Singleton
class LocalBackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val sessionDao: SessionDao,
    private val vocabDao: VocabDao,
    private val mistakeDao: MistakeDao,
    private val ttsAudioCache: TtsAudioCache,
    private val json: Json
) {
    suspend fun buildSnapshot(): ChaoFullBackupSnapshot = withContext(Dispatchers.IO) {
        ChaoFullBackupSnapshot(
            schemaVersion = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            sessions = sessionDao.getAllSessions().map { it.toDto() },
            messages = sessionDao.getAllMessages().map { it.toDto() },
            vocabCards = vocabDao.getAllCards().map { it.toDto() },
            mistakes = mistakeDao.getAllMistakes().map { it.toDto() }
        )
    }

    suspend fun exportSnapshotJson(): String {
        val snapshot = buildSnapshot()
        return LocalBackupCodec.encodeSnapshot(json, snapshot)
    }

    suspend fun importSnapshotJson(rawJson: String): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = LocalBackupCodec.decodeSnapshot(json, rawJson)
            snapshot.sessions.forEach { sessionDao.upsertSession(it.toEntity()) }
            snapshot.messages.forEach { sessionDao.upsertMessage(it.toEntity()) }
            snapshot.vocabCards.forEach { vocabDao.upsertCard(it.toEntity()) }
            snapshot.mistakes.forEach { mistakeDao.insertMistake(it.toEntity()) }
            BackupStats(
                sessions = snapshot.sessions.size,
                messages = snapshot.messages.size,
                vocabCards = snapshot.vocabCards.size,
                mistakes = snapshot.mistakes.size
            )
        }
    }

    suspend fun exportToUri(uri: Uri): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = buildSnapshot()
            val encoded = LocalBackupCodec.encodeSnapshot(json, snapshot)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(encoded.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open backup destination")
            BackupStats(
                sessions = snapshot.sessions.size,
                messages = snapshot.messages.size,
                vocabCards = snapshot.vocabCards.size,
                mistakes = snapshot.mistakes.size
            )
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not open backup file")
            importSnapshotJson(raw).getOrThrow()
        }
    }

    suspend fun calculateStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val recordingsDir = File(context.cacheDir, "recordings")
        val restoredDir = File(context.cacheDir, "restored_audio")
        val dbDir = context.getDatabasePath("chao_mandarin.db").parentFile

        val dbBytes = dbDir?.listFiles()
            ?.filter { it.isFile && it.name.startsWith("chao_mandarin.db") }
            ?.sumOf { it.length() } ?: 0L

        StorageStats(
            recordingsBytes = directorySizeBytes(recordingsDir),
            ttsCacheBytes = ttsAudioCache.totalBytes(),
            restoredCacheBytes = directorySizeBytes(restoredDir),
            databaseBytes = dbBytes,
            pendingOffloadSessions = sessionDao.getSessionsPendingOffload().size
        )
    }

    fun clearTtsCache(): Long = ttsAudioCache.clearAll()

    fun clearRestoredAudioCache(): Long {
        val dir = File(context.cacheDir, "restored_audio")
        val files = dir.listFiles()?.filter { it.isFile } ?: return 0L
        var freed = 0L
        for (f in files) {
            val sz = f.length()
            if (f.delete()) freed += sz
        }
        return freed
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists() || !dir.isDirectory) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
