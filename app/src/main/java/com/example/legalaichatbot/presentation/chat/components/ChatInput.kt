package com.legal.aichatbot.presentation.chat.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.legal.aichatbot.utils.VoiceManager

@Composable
fun ChatInput(
    textValue: String,
    onTextChange: (String) -> Unit,
    onSendMessage: (String, Boolean) -> Unit,
    isLoading: Boolean,
    isEnglish: Boolean,
    currentLanguage: String = "en"
) {
    var hasMicPermission by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var voiceManager by remember { mutableStateOf<VoiceManager?>(null) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    fun ensureVoiceManager(): VoiceManager {
        return voiceManager ?: VoiceManager(
            context = context,
            onResult = { spoken ->
                showVoiceDialog = false
                if (spoken.isNotBlank()) {
                    onSendMessage(spoken, true)
                    onTextChange("")
                }
            },
            onError = { _ ->
                showVoiceDialog = false
            }
        ).apply {
            setLanguage(currentLanguage)
            voiceManager = this
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            hasMicPermission = true
            val vm = ensureVoiceManager()
            showVoiceDialog = true
            vm.startListening()
        } else {
            showPermissionDialog = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager?.cleanup()
        }
    }

    LaunchedEffect(currentLanguage) {
        voiceManager?.setLanguage(currentLanguage)
    }

    if (showVoiceDialog) {
        Dialog(onDismissRequest = {
            voiceManager?.stopListening()
            showVoiceDialog = false
        }) {
            VoiceListeningPopup(
                isEnglish = isEnglish,
                onCancel = {
                    voiceManager?.stopListening()
                    showVoiceDialog = false
                }
            )
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding(),
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textValue,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        if (isEnglish) "Ask your legal question..." else "اپنا قانونی سوال پوچھیں...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                maxLines = 4,
                enabled = !isLoading
            )

            FilledTonalIconButton(
                onClick = {
                    if (hasMicPermission) {
                        val vm = ensureVoiceManager()
                        showVoiceDialog = true
                        vm.startListening()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                enabled = !isLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = if (isEnglish) "Voice input" else "آواز ان پٹ"
                )
            }

            FilledIconButton(
                onClick = {
                    if (textValue.isNotBlank()) {
                        onSendMessage(textValue.trim(), false)
                        onTextChange("")
                    }
                },
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                enabled = textValue.isNotBlank() && !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (isEnglish) "Send" else "بھیجیں"
                    )
                }
            }
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text(if (isEnglish) "Microphone Permission" else "مائیکروفون کی اجازت") },
            text = {
                Text(
                    if (isEnglish)
                        "Microphone permission is required for voice input. Please grant permission in app settings."
                    else
                        "آواز ان پٹ کے لیے مائیکروفون کی اجازت درکار ہے۔"
                )
            },
            confirmButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text(if (isEnglish) "OK" else "ٹھیک ہے")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun VoiceListeningPopup(
    isEnglish: Boolean,
    onCancel: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth(0.88f)
            .wrapContentHeight(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Listening",
                modifier = Modifier
                    .size(72.dp)
                    .scale(scale),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (isEnglish) "Listening..." else "سن رہا ہے...",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isEnglish) "Speak your legal question clearly" else "اب اپنا سوال بولیں",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimaryContainer),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isEnglish) "Cancel" else "منسوخ کریں")
            }
        }
    }
}
