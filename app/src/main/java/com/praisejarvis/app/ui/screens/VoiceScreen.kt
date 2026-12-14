package com.praisejarvis.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.praisejarvis.app.feature.voice.VoiceViewModel
import com.praisejarvis.app.ui.theme.ArcCyan
import com.praisejarvis.app.ui.theme.ArcGold
import com.praisejarvis.app.ui.theme.JarvisBlack
import com.praisejarvis.app.ui.theme.JarvisPanel
import com.praisejarvis.app.ui.theme.JarvisPanelBorder
import com.praisejarvis.app.ui.theme.TextPrimary
import com.praisejarvis.app.ui.theme.TextSecondary

@Composable
fun VoiceScreen(vm: VoiceViewModel = viewModel(), chatVm: com.praisejarvis.app.feature.chat.ChatViewModel = viewModel()) {
    val context = LocalContext.current
    val listening by vm.listening.collectAsState()
    val lastHeard by vm.lastHeard.collectAsState()
    val error by vm.error.collectAsState()
    val continuous by vm.continuous.collectAsState()
    val wakeStatus by vm.wakeStatus.collectAsState()
    var lastSent by remember { mutableStateOf("") }
    LaunchedEffect(lastHeard, continuous) {
        val t = lastHeard.trim()
        if (continuous && t.isNotBlank() && t != lastSent) {
            val lower = t.lowercase()
            if (!(lower.contains("hey praise jarvis") || lower == "praise jarvis" || lower == "hey jarvis")) {
                lastSent = t
                chatVm.send(t)
            }
        }
    }
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted) vm.startListening()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF02070D), JarvisBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("VOICE", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
        Spacer(Modifier.height(6.dp))
        Text("Voice Control", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "Real microphone + TTS foundation. Permission is requested only when you tap Listen.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(JarvisPanel, RoundedCornerShape(18.dp))
                .border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Text("Microphone", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                if (permissionGranted) "Permission granted." else "Permission not granted yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (permissionGranted) {
                            if (listening) vm.stopListening() else vm.startListening()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = Color.Black)
                ) {
                    Text(if (listening) "Stop listening" else "Listen")
                }
                OutlinedButton(onClick = {
                    val reply = if (lastHeard.isBlank()) "Hello, I am PraiseJarvis." else "I heard you say: $lastHeard"
                    vm.speak(reply)
                }) {
                    Text("Speak heard", color = ArcGold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Continuous hands-free listening (in app)", color = TextSecondary)
                Switch(checked = continuous, onCheckedChange = { enabled ->
                    if (permissionGranted) vm.setContinuous(enabled) else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                })
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val i = android.content.Intent(context, com.praisejarvis.app.core.voice.VoiceForegroundService::class.java)
                    androidx.core.content.ContextCompat.startForegroundService(context, i)
                }) { Text("Start voice service") }
                OutlinedButton(onClick = {
                    context.stopService(android.content.Intent(context, com.praisejarvis.app.core.voice.VoiceForegroundService::class.java))
                }) { Text("Stop service", color = ArcGold) }
            }
        }

        Spacer(Modifier.height(12.dp))
        InfoPanel(
            title = "Last heard",
            body = if (lastHeard.isBlank()) "Nothing yet. Tap Listen and speak." else lastHeard
        )
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoPanel(title = "Status", body = error ?: "")
        }
        Spacer(Modifier.height(12.dp))
        InfoPanel(title = "Wake / status", body = wakeStatus)
        Spacer(Modifier.height(12.dp))
        InfoPanel(
            title = "Planned next (voice)",
            body = "• Background wake service (permission-gated)\n• Yoruba/English multilingual routing\n• Voice command routing to tasks/AI\n• Real-time waveform/voice activity"
        )
    }
}
