package com.praisejarvis.app.feature.voice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.praisejarvis.app.core.voice.AndroidVoiceEngine
import kotlinx.coroutines.flow.StateFlow

class VoiceViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = AndroidVoiceEngine(app.applicationContext)
    val listening: StateFlow<Boolean> = engine.listening
    val speaking: StateFlow<Boolean> = engine.speaking
    val lastHeard: StateFlow<String> = engine.lastHeard
    val error: StateFlow<String?> = engine.error

    init { engine.initTts() }

    fun startListening() = engine.startListening()
    fun stopListening() = engine.stopListening()
    fun speak(text: String) = engine.speak(text)
    fun stopSpeaking() = engine.stop()

    override fun onCleared() {
        engine.release()
        super.onCleared()
    }
}
