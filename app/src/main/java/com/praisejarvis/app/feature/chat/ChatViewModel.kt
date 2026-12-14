package com.praisejarvis.app.feature.chat

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.Settings
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.praisejarvis.app.core.ai.AiMessage
import com.praisejarvis.app.core.ai.HttpAiBackend
import com.praisejarvis.app.core.memory.LocalMemoryStore
import com.praisejarvis.app.core.settings.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatMsg(val role: String, val text: String)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val appCtx = app.applicationContext
    private val prefs = AppPrefs(appCtx)
    private val memory = LocalMemoryStore(appCtx)
    private val backend = HttpAiBackend({ prefs.aiEndpoint }, { prefs.aiApiKey })

    private val _messages = MutableStateFlow<List<ChatMsg>>(emptyList())
    val messages: StateFlow<List<ChatMsg>> = _messages.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _status = MutableStateFlow("Ready (online AI configured, offline commands available)")
    val status: StateFlow<String> = _status.asStateFlow()

    init {
        viewModelScope.launch {
            val last = memory.get("last_reply")
            if (!last.isNullOrBlank()) {
                _messages.value = listOf(ChatMsg("assistant", "Memory restored: $last"))
            }
        }
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isBlank() || _busy.value) return
        val current = _messages.value + ChatMsg("user", t)
        _messages.value = current
        runSend(current, t, null)
    }

    fun sendWithImageUri(prompt: String, imageUri: Uri) {
        if (_busy.value) return
        val t = prompt.trim().ifBlank { "Describe this image." }
        val current = _messages.value + ChatMsg("user", "[Image] $t")
        _messages.value = current
        _busy.value = true
        _status.value = "Reading image..."
        viewModelScope.launch {
            val dataUrl = withContext(Dispatchers.IO) {
                try {
                    val bytes = appCtx.contentResolver.openInputStream(imageUri)?.use { it.readBytes() } ?: return@withContext null
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    "data:image/jpeg;base64,$b64"
                } catch (_: Exception) { null }
            }
            if (dataUrl == null) {
                _messages.value = _messages.value + ChatMsg("assistant", "Could not read the image.")
                _busy.value = false
                _status.value = "Ready"
                return@launch
            }
            runSend(current, t, dataUrl)
        }
    }

    private fun runSend(current: List<ChatMsg>, userText: String, imageDataUrl: String?) {
        _busy.value = true
        _status.value = "Thinking..."
        viewModelScope.launch {
            val local = if (imageDataUrl == null) tryLocalCommand(userText) else null
            val reply: String
            if (local != null) {
                reply = local
                _status.value = "Local/offline action"
            } else {
                val history = current.takeLast(12).map { AiMessage(it.role, it.text) }
                val result = backend.sendWithImage(history, imageDataUrl)
                reply = if (result.isSuccess) {
                    result.getOrNull()?.text ?: localFallback(userText, "Empty response")
                } else {
                    localFallback(userText, result.exceptionOrNull()?.message)
                }
                _status.value = if (result.isSuccess) "Online AI" else "Local fallback"
            }
            _messages.value = _messages.value + ChatMsg("assistant", reply)
            memory.save("last_user", userText)
            memory.save("last_reply", reply)
            _busy.value = false
        }
    }

    private fun tryLocalCommand(input: String): String? {
        val q = input.lowercase().trim()
        return when {
            q == "date" || q.contains("what date") || q.contains("today") -> {
                val now = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date())
                "Today: $now"
            }
            q == "time" || q.contains("what time") || q.contains("current time") -> {
                val now = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                "Current device time: $now"
            }
            q.contains("battery") -> {
                val i = appCtx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
                "Battery: ${if (pct >= 0) "$pct%" else "unknown"}"
            }
            q.startsWith("open ") && q.contains("settings") -> {
                runCatching { appCtx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .fold(onSuccess = { "Opened Android Settings." }, onFailure = { "Could not open Settings: ${it.message}" })
            }
            q.startsWith("open url ") || q.startsWith("open http") -> {
                val url = input.substringAfter("open url ").substringAfter("open ").trim()
                runCatching { appCtx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .fold(onSuccess = { "Opened URL: $url" }, onFailure = { "Could not open URL: ${it.message}" })
            }
            q.startsWith("set timer") -> {
                val secs = Regex("(\\d+)").find(q)?.groupValues?.get(1)?.toIntOrNull() ?: 60
                runCatching {
                    appCtx.startActivity(Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, secs)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, "PraiseJarvis timer")
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.fold(onSuccess = { "Opened timer intent for $secs seconds." }, onFailure = { "Could not set timer: ${it.message}" })
            }
            q.startsWith("search ") -> {
                val query = input.substringAfter("search ").trim()
                val url = "https://www.google.com/search?q=" + Uri.encode(query)
                runCatching { appCtx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .fold(onSuccess = { "Opened web search for: $query" }, onFailure = { "Could not open search: ${it.message}" })
            }
            q.startsWith("note ") -> {
                val note = input.substringAfter("note ").trim()
                kotlinx.coroutines.runBlocking { memory.save("note_${System.currentTimeMillis()}", note); memory.save("last_note", note) }
                "Saved note locally: $note"
            }
            q == "last note" || q.contains("show note") -> {
                val note = kotlinx.coroutines.runBlocking { memory.get("last_note") }
                if (note.isNullOrBlank()) "No saved note yet." else "Last note: $note"
            }
            q.contains("daily briefing") || q.contains("briefing") -> {
                val i = appCtx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
                val now = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                val lastNote = kotlinx.coroutines.runBlocking { memory.get("last_note") }
                "Briefing: $now. Battery ${if (pct>=0) "$pct%" else "unknown"}. ${if (lastNote.isNullOrBlank()) "No saved notes." else "Last note: $lastNote"}"
            }
            else -> null
        }
    }

    private fun localFallback(input: String, err: String?): String {
        val q = input.lowercase()
        return when {
            q.contains("hello") || q.contains("hi") || q.contains("bawo") -> "Hello. I am PraiseJarvis. I can handle local commands (time, date, battery, open settings, open url ..., set timer N, search ..., note ...). Configure an AI endpoint in Settings for full AI chat."
            q.contains("who are you") -> "I am PraiseJarvis, your Android assistant."
            else -> "I received: \"$input\". No AI backend is configured/reachable (${err ?: "no endpoint"}). Try local commands or set an AI endpoint in Settings."
        }
    }
}
