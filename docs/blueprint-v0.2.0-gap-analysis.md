# Union Blueprint v0.2.0 — Gap Analysis

**Date:** 2026-11-29  
**Baseline:** `OriginLabs1/Union` at `bfe5be3` (app v0.1.0, Android `versionCode 2`)  
**Target:** Union Blueprint v0.0.2 (provided by Sir Collins)  
**Requested release framing:** Union v0.2.0 as a mobile/Android app distributed via GitHub Releases and other expected channels; `union-app.cculture.net` as the presentation/documentation website for the Union app.

## Status labels

Every capability in this document uses one of these labels:

| Label | Meaning |
| --- | --- |
| **Constitutional** | Governing requirement from the Blueprint; not a claim of delivery. |
| **Required** | Must be delivered for the stated v0.2.0 target/scope. |
| **Implemented** | Present in the current released/baseline codebase. |
| **Verified** | Implemented and supported by actual evidence (tests/build/manual checks). |
| **Experimental** | Present but not guaranteed; limitations must be disclosed. |
| **Unavailable** | Not present / cannot be used in the current baseline. |
| **Unknown** | Cannot be established from evidence in this workspace/session. |

## Executive summary

Union v0.1.0 is a real local-first mobile/PWA baseline with strong foundations: on-device identity, signed cards, E2E sealed messaging, IndexedDB/local record storage, optional signed relay, hash-chained test-mode ledger, encrypted backup/export, Android WebView shell, and a static docs/site split. It is **not** yet Blueprint v0.2.0.

The largest gaps are **genuine model freedom** (P0), **capability-contract architecture** (constitutional), **trustworthy agent execution/provenance** (P2), and **peer-powered operation beyond an optional relay** (constitutional, partially unavailable on current web/Android constraints). The current AI is an honest on-device guide with an optional OpenAI-compatible chat endpoint; it does not discover, verify, install, activate, or run selectable local models.

## Repo and surface mapping

| Surface | Current state (verified) | Blueprint v0.2.0 target (requested) | Gap / action |
| --- | --- | --- | --- |
| `OriginLabs1/Union` | Active source repo; v0.1.0 app + site + relay + Android shell. | Legacy/baseline reference unless migrated. | Decide migration strategy; avoid splitting history accidentally. |
| `OriginLabs1/Union-project` | Exists, public, empty except `README.md` ("Union-app"). No releases. | **Union v0.2.0 mobile/Android app** source + GitHub Releases. | **Unavailable**. Needs bootstrap, CI, release flow, signing policy, migration/import path. |
| `union-app.cculture.net` (Cloudflare Pages `union-app`) | Currently serves the installable PWA. | **Presentation and documentation website** for Union app (requested). | Requires deliberate domain/project remap; do not break existing installs without redirect/communication plan. |
| `union.cculture.net` (Cloudflare Pages `union-site`) | Currently serves project site/docs; hosts APK/checksums. | Needs explicit role under new mapping. | Clarify canonical docs/download domain. |
| GitHub Releases | `OriginLabs1/Union` has v0.0.1/v0.1.0 APK assets. | v0.2.0 Android app distributed via GitHub Releases (+ other expected means). | `Union-project` has no releases; release pipeline missing. |

**Risk:** the requested domain mapping reverses the current live roles. Any cutover must preserve installability, old links, APK checksums, and PWA update paths.

## 1. Identity, privacy, consent

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| Local identity keypairs (Ed25519 + X25519) | Implemented, Verified | `src/lib/crypto.ts`, tests, docs/architecture/privacy | Continue hardening key lifecycle and migration. |
| Signed identity cards | Implemented, Verified | `src/lib/crypto.ts`, `store.svelte.ts` card flows | Add explicit card schema versioning/capability metadata for v0.2.0. |
| Consent scopes, revocation, block/mute | Implemented | `src/lib/types.ts` Connection/ConsentScope; `store.svelte.ts`; People/Messages UI | Needs formal audit/provenance for consent changes; UX clarity for scope implications. |
| No account/server password | Implemented | README, privacy docs, onboarding | Maintain. |
| Encrypted backup/restore | Implemented | `src/lib/crypto.ts` PBKDF2+AES-GCM; Settings/Onboarding flows | Add portable schema migration/version negotiation for v0.2.0 records. |
| Local-only by default / optional relay | Implemented | `src/lib/relay.ts`, store outbox/sync | P2P/direct transport absent. |
| Privacy disclosures | Implemented | `docs/privacy.md`, in-app copy | Must expand for model providers, local model downloads, MCP/external agents, telemetry (off by default). |

## 2. Data and storage

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| Portable JSON records in IndexedDB | Implemented | `src/lib/db.ts` one object store `records`, keyPath `id`; `types.ts` UnionRecord | No formal schema migration framework beyond ad hoc normalisation/seed checks. |
| localStorage fallback | Implemented | `db.ts` fallback | Acceptable fallback; document limits. |
| Export/import backup | Implemented | `store.svelte.ts` exportFull/importBackup/encryptBackup | Add versioned migrations, partial export, integrity report, capability-aware imports. |
| Audit log (hash-chained) | Implemented (local) | `AuditEntry`, `audit()` in store | Not comprehensive provenance for all consequential actions; no user-facing provenance explorer. |
| User-controlled memory | Implemented (basic) | `AiMemory` records, AI screen memory tab | Memory is simple text list; no scopes, retention policy, provenance, project binding UI depth, or portability contract. |
| Portable/interchangeable storage adapters (SQLite/PostgreSQL) | Unavailable | No adapter interface; IndexedDB/localStorage only | Constitutional gap. Need storage capability contract + adapters; mobile may justify SQLite adapter. |
| Configurable sync/replication | Partial | Relay sync for cards/messages/posts/links; outbox | No CRDT/replication policy, no multi-device key sync, no conflict model beyond simple record put. |
| Offline operation where supported | Implemented | service worker, local DB, outbox | Must preserve as model/runtime features added. |

## 3. AI / model freedom (P0 — major gap)

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| AI surface exists | Implemented | `src/screens/Ai.svelte`, `src/lib/ai.ts`, store AI methods | Current scope is chat + proposals + memory/projects, not model freedom. |
| Truthful on-device guide (no network) | Implemented | `ai.ts` localAnswer/nextStep; provider fallback to on-device | Good honesty baseline; limited capability. |
| Optional OpenAI-compatible endpoint | Implemented (basic) | `ai.ts` providerReply posts `/chat/completions`; settings `ai.baseUrl/apiKey/model` | No provider registry, no capability declaration, no auth modes beyond bearer, no streaming/tooling/contracts, no privacy disclosure before send. |
| Model picker with truthful identity/provider/runtime/availability | Unavailable | Model is a free-text setting; no registry | **P0 Required**. |
| Discover/evaluate/acquire/verify/install/activate/use/manage/upgrade/remove models | Unavailable | No model lifecycle | **P0 Required**. |
| Compatible local inference | Unavailable | No local runtime integration; Android WebView shell has no inference bridge | **P0 Required** (practical mobile constraints must be explicit). |
| Remote/self-hosted connections | Partial | OpenAI-compatible HTTP endpoint only | Needs provider adapters, health/capability checks, explicit data-sharing disclosure. |
| Conversation continuity across model switches | Unavailable | Threads/messages exist, but no model binding/provenance per message beyond `provider` string | **P1 Required**. |
| Model identity/capability never simulated | Partial | On-device labels are honest; provider reply labels are minimal | Must add evidence-backed capability cards and "Unknown/Unavailable" states. |
| Runtime/architecture/provider distinction | Unavailable | UI/settings do not model these distinctions | **P0 Required**. |

## 4. Trustworthy execution / agent interoperability (P2 — major gap)

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| Proposed actions require approval | Implemented (basic) | `AiAction` proposed/approved/declined/done/failed; `resolveAiAction` in store; AI UI | Only 4 hardcoded tools; no policy engine, no argument schema validation UI, no sandbox. |
| Deterministic tools | Partial | Tool execution is deterministic code paths | No tool registry/contract, no versioning, no input/output schemas. |
| Authorization / least privilege / sandboxing | Unavailable | No permission model for AI tools beyond user click | **P2 Required**. |
| Provenance for consequential actions | Partial | Audit entries exist for some actions; AI action state stored in message | Needs structured provenance record: intent, plan, auth, execution, verification, result, artifacts. |
| Recoverability / verification | Unavailable | No transactional execution framework | **P2 Required**. |
| External agent/framework interoperability (AG-UI/MCP/LangChain/Mastra/ADK/CrewAI/Strands/Zapier etc.) | Unavailable | No integration adapters | **P2/P3**. Must be user-authorized, replaceable, disclosed. |
| Union AI never invents capabilities/model identity/availability | Partial | Current behavior mostly careful; no enforcement layer | Needs capability registry and hard validation gates. |

## 5. Peer-powered operation and distribution

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| No mandatory central app server for core operation | Implemented (mostly) | Local-first app works offline; relay optional | Validate all new features keep core offline. |
| Optional relay for convenience | Implemented, Verified | `server/`, `relay.ts`, docs/relay.md, tests | Keep optional; improve disclosure and self-host UX. |
| Direct P2P communication/data exchange | Unavailable | No WebRTC/libp2p/Hyper* integration | Major R&D gap; constrained by browser/Android WebView/network realities. |
| Community-operated discovery/bootstrap/relay | Partial | Relay can be self-hosted; no discovery/bootstrap network | P3. |
| E2E encryption where supported | Implemented | sealed messages, backups | Extend to any new transports. |
| Signed/verifiable app distribution | Implemented | signed APK, SHA256SUMS, cert fingerprint published | Add reproducibility/attestation where feasible. |
| P2P app distribution | Unavailable | No Pear/Hyper distribution path | P3/experimental. |
| Conventional PWA/app-store/APK distribution | Partial | PWA + APK live; stores not submitted | F-Droid/Play/Obtainium tracks exist in docs; execution needed. |

## 6. Economic and stewardship model

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| Activation token minimum $80, one-time | Implemented (record flow) | `store.svelte.ts`, `Economy.svelte`, `docs/economy.md` | Blueprint v0.2.0 language differs slightly ("Activation Token"); align copy carefully without losing honesty. |
| Reactivation $10/month after activation | Implemented (record flow) | store/economy/docs | Ensure "after activation/verified" rule matches blueprint and UX. |
| Joy/Giving optional $1, never required | Implemented | store/economy/docs | Keep non-coercive. |
| Real money represented, not crypto | Implemented (docs/UI) | economy docs/screen | Maintain explicit non-crypto disclaimers. |
| Test mode honesty / no funds moved in app | Implemented | ledger `testMode: true`, UI disclosures | For production economy, massive legal/custody/provider work; keep unavailable until real. |
| Full Experience vs Basic Mode | Unavailable | No access gating model; activation state exists but not full/basic capability gating | **Required by Blueprint**. Needs careful, humane design and clear limits. |
| Peer compensation, no Union commission | Unavailable (no real payment rail) | no implementation | Requires provider/legal design; keep as record-only or unavailable. |
| No mandatory AI credit meters/provider charges | Implemented by absence | no meters | Preserve; disclose optional provider costs. |

## 7. Build, release, Android

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| Vite+Svelte web app build | Implemented, Verified | `npm run check/build/test` previously green | Keep CI green. |
| Android WebView APK (no Gradle) | Implemented, Verified for v0.1.0 | `scripts/build-apk.sh`, android shell, signed APK | v0.2.0 needs new versionCode/versionName, release pipeline, keystore custody policy. |
| GitHub Releases distribution | Implemented for Union v0.1.0 | `OriginLabs1/Union` releases | Must set up `OriginLabs1/Union-project` releases. |
| Other expected channels | Partial | Obtainium possible; F-Droid/Play not submitted | Need channel readiness artifacts. |
| Versioning discipline | Implemented | package.json + manifest + build script | Add release checklist automation and changelog/release notes for v0.2.0. |
| CI/workflows | Partial/Unknown | `.github` exists; not fully audited in this pass | Need CI for check/test/build/apk/site/release. |

## 8. Documentation/site

| Capability | Status | Evidence | Gap |
| --- | --- | --- | --- |
| Site/docs build from repo docs | Implemented | `scripts/build-site.mjs`, `site/`, `docs/` | Update for v0.2.0 blueprint/architecture/status labels. |
| Split app/site deployment | Implemented | deploy script + Cloudflare Pages projects | Must remap per user instruction carefully. |
| Public blueprint/status honesty | Partial | docs exist, but no v0.2.0 blueprint status matrix | Add blueprint page and capability matrix with labels. |

## Evidence notes

- Inspected: `package.json`, `src/lib/ai.ts`, `types.ts`, `db.ts`, `store.svelte.ts` (large sections), `relay.ts`, `screens/Ai.svelte`, `docs/architecture.md`, `docs/privacy.md`, `docs/economy.md`, `docs/build.md`, `docs/distribution.md`, `server/wrangler.toml`, Android manifest/build scripts.
- Verified externally in this session: GitHub repos `OriginLabs1/Union` and `OriginLabs1/Union-project` exist; `Union-project` is empty except initial README; Cloudflare token active; Pages projects `union-app` and `union-site` active with current domain mappings.
- Not fully audited: every screen/component, full server implementation, all tests, all CI workflows, Android Java source details, legal/payment operational readiness.

## Top gaps (priority order)

1. **P0 Model freedom foundation** — model/provider/runtime registry, truthful capability cards, lifecycle states, local/remote adapter contracts, no simulation.  
2. **P0/P1 Conversation continuity & data control** — model binding per message, explicit provider data disclosure, memory/project portability.  
3. **P1 Trustworthy action system** — tool registry, schemas, authorization, provenance, verification, recoverability.  
4. **P1/P3 Storage/interop contracts** — adapter interfaces for storage/providers/runtimes/agents; keep implementations replaceable.  
5. **Distribution/repo alignment** — bootstrap `Union-project` for v0.2.0 Android releases; remap `union-app.cculture.net` to docs/presentation site with safe cutover.
6. **Economic access model** — define and implement Full Experience / Basic Mode without coercion or data loss.

## Recommended immediate execution slice (done next)

Implement a **Model Freedom Foundation** inside the app codebase:

- Add explicit model/provider/runtime/capability types and status labels.
- Create a local model registry/catalog (no fake availability; unknown/unavailable where not verified).
- Refactor AI settings/state to use model profiles/adapters instead of one free-text endpoint.
- Update AI UI to show truthful model identity, provider, runtime, availability, and data-sharing warnings.
- Keep current OpenAI-compatible endpoint as an explicit "remote OpenAI-compatible adapter" (experimental/limited) with clear disclosure.
- Add docs: blueprint gap analysis, v0.2.0 plan, and model capability contract.

This slice does **not** claim local model inference on Android/WebView is implemented; it establishes the honest contract and UI/state required before real runtimes are added.