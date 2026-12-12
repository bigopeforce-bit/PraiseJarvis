package com.praisejarvis.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var speakReady = false
    private var speechCallback: ((String) -> Unit)? = null
    private val networkExecutor = Executors.newSingleThreadExecutor()
    private var previousResponseId: String? = null
    private var currentLanguageTag: String = "en-GB"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)
        val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) beginListening() else speechCallback?.invoke("Microphone permission was not granted.")
        }
        val preferences = getSharedPreferences("praisejarvis", MODE_PRIVATE)
        setContent {
            var command by remember { mutableStateOf("") }
            var endpoint by remember { mutableStateOf(preferences.getString("backend_url", "") ?: "") }
            var status by remember { mutableStateOf("SYSTEM STANDBY") }
            var feedback by remember { mutableStateOf("Good day. PraiseJarvis is ready. Configure your secure AI server to begin.") }
            var busy by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var languageTag by remember { mutableStateOf(preferences.getString("language_tag", "en-GB") ?: "en-GB") }
            currentLanguageTag = languageTag

            PraiseJarvisScreen(
                command = command,
                onCommandChange = { command = it },
                endpoint = endpoint,
                onEndpointChange = { endpoint = it },
                status = status,
                feedback = feedback,
                busy = busy,
                languageTag = languageTag,
                onLanguageChange = { selected ->
                    languageTag = selected
                    currentLanguageTag = selected
                    preferences.edit().putString("language_tag", selected).apply()
                    textToSpeech?.language = Locale.forLanguageTag(selected)
                },
                onSettings = { showSettings = true },
                onSaveEndpoint = {
                    val cleaned = endpoint.trim().trimEnd('/')
                    endpoint = cleaned
                    preferences.edit().putString("backend_url", cleaned).apply()
                    previousResponseId = null
                    showSettings = false
                    status = if (cleaned.isBlank()) "AI NOT CONFIGURED" else "BACKEND URL SAVED"
                    feedback = if (cleaned.isBlank()) "Add your HTTPS backend address in Settings to enable cloud intelligence." else "Server address saved. Send a message to test the connection."
                },
                onMicClick = {
                    speechCallback = { recognized ->
                        command = recognized
                        sendToAssistant(recognized, endpoint, { busy = it }, { newStatus, reply ->
                            status = newStatus
                            feedback = reply
                            if (newStatus == "AI ONLINE") speak(reply)
                        })
                    }
                    val permission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    if (permission == PackageManager.PERMISSION_GRANTED) beginListening()
                    else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onSend = {
                    if (command.isNotBlank() && !busy) {
                        val outgoing = command.trim()
                        sendToAssistant(outgoing, endpoint, { busy = it }, { newStatus, reply ->
                            status = newStatus
                            feedback = reply
                            if (newStatus == "AI ONLINE") speak(reply)
                        })
                    }
                }
            )
            if (showSettings) {
                AlertDialog(
                    onDismissRequest = { showSettings = false },
                    title = { Text("AI SERVER SETTINGS") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter your deployed HTTPS backend address. Do not paste an OpenAI API key here.")
                            OutlinedTextField(
                                value = endpoint,
                                onValueChange = { endpoint = it },
                                label = { Text("Backend URL") },
                                placeholder = { Text("https://your-server.example.com") },
                                singleLine = true
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { 
                        val valid = endpoint.isBlank() || (endpoint.startsWith("https://") && !endpoint.contains(" "))
                        if (valid) {
                            val cleaned = endpoint.trim().trimEnd('/')
                            endpoint = cleaned
                            preferences.edit().putString("backend_url", cleaned).apply()
                            previousResponseId = null
                            showSettings = false
                            status = if (cleaned.isBlank()) "AI NOT CONFIGURED" else "BACKEND URL SAVED"
                            feedback = "Server address saved. Send a message to test the connection."
                        } else {
                            status = "INVALID SERVER ADDRESS"
                            feedback = "Use a valid HTTPS backend address."
                        }
                    }) { Text("SAVE") } },
                    dismissButton = { TextButton(onClick = { showSettings = false }) { Text("CANCEL") } }
                )
            }
        }
    }

    private fun sendToAssistant(
        message: String,
        endpoint: String,
        onBusy: (Boolean) -> Unit,
        onResult: (String, String) -> Unit
    ) {
        if (endpoint.isBlank()) {
            onResult("AI NOT CONFIGURED", "Your command was received, but cloud AI is not connected. Open Settings and add the HTTPS backend address after deployment.")
            return
        }
        if (!endpoint.startsWith("https://")) {
            onResult("SECURITY CHECK", "For your protection, PraiseJarvis only sends AI requests to an HTTPS backend.")
            return
        }
        onBusy(true)
        onResult("CONNECTING TO AI", "Sending your request securely to the PraiseJarvis AI server…")
        networkExecutor.execute {
            try {
                val connection = (URL("$endpoint/chat").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 45000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                }
                val payload = JSONObject().put("message", message)
                previousResponseId?.let { payload.put("previousResponseId", it) }
                connection.outputStream.use { it.write(payload.toString().toByteArray(StandardCharsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                if (code !in 200..299) throw IllegalStateException("AI server returned HTTP $code")
                val json = JSONObject(body)
                val reply = json.optString("reply").ifBlank { "The AI server returned an empty response." }
                val responseId = json.optString("responseId")
                if (responseId.isNotBlank()) previousResponseId = responseId
                runOnUiThread {
                    onBusy(false)
                    onResult("AI ONLINE", reply)
                }
            } catch (error: Exception) {
                runOnUiThread {
                    onBusy(false)
                    onResult("AI CONNECTION ERROR", error.message ?: "Could not reach the AI server. Check your connection and server URL.")
                }
            }
        }
    }

    private fun beginListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speechCallback?.invoke("Speech recognition is not available on this device.")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) { speechCallback?.invoke("I couldn't hear that clearly. Please try again.") }
                override fun onResults(results: Bundle?) {
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    speechCallback?.invoke(words?.firstOrNull() ?: "I didn't catch that.")
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag(currentLanguageTag))
            }
            recognizer.startListening(intent)
        }
    }

    private fun speak(message: String) {
        if (speakReady) {
            textToSpeech?.language = Locale.forLanguageTag(currentLanguageTag)
            textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "praisejarvis_reply")
        }
    }

    override fun onInit(status: Int) {
        speakReady = status == TextToSpeech.SUCCESS
        if (speakReady) textToSpeech?.language = Locale.UK
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        networkExecutor.shutdownNow()
        super.onDestroy()
    }
}

private val Night = Color(0xFF050B14)
private val Cyan = Color(0xFF55DDF5)

@Composable
fun PraiseJarvisScreen(
    command: String,
    onCommandChange: (String) -> Unit,
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    status: String,
    feedback: String,
    busy: Boolean,
    languageTag: String,
    onLanguageChange: (String) -> Unit,
    onSettings: () -> Unit,
    onSaveEndpoint: () -> Unit,
    onMicClick: () -> Unit,
    onSend: () -> Unit
) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Color(0xFF101C2A), primary = Cyan,
        onBackground = Color(0xFFEAF7FF), onSurface = Color(0xFFEAF7FF)
    )) {
        var languageMenu by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF10243A), Night)))
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box {
                    TextButton(onClick = { languageMenu = true }) {
                        Text("LANGUAGE: " + when (languageTag) {
                            "yo-NG" -> "YORÙBÁ"
                            "ig-NG" -> "IGBO"
                            "ha-NG" -> "HAUSA"
                            "en-NG" -> "NIGERIAN ENGLISH"
                            "pcm-NG" -> "PIDGIN"
                            else -> "ENGLISH"
                        }, color = Cyan)
                    }
                    DropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                        listOf("English (UK)" to "en-GB", "Nigerian English" to "en-NG", "Yorùbá" to "yo-NG", "Igbo" to "ig-NG", "Hausa" to "ha-NG", "Nigerian Pidgin" to "pcm-NG").forEach { (label, tag) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                onLanguageChange(tag)
                                languageMenu = false
                            })
                        }
                    }
                }
                TextButton(onClick = onSettings) { Text("⚙ AI SETTINGS", color = Cyan) }
            }
            Spacer(Modifier.height(4.dp))
            Text("PRAISEJARVIS", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("YOUR PERSONAL AI. YOUR ANDROID. YOUR JARVIS.", color = Color.LightGray, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(36.dp))
            Box(Modifier.size(190.dp).background(Color(0xFF102B40), CircleShape), contentAlignment = Alignment.Center) {
                Text(if (busy) "◌" else "◉", color = Cyan, fontSize = 96.sp)
            }
            Spacer(Modifier.height(24.dp))
            Text(status, color = Cyan, fontSize = 12.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(12.dp))
            Text(feedback, color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Surface(color = Color(0xFF12283A), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("COMMAND CONSOLE", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = command,
                        onValueChange = onCommandChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Cyan),
                        decorationBox = { inner ->
                            Box {
                                if (command.isEmpty()) Text("Type a command or use the microphone…", color = Color(0xFF8FA6B8), fontSize = 14.sp)
                                inner()
                            }
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onMicClick, modifier = Modifier.weight(1f), enabled = !busy) { Text("🎙 SPEAK") }
                        Button(onClick = onSend, modifier = Modifier.weight(1f), enabled = !busy) { Text(if (busy) "WAIT…" else "SEND ➤") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Secure HTTPS connection to your private AI backend. API credentials stay on the server.", color = Color(0xFFB9C9D8), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("ANDROID 10+  •  BUILD 0.4.0", color = Color(0xFF7893A8), fontSize = 10.sp)
        }
    }
}
