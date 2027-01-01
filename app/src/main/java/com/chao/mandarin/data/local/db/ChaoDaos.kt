package com.chao.mandarin.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY createdAtEpochMs DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE mode = 'roleplay' ORDER BY createdAtEpochMs DESC LIMIT 25")
    fun observeRolePlaySessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY createdAtEpochMs DESC")
    suspend fun getAllSessions(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSession(sessionId: String): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionEntity)

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAtEpochMs ASC")
    fun observeMessages(sessionId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAtEpochMs ASC")
    suspend fun getMessages(sessionId: String): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY createdAtEpochMs ASC")
    suspend fun getAllMessages(): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("SELECT * FROM sessions WHERE isOffloadedToDrive = 0 AND endedAtEpochMs IS NOT NULL ORDER BY endedAtEpochMs ASC")
    suspend fun getSessionsPendingOffload(): List<SessionEntity>

    @Query("UPDATE sessions SET isOffloadedToDrive = 1, driveFileId = :driveFileId WHERE id = :sessionId")
    suspend fun markSessionOffloaded(sessionId: String, driveFileId: String)

    @Query("UPDATE messages SET driveAudioFileId = :driveAudioFileId, localAudioPath = :localAudioPath WHERE id = :messageId")
    suspend fun updateMessageAudioOffload(
        messageId: String,
        driveAudioFileId: String,
        localAudioPath: String?
    )

    @Query("UPDATE messages SET localAudioPath = :localAudioPath WHERE id = :messageId")
    suspend fun updateMessageLocalAudioPath(messageId: String, localAudioPath: String?)
}

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocab_cards WHERE starred = 1 ORDER BY nextReviewEpochMs ASC")
    fun observeStarredCards(): Flow<List<VocabCardEntity>>

    @Query("SELECT * FROM vocab_cards ORDER BY createdAtEpochMs ASC")
    suspend fun getAllCards(): List<VocabCardEntity>

    @Query("SELECT * FROM vocab_cards WHERE starred = 1 AND nextReviewEpochMs <= :nowEpochMs ORDER BY nextReviewEpochMs ASC LIMIT :limit")
    suspend fun getDueStarredCards(nowEpochMs: Long, limit: Int = 30): List<VocabCardEntity>

    @Query("SELECT * FROM vocab_cards WHERE starred = 1 ORDER BY createdAtEpochMs DESC LIMIT :limit")
    suspend fun getRecentStarredCards(limit: Int = 10): List<VocabCardEntity>

    @Query("SELECT * FROM vocab_cards WHERE simplified = :simplified LIMIT 1")
    suspend fun getCard(simplified: String): VocabCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCard(card: VocabCardEntity)
}

@Dao
interface MistakeDao {
    @Query("SELECT * FROM mistake_logs ORDER BY lastSeenEpochMs DESC LIMIT 50")
    fun observeRecentMistakes(): Flow<List<MistakeLogEntity>>

    @Query("SELECT * FROM mistake_logs ORDER BY lastSeenEpochMs DESC")
    suspend fun getAllMistakes(): List<MistakeLogEntity>

    @Query("SELECT * FROM mistake_logs ORDER BY lastSeenEpochMs DESC LIMIT :limit")
    suspend fun getRecentMistakes(limit: Int = 30): List<MistakeLogEntity>

    @Query("SELECT * FROM mistake_logs WHERE sessionId = :sessionId ORDER BY lastSeenEpochMs DESC")
    suspend fun getMistakesForSession(sessionId: String): List<MistakeLogEntity>

    @Query("SELECT * FROM mistake_logs WHERE category = :category AND targetText = :targetText")
    suspend fun findMistakesByCategoryAndTarget(category: String, targetText: String): List<MistakeLogEntity>

    @Query("DELETE FROM mistake_logs WHERE targetText = :targetText")
    suspend fun deleteMistakesForTarget(targetText: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMistake(mistake: MistakeLogEntity)
}
