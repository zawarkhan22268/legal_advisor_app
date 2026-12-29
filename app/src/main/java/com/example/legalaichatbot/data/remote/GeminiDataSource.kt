package com.legal.aichatbot.data.remote

import android.graphics.Bitmap
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.legal.aichatbot.BuildConfig
import com.legal.aichatbot.data.model.Message
import com.legal.aichatbot.domain.model.ChatAiResponse
import com.legal.aichatbot.domain.model.DocumentAnalysisResult
import com.legal.aichatbot.utils.Constants
import com.legal.aichatbot.utils.NetworkResult

class GeminiDataSource {

    private val modelCandidates = listOf(
        Constants.GEMINI_MODEL,
        "gemini-2.0-flash",
        "gemini-1.5-flash"
    ).distinct()

    private fun createModel(modelName: String): GenerativeModel {
        return GenerativeModel(
            modelName = modelName,
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    private fun checkApiKey(): String? {
        val key = BuildConfig.GEMINI_API_KEY.trim()
        return if (key.isBlank() || key == "YOUR_API_KEY_HERE") {
            "Gemini API key is missing. Please set GEMINI_API_KEY in local.properties."
        } else null
    }

    private suspend fun <T> executeWithFallback(
        block: suspend (GenerativeModel) -> T
    ): NetworkResult<T> {
        checkApiKey()?.let { return NetworkResult.Error(it) }

        var lastError: Exception? = null
        for (modelName in modelCandidates) {
            try {
                val model = createModel(modelName)
                return NetworkResult.Success(block(model))
            } catch (e: Exception) {
                lastError = e
                val msg = e.message.orEmpty().lowercase()
                val shouldRetryOtherModel = msg.contains("not found") ||
                    msg.contains("404") ||
                    msg.contains("unsupported") ||
                    msg.contains("not supported")
                if (!shouldRetryOtherModel) {
                    break
                }
            }
        }
        return NetworkResult.Error(formatFriendlyError(lastError))
    }

    suspend fun sendChatMessage(
        message: String,
        conversationHistory: List<Message>,
        language: String,
        jurisdiction: String,
        topic: String? = null
    ): NetworkResult<ChatAiResponse> {
        return executeWithFallback { model ->
            val languageInstruction = if (language == "ur") {
                "Respond clearly in Urdu (اردو)."
            } else {
                "Respond clearly in English."
            }
            val topicContext = if (!topic.isNullOrBlank()) {
                "The user's question is scoped to the legal area: $topic."
            } else ""

            val systemInstructions = """
                You are a Senior Legal AI Assistant helping everyday users understand legal concepts clearly.
                Jurisdiction: $jurisdiction. Tailor your legal information, terminology, and general statutory context to $jurisdiction law whenever relevant.
                $topicContext
                $languageInstruction

                Formatting rules:
                - Use clean Markdown: short headings (##), **bold** for key terms, and bullet points (-) for steps or rights.
                - Keep answers practical, structured, and easy to scan on mobile.
                - Always remember this is general legal information, not formal legal advice.

                At the very end of your response, include exactly 3 concise, relevant follow-up questions the user might ask next, formatted STRICTLY as:
                FOLLOW_UPS:
                - <Question 1>
                - <Question 2>
                - <Question 3>
            """.trimIndent()

            val recentHistory = conversationHistory
                .filter { !it.isError }
                .takeLast(12)

            val chat = model.startChat(
                history = recentHistory.map { msg ->
                    content(if (msg.isUser) "user" else "model") {
                        text(msg.text)
                    }
                }
            )

            val response = chat.sendMessage("$systemInstructions\n\nUser question: $message")
            val rawText = response.text?.trim().orEmpty()
            if (rawText.isBlank()) {
                throw IllegalStateException("Empty response received from Gemini.")
            }
            parseChatResponse(rawText)
        }
    }

    suspend fun analyzeDocument(
        fileName: String,
        extractedText: String?,
        bitmaps: List<Bitmap>,
        language: String,
        jurisdiction: String
    ): NetworkResult<DocumentAnalysisResult> {
        return executeWithFallback { model ->
            val languageInstruction = if (language == "ur") "Respond in Urdu (اردو)." else "Respond in English."
            val prompt = """
                You are a Legal Document Analyzer specializing in $jurisdiction law.
                Analyze the provided document ("$fileName") carefully. $languageInstruction

                Return your analysis using EXACTLY these three section headers so the app can parse them into structured cards:

                [SUMMARY]
                Provide a clear, plain-language summary of what this document is, the parties involved, and its core purpose (3-5 sentences).

                [KEY_DATES_OBLIGATIONS]
                - List each key date, deadline, renewal term, payment obligation, or party duty as a separate bullet starting with "- ".

                [RISKS_RED_FLAGS]
                - List each potential legal risk, one-sided clause, missing protection, penalty, or red flag to watch out for as a separate bullet starting with "- ".
            """.trimIndent()

            val inputContent = content {
                bitmaps.take(4).forEach { bmp ->
                    image(bmp)
                }
                if (!extractedText.isNullOrBlank()) {
                    text("$prompt\n\nDocument text:\n${extractedText.take(24000)}")
                } else {
                    text(prompt)
                }
            }

            val response = model.generateContent(inputContent)
            val raw = response.text?.trim().orEmpty()
            if (raw.isBlank()) {
                throw IllegalStateException("Could not extract analysis from the document.")
            }
            parseDocumentAnalysis(fileName, raw)
        }
    }

    suspend fun generateLegalDocument(
        templateTitle: String,
        fields: Map<String, String>,
        language: String,
        jurisdiction: String
    ): NetworkResult<String> {
        return executeWithFallback { model ->
            val languageInstruction = if (language == "ur") "Draft the document in Urdu (اردو)." else "Draft the document in English."
            val fieldSummary = fields.entries.joinToString("\n") { (k, v) -> "- $k: $v" }

            val prompt = """
                You are a Legal Drafting Assistant. Draft a well-structured, professional, ready-to-review "$templateTitle" tailored to $jurisdiction law.
                $languageInstruction

                Use the user-provided details:
                $fieldSummary

                Requirements:
                - Include standard protective clauses appropriate for a $templateTitle in $jurisdiction (e.g., governing law, severability, entire agreement, signatures block).
                - Use clear numbered sections and clean formatting.
                - Mark any optional placeholders in [BRACKETS] if additional details are needed before signing.
                - Do NOT include conversational preamble; output the document draft directly.
            """.trimIndent()

            val response = model.generateContent(prompt)
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) throw IllegalStateException("No draft generated.")
            text
        }
    }

    private fun parseChatResponse(raw: String): ChatAiResponse {
        val marker = "FOLLOW_UPS:"
        val idx = raw.indexOf(marker, ignoreCase = true)
        if (idx == -1) {
            return ChatAiResponse(answer = raw, suggestedFollowUps = emptyList())
        }
        val mainAnswer = raw.substring(0, idx).trim()
        val followUpBlock = raw.substring(idx + marker.length).trim()
        val followUps = followUpBlock.lines()
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.length > 4 }
            .take(3)
        return ChatAiResponse(answer = mainAnswer, suggestedFollowUps = followUps)
    }

    private fun parseDocumentAnalysis(fileName: String, raw: String): DocumentAnalysisResult {
        val summary = extractSection(raw, "[SUMMARY]", listOf("[KEY_DATES_OBLIGATIONS]", "[RISKS_RED_FLAGS]"))
            .ifBlank { raw }
        val obligationsBlock = extractSection(raw, "[KEY_DATES_OBLIGATIONS]", listOf("[RISKS_RED_FLAGS]"))
        val risksBlock = extractSection(raw, "[RISKS_RED_FLAGS]", emptyList())

        val obligations = parseBullets(obligationsBlock)
        val risks = parseBullets(risksBlock)

        return DocumentAnalysisResult(
            fileName = fileName,
            summary = summary,
            keyDatesAndObligations = obligations.ifEmpty { listOf("No specific dates or formal obligations were explicitly detected.") },
            risksAndRedFlags = risks.ifEmpty { listOf("No major red flags detected. Still review carefully with a qualified attorney before signing.") }
        )
    }

    private fun extractSection(raw: String, startTag: String, endTags: List<String>): String {
        val startIdx = raw.indexOf(startTag, ignoreCase = true)
        if (startIdx == -1) return ""
        val contentStart = startIdx + startTag.length
        val endIdx = endTags
            .mapNotNull { tag -> raw.indexOf(tag, startIndex = contentStart, ignoreCase = true).takeIf { it != -1 } }
            .minOrNull() ?: raw.length
        return raw.substring(contentStart, endIdx).trim()
    }

    private fun parseBullets(block: String): List<String> {
        return block.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { it.removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.isNotBlank() }
    }

    private fun formatFriendlyError(e: Exception?): String {
        val msg = e?.message.orEmpty()
        return when {
            msg.contains("API_KEY", ignoreCase = true) || msg.contains("403") || msg.contains("401") ->
                "Invalid or unauthorized Gemini API key. Check GEMINI_API_KEY in local.properties."
            msg.contains("Unable to resolve host", ignoreCase = true) || msg.contains("timeout", ignoreCase = true) ->
                "Network error. Please check your internet connection and tap Retry."
            msg.contains("quota", ignoreCase = true) || msg.contains("429") ->
                "API rate limit reached. Please wait a moment and try again."
            msg.isNotBlank() -> msg
            else -> "Something went wrong while contacting Legal AI. Please try again."
        }
    }
}
