# ADR-0004: Adopt the Chief Architect's Platform API Design Standard for all new security-fabric service surfaces

- **Status:** Accepted
- **Date:** 2026-08-12
- **Story/Epic:** Cross-cutting — applies to every new endpoint in `services/{resolve,capability-registry,pdp,sts,broker,provisioning-controller,remote-signing-service,chitra,human-approval-service,entitlement-service,non-api-adapters}/`

## Context

Two org-wide directives landed in the planning repo on 2026-08-12, after the
85-story JIRA plan and implementation spec already existed:

1. **"The Mobius Way" (Engineering Directive v3.0)** — a cultural mandate
   against building ad hoc integration glue/SDKs/adapters, in favor of
   modeling durable capability surfaces.
2. **Platform Engineering Design Specifications** — the concrete,
   enforceable API design standard implementing that mandate: every
   mutating endpoint must be resource/command/state/event/policy/
   observability-modeled, idempotent, non-goal-scoped, and pass a
   contract-first design gate before implementation.

Both are mirrored in full at `docs/design/mobius-engineering-directive-v3.md`
and `docs/design/platform-engineering-design-specifications.md`.

This creates a real question: does this apply to a security-control-plane
program that spends most of its effort *wrapping and hardening existing
systems* (Keycloak, Vault, SpiceDB, Istio) rather than greenfield business
capability modeling? The directive's target is explicitly "backend
solution development," and several existing decisions in this repo
(ADR-0002, ADR-0003) are deliberately about reusing and cutting over
existing systems, not replacing them with new capability surfaces.

## Decision

The standard applies **in full to the new control-plane services**
(Resolve, Capability Registry, PDP, STS, Broker, Provisioning Controller,
Remote Signing Service, Chitra, Human Approval, Entitlement) — these *are*
new capability surfaces, not glue. It does **not** retroactively require
rebuilding Keycloak/Vault/SpiceDB/Istio integration points as new platform
surfaces where this program's own decisions (ADR-0002, ADR-0003) already
chose reuse-and-migrate over replacement — but any *new* endpoint this
program adds on top of those systems (e.g., Resolve's tenant-resolution
API, the PDP's `/policy/decide`, the STS's `/breath-authority`) is exactly
the kind of surface the standard targets, and must pass the design gate.

Every story under the epics owning a new-component API (Epic 3, 4, 5's
provisioning-controller pieces, 6's remote-signing-service, 7) gets a
completed `docs/standards/api-contract-template.md` added to its spec file
before implementation starts on that endpoint.

## Rationale

This isn't a stretch fit — the security fabric's own PDP design already
matches the standard's core security model almost exactly: "can actor X
perform action Y on resource Z in context C?" (Design Spec §11) is
literally the ABAC/ReBAC decision SpiceDB+OPA composition already
implements (spec §5.4). The standard's idempotency requirement also
directly reinforces an existing hard-won lesson from this program's own
history: the one-use-token double-consumption bug (see `AGENTS.md`, "Two
bugs found in this engagement's own spec") was exactly an idempotency
failure — the STS/broker breath-token design should be checked against
§7's idempotency-record model explicitly, not just against the existing
Redis `GETDEL` fix.

Applying it selectively (new surfaces yes, already-decided reuse/migration
no) avoids two failure modes: silently ignoring a Chief Architect mandate
because "security infra is different," and retroactively re-litigating
ADR-0002/0003 under directive pressure without new evidence — which
`AGENTS.md`'s working conventions already say not to do.

## Consequences

- **Not yet done, flagged as open:** the 85 existing story specs under
  `docs/specs/` were written before this standard existed and have not
  been individually re-checked against the contract-template/design-gate.
  Spot-checking the implementation spec's own endpoint list (§5 of
  `mobius-security-fabric-implementation-spec.md`) suggests most are
  already reasonably resource/transition-shaped (e.g.
  `POST /security/v1/capabilities/{id}/{v}/approve`,
  `POST /vendors/{id}/transitions`-style patterns), not obviously
  verb-fused — but "reasonably shaped" is not the same as "has a completed
  contract template and a written design-gate answer." Do this
  epic-by-epic as implementation starts, not as a big upfront audit that
  blocks Epic 0/1 from proceeding.
- New endpoints proposed during implementation that don't yet exist in the
  JIRA plan (found via the design-gate process itself) get filed as new
  stories, not silently added to an existing one's scope.
- `docs/constitution.md` §0 and the PR template now require this — see
  those files for the enforcement mechanics (human design-review gate, not
  CI-checkable).
