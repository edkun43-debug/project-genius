package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AmberDao {

    @Query("SELECT * FROM user_profiles ORDER BY createdAt ASC")
    fun observeUsers(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveUser(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles")
    suspend fun getAllUsersOnce(): List<UserProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserProfileEntity): Long

    @Update
    suspend fun updateUser(user: UserProfileEntity)

    @Query("UPDATE user_profiles SET isActive = CASE WHEN id = :userId THEN 1 ELSE 0 END")
    suspend fun setActiveUser(userId: Long)

    @Query("DELETE FROM user_profiles WHERE id = :userId")
    suspend fun deleteUser(userId: Long)

    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY isPinned DESC, updatedAt DESC")
    fun observeSessionsForUser(userId: Long): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE userId = :userId AND title LIKE '%' || :query || '%' ORDER BY isPinned DESC, updatedAt DESC")
    fun searchSessionsForUser(userId: Long, query: String): Flow<List<ChatSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE chat_sessions SET updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun touchSession(sessionId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE chat_sessions SET isPinned = :pinned WHERE id = :sessionId")
    suspend fun setSessionPinned(sessionId: Long, pinned: Boolean)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET content = :content, tokensPerSec = :tokensPerSec WHERE id = :messageId")
    suspend fun updateMessageContent(messageId: Long, content: String, tokensPerSec: Float)
}
