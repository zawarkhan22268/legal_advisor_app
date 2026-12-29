package com.legal.aichatbot.di

import android.content.Context
import com.legal.aichatbot.data.local.SettingsDataStore
import com.legal.aichatbot.data.local.db.LegalAssistantDatabase
import com.legal.aichatbot.data.remote.GeminiDataSource
import com.legal.aichatbot.data.repository.AuthRepository
import com.legal.aichatbot.data.repository.ChatRepository
import com.legal.aichatbot.data.repository.DocumentRepository
import com.legal.aichatbot.data.repository.SettingsRepository
import com.legal.aichatbot.domain.usecase.AnalyzeDocumentUseCase
import com.legal.aichatbot.domain.usecase.GenerateTemplateDocumentUseCase
import com.legal.aichatbot.domain.usecase.ManageHistoryUseCase
import com.legal.aichatbot.domain.usecase.SendChatMessageUseCase

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: LegalAssistantDatabase by lazy {
        LegalAssistantDatabase.getInstance(appContext)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val geminiDataSource: GeminiDataSource by lazy {
        GeminiDataSource()
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository()
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(settingsDataStore)
    }

    val chatRepository: ChatRepository by lazy {
        ChatRepository(geminiDataSource, database.legalDao())
    }

    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(appContext, geminiDataSource)
    }

    val sendChatMessageUseCase: SendChatMessageUseCase by lazy {
        SendChatMessageUseCase(chatRepository)
    }

    val analyzeDocumentUseCase: AnalyzeDocumentUseCase by lazy {
        AnalyzeDocumentUseCase(documentRepository)
    }

    val generateTemplateDocumentUseCase: GenerateTemplateDocumentUseCase by lazy {
        GenerateTemplateDocumentUseCase(documentRepository)
    }

    val manageHistoryUseCase: ManageHistoryUseCase by lazy {
        ManageHistoryUseCase(chatRepository)
    }
}
