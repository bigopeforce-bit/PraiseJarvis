package com.praisejarvis.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.praisejarvis.app.ui.theme.ArcCyan
import com.praisejarvis.app.ui.theme.JarvisBlack
import com.praisejarvis.app.ui.theme.JarvisPanel
import com.praisejarvis.app.ui.theme.JarvisPanelBorder
import com.praisejarvis.app.ui.theme.TextPrimary
import com.praisejarvis.app.ui.theme.TextSecondary

data class UiTaskStep(val text: String, val done: Boolean = false)

@Composable
fun TasksScreen() {
    val context = LocalContext.current
    var goal by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf(listOf<UiTaskStep>()) }
    var status by remember { mutableStateOf("Ready") }
    var url by remember { mutableStateOf("https://google.com") }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        status = if (result.resultCode == Activity.RESULT_OK) "Camera returned a result (photo capture flow completed)." else "Camera cancelled."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF02070D), JarvisBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("TASKS", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
        Spacer(Modifier.height(6.dp))
        Text("Planning & Automation", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "Real Android intents (user-confirmed). No fake success claims.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("What do you want to do?") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            val g = goal.trim()
            steps = if (g.isBlank()) emptyList() else listOf(
                UiTaskStep("Understand goal: $g"),
                UiTaskStep("Check required permission/access (ask user first)"),
                UiTaskStep("Prepare the action plan"),
                UiTaskStep("Execute only with user confirmation"),
                UiTaskStep("Report result and save to memory (if enabled)")
            )
            status = if (g.isBlank()) "Enter a goal." else "Plan created."
        }) { Text("Create plan") }

        if (steps.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(12.dp)
            ) {
                Text("Plan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Checkbox(checked = step.done, onCheckedChange = { checked ->
                            steps = steps.toMutableList().also { it[index] = it[index].copy(done = checked) }
                        })
                        Text(step.text, color = if (step.done) TextSecondary else TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Column(modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Real actions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Website URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onSuccess { status = "Opened browser intent." }.onFailure { status = "Failed: ${it.message}" } }) { Text("Open URL") }
                Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }.onSuccess { status = "Opened Settings." }.onFailure { status = "Failed: ${it.message}" } }) { Text("Settings") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { runCatching { context.startActivity(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, 60).putExtra(AlarmClock.EXTRA_MESSAGE, "PraiseJarvis timer").putExtra(AlarmClock.EXTRA_SKIP_UI, false)) }.onSuccess { status = "Opened timer intent." }.onFailure { status = "Failed: ${it.message}" } }) { Text("1-min timer") }
                Button(onClick = { runCatching { cameraLauncher.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE)) }.onSuccess { status = "Opened camera." }.onFailure { status = "Failed: ${it.message}" } }) { Text("Camera") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL)) }.onSuccess { status = "Opened dialer (no number/call placed)." }.onFailure { status = "Failed: ${it.message}" } }) { Text("Dialer") }
                Button(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:"))) }.onSuccess { status = "Opened SMS app (no message sent)." }.onFailure { status = "Failed: ${it.message}" } }) { Text("SMS") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.fillMaxWidth().background(JarvisPanel, RoundedCornerShape(18.dp)).border(1.dp, JarvisPanelBorder, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Accessibility actions (requires service enabled)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val svc = com.praisejarvis.app.core.automation.PraiseAccessibilityService.instance
                    status = if (svc == null) "Accessibility service not enabled." else if (svc.doBack()) "Back action sent." else "Back action failed."
                }) { Text("Back") }
                Button(onClick = {
                    val svc = com.praisejarvis.app.core.automation.PraiseAccessibilityService.instance
                    status = if (svc == null) "Accessibility service not enabled." else if (svc.doHome()) "Home action sent." else "Home action failed."
                }) { Text("Home") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Last seen package: ${com.praisejarvis.app.core.automation.PraiseAccessibilityService.lastPackage.ifBlank { "(none yet)" }}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        InfoPanel(title = "Status", body = status)
    }
}
