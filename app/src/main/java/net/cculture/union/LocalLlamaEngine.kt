package net.cculture.union

import android.content.Context
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

data class LocalCompletion(
    val text: String,
    val tokensGenerated: Int,
    val tokensPerSecond: Float,
)

object LocalLlamaEngine {
    private val mutex = Mutex()
    @Volatile private var model: LlamaModel? = null
    @Volatile private var path: String? = null

    fun isLoaded(path: String): Boolean = this.path == path && model?.isLoaded == true

    fun systemInfo(): String = runCatching { Llama.getSystemInfo() }.getOrDefault("Unavailable")

    suspend fun load(path: String, maxModelBytes: Long): Result<String> = mutex.withLock {
        releaseLocked()
        val file = File(path)
        if (!file.exists()) return@withLock Result.failure(IllegalArgumentException("GGUF file missing"))
        if (maxModelBytes > 0 && file.length() > maxModelBytes) {
            return@withLock Result.failure(IllegalArgumentException("Model is larger than the device budget"))
        }
        runCatching {
            val config = LlamaConfig(
                contextSize = 2048,
                threads = 4,
                gpuLayers = 0,
                temperature = 0.2f,
                topP = 0.9f,
                topK = 40,
                seed = -1,
            )
            model = Llama.loadModel(path, config)
            this.path = path
            "Loaded ${file.length() / (1024 * 1024)} MB"
        }
    }

    suspend fun complete(prompt: String, maxTokens: Int = 256): Result<LocalCompletion> = mutex.withLock {
        val loaded = model ?: return@withLock Result.failure(IllegalStateException("No model loaded"))
        runCatching {
            val r = Llama.complete(loaded, prompt = prompt, maxTokens = maxTokens)
            LocalCompletion(r.text, r.tokensGenerated, r.tokensPerSecond)
        }
    }

    suspend fun release() = mutex.withLock { releaseLocked() }

    private fun releaseLocked() {
        model?.let { runCatching { Llama.releaseModel(it) } }
        model = null
        path = null
    }
}
