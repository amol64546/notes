# Triage Labels

The skills speak in terms of five canonical triage roles. This repo has no
GitHub-style label mechanism — the equivalent is the `status:` frontmatter
field in each `docs/specs/EPIC-*/STORY-*.md` file (see
`docs/agents/issue-tracker.md`).

| Role in mattpocock/skills | `status:` value in this repo | Meaning |
|---|---|---|
| `needs-triage` | `needs-triage` | Not yet evaluated for readiness. |
| `needs-info` | `needs-info` | Blocked on an open question (cross-reference `AGENTS.md`'s "Open / blocking questions" list, or the story's own open-question notes — e.g. stories 0.7/0.8/0.9). |
| `ready-for-agent` | `ready-for-agent` | Fully specified — AC is concrete, any API surface has a completed `docs/standards/api-contract-template.md`, no unresolved open question blocks it. |
| `ready-for-human` | `ready-for-human` | Requires human judgment an agent shouldn't make alone (a real architecture trade-off, a security sign-off, anything ADR-worthy). |
| `wontfix` | `wontfix` | Will not be actioned — note why in the story's `## Implementation notes` section, don't just delete the file. |

When a skill mentions a role (e.g. "apply the ready-for-agent triage
label"), write that string into the story file's `status:` frontmatter
field.

**Not yet retrofitted:** all 85 stories exploded by
`scripts/explode-jira-plan.py` currently carry the exploder's uniform
default, `status: not-started` — that's a sixth, pre-triage value meaning
"hasn't been triaged into one of the five roles yet," not a typo. Update a
story's status as it's actually triaged; there's no bulk migration of the
existing 85 planned or done.
