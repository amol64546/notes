# Domain Docs

How the engineering skills should consume this repo's domain documentation
when exploring the codebase. Seeded from the `domain-modeling` skill's
default template — single-context layout confirmed for this repo (one
service tree under `services/`, not yet enough independent bounded
contexts to warrant a `CONTEXT-MAP.md` split; revisit if e.g. the Broker
and PDP domains diverge enough to need their own glossaries).

## Before exploring, read these

- **`CONTEXT.md`** at the repo root — seeded from `AGENTS.md`'s
  terminology section (Realm, Breath, Resolve, PDP/PEP, Broker, Chitra,
  program vocabulary); the `domain-modeling` skill maintains it from here.
- **`docs/adr/`** — read ADRs that touch the area you're about to work in.
  If this repo ever splits into multiple contexts under `services/<x>/`,
  also check for a `services/<x>/docs/adr/` for context-scoped decisions.

If any of these files don't exist for a given area, proceed silently —
don't flag their absence or suggest creating them upfront; `domain-modeling`
creates them lazily when terms or decisions actually get resolved.

## Use the glossary's vocabulary

When your output names a domain concept (a story title, a refactor
proposal, a test name), use the term as defined in `CONTEXT.md`. Don't
drift to synonyms the glossary explicitly avoids — e.g. don't say
"tenant" when you mean "realm" (see `CONTEXT.md`'s entry for why those
are deliberately distinct).

If the concept you need isn't in the glossary yet, that's a signal —
either you're inventing language the project doesn't use (reconsider), or
there's a real gap (note it for `/domain-modeling`).

## Flag ADR conflicts

If your output contradicts an existing ADR, surface it explicitly rather
than silently overriding:

> _Contradicts ADR-0002 (SPIRE parallel build) — but worth reopening
> because…_
