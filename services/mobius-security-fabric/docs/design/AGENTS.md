# AGENTS.md — Mobius Security Fabric Engagement

Orientation for any agent (human or AI) picking up this work. This is a documentation/planning engagement, not a codebase — there is no code here yet, only the source material, the analysis, and the build reference for engineers who will implement it. Read this file first, then follow the pointers below into the actual documents rather than assuming this file has everything.

## What this engagement is

Mobius (an IAM/multi-agent platform) has a security architecture problem: the current login/token/authorization implementation was reviewed and found unfit for production (NO-GO verdict — password-mediated login, no JWT signature verification, cross-tenant header spoofing, no credential containment, among ~26 confirmed live exposures). A target design ("Security Fabric v1.0") was already written normatively but technology-agnostically. This engagement turned that into a concrete, buildable engineering spec and an implementation plan, incorporated a second-pass architecture review that found real gaps (including two bugs introduced during this same engagement), reconciled it with the *actual* existing services (not a greenfield build), and retargeted the whole thing to a 4-month launch window given the product is pre-production with a small user base.

## Source documents (read-only, don't edit — these are inputs, not outputs)

| File | What it is |
|---|---|
| `Mobius_Security_Fabric_Design_Specification_v1.0_2026-07-27.{pdf,txt}` | The normative target-state spec. Technology-agnostic — this engagement's implementation spec picks the technologies it leaves open. |
| `Mobius_IAM_JWT_Implementation_Quality_Review_2026-07-27.{pdf,txt}` | The NO-GO verdict on the current implementation. |
| `Jul31_Mobius_Security_Scenario_Catalogue.{pdf,txt}` | 98 concrete attack scenarios, code-validated against the current codebase; 26 confirmed live. |
| `Jul_30_Uma_IamNewDoc.{pdf,txt}` | Interim IAM redesign notes (Uma's own design) — realm topology, OAuth flows, MongoDB collections for realm/tenant directory. Several of this engagement's decisions are adopted directly from here. |
| `acl-readme.md` | Design intent for the existing ACL service (hybrid RBAC+ReBAC, SpiceDB, `generic_abac` caveats). **Treat as aspirational, not current-state** — the deployed SpiceDB schema doesn't match what this describes (see Architecture Map Review Findings). |
| `Aug_8_Architecture_Map_Review_Findings.pdf` | 35 findings + 10 failure traces reviewing an earlier architecture diagram. Cited throughout the implementation spec as `MAP-XX`/`T-XX`. This is where the SpiceDB-flat-schema discovery, the header-sanitization gap, and several missing components (Resolve, Entitlement, Human Approval) came from. |
| `Mobius OSIB Design-1.{pdf,txt}`, `Mobius 50 Agents (...).{pdf,txt}` | **Not reliable for security architecture** — reviewed early in this engagement and found to be philosophical/marketing material respectively, with no concrete IAM detail. Don't cite these for anything technical. |
| Live Swagger: `mobius-iam-service`, `mobius-acl-web` | Ground truth for what API surface actually exists today. Referenced in implementation spec §7. |

## Deliverables produced (these are the outputs — keep each as a single, self-contained doc, no version-diff language)

| File | What it is | Status |
|---|---|---|
| `mobius-security-fabric-implementation-spec.md` | **The primary deliverable.** Concrete build reference: exact API contracts, schemas, deployment topology, per-component design. Self-contained — don't add "Revision N" framing, edit in place. | Living document, actively maintained |
| `mobius-security-fabric-jira-plan.md` | 10 epics, 79 stories, full design+AC per story. Companion to the spec — every story traces to a spec section. | Living document, actively maintained |
| `mobius-security-fabric-jira-import.csv` | Same plan, JIRA-importable. **Must be regenerated any time the .md plan changes** — verify with the validation script pattern (parse CSV, check row counts, check Epic Link resolution) before calling it done. | Regenerate on plan changes |
| `architecture-review-gap-analysis.md` | Finding-by-finding comparison of the Aug 8 review against the implementation spec (Revision 1 at the time). Historical record — the fixes it recommended are now merged into the spec itself. | Historical, not actively maintained |
| `mobius-security-fabric-architecture.html` | Static HTML architecture diagram (Excalidraw-adjacent, published as an Artifact). Predates several later decisions (SPIRE parallel build, launch-scope trimming) — **may be stale**, check before citing. | Possibly stale |
| `diagrams/00-all-diagrams-combined.excalidraw` + `01`–`04` split files | Interaction-level diagrams (not sequence diagrams — component boxes + labeled arrows). Predate the SPIRE-parallel-build and launch-scope decisions. **Likely stale on identity-issuance details.** | Stale on recent decisions |
| `diagrams/interaction-walkthrough.md` | Speaking notes for the above diagrams. | Same staleness caveat |
| `diagrams/sequence-diagrams.md` + `diagrams/sequence-images/*.{mmd,png,svg}` | 11 sequence diagrams covering every major workflow, current as of this file's writing. Source `.mmd` + rendered `.png`/`.svg` per diagram. | Current |
| `mobius-security-fabric-interactions.excalidraw` | Original single-file interaction diagram — superseded by the split `diagrams/0*.excalidraw` files. | Superseded, kept for reference only |

## Key architecture decisions (with rationale — don't re-litigate without new information)

| Decision | Why |
|---|---|
| Istio's CA is the **interim** workload identity issuer; SPIRE is built **in parallel** (not sequentially, not deferred) | Everything downstream consumes "a verified SPIFFE ID over mTLS" as an abstraction, not "an Istio-issued cert" — so SPIRE can be built alongside everything else and swapped in later via a defined cutover (spec §5.2.1a/b), as long as SPIRE's ID format matches Istio's exactly (locked in story 2.1). |
| SpiceDB is reused, but the deployed schema is **mandatorily migrated**, not kept as-is | Direct schema read (Aug 8 review) found it's a flat 65-definition access list with zero traversals/caveats, and models `credentials`/`web3_wallets`/`ledger`/`authority` as ordinary grantable resources — a live containment bypass (MAP-15/T-03). Story 9.1 (strip secrets from the template) ships at launch; richer modeling (9.2–9.5) is fast-follow, because story 5.8 (Vault binds only the broker's SPIFFE identity, independent of SpiceDB) is an *independent* second control that alone closes the exploit. |
| Broker is sharded by risk class (LLM/API, financial, blockchain) from day one | Blast-radius isolation; retrofitting sharding after a monolith is live is a bigger change than building it sharded. |
| Realm topology: `master` (Keycloak admin + exactly one narrow realm-provisioning service account — not zero identities, Keycloak structurally requires this), `platform` (cross-tenant machine clients, admin humans, break-glass — **no tenant product clients, no OIDC federation to tenant realms**), `t-<tenantId>` (each tenant's own product clients live here) | Verified via research, not assumed — Keycloak's cross-realm management roles only exist on `master`-resident `<realm>-realm` clients. Realms in this design are isolated, never federated; cross-tenant access (sub-alliances) is an authorization-layer (SpiceDB relation) concept, not a realm-layer one. |
| Launch scope: ~521 of 589 points, target 4 months | Product is pre-production with a small user base — this removed the need for a 30-day observation window / compatibility gateway for legacy retirement, and let several defense-in-depth items (artifact attestation, entitlement service, inbound webhook validation, SpiceDB richness beyond story 9.1) move to fast-follow. See the plan's "Launch scope vs. fast-follow" section for the itemized list and reasoning per item. (Point totals as of the 11 Aug completeness audit below — 29 points were added back in to close real gaps that audit found, on top of the original trim.) |

## Two bugs found in this engagement's own spec, now fixed — don't reintroduce

1. **One-use token consumption was specified in two places** (mesh-layer Breath Validator *and* broker), both deleting the same Redis key — would have caused legitimate first-use requests to be falsely rejected. Fixed: mesh layer only **peeks** (`EXISTS`), the broker is the **sole** atomic consumer (`GETDEL`). See spec §5.2.2/§5.6/§5.7.1, and sequence diagram D3.
2. **"Non-exportable keys" was stated unconditionally for Web3Signer**; it's actually conditional on signing scheme (true for Eth1/secp256k1 via PKCS#11, false for Eth2/BLS, which loads keys into process memory). Fixed in spec §5.8 — but the actual scheme Mobius needs is still an open question (see below).

## Open / blocking questions — not yet resolved, don't assume an answer

- **Which blockchain signing scheme does Mobius actually need?** Read `tedaas`'s existing key-custody code (179 Go files, never read as of this writing) — determines whether the Web3Signer non-exportability guarantee holds. Blocks stories 5.11/6.7. (Story 0.7)
- **Does the ACL service's Kafka fallback consumer (`NodeRelationCreationV2Consumer.java`) re-authorize writes, or trust the queued message?** If it trusts, it's a second unenforced write path into the permission graph. (Story 0.8)
- **Does Chitra (the evidence plane) exist as a running service today?** Gates whether Epic 7 is "extend" or "build from scratch." (Story 0.5)
- **Do any live inbound webhook integrations exist today?** Story 4.7 was deferred to fast-follow on the assumption there are none — now has a dedicated spike to actually confirm it (story 0.9, added 11 Aug; previously this was just a note in prose with no owner).
- **Is per-marketplace SPIRE trust-domain isolation a real requirement, or is a single mesh trust domain sufficient?** Affects whether the SPIRE build (stories 2.10–2.13) needs to grow scope. (Story 2.1)
- **Is the Uma-doc MongoDB realm/tenant directory (`tenant_realm`, `user_realm_directory`) already live, or being stood up as part of this program?** Now specified in both the spec (§5.0) and story 3.6: Resolve reads it via an internal API on `mobius-iam-service` (never direct DB access), cached and invalidated via Kafka (`iam.realm.*`/`tenant.*`). Still open: whether this duplication with the Postgres issuer registry (§5.3.1) should be reconciled into one source of truth — flagged as a reasonable fast-follow simplification, not a launch blocker.
- **How many tenants is Mobius actually planning for?** Keycloak's realm-per-tenant model degrades materially past a few hundred realms (verified via research — see chat history for sources); the current design assumes this is fine but hasn't been checked against a real projection.
- **MAP-30** (no statement on sync-vs-buffered evidence emission) and **MAP-35** (nothing creates a capability from an onboarded API — the Capability Registry only governs ones that already exist) — the only two 8 Aug review findings still genuinely unaddressed, per an 11 Aug completeness audit. Now tracked in spec §9, items 8–9.

## Completeness audit (11 Aug)

A full cross-check of the JIRA plan against the spec, the 35 MAP findings/10 failure traces, and — critically — the Scenario Catalogue's own confirmed-EXPOSED list (verified directly against the source table, not the plan's prior claim) found 8 of the 26 confirmed-live exposures had no closing story. Four were real gaps, now closed: **SC-C4** (masking was opt-in per call site, not a mandatory logging hook — story 1.12), **SC-K5** (deactivated users/suspended tenants kept live sessions — story 1.13), **SC-L7** (no realm config in version control, drift undetectable — story 1.14), **SC-L8** (CI security scanning was passive-only — story 8.8). Two structural gaps were also closed: a dedicated spike to confirm no live inbound webhooks exist (story 0.9 — previously just a prose note with no owner, unlike the parallel Web3Signer/Kafka-consumer/Chitra spikes), and a default-deny `NetworkPolicy` story per namespace (story 2.14 — the spec required this in §4.2 but nothing built it). ~13 more findings were substantively closed already but missing their `closes-MAP-XX`/`closes-T-XX` label — labels added, no new scope. Launch-scope points moved from 492/560 to **521/589** as a result. Full findings are preserved in the conversation history; don't re-run this audit from scratch without checking whether it's already been done.

## Terminology (for an agent unfamiliar with this project's vocabulary)

- **Realm** — a Keycloak identity boundary. Answers "who are you," nothing else. Not tied to what data/products someone can see (see the office-building analogy in chat history if you need the full explanation).
- **Breath / breath token** — one authorized, short-lived (2–10 min, or 30–60s one-use for high-risk), single-purpose action. Not a session.
- **Resolve** — the one service allowed to turn caller-supplied hints (a platform ID, a product ID) into an authoritative tenant/world/capability answer. Exists specifically to stop caller-supplied identifiers from becoming trusted claims.
- **PDP / PEP** — Policy Decision Point (decides) / Policy Enforcement Point (checks a decision was made and enforces it). The PDP composes SpiceDB (relationships) + OPA (rules) + Entitlement (budget, fast-follow).
- **Broker** — the only component allowed to touch a real external-provider credential. Sharded by risk class.
- **Chitra** — the evidence/audit plane. Hash-chained, allowlisted fields only (never secrets).
- **SC-XX / MAP-XX / T-XX** — citation IDs. `SC-` = Scenario Catalogue exposure. `MAP-`/`T-` = Aug 8 architecture review finding/failure-trace.
- **Fast-follow** — explicitly deferred past the 4-month launch, with stated reasoning, not silently dropped.

## Working conventions established in this engagement

- **One artifact per document.** Don't create "v2" files or append version-diff language ("Revision 1 said X, now Y") — edit the existing file in place so it always reads as a single coherent doc.
- **When editing a doc the user is mirroring elsewhere, show the diff** (unified diff format) rather than just describing the change in prose.
- **Verify specific technical claims (Keycloak internals, library behavior, standards) via search rather than asserting from memory** — this engagement corrected itself twice (Keycloak realm scaling numbers, cross-realm admin permission mechanics) by checking rather than guessing.
- **Point totals and CSV row counts should be verified programmatically** (parse and sum) rather than estimated by hand — this engagement caught its own arithmetic errors this way more than once.
- **Distinguish decided from open.** Every open question above should stay listed until it's actually answered — don't let a design section quietly imply certainty it doesn't have.

## Where to actually go next

- Implementing something in §5 of the spec → read that section, then the matching JIRA story, then the matching sequence diagram if one exists.
- Understanding *why* a component exists → check the "Key architecture decisions" table above, then the spec's own citations (`MAP-XX`, `SC-XX`) for the underlying evidence.
- Planning/estimating → the JIRA plan's "Launch scope vs. fast-follow" section and its point-total math.
- Anything about realms/tenancy conceptually → the terminology section above; ask for the full office-building analogy if it's not enough.
