package com.legal.aichatbot.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.legal.aichatbot.data.model.Message
import com.legal.aichatbot.data.repository.SettingsRepository
import com.legal.aichatbot.domain.model.AppSettings
import com.legal.aichatbot.domain.model.LegalTopic
import com.legal.aichatbot.domain.usecase.ManageHistoryUseCase
import com.legal.aichatbot.domain.usecase.SendChatMessageUseCase
import com.legal.aichatbot.utils.NetworkResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiState(
    val sessionId: String = UUID.randomUUID().toString(),
    val sessionTitle: String = "New Consultation",
    val activeTopic: String? = null,
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val prefillText: String = "",
    val settings: AppSettings = AppSettings()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val sendChatMessageUseCase: SendChatMessageUseCase,
    private val manageHistoryUseCase: ManageHistoryUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _sessionId = MutableStateFlow(UUID.randomUUID().toString())
    private val _sessionTitle = MutableStateFlow("New Consultation")
    private val _activeTopic = MutableStateFlow<String?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _lastFailedPrompt = MutableStateFlow<String?>(null)
    private val _prefillText = MutableStateFlow("")

    private val messagesFlow: Flow<List<Message>> = _sessionId.flatMapLatest { id ->
        manageHistoryUseCase.observeMessages(id)
    }

    val uiState: StateFlow<ChatUiState> = combine(
        combine(_sessionId, _sessionTitle, _activeTopic, messagesFlow) { id, title, topic, msgs ->
            Quad(id, title, topic, msgs)
        },
        combine(_isLoading, _errorMessage, _lastFailedPrompt, _prefillText) { loading, err, failed, prefill ->
            Quad(loading, err, failed, prefill)
        },
        settingsRepository.settingsFlow
    ) { sessionPart, statusPart, settings ->
        ChatUiState(
            sessionId = sessionPart.a,
            sessionTitle = sessionPart.b,
            activeTopic = sessionPart.c,
            messages = sessionPart.d,
            isLoading = statusPart.a,
            errorMessage = statusPart.b,
            lastFailedPrompt = statusPart.c,
            prefillText = statusPart.d,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChatUiState()
    )

    fun startNewSession(topic: LegalTopic? = null, prefillPrompt: String? = null) {
        val newId = UUID.randomUUID().toString()
        val isEnglish = uiState.value.settings.language == "en"
        _sessionId.value = newId
        _activeTopic.value = topic?.let { if (isEnglish) it.titleEn else it.titleUr }
        _sessionTitle.value = topic?.let {
            if (isEnglish) "${it.titleEn} Law" else it.titleUr
        } ?: if (isEnglish) "New Consultation" else "نئی مشاورت"
        _errorMessage.value = null
        _lastFailedPrompt.value = null
        _prefillText.value = prefillPrompt ?: topic?.let {
            if (isEnglish) it.starterPromptEn else it.starterPromptUr
        }.orEmpty()
    }

    fun consumePrefill() {
        _prefillText.value = ""
    }

    fun loadExistingSession(sessionId: String) {
        viewModelScope.launch {
            val session = manageHistoryUseCase.getSessionById(sessionId)
            _sessionId.value = sessionId
            _sessionTitle.value = session?.title ?: "Consultation"
            _activeTopic.value = session?.topic
            _errorMessage.value = null
            _lastFailedPrompt.value = null
            _prefillText.value = ""
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isLoading.value) return

        viewModelScope.launch {
            val currentSettings = uiState.value.settings
            _isLoading.value = true
            _errorMessage.value = null
            _lastFailedPrompt.value = null
            _prefillText.value = ""

            if (_sessionTitle.value == "New Consultation" || _sessionTitle.value == "نئی مشاورت") {
                _sessionTitle.value = trimmed.take(45)
            }

            val result = sendChatMessageUseCase(
                sessionId = _sessionId.value,
                messageText = trimmed,
                language = currentSettings.language,
                jurisdiction = currentSettings.jurisdiction,
                topic = _activeTopic.value
            )

            _isLoading.value = false

            if (result is NetworkResult.Error) {
                _errorMessage.value = result.message ?: "Failed to reach Legal AI."
                _lastFailedPrompt.value = trimmed
            }
        }
    }

    fun retryLastMessage() {
        val prompt = _lastFailedPrompt.value ?: return
        sendMessage(prompt)
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun toggleBookmark(message: Message) {
        viewModelScope.launch {
            manageHistoryUseCase.toggleBookmark(message.id, message.isBookmarked)
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(
        private val sendChatMessageUseCase: SendChatMessageUseCase,
        private val manageHistoryUseCase: ManageHistoryUseCase,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChatViewModel(sendChatMessageUseCase, manageHistoryUseCase, settingsRepository) as T
        }
    }
}
