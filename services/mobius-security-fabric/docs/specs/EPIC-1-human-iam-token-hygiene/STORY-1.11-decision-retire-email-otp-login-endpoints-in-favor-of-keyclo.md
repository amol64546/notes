---
story_id: "1.11"
epic: 1
title: "Decision: retire email-OTP login endpoints in favor of Keycloak-native"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.11 — Decision: retire email-OTP login endpoints in favor of Keycloak-native

- **Owner:** IAM Eng · **Points:** 1 · **Labels:** `epic-1`, `decided-not-spiked`
- **Design:** `mobius-iam-service` has an existing passwordless email-OTP path (`/v1.0/emails/sign-up`, `/otp-verify`, `/login-otp`). **Decided, not spiked:** retire in favor of Keycloak-native email/OTP flows — the small current user base makes a custom-authenticator-SPI bridge (needed to preserve the exact existing behavior inside Keycloak) not worth building. Fold the endpoint removal into story 1.1's login-facade cleanup rather than shipping it as a separate migration.
- **AC:** `/v1.0/emails/sign-up`, `/otp-verify`, and `/login-otp` are all removed (404/410, not merely unreferenced) as part of the same change that ships story 1.1; where Keycloak-native email/OTP is configured for a realm, it is the only passwordless path available in that realm post-cutover; where it is not configured, no passwordless path exists in that realm at all — no silent fallback to the retired endpoints; the removal is verified against the full endpoint inventory from stories 0.1/0.2 to confirm no other internal code path still calls the retired controller.

## Verification

Checked: spec §7.1's existing-API inventory table previously listed this
endpoint group's disposition as "Open — unresolved (§9)," contradicting
§5.1's decision and line 869's own forward-pointer saying it was "now
decided" — corrected during this program's grilling pass (2026-08-12) to
remove the contradiction. Honestly: this label is `decided-not-spiked`
because no rigorous investigation (e.g. a working prototype of the
Keycloak custom-authenticator-SPI alternative) backs the decision — it
was made on cost/benefit grounds (small user base makes the SPI bridge
not worth building) without a dedicated identity expert's review, per
`docs/PROGRAM-RATIONALE.md`'s compensating-control posture. No further
research was performed beyond confirming the endpoint list against the
existing Swagger/codebase inventory.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
