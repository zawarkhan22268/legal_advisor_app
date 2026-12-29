package com.legal.aichatbot.data.model

data class Message(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sessionId: String = "",
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val language: String = "en",
    val isBookmarked: Boolean = false,
    val suggestedFollowUps: List<String> = emptyList(),
    val isError: Boolean = false
)
