package com.legal.aichatbot.data.repository

import com.legal.aichatbot.data.local.db.ChatSessionEntity
import com.legal.aichatbot.data.local.db.LegalDao
import com.legal.aichatbot.data.local.db.MessageEntity
import com.legal.aichatbot.data.model.Message
import com.legal.aichatbot.data.remote.GeminiDataSource
import com.legal.aichatbot.domain.model.ChatAiResponse
import com.legal.aichatbot.utils.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ChatRepository(
    private val geminiDataSource: GeminiDataSource,
    private val legalDao: LegalDao
) {

    fun observeAllSessions(): Flow<List<ChatSessionEntity>> = legalDao.observeAllSessions()

    fun observeRecentSessions(limit: Int = 3): Flow<List<ChatSessionEntity>> =
        legalDao.observeRecentSessions(limit)

    fun observeMessages(sessionId: String): Flow<List<Message>> =
        legalDao.observeMessages(sessionId).map { list -> list.map { it.toDomain() } }

    fun observeBookmarkedMessages(): Flow<List<Message>> =
        legalDao.observeBookmarkedMessages().map { list -> list.map { it.toDomain() } }

    suspend fun getSessionById(sessionId: String): ChatSessionEntity? =
        legalDao.getSessionById(sessionId)

    suspend fun createSession(title: String, topic: String? = null): ChatSessionEntity {
        val now = System.currentTimeMillis()
        val session = ChatSessionEntity(
            id = UUID.randomUUID().toString(),
            title = title.take(60),
            topic = topic,
            lastMessagePreview = "",
            createdAt = now,
            updatedAt = now
        )
        legalDao.upsertSession(session)
        return session
    }

    suspend fun sendMessage(
        sessionId: String,
        messageText: String,
        language: String,
        jurisdiction: String,
        topic: String? = null
    ): NetworkResult<ChatAiResponse> {
        val existingSession = legalDao.getSessionById(sessionId)
        val now = System.currentTimeMillis()

        // Ensure session exists before inserting message (FK constraint)
        val session = existingSession ?: ChatSessionEntity(
            id = sessionId,
            title = messageText.trim().take(50).ifBlank { "Legal Consultation" },
            topic = topic,
            lastMessagePreview = messageText.trim().take(120),
            createdAt = now,
            updatedAt = now
        )
        val updatedTitle = if (session.title == "New Consultation" || session.title.isBlank()) {
            messageText.trim().take(50)
        } else session.title

        legalDao.upsertSession(
            session.copy(
                title = updatedTitle,
                topic = session.topic ?: topic,
                lastMessagePreview = messageText.trim().take(120),
                updatedAt = now
            )
        )

        // Remove previous transient error bubbles before sending
        legalDao.deleteErrorMessages(sessionId)

        val historyBefore = legalDao.getMessagesOnce(sessionId).map { it.toDomain() }

        val userMsg = Message(
            sessionId = sessionId,
            text = messageText,
            isUser = true,
            timestamp = now,
            language = language
        )
        legalDao.insertMessage(MessageEntity.fromDomain(userMsg))

        val result = geminiDataSource.sendChatMessage(
            message = messageText,
            conversationHistory = historyBefore,
            language = language,
            jurisdiction = jurisdiction,
            topic = session.topic ?: topic
        )

        when (result) {
            is NetworkResult.Success -> {
                val aiResp = result.data ?: ChatAiResponse("No response generated.")
                val botMsg = Message(
                    sessionId = sessionId,
                    text = aiResp.answer,
                    isUser = false,
                    timestamp = System.currentTimeMillis(),
                    language = language,
                    suggestedFollowUps = aiResp.suggestedFollowUps
                )
                legalDao.insertMessage(MessageEntity.fromDomain(botMsg))
                legalDao.upsertSession(
                    session.copy(
                        title = updatedTitle,
                        topic = session.topic ?: topic,
                        lastMessagePreview = aiResp.answer.replace("\n", " ").take(120),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            is NetworkResult.Error -> {
                val errMsg = Message(
                    sessionId = sessionId,
                    text = result.message ?: "Failed to get response.",
                    isUser = false,
                    timestamp = System.currentTimeMillis(),
                    language = language,
                    isError = true
                )
                legalDao.insertMessage(MessageEntity.fromDomain(errMsg))
            }
            else -> Unit
        }
        return result
    }

    suspend fun toggleBookmark(messageId: String, currentlyBookmarked: Boolean) {
        legalDao.updateBookmark(messageId, !currentlyBookmarked)
    }

    suspend fun deleteSession(sessionId: String) {
        legalDao.deleteSession(sessionId)
    }

    suspend fun clearAllHistory() {
        legalDao.clearAllSessions()
    }
}
