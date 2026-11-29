# Union v0.2.0 Mobile UI Redesign

**Date:** 2026-11-29  
**Status:** Design direction (to be implemented in native Compose)

## Design intent

Union v0.2.0 mobile UI must feel **sleek, lovable, calm, confident, and state-of-the-art** - not a web page in an app shell. It should be premium but humane, futuristic but readable, expressive but never noisy.

## Principles

1. **Mobile-native first**: thumb reach, large touch targets, edge-to-edge layouts, system bars, gestures, haptics, predictive back.
2. **Calm clarity**: one primary action per screen; progressive disclosure; no dashboard clutter.
3. **Truthful UI**: model/runtime/availability/cost/data-sharing states are visible and honest. No fake "ready" states.
4. **Lovable detail**: motion has meaning; transitions preserve context; empty states guide, not scold.
5. **Accessible by default**: dynamic type, contrast, screen reader labels, reduced motion, 48dp targets.

## Visual direction

- **Tone**: "Luminous instrument" - warm light surfaces, deep ink text, restrained electric accent, subtle glass/blur only where it aids hierarchy.
- **Typography**: modern geometric sans for UI, mono only for IDs/hashes/technical provenance.
- **Color**: neutral base + one primary accent + semantic status colors. Status colors must also carry text/icon labels.
- **Shape**: rounded, soft containers (cards/sheets/chips), but disciplined spacing grid.
- **Motion**: 200-350ms ease-out for standard transitions; spring only for tactile micro-interactions; respect reduced motion.

## Information architecture

Primary tabs (max 5):
- **Home** - daily state, next action, recent activity, trust/status.
- **People** - connections, requests, consent.
- **AI** - conversations, model manager entry point, memory/projects.
- **Spaces** - communities, learning, experiences, presence.
- **You** - identity, economy, settings, operations, backup.

Model Manager is a first-class flow inside AI/You: profile cards show provider, runtime, lifecycle, evidence, capabilities, privacy/cost disclosure.

## Key screens to redesign from scratch

| Screen | Purpose | v0.2.0 requirement |
|---|---|---|
| Onboarding | Create/import identity | Clear trust story: on-device keys, no mandatory server; backup reminder; no dark patterns |
| Home | Orientation | "What matters now" card, truthful status, quick actions |
| AI Chat | Assist + act | Model chip always visible; message provenance; approvals before consequential actions |
| Model Manager | Genuine model freedom | Catalog/installed/active states; unavailable states explicit; remote disclosure before enable |
| People/Messages | Consentful communication | Request/accept scopes clear; sealed/local/peer state visible |
| Economy | Stewardship | Test-mode/real-status always explicit; no fake balances/payments |
| Settings/Operations | Control | Export/import, diagnostics, permissions, audit/provenance, peer sync status |

## Component system (Compose)

- `UnionScaffold`, `UnionTopBar`, `UnionBottomNav`
- `UnionCard`, `UnionSurface`, `UnionSheet`, `UnionDialog`
- `UnionButton` (primary/secondary/ghost/danger), `UnionChip`, `UnionBadge`
- `UnionStatusPill` (Implemented/Verified/Experimental/Unavailable/Unknown)
- `ModelProfileCard`, `CapabilityMatrix`, `ProvenanceRow`, `ConsentScopePicker`
- `EmptyState`, `ErrorState`, `LoadingSkeleton` (no deceptive spinners for unavailable features)

## UX rules for AI/model freedom

- Model picker shows: **name, provider, runtime, lifecycle, evidence, capabilities, privacy, cost**.
- "Unavailable" is selectable only for details, never for activation.
- Remote endpoint setup asks for URL/model/key with plain-language data disclosure.
- Every assistant message shows provenance metadata (model/profile/runtime/evidence).
- No "download/install/verify" affordance unless actually implemented.

## Performance/accessibility

- Target Android 8+ / 4GB RAM devices; avoid heavy blur over large animated areas.
- Lists virtualized; images/media bounded; background work off main thread.
- Support font scaling, TalkBack, high contrast, reduced motion.
