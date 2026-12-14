package com.praisejarvis.app.ui.screens

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.praisejarvis.app.core.memory.LocalMemoryStore
import com.praisejarvis.app.core.settings.AppPrefs
import com.praisejarvis.app.ui.theme.ArcCyan
import com.praisejarvis.app.ui.theme.JarvisBlack
import com.praisejarvis.app.ui.theme.JarvisPanel
import com.praisejarvis.app.ui.theme.JarvisPanelBorder
import com.praisejarvis.app.ui.theme.TextPrimary
import com.praisejarvis.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = remember { AppPrefs(context) }
    val memory = remember { LocalMemoryStore(context) }
    val scope = rememberCoroutineScope()
    var endpoint by remember { mutableStateOf(prefs.aiEndpoint) }
    var apiKey by remember { mutableStateOf(prefs.aiApiKey) }
    var language by remember { mutableStateOf(prefs.language) }
    var floatingAvatar by remember { mutableStateOf(prefs.floatingAvatarEnabled) }
    var avatarModelUri by remember { mutableStateOf(prefs.avatarModelUri) }
    var localModelUri by remember { mutableStateOf(prefs.localModelUri) }
    var status by remember { mutableStateOf("") }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { avatarModelUri = uri.toString(); prefs.avatarModelUri = avatarModelUri; status = "Avatar model selected." }
    }
    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { localModelUri = uri.toString(); prefs.localModelUri = localModelUri; status = "Local model selected." }
    }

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
        Text("User-controlled configuration. No private API keys are hardcoded in source.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        Spacer(Modifier.height(18.dp))

        Column(modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("AI backend (user-provided)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("Endpoint URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API key (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language code (en, yo, etc.)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Floating avatar (planned overlay)", color = TextSecondary, modifier = Modifier.weight(1f))
                Switch(checked = floatingAvatar, onCheckedChange = { floatingAvatar = it })
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                prefs.aiEndpoint = endpoint; prefs.aiApiKey = apiKey; prefs.language = language; prefs.floatingAvatarEnabled = floatingAvatar
                status = "Saved locally on this device."
            }) { Text("Save settings") }
        }

        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Import assets/models (for later)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { avatarPicker.launch(arrayOf("*/*")) }) { Text("Import 3D avatar model (.glb/.gltf)") }
            Text(if (avatarModelUri.isBlank()) "No avatar model imported." else "Avatar model: $avatarModelUri", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { modelPicker.launch(arrayOf("*/*")) }) { Text("Import local AI model file") }
            Text(if (localModelUri.isBlank()) "No local model imported." else "Local model: $localModelUri", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Memory controls", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text("Memory is local and user-controlled. You can clear it at any time.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Button(onClick = { scope.launch { memory.clearAll(); status = "Local memory cleared." } }) { Text("Clear local memory") }
        }

        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Permissions / services", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Open Accessibility settings") }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION)) }) { Text("Open Overlay permission") }
        }

        if (status.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            InfoPanel(title = "Status", body = status)
        }
    }
}
