package com.chao.mandarin.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val mode: String, // "guided" | "roleplay" | "tone_camp"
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

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String, // "user" | "assistant" | "system_prompt"
    val hanzi: String,
    val segmentsJson: String = "[]",
    val translationTr: String = "",
    val translationEn: String = "",
    val overallScore: Int? = null,
    val correctionJson: String? = null,
    val explanationTr: String? = null,
    val explanationEn: String? = null,
    val localAudioPath: String? = null,
    val driveAudioFileId: String? = null,
    val createdAtEpochMs: Long
)

@Entity(tableName = "vocab_cards")
data class VocabCardEntity(
    @PrimaryKey val simplified: String,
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

@Entity(tableName = "mistake_logs")
data class MistakeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val category: String, // "tone" | "initial" | "final" | "grammar" | "naturalness"
    val targetText: String,
    val toneErrorPair: String? = null, // e.g. "T4->T2"
    val noteTr: String = "",
    val noteEn: String = "",
    val occurrences: Int = 1,
    val lastSeenEpochMs: Long
)
