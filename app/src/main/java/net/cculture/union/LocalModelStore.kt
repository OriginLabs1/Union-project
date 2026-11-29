package net.cculture.union

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class LocalModelState(
    val uri: String? = null,
    val name: String? = null,
    val sizeBytes: Long = 0L,
    val sha256: String? = null,
    val expectedSha256: String = "",
    val installed: Boolean = false,
)

object LocalModelStore {
    private const val PREF = "union_local_model"
    private const val KEY = "state"

    fun modelFile(ctx: Context): File = File(ctx.filesDir, "models/model.gguf")

    fun load(ctx: Context): LocalModelState {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return LocalModelState()
        return runCatching {
            val o = JSONObject(raw)
            LocalModelState(
                uri = o.optString("uri").takeIf { it.isNotBlank() },
                name = o.optString("name").takeIf { it.isNotBlank() },
                sizeBytes = o.optLong("sizeBytes"),
                sha256 = o.optString("sha256").takeIf { it.isNotBlank() },
                expectedSha256 = o.optString("expectedSha256"),
                installed = o.optBoolean("installed"),
            )
        }.getOrDefault(LocalModelState())
    }

    fun save(ctx: Context, state: LocalModelState) {
        val o = JSONObject()
            .put("uri", state.uri ?: "")
            .put("name", state.name ?: "")
            .put("sizeBytes", state.sizeBytes)
            .put("sha256", state.sha256 ?: "")
            .put("expectedSha256", state.expectedSha256)
            .put("installed", state.installed)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, o.toString()).apply()
    }

    fun clear(ctx: Context) {
        modelFile(ctx).delete()
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    fun import(ctx: Context, uri: Uri): LocalModelState {
        val file = modelFile(ctx)
        file.parentFile?.mkdirs()
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        val buffer = ByteArray(256 * 1024)
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file, false).use { output ->
                while (true) {
                    val n = input.read(buffer)
                    if (n <= 0) break
                    output.write(buffer, 0, n)
                    digest.update(buffer, 0, n)
                    size += n
                }
            }
        } ?: error("Could not open selected GGUF file.")
        val state = LocalModelState(
            uri = uri.toString(),
            name = displayName(ctx, uri) ?: file.name,
            sizeBytes = size,
            sha256 = digest.digest().joinToString("") { "%02x".format(it) },
            installed = false,
        )
        save(ctx, state)
        return state
    }

    private fun displayName(ctx: Context, uri: Uri): String? =
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
        }
}
