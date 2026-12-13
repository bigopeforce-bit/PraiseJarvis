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
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF02070D), JarvisBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
        Spacer(Modifier.height(6.dp))
        Text("Privacy & Control", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "PraiseJarvis is designed to be user-controlled. This foundation declares permissions and architecture without collecting data or calling external AI services.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        Spacer(Modifier.height(18.dp))
        InfoPanel(
            title = "Foundation guarantees",
            body = "• No private API keys in source\n• No fake 'working' buttons\n• Permissions requested only when feature is enabled\n• Memory/AI integrations will be opt-in and transparent"
        )
        Spacer(Modifier.height(12.dp))
        InfoPanel(
            title = "Planned settings",
            body = "• Language & voice\n• AI backend endpoint/key (user-provided, not hardcoded)\n• Memory controls (view/clear/export)\n• Avatar & floating overlay controls\n• Permission management"
        )
    }
}
