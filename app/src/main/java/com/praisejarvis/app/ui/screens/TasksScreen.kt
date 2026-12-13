package com.praisejarvis.app.ui.screens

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
    var goal by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf(listOf<UiTaskStep>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF02070D), JarvisBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("TASKS", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
        Spacer(Modifier.height(6.dp))
        Text("Planning & Execution", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "Create a simple on-device plan. Steps are user-confirmed; no hidden device actions are executed.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = goal,
            onValueChange = { goal = it },
            label = { Text("What do you want to do?") },
            modifier = Modifier.fillMaxWidth()
        )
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
    }
}
