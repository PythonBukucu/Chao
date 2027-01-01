package com.chao.mandarin.data.backup

import android.content.Context
import com.chao.mandarin.core.audio.AudioCompressor
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.chao.mandarin.data.local.db.MistakeDao
import com.chao.mandarin.data.local.db.SessionDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Compresses completed session recordings to AAC/M4A, uploads them and JSON transcripts to
 * Google Drive (`ChaoMandarin_Backup/`), verifies SHA-256 checksums BEFORE deleting local files,
 * and downloads archived clips on demand to keep Galaxy S23 storage light.
 */
@Singleton
class DriveOffloadManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val driveApiClient: GoogleDriveApiClient,
    private val localBackupManager: LocalBackupManager,
    private val sessionDao: SessionDao,
    private val mistakeDao: MistakeDao,
    private val preferencesRepository: AppPreferencesRepository,
    private val json: Json
) {
    suspend fun offloadPendingSessions(accessToken: String): Result<OffloadReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rootFolderId = driveApiClient
                    .findOrCreateFolder(accessToken, ROOT_FOLDER_NAME)
                    .getOrThrow()
                val audioFolderId = driveApiClient
                    .findOrCreateFolder(accessToken, AUDIO_FOLDER_NAME, parentId = rootFolderId)
                    .getOrThrow()

                val pending = sessionDao.getSessionsPendingOffload()
                val tempDir = File(context.cacheDir, "offload_tmp").apply { mkdirs() }
                var sessionsOffloaded = 0
                var audioFilesOffloaded = 0
                var bytesFreed = 0L
                var skipped = 0

                try {
                    for (session in pending) {
                        val messages = sessionDao.getMessages(session.id)
                        val updatedMessageDtos = ArrayList<BackupMessageDto>(messages.size)
                        var sessionAudioOk = true

                        for (msg in messages) {
                            val localPath = msg.localAudioPath
                            val localFile = localPath?.let { File(it) }
                            var driveAudioId = msg.driveAudioFileId

                            if (localFile != null && localFile.exists() && driveAudioId.isNullOrBlank()) {
                                val compressed = AudioCompressor.compressWavToM4a(
                                    wavFile = localFile,
                                    outputDir = tempDir,
                                    baseName = "rp_${msg.id}"
                                )
                                val uploadRes = driveApiClient.uploadMultipartFile(
                                    accessToken = accessToken,
                                    fileName = "${msg.id}.${compressed.extension}",
                                    mimeType = compressed.mimeType,
                                    parentFolderId = audioFolderId,
                                    contentBytes = compressed.file.readBytes()
                                )
                                if (uploadRes.isSuccess) {
                                    val remote = uploadRes.getOrThrow()
                                    if (verifyChecksumOrFail(compressed.sha256, remote.sha256Checksum)) {
                                        driveAudioId = remote.id
                                        val freed = localFile.length()
                                        sessionDao.updateMessageAudioOffload(
                                            messageId = msg.id,
                                            driveAudioFileId = remote.id,
                                            localAudioPath = null
                                        )
                                        if (localFile.delete()) bytesFreed += freed
                                        audioFilesOffloaded++
                                    } else {
                                        sessionAudioOk = false
                                    }
                                } else {
                                    sessionAudioOk = false
                                }
                                if (compressed.file != localFile) {
                                    runCatching { compressed.file.delete() }
                                }
                            }
                            updatedMessageDtos.add(msg.copy(driveAudioFileId = driveAudioId).toDto())
                        }

                        if (!sessionAudioOk) {
                            skipped++
                            continue
                        }

                        val mistakes = mistakeDao.getMistakesForSession(session.id).map { it.toDto() }
                        val bundle = SessionArchiveBundle(
                            schemaVersion = 1,
                            archivedAtEpochMs = System.currentTimeMillis(),
                            session = session.toDto(),
                            messages = updatedMessageDtos,
                            mistakes = mistakes
                        )
                        val bundleBytes = LocalBackupCodec.encodeSessionBundle(json, bundle)
                            .toByteArray(Charsets.UTF_8)
                        val localBundleSha = AudioCompressor.sha256Hex(bundleBytes)

                        val uploadedBundle = driveApiClient.uploadMultipartFile(
                            accessToken = accessToken,
                            fileName = "session_${session.id}.json",
                            mimeType = "application/json",
                            parentFolderId = rootFolderId,
                            contentBytes = bundleBytes
                        ).getOrThrow()

                        if (verifyChecksumOrFail(localBundleSha, uploadedBundle.sha256Checksum)) {
                            sessionDao.markSessionOffloaded(session.id, uploadedBundle.id)
                            sessionsOffloaded++
                        } else {
                            skipped++
                        }
                    }

                    // Upload latest profile & FSRS snapshot so recovery is always one file away
                    val snapshotBytes = localBackupManager.exportSnapshotJson()
                        .toByteArray(Charsets.UTF_8)
                    driveApiClient.uploadMultipartFile(
                        accessToken = accessToken,
                        fileName = PROFILE_SNAPSHOT_NAME,
                        mimeType = "application/json",
                        parentFolderId = rootFolderId,
                        contentBytes = snapshotBytes
                    ).getOrThrow()

                    preferencesRepository.setLastDriveSync(System.currentTimeMillis())
                } finally {
                    runCatching { tempDir.deleteRecursively() }
                }

                OffloadReport(
                    sessionsOffloaded = sessionsOffloaded,
                    audioFilesOffloaded = audioFilesOffloaded,
                    bytesFreedOnDevice = bytesFreed,
                    skippedCount = skipped
                )
            }
        }

    suspend fun restoreMessageAudioOnDemand(
        accessToken: String,
        messageId: String,
        driveAudioFileId: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val restoredDir = File(context.cacheDir, "restored_audio").apply { mkdirs() }
            val target = File(restoredDir, "restored_$messageId.m4a")
            if (target.exists() && target.length() > 0L) {
                target.setLastModified(System.currentTimeMillis())
                return@runCatching target
            }

            val bytes = driveApiClient.downloadFile(accessToken, driveAudioFileId).getOrThrow()
            target.writeBytes(bytes)
            target.setLastModified(System.currentTimeMillis())
            pruneRestoredCache(restoredDir)
            target
        }
    }

    private fun pruneRestoredCache(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_RESTORED_CACHE_BYTES) return
        for (old in files.sortedBy { it.lastModified() }) {
            if (total <= MAX_RESTORED_CACHE_BYTES) break
            val sz = old.length()
            if (old.delete()) total -= sz
        }
    }

    companion object {
        const val ROOT_FOLDER_NAME = "ChaoMandarin_Backup"
        const val AUDIO_FOLDER_NAME = "audio"
        const val PROFILE_SNAPSHOT_NAME = "chao_profile_snapshot.json"
        const val MAX_RESTORED_CACHE_BYTES = 15L * 1024L * 1024L

        /**
         * Returns true if Drive did not supply a sha256Checksum or if it matches [localSha256].
         * Any non-blank mismatch returns false so local files are NEVER deleted on mismatch.
         */
        fun verifyChecksumOrFail(localSha256: String, remoteSha256: String): Boolean {
            val remote = remoteSha256.trim()
            if (remote.isEmpty()) return true
            return remote.equals(localSha256.trim(), ignoreCase = true)
        }
    }
}
