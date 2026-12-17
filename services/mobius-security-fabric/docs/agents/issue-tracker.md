# Issue tracker: this repo's own spec/story convention ("Other")

This repo does **not** use GitHub Issues, GitLab Issues, or a
`.scratch/`-style local-markdown tracker. It already has a working
equivalent, built before this skill pack was vendored in: stories live as
individual markdown files under `docs/specs/EPIC-<N>-<slug>/STORY-<N.M>-<slug>.md`,
mechanically exploded from `docs/design/mobius-security-fabric-jira-plan.md`
by `scripts/explode-jira-plan.py`, and referenced everywhere by a stable
`STORY-<epic>.<n>` ID.

## Conventions

- **A story is a ticket.** One file per story, with YAML frontmatter
  (`story_id`, `epic`, `title`, `source`, `status`) and a body containing
  Owner/Points/Labels/Design/AC, plus a preserved `## Implementation
  notes` section below the `<!-- IMPLEMENTATION NOTES BELOW THIS LINE
  ARE PRESERVED ON RE-EXPLODE -->` marker.
- **IDs are the join key.** `STORY-<epic>.<n>` (e.g. `STORY-1.4`) resolves
  to exactly one file. This isn't CI-enforced (removed 2026-08-14 — see
  `docs/constitution.md` §4; progress/assignment now live in JIRA), but
  the ID convention itself is unchanged and still how a story is found.
- **Status lives in frontmatter**, not a separate label system — see
  `docs/agents/triage-labels.md` for how the five canonical triage roles
  map onto the `status:` field.
- **Spec content lives in the story file itself**, not a separate spec
  document — the Design/AC fields already are the spec for stories
  sourced from the JIRA plan. A story's `## Implementation notes` section
  is where implementation-time lessons get recorded (see `AGENTS.md`'s
  "shared memory" section).

## When a skill says "publish to the issue tracker"

For **new work discovered during implementation that isn't already a
story** (e.g. a new endpoint surfaced by the API design gate, per
ADR-0004) — don't invent a `.scratch/` file. Either:

1. Add it as a new story file under the owning epic's
   `docs/specs/EPIC-*/` directory, following the same frontmatter/body
   shape as the exploded stories (a story without a JIRA-plan origin just
   omits the `source:` field, or points it at the PR/ADR that created it), or
2. If it doesn't fit any existing epic, flag it in that epic's
   conversation/PR rather than silently filing it somewhere new — epic
   boundaries are a real planning decision (see the JIRA plan's epic
   sequencing table), not something to add to informally.

## When a skill says "fetch the relevant ticket"

Read the file at `docs/specs/EPIC-*/STORY-<id>-*.md` — use
`find docs/specs -name "STORY-<id>-*.md"` if the exact epic slug isn't
known.

## Pull requests as a triage surface

**PRs as a request surface: no.** This repo has no external-contributor
PR flow — a private, security-critical implementation program with a
known contributor set. Revisit only if that changes.

## Wayfinding operations

Not yet wired up. If `/wayfinder` is used on this repo, treat
`docs/specs/EPIC-<N>-<slug>/` as the natural **map** granularity (one map
per epic) and individual story files as **children** — but this hasn't
been exercised yet, so verify against the current `/wayfinder` skill
before relying on it rather than assuming this mapping is complete.
