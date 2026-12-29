package com.legal.aichatbot.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.legal.aichatbot.data.model.Message

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val topic: String? = null,
    val lastMessagePreview: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"]), Index(value = ["isBookmarked"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long,
    val language: String = "en",
    val isBookmarked: Boolean = false,
    val followUpsRaw: String = "",
    val isError: Boolean = false
) {
    fun toDomain(): Message = Message(
        id = id,
        sessionId = sessionId,
        text = text,
        isUser = isUser,
        timestamp = timestamp,
        language = language,
        isBookmarked = isBookmarked,
        suggestedFollowUps = if (followUpsRaw.isBlank()) emptyList()
        else followUpsRaw.split(FOLLOW_UP_DELIMITER).filter { it.isNotBlank() },
        isError = isError
    )

    companion object {
        const val FOLLOW_UP_DELIMITER = "|||"

        fun fromDomain(message: Message): MessageEntity = MessageEntity(
            id = message.id,
            sessionId = message.sessionId,
            text = message.text,
            isUser = message.isUser,
            timestamp = message.timestamp,
            language = message.language,
            isBookmarked = message.isBookmarked,
            followUpsRaw = message.suggestedFollowUps.joinToString(FOLLOW_UP_DELIMITER),
            isError = message.isError
        )
    }
}
