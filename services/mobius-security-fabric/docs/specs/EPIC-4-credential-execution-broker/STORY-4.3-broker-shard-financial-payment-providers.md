---
story_id: "4.3"
epic: 4
title: "Broker shard: financial/payment providers"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.3 — Broker shard: financial/payment providers

- **Owner:** SecPlat Eng · **Points:** 8 · **Labels:** `epic-4`, `sharding`, `closes-MAP-24`, `depends-on-4.1`, `depends-on-4.5`, `depends-on-3.8`
- **Design:** Deploy `mobius-broker-financial` as its own namespace with its own `ServiceAccount`/SPIFFE identity and Vault `auth/cert` role scoped to the `connection_class` values used for payment connectors, following §5.8's policy template bound to this shard's role only. Outbound connector definitions for payment providers (e.g. `connectors/stripe_charges.go`) enforce a narrower, code-reviewed operation set per §5.7.3 given the higher blast radius of a payment credential versus an LLM API key. Callers into this shard are typically payments-service identities (e.g. `spiffe://prod.mobius.internal/ns/payments/sa/payments-service`), and per MAP-06/T-04 any capability requiring human delegation for a high-value action (a payout, a wallet transfer) must carry the `initiating_human` claim — the PDP denies its absence for those capabilities before the request ever reaches this shard. Default-deny `NetworkPolicy` and `PeerAuthentication: STRICT` apply as with every namespace in §4.
- **AC:** this shard cannot resolve an LLM/API-provider or blockchain-signing connection, verified by an isolation test mirroring 4.2's; a payout- or wallet-transfer-class request lacking the `initiating_human` claim is denied by the PDP before reaching this shard, not silently permitted; a request whose `intent_hash` doesn't match a Human-Approval-Service-recorded approval (when required) is denied even with an otherwise-valid breath-JWT, per MAP-14's hash binding; the financial outbound connector rejects a call to an unapproved hostname/path/method under a red-team test suite run specifically against payment connectors; this shard's own resolution of an in-scope financial connection succeeds end-to-end as the positive-path control.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
