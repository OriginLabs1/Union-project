package net.cculture.union

import android.app.ActivityManager
import android.content.Context
import org.json.JSONObject

object DeviceBudget {
    fun budgetJson(ctx: Context): String {
        val manager = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return JSONObject()
            .put("total_ram_mb", (info.totalMem / (1024 * 1024)).toInt())
            .put("available_ram_mb", (info.availMem / (1024 * 1024)).toInt())
            .put("runtime", "llama_cpp")
            .toString()
    }

    fun gateJson(ctx: Context): String = UnionCoreBridge.inferenceGateJson(budgetJson(ctx))

    fun describe(ctx: Context): String {
        val gate = runCatching { JSONObject(gateJson(ctx)) }.getOrElse { JSONObject() }
        val allowed = gate.optBoolean("allowed")
        val reason = gate.optString("reason", "Rust gate unavailable")
        return if (allowed) "Budget OK · local runtime integrated · $reason" else "Budget blocked · $reason"
    }
}
