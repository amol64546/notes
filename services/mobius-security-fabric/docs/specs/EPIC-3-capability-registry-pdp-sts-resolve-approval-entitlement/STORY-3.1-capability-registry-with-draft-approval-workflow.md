---
story_id: "3.1"
epic: 3
title: "Capability Registry with draft→approval workflow"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.1 — Capability Registry with draft→approval workflow

- **Owner:** SecPlat Eng · **Points:** 8 · **Labels:** `epic-3`, `closes-self-escalation-risk`
- **Design:** Postgres-backed `capabilities` table, primary key `(capability_id, version)`, columns: `owner`, `semantics_ref`, `actions TEXT[]`, `resource_types TEXT[]`, `side_effect`, `approved_workloads JSONB` (`[{spiffe_id, artifact_policy}]`), `connection_classes TEXT[]`, `data_classes TEXT[]`, `policy_package`, `evidence_profile`, `state` (default `draft`), `created_by`, `approved_by`, `created_at`, `approved_at`. State machine: `draft → pending_approval → active → deprecated → revoked`. API surface: `POST /security/v1/capabilities` (creates a draft; caller identity recorded as `created_by`), `POST /security/v1/capabilities/{id}/{v}/submit` (transitions `draft → pending_approval`; caller must be `created_by` — this is the explicit act of putting a draft up for review, not automatic on creation), `POST /security/v1/capabilities/{id}/{v}/approve` (transitions `pending_approval → active`; requires an approver identity distinct from `created_by`), `POST /security/v1/capabilities/{id}/{v}/deprecate` (transitions `active → deprecated`; ordinary retirement, e.g. superseded by a newer version), `POST /security/v1/capabilities/{id}/{v}/revoke` (transitions `active` or `deprecated → revoked`; the emergency/incident-response path — distinct from `deprecate` because a revoke may need to happen immediately on suspected compromise rather than following normal retirement), `GET /security/v1/capabilities/{id}/{v}` (read, consumed by the PDP and Breath Validator for capability lookups), `GET /security/v1/capabilities/{id}/{v}/status`. **Enforcement rule (the one load-bearing line in this story):** `/approve` MUST reject with an authorization error any request where the calling identity equals the row's `created_by` — this is the sole mechanism that prevents a compromised or malicious workload from self-escalating its own capability into `active` state. `/submit`, `/deprecate`, and `/revoke` have no such self/other restriction — a capability's own creator may submit it, and either the owner or an admin may deprecate/revoke it.
- **AC:** a workload attempting to approve a capability it created itself (caller identity == `created_by`) is rejected by `/approve`, verified via an automated privilege-escalation test; a capability cannot reach `active` via any path other than `draft → submit → pending_approval → approve → active` (no direct `draft → active` or `draft → pending_approval` write is exposed outside `/submit`, and no direct `→ active` write is exposed outside `/approve`); `/approve` called on a capability still in `draft` (never submitted) is rejected — approval is only valid from `pending_approval`; `GET /{id}/{v}/status` reflects the correct current state immediately after each transition; a `revoked` or `deprecated` capability is still readable via `GET /{id}/{v}` for audit purposes but cannot be re-approved, re-submitted, or re-activated; `/revoke` succeeds from either `active` or `deprecated` (the emergency path doesn't require going through `/deprecate` first), while `/deprecate` only succeeds from `active`; concurrent approve calls from two distinct non-creator identities result in exactly one successful transition, not a double-approval race.

## API contract

Per constitution §0's API design gate (new control-plane surface, not
reuse under ADR-0004's carve-out) — filled from
`docs/standards/api-contract-template.md`:

| Field | This story's answer |
|---|---|
| API surface name | Capability Registry API |
| Resource | `capability` (identified by `capability_id` + `version`) |
| Kind | Resource + state-machine commands |
| Primary actor | Workload (creates/submits its own drafts), human approver/admin (approve/deprecate/revoke) |
| Tenant boundary | Capabilities are platform-scoped, not tenant-scoped — `owner` identifies the owning team, not a tenant; no cross-tenant concern at this layer |
| Allowed states (valid source → target) | `draft → pending_approval` (`/submit`), `pending_approval → active` (`/approve`), `active → deprecated` (`/deprecate`), `active → revoked`, `deprecated → revoked` (`/revoke`) |
| Preconditions | `/submit`: caller == `created_by`; `/approve`: caller != `created_by`; `/deprecate`/`/revoke`: caller is owner or admin |
| Postconditions | `state` column updated; `approved_by`/`approved_at` set only by `/approve` |
| Idempotency rule | Each transition endpoint is idempotent on `(capability_id, version)` + target state via an `Idempotency-Key` — a retried `/approve` call that already succeeded returns the same result rather than erroring or double-transitioning |
| Synchronous result | Updated capability row (new `state`) or a typed rejection (`SELF_APPROVAL_DENIED`, `INVALID_TRANSITION`, `NOT_FOUND`) |
| Asynchronous events | A Chitra evidence event (Epic 7) on every transition, especially `/approve` and `/revoke` |
| Failure modes | Non-recoverable per-call; caller must correct the request (e.g. use a different approver identity) and retry, not blindly retry the same call |
| Retry behavior | Safe to retry any transition call — idempotency key covers duplicate submission |
| Compensation behavior | None — an incorrect transition is corrected by a subsequent forward transition (e.g. `/revoke`), not an undo |
| Security policy | `/approve`'s creator-exclusion check (above) is the load-bearing control; all write endpoints require an authenticated caller identity, never anonymous |
| Audit requirements | Every state transition emits an evidence event recording caller identity, prior state, new state, and timestamp |
| Observability fields | `capability_id`, `version`, `state` transition, caller identity on every write |
| Version | Capability `version` is part of the resource key itself, not an API version — the API surface itself is unversioned at launch |
| Extension points | None identified for launch |
| Non-goals | Does not produce capabilities from onboarded/"eaten" APIs (MAP-35, unscoped design work per spec §9); does not perform policy evaluation (PDP's job, 3.2) |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
