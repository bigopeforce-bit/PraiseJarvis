package com.praisejarvis.app.core.ai

data class AiMessage(val role: String, val content: String)
data class AiResponse(val text: String)

/** AI backend contract. No keys are stored in code; configuration is user-provided. */
interface AiBackend {
    suspend fun send(messages: List<AiMessage>): Result<AiResponse>
}
