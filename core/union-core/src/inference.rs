use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum InferenceRuntime {
    LlamaCpp,
    BitnetCpp,
    OnDeviceGuide,
    Unknown,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DeviceBudget {
    pub total_ram_mb: u32,
    pub available_ram_mb: u32,
    pub runtime: InferenceRuntime,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct InferenceGate {
    pub allowed: bool,
    pub reason: String,
    pub max_model_bytes: u64,
}

/// Conservative gate: leave at least 1.25GB for OS/UI, and never allow >60% of available RAM for weights.
pub fn infer_gate(budget: DeviceBudget) -> InferenceGate {
    if budget.runtime != InferenceRuntime::LlamaCpp && budget.runtime != InferenceRuntime::BitnetCpp {
        return InferenceGate { allowed: false, reason: "Runtime not verified for on-device inference".to_string(), max_model_bytes: 0 };
    }
    let reserve = 1280u32;
    let usable = budget.available_ram_mb.saturating_sub(reserve);
    let capped = ((budget.available_ram_mb * 60) / 100).min(usable);
    if capped < 256 || budget.total_ram_mb < 3072 {
        return InferenceGate { allowed: false, reason: "Insufficient RAM budget for quantized model".to_string(), max_model_bytes: 0 };
    }
    InferenceGate {
        allowed: true,
        reason: format!("Budget gate passed: {} MB usable for weights", capped),
        max_model_bytes: (capped as u64) * 1024 * 1024,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn blocks_low_memory() {
        let g = infer_gate(DeviceBudget { total_ram_mb: 2048, available_ram_mb: 1500, runtime: InferenceRuntime::LlamaCpp });
        assert!(!g.allowed);
    }

    #[test]
    fn allows_4gb_budget() {
        let g = infer_gate(DeviceBudget { total_ram_mb: 4096, available_ram_mb: 3200, runtime: InferenceRuntime::LlamaCpp });
        assert!(g.allowed);
        assert!(g.max_model_bytes > 0);
    }
}
