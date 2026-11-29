use serde::{Deserialize, Serialize};

use crate::models::{can_activate, default_catalog, LifecycleState};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum LifecycleAction {
    Discover,
    Acquire,
    Verify,
    Install,
    Activate,
    Use,
    Remove,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct LifecycleDecision {
    pub allowed: bool,
    pub from: LifecycleState,
    pub to: LifecycleState,
    pub reason: String,
}

fn next_state(state: &LifecycleState, action: &LifecycleAction) -> Option<LifecycleState> {
    match (state, action) {
        (LifecycleState::Catalog | LifecycleState::Discovered, LifecycleAction::Discover) => Some(LifecycleState::Discovered),
        (LifecycleState::Discovered | LifecycleState::Evaluated, LifecycleAction::Acquire) => Some(LifecycleState::Acquired),
        (LifecycleState::Acquired, LifecycleAction::Verify) => Some(LifecycleState::Verified),
        (LifecycleState::Verified, LifecycleAction::Install) => Some(LifecycleState::Installed),
        (LifecycleState::Installed, LifecycleAction::Activate) => Some(LifecycleState::Activated),
        (LifecycleState::Activated, LifecycleAction::Use) => Some(LifecycleState::Activated),
        (_, LifecycleAction::Remove) => Some(LifecycleState::Removed),
        _ => None,
    }
}

/// Enforces Blueprint v0.2.0's Discover→Acquire→Verify→Install→Activate→Use→Remove
/// contract. A model marked Unavailable can never progress to Use.
pub fn decide(model_id: &str, current: &LifecycleState, action: &LifecycleAction) -> LifecycleDecision {
    let Some(profile) = default_catalog().into_iter().find(|p| p.id == model_id) else {
        return LifecycleDecision {
            allowed: false,
            from: current.clone(),
            to: current.clone(),
            reason: "Unknown model id".to_string(),
        };
    };
    if matches!(current, LifecycleState::Unavailable) || !can_activate(&profile) {
        return LifecycleDecision {
            allowed: false,
            from: current.clone(),
            to: current.clone(),
            reason: "Model is unavailable in this build".to_string(),
        };
    }
    let Some(to) = next_state(current, action) else {
        return LifecycleDecision {
            allowed: false,
            from: current.clone(),
            to: current.clone(),
            reason: "Invalid lifecycle transition".to_string(),
        };
    };
    LifecycleDecision {
        allowed: true,
        from: current.clone(),
        to,
        reason: "Transition allowed by Rust lifecycle contract".to_string(),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn remote_model_can_progress() {
        let d = decide("remote.openai-compatible", &LifecycleState::Catalog, &LifecycleAction::Discover);
        assert!(d.allowed);
        assert_eq!(d.to, LifecycleState::Discovered);
    }

    #[test]
    fn unavailable_model_cannot_progress() {
        let d = decide("local.bitnet-cpp", &LifecycleState::Unavailable, &LifecycleAction::Install);
        assert!(!d.allowed);
    }

    #[test]
    fn invalid_order_rejected() {
        let d = decide("remote.openai-compatible", &LifecycleState::Catalog, &LifecycleAction::Install);
        assert!(!d.allowed);
    }
}
