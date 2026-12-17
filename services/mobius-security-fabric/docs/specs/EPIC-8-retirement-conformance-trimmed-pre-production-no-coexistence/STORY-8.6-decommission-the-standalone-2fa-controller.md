---
story_id: "8.6"
epic: 8
title: "Decommission the standalone 2FA controller"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-8.6 — Decommission the standalone 2FA controller

- **Owner:** IAM Eng · **Points:** 2 · **Labels:** `epic-8`, `depends-1.10`
- **Design:** Per spec §5.1's MFA approach, this is a direct re-enrollment (existing TOTP devices are dropped, users re-enroll under Keycloak-native MFA) rather than a secret-migration job — justified because the current user base is small enough that building migration tooling costs more than the one-time re-enrollment friction. Once story 1.10 confirms Keycloak-native MFA re-enrollment works end-to-end, delete the route handlers and any supporting service code for `POST /v1.0/2fa/submit` and `POST /v1.0/2fa/reset-mfa-disable`. No extended migration-tracking period, dual-running window, or gradual realm-by-realm rollout is needed at current scale — if the user base grows substantially before this ships, revisit toward a real migration job, per the spec's explicit caveat.
- **AC:** both endpoints are deleted (404, not disabled) and confirmed absent by code/route inspection; every realm has been switched to Keycloak-native MFA and none still targets the standalone controller, confirmed by a realm-by-realm check; users who previously enrolled TOTP via the old controller have successfully re-enrolled (or an explicit communication/deadline record exists for those who haven't); no remaining service code references the standalone controller's endpoints or its underlying TOTP-storage table.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
