---
story_id: "1.10"
epic: 1
title: "Retire the standalone 2FA controller; existing users re-enroll MFA in Keycloak directly"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.10 — Retire the standalone 2FA controller; existing users re-enroll MFA in Keycloak directly

- **Owner:** IAM Eng · **Points:** 2 · **Labels:** `epic-1`, `descoped-from-migration`
- **Design:** `mobius-iam-service` has an existing TOTP flow (`POST /v1.0/2fa/submit`, `/v1.0/2fa/reset-mfa-disable`). Given the small current user base, this ships as a direct one-time re-enrollment communicated to existing users, not an Admin-API secret-migration pipeline — building migration tooling to avoid a low-cost re-enrollment isn't worth the engineering time at current scale (revisit toward a real migration job only if the user base grows substantially before this ships, per spec §5.1's caveat). The standalone 2FA Controller is retired once Keycloak-native MFA is confirmed working, not kept running indefinitely as a bridge — a live bridge is itself unretired attack surface.
- **AC:** existing users are notified of the one-time re-enrollment requirement and can complete Keycloak-native MFA enrollment (OTP or WebAuthn) in a single guided step; after re-enrollment, `POST /v1.0/2fa/submit` and `/v1.0/2fa/reset-mfa-disable` return 404/410, not merely unused; no period exists where both the standalone controller and Keycloak-native MFA are simultaneously accepted as valid for the same user past the communicated cutover date; a spot-check confirms no lingering reference to old TOTP secret storage remains reachable via any live endpoint.

## Verification

Checked: spec §3's decision table and §7.1's existing-API inventory table
both previously said TOTP credentials would be "migrated" into Keycloak,
contradicting §5.1's actual decision (this story's own basis) to use
direct re-enrollment instead — both tables corrected during this
program's grilling pass (2026-08-12) to remove the contradiction.
Re-enrollment vs. migration is a real security/UX tradeoff (accepting a
one-time re-enrollment burden and a brief credential gap per user, vs.
building Admin-API secret-migration tooling): decided by cost/benefit at
current user-base scale, not by a formal security review — no dedicated
identity expert is available (see `docs/PROGRAM-RATIONALE.md`). Revisit
per spec §5.1's own caveat if the user base grows substantially before
this ships.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
