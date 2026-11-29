package net.cculture.union

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class RemoteSendResult(val ok: Boolean, val text: String, val detail: String)

object RemoteModelClient {
    fun sendChat(endpoint: String, modelId: String, prompt: String): RemoteSendResult {
        return runCatching {
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            val body = JSONObject().apply {
                put("model", modelId.ifBlank { "gpt-3.5-turbo" })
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
