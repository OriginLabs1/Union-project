# Union v0.2.0 Status

**Date:** 2026-11-29

## Canonical direction

- **Blueprint v0.2.0 (Mobile Edition)** added: `docs/blueprint-v0.2.0-mobile.md`.
- **No mandatory server/account** for core mobile app; **no relay/Cloudflare relay dependency**.
- GPUI Kit is primary UI target per blueprint; **Compose+Kotlin + Rust core via UniFFI is the active pre-committed fallback** until Android GPUI spike passes (see `docs/spike-gate-v0.2.0.md`).

## Completed / verified

- `OriginLabs1/Union` archived read-only; `OriginLabs1/Union-project` active.
- Rust core tests pass (`cargo test -p union-core`, 2 passed).
- Truthful model catalog/status exports via Rust core; unavailable models cannot be activated.
- Android Compose shell (Home/AI/You) with evidence/runtime/disclosure labels.
- Android Keystore identity vault prototype (create/clear).
- v0.1.0 `union.backup.v1` decrypt + import report (schema/identity/keyring/record count).
- Model activation persistence and truthful chat shell: deterministic on-device Union Guide; remote send blocked/not wired; unavailable models blocked.
- Android debug pre-release published: `v0.2.0-alpha.1` with APK + SHA256SUMS.
- `union.cculture.net` live HTTP 200 with truthful v0.2.0 development-preview content.

## In progress / not verified

- GPUI Kit Android GPU spike: **Unknown**.
- llama.cpp/BitNet on-device runtime: **Unavailable**.
- UniFFI Rust↔Kotlin round-trip on Android 8 device/emulator: **Runtime verification pending**.
- Full v0.1.0 backup merge/replace into persistent record DB: **Incomplete**.
- Real OpenAI-compatible remote call with explicit pre-send disclosure + per-message provenance: **Incomplete**.
- Signed production release keystore pipeline: **Incomplete**.

## Unavailable / not claimed

- Local llama.cpp/BitNet inference.
- P2P/Hyper distribution.
- Real-money economy.
- F-Droid/Play submission.

## Truth labels

All capabilities must be labeled Constitutional / Required / Implemented / Verified / Experimental / Unavailable / Unknown. No simulated capabilities.
