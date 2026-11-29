# Union

Union is a community-centered, mobile-first environment for communication, relationships, discovery, learning, experiences, intelligence, and meaningful participation.

**v0.2.0 direction (in active development, per Blueprint v0.2.0 Mobile Edition):**

- **Android-first native app**: Rust core with a native UI shell (GPUI Kit primary path; pre-committed Compose+UniFFI fallback if Android GPU spike fails).
- **Rust core**: portable Union domain engine (identity, records, crypto, trust, model/provider contracts, provenance).
- **Model freedom**: truthful model/provider/runtime identity, lifecycle, and availability. No simulated capabilities.
- **No mandatory server/account**: core operation should not require central infrastructure; peer-powered sync is the target. No relay/Cloudflare relay dependency for the mobile app.
- **Honest distribution**: signed APKs via GitHub Releases; other channels only when actually ready.

## Status

This repository is the v0.2.0 rebuild target. The v0.1.0 web/PWA baseline lives in `OriginLabs1/Union` for historical reference.

Status labels used in docs: **Constitutional / Required / Implemented / Verified / Experimental / Unavailable / Unknown**.

The current signed, downloadable build is [`v0.2.0-alpha.7`](https://github.com/OriginLabs1/Union-project/releases/tag/v0.2.0-alpha.7). Its stable asset is `union-android-release.apk` (SHA-256 `b07c4ca885e37deaa54460876e9282514d6e8d9305405cb3e08972253748ccda`), verified with APK Signature Scheme v2 using the `union_upload` key. It is not store-verified and no Android device run has been performed here.

Local llama.cpp GGUF inference, iroh peer-to-peer record sync, and test-mode Stripe/Flutterwave payments are included but remain **Experimental / test-mode-only** until real device or processor verification. BitNet.cpp and live-money payments remain Unavailable.

## Docs

- [`docs/blueprint-v0.2.0-mobile.md`](docs/blueprint-v0.2.0-mobile.md) — canonical v0.2.0 mobile blueprint
- [`docs/status-v0.2.0.md`](docs/status-v0.2.0.md) — current verified/implemented/unavailable status
- [`docs/spike-gate-v0.2.0.md`](docs/spike-gate-v0.2.0.md) — GPUI / llama.cpp / UniFFI spike results
- [`docs/blueprint-v0.2.0-gap-analysis.md`](docs/blueprint-v0.2.0-gap-analysis.md)
- [`docs/v0.2.0-plan.md`](docs/v0.2.0-plan.md)
- [`docs/architecture-v0.2.0.md`](docs/architecture-v0.2.0.md)
- [`docs/ui-redesign-v0.2.0.md`](docs/ui-redesign-v0.2.0.md)

## License

AGPL-3.0-only. See [`LICENSE`](LICENSE).
