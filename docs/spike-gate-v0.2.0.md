# v0.2.0 Week-One Spike Gate Report

**Date:** 2026-11-29  
**Status:** Partial / Honest

Blueprint v0.2.0 §8 requires three spike checks before broad investment.

## 1. GPUI Kit rendering on Android GPU surface

- **Status:** **Unknown / Not verified in this environment**.
- **Evidence:** `gpui-kit` is documented as desktop-focused (macOS/Windows/Linux + WASM); Android support is not listed in current docs. This session did not run an Android GPU rendering spike on a mid-range ARM64 device.
- **Decision:** **Pre-committed Compose fallback activated** for v0.2.0 development. UI shell is Kotlin + Jetpack Compose bound to `union-core` through UniFFI/JNI. GPUI Kit remains the primary design target for future validation; core contracts stay UI-agnostic.

## 2. llama.cpp FFI loading quantized model within 4GB budget

- **Status:** **Unavailable / Not integrated**.
- **Evidence:** No llama.cpp/BitNet runtime linked in current Android build. Model catalog truthfully marks local llama.cpp/BitNet as `Unavailable`.
- **Next:** add JNI/NDK integration behind `uc-inference` contract; device-probe memory gating; quantized GGUF download/verify/install lifecycle.

## 3. UniFFI callback round-trip (Rust→Kotlin→Rust) stable on Android 8

- **Status:** **Partially implemented / Runtime verification pending**.
- **Evidence:** `union-core` exports UniFFI functions (`core_status`, `model_catalog_json`, `can_activate_model`, `inspect_backup_payload`); Kotlin generated bindings present; Android bridge uses native path with safe fallback. CI builds Rust Android libs and generates bindings. No Android 8 device/emulator round-trip test executed in this session.
- **Next:** add instrumentation test on Android 8+ emulator/device; verify callback/future behavior.

## Honest conclusion

The Compose fallback is active. Core model-freedom contracts and truthful UI are progressing. No local inference capability is claimed.
