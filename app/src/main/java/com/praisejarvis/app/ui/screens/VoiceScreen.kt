package com.praisejarvis.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.praisejarvis.app.ui.theme.ArcCyan
import com.praisejarvis.app.ui.theme.JarvisBlack
import com.praisejarvis.app.ui.theme.TextPrimary
import com.praisejarvis.app.ui.theme.TextSecondary

@Composable
fun VoiceScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF02070D), JarvisBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("VOICE", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
        Spacer(Modifier.height(6.dp))
        Text("Speech Architecture", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "Foundation phase: voice interfaces are defined, but live microphone capture and TTS playback are not enabled by fake controls.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        Spacer(Modifier.height(18.dp))
        InfoPanel(
            title = "Planned modules",
            body = "• Speech-to-text (wake word + command capture)\n• Text-to-speech response engine\n• Multilingual locale routing\n• Hands-free mode with explicit permission prompts"
        )
        Spacer(Modifier.height(12.dp))
        InfoPanel(
            title = "Permissions (declared)",
            body = "RECORD_AUDIO is declared for the voice phase. Runtime permission will be requested only when the user enables voice."
        )
    }
}
