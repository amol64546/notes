---
story_id: "9.5"
epic: 9
title: "Shadow-comparison cutover [FAST-FOLLOW]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-9.5 — Shadow-comparison cutover [FAST-FOLLOW]

- **Owner:** ACL Eng + SRE/DevOps · **Points:** 13 · **Labels:** `epic-9`, `fast-follow`
- **Design:** Per spec §6.3 Step 5: deploy the new schema definitions from stories 9.2–9.4 alongside the existing flat definitions — SpiceDB supports schema evolution without a hard cutover, so both can coexist. For a representative sample of live authorization checks, evaluate against both the old flat schema and the new traversal/caveat schema in parallel, and alert on divergence between the two answers before any enforcement point is switched to trust the new schema's result. Backfill relations for existing resources (owner/parent links, caveat context data) via a migration job so pre-existing resources aren't missing the relations the new permissions depend on. Only remove the old flat definitions after the shadow period shows no unexplained divergence, and after confirming story 9.1's secret-adjacent types (`credentials`, `web3_wallets`, `ledger`, `authority`) have zero remaining relations under the old template — leaving stale relations on those four types would undermine 9.1's guarantee even if the new schema is otherwise correct.
- **AC:** shadow-comparison is running in production with both old and new schema evaluated for a defined sample rate of live checks, and divergence alerting is live and has fired at least once during a controlled test (proving the alert path works, not just that it's configured); the migration/backfill job has run to completion against existing resources, with a completion count reconciled against the expected resource count; the shadow period runs for a pre-agreed minimum duration/volume before any sign-off decision is made; a documented sign-off record exists confirming the shadow period was clean (no unexplained divergence) before old schema definitions are removed; old flat definitions are actually deleted from the `.zed` schema post-sign-off (not merely left unused), confirmed by schema diff; a specific check confirms zero remaining relations under the old template for `credentials`/`web3_wallets`/`ledger`/`authority` before those old definitions are deleted.

---

## Traceability summary

Every one of the 26 live-confirmed Scenario Catalogue exposures is closed by an explicit story — concentrated in Epic 1, plus story 4.1 (broker-side replay consumption, SC-C5), story 2.14 (network-policy default-deny, closing the gap between "authenticated" and "allowed to even attempt a connection"), and story 8.8 (active CI security scanning, SC-L8). This list was verified directly against the Scenario Catalogue's own exposure table, not just against this plan's earlier claim — that verification surfaced 8 of the 26 with no story, of which 4 (SC-C4, SC-K5, SC-L7, SC-L8) were genuine gaps now closed by stories 1.12–1.14 and 8.8, and 4 (SC-A4, SC-A5, SC-C1, SC-C3) were already substantively covered but missing the traceability label, now added to stories 3.6, 1.1, 3.3, and 3.5 respectively.

Every finding from the 8 Aug architecture review (`MAP-01` through `MAP-36`, `T-01` through `T-10`) that required an architecture or spec change — as opposed to a diagram fix — is closed by an explicit story above, whether it ships at launch or fast-follow, with two exceptions tracked as open in the spec's §9: **MAP-30** (no statement on synchronous-vs-buffered evidence emission — lowest severity, plausibly a documentation decision rather than a code change) and **MAP-35** (no mechanism for capability *production* from an onboarded API — the Capability Registry only governs capabilities that already exist; this is unscoped design work, not yet a story). A prior audit found roughly a dozen more findings (including MAP-16, MAP-17, MAP-20, MAP-23, MAP-24, MAP-33, MAP-34, MAP-36, T-04, T-08, T-09) were substantively closed by existing stories but missing the `closes-MAP-XX`/`closes-T-XX` label — those labels have now been added to stories 3.2, 3.5, 5.2, 4.1, 4.2–4.4, 3.3, 1.2, 2.1, 3.9, and 0.7 respectively, and a spurious `closes-MAP-01` label on story 8.5 (unrelated to that finding's actual content) was removed.

The SpiceDB schema program (Epic 9) and the SPIRE infrastructure build (stories 2.10–2.13) are both sized and sequenced as their own parallel workstreams rather than folded silently into existing stories — neither blocks Epic 3's progress, since Epic 3 is built against the SPIFFE-ID-over-mTLS and SpiceDB-check abstractions respectively, not against a specific issuer or the current unmigrated schema.

**11 Aug card-detail pass:** every story's Design and Acceptance Criteria fields were expanded from one- or two-sentence summaries into concrete, engineer-ready detail — exact endpoint paths, schemas, config keys, and multi-clause testable AC — grounded in the paired implementation spec section by section, with no change to any story's number, title, owner, points, or labels.

## Launch-scope point total

Full program scope (85 stories, post-trim and post-gap-closure, verified by summing the companion CSV): **589 points**. Of that, **68 points are explicitly fast-follow** (stories 2.8, 3.9, 4.7, 9.2–9.5) — **leaving 521 points in the 4-month launch scope.** (Story 8.1 was dropped outright, and stories 1.10, 1.11, 8.3, 8.5, and 8.6 shrunk once the observation-window/migration-job requirements were removed; a subsequent completeness audit against the source Scenario Catalogue then added 29 points back in — stories 0.9, 1.12, 1.13, 1.14, 2.14, and 8.8 — to close four confirmed-live exposures and two spec-mandated controls that had no story at all.) The critical path is Epic 3 + Epic 4 (minus 3.9 and 4.7) at ≈123 points on the SecPlat track — this is the number that determines whether the 4-month target holds with 2 dedicated SecPlat engineers or needs a 3rd (see the top-of-doc launch-scope note) to land sooner. The newly added stories sit in Epic 1, 2, and 8 (IAM Eng/Platform Eng/SRE tracks), so they don't add to the SecPlat critical path itself.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
