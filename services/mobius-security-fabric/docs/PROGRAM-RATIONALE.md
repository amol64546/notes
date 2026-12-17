# Program rationale

Why this plan exists, why it supersedes what came before, what governs how
it gets built, and what's still an open gap. Written for anyone who needs
to evaluate this program without having lived through the engagement that
produced it — leadership, a new team member's manager, or a future
incident/audit review. This is a pointer document: it links to the actual
evidence rather than restating it, so it can't drift out of sync with the
sources it summarizes.

## What this supersedes, and why

The prior implementation of Mobius's login/token/authorization stack was
independently reviewed and given a **NO-GO verdict**
(`docs/design/Mobius_IAM_JWT_Implementation_Quality_Review_2026-07-27.txt`):
password-mediated login, no JWT signature verification, cross-tenant
header spoofing, no credential containment. A follow-up scenario
catalogue (`docs/design/Jul31_Mobius_Security_Scenario_Catalogue.txt`)
code-validated 98 concrete attack scenarios against the actual codebase —
**26 confirmed live** at the time of writing. A second-pass architecture review (35 findings + 10 failure traces,
referenced throughout this repo as `MAP-XX`/`T-XX` — the review document
itself is a PDF that lives in the planning repo, not mirrored here; see
its findings reconciled against the spec in
`docs/design/architecture-review-gap-analysis.md`) found further real
gaps, including two bugs introduced during the planning engagement itself
and caught before implementation started (see `AGENTS.md`, "Two bugs
found in this engagement's own spec, now fixed").

This program is the response: a concrete engineering spec
(`docs/design/mobius-security-fabric-implementation-spec.md`) and a
79-story implementation plan, reconciled against the *actual* existing
services rather than a greenfield rewrite, scoped to a 4-month launch
window. It supersedes the prior effort on the strength of that evidence
trail, not on authority — every architectural decision in `docs/adr/`
cites the specific finding that forced it.

## Governance

- **Every decision that matters is written down and cited**, not asserted
  — `docs/adr/`, with citations back to `SC-XX`/`MAP-XX`/`T-XX` evidence
  where it exists. See `docs/adr/0001-record-architecture-decisions.md`.
- **Engineering guardrails are enforced in CI, not by asking nicely** —
  `docs/constitution.md`: coverage-on-changed-lines, mandatory integration
  tests for anything auth-adjacent, observability requirements, infra
  policy-as-code.
- **A completeness audit already caught real gaps once** — see
  `docs/design/AGENTS.md`'s "Completeness audit (11 Aug)": 8 of the 26
  confirmed-live exposures initially had no closing story; 4 were real
  gaps, now closed. This program has a demonstrated track record of
  checking its own work, not just claiming rigor.

## The known gap, named explicitly

**No dedicated security/identity domain expert reviews this program's
decisions.** The person running it (and much of the team) is not a
security specialist by background. This is a real gap, not a solved
problem — naming it here is the point.

**Mitigation:** every new architectural decision (`docs/adr/`) and every
story whose acceptance criteria require a genuine security-judgment call
carries a `## Verification` section recording what was actually checked —
official docs, RFCs, standards, prior findings in this repo — before
deciding (`docs/constitution.md` §6a). This doesn't replace expert review;
it's what stands in for it, and it's designed to be checkable later: a
reviewer (or an auditor) can look at what was verified and how, rather
than having to trust an unstated judgment call.

If a genuine security/identity expert becomes available to this team,
revisit this section and `docs/constitution.md` §6a — a real review gate
is a stronger control than a documentation requirement, and should
replace it, not just supplement it.

## Current status

Tracked in JIRA, not in this repo (as of 2026-08-14 — progress and story
assignment moved out of git; see `AGENTS.md`'s "Agent skills" section for
what that replaced). As a standing fact worth stating plainly: this
program is pre-launch and the plan itself is young. Anyone evaluating it
should weight the evidence trail and the governance mechanisms above more
heavily than raw progress-to-date.
