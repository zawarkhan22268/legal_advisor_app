package com.legal.aichatbot.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.legal.aichatbot.domain.model.LegalCatalog
import com.legal.aichatbot.domain.model.ThemeMode
import com.legal.aichatbot.presentation.common.ConfirmActionDialog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    userEmail: String?,
    onLogout: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isEnglish = settings.language == "en"

    var showJurisdictionDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEnglish) "Settings & Jurisdiction" else "ترتیبات اور دائرہ اختیار",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Legal Jurisdiction
            item {
                SettingsSectionCard(title = if (isEnglish) "Legal Jurisdiction" else "قانونی دائرہ اختیار") {
                    SettingsRow(
                        icon = Icons.Outlined.Public,
                        title = if (isEnglish) "Country / Jurisdiction" else "ملک / دائرہ اختیار",
                        subtitle = settings.jurisdiction,
                        onClick = { showJurisdictionDialog = true }
                    )
                    Text(
                        text = if (isEnglish)
                            "Passed into Gemini AI instructions so legal explanations and generated templates reflect your local legal system."
                        else
                            "یہ انتخاب Gemini AI کو مقامی قوانین کے مطابق رہنمائی فراہم کرنے میں مدد دیتا ہے۔",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            // 2. Appearance (Light / Dark / System)
            item {
                SettingsSectionCard(title = if (isEnglish) "Appearance" else "ظاہری شکل") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = {
                                    Text(
                                        text = if (isEnglish) mode.labelEn.substringBefore(" ") else mode.labelUr,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                                            ThemeMode.SYSTEM -> Icons.Outlined.Brightness6
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            // 3. Language & Voice
            item {
                SettingsSectionCard(title = if (isEnglish) "Language & Voice" else "زبان اور آواز") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.language == "en",
                            onClick = { viewModel.setLanguage("en") },
                            label = { Text("English") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        FilterChip(
                            selected = settings.language == "ur",
                            onClick = { viewModel.setLanguage("ur") },
                            label = { Text("اردو (Urdu)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (isEnglish) "Voice / Text-to-Speech" else "آواز / ٹیکسٹ ٹو اسپیچ",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEnglish) "Allow reading AI legal answers aloud" else "جوابات بلند آواز میں سنیں",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.voiceTtsEnabled,
                            onCheckedChange = viewModel::setVoiceTtsEnabled
                        )
                    }
                }
            }

            // 4. Data & Account
            item {
                SettingsSectionCard(title = if (isEnglish) "Data & Account" else "ڈیٹا اور اکاؤنٹ") {
                    SettingsRow(
                        icon = Icons.Outlined.DeleteSweep,
                        title = if (isEnglish) "Clear Chat History" else "چیٹ کی تاریخ صاف کریں",
                        subtitle = if (isEnglish) "Remove all local chats and bookmarks" else "تمام محفوظ شدہ چیٹس حذف کریں",
                        isDestructive = true,
                        onClick = { showClearHistoryDialog = true }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (!userEmail.isNullOrBlank()) {
                        SettingsRow(
                            icon = Icons.AutoMirrored.Filled.Logout,
                            title = if (isEnglish) "Sign Out" else "لاگ آؤٹ",
                            subtitle = userEmail,
                            onClick = { showLogoutDialog = true }
                        )
                    } else {
                        SettingsRow(
                            icon = Icons.Outlined.PersonOutline,
                            title = if (isEnglish) "Sign In / Register" else "لاگ ان / رجسٹر کریں",
                            subtitle = if (isEnglish) "Currently using Guest Mode" else "مہمان موڈ فعال ہے",
                            onClick = onNavigateToLogin
                        )
                    }
                }
            }

            // 5. About & Disclaimer
            item {
                SettingsSectionCard(title = if (isEnglish) "About & Legal Disclaimer" else "تعارف اور قانونی انتباہ") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Legal AI Assistant v1.0",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Powered by Google Gemini AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isEnglish)
                            "Disclaimer: All responses, document analyses, and generated templates are for informational purposes only and do not constitute formal legal advice or create an attorney-client relationship. Always consult a qualified, licensed attorney in your jurisdiction for specific legal matters."
                        else
                            "انتباہ: تمام جوابات اور دستاویزات صرف معلوماتی مقاصد کے لیے ہیں اور باقاعدہ قانونی مشورہ نہیں ہیں۔ مخصوص قانونی معاملات کے لیے ہمیشہ کسی مستند وکیل سے مشورہ کریں۔",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Jurisdiction Picker Dialog
    if (showJurisdictionDialog) {
        AlertDialog(
            onDismissRequest = { showJurisdictionDialog = false },
            icon = { Icon(Icons.Outlined.Public, contentDescription = null) },
            title = { Text("Select Jurisdiction") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    LegalCatalog.jurisdictions.forEach { country ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.setJurisdiction(country)
                                    showJurisdictionDialog = false
                                    scope.launch { snackbarHostState.showSnackbar("Jurisdiction set to $country") }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.jurisdiction == country,
                                onClick = {
                                    viewModel.setJurisdiction(country)
                                    showJurisdictionDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = country,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showJurisdictionDialog = false }) {
                    Text("Close")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showClearHistoryDialog) {
        ConfirmActionDialog(
            title = "Clear All History?",
            message = "This will permanently delete all saved consultations and bookmarked AI answers on this device.",
            confirmLabel = "Clear All",
            icon = Icons.Outlined.DeleteSweep,
            isDestructive = true,
            onConfirm = {
                viewModel.clearAllHistory()
                showClearHistoryDialog = false
                scope.launch { snackbarHostState.showSnackbar("All chat history cleared") }
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Sign Out?",
            message = "You can sign back in anytime. Local chat history on this device will remain available.",
            confirmLabel = "Sign Out",
            icon = Icons.AutoMirrored.Filled.Logout,
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
