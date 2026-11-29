package net.cculture.union

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class RemoteSendResult(val ok: Boolean, val text: String, val detail: String)

object RemoteModelClient {
    fun validateEndpoint(endpoint: String): String? {
        val value = endpoint.trim()
        if (value.isBlank()) return "Endpoint required."
        if (!(value.startsWith("https://") || value.startsWith("http://"))) return "Endpoint must start with http:// or https://."
        return runCatching {
            val url = URL(value)
            if (url.host.isNullOrBlank()) return "Endpoint host missing."
            if (url.protocol == "http" && url.host !in setOf("localhost", "127.0.0.1", "10.0.2.2")) {
                return "Use https:// for external endpoints; plain http is only allowed for local loopback."
            }
            null
        }.getOrElse { "Invalid endpoint URL." }
    }

    fun sendChat(endpoint: String, modelId: String, apiKey: String, prompt: String): RemoteSendResult {
        validateEndpoint(endpoint)?.let { return RemoteSendResult(false, "Remote send blocked: $it", "validation") }
        if (modelId.isBlank()) return RemoteSendResult(false, "Remote send blocked: provider model id is required.", "validation")
        return runCatching {
            val conn = (URL(endpoint.trim()).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            }
            val body = JSONObject().apply {
                put("model", modelId.trim())
                put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
                put("temperature", 0.2)
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            if (code !in 200..299) {
                return RemoteSendResult(false, "Remote error $code", raw.take(300))
            }
            val json = JSONObject(raw)
            val text = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.takeIf { it.isNotBlank() }
                ?: json.optString("output_text").takeIf { it.isNotBlank() }
                ?: "Remote response received but no message content parsed."
            RemoteSendResult(true, text, "HTTP $code")
        }.getOrElse { e ->
            RemoteSendResult(false, "Remote send failed: ${e.message ?: "unknown error"}", e.javaClass.simpleName)
        }
    }
}
