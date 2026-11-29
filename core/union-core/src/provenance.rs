use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum ProvenanceKind {
    ModelActivated,
    ModelActivationBlocked,
    MessageSentLocal,
    MessageSendBlocked,
    BackupInspected,
    BackupImported,
    IdentityCreated,
    IdentityCleared,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ProvenanceRecord {
    pub id: String,
    pub timestamp_ms: i64,
    pub kind: ProvenanceKind,
    pub model_id: Option<String>,
    pub evidence: Option<String>,
    pub detail: String,
}
