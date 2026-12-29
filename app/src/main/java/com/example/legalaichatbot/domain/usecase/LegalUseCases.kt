package com.legal.aichatbot.domain.usecase

import android.net.Uri
import com.legal.aichatbot.data.local.db.ChatSessionEntity
import com.legal.aichatbot.data.model.Message
import com.legal.aichatbot.data.repository.ChatRepository
import com.legal.aichatbot.data.repository.DocumentRepository
import com.legal.aichatbot.domain.model.ChatAiResponse
import com.legal.aichatbot.domain.model.DocumentAnalysisResult
import com.legal.aichatbot.utils.NetworkResult
import kotlinx.coroutines.flow.Flow

class SendChatMessageUseCase(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(
        sessionId: String,
        messageText: String,
        language: String,
        jurisdiction: String,
        topic: String? = null
    ): NetworkResult<ChatAiResponse> {
        return chatRepository.sendMessage(
            sessionId = sessionId,
            messageText = messageText,
            language = language,
            jurisdiction = jurisdiction,
            topic = topic
        )
    }
}

class AnalyzeDocumentUseCase(
    private val documentRepository: DocumentRepository
) {
    suspend operator fun invoke(
        uri: Uri,
        language: String,
        jurisdiction: String
    ): NetworkResult<DocumentAnalysisResult> {
        return documentRepository.analyzeDocumentUri(uri, language, jurisdiction)
    }

    fun getFileDisplayName(uri: Uri): String = documentRepository.getFileDisplayName(uri)
}

class GenerateTemplateDocumentUseCase(
    private val documentRepository: DocumentRepository
) {
    suspend operator fun invoke(
        templateTitle: String,
        fields: Map<String, String>,
        language: String,
        jurisdiction: String
    ): NetworkResult<String> {
        return documentRepository.generateTemplateDocument(
            templateTitle = templateTitle,
            fields = fields,
            language = language,
            jurisdiction = jurisdiction
        )
    }
}

class ManageHistoryUseCase(
    private val chatRepository: ChatRepository
) {
    fun observeAllSessions(): Flow<List<ChatSessionEntity>> = chatRepository.observeAllSessions()
    fun observeRecentSessions(limit: Int = 3): Flow<List<ChatSessionEntity>> = chatRepository.observeRecentSessions(limit)
    fun observeMessages(sessionId: String): Flow<List<Message>> = chatRepository.observeMessages(sessionId)
    fun observeBookmarkedMessages(): Flow<List<Message>> = chatRepository.observeBookmarkedMessages()
    suspend fun getSessionById(sessionId: String): ChatSessionEntity? = chatRepository.getSessionById(sessionId)
    suspend fun createSession(title: String, topic: String? = null): ChatSessionEntity =
        chatRepository.createSession(title, topic)
    suspend fun toggleBookmark(messageId: String, currentlyBookmarked: Boolean) =
        chatRepository.toggleBookmark(messageId, currentlyBookmarked)
    suspend fun deleteSession(sessionId: String) = chatRepository.deleteSession(sessionId)
    suspend fun clearAllHistory() = chatRepository.clearAllHistory()
}
