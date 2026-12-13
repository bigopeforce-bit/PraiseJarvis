package com.praisejarvis.app.core.voice

/** Voice architecture stub. Real STT/TTS implementations are added in the voice phase. */
interface SpeechToTextEngine {
    fun startListening()
    fun stopListening()
}

interface TextToSpeechEngine {
    fun speak(text: String)
    fun stop()
}
