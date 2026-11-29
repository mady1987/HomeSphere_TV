package com.homesphere.tv.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.homesphere.tv.data.ClaudeApi
import com.homesphere.tv.data.local.SecretStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

private data class AssistantMessage(val role: String, val text: String)

@Composable
fun AIAssistantScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val secretStore = remember(context) { SecretStore(context) }
    val messages = remember {
        mutableStateListOf(AssistantMessage("assistant", "Hi! Ask me a question by speaking or typing."))
    }
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var keyDraft by remember { mutableStateOf("") }
    var hasApiKey by remember { mutableStateOf(secretStore.hasApiKey()) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showApiKey by remember { mutableStateOf(false) }
    var pendingQuestion by remember { mutableStateOf<String?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var micStatus by remember { mutableStateOf("Microphone is ready. Press OK to speak.") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var requestJob by remember { mutableStateOf<Job?>(null) }
    var micFocused by remember { mutableStateOf(false) }
    val micFocusRequester = remember { FocusRequester() }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    val startRecognition: () -> Unit = {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            isListening = false
            micStatus = "Voice recognition isn't available on this TV. Use the text box and TV keyboard."
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your question")
            }
            runCatching { recognizer.startListening(intent) }
                .onSuccess { micStatus = "Starting microphone…" }
                .onFailure {
                    isListening = false
                    micStatus = "Couldn't start voice input. Use the text box and TV keyboard."
                }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecognition() else micStatus = "Microphone permission was denied. You can type instead."
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {
                isListening = true
                micStatus = "Listening… speak now."
            }
            override fun onBeginningOfSpeech() { micStatus = "Listening…" }
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                isListening = false
                micStatus = "Transcribing…"
            }
            override fun onError(error: Int) {
                isListening = false
                micStatus = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that. Press the microphone and try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't hear anything. Press the microphone and try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice input."
                    else -> "Voice input stopped. You can retry or type your question."
                }
            }
            override fun onResults(results: android.os.Bundle?) {
                isListening = false
                val recognized = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!recognized.isNullOrBlank()) {
                    draft = recognized
                    micStatus = "Transcript ready. Review it, then press Send."
                } else {
                    micStatus = "No speech was recognized. Please try again or type."
                }
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let { draft = it }
            }
            override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
        })
        onDispose {
            requestJob?.cancel()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
    }

    fun sendQuestion(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isEmpty() || isLoading) return
        val apiKey = secretStore.getApiKey()
        if (apiKey.isNullOrBlank()) {
            pendingQuestion = question
            keyDraft = ""
            showKeyDialog = true
            return
        }

        errorText = null
        messages.add(AssistantMessage("user", question))
        val history = messages.filter { it.text.isNotBlank() }
            .takeLast(12)
            .map { ClaudeApi.Message(it.role, it.text) }
        val answerIndex = messages.size
        messages.add(AssistantMessage("assistant", ""))
        draft = ""
        isLoading = true
        requestJob = scope.launch {
            try {
                ClaudeApi.stream(apiKey, history) { delta ->
                    val existing = messages.getOrNull(answerIndex)?.text.orEmpty()
                    if (answerIndex < messages.size) {
                        messages[answerIndex] = AssistantMessage("assistant", existing + delta)
                    }
                }
                if (messages.getOrNull(answerIndex)?.text.isNullOrBlank()) {
                    messages.removeAt(answerIndex)
                    errorText = "Claude returned an empty answer. Please try again."
                }
            } catch (cancelled: CancellationException) {
                if (answerIndex < messages.size && messages[answerIndex].text.isBlank()) messages.removeAt(answerIndex)
                throw cancelled
            } catch (error: Throwable) {
                if (answerIndex < messages.size && messages[answerIndex].text.isBlank()) messages.removeAt(answerIndex)
                errorText = ClaudeApi.friendlyError(error)
            } finally {
                isLoading = false
                requestJob = null
            }
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        micFocusRequester.requestFocus()
    }
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF1A2332)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "AI Assistant",
                    modifier = Modifier.weight(1f),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { keyDraft = ""; showKeyDialog = true }) {
                    Text(if (hasApiKey) "API key settings" else "Set up Claude")
                }
                TextButton(onClick = {
                    requestJob?.cancel()
                    messages.clear()
                    messages.add(AssistantMessage("assistant", "Hi! Ask me a question by speaking or typing."))
                    errorText = null
                }) { Text("Clear chat") }
            }

            Button(
                onClick = {
                    if (isListening) {
                        speechRecognizer?.stopListening()
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        startRecognition()
                    } else {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .focusRequester(micFocusRequester)
                    .onFocusChanged { micFocused = it.isFocused },
                border = if (micFocused) BorderStroke(3.dp, Color.White) else null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isListening || micFocused) Color(0xFF4DB6AC) else Color(0xFF3A4F6E)
                )
            ) {
                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.size(12.dp))
                Text(
                    if (isListening) "Listening — press OK to stop" else "Speak your question",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Text(micStatus, color = Color(0xFFB0B8C8), style = MaterialTheme.typography.bodyLarge)

            if (!hasApiKey) {
                Text(
                    "Add your Claude API key to get started. Questions are sent to Anthropic; API usage is billed to your account.",
                    color = Color(0xFFFFD180),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(messages) { _, message ->
                    MessageCard(message, isLoading && message == messages.lastOrNull())
                }
            }

            errorText?.let {
                Text(it, color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodyLarge)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading,
                    placeholder = { Text("Or type using the TV keyboard…") },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendQuestion(draft) }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF2A3852),
                        unfocusedContainerColor = Color(0xFF2A3852),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color.LightGray,
                        unfocusedPlaceholderColor = Color.LightGray
                    )
                )
                Button(
                    onClick = { sendQuestion(draft) },
                    enabled = !isLoading && draft.isNotBlank(),
                    modifier = Modifier.height(56.dp)
                ) { Text("Send") }
                if (isLoading) {
                    TextButton(onClick = { requestJob?.cancel() }) { Text("Stop") }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Tell me a joke", "Explain more", "Give an example").forEach { suggestion ->
                    Button(
                        onClick = { sendQuestion(suggestion) },
                        enabled = !isLoading,
                        modifier = Modifier.height(48.dp)
                    ) { Text(suggestion) }
                }
            }
        }
    }

    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false; pendingQuestion = null },
            title = { Text("Claude API key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your Anthropic API key with the TV keyboard. Your key is encrypted on this device. Claude receives your questions, and API usage is billed to your Anthropic account.")
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Anthropic API key") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation()
                    )
                    TextButton(onClick = { showApiKey = !showApiKey }) {
                        Text(if (showApiKey) "Hide key" else "Show key")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching { secretStore.setApiKey(keyDraft) }
                            .onSuccess {
                                hasApiKey = true
                                showKeyDialog = false
                                pendingQuestion?.let { sendQuestion(it) }
                                pendingQuestion = null
                            }
                            .onFailure { errorText = "Couldn't save the API key securely on this TV." }
                    },
                    enabled = keyDraft.isNotBlank()
                ) { Text("Save key") }
            },
            dismissButton = {
                Row {
                    if (hasApiKey) {
                        TextButton(onClick = {
                            secretStore.removeApiKey()
                            hasApiKey = false
                            keyDraft = ""
                        }) { Text("Remove key") }
                    }
                    TextButton(onClick = { showKeyDialog = false; pendingQuestion = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun MessageCard(message: AssistantMessage, isPending: Boolean) {
    val isUser = message.role == "user"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUser) Color(0xFF245C78) else Color(0xFF2A3852)
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(
                if (isUser) "You" else "HomeSphere AI",
                color = if (isUser) Color(0xFFB3E5FC) else Color(0xFF80CBC4),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message.text.ifBlank { if (isPending) "Claude is thinking…" else "" },
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 24.sp),
                lineHeight = 32.sp
            )
        }
    }
}
