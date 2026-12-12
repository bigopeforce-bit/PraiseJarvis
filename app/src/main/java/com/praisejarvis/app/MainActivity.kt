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
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var speakReady = false
    private var speechCallback: ((String) -> Unit)? = null
    private var permissionLauncher: androidx.activity.result.ActivityResultLauncher<String>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)
        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) beginListening() else speechCallback?.invoke("Microphone permission was not granted.")
        }
        setContent {
            var command by remember { mutableStateOf("") }
            var status by remember { mutableStateOf("SYSTEM STANDBY") }
            var feedback by remember { mutableStateOf("Good day. PraiseJarvis interface initialized.") }

            PraiseJarvisScreen(
                command = command,
                onCommandChange = { command = it },
                status = status,
                feedback = feedback,
                onMicClick = {
                    speechCallback = { recognized ->
                        command = recognized
                        status = "COMMAND RECEIVED"
                        feedback = respondTo(recognized)
                        speak(feedback)
                    }
                    val permission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    if (permission == PackageManager.PERMISSION_GRANTED) beginListening()
                    else permissionLauncher?.launch(Manifest.permission.RECORD_AUDIO)
                },
                onSend = {
                    if (command.isNotBlank()) {
                        status = "COMMAND RECEIVED"
                        feedback = respondTo(command)
                        speak(feedback)
                    }
                }
            )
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
                override fun onError(error: Int) {
                    speechCallback?.invoke("I couldn't hear that clearly. Please try again.")
                }
                override fun onResults(results: Bundle?) {
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    speechCallback?.invoke(words?.firstOrNull() ?: "I didn't catch that.")
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            recognizer.startListening(intent)
        }
    }

    private fun respondTo(command: String): String {
        val normalized = command.lowercase(Locale.getDefault())
        return when {
            normalized.contains("hello") || normalized.contains("good morning") ||
                normalized.contains("good afternoon") || normalized.contains("good evening") ->
                "Hello. PraiseJarvis local voice interface is responding."
            normalized.contains("your name") || normalized.contains("who are you") ->
                "I am PraiseJarvis, your personal Android assistant."
            normalized.contains("time") ->
                "The current time is " + java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date())
            normalized.contains("stop") || normalized.contains("quiet") ->
                "Understood. I will remain on standby."
            else ->
                "I received your command: $command. My connected AI intelligence is not enabled yet."
        }
    }

    private fun speak(message: String) {
        if (speakReady) textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "praisejarvis_reply")
    }

    override fun onInit(status: Int) {
        speakReady = status == TextToSpeech.SUCCESS
        if (speakReady) textToSpeech?.language = Locale.UK
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}

private val Night = Color(0xFF050B14)
private val Cyan = Color(0xFF55DDF5)

@Composable
fun PraiseJarvisScreen(
    command: String,
    onCommandChange: (String) -> Unit,
    status: String,
    feedback: String,
    onMicClick: () -> Unit,
    onSend: () -> Unit
) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Color(0xFF101C2A), primary = Cyan,
        onBackground = Color(0xFFEAF7FF), onSurface = Color(0xFFEAF7FF)
    )) {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF10243A), Night)))
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))
            Text("PRAISEJARVIS", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("YOUR PERSONAL AI. YOUR ANDROID. YOUR JARVIS.", color = Color.LightGray, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(44.dp))
            Box(
                modifier = Modifier.size(220.dp).background(Color(0xFF102B40), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("◉", color = Cyan, fontSize = 104.sp)
            }
            Spacer(Modifier.height(28.dp))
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
                        Button(onClick = onMicClick, modifier = Modifier.weight(1f)) { Text("🎙  SPEAK") }
                        Button(onClick = onSend, modifier = Modifier.weight(1f)) { Text("SEND  ➤") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("On-device speech input and spoken demo replies. Cloud AI is not connected yet.", color = Color(0xFFB9C9D8), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("ANDROID 10+  •  BUILD 0.2.0", color = Color(0xFF7893A8), fontSize = 10.sp)
        }
    }
}
