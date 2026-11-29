package net.cculture.union

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class UnionRecord(val id: String, val kind: String, val payload: JSONObject, val updatedAtMs: Long)
data class ImportApplyReport(val ok: Boolean, val imported: Int, val replaced: Int, val total: Int, val message: String)

object RecordStore {
    private fun file(ctx: Context) = File(ctx.filesDir, "union_records.json")

    fun loadAll(ctx: Context): List<UnionRecord> {
        val f = file(ctx)
        if (!f.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                UnionRecord(o.getString("id"), o.optString("kind", "unknown"), o.optJSONObject("payload") ?: JSONObject(), o.optLong("updatedAtMs", 0L))
            }
        }.getOrDefault(emptyList())
    }

    fun saveAll(ctx: Context, records: List<UnionRecord>) {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(JSONObject().put("id", r.id).put("kind", r.kind).put("payload", r.payload).put("updatedAtMs", r.updatedAtMs))
        }
        file(ctx).writeText(arr.toString())
    }

    fun importBackupPayload(ctx: Context, payloadJson: String, replace: Boolean): ImportApplyReport {
        return runCatching {
            val p = JSONObject(payloadJson)
            if (p.optString("schema") != "union.backup.v1") return ImportApplyReport(false, 0, 0, 0, "Not a union.backup.v1 backup.")
            val incomingArr = p.optJSONArray("records") ?: JSONArray()
            val incoming = List(incomingArr.length()) { i ->
                val o = incomingArr.getJSONObject(i)
                val id = o.optString("id").ifBlank { "rec_${System.currentTimeMillis()}_$i" }
                UnionRecord(id, o.optString("type", o.optString("kind", "record")), o, o.optLong("updatedAt", o.optLong("createdAt", System.currentTimeMillis())))
            }
            if (replace) {
                saveAll(ctx, incoming)
                return ImportApplyReport(true, incoming.size, 0, incoming.size, "Replaced local records with backup.")
            }
            val existing = loadAll(ctx).toMutableList()
            var imported = 0; var replaced = 0
            incoming.forEach { rec ->
                val idx = existing.indexOfFirst { it.id == rec.id }
                if (idx >= 0) { existing[idx] = rec; replaced++ } else { existing.add(rec); imported++ }
            }
            saveAll(ctx, existing)
            ImportApplyReport(true, imported, replaced, existing.size, "Merged backup into local records.")
        }.getOrElse { e -> ImportApplyReport(false, 0, 0, 0, "Import failed: ${e.message}") }
    }
}
