---
story_id: "1.5"
epic: 1
title: "Short access-token lifetime + refresh rotation & reuse detection"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.5 — Short access-token lifetime + refresh rotation & reuse detection

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-1`, `P0`, `closes-SC-C7`, `closes-F-10`
- **Design:** Access-token TTL 5–15 min (down from the current ~12h RS256 access token catalogued in story 0.2). Enable Keycloak's built-in refresh-token rotation and reuse detection on all production clients — this directly closes SC-C7, where a used refresh token remains valid today so a stolen copy grants a parallel session (`revokeRefreshToken` measured off). On detecting reuse of an already-rotated refresh token, Keycloak revokes the entire session family the token belonged to, not just the reused token itself.
- **AC:** an access token issued under the new config expires within the 5–15 min window; replaying a refresh token after it has already been rotated results in the entire session family being revoked, not just the replayed token rejected; a steal-and-replay game day confirms an attacker holding a copy of a legitimate refresh token cannot sustain a parallel valid session once the legitimate client rotates first (§25 t.10); the original legitimate session is also terminated as part of the reuse-triggered revocation, not left running while only the attacker's attempt fails; the game day confirms `revokeRefreshToken`-equivalent behavior is actually invoked, via log/metric evidence, not merely configured.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
