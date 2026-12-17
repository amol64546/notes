---
story_id: "1.13"
epic: 1
title: "Force session/token revocation on user deactivation or tenant suspension"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.13 — Force session/token revocation on user deactivation or tenant suspension

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-1`, `P0`, `closes-SC-K5`
- **Design:** Deactivating a user or suspending a tenant must synchronously call Keycloak's session-revocation endpoint (`POST /admin/realms/{realm}/users/{id}/logout`, or the realm-wide equivalent for tenant suspension) as part of the same transaction, not as a best-effort follow-up. Today no such call exists — SC-K5 notes "no introspection on the resource-server path" — so a deactivated user's live session/tokens survive until natural expiry, a real window even with story 1.5's shortened TTLs. Complements story 3.5's policy-epoch revocation, which covers machine/breath tokens, not human Keycloak sessions — the two are complementary, not redundant.
- **AC:** deactivating a user mid-session results in their next resource-server request being rejected within a defined SLA (e.g. <5s), not merely at next natural token expiry; the revocation call happens within the same transaction as the deactivation — a test that fails the revocation call also rolls back or flags the deactivation rather than leaving the user deactivated in one system and still logged in elsewhere; a tenant-suspension test confirms every active user in that tenant is logged out within the same SLA; a merely-idle (not deactivated) user is unaffected, confirming the mechanism doesn't over-fire; both the single-user and realm-wide revocation code paths are exercised, since they are different API calls.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
