---
story_id: "3.7"
epic: 3
title: "Issuer registry"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.7 — Issuer registry

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-3`, `closes-MAP-05`
- **Design:** New Postgres table `issuers`: `issuer_url TEXT PRIMARY KEY`, `realm TEXT NOT NULL`, `tenant_id TEXT`, `state TEXT NOT NULL DEFAULT 'pending'` (state machine `pending → active → retired`), `activated_at TIMESTAMPTZ`, `retired_at TIMESTAMPTZ`. This table is what makes "no unknown production issuer remains" a checkable statement across per-tenant Keycloak realms (which mean many issuers, not one). API surface, mirroring the Capability Registry's own explicit-endpoint pattern (3.1) rather than leaving the state machine as unmanaged prose: `POST /security/v1/issuers` (realm provisioning's async job writes a `pending` row when a new tenant/agent-tenant realm is created — this is the only caller, not a general-purpose registration API), `POST /security/v1/issuers/{issuer_url}/activate` (admin-only, `pending → active`; a distinct, audited step — not automatic on row creation), `POST /security/v1/issuers/{issuer_url}/retire` (admin-only, `active → retired`), `GET /security/v1/issuers/{issuer_url}` (read, consumed by the STS and Breath Validator for the check below). Both the **STS** (3.3, at mint time) and the **Breath Validator** (story 2.5, at validation time) check a token's `iss` claim against this registry's `active` entries, not against a single hardcoded expected issuer value. **Unresolved, flagged during grilling (2026-08-13), not decided here:** this registry exists because "per-tenant Keycloak realms mean many issuers" — but story 3.3's breath JWT has a single, exact, always-the-same Mobius STS `iss` value, so checking that one value against this many-row registry is a permanent no-op. The more plausible reading is that the STS should check the *`initiating_human`'s* nested `act` claim's issuer (the per-tenant Keycloak realm that authenticated that human) against this registry at mint time, and the Breath Validator should do the same at validation time — but neither 3.3 nor this story's AC currently says so. Do not build the STS/Breath-Validator side of this check until this is resolved with whoever owns the per-tenant-realm design; see the matching flag in 3.3.
- **AC:** a token whose `iss` corresponds to a `pending` (not-yet-activated) issuer row is rejected by both the STS and the Breath Validator, even if the token is otherwise well-formed and correctly signed; a token whose `iss` corresponds to a `retired` issuer row is likewise rejected; a token whose `iss` matches an `active` row is accepted (positive control, to confirm the check isn't fail-open by accident); transitioning a row from `pending → active` via `/activate` is a distinct, audited action separate from row creation via `POST /issuers` (no code path auto-activates on insert); `/retire` only succeeds from `active`, not from `pending`; a token from an `issuer_url` with no row in the table at all is rejected (unknown issuer, not merely non-active). *(The STS/Breath-Validator checks above are written per the story's original intent; which `iss` value they actually check is unresolved — see the Design flag.)*

## API contract

Per constitution §0's API design gate (new control-plane surface) —
filled from `docs/standards/api-contract-template.md`:

| Field | This story's answer |
|---|---|
| API surface name | Issuer Registry API |
| Resource | `issuer` (identified by `issuer_url`) |
| Kind | Resource + state-machine commands |
| Primary actor | Service (realm provisioning creates rows), human admin (activate/retire) |
| Tenant boundary | Each row optionally carries `tenant_id` for per-tenant realms; `platform`-realm issuers (§5.1) have none |
| Allowed states (valid source → target) | `pending → active` (`/activate`), `active → retired` (`/retire`) |
| Preconditions | `/activate`/`/retire` require admin-only authorization |
| Postconditions | `state` updated; `activated_at`/`retired_at` set by their respective transitions |
| Idempotency rule | `POST /issuers` is idempotent on `issuer_url` (a retried create for an existing row is a no-op, not an error); `/activate`/`/retire` are idempotent on target state (retrying an already-active row's `/activate` is a no-op success) |
| Synchronous result | Updated issuer row or a typed rejection (`INVALID_TRANSITION`, `NOT_FOUND`) |
| Asynchronous events | A Chitra evidence event (Epic 7) on every state transition |
| Failure modes | Non-recoverable per-call; caller corrects and retries |
| Retry behavior | Safe to retry — idempotency rule above |
| Compensation behavior | None — corrected via a forward transition (`/retire`), not an undo |
| Security policy | `/activate`/`/retire` are admin-only; `POST /issuers` is restricted to the realm-provisioning service identity, not open to arbitrary callers |
| Audit requirements | Every transition logged with caller identity, prior/new state, timestamp — this is the control that makes spec §23.4's "no unknown production issuer remains" checkable |
| Observability fields | `issuer_url`, `state` transition, caller identity |
| Version | Unversioned API surface at launch |
| Extension points | None identified for launch |
| Non-goals | Does not itself validate tokens (STS's/Breath Validator's job); does not resolve which `iss` value is checked against it (unresolved, see Design) |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
