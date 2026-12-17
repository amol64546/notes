# Mobius Security Fabric

The security control-plane program closing 26 confirmed live exposures in
Mobius's IAM/ACL stack and standing up new capability-projection,
policy-decision, and evidence components. Single context — see
`docs/agents/domain.md` for why this repo hasn't split into multiple
`CONTEXT.md`s.

Seeded 2026-08-12 from the terminology section already in
`docs/design/AGENTS.md`. The `domain-modeling` skill maintains this file
from here — challenge and sharpen terms as they come up during
implementation rather than treating this as fixed.

## Language

### Identity & authorization

**Realm**:
A Keycloak identity boundary. Answers "who are you," nothing else.
_Avoid_: conflating with tenant or world — those are authorization-layer
concepts (what someone can see/do), not identity.

**Breath / breath token**:
One authorized, short-lived (2–10 min, or 30–60s one-use for high-risk),
single-purpose action.
_Avoid_: "session" — a breath token is not a session and doesn't behave
like one (no renewal, narrowly scoped to one action).

**Resolve**:
The one service allowed to turn caller-supplied hints (a platform ID, a
product ID) into an authoritative tenant/world/capability answer. Exists
specifically to stop caller-supplied identifiers from becoming trusted
claims.

**PDP / PEP**:
Policy Decision Point (decides) / Policy Enforcement Point (checks a
decision was made and enforces it). The PDP composes SpiceDB
(relationships) + OPA (rules) + Entitlement (budget, fast-follow).

**Broker**:
The only component allowed to touch a real external-provider credential.
Sharded by risk class (LLM/API, financial, blockchain).

### Evidence & governance

**Chitra**:
The evidence/audit plane. Hash-chained, allowlisted fields only — never
secrets.

### Program vocabulary

**Fast-follow**:
Explicitly deferred past the 4-month launch, with stated reasoning.
_Avoid_: using this for anything silently dropped — a fast-follow item is
tracked (see the JIRA plan's "Launch scope vs. fast-follow" table), not
forgotten.

**SC-XX / MAP-XX / T-XX**:
Citation IDs. `SC-` = Scenario Catalogue exposure. `MAP-`/`T-` = the
Aug 8 architecture review's finding/failure-trace numbering. Cite these
when referencing why a design decision exists, rather than restating the
finding from memory.
