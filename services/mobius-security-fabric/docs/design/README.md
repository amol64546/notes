# docs/design/ — mirrored source material

This directory is a **mirror** of the planning engagement's docs repo
(`mobius docs`), copied in on 2026-08-12 so implementation agents in this
repo have local access without switching repos. It holds the text/markdown
subset — original PDFs/DOCX renders of the same content stay in the source
repo, not duplicated here.

**Don't edit these files here.** If a source document needs a correction,
make it in the planning repo and re-copy, or (for the implementation-spec
and jira-plan specifically, which this repo treats as living references)
note the discrepancy in the relevant `docs/specs/.../STORY-*.md` file instead
of silently diverging from the mirror.

Staleness flags from the source `AGENTS.md` still apply here — in
particular `mobius-security-fabric-architecture.html` and the `diagrams/`
Excalidraw files predate the SPIRE-parallel-build and launch-scope-trim
decisions; `diagrams/sequence-diagrams.md` and `sequence-images/` are current.
As of 2026-08-12 this warning is also embedded directly in those stale
artifacts (a visible banner in the HTML, and a red banner element added to
each stale `.excalidraw` file's canvas) — added because a polished-looking
diagram is more likely to be trusted at face value than a README caveat
is to be read first.

## Org-wide directives (added 2026-08-12)

`mobius-engineering-directive-v3.md` and
`platform-engineering-design-specifications.md` are **not specific to this
program** — they're Chief-Architect-issued, org-wide engineering standards
that apply to all new Mobius platform surfaces, this program's new
control-plane services included. Unlike the rest of this directory, they
aren't a "planning input" for the security fabric specifically; treat them
as binding process documents. See `docs/adr/0004-adopt-platform-api-design-standard.md`
for how they apply here, `docs/constitution.md` §0 for the enforcement
mechanics, and `docs/standards/api-contract-template.md` for the
fill-in-the-blanks version used per story.
