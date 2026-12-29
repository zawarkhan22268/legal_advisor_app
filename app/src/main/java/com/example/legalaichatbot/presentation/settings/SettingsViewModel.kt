package com.legal.aichatbot.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.legal.aichatbot.data.repository.SettingsRepository
import com.legal.aichatbot.domain.model.AppSettings
import com.legal.aichatbot.domain.model.ThemeMode
import com.legal.aichatbot.domain.usecase.ManageHistoryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val manageHistoryUseCase: ManageHistoryUseCase
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun toggleQuickTheme() {
        val next = when (settings.value.themeMode) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setJurisdiction(jurisdiction: String) {
        viewModelScope.launch { settingsRepository.setJurisdiction(jurisdiction) }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch { settingsRepository.setLanguage(language) }
    }

    fun setVoiceTtsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setVoiceTtsEnabled(enabled) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { manageHistoryUseCase.clearAllHistory() }
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val manageHistoryUseCase: ManageHistoryUseCase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepository, manageHistoryUseCase) as T
        }
    }
}
