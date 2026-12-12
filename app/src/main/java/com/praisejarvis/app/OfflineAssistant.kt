package com.praisejarvis.app

import android.os.Handler
import android.os.Looper
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Optional, fully on-device text assistant. The model is downloaded only after
 * the user taps the download control and is stored in app-private filesDir.
 * One executor exclusively owns the Engine and Conversation.
 */
class OfflineAssistant(
    private val filesDir: File,
    private val onStatus: (String, Boolean) -> Unit
) {
    companion object {
        private const val MODEL_NAME = "Qwen3-0.6B.litertlm"
        private const val MODEL_URL =
            "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/e6687177e00897731e7716267eebd4eba0dde7c2/Qwen3-0.6B.litertlm"
        private const val MIN_MODEL_BYTES = 500L * 1024L * 1024L
        private const val MAX_MODEL_BYTES = 650L * 1024L * 1024L
        private const val MODEL_SHA256 = "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
    }

    private val engineExecutor = Executors.newSingleThreadExecutor()
    private val downloadExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var ready = false
    @Volatile private var downloading = false
    @Volatile private var closed = false
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private val modelFile = File(filesDir, MODEL_NAME)

    init {
        // A previously verified model remains installed across app launches.
        if (modelFile.isFile) {
            downloading = true
            publish("Checking installed offline model integrity…", false)
            engineExecutor.execute {
                if (closed) return@execute
                if (hasValidModel(modelFile)) {
                    publish("Offline model verified. Initialising on-device AI…", false)
                    initialiseEngine()
                } else {
                    modelFile.delete()
                    downloading = false
                    publish("The installed offline model failed its integrity check. Download it again to use offline AI.", false)
                }
            }
        }
    }

    val isReady: Boolean get() = ready
    val isDownloading: Boolean get() = downloading

    private fun publish(message: String, available: Boolean = ready) {
        if (closed) return
        mainHandler.post { if (!closed) onStatus(message, available) }
    }

    private fun hasValidModel(file: File): Boolean {
        if (!file.isFile || file.length() !in MIN_MODEL_BYTES..MAX_MODEL_BYTES) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                if (closed) return false
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actualHash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return actualHash.equals(MODEL_SHA256, ignoreCase = true)
    }

    fun downloadAndLoad() {
        if (closed || ready || downloading) return
        downloading = true
        publish("Preparing offline AI download…", false)
        downloadExecutor.execute {
            val partial = File(filesDir, "$MODEL_NAME.part")
            try {
                if (!hasValidModel(modelFile)) {
                    if (modelFile.exists()) modelFile.delete()
                    partial.delete()
                    val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20000
                        readTimeout = 60000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "PraiseJarvis-Android/1.2")
                    }
                    try {
                        val code = connection.responseCode
                        if (code !in 200..299) throw IllegalStateException("Model host returned HTTP $code.")
                        val expected = connection.contentLengthLong
                        if (expected !in MIN_MODEL_BYTES..MAX_MODEL_BYTES) {
                            throw IllegalStateException("Unexpected model file size. Download cancelled to protect storage.")
                        }
                        connection.inputStream.use { input ->
                            partial.outputStream().buffered().use { output ->
                                val buffer = ByteArray(1024 * 1024)
                                var total = 0L
                                var lastUpdate = 0L
                                while (true) {
                                    if (closed || Thread.currentThread().isInterrupted) {
                                        throw InterruptedException("Offline model download cancelled.")
                                    }
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    total += count
                                    val now = System.currentTimeMillis()
                                    if (now - lastUpdate >= 500L) {
                                        val percent = (total * 100L / expected).toInt().coerceIn(0, 100)
                                        publish("Downloading offline AI model: $percent% • ${total / (1024L * 1024L)} MB of ${expected / (1024L * 1024L)} MB", false)
                                        lastUpdate = now
                                    }
                                }
                                output.flush()
                                if (total != expected) throw IllegalStateException("Model download was incomplete. Please retry.")
                            }
                        }
                    } finally {
                        connection.disconnect()
                    }
                    publish("Verifying offline model integrity…", false)
                    if (!hasValidModel(partial)) {
                        throw IllegalStateException("Model size or SHA-256 checksum did not match. The download was rejected.")
                    }
                    if (modelFile.exists()) modelFile.delete()
                    if (!partial.renameTo(modelFile)) throw IllegalStateException("Could not save the model in app storage.")
                }
                if (closed) return@execute
                publish("Model downloaded. Initialising on-device AI…", false)
                engineExecutor.execute { if (!closed) initialiseEngine() }
            } catch (error: Exception) {
                partial.delete()
                downloading = false
                if (!closed && error !is InterruptedException) publish("Offline AI download failed: ${error.message ?: "unknown error"}. You can retry.", false)
            }
        }
    }

    private fun initialiseEngine() {
        var candidate: Engine? = null
        try {
            candidate = Engine(
                EngineConfig(modelPath = modelFile.absolutePath, cacheDir = File(filesDir, "litert-cache").absolutePath)
            )
            candidate.initialize()
            val newConversation = candidate.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(
                        "You are PraiseJarvis, a calm, helpful Android personal assistant. " +
                            "Be concise, honest about limitations, and never claim to have performed an action you did not perform. " +
                            "Ask for confirmation before consequential actions. This is an offline text-only model."
                    )
                )
            )
            engine = candidate
            conversation = newConversation
            ready = true
            downloading = false
            publish("OFFLINE AI READY • Running privately on this device.", true)
        } catch (error: Exception) {
            // Do not close an Engine whose initialize() failed; LiteRT-LM documents that as unsafe.
            if (candidate != null && engine == null) {
                // Candidate is intentionally left for process cleanup if initialization failed.
            }
            downloading = false
            ready = false
            publish("Model is present but could not initialise: ${error.message ?: "device compatibility issue"}. Cloud AI remains available.", false)
        }
    }

    fun send(message: String, language: String, onReply: (String) -> Unit) {
        if (closed || !ready) return
        engineExecutor.execute {
            try {
                val prompt = "Reply in $language unless I request another language.\n\n$message"
                val reply = checkNotNull(conversation).sendMessage(prompt).toString()
                mainHandler.post { onReply(reply) }
            } catch (error: Exception) {
                mainHandler.post { onReply("Offline AI encountered an error: ${error.message ?: "unknown error"}. You can switch back to community AI.") }
            }
        }
    }

    fun close() {
        if (closed) return
        closed = true
        ready = false
        downloading = false
        downloadExecutor.shutdownNow()
        engineExecutor.execute {
            try { conversation?.close() } catch (_: Exception) {}
            conversation = null
            try { engine?.close() } catch (_: Exception) {}
            engine = null
            engineExecutor.shutdown()
        }
    }
}
