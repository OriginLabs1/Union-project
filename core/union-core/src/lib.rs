pub mod models;

use serde::{Deserialize, Serialize};

pub use models::*;

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CoreStatus {
    pub version: String,
    pub rust_core: bool,
    pub model_catalog_count: usize,
}

pub fn core_status() -> CoreStatus {
    CoreStatus {
        version: env!("CARGO_PKG_VERSION").to_string(),
        rust_core: true,
        model_catalog_count: default_catalog().len(),
    }
}
