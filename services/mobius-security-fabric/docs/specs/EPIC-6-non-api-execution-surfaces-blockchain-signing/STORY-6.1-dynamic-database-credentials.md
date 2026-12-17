---
story_id: "6.1"
epic: 6
title: "Dynamic database credentials"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.1 — Dynamic database credentials

- **Owner:** Backend Eng · **Points:** 8 · **Labels:** `epic-6`, `closes-SC-I1`, `closes-SC-I2`
- **Design:** Build the database adapter as its own small service following the attest → authorize → native-action → evidence pattern (§5.10): attest via mTLS/SVID or the §5.2.6 non-mesh SDK, authorize the breath JWT against the PDP, then mint credentials through Vault's database secrets engine so every credential is short-lived and scoped to one breath rather than a long-lived shared DB user. The adapter is a query-template gateway, not a raw SQL passthrough — it accepts only pre-registered, parameterized query templates and enforces schema, operation type (read/write/DDL), tenant, row, cost, and result-size limits before executing, drawing tenant/row scoping from the breath's tenant/world claims. Reject any request whose template, schema, or operation isn't in the registered allowlist at the gateway layer, before the query ever reaches Vault-issued credentials. Emit an evidence event (§5.12) per query execution correlating breath_id, connection_id, and result_class. **Open, flagged during Epic 6's grilling (2026-08-13), not decided here:** "pre-registered" above has no specified storage location for the query-template registry — the Connection Catalog schema (§5.7.2) has no field for it today. Same open question as 6.7's contract/function-selector allowlists; do not assume a location (a Catalog `adapter_config` extension vs. a dedicated table) until resolved.
- **AC:** a query against a schema/table/operation not in the connection's registered allowlist is denied before any credential is issued; a query whose estimated cost or result size exceeds the configured ceiling is rejected rather than throttled after the fact; Vault-issued DB credentials expire and become unusable shortly after the breath's TTL, verified by attempting reuse post-expiry; a request scoped to tenant A cannot read or write rows belonging to tenant B even via a crafted query parameter; a database breath cannot exceed any of its approved limits end-to-end (§25 t.38).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
