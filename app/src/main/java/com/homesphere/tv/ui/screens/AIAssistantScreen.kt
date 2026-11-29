package com.homesphere.tv.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.homesphere.tv.data.BackendClient
import com.homesphere.tv.data.BackendDeviceStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class AssistantMessage(val role:String,val text:String)
private const val DEFAULT_BACKEND_URL = "https://192.168.1.40:8443"

@Composable
fun AIAssistantScreen() {
    val context=LocalContext.current
    val store=remember(context){BackendDeviceStore(context)}
    val client=remember(store){BackendClient(store)}
    val scope= rememberCoroutineScope()
    val messages= remember { mutableStateListOf(AssistantMessage("assistant","Hi! Press the microphone to ask a question, or type with the TV keyboard.")) }
    var draft by remember { mutableStateOf("") }; var isListening by remember{mutableStateOf(false)}; var micStatus by remember{mutableStateOf("Microphone is ready. Press OK to speak.")}
    var loading by remember{mutableStateOf(false)}; var error by remember{mutableStateOf<String?>(null)}
    var connected by remember{mutableStateOf(false)}; var providerMessage by remember{mutableStateOf("Checking backend…")}
    var settings by remember{mutableStateOf(false)}; var backendUrl by remember{mutableStateOf(store.baseUrl() ?: DEFAULT_BACKEND_URL)}; var enrollmentCode by remember{mutableStateOf("")}
    var pairingId by remember{mutableStateOf<String?>(null)}; var qr by remember{mutableStateOf<android.graphics.Bitmap?>(null)}; var pairingState by remember{mutableStateOf("")}; var pairingMessage by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val focus= remember{FocusRequester()}
    val recognizer= remember(context){ if(SpeechRecognizer.isRecognitionAvailable(context)) runCatching{SpeechRecognizer.createSpeechRecognizer(context)}.getOrNull() else null }
    fun startVoice(){
        val speech=recognizer
        if(speech==null){micStatus="Voice recognition is not available on this TV. Use the text box and TV keyboard.";return}
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault().toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
            .putExtra(RecognizerIntent.EXTRA_PROMPT,"Speak your question")
        runCatching{speech.startListening(intent)}.onFailure{micStatus="Could not start voice input. Try again or type."}
    }
    val audioPermissionLauncher= rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ granted -> if(granted)startVoice() else micStatus="Microphone permission is required for voice input." }
    fun setError(t:Throwable){ error=t.message?.takeIf{it.isNotBlank()} ?: "Request failed. Check the backend connection and try again." }
    suspend fun refresh(){ if(store.isEnrolled()) runCatching { client.providerStatus() }.onSuccess { connected=it.connected;providerMessage=it.message }.onFailure { providerMessage=it.message ?: "Backend not reachable." } else {connected=false;providerMessage="Connect this TV to your local backend."} }
    LaunchedEffect(Unit){refresh()}
    LaunchedEffect(pairingId){
        val id=pairingId ?: return@LaunchedEffect
        while(true){
            runCatching{client.pairingStatus(id)}.onSuccess { pairingState=it.state; pairingMessage=it.message; if(it.state=="CONNECTED"){connected=true;providerMessage=it.message} }.onFailure { if(it.message.orEmpty().contains("expir",true)||it.message.orEmpty().contains("not found",true)){pairingState="EXPIRED";pairingMessage="Pairing expired. Start again from settings."} }
            if(pairingState in listOf("CONNECTED","REJECTED","EXPIRED")) break
            delay(1800)
        }
    }
    DisposableEffect(recognizer){
        recognizer?.setRecognitionListener(object:RecognitionListener{
            override fun onReadyForSpeech(params:android.os.Bundle?){isListening=true;micStatus="Listening… speak now."}
            override fun onBeginningOfSpeech(){micStatus="Listening…"};override fun onRmsChanged(rmsdB:Float){};override fun onBufferReceived(buffer:ByteArray?){}
            override fun onEndOfSpeech(){isListening=false;micStatus="Transcribing…"}
            override fun onError(error:Int){isListening=false;micStatus=if(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT)"I didn't catch that. Try again." else "Voice input stopped. You can retry or type."}
            override fun onResults(results:android.os.Bundle?){isListening=false;draft=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty();micStatus=if(draft.isBlank())"No speech recognized. Try again or type." else "Transcript ready. Press Send."}
            override fun onPartialResults(results:android.os.Bundle?){results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let{draft=it}}
            override fun onEvent(eventType:Int,params:android.os.Bundle?){}
        });onDispose{recognizer?.cancel();recognizer?.destroy()}
    }
    fun sendQuestion(text:String){
        val question=text.trim();if(question.isBlank()||loading)return
        if(!connected){error="Connect an AI provider in settings before asking a question.";return}
        error=null;messages.add(AssistantMessage("user",question));draft="";loading=true
        scope.launch { try { val history=messages.dropLast(1).takeLast(10).map{it.role to it.text};val answer=client.chat(question,history);messages.add(AssistantMessage("assistant",answer)) }
            catch(c:CancellationException){throw c}catch(t:Throwable){setError(t)}finally{loading=false} }
    }
    LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; focus.requestFocus() }
    Surface(modifier=Modifier.fillMaxSize(),color=Color(0xFF1A2332)){
        Column(Modifier.fillMaxSize().padding(horizontal=28.dp, vertical=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Text("AI Assistant",Modifier.weight(1f),color=Color.White,style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
                TextButton(onClick={settings=true}){Text("AI provider settings")}
                TextButton(onClick={messages.clear();messages.add(AssistantMessage("assistant","Hi! Press the microphone to ask a question, or type with the TV keyboard."));error=null}){Text("Clear chat")}
            }
            Button(onClick={if(isListening)recognizer?.stopListening() else if(ContextCompat.checkSelfPermission(context,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)startVoice() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)},Modifier.fillMaxWidth().height(64.dp).focusRequester(focus),colors=ButtonDefaults.buttonColors(containerColor=if(isListening)Color(0xFF4DB6AC)else Color(0xFF3A4F6E))){Icon(Icons.Default.Mic,null);Spacer(Modifier.width(12.dp));Text(if(isListening)"Listening - press OK to stop" else "Speak your question",style=MaterialTheme.typography.titleLarge)}
            Text(micStatus,color=Color(0xFFB0B8C8),style=MaterialTheme.typography.bodyLarge)
            Text(providerMessage,color=if(connected)Color(0xFF80CBC4)else Color(0xFFFFD180),style=MaterialTheme.typography.bodyLarge)
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
                items(messages){m->Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=if(m.role=="user")Color(0xFF245C78)else Color(0xFF2A3852))){Column(Modifier.padding(18.dp)){Text(if(m.role=="user")"You" else "HomeSphere AI",color=Color(0xFF80CBC4),fontWeight=FontWeight.Bold);Spacer(Modifier.height(4.dp));Text(m.text,color=Color.White,fontSize=23.sp,lineHeight=31.sp)}}}
            }
            error?.let{Text(it,color=Color(0xFFFF8A80),style=MaterialTheme.typography.bodyLarge)}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
                OutlinedTextField(draft,{draft=it},Modifier.weight(1f),placeholder={Text("Or type using the TV keyboard…")},maxLines=2,keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={sendQuestion(draft)}))
                Button(onClick={sendQuestion(draft)},enabled=!loading&&draft.isNotBlank(),modifier=Modifier.height(56.dp)){Text(if(loading)"Thinking…" else "Send")}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){listOf("Tell me a joke","Explain more","Give an example").forEach{Button(onClick={sendQuestion(it)},enabled=!loading,modifier=Modifier.height(44.dp)){Text(it)}}}
        }
    }
    if(settings) AlertDialog(onDismissRequest={settings=false},title={Text("AI provider settings")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(connected)"Claude is connected. API keys are kept encrypted on the backend and never sent to or stored on this TV." else "Connect to your HomeSphere backend. Enter the backend HTTPS address and one-time enrollment code printed in its console.")
            if(!store.isEnrolled()){
                OutlinedTextField(backendUrl,{backendUrl=it;store.saveBaseUrl(it)},label={Text("Backend HTTPS address")},placeholder={Text(DEFAULT_BACKEND_URL)},singleLine=true)
                OutlinedTextField(enrollmentCode,{enrollmentCode=it},label={Text("One-time TV enrollment code")},singleLine=true)
            }
            Text(providerMessage)
            if(connected) Text("Replace API Key creates a new phone pairing; approve it here after Claude validates it.")
            if(error!=null) Text(error!!,color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={
        Column(horizontalAlignment=Alignment.End){
            if(!store.isEnrolled()) TextButton(enabled=!busy&&backendUrl.startsWith("https://")&&enrollmentCode.isNotBlank(),onClick={busy=true;scope.launch{try{client.enroll(backendUrl,enrollmentCode);enrollmentCode="";providerMessage="TV enrolled securely.";refresh()}catch(t:Throwable){setError(t)}finally{busy=false}}}){Text(if(busy)"Connecting…" else "Connect TV")}
            else {
                TextButton(enabled=!busy,onClick={busy=true;scope.launch{runCatching{val p=client.createPairing();pairingId=p.id;qr=client.qr(p.id);pairingState="WAITING_FOR_PHONE";pairingMessage=""}.onFailure{setError(it)};busy=false}}){Text(if(connected)"Replace API Key" else "Connect AI Provider")}
                if(connected) TextButton(enabled=!busy,onClick={busy=true;scope.launch{runCatching{client.test()}.onSuccess{providerMessage=it.message}.onFailure{setError(it)};busy=false}}){Text("Test Connection")}
                if(connected) TextButton(enabled=!busy,onClick={busy=true;scope.launch{runCatching{client.disconnect()}.onSuccess{connected=false;providerMessage=it.message}.onFailure{setError(it)};busy=false}}){Text("Disconnect Provider")}
            }
            TextButton(onClick={settings=false}){Text("Close")}
        }
    })
    if(pairingId!=null) AlertDialog(onDismissRequest={val id=pairingId;pairingId=null;qr=null;if(id!=null&&pairingState!="CONNECTED")scope.launch{runCatching{client.reject(id)}}},title={Text("Connect from your phone")},text={
        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(pairingMessage.ifBlank { when(pairingState){"WAITING_FOR_TV_APPROVAL"->"Claude verified the key. Approve this request below.";"CONNECTED"->"Provider connected successfully.";"REJECTED"->"Pairing was rejected.";"EXPIRED"->"Pairing expired. Start again.";else->"Scan with your phone, paste the API key, then return here to approve."} })
            qr?.let{Image(it.asImageBitmap(),"One-time provider pairing QR",Modifier.size(220.dp))}
            Text("Pairing expires in five minutes. Key remains on the backend.",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={Row{if(pairingState=="WAITING_FOR_TV_APPROVAL") Button(onClick={scope.launch{runCatching{client.approve(pairingId!!)}.onSuccess{connected=true;providerMessage=it.message;pairingState="CONNECTED";pairingMessage=it.message}.onFailure{setError(it)}}}){Text("Approve on TV")};TextButton(onClick={scope.launch{runCatching{client.reject(pairingId!!)}};pairingId=null;qr=null}){Text("Cancel")};if(pairingState=="CONNECTED") TextButton(onClick={pairingId=null;qr=null}){Text("Done")}}})
}
