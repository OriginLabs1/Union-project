# Union v0.2.0 Status

**Date:** 2026-11-29

## Canonical direction

- **Blueprint v0.2.0 (Mobile Edition)** is the canonical source of truth: `docs/blueprint-v0.2.0-mobile.md`.
- **No mandatory server/account** for core mobile behavior; **no relay/Cloudflare relay dependency**.
- GPUI Kit remains the primary UI target. The **Compose + Kotlin + Rust core via UniFFI** fallback is active because the Android GPUI spike is **Unknown** (`docs/spike-gate-v0.2.0.md`).
- `union-core` is binding; shells and adapters are replaceable.

## Current downloadable build

- [`v0.2.0-alpha.7`](https://github.com/OriginLabs1/Union-project/releases/tag/v0.2.0-alpha.7), asset `union-android-release.apk`.
- SHA-256: `b07c4ca885e37deaa54460876e9282514d6e8d9305405cb3e08972253748ccda`.
- Manifest: `versionCode 7`, `versionName 0.2.0-alpha.7`, `minSdk 26`, `targetSdk 36`.
- `apksigner verify --print-certs`: V2 signature valid; signer certificate SHA-256 `a282a1f77d8ad70e33350a24a19a3644d612dcc8315d7b2cbda1cf6a4db3e584`.
- CI: CI, Android Debug, and Release Android all succeeded for commit `1e1aefe`.
- This is a direct-install APK, not a store-verified release. No device runtime verification has been performed in this environment.

## Verified

- `cargo test -p union-core`: **12 passed, 0 failed** (including P2P transport contract error path).
- Truthful model catalog/status exports; unavailable models cannot be activated (`can_activate_model`).
- P2 agent-loop contract is enforced as `Intent → Plan → Authorization → Execute → Verify → Persist → Provenance → Result` with tests; execution engine is not claimed.
- Model lifecycle contract enforces `Discover → Acquire → Verify → Install → Activate → Use → Remove`; invalid transitions and unavailable models are rejected in core tests.
- Conservative device-memory budget gate is implemented and tested for 4 GB/low-memory cases; it does **not** imply a working local runtime.
- Identity/keyring consistency validation is implemented and tested; mismatched identities are rejected.
- `:app:compileDebugKotlin`: **BUILD SUCCESSFUL** on the current tree.
- `:app:assembleRelease`: **BUILD SUCCESSFUL** with release signing; `apksigner verify` confirms V2 signature from the `union_upload` key.
- UniFFI Kotlin bindings regenerated from the current Rust library and checked in.

## Implemented / compile-verified (device verification pending)

- Compose Home/AI/You shell with evidence, provider, runtime, lifecycle, and disclosure labels.
- Android SQLite record store with migration from the legacy JSON record file; user-selected **Merge** / **Replace** import into local storage.
- v0.1.0 `union.backup.v1` local decryption, Rust-backed payload inspection, and identity/keyring restore into Android Keystore-encrypted storage. Consistency is checked before restore; no fake key restoration.
- Persisted local provenance/audit entries for activation, disclosure, send authorization, remote response/error, blocked sends, and imports. API keys are never written to provenance.
- Explicit per-message disclosure dialog for remote sends. Remote endpoint validation requires HTTPS for external hosts (HTTP only for loopback), a user-supplied provider model id, and optional Keystore-encrypted API key.
- Basic OpenAI-compatible HTTP transport with `Authorization: Bearer <key>` only when a key is supplied. No hidden/default provider and no relay.
- Local deterministic Union Guide response is labeled as deterministic on-device output, never presented as model inference.
- Real on-device llama.cpp inference is wired for arm64-v8a: user imports a GGUF file, the app computes SHA-256, optionally checks a user-supplied expected digest, applies the Rust device-memory gate, loads the model, records provenance, runs chat completion on-device, and can release/remove the model. It remains **Experimental** until an Android device run passes.

## In progress / not verified

- GPUI Kit Android GPU spike: **Unknown**.
- bitnet.cpp on-device runtime: **Unavailable**. llama.cpp BYO-GGUF import/SHA-256 gate/activation/chat/removal is **Implemented / Experimental** using `dev.ffmpegkit-maintained:llama-android:0.1.1` (MIT, llama.cpp `b9878`, arm64-v8a). It is not device-verified in CI.
- UniFFI Rust↔Kotlin round-trip on an Android 8+ device/emulator: **Runtime verification pending** (compile/link path only; no `adb` device is exposed in this environment).
- Full v0.1.0 domain semantic restore (rooms, courses, experiences, events, pages) beyond records/identity/keyring: **Partial**.
- Signed release APK pipeline: **Implemented** with a generated upload key stored outside the repo and GitHub Actions secrets for CI release signing. It is release-signed but not store-verified; the signing key must be preserved for updates.
- Play/F-Droid submission and device matrix: **Incomplete / Unavailable**.
- Peer-to-peer sync: **Implemented / Experimental** using iroh 1.5 (QUIC + TLS, direct addresses, no mandatory relay). Rust core provides `p2p_start_json`, `p2p_ticket_json`, `p2p_send_json`, `p2p_receive_json`; the You screen can share/receive local records with provenance. Hyper/HyperDHT specifically remains **Unavailable**; iroh is the chosen replacement. Device-to-device runtime verification is pending.
- Economy: **Test mode only**. Real HTTP calls to Stripe PaymentIntents (`sk_test_` keys only) and Flutterwave card charges (`FLWSECK_TEST-` keys only) are implemented with Keystore-encrypted key storage, explicit user action, and provenance that excludes secrets. Live keys are rejected.

## Unavailable / not claimed

- BitNet.cpp ternary inference and any claim that llama.cpp inference is device-verified.
- Hyper/HyperDHT specifically, relay-dependent mobile behavior, and any claim that device-to-device sync was verified here.
- Live-money payments; merchant/KYC/legal setup does not exist in this build.
- Simulated model identities, compatibility, prices, installation, activation, or availability.

## Truth labels

Capabilities are labeled **Constitutional / Required / Implemented / Verified / Experimental / Unavailable / Unknown**. "Implemented" here means code compiles; "Verified" means tests or a documented device check passed. No aspirational state is presented as shipped.
