# Union v0.2.0 Architecture

**Date:** 2026-11-29  
**Status:** Proposed / in-progress bootstrap  
**Decision:** Option A approved - **Android-first native app: Kotlin + Jetpack Compose UI + Rust core**.

## Goals

- Deliver Union v0.2.0 as a **mobile/Android app** (GitHub Releases primary channel).
- Use **mobile-native technologies**, not a web-app-in-webview architecture.
- Make **Rust** a first-class part of Union: portable domain/core engine.
- Preserve Union principles: user sovereignty, privacy/consent, truthful capabilities, no simulation, no mandatory server.
- Support migration from Union v0.1.0 backups/identity/records where feasible.

## Non-goals (v0.2.0 initial)

- No fake local-model inference. If a local runtime is not integrated and verified, it is **Unavailable**.
- No mandatory cloud. No hidden telemetry. No custodial key server.
- No webview-primary UI. Web/PWA may remain as legacy reference; v0.2.0 app UI is native Compose.
- No claim of P2P/distribution completeness until implemented and verified.

## System shape

```text
Union Android App (Kotlin/Compose)
  ├─ UI: Compose screens, design system, navigation, accessibility
  ├─ App services: permissions, notifications, file import/export, secure storage bridge
  ├─ ViewModels/use-cases: presentation orchestration only
  └─ UniFFI/JNI bindings
        ↓
Union Core (Rust, crate: union-core)
  ├─ identity/: keys, cards, signatures, consent primitives
  ├─ records/: schema, migrations, portable JSON/export format
  ├─ storage/: repository traits + SQLite adapter
  ├─ ai/: model registry, provider/runtime contracts, inference adapters, provenance
  ├─ trust/: audit/provenance, tool authorization, verification
  ├─ sync/: peer/device sync transports (explicit, no relay dependency)
  └─ economy/: activation/ledger records, test-mode honesty, access-mode policy
```

## Core contracts (Blueprint-aligned)

### Model freedom

Rules:
- No simulated availability, identity, or capability.
- Every AI message binds to model profile + runtime + provider + evidence snapshot.
- Remote calls require explicit config and visible data disclosure.
- Local runtime unavailable states must be honest and actionable.

### Trustworthy execution

Intent -> Plan -> Authorization -> Execute -> Verify -> Persist -> Provenance -> Result.

- Consequential tools require explicit user authorization.
- Tool inputs/outputs are typed and auditable.
- Provenance records are portable and inspectable.

## Migration from v0.1.0

v0.2.0 should support importing v0.1.0 backup envelopes where possible:

- Read `union.backup.v1` envelopes.
- Map known record types to v0.2.0 schema.
- Preserve identity keys/secrets through secure import flow.
- Produce an import report: imported, migrated, skipped, unsupported, errors.
- Never silently drop records; unknown records are quarantined/reporting-visible.

## Immediate bootstrap slice

1. Create Gradle + Compose Android skeleton with new Union design system.
2. Create Rust `union-core` crate with model-freedom contracts and record schema stubs.
3. Add UniFFI/JNI bridge scaffold.
4. Implement first vertical slice: Home + Model Manager + truthful AI chat shell backed by Rust model registry.
5. Add CI for Rust fmt/check/test and Android lint/unit/assembleDebug.
