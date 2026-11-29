use serde::{Deserialize, Serialize};
use serde_json::Value;

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ImportReport {
    pub ok: bool,
    pub schema: Option<String>,
    pub identity_present: bool,
    pub keyring_present: bool,
    pub records_count: usize,
    pub message: String,
}

pub fn validate_identity_keyring(identity_json: &str, keyring_json: &str) -> bool {
    let Ok(identity) = serde_json::from_str::<Value>(identity_json) else { return false };
    let Ok(keyring) = serde_json::from_str::<Value>(keyring_json) else { return false };
    let id = identity.get("id").and_then(|v| v.as_str()).unwrap_or("");
    let identity_id = keyring.get("identityId").and_then(|v| v.as_str()).unwrap_or("");
    !id.is_empty()
        && id == identity_id
        && identity.get("edPub").and_then(|v| v.as_str()).is_some_and(|s| !s.is_empty())
        && identity.get("xPub").and_then(|v| v.as_str()).is_some_and(|s| !s.is_empty())
        && keyring.get("edPriv").and_then(|v| v.as_str()).is_some_and(|s| !s.is_empty())
        && keyring.get("xPriv").and_then(|v| v.as_str()).is_some_and(|s| !s.is_empty())
}

pub fn inspect_backup_payload(payload_json: &str) -> ImportReport {
    let parsed: Result<Value, _> = serde_json::from_str(payload_json);
    let Ok(v) = parsed else {
        return ImportReport { ok: false, schema: None, identity_present: false, keyring_present: false, records_count: 0, message: "Invalid decrypted JSON payload.".to_string() };
    };
    let schema = v.get("schema").and_then(|s| s.as_str()).map(|s| s.to_string());
    if schema.as_deref() != Some("union.backup.v1") {
        return ImportReport { ok: false, schema, identity_present: false, keyring_present: false, records_count: 0, message: "Not a Union v0.1 backup (union.backup.v1).".to_string() };
    }
    let identity_present = v.get("identity").map(|x| !x.is_null()).unwrap_or(false);
    let keyring_present = v.get("keyring").map(|x| !x.is_null()).unwrap_or(false);
    let records_count = v.get("records").and_then(|r| r.as_array()).map(|a| a.len()).unwrap_or(0);
    ImportReport { ok: true, schema, identity_present, keyring_present, records_count, message: "Backup decrypted and inspected.".to_string() }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn validates_matching_identity_keyring() {
        let identity = r#"{"id":"did:union:abc","edPub":"ed","xPub":"x"}"#;
        let keyring = r#"{"identityId":"did:union:abc","edPriv":"edp","xPriv":"xp"}"#;
        assert!(validate_identity_keyring(identity, keyring));
    }

    #[test]
    fn rejects_mismatched_identity() {
        let identity = r#"{"id":"did:union:abc","edPub":"ed","xPub":"x"}"#;
        let keyring = r#"{"identityId":"did:union:other","edPriv":"edp","xPriv":"xp"}"#;
        assert!(!validate_identity_keyring(identity, keyring));
    }
}
