package com.praisejarvis.app.feature.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.praisejarvis.app.core.ai.AiMessage
import com.praisejarvis.app.core.ai.HttpAiBackend
import com.praisejarvis.app.core.memory.LocalMemoryStore
import com.praisejarvis.app.core.settings.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatMsg(val role: String, val text: String)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = AppPrefs(app.applicationContext)
    private val memory = LocalMemoryStore(app.applicationContext)
    private val backend = HttpAiBackend({ prefs.aiEndpoint }, { prefs.aiApiKey })

    private val _messages = MutableStateFlow<List<ChatMsg>>(emptyList())
    val messages: StateFlow<List<ChatMsg>> = _messages.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _status = MutableStateFlow("Ready")
    val status: StateFlow<String> = _status.asStateFlow()

    fun send(text: String) {
        val t = text.trim()
        if (t.isBlank() || _busy.value) return
        val current = _messages.value + ChatMsg("user", t)
        _messages.value = current
        _busy.value = true
        _status.value = "Thinking..."
        viewModelScope.launch {
            val history = current.takeLast(12).map { AiMessage(it.role, it.text) }
            val result = backend.send(history)
            val reply = if (result.isSuccess) {
                result.getOrNull()?.text ?: localFallback(t, "Empty response")
            } else {
                localFallback(t, result.exceptionOrNull()?.message)
            }
            _messages.value = _messages.value + ChatMsg("assistant", reply)
            _status.value = if (result.isSuccess) "Online AI" else "Local fallback"
            memory.save("last_user", t)
            memory.save("last_reply", reply)
            _busy.value = false
        }
    }

    private fun localFallback(input: String, err: String?): String {
        val q = input.lowercase()
        return when {
            q.contains("hello") || q.contains("hi") || q.contains("bawo") -> "Hello. I am PraiseJarvis. Configure an AI endpoint in Settings for full intelligent responses. (Local fallback active${err?.let { ": $it" } ?: ""})"
            q.contains("time") -> "I can show device time from your phone system. For full assistant responses, set an AI endpoint in Settings."
            q.contains("who are you") -> "I am PraiseJarvis, your Android assistant foundation."
            else -> "I received: \"$input\". No AI backend is configured or reachable, so I'm using local fallback. Set an endpoint/key in Settings for real AI responses."
        }
    }
}
