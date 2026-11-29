use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct StoredRecord {
    pub id: String,
    pub kind: String,
    pub payload_json: String,
    pub updated_at_ms: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq, Default)]
pub struct StorageReport {
    pub ok: bool,
    pub imported: usize,
    pub skipped: usize,
    pub replaced: usize,
    pub message: String,
}

/// Pure merge helper: merge imported records by id; replace wins on same id.
pub fn merge_records(existing: Vec<StoredRecord>, incoming: Vec<StoredRecord>) -> (Vec<StoredRecord>, StorageReport) {
    let mut out = existing;
    let mut imported = 0usize;
    let mut replaced = 0usize;
    for rec in incoming {
        if let Some(pos) = out.iter().position(|r| r.id == rec.id) {
            out[pos] = rec;
            replaced += 1;
        } else {
            out.push(rec);
            imported += 1;
        }
    }
    let report = StorageReport { ok: true, imported, skipped: 0, replaced, message: "Merge complete".to_string() };
    (out, report)
}
