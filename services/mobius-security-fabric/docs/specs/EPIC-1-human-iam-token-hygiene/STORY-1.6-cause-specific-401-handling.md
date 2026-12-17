---
story_id: "1.6"
epic: 1
title: "Cause-specific 401 handling"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.6 — Cause-specific 401 handling

- **Owner:** Backend Eng · **Points:** 3 · **Labels:** `epic-1`, `closes-SC-H5`, `closes-F-11`, `depends-on-1.15`
- **Design:** Per SC-H5 ("a provider 401 triggers unconditional refresh, masking revocation or an audience defect... diagram states refresh on any 401; client not examined"), distinguish the 401's specific cause before deciding to refresh: expired token, revoked token/session, wrong audience, insufficient scope, suspended user/tenant, or malformed token. Only pure expiry should trigger an automatic refresh; every other cause must surface as a terminal failure or trigger re-authentication, since refreshing would otherwise mask a real revocation, audience misconfiguration, or suspension. Bound the retry count so a persistent non-expiry 401 can't loop. The wire-level signal a caller uses to distinguish these causes (e.g. a `WWW-Authenticate` error code or response field) is defined by story 1.15, not by this story — this story consumes that contract, it doesn't invent it.
- **AC:** a 401 caused by policy denial (wrong audience or insufficient scope) triggers zero refresh calls, confirmed by an automated test; a 401 caused by pure token expiry triggers exactly one refresh attempt before retrying the original call; a 401 caused by a revoked session or suspended user does not trigger refresh and surfaces as a terminal error rather than a silent retry loop; retries are capped so a persistently-failing non-expiry 401 cannot loop indefinitely; both the "refreshes" and "does not refresh" branches are covered by automated tests gating CI.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
