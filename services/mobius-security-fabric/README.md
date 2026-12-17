# Mobius Security Fabric

Implementation monorepo for the Mobius Security Fabric v1.0 program: a 4-month
build closing 26 confirmed live security exposures in Mobius's IAM/ACL stack
and standing up the new control-plane components (Broker, PDP, STS, Resolve,
Entitlement, Chitra) called for in the target-state design.

**Start here if you're an agent or a new contributor:** [`AGENTS.md`](AGENTS.md).
If you need to understand why this plan is credible before trusting it —
including the prior effort's NO-GO verdict and how the team's lack of a
dedicated security/identity expert is handled — see
[`docs/PROGRAM-RATIONALE.md`](docs/PROGRAM-RATIONALE.md).

## Layout

| Path | Contents |
|---|---|
| `docs/design/` | Source design docs (spec, JIRA plan, scenario catalogue, etc.) — read-only inputs, mirrored from the planning engagement. |
| `docs/specs/` | One file per JIRA story, exploded from the JIRA plan, referenced by ID from commits/PRs. |
| `docs/adr/` | Architecture Decision Records — durable decisions, never deleted. |
| `docs/constitution.md` | Non-negotiable engineering guardrails for this repo (TDD/coverage, observability, integration testing). |
| `docs/standards/` | Reusable templates/guidance: the API contract template, interface-first development. |
| `docs/agents/` | Per-repo config for the vendored engineering skills (issue tracker, triage labels, domain docs). |
| `docs/migration/` | Plan for consolidating existing services — currently blocked; see the file for what's needed. |
| `CONTEXT.md` | Domain glossary — read before naming things, maintained by the vendored `domain-modeling` skill. |
| `.claude/skills/` | Vendored engineering skill pack (grilling, TDD, spec/ticket flows, code review, domain modeling) — see `.claude/skills/README.md`. Progress/assignment tracking now lives in JIRA directly; the `sync-jira` and `progress-report` skills that used to push status from here were removed 2026-08-14. |
| `services/` | One directory per service — new components being built, plus placeholders for services pending migration. |
| `.github/` | CI workflows, PR template, CODEOWNERS. |

## Status

Pre-code. This repo currently holds planning artifacts and scaffolding only —
see `docs/migration/SERVICE-MIGRATION-PLAN.md` for what's needed before the
existing services land here.
