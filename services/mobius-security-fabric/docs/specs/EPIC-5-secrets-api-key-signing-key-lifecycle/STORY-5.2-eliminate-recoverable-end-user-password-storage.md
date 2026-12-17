---
story_id: "5.2"
epic: 5
title: "Eliminate recoverable end-user password storage"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.2 — Eliminate recoverable end-user password storage

- **Owner:** Secrets Eng + Backend Eng · **Points:** 5 · **Labels:** `epic-5`, `P0`, `closes-SC-G2`, `closes-MAP-20`, `depends-on-1.1`, `depends-on-1.11`
- **Design:** Remove the `secret/data/engagements/*/credentials` Vault path that currently stores recoverable end-user passwords and is read back in the login code path at `:241-243`. Retire it alongside the ROPC removal (story 1.1), since ROPC is the primary consumer of a recoverable password, but first confirm whether the email-OTP retirement (story 1.11 — replacing `/v1.0/emails/sign-up`, `/otp-verify`, `/login-otp` with Keycloak-native email/OTP) also depends on this store, so the removals land as one coordinated change rather than leaving a dangling consumer. Replace any legitimate remaining credential-verification need with Keycloak's own hashed-credential store, never a Mobius-owned plaintext-recoverable path.
- **AC:** a code-level audit (grep across the codebase, not a doc review) confirms no application code path reads `secret/data/engagements/*/credentials` or any equivalent path for a plaintext or reversibly-encrypted end-user password; a Vault-path audit confirms the path is deleted or converted to write-only/hash-only with no read policy granted to any application identity; the ROPC removal (1.1) and this story land together or with this story strictly first, verified by confirming no window exists where ROPC is retired but the store is still readable-but-unused; the email-OTP retirement (1.11) is explicitly checked for a dependency on this store and either confirmed independent or sequenced after this removal.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
