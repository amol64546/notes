---
story_id: "1.16"
epic: 1
title: "Fast-follow: dynamic risk-based MFA step-up trigger for tenant users"
source: docs/grilling/EPIC-1-log.md
status: not-started
---

# STORY-1.16 — Fast-follow: dynamic risk-based MFA step-up trigger for tenant users

- **Owner:** IAM Eng · **Points:** TBD (unscoped — this is a placeholder pending design) · **Labels:** `epic-1`, `fast-follow`, `depends-on-1.9`
- **Design:** Story 1.9 ships a binary per-tenant on/off MFA flag for launch — no dynamic risk signal. This story defines and implements the actual risk-based trigger the original design intended (e.g. new device, new geography/IP range, anomalous access pattern) that would step a tenant user up to MFA even when their tenant's flag is off, or skip step-up for a low-risk action even when it's on. This is unscoped design work, not a refinement of an existing mechanism — it needs its own risk-signal source, policy owner, and decision on where that policy lives (Keycloak authentication flow condition, PDP, or a dedicated risk service).
- **AC:** a named risk-signal source and policy owner are identified before this story is estimated with real points; the trigger logic is testable — a specific documented signal (e.g. new device fingerprint) reliably produces a step-up prompt, and its absence does not; the binary per-tenant flag from story 1.9 continues to work as an override (a tenant can still force MFA always-on regardless of risk score); no tenant that had the story 1.9 binary flag off is silently left with zero MFA coverage once this ships — risk-based triggering is additive, not a replacement floor.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Origin:** filed during this program's grilling pass (2026-08-12) —
see `docs/grilling/EPIC-1-log.md`. Descoped out of story 1.9's launch
scope because no risk-signal criteria existed anywhere in the plan;
this story is intentionally a placeholder until that design work happens,
not a ready-to-implement spec.
