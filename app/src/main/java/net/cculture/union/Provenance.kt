package net.cculture.union

import java.util.UUID

data class ProvenanceEntry(
    val id: String = UUID.randomUUID().toString(),
    val at: Long = System.currentTimeMillis(),
    val kind: String,
    val modelId: String?,
    val evidence: String?,
    val detail: String
)
