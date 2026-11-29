package net.cculture.union

import android.content.Context
import org.json.JSONObject

data class ActiveModel(val id: String, val endpoint: String?)

object ModelStore {
    private const val PREF = "union_model_store"
    private const val KEY = "active_model"

    fun save(ctx: Context, model: ActiveModel) {
        val obj = JSONObject().put("id", model.id).put("endpoint", model.endpoint)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, obj.toString()).apply()
    }

    fun load(ctx: Context): ActiveModel? {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            ActiveModel(o.optString("id"), o.optString("endpoint").takeIf { it.isNotBlank() })
        }.getOrNull()
    }
}
