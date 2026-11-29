package net.cculture.union

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

data class ProvenanceRow(val id: String, val at: Long, val kind: String, val detail: String)

class UnionDatabase(ctx: Context) : SQLiteOpenHelper(ctx, "union_v2.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE records (id TEXT PRIMARY KEY, kind TEXT NOT NULL, payload TEXT NOT NULL, updated_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE provenance (id TEXT PRIMARY KEY, at INTEGER NOT NULL, kind TEXT NOT NULL, detail TEXT NOT NULL)")
        db.execSQL("CREATE TABLE messages (id TEXT PRIMARY KEY, role TEXT NOT NULL, text TEXT NOT NULL, at INTEGER NOT NULL, model_id TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS messages (id TEXT PRIMARY KEY, role TEXT NOT NULL, text TEXT NOT NULL, at INTEGER NOT NULL, model_id TEXT)")
        }
    }

    fun listRecords(): List<UnionRecord> = readableDatabase.rawQuery("SELECT id,kind,payload,updated_at FROM records ORDER BY updated_at DESC", null).use { c ->
        List(c.count) { i ->
            c.moveToPosition(i)
            UnionRecord(c.getString(0), c.getString(1), JSONObject(c.getString(2)), c.getLong(3))
        }
    }

    fun applyRecords(incoming: List<UnionRecord>, replace: Boolean): ImportApplyReport = writableDatabase.run {
        beginTransaction()
        try {
            if (replace) execSQL("DELETE FROM records")
            var imported = 0
            var replaced = 0
            incoming.forEach { r ->
                val existed = if (replace) 0 else rawQuery("SELECT 1 FROM records WHERE id=?", arrayOf(r.id)).use { it.count }
                val cv = ContentValues().apply {
                    put("id", r.id)
                    put("kind", r.kind)
                    put("payload", r.payload.toString())
                    put("updated_at", r.updatedAtMs)
                }
                if (existed > 0) {
                    update("records", cv, "id=?", arrayOf(r.id))
                    replaced++
                } else {
                    insert("records", null, cv)
                    imported++
                }
            }
            val report = ImportApplyReport(true, imported, replaced, listRecords().size, if (replace) "Replaced local records with backup." else "Merged backup into local records.")
            setTransactionSuccessful()
            report
        } finally {
            endTransaction()
        }
    }

    fun appendProvenance(kind: String, detail: String) {
        writableDatabase.insert("provenance", null, ContentValues().apply {
            put("id", java.util.UUID.randomUUID().toString())
            put("at", System.currentTimeMillis())
            put("kind", kind)
            put("detail", detail)
        })
    }

    fun listProvenance(limit: Int = 20): List<ProvenanceRow> = readableDatabase.rawQuery("SELECT id,at,kind,detail FROM provenance ORDER BY at DESC LIMIT ?", arrayOf(limit.toString())).use { c ->
        List(c.count) { i -> c.moveToPosition(i); ProvenanceRow(c.getString(0), c.getLong(1), c.getString(2), c.getString(3)) }
    }

    fun appendMessage(role: String, text: String, modelId: String?) {
        writableDatabase.insert("messages", null, ContentValues().apply {
            put("id", java.util.UUID.randomUUID().toString())
            put("role", role)
            put("text", text)
            put("at", System.currentTimeMillis())
            put("model_id", modelId)
        })
    }

    fun listMessages(limit: Int = 50): List<Pair<String, String>> = readableDatabase.rawQuery(
        "SELECT role,text FROM messages WHERE id IN (SELECT id FROM messages ORDER BY at DESC LIMIT ?) ORDER BY at ASC",
        arrayOf(limit.toString())
    ).use { c -> List(c.count) { i -> c.moveToPosition(i); c.getString(0) to c.getString(1) } }
}
