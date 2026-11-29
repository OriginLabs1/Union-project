package net.cculture.union

import android.content.Context
import org.json.JSONObject

data class RemoteConfig(val endpoint: String, val model: String, val consented: Boolean = false)

object RemoteModelConfigStore {
    private const val PREF = "union_remote_model"
    private const val KEY = "config"

    fun load(ctx: Context): RemoteConfig {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return RemoteConfig("", "")
        return runCatching {
            val o = JSONObject(raw)
            RemoteConfig(o.optString("endpoint"), o.optString("model"), o.optBoolean("consented"))
        }.getOrDefault(RemoteConfig("", ""))
    }

    fun save(ctx: Context, cfg: RemoteConfig) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, JSONObject()
            .put("endpoint", cfg.endpoint)
            .put("model", cfg.model)
            .put("consented", cfg.consented)
            .toString()).apply()
    }
}
