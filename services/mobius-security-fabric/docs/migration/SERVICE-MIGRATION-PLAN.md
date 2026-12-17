# Service migration plan

**Status: blocked — not yet actionable.** This repo was scoped to
consolidate `mobius-iam-service`, `mobius-acl-web`, and `tedaas` into this
monorepo alongside the new security-fabric components, but none of those
three repos are available in this environment (checked `~/dev/` — not
present; likely hosted on GitHub/GitLab under credentials or an org this
session doesn't have access to). This document is the plan to run **once
their repo URLs/access are available** — don't attempt a partial or
history-losing migration to work around that gap.

## Why history-preserving, not copy-paste

A `cp -R` of an existing service into `services/<name>/` throws away git
blame, commit history, and existing PR/issue linkage — real cost for a
security-critical service where "why was this line written this way" often
matters (see this program's own repeated pattern of citing specific
code/commit evidence, e.g. `KeyCloakConfig:63`). Use **`git subtree`** (or
`git filter-repo` + merge, if subtree's history duplication is unwanted at
this repo's scale) to preserve it.

## Per-service steps (repeat for each of the three)

```bash
# From this repo's root, with the source repo's URL known:
git remote add <name>-upstream <source-repo-url>
git fetch <name>-upstream

# Preserves history, rooted under services/<name>/
git subtree add --prefix=services/<name> <name>-upstream main --squash
# Drop --squash if full commit-by-commit history under services/<name>/ is wanted
# instead of one squashed import commit; this materially increases repo size.

git remote remove <name>-upstream
```

After each import:
1. Delete the placeholder `services/<name>/README.md` created by this
   scaffold (it'll conflict with the real repo's own README).
2. Add/update `services/<name>/AGENTS.md` with anything service-specific
   the source repo's own docs don't already say (build commands, test
   commands, ownership).
3. Wire the service into `.github/workflows/ci.yml` (language-appropriate
   job — Java or Go — plus the coverage-on-changed-lines gate from
   `docs/constitution.md`).
4. If the source repo has its own CI, decide explicitly whether to retire
   it or keep it running in parallel during transition — don't let two CI
   systems silently both claim to gate the same code without someone
   deciding that's intentional.

## Order

No hard dependency between the three migrations, but sequencing suggestion:

1. **`mobius-iam-service`** first — Epic 1 (the highest-priority, all-26-
   confirmed-exposures epic) modifies it most heavily; blocking Epic 1 on
   this migration blocks the launch-critical path.
2. **`mobius-acl-web`** next — Epic 9's SpiceDB schema migration (9.1,
   launch-critical) needs it in-repo before that story can land.
3. **`tedaas`** — needed before story 0.7's spike (read `tedaas`'s
   key-custody code) can actually happen; if 0.7 is scheduled before this
   migration, that spike should read the source repo directly instead of
   waiting.

## Still open

- Confirm actual repo URLs and that whoever runs this has push access to
  create the `services/<name>/` history in this new monorepo.
- Decide `--squash` vs. full history import per repo — full history is more
  honest but this hasn't been sized against the three repos' actual commit
  counts/sizes yet.
- If any of the three repos have their own long-lived branches/open PRs at
  migration time, those need an explicit decision (port them, or cut over
  at a point and ask contributors to re-target) — not silently dropped.
