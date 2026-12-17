# Gap Analysis — Architecture Map Review Findings vs. Implementation Spec

**Comparing:** `Aug_8_Architecture_Map_Review_Findings.pdf` (35 findings + 10 failure traces, reviewing the Aug 6 HTML architecture map)
**Against:** `mobius-security-fabric-implementation-spec.md` (this session's implementation spec, written before this review existed)

**Headline:** the review is aimed at the *diagram*, but several of its findings land squarely on the implementation spec too — including two places where the spec has an internal bug, not just a gap. I'm not going to soften that. Details below, organized by the review's own finding IDs, each marked:

- 🔴 **MISSING** — the spec doesn't address this at all
- 🟡 **PARTIAL** — the spec gestures at it but doesn't specify the mechanism the finding requires
- 🟢 **COVERED** — the spec already specifies what the finding asks for
- 🐛 **BUG** — the spec addresses it, but incorrectly, in a way that would fail exactly the scenario the finding describes

---

## The two bugs — fix these regardless of anything else

### 🐛 MAP-10 / MAP-22 / T-01 — One-use consumption is specified in two places that would fight each other

My spec's §5.2.2 has the Breath Validator (mesh-layer `ext_authz`) doing "One-use / replay: Atomic check against Redis," and separately §5.7.1 has the broker doing "One-use consumption (§5.6) if flagged" as validation step 6. **Both described as atomic consumption — i.e., both delete the `jti`.**

That's a real conflict, not redundancy: if the mesh-layer Breath Validator consumes (deletes) the `jti` on the way in, the broker's later attempt to consume the *same* key finds it already gone and denies the **legitimate first request** — the one that should have succeeded. Whichever component runs first "wins," and the second one always sees a false replay.

The review's fix is correct and I should adopt it exactly: **only the redeeming component consumes.** The mesh-layer Breath Validator should *peek* (`EXISTS jti:{jti}`, no deletion) for fast-fail UX if desired, but the **broker is the sole component that performs `GETDEL`/`SET NX`**. Source spec's own reasoning, quoted in the finding, is exactly right: "the STS knows a token was issued, only the redeeming component knows it was used."

**Action:** revise §5.2.2 and §5.6 in the spec — mesh layer checks existence only; broker (or whichever adapter actually executes) is the sole atomic consumer.

### 🐛 MAP-32 / T-09 — "Non-exportable keys" is stated unconditionally; it's conditional on signing scheme

My spec's §5.8 table states flatly: `Web3Signer chain keys | Remote Signing Service | Exportable: No`. The review found (from Web3Signer's own docs) that this is true for Eth1-style signing via PKCS#11/HSM, but **false for Eth2/BLS signing, where Web3Signer loads private keys into process memory.** If Mobius's blockchain or validator operations need BLS, §5.8's guarantee doesn't hold, and nothing in my spec flags that it's conditional.

**Action:** caveat §5.8's key inventory table by signature scheme, and add "confirm required curve/scheme (and read `tedaas`'s existing key-custody code) before finalizing §5.11" as a blocking open decision — not just a nice-to-have.

---

## Confirmed gaps — not in the spec at all

### 🔴 MAP-08 / MAP-31 (CRIT) — Identity-header sanitization

This is the review's most consequential finding and it's a **complete miss in my spec**. §5.2 specifies the JWT/breath-token validation chain in detail but never once mentions stripping the six identity headers (`tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId`, `requesterType`, `platformId`) that `acl-lib`'s `TenantIdExtractor` currently reads with zero verification. Two specific defects the review names that my spec doesn't touch:
- Today's gateway strip only covers `tenantId`, not `tenantUserId` — and `requesterType: TENANT_USER` is what selects the unstripped one.
- The existing filter is `context: GATEWAY` only — any in-mesh workload can set these headers on an east-west call, bypassing it entirely.

MAP-31 sharpens this further: Istio has **shipped CVE-class advisories on exactly this failure mode** (`ISTIO-SECURITY-2021-008`, `-2024-006` — Envoy trusting private-IP sources by default). This isn't a missing nice-to-have; it's a known-unsafe default on the platform I already chose.

**Action:** add a new subsection to §5.2 — header stripping MUST run at both ingress and every sidecar (east-west), covering all six headers, and Istio's trusted-proxy/XFF configuration must be set to trust nothing by default (`numTrustedProxies` tightened, not left at the unsafe default). `TenantIdExtractor` should be deleted, not bypassed.

### 🔴 MAP-13 / T-07 — No "Resolve" component

Source spec §8.1's lifecycle has 8 states; my spec structures §5 around components, not lifecycle stages, and **nowhere assigns ownership of step 2 (Resolve)** — the step where tenant, world, human actor, capability version, resource, and connection get looked up from authoritative systems, as opposed to being read from whatever the caller or the token claims. My spec's PDP (§5.4) *consumes* `tenant_id`/`world_id` as request-body fields — it never specifies where those values are authoritatively produced. This is the same defect class as the current system's `platformId → world_id` mapping (CK-SEC-3, quoted in the finding), just moved one layer over.

**Action:** add an explicit Resolve step/service to §5, upstream of the PDP call — it owns tenant/world/human-actor/capability-version/resource resolution from authoritative sources, and the PDP orchestrator calls it (or it's the first stage inside the PDP orchestrator) rather than trusting request-body fields.

### 🔴 MAP-06 / T-04 — Human session never reaches the STS

§5.5's STS spec reads the caller's SPIFFE identity from the mTLS cert and that's it — there's no field, claim, or call path for the *initiating human* to travel from the BFF session (§5.1) into the breath token. The review's trace is exactly right: a CFO-approved payout's evidence trail would show only `actor = payments-service`, with no way to answer "who approved this" six weeks later. The fix pattern cited (Google's BeyondProd "end-user context ticket," forwarded alongside service identity, precisely because service identity alone is insufficient for access decisions) is a good, concrete model.

**Action:** add an explicit "initiating human" claim path — BFF forwards the human's `(iss, sub)` + authentication assurance into the breath-authority request, STS carries it as a distinct claim (not conflated with `sub`, which stays the workload), PDP treats it as a mandatory input for human-delegated actions, and Chitra records it.

### 🔴 MAP-19 / T-08 — No entitlement/quota input to the PDP

Completely absent from my spec. §5.4's PDP takes tenant/world/capability/risk as inputs — nothing about remaining consumption budget. The review is right that gateway-level rate limiting (which I do reference implicitly via the egress gateway) throttles *speed*, not *entitlement* — a tenant steadily consuming at 10 req/s never trips a rate limit but can still run past a purchased quota indefinitely. I'll flag the review's own honesty here too: it explicitly says it found no published enterprise precedent for "authorize based on remaining consumption budget" — this is closer to original design work than to adopting an existing pattern, which changes how it should be estimated.

**Action:** add an Entitlement Service as a new PDP input (§5.4), decremented at issuance, reconciled on result — call out explicitly that this is novel design work, not integration of an existing tool.

### 🔴 MAP-25 — No human-approval component

§5.4 has a `require_human_approval` obligation *field* in the PDP decision JSON, but nothing in my spec implements the component that field is supposed to trigger — no service that displays exact intent, records the approval decision, and rejects execution if the intent changes after approval (this is also the mechanism that makes `intent_hash` meaningful, see MAP-14 below).

**Action:** add a Human Approval Service to §5 — authenticates the approver, binds its decision to `intent_hash`, and the STS/broker must reject if the intent hash presented at execution doesn't match what was approved.

### 🔴 MAP-14 — `intent_hash` claimed with no producer

Related to the above. My spec's §5.5 token profile includes `intent_hash` as a claim and §5.7.1 has the broker *checking* it, but nothing specifies who computes it or when. Source spec's "Plan" lifecycle step (the one my earlier diagram work also dropped, per MAP-01) is where this belongs — canonicalize the proposed action, hash it, before the breath-authority request is even made.

**Action:** specify a canonicalization algorithm (deterministic field ordering + hashing) and state explicitly which component runs it — most naturally the calling workload itself, immediately before calling the STS, with the Human Approval Service (if in the path) binding to the same hash.

### 🔴 MAP-11 / T-06 — No artifact attestation

My spec's §5.2.1 acknowledges the shared-process limitation but doesn't address the deeper issue the review raises: Istio's identity binds to a **deployment slot** (the ServiceAccount), not to the code running in it. A compromised CI pipeline or a mistaken tag can deploy a different binary under an already-approved ServiceAccount and it inherits full approved-capability status. This is exactly the gap that makes the "same trust model as SPIRE" claim (§3 of my spec, decision row 1) overstated — SPIRE's workload selectors can include binary/hash attestation; Istio's can't, out of the box.

**Action:** add admission-time signature verification + digest pinning (the review cites Google's Binary Authorization for Borg as precedent, now generalized as SLSA) as a required control in §5.2.1 — and soften my spec's Decision #1 rationale to state the trade-off honestly rather than asserting equivalence.

### 🔴 MAP-12 / MAP-27 / T-05 / T-10 — No enforcement point for sidecar-less workloads

My spec's §5.10 (non-API adapters) assumes each adapter does "attest (mTLS/SVID) → authorize" but never addresses what happens when the workload has no Envoy sidecar at all — Kafka consumers, Kubernetes `Job`s (which have real, well-known operational friction with Istio sidecar injection because the sidecar container doesn't exit when the job's main container does), cron, CI runners. If the PEP is purely an EnvoyFilter (§5.2.2), none of these are covered — full stop.

**Action:** add an explicit non-mesh enforcement path — a lightweight client library/SDK that any workload (sidecar or not) uses to call the Breath Validator's gRPC API directly, so the same validation logic applies whether or not Envoy is in the request path. Also: explicitly resolve the open question from T-10 — read `NodeRelationCreationV2Consumer.java` to determine whether the existing Kafka fallback path for permission grants re-authorizes or trusts the message; if it trusts the message, that's a second, unenforced write path into the permission graph that needs its own gate.

### 🔴 MAP-18 — Delegation chain unspecified

§5.2.2 lists "delegation depth: JWT delegation-chain claim, if present" as a check but never specifies the claim's structure. The review's suggested mechanism (RFC 8693's nestable `act` claim — "the outermost `act` claim represents the current actor while nested `act` claims represent prior actors") is a real standard, not a novel design, and directly answers the agent→agent delegation case.

**Action:** adopt RFC 8693's `act` claim structure explicitly in §5.5's token profile, with the depth-limit and never-widens-scope constraints (source spec §8.7) enforced in the Breath Validator.

### 🔴 MAP-20 — Vault card doesn't name what must be purged

§5.8 describes target-state Vault policy but never states the current-state fact that needs remediation: `secret/data/engagements/{userId}/credentials` stores retrievable end-user passwords today, and — the nuance the review adds that even my JIRA plan's story 5.2 doesn't fully capture — **the OTP login path also writes to and reads from this same store**, so removing the ROPC grant (Epic 1) alone doesn't kill it.

**Action:** add this explicitly to §5.8 — the path must be purged, every password ever written there treated as compromised for rotation purposes, and the OTP flow's dependency on this store called out as a second removal target, not assumed closed by the ROPC fix.

### 🔴 MAP-05 — No issuer registry

Per-tenant realms (§5.1) means many issuers. My spec doesn't specify anything that publishes which issuers are currently active/approved, or governs a new realm's activation and retirement. Source spec §23.4's retirement gate explicitly requires "no unknown production issuer... remain" — my spec has no mechanism to make that statement true or checkable.

**Action:** add an issuer registry (likely as an extension of the Capability Registry or its own small table) — new realms publish their issuer only once approved, STS/Breath Validator check issuer against this registry, not just against a single hardcoded expected value.

### 🔴 MAP-28 — No inbound third-party path

My spec's §5.7 and §11.2/§11.3-equivalent content only covers *outbound* calls to external providers. Inbound webhooks/callbacks from external providers (mentioned as bidirectional in the review's cited direction) have no described validation path at all.

**Action:** add an inbound webhook validation pattern to §5.7 — signature verification against the provider's published scheme, replay protection, and mapping into the same breath-authority model before any internal action is taken on a webhook payload.

### 🔴 MAP-29 — Evidence scope excludes authentication events

§5.12's evidence-emitter list (STS, PDP, PEP, Broker, Provisioning Controller, Remote Signer) doesn't include the human-authentication layer (§5.1's Keycloak/BFF). A login, an MFA step-up, a session revocation — none of these produce a Chitra event in my current spec.

**Action:** add the BFF as a Chitra evidence producer for authentication-layer events (login, logout, step-up, session revocation).

---

## Confirmed gaps — structural / cross-cutting

### 🔴 MAP-07 / MAP-36 — The SPIRE-equivalence claim doesn't hold, and "marketplace" trust-domain scale isn't addressed

My spec's Decision #1 (§3) states the Istio-vs-SPIRE reuse rationale as if the two are interchangeable for this purpose. The review's comparison table is accurate and damaging: Istio attests a Kubernetes ServiceAccount (any pod that can run under it gets the identity); SPIRE can attest node + workload selectors including binary hash, and supports non-Kubernetes workloads (VMs, bare metal) and many trust domains with explicit non-transitive federation. MAP-36 sharpens this into a scale question I hadn't considered: if the stated direction is "every marketplace has its own SPIRE runtime" (many trust domains), **one Istio mesh CA cannot issue across multiple trust domains the way SPIRE's federation model can** — my spec's reuse argument may be answering a smaller-scope question than the one actually being asked.

**Action:** this is the one item on this list I'd escalate rather than just patch — re-open Decision #1 in §3 as an explicit question for the chief architect, present both the cost savings (no parallel control plane) and the scale/attestation-strength gap honestly, and get an explicit call rather than treating "reuse Istio" as settled. I flagged this same decision as needing a "quick spike" back when I first proposed it (Phase 3 review) — this finding is exactly the spike's answer, and it says the decision needs real scrutiny, not confirmation.

### 🔴 MAP-15 / T-03 — SpiceDB reuse rests on a capability the deployed schema doesn't have (this is the one I'd fix first)

My spec's §9 (Open Decisions) already flagged SpiceDB schema review as "recommended but not yet scheduled" — I want credit for having raised it, but the review has now actually done that investigation and found something worse than "unverified": the deployed schema (`spicedb-schema.zed`, 1113 lines) is **65 definitions, all identical 7-permission flat aliases, zero traversals, zero computed permissions** — meaning it cannot answer relationship/ownership questions at all, which is the entire justification my spec's Decision #3 (§3) gives for reusing it. Worse: `credentials`, `web3_wallets`, `ledger`, and `authority` are modeled as ordinary grantable resources using the *same* template as `notification` and `widgets` — meaning **a plain ACL grant can hand out `vault_read` on credentials with the broker never in the path.** The review's T-03 trace chains this with header spoofing (T-02) into a complete, no-forgery credential exfiltration path.

**Action, and this one is not optional:** §5.8 must add a hard requirement independent of SpiceDB's schema — Vault policy binds **only** the broker's own SPIFFE identity, so an ACL graph grant literally cannot produce a Vault credential read regardless of what SpiceDB says. Separately, escalate the SpiceDB schema itself as its own workstream ("a schema programme, not a reuse note," in the review's words) — remove `credentials`/`web3_wallets`/`ledger`/`authority` from the generic template and model them with real risk tiering, before treating Decision #3 in my spec as settled.

---

## Findings the spec already handles correctly

Worth stating plainly so the picture isn't all gaps:

- 🟢 **MAP-16** (obligations in the decision) — §5.4's response shape already includes `obligations` with `one_use`, `max_token_seconds`, `redaction_profile`.
- 🟢 **MAP-17** (policy epoch) — §5.4 and §5.5 already specify the monotonic epoch counter and the emergency-revocation mechanism.
- 🟢 **MAP-24** (broker sharding needs separate identities/partitions) — §5.7 already specifies separate `ServiceAccount`, Vault policy, and namespace per shard.
- 🟢 **MAP-30** (sync vs. buffered evidence) — §8's failure-mode table already ties this to the capability's registered `evidence_profile` and Invariant 9.
- 🟢 The finding about STS lifetimes, Capability Registry draft/approval separation, and Vault-policy-bound-to-workload-identity (called out in the review's own "what the map gets right" section) — all match §5.3, §5.4, §5.5, §5.8 as written.

---

## Recommended next step

Given the number of CRIT/HIGH items above that are genuine architecture gaps (not just documentation gaps), I'd recommend treating this as a real revision pass on the implementation spec — not a patch. The two bugs (one-use consumption location, Web3Signer's conditional guarantee) should be fixed regardless of anything else, since they'd cause incorrect behavior even in a correctly-implemented system.

I can:
1. Revise `mobius-security-fabric-implementation-spec.md` directly to close every 🔴/🐛 item above (adds: Resolve service, Entitlement Service, Human Approval Service, header-sanitization spec, artifact attestation, issuer registry, inbound webhook path, non-mesh enforcement SDK, RFC 8693 delegation claims — plus fixes to the two bugs and the SpiceDB/Vault hard-binding requirement).
2. Add corresponding new stories to the JIRA plan for whatever isn't already covered by an existing story (several of these — Resolve, Entitlement, Human Approval — are net-new components with no epic yet).
3. Hold on both until you've had a chance to weigh in on the two escalation items (MAP-07/36's SPIRE-vs-Istio scale question, and MAP-15's SpiceDB schema program) — those are the two where "fix the spec" isn't really the right unit of action; they're decisions that need chief-architect input before I write more spec text that might need to change again.

Which would you like first?
