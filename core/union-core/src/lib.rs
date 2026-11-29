uniffi::setup_scaffolding!();

pub mod models;

use serde::{Deserialize, Serialize};

pub use models::*;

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
