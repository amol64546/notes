---
story_id: "8.4"
epic: 8
title: "Adversarial verification pass"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-8.4 — Adversarial verification pass

- **Owner:** Security/SRE (ideally not the component's own builder) · **Points:** 13 · **Labels:** `epic-8`, `P0`
- **Design:** Run a structured red-team pass covering: token substitution, replay, refresh-token theft, client impersonation, cross-tenant access, ACL/SpiceDB policy bypass (attempt to reproduce the MAP-15/T-03 grant path pre- and post-migration), secret exfiltration — including a direct T-03 replay attempt against the post-9.1-and-5.8 state, i.e. attempt the exact `POST /v1/node-relation` grant-then-Vault-read sequence from spec §6.2 and confirm the Vault `auth/cert` policy binding (§5.8) refuses it regardless of the SpiceDB relation's existence — workload identity spoofing, SSRF against the connector/broker allowlist, and unauthorized blockchain signing (attempt to get Web3Signer to sign caller-supplied bytes rather than transaction-builder-reconstructed bytes per §5.11). Run this deliberately early, while stakes (real user/tenant data, production traffic) are still low, rather than after go-live. Each attempted exploit should be tied to its MAP finding/trace ID so results are directly comparable to the spec's threat catalogue.
- **AC:** every attempted exploit path is documented with its outcome (blocked / succeeded / partially succeeded) and mapped to a MAP-ID or trace; the T-03 replay-after-9.1-and-5.8 attempt specifically fails (grant recorded in SpiceDB, if it can even be created, produces no Vault credential); all findings rated critical or high are remediated and re-tested closed before Epic 8 is marked done; medium/low findings are triaged with an explicit accept/defer decision, not silently dropped; results are published as a formal decision record with an explicit GO / CONDITIONAL GO / NO-GO recommendation; the decision record names the reviewer(s) and confirms they were not the original builder of the component under test.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
