# Mobius Security Fabric — Week-by-Week Timeline (6 engineers, 4-month target)

**Basis:** `mobius-security-fabric-jira-plan.md` (10 epics, 85 stories, 521 launch-critical points, post 11 Aug completeness audit) and its epic sequencing/dependency table. This is a rough planning tool, not a commitment — recalibrate the moment real names, real skill levels, and real velocity replace the assumptions below.

## Assumptions (state these explicitly before anyone treats this as a promise)

- **Story points ≈ engineer-days.** 5 points/engineer/week is the comfortable baseline (roughly 1 point/day after meetings, review, and integration overhead). Tracks running above that are called out as tight, not silently absorbed.
- **8 role-hats, 6 people.** The plan's suggested owners (IAM/Platform/SecPlat/Secrets/Chain/Backend/ACL/SRE) span more skills than headcount. This schedule consolidates them into 6 tracks by adjacency, not by asking one generalist to cover everything:

| Track | Covers (plan's owner labels) | Launch-scope points |
|---|---|---|
| **Platform** | Platform Eng | 112 |
| **IAM** | IAM Eng | 79 |
| **SecPlat‑A** | SecPlat Eng (Resolve/STS/replay/broker-core half) | 54 |
| **SecPlat‑B** | SecPlat Eng (Registry/PDP/Approval half) + ACL Eng | 75 |
| **Secrets+Chain** | Secrets Eng + Chain Eng (Vault/KMS first, blockchain signing once the broker core lands — the two skill sets are adjacent, and Chain's work is naturally back-loaded anyway) | 95 |
| **Backend+SRE** | Backend Eng + SRE/DevOps | 106 |

**521 total — this consolidation is exact, not rounded.** Note that three tracks (Platform 112, Backend+SRE 106, Secrets+Chain 95) run at 5.6–6.6 pts/week against the 5-pt baseline — genuinely tight, not padded. SecPlat‑A/B have real slack (3.2–4.4 pts/week) by comparison, which is intentional: those two should flex toward Platform and Backend+SRE when those tracks slip, rather than sitting idle.

- **16 weeks planned, 17–18 in reserve.** Target is 4 months (~17.4 weeks); this plan front-loads to 16 so a slip doesn't automatically blow the top-end date.
- **This is a track-level plan, not a Gantt of all 85 stories.** Every story is placed in some week, but minor stories are grouped; treat week boundaries as "roughly," not contractually.

---

## Phase 1 — Weeks 1–3: Unblock everything else

Nothing downstream can move confidently until Epic 0's spikes answer their questions and story 2.1 locks the SPIFFE ID convention.

| Week | Platform | IAM | SecPlat‑A | SecPlat‑B | Secrets+Chain | Backend+SRE |
|---|---|---|---|---|---|---|
| 1 | **2.1** SPIFFE ID convention lock (blocks Epic 3 start) | 0.1 realm/client inventory; start **1.1** disable ROPC, retire v2/v3 login | 0.2 token-class decode (support) | 0.8 spike: Kafka consumer behavior; 0.5 spike: Chitra existence | 0.4 Vault policy audit; 0.7 spike: `tedaas` signing scheme | 0.9 spike: confirm no live webhooks; scaffold **8.2** conformance harness (start early, add cases incrementally) |
| 2 | 2.2 mTLS STRICT; 2.3 trust domains; **2.10** SPIRE server stand-up begins | 1.1 continues; start **1.4** realm topology (master/platform/tenant) | Epic 3 unlocked → start **3.6** Resolve Service | Start **3.1** Capability Registry | 0.4/0.7 wrap; start **5.1** Vault SPIFFE-binding reconfig | 8.2 harness continues; start Epic 6 early: **6.1** dynamic DB creds |
| 3 | 2.4 registration reconciler; 2.11 SPIRE agent deploy | 1.4 continues; start 1.5 short token lifetime + refresh rotation | 3.6 continues; start **3.3** STS (contract-first, parallel with Resolve's tail) | 3.1 continues; 3.7 issuer registry (with IAM); start **9.1** SpiceDB strip (depends on 0.4, now done) | **5.8** Vault hard-binding (P0/critical — one of two independent controls closing MAP‑15/T‑03) | 6.1/6.3 continue |

**End of Phase 1 checkpoint:** SPIFFE ID convention locked, all four Epic-0 spikes answered, SpiceDB strip and Vault hard-binding both in flight (the two controls that close the confirmed containment bypass), Resolve/STS/Capability Registry under active build.

---

## Phase 2 — Weeks 4–7: Core build

The "decide" layer (Resolve → PDP → STS) and the mesh enforcement layer both need to be substantially done before the broker (Epic 4) can start for real.

| Week | Platform | IAM | SecPlat‑A | SecPlat‑B | Secrets+Chain | Backend+SRE |
|---|---|---|---|---|---|---|
| 4 | Start **2.5** EnvoyFilter PEPs (13pt, P0/critical) | 1.5 continues; 3.7 wraps; 1.10/1.11 decisions | 3.3 continues; support 2.5's Breath Validator logic | 9.1 continues; 3.1 wraps | 5.8 lands; start 5.6 KMS/HSM for STS keys | 6.5/6.6 model/GPU isolation, sandbox start |
| 5 | 2.5 continues; start 2.6 egress gateway | Start **1.13** session revocation on deactivation; 1.14 realm-as-code begins | 3.3 wraps; start **3.4** replay store (correct peek/consume split) | **9.1 wraps — containment bypass closed** (paired with 5.8, done); start **3.2** PDP composition (13pt) | 5.6 continues; start 5.3/5.4 provisioning controller | Start **1.12** mandatory redaction hook (with IAM); 6.6 continues |
| 6 | Start **2.7** identity-header sanitization (13pt, P0/critical) | 1.13/1.14 continue | 3.4 wraps; start 3.5 policy-epoch revocation | 3.2 continues (largest single Epic-3 story) | 5.3/5.4 continue; 5.7 bootstrap keys | 1.12 wraps; start **7.1** Chitra ingestion (0.5 confirmed by now) |
| 7 | 2.7 continues/wraps; start 2.9 non-mesh SDK; 2.14 NetworkPolicy default-deny | 1.14 wraps; support 1.6/1.8 (401 handling, tenant/world resolution wiring) | 3.5 wraps; **start 4.1 Broker core — critical-path milestone** | 3.2 wraps — decide layer functionally complete; start 3.8 Human Approval | 5.5 rotation state machine (13pt) starts | 7.1 continues; support 2.9 |

**End of Phase 2 checkpoint:** header sanitization and mesh PEPs live, PDP/STS functionally complete, broker core underway. This is the phase most likely to slip — 2.5 and 2.7 are both 13-point P0/critical stories on the already-tight Platform track; if either runs long, pull SecPlat‑A (has slack) onto the Breath Validator logic rather than letting Platform absorb it alone.

---

## Phase 3 — Weeks 8–12: Broker unlocks the rest, SPIRE cutover

Story 4.1 landing is the big unlock — it's what the blockchain-signing track (4.4, 6.7, 6.8) was deliberately resequenced to depend on, specifically so it doesn't wait behind every other broker shard.

| Week | Platform | IAM | SecPlat‑A | SecPlat‑B | Secrets+Chain | Backend+SRE |
|---|---|---|---|---|---|---|
| 8 | 2.9/2.14 wrap; push **2.10–2.12** SPIRE build | Continue 1.6/1.8; prep 8.3 | **4.1 wraps — milestone.** Start 4.2 LLM/API shard | 3.8 continues | Blockchain track activates: start 4.4 planning alongside 4.2 | 7.1 continues; start 6.2 Kafka job-reference pattern |
| 9 | SPIRE build continues; prep 2.13 cutover | 8.3 continues | 4.2 wraps; start 4.3 financial shard | 3.8 wraps; slack — assist Platform on 2.13 test plan | Start **6.7** Remote Signing Service (13pt, P0/critical) | 6.2 continues; 6.4 repo access |
| 10 | 2.12 wraps (attestation selectors matched); **start 2.13 cutover** (13pt, critical) | Shift to instrumenting IAM's evidence emitter (7.2 support) | 4.3 wraps; start 4.4/4.5/4.6 (blockchain integration, connectors, response handling) | Slack — begin Epic 8 conformance test-case authoring | 6.7 continues | 6.4 wraps; start **7.2** wire evidence emission into all 7 emitters (8pt) |
| 11 | 2.13 cutover: dual-trust overlap, gradual per-namespace rollout (calendar-bound, not just coding time) | 7.2 support continues | 4.4/4.5/4.6 wrap | Conformance test-case authoring continues | **6.7 wraps — blockchain signing path complete** | 7.2 continues/wraps; start 7.3 audit-access API |
| 12 | **2.13 wraps — SPIRE cutover complete, milestone.** Retire interim Istio-CA root after observation window | Start 8.5/8.6 decommission (new paths now verified stable) | 6.8 human-task approval wiring wraps | Conformance authoring continues | Slack — assist signing-path hardening/testing | 7.3 wraps; 7.4 optional (skip if behind) |

**End of Phase 3 checkpoint:** SPIRE is the live identity issuer mesh-wide (Istio-CA path retired), broker + all three shards operational, blockchain signing path complete with all six controls, evidence plane wired to all seven emitters. This is the single riskiest milestone in the whole plan — 2.13's rollout is bounded by observation windows, not just engineering effort, so don't compress it if handshake failures show up mid-rollout.

---

## Phase 4 — Weeks 13–16: Retirement, conformance, adversarial pass

| Week | All tracks |
|---|---|
| 13 | Platform: 8.7 delete `TenantIdExtractor`. IAM: 8.5/8.6 wrap. Backend+SRE: 8.8 active DAST setup. Everyone else: integration testing across their own components. |
| 14 | Full push on **8.2** — conformance suite to 50/50 passing (it's been running incrementally since week 1, this is closing the gap, not starting from zero). DAST running. |
| 15 | **8.4 Adversarial verification pass** — cross-assign: nobody attacks the component they built. Token substitution, replay, cross-tenant, secret exfiltration (direct T‑03 replay attempt against the post‑9.1‑and‑5.8 state), workload spoofing, SSRF, unauthorized signing. |
| 16 | Fix findings from the adversarial pass. Formal GO / CONDITIONAL‑GO / NO‑GO decision record. Launch readiness review. |

Weeks 17–18 are reserve, not planned work — use them if 2.5/2.7 (Phase 2) or 2.13 (Phase 3) slipped, which are the two most likely places this plan compresses optimistically.

---

## Risks specific to this staffing shape

1. **Platform (112 pts) and Backend+SRE (106 pts) are the two tracks most likely to slip** — both run at ~6.5 pts/week against a 5-pt baseline. SecPlat‑A/B's slack (54/75 pts) is the deliberate release valve; plan to actually move people, not just note the risk.
2. **2.13 (SPIRE cutover) and 2.7/2.5 (header sanitization, mesh PEPs) are the three highest-point, highest-severity stories on the single tightest track.** If you can get a 7th person or borrow contractor time for even 4–6 weeks, put them on Platform in Phase 2–3, not on the tracks with slack.
3. **The Secrets+Chain merge assumes one person is comfortable with both HSM/Vault work and blockchain signing.** If that's not true of whoever actually fills this seat, split it into two people and pull the extra 27 points (Chain's share) from somewhere else — most likely by giving SecPlat‑A's slack to Chain-specific work in weeks 8–11.
4. **This schedule has no room for the fast-follow backlog (68 points) at all** — by design, per your instruction to hit 4 months. Don't let fast-follow work quietly creep into these 16 weeks; if someone has slack, the answer is "help a tight track," not "start on 3.9."
