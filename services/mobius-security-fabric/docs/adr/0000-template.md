# ADR-NNNN: <title>

- **Status:** Proposed | Accepted | Superseded by ADR-NNNN
- **Date:** YYYY-MM-DD
- **Story/Epic:** STORY-N.M (if applicable)

## Context

What situation forced this decision? What's the constraint that makes the
obvious answer not simply correct? Cite `SC-XX`/`MAP-XX`/`T-XX` evidence
where it exists rather than asserting.

## Decision

The decision, stated plainly, one sentence if possible.

## Rationale

Why this and not the alternatives. What was ruled out and why.

## Consequences

What this makes easier, what it makes harder, what it defers or requires
later (a fast-follow item, a cutover step, a migration).

## Verification

**Required for any decision involving a security/identity judgment call**
(required generally; optional for purely mechanical decisions with no
real alternative). No dedicated security/identity expert reviews this
program's decisions — this section is the compensating control: what was
actually checked before deciding, not just reasoned about internally.

List what was consulted, dated: official docs, RFCs/standards, vendor
documentation, prior findings in this repo (`SC-XX`/`MAP-XX`/`T-XX`,
existing ADRs). "Reasoned from first principles" is not a substitute for
checking — this program has already corrected itself twice
(`AGENTS.md`'s Keycloak realm-scaling and cross-realm admin-permission
findings) by verifying instead of asserting.

---
Copy this file to `NNNN-short-slug.md` with the next sequence number. Don't
delete a superseded ADR — mark it superseded and link forward.
