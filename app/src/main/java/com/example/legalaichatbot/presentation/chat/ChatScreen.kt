package com.legal.aichatbot.presentation.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.legal.aichatbot.R
import com.legal.aichatbot.domain.model.LegalTopic
import com.legal.aichatbot.presentation.chat.components.ChatInput
import com.legal.aichatbot.presentation.chat.components.MessageBubble
import com.legal.aichatbot.presentation.common.LegalDisclaimerBanner
import com.legal.aichatbot.utils.VoiceManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chatViewModel: ChatViewModel
) {
    val uiState by chatViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val isEnglish = uiState.settings.language == "en"
    var inputText by remember { mutableStateOf("") }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var lastMessageWasVoice by remember { mutableStateOf(false) }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    var ttsManager by remember { mutableStateOf<VoiceManager?>(null) }

    // Apply prefill prompt when coming from a topic chip or glossary
    LaunchedEffect(uiState.prefillText) {
        if (uiState.prefillText.isNotBlank()) {
            inputText = uiState.prefillText
            chatViewModel.consumePrefill()
        }
    }

    DisposableEffect(Unit) {
        ttsManager = VoiceManager(
            context = context,
            onResult = {},
            onError = {}
        ).apply {
            setLanguage(uiState.settings.language)
        }
        onDispose {
            ttsManager?.cleanup()
        }
    }

    LaunchedEffect(uiState.settings.language) {
        ttsManager?.setLanguage(uiState.settings.language)
    }

    LaunchedEffect(uiState.messages.size, uiState.isLoading) {
        val total = uiState.messages.size + if (uiState.isLoading) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
        val last = uiState.messages.lastOrNull()
        if (last != null && !last.isUser && !last.isError && lastMessageWasVoice && uiState.settings.voiceTtsEnabled) {
            speakingMessageId = last.id
            ttsManager?.speak(last.text)
            lastMessageWasVoice = false
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.sessionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(uiState.settings.jurisdiction)
                                if (!uiState.activeTopic.isNullOrBlank()) {
                                    append(" • ")
                                    append(uiState.activeTopic)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showTopicDialog = true }) {
                        Icon(
                            Icons.Outlined.Topic,
                            contentDescription = if (isEnglish) "Topics" else "موضوعات"
                        )
                    }
                    IconButton(onClick = { showLanguageDialog = true }) {
                        Icon(
                            Icons.Outlined.Language,
                            contentDescription = if (isEnglish) "Language" else "زبان"
                        )
                    }
                    IconButton(onClick = {
                        ttsManager?.stopSpeaking()
                        speakingMessageId = null
                        chatViewModel.startNewSession()
                    }) {
                        Icon(
                            Icons.Outlined.AddComment,
                            contentDescription = if (isEnglish) "New Chat" else "نئی چیٹ"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            ChatInput(
                textValue = inputText,
                onTextChange = { inputText = it },
                onSendMessage = { msg, isVoice ->
                    lastMessageWasVoice = isVoice
                    chatViewModel.sendMessage(msg)
                },
                isLoading = uiState.isLoading,
                isEnglish = isEnglish,
                currentLanguage = uiState.settings.language
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            LegalDisclaimerBanner(
                isEnglish = isEnglish,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            if (uiState.messages.isEmpty() && !uiState.isLoading) {
                ChatEmptyState(
                    isEnglish = isEnglish,
                    jurisdiction = uiState.settings.jurisdiction,
                    onSuggestionClick = { chatViewModel.sendMessage(it) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        MessageBubble(
                            message = msg,
                            isSpeaking = speakingMessageId == msg.id,
                            ttsEnabled = uiState.settings.voiceTtsEnabled,
                            onCopy = {
                                clipboard.setText(AnnotatedString(msg.text))
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (isEnglish) "Copied to clipboard" else "کلپ بورڈ پر کاپی ہو گیا"
                                    )
                                }
                            },
                            onToggleBookmark = {
                                chatViewModel.toggleBookmark(msg)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (!msg.isBookmarked)
                                            (if (isEnglish) "Saved to Bookmarks" else "بک مارکس میں محفوظ ہو گیا")
                                        else
                                            (if (isEnglish) "Removed from Bookmarks" else "بک مارک ہٹا دیا گیا")
                                    )
                                }
                            },
                            onToggleSpeak = {
                                if (speakingMessageId == msg.id) {
                                    ttsManager?.stopSpeaking()
                                    speakingMessageId = null
                                } else {
                                    speakingMessageId = msg.id
                                    ttsManager?.speak(msg.text)
                                }
                            },
                            onRetry = if (msg.isError) {
                                { chatViewModel.retryLastMessage() }
                            } else null
                        )
                    }

                    // Suggested follow-up chips under the latest AI message
                    val lastMsg = uiState.messages.lastOrNull()
                    if (!uiState.isLoading && lastMsg != null && !lastMsg.isUser && lastMsg.suggestedFollowUps.isNotEmpty()) {
                        item(key = "follow_ups_${lastMsg.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Suggested follow-ups" else "تجویز کردہ سوالات",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    items(lastMsg.suggestedFollowUps) { suggestion ->
                                        SuggestionChip(
                                            onClick = { chatViewModel.sendMessage(suggestion) },
                                            label = {
                                                Text(
                                                    text = suggestion,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 2
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                labelColor = MaterialTheme.colorScheme.primary
                                            ),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.isLoading) {
                        item(key = "typing_indicator") {
                            TypingIndicatorBubble(isEnglish = isEnglish)
                        }
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            icon = { Icon(Icons.Outlined.Language, contentDescription = null) },
            title = { Text(if (isEnglish) "Response Language" else "زبان منتخب کریں") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LanguageOptionButton(
                        label = "English",
                        selected = uiState.settings.language == "en",
                        onClick = {
                            chatViewModel.setLanguage("en")
                            showLanguageDialog = false
                        }
                    )
                    LanguageOptionButton(
                        label = "اردو (Urdu)",
                        selected = uiState.settings.language == "ur",
                        onClick = {
                            chatViewModel.setLanguage("ur")
                            showLanguageDialog = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(if (isEnglish) "Close" else "بند کریں")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showTopicDialog) {
        AlertDialog(
            onDismissRequest = { showTopicDialog = false },
            icon = { Icon(Icons.Outlined.Topic, contentDescription = null) },
            title = { Text(if (isEnglish) "Scope by Legal Topic" else "قانونی موضوع منتخب کریں") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegalTopic.entries.forEach { topic ->
                        OutlinedButton(
                            onClick = {
                                chatViewModel.startNewSession(topic = topic)
                                showTopicDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isEnglish) topic.titleEn else topic.titleUr)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTopicDialog = false }) {
                    Text(if (isEnglish) "Close" else "بند کریں")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun LanguageOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(label)
        }
    }
}

@Composable
private fun ChatEmptyState(
    isEnglish: Boolean,
    jurisdiction: String,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = if (isEnglish) listOf(
        "What should I check before signing an employment contract?",
        "What are my rights as a tenant if my landlord keeps my deposit?",
        "How do I draft a strong Non-Disclosure Agreement?"
    ) else listOf(
        "ملازمت کا معاہدہ سائن کرنے سے پہلے کن باتوں کا خیال رکھنا چاہیے؟",
        "کرایہ دار کے بنیادی قانونی حقوق کیا ہیں؟",
        "معاہدے کی خلاف ورزی کی صورت میں کیا کارروائی کی جا سکتی ہے؟"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "Legal AI Logo",
            modifier = Modifier.size(84.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isEnglish) "Legal AI Assistant" else "قانونی AI معاون",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isEnglish)
                "Tailored for $jurisdiction law. Type a question or tap the mic to speak."
            else
                "$jurisdiction کے قانون کے مطابق رہنمائی۔ سوال لکھیں یا مائیک استعمال کریں۔",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (isEnglish) "Try asking" else "یہ پوچھ کر دیکھیں",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { prompt ->
                Surface(
                    onClick = { onSuggestionClick(prompt) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble(isEnglish: Boolean) {
    val transition = rememberInfiniteTransition(label = "typing")
    val alpha1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "d1"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, delayMillis = 150), RepeatMode.Reverse),
        label = "d2"
    )
    val alpha3 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, delayMillis = 300), RepeatMode.Reverse),
        label = "d3"
    )

    Surface(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isEnglish) "Legal AI is analyzing" else "تجزیہ جاری ہے",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf(alpha1, alpha2, alpha3).forEach { a ->
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(a)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
