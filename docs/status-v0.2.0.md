# Union v0.2.0 Status

**Date:** 2026-11-29

## Completed

- **Repository direction**: `OriginLabs1/Union` archived read-only; `OriginLabs1/Union-project` is active v0.2.0 target.
- **Scaffold pushed**: Rust workspace + Compose Android app + docs + CI.
- **Rust core verified**: `cargo test -p union-core` passes (2 tests). Exports model catalog/status and activation guard via UniFFI.
- **UI foundation**: Native Compose Home/AI/You shell with truthful model evidence labels and unavailable-state handling.

## In progress / blocked

- **Android assembleDebug in this aarch64 proot env**: blocked by Gradle/Kotlin daemon crashes under memory pressure after fixing TLS and x86_64 aapt2. Config hardened (`--no-daemon`, low heap, single worker, in-process Kotlin). Needs CI or higher-memory local run for confirmation.
- **Rust->Android packaging**: UniFFI exports exist in Rust, but Android JNI lib/bindings packaging is not complete.
- **P0 vertical slice**: v0.1.0 backup import, identity vault, model manager config/activation, truthful AI chat shell, provenance.

## Truth labels

- Local llama.cpp/BitNet runtime: **Unavailable**.
- Remote OpenAI-compatible endpoint: **Experimental** (only when explicitly configured).
- On-device deterministic guide: **Implemented** (limited, no model weights).
- P2P/Hyper distribution: **Unavailable**.
- Real-money economy: **Unavailable/Test mode records only**.
