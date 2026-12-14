package com.praisejarvis.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.praisejarvis.app.R
import com.praisejarvis.app.ui.navigation.PraiseDestination
import com.praisejarvis.app.ui.theme.ArcCyan
import com.praisejarvis.app.ui.theme.ArcCyanDim
import com.praisejarvis.app.ui.theme.ArcGold
import com.praisejarvis.app.ui.theme.JarvisBlack
import com.praisejarvis.app.ui.theme.JarvisPanel
import com.praisejarvis.app.ui.theme.JarvisPanelBorder
import com.praisejarvis.app.ui.theme.StatusOnline
import com.praisejarvis.app.ui.theme.StatusWarn
import com.praisejarvis.app.ui.theme.TextMuted
import com.praisejarvis.app.ui.theme.TextPrimary
import com.praisejarvis.app.ui.theme.TextSecondary
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.praisejarvis.app.feature.chat.ChatViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

@Composable
fun DashboardScreen(onNavigate: (PraiseDestination) -> Unit, chatVm: ChatViewModel = viewModel()) {
    val scroll = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF02070D), JarvisBlack, Color(0xFF07131D))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            HeaderBlock()
            Spacer(Modifier.height(18.dp))
            AvatarCoreCard()
            Spacer(Modifier.height(18.dp))
            StatusRow()
            Spacer(Modifier.height(20.dp))
            SectionTitle("SYSTEM MODULES")
            Spacer(Modifier.height(12.dp))
            ModuleGrid(onNavigate)
            Spacer(Modifier.height(20.dp))
            SectionTitle("FOUNDATION STATUS")
            Spacer(Modifier.height(12.dp))
            FoundationStatusCard()
            Spacer(Modifier.height(20.dp))
            SectionTitle("JARVIS CONSOLE")
            Spacer(Modifier.height(12.dp))
            ChatConsole(chatVm)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ChatConsole(vm: ChatViewModel) {
    val messages by vm.messages.collectAsState()
    val busy by vm.busy.collectAsState()
    val status by vm.status.collectAsState()
    var input by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JarvisPanel)
            .border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text("Status: $status", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
        Spacer(Modifier.height(8.dp))
        if (messages.isEmpty()) {
            Text("Ask PraiseJarvis something. Configure AI endpoint in Settings for full online AI.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        } else {
            messages.takeLast(6).forEach { msg ->
                val isUser = msg.role == "user"
                Text(if (isUser) "You" else "PraiseJarvis", color = if (isUser) ArcGold else ArcCyan, style = MaterialTheme.typography.labelMedium)
                Text(msg.text, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
            }
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Talk to PraiseJarvis") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val prompt = input.ifBlank { "Describe this image and what you see." }
                input = ""
                vm.sendWithImageUri(prompt, uri)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { val t = input; input = ""; vm.send(t) }, enabled = !busy) {
                Text(if (busy) "Thinking..." else "Send")
            }
            Button(onClick = { imagePicker.launch("image/*") }, enabled = !busy) {
                Text("Image+Ask")
            }
        }
    }
}

@Composable
private fun HeaderBlock() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column {
            Text(
                text = "PRAISEJARVIS",
                style = MaterialTheme.typography.labelMedium,
                color = ArcCyan
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Command Dashboard",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Premium native foundation • Android 10+",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(StatusOnline)
        )
    }
}

@Composable
private fun AvatarCoreCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1A28), Color(0xFF08111A))
                )
            )
            .border(1.dp, JarvisPanelBorder, RoundedCornerShape(28.dp))
            .padding(18.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Badge("CORE ONLINE", ArcCyan)
                Badge("AVATAR PRESERVED", ArcGold)
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF040A10))
                    .border(1.dp, ArcCyanDim, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.avatar_live),
                    contentDescription = "PraiseJarvis avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xAA02070D)),
                                startY = 300f
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text("PRAISEJARVIS CORE", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                    Text(
                        "Visual identity preserved. Animated core active; full 3D runtime lands next.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusRow() {
    val context = LocalContext.current
    val battery = remember {
        val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level >= 0 && scale > 0) (level * 100 / scale) else -1
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusChip("VOICE", "Basic live", ArcCyan, Modifier.weight(1f))
        StatusChip("AI", "Configurable", StatusWarn, Modifier.weight(1f))
        StatusChip("BATTERY", if (battery >= 0) "$battery%" else "Unknown", StatusOnline, Modifier.weight(1f))
    }
}

@Composable
private fun StatusChip(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisPanel)
            .border(1.dp, JarvisPanelBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = color)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = ArcCyan)
}

@Composable
private fun ModuleGrid(onNavigate: (PraiseDestination) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModuleCard("Avatar", "3D presence & floating mode", Icons.Filled.Memory, ArcCyan, Modifier.weight(1f)) { onNavigate(PraiseDestination.Avatar) }
            ModuleCard("Voice", "STT / TTS pipeline", Icons.Filled.GraphicEq, ArcGold, Modifier.weight(1f)) { onNavigate(PraiseDestination.Voice) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModuleCard("Tasks", "Planning & execution", Icons.AutoMirrored.Filled.ListAlt, ArcCyan, Modifier.weight(1f)) { onNavigate(PraiseDestination.Tasks) }
            ModuleCard("Settings", "Permissions & privacy", Icons.Filled.Settings, ArcGold, Modifier.weight(1f)) { onNavigate(PraiseDestination.Settings) }
        }
    }
}

@Composable
private fun ModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(JarvisPanel)
            .border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
private fun FoundationStatusCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JarvisPanel)
            .border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        StatusLine("Gradle / AGP / Kotlin", "Configured", StatusOnline)
        StatusLine("Compose dashboard", "Implemented", StatusOnline)
        StatusLine("Navigation", "Implemented", StatusOnline)
        StatusLine("GitHub Actions APK build", "Configured in repo", StatusOnline)
        StatusLine("Voice (STT/TTS)", "Basic live implementation", StatusOnline)
        StatusLine("AI / 3D / tasks", "Architecture stubs (next phases)", StatusWarn)
    }
}

@Composable
private fun StatusLine(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}
