# Engineering Constitution

Non-negotiable guardrails for this repo. These exist because this is a
security-critical system with a 4-month launch window and multiple
people/agents implementing in parallel — the point is to catch the failure
modes that "ask the agent to do it well" doesn't reliably catch. Enforcement
point is noted for each; **CI required-status-checks are the actual
boundary** (they can't be bypassed the way a local hook can with
`--no-verify`). Local hooks are a speed layer, not a substitute.

## 0. API design standard (org-wide, Chief Architect directive)

- Every new or changed API endpoint under `services/**` must be
  resource/command/state/event/policy/observability-modeled per
  `docs/design/platform-engineering-design-specifications.md` — not
  screen-shaped, not customer-shaped, not workflow-fused. See ADR-0004 for
  how this applies specifically to this program (new control-plane
  surfaces yes; already-decided reuse of Keycloak/Vault/SpiceDB/Istio, no
  retroactive rebuild).
- Before implementation starts on an endpoint, its story's spec file gets
  a completed `docs/standards/api-contract-template.md` — including a
  real idempotency rule and a non-goals list. This is a **human design
  review gate, not a CI check** — there's no reliable automated way to
  verify a design review happened, so the PR template's checklist item is
  the enforcement point, backed by normal PR review scrutiny.
- Every mutating endpoint is idempotent (idempotency key, payload-hash
  conflict detection, replay-safe) — no exceptions, per the design spec
  §7. This directly reinforces this program's own hard-won lesson: the
  one-use-token double-consumption bug (`AGENTS.md`, "Two bugs found in
  this engagement's own spec") was an idempotency failure.
- Security decisions in new services are modeled as "can actor X perform
  action Y on resource Z in context C," never a hardcoded role check — the
  PDP's existing SpiceDB+OPA design already matches this; new services
  calling the PDP should not reintroduce ad hoc checks locally.

## 1. Tests before "done"

- Every PR touching `services/**` must include tests for the lines it
  changes. Enforced via **coverage-on-changed-lines**, not repo-wide
  percentage (JaCoCo for Java, `go-test-coverage` for Go, aggregated by
  whichever coverage tool the CI workflow wires up) — a required GitHub
  status check.
- A story is not "done" until its acceptance criteria (in its
  `docs/specs/.../STORY-*.md` file) are demonstrably met by a passing test,
  not by self-attestation in a PR description.

## 1a. Interface-first for new Go/Java code

- Default workflow for a new seam: identify it, define the interface,
  write tests against a fake, then implement — see
  `docs/standards/interface-first-development.md` for the full guidance,
  scoping rule (real seams only, not an interface per struct), and
  worked examples from this program's own seams.
- This is a **code-review convention, not a CI check** — order-of-writing
  isn't visible in a diff. The vendored `code-review` skill's Standards
  axis is where this gets checked in practice.

## 2. Integration tests for anything touching auth/tokens/cross-service calls

- Any PR touching an auth flow, token issuance/validation, or a
  cross-service permission check runs a **mandatory integration suite**
  against real dependencies (Testcontainers-spun Keycloak/Postgres/etc.),
  not mocks — its own required status check (`auth-integration-tests`),
  path-scoped to the relevant directories.
- Where a Go service consumes a contract issued by a Java service (or vice
  versa) — e.g. a token format, a gRPC/HTTP contract — add a contract test
  (Pact-style or equivalent) so the two sides can't silently drift.

## 3. Observability ships with the code, not after

- A new handler/endpoint/RPC method must reference the service's tracer and
  metrics recorder — enforced by a static-analysis rule (ArchUnit for Java,
  a `golangci-lint`/`go/analysis` custom rule for Go) as a cheap first pass;
  full OpenTelemetry semantic-convention conformance (OTel Weaver) is a
  fast-follow once the pattern above is in place everywhere.
- Every new auth/token-issuance/cross-tenant-access code path must emit a
  Chitra evidence event per spec §5.12 — this is itself a Scenario
  Catalogue/MAP-finding closure item, not optional polish.

## 4. Story/spec traceability

- Progress and story assignment are tracked in JIRA, not enforced by CI
  in this repo (removed 2026-08-14, along with `assignee:` frontmatter
  and `scripts/progress-report.py` — the team isn't running a fully
  automated git-to-JIRA workflow yet). `docs/specs/EPIC-*/STORY-*.md`
  remains the engineering spec of record; referencing a `STORY-<epic>.<n>`
  or JIRA ticket in a PR is good practice but not machine-checked.
- A PR that adds a new endpoint should show a corresponding diff to
  observability config/dashboards, not just application code, if the
  story's AC calls for it.

## 5. Infra guardrails (Terraform/Kubernetes)

- No wildcard IAM policies, mandatory liveness/readiness probes and
  resource limits, mandatory per-module monitoring resources — enforced via
  OPA/Conftest policy-as-code in CI against Terraform plans and K8s
  manifests.

## 6. Memory hygiene

- AGENTS.md/ADR/spec-file edits go through the same PR review as code. A PR
  that makes an existing statement in one of those files false must update
  it in the same PR.
- Don't cite a memory file's claim about external behavior (a library, an
  API, a Keycloak/Vault/SpiceDB internal) without verifying it's still true
  if the claim is central to what you're building — check, don't assume.

## 6a. Verification trail on security-judgment calls

No dedicated security/identity expert reviews this program's decisions —
see `docs/PROGRAM-RATIONALE.md` for why and how that's mitigated. The
compensating control: **every new ADR, and every story whose acceptance
criteria involve a genuine security-judgment call (not just implementing
an already-decided design), gets a `## Verification` section** (template
in `docs/adr/0000-template.md`) recording what was actually checked —
docs, RFCs, standards, prior findings in this repo — before deciding.
This is a **PR-review-enforced convention, not a CI check** (no
mechanical way to verify research happened), same enforcement posture as
§0's API design gate and §1a's interface-first workflow.

## Sequencing note

Given the 4-month runway: (1) the coverage-on-changed-lines gate ships
first — cheapest, closes the most common failure mode; (2) the
auth-integration required check ships as soon as any auth-adjacent service
exists — that's where a real breach would originate; (3) the traceability
check is cheap and should exist from the first PR; (4) local agent hooks and
full OTel conformance are fast-follow layered on top of the above, not
prerequisites to starting.
