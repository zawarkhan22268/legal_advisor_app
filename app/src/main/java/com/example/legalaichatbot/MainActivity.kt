package com.legal.aichatbot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.legal.aichatbot.presentation.navigation.NavGraph
import com.legal.aichatbot.presentation.settings.SettingsViewModel
import com.legal.aichatbot.ui.theme.LegalAIChatbotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as LegalAssistantApp).container

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository,
                    manageHistoryUseCase = appContainer.manageHistoryUseCase
                )
            )
            val settings by settingsViewModel.settings.collectAsState()

            LegalAIChatbotTheme(themeMode = settings.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph(
                        appContainer = appContainer,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }
}
