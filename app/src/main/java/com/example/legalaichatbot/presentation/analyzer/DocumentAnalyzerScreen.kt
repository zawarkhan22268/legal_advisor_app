package com.legal.aichatbot.presentation.analyzer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.legal.aichatbot.presentation.common.LegalDisclaimerBanner
import com.legal.aichatbot.presentation.common.MarkdownText
import com.legal.aichatbot.ui.theme.LocalLegalColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentAnalyzerScreen(
    viewModel: DocumentAnalyzerViewModel,
    onOpenTemplates: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isEnglish = uiState.settings.language == "en"

    var summaryExpanded by remember { mutableStateOf(true) }
    var obligationsExpanded by remember { mutableStateOf(true) }
    var risksExpanded by remember { mutableStateOf(true) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onFileSelected(uri)
        }
    }

    val launchPicker = {
        filePickerLauncher.launch(arrayOf("application/pdf", "image/*", "text/plain"))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEnglish) "Document Analyzer" else "دستاویز کا تجزیہ کار",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = uiState.settings.jurisdiction,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onOpenTemplates) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isEnglish) "Templates" else "ٹیمپلیٹس")
                    }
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
            item {
                LegalDisclaimerBanner(isEnglish = isEnglish)
            }

            // Upload / Selected File Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.selectedUri != null) Icons.Outlined.Task else Icons.Outlined.UploadFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        if (uiState.selectedFileName == null) {
                            Text(
                                text = if (isEnglish) "Upload a Legal Document" else "قانونی دستاویز اپ لوڈ کریں",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isEnglish)
                                    "Supports PDF contracts, scanned images, or .txt files. Gemini AI extracts a plain-language summary, key dates, and red flags."
                                else
                                    "PDF، تصاویر یا .txt فائلیں منتخب کریں۔",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = launchPicker,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isEnglish) "Choose File (PDF, Image, TXT)" else "فائل منتخب کریں")
                            }
                        } else {
                            Text(
                                text = uiState.selectedFileName ?: "",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = launchPicker,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !uiState.isAnalyzing
                                ) {
                                    Text(if (isEnglish) "Change" else "تبدیل")
                                }
                                Button(
                                    onClick = { viewModel.analyzeSelectedDocument() },
                                    modifier = Modifier.weight(1.4f),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !uiState.isAnalyzing
                                ) {
                                    if (uiState.isAnalyzing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (isEnglish) "Analyzing..." else "تجزیہ...")
                                    } else {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isEnglish) "Analyze with AI" else "تجزیہ کریں")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Error Card with Retry
            if (uiState.errorMessage != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = uiState.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = { viewModel.analyzeSelectedDocument() },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Analysis")
                            }
                        }
                    }
                }
            }

            // Expandable Analysis Result Cards
            val analysis = uiState.result
            if (analysis != null) {
                item {
                    ExpandableAnalysisCard(
                        title = if (isEnglish) "Plain-Language Summary" else "آسان خلاصہ",
                        icon = Icons.Outlined.Summarize,
                        badgeBg = MaterialTheme.colorScheme.primaryContainer,
                        badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        expanded = summaryExpanded,
                        onToggle = { summaryExpanded = !summaryExpanded },
                        onCopy = {
                            clipboard.setText(AnnotatedString(analysis.summary))
                            scope.launch { snackbarHostState.showSnackbar("Summary copied") }
                        }
                    ) {
                        MarkdownText(
                            markdown = analysis.summary,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                item {
                    val legalColors = LocalLegalColors.current
                    ExpandableAnalysisCard(
                        title = if (isEnglish) "Key Dates & Obligations" else "اہم تاریخیں اور ذمہ داریاں",
                        icon = Icons.AutoMirrored.Outlined.EventNote,
                        badgeBg = legalColors.warningContainer,
                        badgeTint = legalColors.warning,
                        expanded = obligationsExpanded,
                        onToggle = { obligationsExpanded = !obligationsExpanded },
                        onCopy = {
                            val text = analysis.keyDatesAndObligations.joinToString("\n") { "• $it" }
                            clipboard.setText(AnnotatedString(text))
                            scope.launch { snackbarHostState.showSnackbar("Obligations copied") }
                        }
                    ) {
                        BulletList(items = analysis.keyDatesAndObligations)
                    }
                }

                item {
                    ExpandableAnalysisCard(
                        title = if (isEnglish) "Potential Risks & Red Flags" else "ممکنہ خطرات",
                        icon = Icons.Outlined.WarningAmber,
                        badgeBg = MaterialTheme.colorScheme.errorContainer,
                        badgeTint = MaterialTheme.colorScheme.error,
                        expanded = risksExpanded,
                        onToggle = { risksExpanded = !risksExpanded },
                        onCopy = {
                            val text = analysis.risksAndRedFlags.joinToString("\n") { "• $it" }
                            clipboard.setText(AnnotatedString(text))
                            scope.launch { snackbarHostState.showSnackbar("Risks copied") }
                        }
                    ) {
                        BulletList(items = analysis.risksAndRedFlags)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableAnalysisCard(
    title: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCopy: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = "Copy section",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun BulletList(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { entry ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                MarkdownText(
                    markdown = entry,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
