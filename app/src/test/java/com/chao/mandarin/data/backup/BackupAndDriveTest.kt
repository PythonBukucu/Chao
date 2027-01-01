package com.chao.mandarin.data.backup

import com.chao.mandarin.core.audio.AudioCompressor
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAndDriveTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

    @Test
    fun localBackupCodec_roundTripsSnapshotAndSessionBundle() {
        val session = BackupSessionDto(
            id = "rp_1",
            mode = "roleplay",
            sceneTitle = "买火车票",
            hskLevel = 1,
            averageScore = 82,
            tasksCompleted = 2,
            tasksTotal = 3,
            createdAtEpochMs = 1000L,
            endedAtEpochMs = 2000L
        )
        val msg = BackupMessageDto(
            id = "m_1",
            sessionId = "rp_1",
            role = "user",
            hanzi = "我想买火车票",
            overallScore = 82,
            driveAudioFileId = "drv_audio_1",
            createdAtEpochMs = 1500L
        )
        val card = BackupVocabCardDto(
            simplified = "火车票",
            pinyin = "huǒchēpiào",
            meaningTr = "tren bileti",
            meaningEn = "train ticket",
            fsrsStability = 3.0,
            fsrsDifficulty = 4.5,
            nextReviewEpochMs = 9999L,
            createdAtEpochMs = 1000L
        )
        val mistake = BackupMistakeDto(
            id = 7L,
            sessionId = "rp_1",
            category = "tone",
            targetText = "买",
            toneErrorPair = "T3->T2",
            occurrences = 2,
            lastSeenEpochMs = 1600L
        )

        val snap = ChaoFullBackupSnapshot(1, 3000L, listOf(session), listOf(msg), listOf(card), listOf(mistake))
        val encoded = LocalBackupCodec.encodeSnapshot(json, snap)
        val decoded = LocalBackupCodec.decodeSnapshot(json, encoded)
        assertEquals(snap, decoded)

        val bundle = SessionArchiveBundle(1, 3000L, session, listOf(msg), listOf(mistake))
        val decodedBundle = LocalBackupCodec.decodeSessionBundle(json, LocalBackupCodec.encodeSessionBundle(json, bundle))
        assertEquals(bundle, decodedBundle)
    }

    @Test
    fun verifyChecksumOrFail_guardsAgainstCorruptedUpload() {
        val sampleBytes = "chao-audio-bytes".toByteArray(Charsets.UTF_8)
        val sha = AudioCompressor.sha256Hex(sampleBytes)

        assertTrue(DriveOffloadManager.verifyChecksumOrFail(sha, sha))
        assertTrue(DriveOffloadManager.verifyChecksumOrFail(sha, sha.uppercase()))
        assertTrue(DriveOffloadManager.verifyChecksumOrFail(sha, ""))
        assertFalse(DriveOffloadManager.verifyChecksumOrFail(sha, "deadbeef"))
    }

    @Test
    fun driveApiClient_buildsMultipartAndFindsOrCreatesFolder() = runTest {
        val recordedCalls = mutableListOf<String>()
        val fakeTransport = object : DriveHttpTransport {
            override suspend fun get(url: String, accessToken: String): DriveHttpResponse {
                recordedCalls.add("GET:$url")
                return DriveHttpResponse(true, 200, """{"files":[]}""".toByteArray())
            }

            override suspend fun post(
                url: String,
                accessToken: String,
                contentType: String,
                bodyBytes: ByteArray
            ): DriveHttpResponse {
                recordedCalls.add("POST:$url")
                val body = if (url.contains("uploadType=multipart")) {
                    """{"id":"file_123","name":"test.json","size":10,"sha256Checksum":"abc"}"""
                } else {
                    """{"id":"folder_99","name":"ChaoMandarin_Backup"}"""
                }
                return DriveHttpResponse(true, 200, body.toByteArray())
            }
        }

        val api = GoogleDriveApiClient(fakeTransport, json)
        val folderId = api.findOrCreateFolder("tok", "ChaoMandarin_Backup").getOrThrow()
        assertEquals("folder_99", folderId)
        assertEquals(2, recordedCalls.size)

        val uploaded = api.uploadMultipartFile(
            accessToken = "tok",
            fileName = "test.json",
            mimeType = "application/json",
            parentFolderId = folderId,
            contentBytes = """{"ok":true}""".toByteArray()
        ).getOrThrow()
        assertEquals("file_123", uploaded.id)
        assertEquals("abc", uploaded.sha256Checksum)

        val mp = GoogleDriveApiClient.buildMultipartBody(
            metadataJson = """{"name":"a.txt"}""",
            mimeType = "text/plain",
            contentBytes = "hi".toByteArray(),
            boundary = "bnd1"
        ).toString(Charsets.UTF_8)
        assertTrue(mp.contains("--bnd1"))
        assertTrue(mp.contains("Content-Type: application/json"))
        assertTrue(mp.contains("--bnd1--"))
    }
}
