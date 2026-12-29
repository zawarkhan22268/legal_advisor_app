package com.legal.aichatbot.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.legal.aichatbot.data.local.db.ChatSessionEntity
import com.legal.aichatbot.data.model.Message
import com.legal.aichatbot.domain.usecase.ManageHistoryUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HistoryUiState(
    val searchQuery: String = "",
    val selectedTab: Int = 0, // 0 = All Chats, 1 = Bookmarked
    val sessions: List<ChatSessionEntity> = emptyList(),
    val bookmarkedMessages: List<Message> = emptyList()
)

class HistoryViewModel(
    private val manageHistoryUseCase: ManageHistoryUseCase
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedTab = MutableStateFlow(0)

    val uiState: StateFlow<HistoryUiState> = combine(
        _searchQuery,
        _selectedTab,
        manageHistoryUseCase.observeAllSessions(),
        manageHistoryUseCase.observeBookmarkedMessages()
    ) { query, tab, allSessions, allBookmarks ->
        val trimmed = query.trim()
        val filteredSessions = if (trimmed.isBlank()) {
            allSessions
        } else {
            allSessions.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.lastMessagePreview.contains(trimmed, ignoreCase = true) ||
                    (it.topic?.contains(trimmed, ignoreCase = true) == true)
            }
        }
        val filteredBookmarks = if (trimmed.isBlank()) {
            allBookmarks
        } else {
            allBookmarks.filter { it.text.contains(trimmed, ignoreCase = true) }
        }
        HistoryUiState(
            searchQuery = query,
            selectedTab = tab,
            sessions = filteredSessions,
            bookmarkedMessages = filteredBookmarks
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onTabSelected(index: Int) {
        _selectedTab.value = index
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            manageHistoryUseCase.deleteSession(sessionId)
        }
    }

    fun removeBookmark(message: Message) {
        viewModelScope.launch {
            manageHistoryUseCase.toggleBookmark(message.id, currentlyBookmarked = true)
        }
    }

    class Factory(
        private val manageHistoryUseCase: ManageHistoryUseCase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(manageHistoryUseCase) as T
        }
    }
}
