package net.cculture.union

import android.content.Context

object ProvenanceLedger {
    fun record(ctx: Context, entry: ProvenanceEntry) {
        val detail = buildString {
            append(entry.kind)
            entry.modelId?.let { append(" model=").append(it) }
            entry.evidence?.let { append(" evidence=").append(it) }
            append(" ").append(entry.detail)
        }
        UnionDatabase(ctx).appendProvenance(entry.kind, detail)
    }

    fun recent(ctx: Context, limit: Int = 20): List<ProvenanceEntry> =
        UnionDatabase(ctx).listProvenance(limit).map {
            ProvenanceEntry(id = it.id, at = it.at, kind = it.kind, modelId = null, evidence = null, detail = it.detail)
        }
}
