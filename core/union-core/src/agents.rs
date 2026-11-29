use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum AgentStep {
    Intent,
    Plan,
    Authorization,
    Execute,
    Verify,
    Persist,
    Provenance,
    Result,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct AgentAction {
    pub step: AgentStep,
    pub actor: String,
    pub detail: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct AgentReceipt {
    pub valid: bool,
    pub steps: usize,
    pub message: String,
}

const ORDER: [AgentStep; 8] = [
    AgentStep::Intent,
    AgentStep::Plan,
    AgentStep::Authorization,
    AgentStep::Execute,
    AgentStep::Verify,
    AgentStep::Persist,
    AgentStep::Provenance,
    AgentStep::Result,
];

pub fn canonical_actions() -> Vec<AgentAction> {
    ORDER.iter().map(|s| AgentAction {
        step: s.clone(),
        actor: "user+union-core".to_string(),
        detail: "Constitutional loop step".to_string(),
    }).collect()
}

/// Enforces the P2 loop from Blueprint v0.2.0 §4. No step may be skipped, repeated, or reordered.
pub fn evaluate_actions(actions_json: &str) -> AgentReceipt {
    let actions: Vec<AgentAction> = match serde_json::from_str(actions_json) {
        Ok(v) => v,
        Err(e) => return AgentReceipt { valid: false, steps: 0, message: format!("Invalid action JSON: {e}") },
    };
    if actions.len() != ORDER.len() {
        return AgentReceipt { valid: false, steps: actions.len(), message: format!("Expected {} steps, got {}", ORDER.len(), actions.len()) };
    }
    for (i, expected) in ORDER.iter().enumerate() {
        if actions[i].step != *expected {
            return AgentReceipt { valid: false, steps: actions.len(), message: format!("Step {} must be {:?}, got {:?}", i + 1, expected, actions[i].step) };
        }
    }
    if actions.iter().any(|a| a.actor.trim().is_empty()) {
        return AgentReceipt { valid: false, steps: actions.len(), message: "Every step must declare an actor.".to_string() };
    }
    AgentReceipt { valid: true, steps: actions.len(), message: "Agent loop valid: intent→plan→authorization→execute→verify→persist→provenance→result.".to_string() }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn actions() -> Vec<AgentAction> {
        ORDER.iter().map(|s| AgentAction { step: s.clone(), actor: "user+union".to_string(), detail: "step".to_string() }).collect()
    }

    #[test]
    fn valid_loop() {
        let r = evaluate_actions(&serde_json::to_string(&actions()).unwrap());
        assert!(r.valid);
        assert_eq!(r.steps, 8);
    }

    #[test]
    fn rejects_missing_authorization() {
        let mut a = actions();
        a.remove(2);
        a.push(AgentAction { step: AgentStep::Result, actor: "x".into(), detail: "x".into() });
        let r = evaluate_actions(&serde_json::to_string(&a).unwrap());
        assert!(!r.valid);
    }
}
