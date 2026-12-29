package com.legal.aichatbot.data.repository

import com.legal.aichatbot.data.local.SettingsDataStore
import com.legal.aichatbot.domain.model.AppSettings
import com.legal.aichatbot.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

class SettingsRepository(
    private val settingsDataStore: SettingsDataStore
) {
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)

    suspend fun setJurisdiction(jurisdiction: String) = settingsDataStore.setJurisdiction(jurisdiction)

    suspend fun setLanguage(language: String) = settingsDataStore.setLanguage(language)

    suspend fun setVoiceTtsEnabled(enabled: Boolean) = settingsDataStore.setVoiceTtsEnabled(enabled)
}
