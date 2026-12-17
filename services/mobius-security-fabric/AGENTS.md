# AGENTS.md — Mobius Security Fabric (implementation repo)

Orientation for any agent (human or AI) working in this repo. This repo is the
**implementation** of a program planned in a separate docs/engagement repo
(`mobius docs`, not this one). Read this file first, then follow the pointers
below — don't assume this file has everything, and don't re-derive decisions
that are already recorded.

## What this repo is

Mobius (an IAM/multi-agent platform) had a security architecture problem — a
NO-GO verdict on the current login/token/authorization implementation, ~26
confirmed live exposures. A target design ("Security Fabric v1.0") was turned
into a concrete engineering spec and a JIRA-style plan (10 epics, ~79 stories,
~521 launch-scope points, 4-month window) in a separate planning engagement.
**This repo is where that plan gets built.** It consolidates the new
control-plane components the design calls for (Broker, PDP, STS, Resolve,
Entitlement, Chitra, the SPIRE build) together with the existing services the
plan modifies in place (`mobius-iam-service`, `mobius-acl-web`, `tedaas`).

The existing services are **not yet present in this repo** — see
`docs/migration/SERVICE-MIGRATION-PLAN.md`. Don't assume `services/<existing
service>/` has real code in it until that migration has actually run; treat
those directories as placeholders until then.

## Layout

| Path | What it is |
|---|---|
| `docs/design/` | Source design docs, mirrored read-only from the planning engagement (the spec, the JIRA plan, the scenario catalogue, the architecture review findings, timeline). **Don't edit these here** — they're mirrors; the planning repo is the source of truth for the docs themselves. |
| `docs/specs/EPIC-<N>-<slug>/STORY-<N.M>.md` | One file per JIRA story, exploded mechanically from `docs/design/mobius-security-fabric-jira-plan.md`. This is the engineering spec of record — reference it by ID (`STORY-1.4`, etc.) in PRs as good practice. If a story's design changes during implementation, update it here (not in `docs/design/`) and note why. |
| `docs/adr/` | Architecture Decision Records. Durable, never deleted — supersede, don't rewrite. Two seeded from the planning engagement's existing decisions as worked examples. |
| `docs/constitution.md` | Non-negotiable engineering guardrails for this repo — read this before writing code, not after. |
| `docs/PROGRAM-RATIONALE.md` | Why this plan is credible and what governs it — for leadership/audit-style questions, not day-to-day implementation. Not part of the default read-path; follow the pointer in "Where to go next" only when actually needed. |
| `docs/standards/` | Reusable templates for the org-wide standards below (currently: the API contract template). |
| `docs/migration/` | Plan for pulling in the existing services (history-preserving), currently blocked — see the file itself for what's needed. (The JIRA-sync plan that used to live alongside it was removed 2026-08-14 — progress and assignment are tracked directly in JIRA now, not pushed there from git.) |
| `services/` | One directory per service. `services/README.md` explains which are new builds vs. pending migration. |
| `infra/` | Mesh (Istio/SPIRE), Kubernetes, and Terraform (Vault/KMS/Redis) infra-as-code — see `infra/README.md`. |
| `.github/` | CI workflows, PR template (a completion checklist; no longer enforces a STORY-ID), CODEOWNERS (mapped to the plan's owner roles — IAM Eng, Platform Eng, SecPlat Eng, Secrets Eng, Chain Eng, Backend Eng, ACL Eng, SRE/DevOps). |

## Key architecture decisions (see `docs/adr/` — don't re-litigate without new information)

The full rationale table lives in `docs/design/AGENTS.md` (mirrored) and in
`docs/adr/`. The two most load-bearing, both with ADRs:

- Istio's CA is the **interim** workload identity issuer; SPIRE is built **in
  parallel**, not sequentially — see `docs/adr/0002-spire-parallel-build.md`.
- SpiceDB is reused but its deployed schema is **mandatorily migrated** — the
  live schema is a flat, 65-definition access list with zero
  traversals/caveats and models secrets as grantable resources (MAP-15/T-03)
  — see `docs/adr/0003-spicedb-schema-migration.md`.

## Org-wide engineering standards (not specific to this program — apply anyway)

Two Chief-Architect-issued directives landed 2026-08-12, after the JIRA plan
already existed. They're mirrored at `docs/design/mobius-engineering-directive-v3.md`
("The Mobius Way" — the cultural mandate against ad hoc integration glue)
and `docs/design/platform-engineering-design-specifications.md` (the
concrete, enforceable API design standard: every mutating endpoint is
resource/command/state/event/policy/observability-modeled, idempotent, and
passes a contract-first design review before implementation).

**This applies to every new endpoint in the new control-plane services**
(Resolve, Capability Registry, PDP, STS, Broker, Provisioning Controller,
Remote Signing Service, Chitra, Human Approval, Entitlement) — see
`docs/adr/0004-adopt-platform-api-design-standard.md` for the reasoning,
including why it does *not* require retroactively rebuilding the
Keycloak/Vault/SpiceDB/Istio integration points this program already
decided to reuse (ADR-0002, ADR-0003). Before designing an endpoint in any
of those services, fill out `docs/standards/api-contract-template.md` in
that story's spec file — this is a human design-review gate (PR template
checklist item), not something CI can verify.

**Not yet done:** the 85 stories under `docs/specs/` were written before
this standard existed and haven't been individually re-checked against it.
A spot-check of the implementation spec's own endpoint list suggests most
are already reasonably resource/transition-shaped, not verb-fused — but
that's not the same as having a completed contract template per endpoint.
Do this epic-by-epic as implementation reaches each story, not as a big
upfront audit that blocks Epic 0/1.

## Agent skills

`.claude/skills/` vendors Matt Pocock's engineering skill pack (grilling,
TDD, spec/ticket flows, code review, domain modeling, and more) directly
into the repo — see `.claude/skills/README.md` for why vendored rather
than installed as a plugin, and the recommended pipeline for this repo.
This repo previously had two of its own skills, `sync-jira` and
`progress-report`, both removed 2026-08-14 — the team is managing
progress and assignment directly in JIRA rather than through an
automated git-to-JIRA push, and isn't ready for a fully automated dev
workflow yet. `docs/design/mobius-security-fabric-jira-import.csv`
(regenerated by `scripts/specs-to-jira-csv.py`) remains as the one-way,
manually-run "what to import into JIRA" snapshot.

### Issue tracker

Stories in `docs/specs/EPIC-*/STORY-*.md`, keyed by `STORY-<epic>.<n>`.
See `docs/agents/issue-tracker.md`.

### Triage labels

The five canonical roles map onto each story file's `status:` frontmatter
field, not a GitHub-style label. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `CONTEXT.md` at the repo root (seeded from the
terminology section below), `docs/adr/` for decisions. See
`docs/agents/domain.md`.

### Interface-first development

The default workflow for new Go/Java code: identify the seam, define the
interface, write tests against it, then implement — see
`docs/standards/interface-first-development.md`.

## Open / blocking questions — carried over, not yet resolved

Same list as the planning engagement's `AGENTS.md` (mirrored at
`docs/design/AGENTS.md`) — check there before assuming any of these are
answered: the blockchain signing scheme `tedaas` actually needs (blocks
5.11/6.7), whether the ACL Kafka fallback consumer re-authorizes writes,
whether Chitra exists as a running service, whether live inbound webhooks
exist, per-marketplace SPIRE trust-domain isolation, the Uma-doc Mongo
realm/tenant directory vs. the Postgres issuer registry duplication, and real
tenant-count projections against Keycloak's realm-scaling limits. **Don't
implement a story that depends on one of these without flagging that it's
still open.**

## How this repo stays useful as more people/agents work in it (shared memory)

This repo *is* the shared memory. There is deliberately no external
memory/DB service — decisions and lessons are git-committed and reviewed like
code, so they're versioned, auditable, and don't drift out of sync with what
actually got built:

- **A lesson learned while implementing a story belongs in that story's spec
  file** (`docs/specs/.../STORY-*.md`) as a short "Implementation notes"
  section, or in a new ADR if it's a real decision — not just in a PR
  description that gets buried.
- **A correction to how agents should work in a given service belongs in that
  service's own `AGENTS.md`**, not the root one. Nearest-file wins: an agent
  editing `services/broker/` reads `services/broker/AGENTS.md` first.
- **Treat memory-file edits like code** — PR review, not silent auto-append.
  If a PR's diff makes an existing AGENTS.md/ADR statement wrong, that PR
  must update it, not leave it stale.
- **Verify before recommending** — don't cite a memory file's claim about a
  library, API, or internal service without checking it's still true. This
  program's planning phase corrected itself twice this way (Keycloak realm
  scaling, cross-realm admin permissions) by checking instead of asserting.

## Working conventions

- **One artifact per document.** No "v2" files, no "Revision N said X, now
  Y" language — edit in place.
- **Commits/PRs reference a STORY-ID or JIRA ticket where relevant**
  (`STORY-1.4: ...`) — good practice, not CI-enforced. Progress and
  assignment tracking live in JIRA (removed from this repo 2026-08-14).
- **Guardrails are enforced in CI, not by asking nicely** — see
  `docs/constitution.md`. Claude Code hooks (if configured locally) are a
  speed layer on top of this, not a substitute for it.
- **Point totals and story counts are verified programmatically**, not
  estimated by hand, if you regenerate `docs/specs/` from a changed JIRA
  plan — re-run `scripts/explode-jira-plan.*` rather than hand-editing.
- **Distinguish decided from open.** Don't let a spec file quietly imply
  certainty a decision doesn't have — if it's open, say so and link the
  question above.

## Where to go next

- Implementing a story → its `docs/specs/EPIC-*/STORY-*.md` file, then the
  matching section of `docs/design/mobius-security-fabric-implementation-spec.md`,
  then the matching sequence diagram if one exists.
- Understanding *why* a component exists → `docs/adr/`, then the spec's own
  `MAP-XX`/`SC-XX` citations for underlying evidence.
- Planning/estimating → `docs/design/mobius-security-fabric-jira-plan.md`'s
  "Launch scope vs. fast-follow" section.
- A story whose acceptance criteria are still vague prose → grill it into a
  sharper PRD before implementing (see the `grilling` skill) rather than
  guessing at intent.
- A story that introduces or changes an API endpoint in a new component →
  fill out `docs/standards/api-contract-template.md` in that story's spec
  file and get it reviewed before writing code — see "Org-wide engineering
  standards" above.
- A new ADR, or a story whose AC requires a real security-judgment call →
  add a `## Verification` section (`docs/adr/0000-template.md`,
  `docs/constitution.md` §6a) recording what was actually checked.
- Asked to justify why this plan is credible, or what governs it →
  `docs/PROGRAM-RATIONALE.md`.
