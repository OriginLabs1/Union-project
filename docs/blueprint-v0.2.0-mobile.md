# UNION — Blueprint v0.2.0 (Mobile Edition)

**Creator:** Sir Collins
**Parent Ecosystem:** OneOrigin
**Status:** Canonical Source of Truth #1 — governs Union v0.2.0, the native mobile/Android app
**Governing Principle:** We build the best, or we build again — only when justifiably vital or necessary.
**Derived from:** Blueprint v0.0.3 (constitution unchanged; this document binds it to the v0.2.0 mobile milestone)

---

## 1. The Milestone

Union v0.2.0 is a **native Android application built in Rust** — one audited core (`union-core`) rendered through a native Rust UI stack, shipping a lovable, out-of-the-box, peer-powered experience on Android 8+ / ARM64 / 4GB RAM, with genuine model freedom as its headline capability.

No account. No mandatory server. No relay dependence on mobile (client exists, default-off). Onboarding measured in seconds.

## 2. Technology Selection — the few best, for stated reasons

Selection rule (constitutional): **smallest compatible set delivering complete, reliable capabilities; every choice must carry a reason and a replacement path.**

### Foundation

| Technology | Role | Why it is among the best |
|---|---|---|
| **Rust** (stable) | Entire core + app logic | Memory safety where keys live; one language compiling to Android, WASM, and native; audited-crate ecosystem; performance-per-watt matches the intelligence-per-resource thesis |
| **GPUI Kit** (`gpui-kit`, https://github.com/longbridge/gpui-kit) | UI framework: rendering, components, theming | Zed-lineage GPUI rendering (GPU-accelerated, immediate-mode performance); 75+ production components; proven in a shipped commercial product (Longbridge Pro); AccessKit accessibility and UI integration testing built in; shadcn-like layering (`gpui-base` behavior / `gpui-component` styled) lets Union own its design system — the "lovable" mandate executed in pure Rust |

**⚠ Platform risk register — GPUI Kit on Android:** `gpui-kit` is documented as a *cross-platform desktop* framework (macOS/Windows/Linux + WebAssembly); Android support is not listed in its current documentation. Upstream GPUI's Android backend is emerging but immature. Therefore:

- **Primary path:** build the app UI against GPUI Kit, targeting its WASM surface for early validation, with Android GPU output validated in a technical spike **in week one** of development.
- **Fallback path (pre-committed):** if Android GPU rendering proves unsuitable, the Android shell renders via Jetpack Compose (Kotlin) bound to `union-core` through UniFFI — the core investment is untouched; only the shell swaps. The UI layer is a replaceable adapter, never the constitution.

### Core capabilities

| Technology | Role | Reason |
|---|---|---|
| **ed25519-dalek / curve25519-dalek** (https://github.com/dalek-cryptography/curve25519-dalek) | Identity signatures, key exchange | The audited standard for sovereign identity in Rust |
| **RustCrypto AEADs — ChaCha20-Poly1305** (https://github.com/RustCrypto/AEADs) | Sealed records and envelopes | Authenticated encryption suited to mobile (no AES hardware dependency) |
| **rusqlite** (https://github.com/rusqlite/rusqlite) | Default on-device storage | Embedded, portable, battle-tested; the v0.2.0 `Storage` adapter (PostgreSQL/sqlx deferred to v0.3+) |
| **UniFFI** (https://github.com/mozilla/uniffi-rs) | Kotlin↔Rust bridge for shell services (notifications, background scheduling, store packaging) | The reason one Rust core serves Android natively; also the fallback shell's seam |
| **wasm-bindgen** (https://github.com/rustwasm/wasm-bindgen) | WASM surface | PWA/web validation and the retained out-of-the-box web entry from the same core tag |
| **llama.cpp via C FFI** (https://github.com/ggml-org/llama.cpp) | Primary local inference engine | Dominant local inference runtime; GGUF ecosystem; mmap + quantized models fit the 4GB budget |
| **bitnet.cpp** (https://github.com/microsoft/BitNet) | Ternary low-bit inference track | The intelligence-per-resource frontier for resource-constrained devices |
| **Qwen3** (https://github.com/QwenLM/Qwen3) | Recommended general-purpose catalog family | Permissive licensing, broad size range, proven capability; catalog anchor alongside Liquid AI LFM (https://github.com/LiquidAI) |
| **HyperDHT / hypercore** (https://github.com/holepunchto/hyperdht, https://github.com/holepunchto/hypercore) | Networking + replication reference for `uc-net` | Production-proven hole-punching DHT with Noise streams; Keet's 1M+ installs are the evidence base |
| **Pear** (https://github.com/holepunchto/pear) | P2P distribution reference (v0.3+ adoption; conventional APK ships first) | `pear://` links and P2P OTA define the sovereignty distribution track |
| **Maven/JDK toolchain + Gradle** | Android packaging only | App wrapper, signing, store compliance — not application logic |

Explicitly excluded from v0.2.0 scope (to protect focus): Electron/Node runtime layers, mandatory cloud services, framework sprawl in the agent layer, PostgreSQL adapter, iOS shell, multisig releases, federation bridging.

## 3. Architecture

**Constitution → Capability Contracts → `union-core` (Reference System) → Shells/Adapters**

```
union-core/                       # the constitution in code
├── Trust foundation   uc-crypto · uc-identity · uc-provenance
├── Data layer         uc-store · uc-storage-adapt (SQLite now) · uc-sync
├── Capability layer   uc-rooms · uc-learn · uc-experiences · uc-economy
├── Intelligence layer uc-models · uc-inference · uc-agents · uc-memory
└── Network layer      uc-net (HyperDHT reference; blind-relay client, default-off)

union-mobile/                     # the v0.2.0 shell
├── ui (GPUI Kit)      design system, screens, micro-interactions — owned via gpui-base
├── android            packaging, signing, notifications, background work (Kotlin, thin)
└── wasm               validation + web entry build
```

Shells are replaceable adapters; `union-core` is binding across all of them.

## 4. v0.2.0 Delivery Priorities (bind v0.0.3's P0–P3)

- **P0 — Genuine Model Freedom (day-one capability):** real model picker with truthful identity/provider/runtime/availability; Discover → Acquire → Verify → Install → Activate → Use → Remove lifecycle in-product; BitNet-class or Qwen-class quantized model genuinely downloadable and activatable on-device; catalog tiers (recommended/verified/experimental/community) with provenance via `uc-provenance`; **never simulate model identity, capabilities, compatibility, installation, activation, or availability.**
- **P1 — Complete User Experience:** natural conversations; model switching without losing continuity; user-controlled memory, context, portable data; reliable on Android 8+/4GB (memory-budgeted inference: quantized-first, mmap weights, device-probe gating); onboarding in seconds, no account.
- **P2 — Trustworthy Intelligence (minimal loop):** Intent → Plan → Authorization → Execute → Verify → Persist → Provenance → Result as an enforced state machine in `uc-agents`; least privilege via consent records; signed provenance for every consequential action.
- **P3 — tracked for v0.3+:** `union-node` operator infrastructure, PostgreSQL, iOS, P2P distribution via Pear, federation.

## 5. Peer-Powered Rules for the Mobile Release

- Core operation requires **no central server**; device-to-device sync for a user's own devices via `uc-sync`/`uc-net`.
- Relay client ships **default-off**; relays are optional conveniences, never custodians.
- Community bootstrap nodes reduce (not eliminate) reliance on vendor defaults; the configuration is user-visible.
- Distribution v0.2.0: signed universal APK (arm64-v8a first) + store listings + PWA from the same core tag; P2P OTA via Pear is the committed v0.3 track.

## 6. Verification and AI Conduct

Unchanged from Blueprint v0.0.3 §12: the capability taxonomy (Constitutional / Required / Implemented / Verified / Experimental / Unavailable-Unknown), the five-level source-of-truth hierarchy (this document is #1), and the prohibitions on inventing capabilities, prices, or implementation status. No impersonation of Sir Collins; no unauthorized commitments on his behalf.

## 7. Economic Model Status

Token classes per v0.0.3 §10 (Activation ≥ $80 one-time; Reactivation Plan ≥ $10/month; optional Joy/Giving ≥ $1 to honor the Creator; peer compensation commission-free). In v0.2.0 these exist as signed ledger records in `uc-economy`; **real-money transport is Required, not yet Verified**, and every economic screen discloses its true status. Basic Mode preserves ownership, dignity, and data recovery without reactivation.

## 8. Week-One Spike Gate (binding)

Before broad v0.2.0 investment, one technical spike must pass:

1. GPUI Kit (or GPUI Fast) rendering to an Android GPU surface with acceptable frame pacing on a mid-range ARM64 device;
2. llama.cpp FFI loading a quantized Qwen/BitNet-class model within a 4GB budget;
3. UniFFI callback round-trip (Rust→Kotlin→Rust) stable on Android 8.

If (1) fails, the pre-committed Compose fallback activates without altering this blueprint's goals. Honest spike results are recorded under §12 taxonomy.

## 9. Success Standard

Union v0.2.0 succeeds when a user on Android 8+ / 4GB hardware installs the signed APK, reaches a working conversation in seconds without any account, genuinely discovers/downloads/verifies/activates a compatible model in-product, switches models without losing continuity, executes a trustworthy agent action with visible provenance, and retains full export/recovery of their data — with zero mandatory infrastructure anywhere in the experience.

**Ultimate standard:** user-controlled intelligence, community-centered coordination, and trustworthy execution under one coherent constitutional foundation.

## Official Resources

- Repository: https://github.com/OriginLabs1/Union-project
- Website: https://union.cculture.net
- Documentation: https://union.cculture.net/docs
