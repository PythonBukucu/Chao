package com.chao.mandarin.data.backup

import com.chao.mandarin.data.local.db.MessageEntity
import com.chao.mandarin.data.local.db.MistakeLogEntity
import com.chao.mandarin.data.local.db.SessionEntity
import com.chao.mandarin.data.local.db.VocabCardEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupSessionDto(
    val id: String,
    val mode: String,
    val sceneTitle: String,
    val userRole: String = "",
    val aiRole: String = "",
    val voiceGender: String = "female",
    val registerStyle: String = "kouyu",
    val hskLevel: Int = 0,
    val averageScore: Int? = null,
    val tasksCompleted: Int = 0,
    val tasksTotal: Int = 0,
    val createdAtEpochMs: Long,
    val endedAtEpochMs: Long? = null,
    val driveFileId: String? = null,
    val isOffloadedToDrive: Boolean = false
)

@Serializable
data class BackupMessageDto(
    val id: String,
    val sessionId: String,
    val role: String,
    val hanzi: String,
    val segmentsJson: String = "[]",
    val translationTr: String = "",
    val translationEn: String = "",
    val overallScore: Int? = null,
    val correctionJson: String? = null,
    val explanationTr: String? = null,
    val explanationEn: String? = null,
    val driveAudioFileId: String? = null,
    val createdAtEpochMs: Long
)

@Serializable
data class BackupVocabCardDto(
    val simplified: String,
    val pinyin: String,
    val meaningTr: String,
    val meaningEn: String,
    val hskLevel: Int = 1,
    val exampleHanzi: String = "",
    val aiAnalysisJson: String? = null,
    val starred: Boolean = true,
    val fsrsStability: Double = 0.0,
    val fsrsDifficulty: Double = 5.0,
    val nextReviewEpochMs: Long = 0L,
    val createdAtEpochMs: Long
)

@Serializable
data class BackupMistakeDto(
    val id: Long = 0L,
    val sessionId: String,
    val category: String,
    val targetText: String,
    val toneErrorPair: String? = null,
    val noteTr: String = "",
    val noteEn: String = "",
    val occurrences: Int = 1,
    val lastSeenEpochMs: Long
)

@Serializable
data class ChaoFullBackupSnapshot(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val sessions: List<BackupSessionDto> = emptyList(),
    val messages: List<BackupMessageDto> = emptyList(),
    val vocabCards: List<BackupVocabCardDto> = emptyList(),
    val mistakes: List<BackupMistakeDto> = emptyList()
)

@Serializable
data class SessionArchiveBundle(
    val schemaVersion: Int = 1,
    val archivedAtEpochMs: Long,
    val session: BackupSessionDto,
    val messages: List<BackupMessageDto>,
    val mistakes: List<BackupMistakeDto> = emptyList()
)

data class StorageStats(
    val recordingsBytes: Long = 0L,
    val ttsCacheBytes: Long = 0L,
    val restoredCacheBytes: Long = 0L,
    val databaseBytes: Long = 0L,
    val pendingOffloadSessions: Int = 0
) {
    val totalCacheBytes: Long get() = recordingsBytes + ttsCacheBytes + restoredCacheBytes + databaseBytes
}

data class BackupStats(
    val sessions: Int,
    val messages: Int,
    val vocabCards: Int,
    val mistakes: Int
)

data class OffloadReport(
    val sessionsOffloaded: Int,
    val audioFilesOffloaded: Int,
    val bytesFreedOnDevice: Long,
    val skippedCount: Int
)

fun SessionEntity.toDto() = BackupSessionDto(
    id = id,
    mode = mode,
    sceneTitle = sceneTitle,
    userRole = userRole,
    aiRole = aiRole,
    voiceGender = voiceGender,
    registerStyle = registerStyle,
    hskLevel = hskLevel,
    averageScore = averageScore,
    tasksCompleted = tasksCompleted,
    tasksTotal = tasksTotal,
    createdAtEpochMs = createdAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    driveFileId = driveFileId,
    isOffloadedToDrive = isOffloadedToDrive
)

fun BackupSessionDto.toEntity() = SessionEntity(
    id = id,
    mode = mode,
    sceneTitle = sceneTitle,
    userRole = userRole,
    aiRole = aiRole,
    voiceGender = voiceGender,
    registerStyle = registerStyle,
    hskLevel = hskLevel,
    averageScore = averageScore,
    tasksCompleted = tasksCompleted,
    tasksTotal = tasksTotal,
    createdAtEpochMs = createdAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    driveFileId = driveFileId,
    isOffloadedToDrive = isOffloadedToDrive
)

fun MessageEntity.toDto() = BackupMessageDto(
    id = id,
    sessionId = sessionId,
    role = role,
    hanzi = hanzi,
    segmentsJson = segmentsJson,
    translationTr = translationTr,
    translationEn = translationEn,
    overallScore = overallScore,
    correctionJson = correctionJson,
    explanationTr = explanationTr,
    explanationEn = explanationEn,
    driveAudioFileId = driveAudioFileId,
    createdAtEpochMs = createdAtEpochMs
)

fun BackupMessageDto.toEntity() = MessageEntity(
    id = id,
    sessionId = sessionId,
    role = role,
    hanzi = hanzi,
    segmentsJson = segmentsJson,
    translationTr = translationTr,
    translationEn = translationEn,
    overallScore = overallScore,
    correctionJson = correctionJson,
    explanationTr = explanationTr,
    explanationEn = explanationEn,
    localAudioPath = null,
    driveAudioFileId = driveAudioFileId,
    createdAtEpochMs = createdAtEpochMs
)

fun VocabCardEntity.toDto() = BackupVocabCardDto(
    simplified = simplified,
    pinyin = pinyin,
    meaningTr = meaningTr,
    meaningEn = meaningEn,
    hskLevel = hskLevel,
    exampleHanzi = exampleHanzi,
    aiAnalysisJson = aiAnalysisJson,
    starred = starred,
    fsrsStability = fsrsStability,
    fsrsDifficulty = fsrsDifficulty,
    nextReviewEpochMs = nextReviewEpochMs,
    createdAtEpochMs = createdAtEpochMs
)

fun BackupVocabCardDto.toEntity() = VocabCardEntity(
    simplified = simplified,
    pinyin = pinyin,
    meaningTr = meaningTr,
    meaningEn = meaningEn,
    hskLevel = hskLevel,
    exampleHanzi = exampleHanzi,
    aiAnalysisJson = aiAnalysisJson,
    starred = starred,
    fsrsStability = fsrsStability,
    fsrsDifficulty = fsrsDifficulty,
    nextReviewEpochMs = nextReviewEpochMs,
    createdAtEpochMs = createdAtEpochMs
)

fun MistakeLogEntity.toDto() = BackupMistakeDto(
    id = id,
    sessionId = sessionId,
    category = category,
    targetText = targetText,
    toneErrorPair = toneErrorPair,
    noteTr = noteTr,
    noteEn = noteEn,
    occurrences = occurrences,
    lastSeenEpochMs = lastSeenEpochMs
)

fun BackupMistakeDto.toEntity() = MistakeLogEntity(
    id = id,
    sessionId = sessionId,
    category = category,
    targetText = targetText,
    toneErrorPair = toneErrorPair,
    noteTr = noteTr,
    noteEn = noteEn,
    occurrences = occurrences,
    lastSeenEpochMs = lastSeenEpochMs
)

object LocalBackupCodec {
    fun encodeSnapshot(json: Json, snapshot: ChaoFullBackupSnapshot): String =
        json.encodeToString(ChaoFullBackupSnapshot.serializer(), snapshot)

    fun decodeSnapshot(json: Json, raw: String): ChaoFullBackupSnapshot =
        json.decodeFromString(ChaoFullBackupSnapshot.serializer(), raw)

    fun encodeSessionBundle(json: Json, bundle: SessionArchiveBundle): String =
        json.encodeToString(SessionArchiveBundle.serializer(), bundle)

    fun decodeSessionBundle(json: Json, raw: String): SessionArchiveBundle =
        json.decodeFromString(SessionArchiveBundle.serializer(), raw)
}
