---
story_id: "4.6"
epic: 4
title: "Cause-specific provider-response handling"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.6 — Cause-specific provider-response handling

- **Owner:** SecPlat Eng · **Points:** 5 · **Labels:** `epic-4`, `closes-SC-H6`, `depends-on-5.9`
- **Design:** Classify every provider auth-failure into the distinct causes the §5.7.5 error model enumerates — expired, revoked, wrong-audience, insufficient-scope, suspended, or malformed — before deciding whether to refresh. Map `expired` to a single automatic refresh; map revoked/suspended/wrong-audience/insufficient-scope to `PROVIDER_REAUTH_REQUIRED`, transitioning the connection into `reauthorization_required` (§5.9's state machine) rather than retrying; map malformed to `PROVIDER_AUTH_FAILED` with no refresh attempt at all. Maintain a refresh-attempt counter/backoff so even an unclassified or ambiguous provider response cannot trigger unbounded refresh. **This story owns entry into `reauthorization_required` only.** Recovery out of it (re-enrollment via `/reauthorize`), and the deliberate `suspend`/`revoke`/`destroy` transitions, are story 5.9's scope — flagged during Epic 4's grilling (2026-08-13) as a gap where 6 of §5.9's 11 connection states had no owning story at all.
- **AC:** an expiry response triggers exactly one automatic refresh attempt and succeeds; a revoked or suspended response transitions the connection to `reauthorization_required` and triggers zero further automatic refresh attempts; a wrong-audience or insufficient-scope response surfaces as `PROVIDER_SCOPE_INSUFFICIENT`/`PROVIDER_REAUTH_REQUIRED` rather than being retried; a malformed response returns `PROVIDER_AUTH_FAILED` without ever calling refresh; injecting 100 consecutive revoked-grant responses in a test produces at most one reauthorization transition and zero refresh calls, proving the infinite-refresh-loop fix.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
