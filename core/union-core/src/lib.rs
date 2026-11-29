uniffi::setup_scaffolding!();

pub mod import;
pub mod models;
pub mod provenance;

use serde::{Deserialize, Serialize};

pub use import::*;
pub use models::*;
pub use provenance::*;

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
