package com.praisejarvis.app.feature.voice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.praisejarvis.app.core.voice.AndroidVoiceEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VoiceViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = AndroidVoiceEngine(app.applicationContext)
    val listening: StateFlow<Boolean> = engine.listening
    val speaking: StateFlow<Boolean> = engine.speaking
    val lastHeard: StateFlow<String> = engine.lastHeard
    val error: StateFlow<String?> = engine.error

    private val _continuous = MutableStateFlow(false)
    val continuous: StateFlow<Boolean> = _continuous.asStateFlow()
    private val _wakeStatus = MutableStateFlow("Wake word: \"Hey PraiseJarvis\" (while continuous)")
    val wakeStatus: StateFlow<String> = _wakeStatus.asStateFlow()
    private var restartJob: Job? = null
    private var lastWakeHandled = ""

    init {
        val lang = com.praisejarvis.app.core.settings.AppPrefs(app.applicationContext).language
        val locale = if (lang.isNotBlank()) java.util.Locale.forLanguageTag(lang) else java.util.Locale.getDefault()
        engine.initTts(locale)
        viewModelScope.launch {
            engine.listening.collect { isListening ->
                if (!isListening && _continuous.value) {
                    restartJob?.cancel()
                    restartJob = viewModelScope.launch {
                        delay(800)
                        if (_continuous.value) engine.startListening()
                    }
                }
            }
        }
        viewModelScope.launch {
            engine.lastHeard.collect { text ->
                if (!_continuous.value) return@collect
                val t = text.trim().lowercase()
                if (t.isBlank() || t == lastWakeHandled) return@collect
                if (t.contains("hey praise jarvis") || t.contains("praise jarvis") || t.contains("hey jarvis")) {
                    lastWakeHandled = t
                    _wakeStatus.value = "Wake word detected: $text"
                    engine.speak("Yes? I'm listening.")
                }
            }
        }
    }

    fun setContinuous(enabled: Boolean) {
        _continuous.value = enabled
        _wakeStatus.value = if (enabled) "Continuous listening active. Say \"Hey PraiseJarvis\"." else "Wake word: \"Hey PraiseJarvis\" (while continuous)"
        if (enabled) engine.startListening() else { restartJob?.cancel(); engine.stopListening() }
    }

    fun startListening() = engine.startListening()
    fun stopListening() { _continuous.value = false; restartJob?.cancel(); engine.stopListening() }
    fun speak(text: String) = engine.speak(text)
    fun stopSpeaking() = engine.stop()

    override fun onCleared() {
        restartJob?.cancel()
        engine.release()
        super.onCleared()
    }
}
