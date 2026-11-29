package net.cculture.union

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class UnionRecord(val id: String, val kind: String, val payload: JSONObject, val updatedAtMs: Long)
data class ImportApplyReport(val ok: Boolean, val imported: Int, val replaced: Int, val total: Int, val message: String)

object RecordStore {
    private fun legacyFile(ctx: Context) = File(ctx.filesDir, "union_records.json")

    fun loadAll(ctx: Context): List<UnionRecord> {
        val db = UnionDatabase(ctx)
        val fromDb = db.listRecords()
        if (fromDb.isEmpty()) {
            val f = legacyFile(ctx)
            if (f.exists()) {
                val migrated = runCatching {
                    val arr = JSONArray(f.readText())
                    List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        UnionRecord(o.getString("id"), o.optString("kind", "unknown"), o.optJSONObject("payload") ?: JSONObject(), o.optLong("updatedAtMs", 0L))
                    }
                }.getOrDefault(emptyList())
                if (migrated.isNotEmpty()) { db.applyRecords(migrated, replace = false); return db.listRecords() }
            }
        }
        return fromDb
    }

    fun saveAll(ctx: Context, records: List<UnionRecord>) {
        UnionDatabase(ctx).applyRecords(records, replace = true)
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
            val db = UnionDatabase(ctx)
            val report = db.applyRecords(incoming, replace)
            db.appendProvenance("backup_import", "${report.message} (imported=${report.imported}, replaced=${report.replaced})")
            report
        }.getOrElse { e -> ImportApplyReport(false, 0, 0, 0, "Import failed: ${e.message}") }
    }
}
