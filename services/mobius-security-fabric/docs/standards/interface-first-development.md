# Interface-first development

Default workflow for new Go and Java code in this repo: **identify the
seam → define the interface → write tests against it → implement.** This
is the internal analog of the external API design gate
(`docs/constitution.md` §0) — that gate designs the boundary before
coding an HTTP/gRPC surface; this convention designs the boundary before
coding a Go/Java package or service-internal contract.

This isn't a new vocabulary invented for this repo — it's the vendored
`codebase-design` skill's terms, applied consistently. Use "module" and
"seam" the way that skill defines them, not "component"/"service"/"API".

## The workflow

1. **Identify the seam.** Where does this piece of behavior meet
   something else — an external dependency, another package, another
   service? Per `to-spec` (vendored at `.claude/skills/to-spec/`):
   prefer an existing seam over a new one, and use the highest seam
   possible. Fewer seams is better; one is ideal for a given feature.
2. **Define the interface at that seam.** Small, consumer-defined — the
   package that *uses* the dependency declares the minimal method set it
   needs, not the package that *implements* it declaring a broad one.
3. **Write tests against the interface**, using a fake or stub
   implementation — this is what makes the seam real: if you can't
   easily fake it for a test, it isn't actually decoupled yet.
4. **Implement** the real thing behind the interface. See the vendored
   `tdd` skill (`.claude/skills/tdd/`) for the red-green loop mechanics
   once the interface and first test exist.

## When to add an interface — and when not to

Reserve interfaces for genuine seams:

- **External dependencies** you'll fake in tests — Vault, SpiceDB,
  Keycloak, KMS/HSM, Kafka, Redis.
- **Cross-package or cross-service contracts** — e.g. what the Broker
  expects from the PDP, independent of PDP's internal implementation.
- **Real multiple implementations** — e.g. a no-op Entitlement Service
  today (spec §5.4) with a real one arriving fast-follow; the PDP
  orchestrator already depends on an interface here, not a concrete
  no-op struct, specifically so swapping in the real implementation later
  needs no PDP code change.

**Don't** add an interface just because a struct exists. An interface
that mirrors one struct's method set 1:1, with no second implementation
and nothing to fake in a test, is ceremony — it adds a layer of
indirection future readers have to see through for no decoupling benefit.
If you're not sure, default to a concrete type; extract an interface the
moment a second implementation or a test double actually shows up.

## Go-specific notes

- **Accept interfaces, return concrete structs.** A constructor returns
  `*Broker`, not an interface; a function that needs to call out to a
  dependency takes the narrowest interface it needs as a parameter.
- **Define the interface in the consuming package**, not alongside the
  implementation — a `secretsstore.Store` interface lives where the
  Broker needs it, not bundled with the Vault client package. This keeps
  the Vault client package free to be used by things that need more of
  its surface without inheriting the Broker's narrow view of it.
- **Keep the method set small** — one or two methods is normal for a
  well-placed seam. A five-method interface is a sign the seam is in the
  wrong place, or two seams got merged into one.

## Java-specific notes

Same principle, different mechanics: define the port (interface) in the
consuming package, implement it as an adapter, wire the concrete
implementation at the composition root (Spring `@Configuration`/DI, or
equivalent). The failure mode to avoid is the same as Go's: an interface
that exists only because "that's how we do DI here," mirroring one
`@Service` class 1:1 with no second implementation and no test double
ever created for it.

## Example seams in this program

- **`SecretsStore`** (consumed by the Provisioning Controller and the
  Broker; wraps Vault) — narrow enough to fake with an in-memory map in
  unit tests, with the real Vault-backed implementation covered
  separately by the Testcontainers integration suite
  (`docs/constitution.md` §2).
- **`PolicyDecisionClient`** (consumed by anything that needs a PDP
  decision; wraps the `POST /security/v1/policy/decide` call) — models
  spec §11's "can actor X perform action Y on resource Z in context C,"
  fakeable with a canned-decision stub so callers' tests don't need a
  running PDP.
- **The one-use/replay store** (spec §5.6) — this is exactly the seam
  where the engagement's own one-use-token double-consumption bug lived
  (see `AGENTS.md`, "Two bugs found in this engagement's own spec"). An
  interface here with an explicit `Peek`/`ConsumeOnce` method set, tested
  against a fake before the real Redis-backed implementation exists,
  would have made the mesh-layer-peeks-broker-consumes split
  (`docs/design/mobius-security-fabric-implementation-spec.md` §5.2.2/§5.6/§5.7.1)
  a property the tests enforce, not just a design note.

## How this is checked

There's no mechanical way to verify code was written in interface →
test → implementation *order* — CI can't see your editing sequence, only
the diff. What CI *does* enforce regardless of order is
`docs/constitution.md` §1 (tests cover the changed lines). The
order-of-work discipline here is a code-review convention: the vendored
`code-review` skill's Standards axis is where a reviewer (human or agent)
checks whether a PR introduced an interface at a real seam with a
fakeable test double, versus bolting tests onto an implementation that
was written test-less first and back-filled.
