package com.praisejarvis.app.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal configurable backend client. Endpoint/key are provided by user settings.
 * No secrets are stored in source code.
 */
class HttpAiBackend(
    private val endpointProvider: () -> String,
    private val apiKeyProvider: () -> String
) : AiBackend {
    override suspend fun send(messages: List<AiMessage>): Result<AiResponse> = withContext(Dispatchers.IO) {
        sendWithImage(messages, null)
    }

    suspend fun sendWithImage(messages: List<AiMessage>, imageDataUrl: String?): Result<AiResponse> = withContext(Dispatchers.IO) {
        val endpoint = endpointProvider().trim()
        if (endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("AI endpoint not configured. Set it in Settings."))
        try {
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                val key = apiKeyProvider().trim()
                if (key.isNotBlank()) setRequestProperty("Authorization", "Bearer $key")
            }
            val payload = JSONObject().apply {
                put("model", "openai")
                put("messages", JSONArray().apply {
                    messages.forEachIndexed { idx, m ->
                        put(JSONObject().apply {
                            put("role", m.role)
                            if (imageDataUrl != null && idx == messages.lastIndex && m.role == "user") {
                                val arr = JSONArray()
                                arr.put(JSONObject().apply { put("type", "text"); put("text", m.content) })
                                arr.put(JSONObject().apply {
                                    put("type", "image_url")
                                    put("image_url", JSONObject().apply { put("url", imageDataUrl) })
                                })
                                put("content", arr)
                            } else {
                                put("content", m.content)
                            }
                        })
                    }
                })
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream.bufferedReader().readText()
            if (code !in 200..299) return@withContext Result.failure(IllegalStateException("HTTP $code: $body"))
            val text = runCatching {
                val json = JSONObject(body)
                json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.takeIf { it.isNotBlank() }
                    ?: json.optString("text", body)
            }.getOrElse { body }
            Result.success(AiResponse(text))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
