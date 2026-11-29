use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum EvidenceStatus {
    Constitutional,
    Required,
    Implemented,
    Verified,
    Experimental,
    Unavailable,
    Unknown,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "kebab-case")]
pub enum ModelRuntime {
    OnDeviceGuide,
    OpenAiCompatibleHttp,
    LlamaCpp,
    BitnetCpp,
    Unknown,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum LifecycleState {
    Catalog,
    Discovered,
    Evaluated,
    Acquired,
    Verified,
    Installed,
    Activated,
    Disabled,
    Error,
    Removed,
    Unavailable,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum ProviderKind {
    Local,
    Remote,
    SelfHosted,
    Unknown,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ModelCapabilities {
    pub chat: bool,
    pub streaming: bool,
    pub tools: bool,
    pub vision: bool,
    pub local: bool,
    pub offline: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ModelPrivacy {
    pub sends_user_text: bool,
    pub destination: String,
    pub disclosure: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct ModelProfile {
    pub id: String,
    pub name: String,
    pub provider_name: String,
    pub provider_kind: ProviderKind,
    pub runtime: ModelRuntime,
    pub lifecycle: LifecycleState,
    pub evidence: EvidenceStatus,
    pub capabilities: ModelCapabilities,
    pub privacy: ModelPrivacy,
}

pub fn default_catalog() -> Vec<ModelProfile> {
    vec![
        ModelProfile {
            id: "union.on-device-guide".to_string(),
            name: "Union Guide".to_string(),
            provider_name: "Union (on device)".to_string(),
            provider_kind: ProviderKind::Local,
            runtime: ModelRuntime::OnDeviceGuide,
            lifecycle: LifecycleState::Activated,
            evidence: EvidenceStatus::Implemented,
            capabilities: ModelCapabilities {
                chat: true, streaming: false, tools: false, vision: false, local: true, offline: true,
            },
            privacy: ModelPrivacy {
                sends_user_text: false,
                destination: "device".to_string(),
                disclosure: "No network request. Deterministic on-device guide.".to_string(),
            },
        },
        ModelProfile {
            id: "remote.openai-compatible".to_string(),
            name: "OpenAI-compatible endpoint".to_string(),
            provider_name: "User-configured provider".to_string(),
            provider_kind: ProviderKind::Remote,
            runtime: ModelRuntime::OpenAiCompatibleHttp,
            lifecycle: LifecycleState::Catalog,
            evidence: EvidenceStatus::Experimental,
            capabilities: ModelCapabilities {
                chat: true, streaming: false, tools: false, vision: false, local: false, offline: false,
            },
            privacy: ModelPrivacy {
                sends_user_text: true,
                destination: "user-configured URL".to_string(),
                disclosure: "Sends prompt/context to configured endpoint only when you use it. Provider behavior may be unknown.".to_string(),
            },
        },
        ModelProfile {
            id: "local.llama-cpp".to_string(),
            name: "Local GGUF model (llama.cpp)".to_string(),
            provider_name: "Local runtime".to_string(),
            provider_kind: ProviderKind::Local,
            runtime: ModelRuntime::LlamaCpp,
            lifecycle: LifecycleState::Catalog,
            evidence: EvidenceStatus::Experimental,
            capabilities: ModelCapabilities {
                chat: true, streaming: false, tools: false, vision: false, local: true, offline: true,
            },
            privacy: ModelPrivacy {
                sends_user_text: false,
                destination: "device".to_string(),
                disclosure: "Runs entirely on device. Requires a user-supplied GGUF file on arm64-v8a. Device inference is not yet verified in CI.".to_string(),
            },
        },
        ModelProfile {
            id: "local.bitnet-cpp".to_string(),
            name: "Local ternary model (BitNet.cpp)".to_string(),
            provider_name: "Local runtime".to_string(),
            provider_kind: ProviderKind::Local,
            runtime: ModelRuntime::BitnetCpp,
            lifecycle: LifecycleState::Unavailable,
            evidence: EvidenceStatus::Unavailable,
            capabilities: ModelCapabilities {
                chat: false, streaming: false, tools: false, vision: false, local: true, offline: true,
            },
            privacy: ModelPrivacy {
                sends_user_text: false,
                destination: "device".to_string(),
                disclosure: "BitNet.cpp runtime is not integrated in this build. No fake compatibility claim.".to_string(),
            },
        },
    ]
}

pub fn can_activate(profile: &ModelProfile) -> bool {
    !matches!(profile.lifecycle, LifecycleState::Unavailable)
        && !matches!(profile.evidence, EvidenceStatus::Unavailable)
}

pub fn catalog_json() -> String {
    serde_json::to_string(&default_catalog()).unwrap_or_else(|_| "[]".to_string())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn catalog_is_truthful() {
        let catalog = default_catalog();
        let guide = catalog.iter().find(|p| p.id == "union.on-device-guide").unwrap();
        assert_eq!(guide.evidence, EvidenceStatus::Implemented);
        assert!(can_activate(guide));
        let local = catalog.iter().find(|p| p.id == "local.llama-cpp").unwrap();
        assert_eq!(local.evidence, EvidenceStatus::Experimental);
        assert!(can_activate(local));
        let bitnet = catalog.iter().find(|p| p.id == "local.bitnet-cpp").unwrap();
        assert_eq!(bitnet.evidence, EvidenceStatus::Unavailable);
        assert!(!can_activate(bitnet));
    }

    #[test]
    fn catalog_json_roundtrip() {
        let json = catalog_json();
        let parsed: Vec<ModelProfile> = serde_json::from_str(&json).unwrap();
        assert_eq!(parsed.len(), 4);
    }
}
