package com.legal.aichatbot.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.legal.aichatbot.domain.model.AppSettings
import com.legal.aichatbot.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "legal_assistant_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val JURISDICTION = stringPreferencesKey("jurisdiction")
        val LANGUAGE = stringPreferencesKey("language")
        val VOICE_TTS_ENABLED = booleanPreferencesKey("voice_tts_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.appSettingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            jurisdiction = prefs[Keys.JURISDICTION] ?: "United States",
            language = prefs[Keys.LANGUAGE] ?: "en",
            voiceTtsEnabled = prefs[Keys.VOICE_TTS_ENABLED] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setJurisdiction(jurisdiction: String) {
        context.appSettingsDataStore.edit { it[Keys.JURISDICTION] = jurisdiction }
    }

    suspend fun setLanguage(language: String) {
        context.appSettingsDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setVoiceTtsEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.VOICE_TTS_ENABLED] = enabled }
    }
}
