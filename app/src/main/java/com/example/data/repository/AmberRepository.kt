package com.example.data.repository

import com.example.data.local.AmberDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.UserProfileEntity
import kotlinx.coroutines.flow.Flow

class AmberRepository(private val dao: AmberDao) {

    val users: Flow<List<UserProfileEntity>> = dao.observeUsers()
    val activeUser: Flow<UserProfileEntity?> = dao.observeActiveUser()

    fun observeSessions(userId: Long, searchQuery: String): Flow<List<ChatSessionEntity>> {
        return if (searchQuery.isBlank()) {
            dao.observeSessionsForUser(userId)
        } else {
            dao.searchSessionsForUser(userId, searchQuery.trim())
        }
    }

    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(sessionId)

    suspend fun ensureDefaultUser() {
        val existing = dao.getAllUsersOnce()
        if (existing.isEmpty()) {
            dao.insertUser(
                UserProfileEntity(
                    name = "Explorer",
                    avatarColorHex = "#F5B700",
                    bio = "Offline Workspace",
                    isActive = true
                )
            )
        } else if (existing.none { it.isActive }) {
            dao.setActiveUser(existing.first().id)
        }
    }

    suspend fun createUserProfile(name: String, avatarColorHex: String, bio: String): Long {
        val id = dao.insertUser(
            UserProfileEntity(
                name = name.trim().ifBlank { "User" },
                avatarColorHex = avatarColorHex,
                bio = bio.trim().ifBlank { "Offline Workspace" },
                isActive = false
            )
        )
        dao.setActiveUser(id)
        return id
    }

    suspend fun switchUser(userId: Long) = dao.setActiveUser(userId)

    suspend fun deleteUser(userId: Long) {
        val users = dao.getAllUsersOnce()
        if (users.size <= 1) return
        dao.deleteUser(userId)
        val remaining = dao.getAllUsersOnce()
        if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
            dao.setActiveUser(remaining.first().id)
        }
    }

    suspend fun createChatSession(userId: Long, title: String = "New chat"): Long {
        return dao.insertSession(
            ChatSessionEntity(
                userId = userId,
                title = title
            )
        )
    }

    suspend fun togglePinSession(session: ChatSessionEntity) {
        dao.setSessionPinned(session.id, !session.isPinned)
    }

    suspend fun deleteSession(sessionId: Long) = dao.deleteSession(sessionId)

    suspend fun insertMessage(message: ChatMessageEntity): Long {
        val id = dao.insertMessage(message)
        dao.touchSession(message.sessionId)
        return id
    }

    suspend fun updateMessageContent(messageId: Long, content: String, tokensPerSec: Float) {
        dao.updateMessageContent(messageId, content, tokensPerSec)
    }
}
