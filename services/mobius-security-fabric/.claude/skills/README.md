# Skills in this repo

Everything under `.claude/skills/` is vendored from `mattpocock-skills`
(see below). This repo used to also carry two of its own, `sync-jira` and
`progress-report` — both removed 2026-08-14, since progress and story
assignment are now tracked directly in JIRA rather than pushed there from
git, and the team isn't running a fully automated dev workflow yet.

## Vendored skills — mattpocock-skills

These 22 skill directories are **vendored, not linked** — copied from
Matt Pocock's [`mattpocock/skills`](https://github.com/mattpocock/skills)
(MIT-licensed, see `../mattpocock-skills-LICENSE.txt`) so every contributor
and their agent gets the same versions on clone, with no separate
per-person install step. This follows the same pattern this repo already
uses for shared memory: git-committed, reviewed like code, no external
service dependency.

- **Source:** https://github.com/mattpocock/skills
- **Vendored from:** the `mattpocock-skills` Claude Code plugin, v1.2.0,
  commit `2ab958093e83e0ec752e6c1c5932da465bf23e0c`
- **Vendored on:** 2026-08-12
- **Scope:** the full *promoted* set (the `engineering/` and
  `productivity/` buckets upstream — `misc/`, `personal/`,
  `in-progress/`, and `deprecated/` are deliberately excluded, same as
  the upstream plugin's own `.claude-plugin/plugin.json`). Bucket
  subdirectories are flattened here — each skill is `.claude/skills/<name>/`.

## This is a fork, not a subscription

Upstream also ships a Claude Code plugin (`claude plugins install
mattpocock-skills`) that stays auto-updated — that's the *subscribe*
model. We deliberately chose *vendor* instead, for consistency across the
team. The trade-off: updates don't arrive automatically.

**To pull in upstream changes:** re-run the copy from a refreshed install
of the `mattpocock-skills` plugin (or `npx skills@latest update` if
you're using the skills.sh installer locally), diff against what's here,
and bring in what's still wanted — treat it like re-syncing
`docs/design/`'s mirrored source docs, not a blind overwrite, since some
of these files may pick up repo-specific edits over time (that's the
point of vendoring instead of subscribing).

## Setup already done for this repo

`setup-matt-pocock-skills` has already been run once — see
`docs/agents/issue-tracker.md`, `docs/agents/domain.md`,
`docs/agents/triage-labels.md`, and the `## Agent skills` block in
`AGENTS.md`. Re-run it only to switch conventions, not to bootstrap them.

## The pipeline these compose into, for this repo

`grilling` (sharpen an open question or decision — start with the open
questions in `AGENTS.md`) → `to-spec` (turn the grilled conversation into
a spec/PRD, including sketching seams) → `to-tickets` (break into
tracer-bullet tickets) → `tdd` + `implement` (test-first at the seams
identified in `to-spec`, per `docs/standards/interface-first-development.md`)
→ `code-review` (Standards vs. Spec, two parallel sub-agents).

For the 85 stories already in `docs/specs/` (exploded from the JIRA plan,
predating this pipeline), `to-spec`/`to-tickets` aren't needed to
originate them — use `grilling` to sharpen any that are still vague
prose, then `tdd`/`implement`/`code-review` as normal. `to-spec`/
`to-tickets` matter most for *new* work discovered during implementation
that isn't already a story (see ADR-0004's note on filing new stories
rather than silently growing an existing one's scope).
