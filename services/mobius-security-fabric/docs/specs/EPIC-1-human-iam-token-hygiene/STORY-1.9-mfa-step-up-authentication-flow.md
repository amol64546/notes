---
story_id: "1.9"
epic: 1
title: "MFA / step-up authentication flow"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.9 — MFA / step-up authentication flow

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-1`
- **Design:** Implement a conditional OTP/WebAuthn Keycloak authentication flow, enforced via the `acr=mfa` required action on every realm-admin write operation per spec §5.1, mandatory there and gated by a binary per-tenant on/off flag for regular tenant users. Dynamic risk-based triggering (as opposed to a static per-tenant flag) is out of scope for launch — see fast-follow story 1.16. This story explicitly does not depend on story 1.10's re-enrollment/retirement work: it only needs a Keycloak-native MFA credential to exist, and per spec §5.1 it doesn't matter whether that credential came from a fresh enrollment or a 1.10 re-enrollment — either satisfies the requirement, so this can ship on its own timeline.
- **AC:** an admin-realm write request carrying a token without `acr=mfa` is rejected; the same write succeeds once the user completes step-up MFA and holds a token with `acr=mfa`; a regular tenant-user write succeeds without MFA when the tenant's MFA flag is off, and requires step-up when it's on, confirming MFA isn't blanket-mandatory outside the admin realm; step-up is exercised against both an OTP credential and a WebAuthn credential to confirm both paths work; the flow behaves identically for a user whose MFA credential came from a fresh enrollment versus one who re-enrolled per story 1.10.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
