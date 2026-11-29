# v0.2.0 Week-One Spike Gate Report

**Date:** 2026-11-29  
**Status:** Partial / Honest

Blueprint v0.2.0 §8 requires three spike checks before broad investment.

## 1. GPUI Kit rendering on Android GPU surface

- **Status:** **Unknown / Not verified in this environment**.
- **Evidence:** `gpui-kit` is documented as desktop-focused (macOS/Windows/Linux + WASM); Android support is not listed in current docs. No Android GPU rendering spike was run on a mid-range ARM64 device.
- **Decision:** **Pre-committed Compose fallback activated** for v0.2.0 development. The shell is Kotlin + Jetpack Compose bound to `union-core` through UniFFI/JNI. GPUI Kit remains the primary design target for future validation; core contracts stay UI-agnostic.

## 2. llama.cpp FFI loading a quantized model within a 4 GB budget

- **Status:** **Unavailable / Not integrated**.
- **Evidence:** No llama.cpp/BitNet runtime is linked in the current Android build. The model catalog truthfully marks local llama.cpp/BitNet as `Unavailable`.
- **Implemented gate:** Rust `DeviceBudget` / `InferenceGate` contracts and tests enforce a conservative 4 GB memory budget (available RAM minus OS reserve, capped at 60% for weights). The Android shell probes `ActivityManager` memory and displays the Rust gate result, but explicitly labels local runtime as unavailable.
- **Next:** NDK/JNI integration behind the inference contract, then GGUF acquire/verify/install/activate/remove with real checksums and provenance.

## 3. UniFFI callback round-trip (Rust→Kotlin→Rust) stable on Android 8

- **Status:** **Partially implemented / Runtime verification pending**.
- **Evidence:** `union-core` exports `core_status`, `model_catalog_json`, `can_activate_model`, `inspect_backup_payload`, `validate_identity_keyring_json`, `evaluate_agent_actions_json`, `agent_loop_contract_json`, `inference_gate_json`, and `model_lifecycle_contract_json`. Generated Kotlin bindings are checked in and regenerated in CI; the Android bridge uses the native path with a safe fallback. `:app:compileDebugKotlin` passes. No Android 8 device/emulator round-trip test has been executed.
- **Next:** add an instrumentation test on an Android 8+ emulator/device and verify loading plus callback/future behavior.

## Honest conclusion

The Compose fallback is active. Core model-freedom contracts, SQLite persistence, Keystore-backed continuity, explicit remote-send consent, and provenance are implemented and compile-verified. No local inference capability is claimed, and no UniFFI device runtime claim is made yet.
