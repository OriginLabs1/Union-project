uniffi::setup_scaffolding!();

pub mod agents;
pub mod import;
pub mod inference;
pub mod lifecycle;
pub mod models;
pub mod p2p;
pub mod provenance;
pub mod storage;

use serde::{Deserialize, Serialize};

pub use agents::*;
pub use import::*;
pub use inference::*;
pub use lifecycle::*;
pub use models::*;
pub use p2p::*;
pub use provenance::*;
pub use storage::*;

#[derive(Debug, Clone, Serialize, Deserialize, uniffi::Record)]
pub struct CoreStatus {
    pub version: String,
    pub rust_core: bool,
    pub model_catalog_count: u32,
}

#[uniffi::export]
pub fn core_status() -> CoreStatus {
    CoreStatus {
        version: env!("CARGO_PKG_VERSION").to_string(),
        rust_core: true,
        model_catalog_count: default_catalog().len() as u32,
    }
}

#[uniffi::export]
pub fn model_catalog_json() -> String {
    catalog_json()
}

#[uniffi::export]
pub fn can_activate_model(id: String) -> bool {
    default_catalog().iter().find(|p| p.id == id).map(can_activate).unwrap_or(false)
}

#[uniffi::export]
pub fn evaluate_agent_actions_json(actions_json: String) -> String {
    serde_json::to_string(&agents::evaluate_actions(&actions_json)).unwrap_or_else(|_| "{\"valid\":false,\"message\":\"serialize error\"}".to_string())
}

#[uniffi::export]
pub fn inference_gate_json(budget_json: String) -> String {
    match serde_json::from_str::<inference::DeviceBudget>(&budget_json) {
        Ok(b) => serde_json::to_string(&inference::infer_gate(b)).unwrap_or_else(|_| "{\"allowed\":false,\"reason\":\"serialize error\"}".to_string()),
        Err(e) => format!("{{\"allowed\":false,\"reason\":\"invalid budget: {}\"}}", e),
    }
}

#[uniffi::export]
pub fn agent_loop_contract_json() -> String {
    let actions = agents::canonical_actions();
    let json = serde_json::to_string(&actions).unwrap_or_else(|_| "[]".to_string());
    evaluate_agent_actions_json(json)
}

#[uniffi::export]
pub fn validate_identity_keyring_json(identity_json: String, keyring_json: String) -> bool {
    import::validate_identity_keyring(&identity_json, &keyring_json)
}

#[uniffi::export]
pub fn model_lifecycle_contract_json() -> String {
    let remote = decide("remote.openai-compatible", &LifecycleState::Catalog, &LifecycleAction::Discover);
    serde_json::to_string(&remote).unwrap_or_else(|_| "{\"allowed\":false,\"reason\":\"serialize error\"}".to_string())
}

#[derive(Debug, Clone, Serialize, Deserialize, uniffi::Record)]
pub struct BackupInspection {
    pub ok: bool,
    pub schema: Option<String>,
    pub identity_present: bool,
    pub keyring_present: bool,
    pub records_count: u32,
    pub message: String,
}

#[uniffi::export]
pub fn inspect_backup_payload(payload_json: String) -> BackupInspection {
    let r = import::inspect_backup_payload(&payload_json);
    BackupInspection {
        ok: r.ok,
        schema: r.schema,
        identity_present: r.identity_present,
        keyring_present: r.keyring_present,
        records_count: r.records_count as u32,
        message: r.message,
    }
}
