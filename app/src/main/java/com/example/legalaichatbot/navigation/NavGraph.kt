package com.legal.aichatbot.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.legalaichatbot.presentation.auth.RegisterScreen
import com.legal.aichatbot.di.AppContainer
import com.legal.aichatbot.presentation.analyzer.DocumentAnalyzerScreen
import com.legal.aichatbot.presentation.analyzer.DocumentAnalyzerViewModel
import com.legal.aichatbot.presentation.auth.AuthViewModel
import com.legal.aichatbot.presentation.auth.LoginScreen
import com.legal.aichatbot.presentation.chat.ChatScreen
import com.legal.aichatbot.presentation.chat.ChatViewModel
import com.legal.aichatbot.presentation.glossary.GlossaryScreen
import com.legal.aichatbot.presentation.history.HistoryScreen
import com.legal.aichatbot.presentation.history.HistoryViewModel
import com.legal.aichatbot.presentation.home.HomeScreen
import com.legal.aichatbot.presentation.settings.SettingsScreen
import com.legal.aichatbot.presentation.settings.SettingsViewModel
import com.legal.aichatbot.presentation.templates.TemplatesScreen
import com.legal.aichatbot.presentation.templates.TemplatesViewModel

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data object Chat : Screen("chat")
    data object Analyze : Screen("analyze")
    data object History : Screen("history")
    data object Settings : Screen("settings")
    data object Templates : Screen("templates")
    data object Glossary : Screen("glossary")
}

private data class BottomNavItem(
    val screen: Screen,
    val labelEn: String,
    val labelUr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(Screen.Home, "Home", "ہوم", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Screen.Chat, "Chat", "چیٹ", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    BottomNavItem(Screen.Analyze, "Analyze", "تجزیہ", Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
    BottomNavItem(Screen.History, "History", "تاریخ", Icons.Filled.History, Icons.Outlined.History),
    BottomNavItem(Screen.Settings, "Settings", "ترتیبات", Icons.Filled.Settings, Icons.Outlined.Settings)
)

private val bottomBarRoutes = setOf(
    Screen.Home.route,
    Screen.Chat.route,
    Screen.Analyze.route,
    Screen.History.route,
    Screen.Settings.route
)

@Composable
fun NavGraph(
    appContainer: AppContainer,
    settingsViewModel: SettingsViewModel,
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = viewModel()
) {
    val settings by settingsViewModel.settings.collectAsState()
    val isEnglish = settings.language == "en"

    val chatViewModel: ChatViewModel = viewModel(
        factory = ChatViewModel.Factory(
            sendChatMessageUseCase = appContainer.sendChatMessageUseCase,
            manageHistoryUseCase = appContainer.manageHistoryUseCase,
            settingsRepository = appContainer.settingsRepository
        )
    )
    val analyzerViewModel: DocumentAnalyzerViewModel = viewModel(
        factory = DocumentAnalyzerViewModel.Factory(
            analyzeDocumentUseCase = appContainer.analyzeDocumentUseCase,
            settingsRepository = appContainer.settingsRepository
        )
    )
    val templatesViewModel: TemplatesViewModel = viewModel(
        factory = TemplatesViewModel.Factory(
            generateTemplateDocumentUseCase = appContainer.generateTemplateDocumentUseCase,
            settingsRepository = appContainer.settingsRepository
        )
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.Factory(
            manageHistoryUseCase = appContainer.manageHistoryUseCase
        )
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomBarRoutes

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = NavigationBarDefaults.Elevation
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentRoute == item.screen.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(item.screen.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.labelEn
                                )
                            },
                            label = {
                                Text(
                                    text = if (isEnglish) item.labelEn else item.labelUr,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onNavigateToRegister = {
                        navController.navigate(Screen.Register.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onLoginSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onContinueAsGuest = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }

            composable(Screen.Register.route) {
                RegisterScreen(
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                    },
                    onRegisterSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    settings = settings,
                    userDisplayName = authViewModel.currentUserDisplayName,
                    manageHistoryUseCase = appContainer.manageHistoryUseCase,
                    onAskLegalAi = {
                        chatViewModel.startNewSession()
                        navigateToTab(Screen.Chat.route)
                    },
                    onAnalyzeDocument = { navigateToTab(Screen.Analyze.route) },
                    onDraftDocument = { navController.navigate(Screen.Templates.route) },
                    onOpenGlossary = { navController.navigate(Screen.Glossary.route) },
                    onSelectTopic = { topic ->
                        chatViewModel.startNewSession(topic = topic)
                        navigateToTab(Screen.Chat.route)
                    },
                    onOpenSession = { sessionId ->
                        chatViewModel.loadExistingSession(sessionId)
                        navigateToTab(Screen.Chat.route)
                    },
                    onSeeAllHistory = { navigateToTab(Screen.History.route) },
                    onToggleTheme = { settingsViewModel.toggleQuickTheme() },
                    onOpenJurisdiction = { navigateToTab(Screen.Settings.route) }
                )
            }

            composable(Screen.Chat.route) {
                ChatScreen(chatViewModel = chatViewModel)
            }

            composable(Screen.Analyze.route) {
                DocumentAnalyzerScreen(
                    viewModel = analyzerViewModel,
                    onOpenTemplates = { navController.navigate(Screen.Templates.route) }
                )
            }

            composable(Screen.History.route) {
                HistoryScreen(
                    viewModel = historyViewModel,
                    isEnglish = isEnglish,
                    onOpenSession = { sessionId ->
                        chatViewModel.loadExistingSession(sessionId)
                        navigateToTab(Screen.Chat.route)
                    },
                    onStartNewChat = {
                        chatViewModel.startNewSession()
                        navigateToTab(Screen.Chat.route)
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    userEmail = authViewModel.currentUserEmail,
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route)
                    }
                )
            }

            composable(Screen.Templates.route) {
                TemplatesScreen(
                    viewModel = templatesViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Glossary.route) {
                GlossaryScreen(
                    onBack = { navController.popBackStack() },
                    onAskAboutTerm = { prompt ->
                        chatViewModel.startNewSession(prefillPrompt = prompt)
                        navController.popBackStack()
                        navigateToTab(Screen.Chat.route)
                    }
                )
            }
        }
    }
}
