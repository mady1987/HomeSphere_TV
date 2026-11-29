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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
private const val API_KEY_PREFIX = "sk-ant-usr-"

@Composable
fun AIAssistantScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val secretStore = remember(context) { SecretStore(context) }
    val messages = remember { mutableStateListOf(AssistantMessage("assistant", "Hi! Press the microphone to ask a question, or type with the TV keyboard.")) }
    val listState = rememberLazyListState()
    val micFocus = remember { FocusRequester() }

    var draft by remember { mutableStateOf("") }
    var hasApiKey by remember { mutableStateOf(secretStore.hasApiKey()) }
    var showSettings by remember { mutableStateOf(false) }
    var showApiKey by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf(API_KEY_PREFIX) }
    var pendingQuestion by remember { mutableStateOf<String?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isSavingKey by remember { mutableStateOf(false) }
    var micStatus by remember { mutableStateOf("Microphone ready. Press OK to speak.") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var settingsMessage by remember { mutableStateOf<String?>(null) }
    var requestJob by remember { mutableStateOf<Job?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() else null
    }
    fun startVoice() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            micStatus = "Voice recognition is unavailable on this TV. Use the text box and TV keyboard."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your question")
        }
        runCatching { recognizer.startListening(intent) }
            .onFailure { micStatus = "Could not start voice input. Try again or type." }
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice() else micStatus = "Microphone permission is required for voice input."
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) { isListening = true; micStatus = "Listening… speak now." }
            override fun onBeginningOfSpeech() { micStatus = "Listening…" }
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() { isListening = false; micStatus = "Transcribing…" }
            override fun onError(error: Int) {
                isListening = false
                micStatus = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't catch that. Press the microphone and try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice input."
                    else -> "Voice input stopped. You can retry or type your question."
                }
            }
            override fun onResults(results: android.os.Bundle?) {
                isListening = false
                draft = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                micStatus = if (draft.isBlank()) "No speech recognized. Try again or type." else "Transcript ready. Press Send."
            }
            override fun onPartialResults(results: android.os.Bundle?) {
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { draft = it }
            }
            override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
        })
        onDispose {
            requestJob?.cancel()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
    }

    fun sendQuestion(raw: String) {
        val question = raw.trim()
        if (question.isEmpty() || isLoading) return
        val apiKey = secretStore.getApiKey()
        if (apiKey.isNullOrBlank()) {
            pendingQuestion = question
            keyDraft = API_KEY_PREFIX
            showSettings = true
            return
        }
        errorText = null
        messages.add(AssistantMessage("user", question))
        val history = messages.takeLast(12).map { ClaudeApi.Message(it.role, it.text) }
        val answerIndex = messages.size
        messages.add(AssistantMessage("assistant", ""))
        draft = ""
        isLoading = true
        requestJob = scope.launch {
            try {
                ClaudeApi.stream(apiKey, history) { delta ->
                    if (answerIndex < messages.size) {
                        messages[answerIndex] = messages[answerIndex].copy(text = messages[answerIndex].text + delta)
                    }
                }
                if (messages.getOrNull(answerIndex)?.text.isNullOrBlank()) {
                    messages.removeAt(answerIndex)
                    errorText = "Claude returned an empty answer. Please try again."
                }
            } catch (cancelled: CancellationException) {
                if (answerIndex < messages.size && messages[answerIndex].text.isBlank()) messages.removeAt(answerIndex)
                throw cancelled
            } catch (failure: Throwable) {
                if (answerIndex < messages.size && messages[answerIndex].text.isBlank()) messages.removeAt(answerIndex)
                errorText = ClaudeApi.friendlyError(failure)
            } finally {
                isLoading = false
                requestJob = null
            }
        }
    }

    LaunchedEffect(Unit) { withFrameNanos { }; micFocus.requestFocus() }
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF1A2332)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("AI Assistant", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(if (hasApiKey) "Claude connected on this TV" else "Connect your Claude key to start", color = if (hasApiKey) Color(0xFF80CBC4) else Color(0xFFFFD180), fontSize = 14.sp)
                }
                TextButton(onClick = { keyDraft = API_KEY_PREFIX; settingsMessage = null; showSettings = true }) { Text(if (hasApiKey) "API settings" else "Connect Claude") }
                TextButton(onClick = {
                    requestJob?.cancel()
                    messages.clear()
                    messages.add(AssistantMessage("assistant", "Chat cleared. What would you like to know?"))
                    errorText = null
                }) { Text("Clear chat") }
            }

            Button(
                onClick = {
                    if (isListening) speechRecognizer?.stopListening()
                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startVoice()
                    else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp).focusRequester(micFocus),
                border = BorderStroke(2.dp, Color(0xFF7790AD)),
                colors = ButtonDefaults.buttonColors(containerColor = if (isListening) Color(0xFF287E78) else Color(0xFF2C4059))
            ) {
                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(21.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (isListening) "Listening — press OK to stop" else "Speak your question", fontSize = 18.sp)
            }
            Text(micStatus, color = Color(0xFFB7C2D0), fontSize = 14.sp)

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                itemsIndexed(messages) { index, message ->
                    val isUser = message.role == "user"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isUser) Color(0xFF24536B) else Color(0xFF26354A))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text(if (isUser) "You" else "HomeSphere", color = if (isUser) Color(0xFFB3E5FC) else Color(0xFF80CBC4), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (message.text.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(message.text, color = Color.White, fontSize = 18.sp, lineHeight = 23.sp)
                            } else if (isLoading && index == messages.lastIndex) {
                                Text("Thinking…", color = Color(0xFFD2D9E3), fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            errorText?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 14.sp) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading,
                    placeholder = { Text("Or type with the TV keyboard…", fontSize = 16.sp) },
                    maxLines = 2,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 21.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendQuestion(draft) }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF26354A),
                        unfocusedContainerColor = Color(0xFF26354A),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Button(onClick = { sendQuestion(draft) }, enabled = !isLoading && draft.isNotBlank(), modifier = Modifier.height(50.dp)) {
                    Text(if (isLoading) "Wait…" else "Send")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tell me a joke", "Explain more", "Give an example").forEach { suggestion ->
                    TextButton(onClick = { sendQuestion(suggestion) }, enabled = !isLoading) { Text(suggestion, fontSize = 14.sp) }
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false; pendingQuestion = null },
            title = { Text("Claude on this TV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the Anthropic key for this TV. It is encrypted with Android Keystore and sent directly to Anthropic over HTTPS.", fontSize = 15.sp, lineHeight = 20.sp)
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Anthropic API key") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation()
                    )
                    TextButton(onClick = { showApiKey = !showApiKey }) { Text(if (showApiKey) "Hide key" else "Show key") }
                    settingsMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp) }
                    if (hasApiKey) Text("A key is already saved on this TV. Enter another key to replace it.", fontSize = 13.sp)
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingKey && keyDraft.isNotBlank(),
                    onClick = {
                        isSavingKey = true
                        settingsMessage = null
                        scope.launch {
                            try {
                                if (!ClaudeApi.validateKey(keyDraft.trim())) throw IllegalArgumentException("Claude rejected this key. Check it and try again.")
                                secretStore.setApiKey(keyDraft.trim())
                                keyDraft = ""
                                hasApiKey = true
                                showSettings = false
                                pendingQuestion?.let { sendQuestion(it) }
                                pendingQuestion = null
                            } catch (failure: Throwable) {
                                settingsMessage = failure.message ?: "Could not verify this key. Check the TV internet connection."
                            } finally {
                                isSavingKey = false
                            }
                        }
                    }
                ) { Text(if (isSavingKey) "Checking…" else "Verify and save") }
            },
            dismissButton = {
                Row {
                    if (hasApiKey) TextButton(onClick = { secretStore.removeApiKey(); hasApiKey = false; keyDraft = API_KEY_PREFIX }) { Text("Remove key") }
                    TextButton(onClick = { showSettings = false; pendingQuestion = null }) { Text("Cancel") }
                }
            }
        )
    }
}
