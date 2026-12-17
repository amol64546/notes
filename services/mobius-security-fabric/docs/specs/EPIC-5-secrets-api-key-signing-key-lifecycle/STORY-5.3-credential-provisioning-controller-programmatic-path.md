---
story_id: "5.3"
epic: 5
title: "Credential Provisioning Controller: programmatic path"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.3 — Credential Provisioning Controller: programmatic path

- **Owner:** Secrets Eng · **Points:** 8 · **Labels:** `epic-5`
- **Design:** Implement the `requested → pending_approval → provisioning → validating → active` state machine (§5.9) as a persisted Postgres state column with a transition-audit table, not an in-memory flag. **Connection creation (resolved during Epic 5's grilling, 2026-08-13 — this story owns the shared creation surface, 5.4 covers only the interactive-path-specific behavior after creation):** `POST /security/v1/connections {tenant_id, world_constraints, provider, provider_account_id, environment, auth_profile, connection_class, provisioning_path: "programmatic" | "interactive"}` creates the Connection Catalog (§5.7.2) row in `requested`; `provisioning_path` determines which of this story's or 5.4's flow handles everything from there. `GET /security/v1/connections/{id}` (read; consumed by the broker's Connection Catalog lookup, §5.7.1 step 4). For the programmatic path specifically: authenticate to the provider's management API using a documented bootstrap credential (platform workload identity, HSM-backed key, cloud workload federation, or an approved one-time wrapped secret, per §5.9's bootstrap discipline); capture the provider's one-time-issued secret directly into protected memory; write it to Vault at the connection's path (`secret/mobius/{environment}/{connection_class}/{provider_account}/{connection_id}/{version}`); run a canary call against the provider to confirm it works; only then transition to `active`. **High-privilege second-approver gate (resolved during Epic 5's grilling, 2026-08-13):** a programmatic connection can be just as high-privilege as an interactive one (e.g. an automated financial-provider integration) — a connection flagged high-privilege (by `connection_class`, mirroring 5.4's own privilege classification) requires a distinct approver's explicit action before leaving `pending_approval`, identical to 5.4's rule; privilege level gates approval, not which path provisioned the connection. A non-high-privilege programmatic connection may leave `pending_approval` automatically once its bootstrap credential is confirmed documented/approved.
- **AC:** the one-time provider secret never appears in any application log, HTTP response, trace span, or error message anywhere in the pipeline, verified by a log/trace audit across the full flow; a failed canary call blocks the transition to `active`; the transition-audit table records every stage transition with connection_id, timestamp, actor, and result; a provisioning attempt using an undocumented or ad hoc bootstrap mechanism is rejected or flagged, not silently allowed; a high-privilege programmatic connection cannot reach `active` without a recorded second-approver action distinct from the requester's identity, mirroring 5.4's test for the interactive path; a non-high-privilege programmatic connection is confirmed to proceed without requiring that second approval, confirming the gate is privilege-driven, not applied blanket.

## API contract

Per constitution §0's API design gate (new control-plane surface —
this is the connection-creation entry point both 5.3 and 5.4 build on
top of) — filled from `docs/standards/api-contract-template.md`:

| Field | This story's answer |
|---|---|
| API surface name | Connection Catalog creation API |
| Resource | `connection` (identified by `connection_id`) |
| Kind | Resource + state-machine commands |
| Primary actor | Workload or human operator (creates); Provisioning Controller (drives `requested → active`) |
| Tenant boundary | `tenant_id` recorded at creation; enforced by every later consumer (broker step 4, §5.7.1) |
| Allowed states (valid source → target) | Creation produces `requested`; `requested → pending_approval → provisioning → validating → active` per the Design section; further transitions (`rotating`, `degraded`, `reauthorization_required`, `suspended`, `revoking`, `revoked`, `destroyed`) are owned by 5.5/4.6/5.9 respectively, not this endpoint |
| Preconditions | Caller is an authenticated internal service or admin; `provisioning_path` is one of the two supported values |
| Postconditions | A new Connection Catalog row in `requested`; no Vault write yet (that happens later, per-path) |
| Idempotency rule | `POST /connections` is idempotent via an `Idempotency-Key` — a retried create with the same key and payload returns the existing row rather than creating a duplicate |
| Synchronous result | The created connection row (with `state: "requested"`) or a typed validation error |
| Asynchronous events | A Chitra evidence event (Epic 7) on creation and on every subsequent state transition |
| Failure modes | Non-recoverable per-call; caller corrects and retries |
| Retry behavior | Safe to retry — idempotency rule above |
| Compensation behavior | None — an unwanted `requested` row is corrected by never advancing it (it never reaches `active` without the rest of this story's/5.4's flow) |
| Security policy | Creation is restricted to authenticated internal callers; approval identity for the high-privilege gate must be distinct from the requester |
| Audit requirements | Every transition logged with caller identity, prior/new state, timestamp |
| Observability fields | `connection_id`, `provisioning_path`, `connection_class` |
| Version | Unversioned API surface at launch |
| Extension points | A third provisioning path (if one is ever needed) would be a new `provisioning_path` value plus a new owning story, not a new endpoint |
| Non-goals | Does not itself provision the credential (this story's/5.4's flow, post-creation); does not resolve capabilities or policy (3.1/3.2's job) |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
