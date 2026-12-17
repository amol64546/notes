# Mobius Security Fabric — Implementation Specification

**STATUS:** DRAFT FOR IMPLEMENTATION
**DOCUMENT:** Concrete engineering specification (descriptive, not aspirational)
**BASIS:** Mobius Security Fabric Design Specification v1.0 (27 Jul 2026) · Mobius Security Scenario Catalogue (31 Jul 2026, code-validated) · Mobius IAM/JWT Implementation Quality Review (27 Jul 2026) · Uma IAM interim design (30 Jul 2026) · Architecture Map Review Findings (8 Aug 2026, 35 findings + 10 failure traces) · Mobius ACL design README · live IAM and ACL service API inventories (`mobius-iam-service`, `mobius-acl-web` Swagger)

## How this document differs from the source spec

The Security Fabric Design Specification (27 Jul 2026) is deliberately technology-agnostic — it leaves the SPIFFE runtime, the policy engine, the vault product, and the JWT signing algorithm as open implementation choices (its own §26.4). This document closes those choices. Where the source spec says "MAY use X or Y," this document says which one Mobius is actually building and how, and reconciles that with the *actual* existing services (`mobius-iam-service`, the ACL service) rather than assuming a greenfield build. Every normative requirement from the source spec (MUST/SHOULD language) still applies. Normative language here carries the same BCP 14 meaning as in the source spec.

Findings from the 8 Aug architecture review are cited inline as `MAP-XX` (finding ID) and `T-XX` (failure trace ID) wherever a specific design choice below exists specifically to close that finding — this is traceability to an external review, not to an earlier draft of this document.

---

## 1. Purpose & Scope

This specification is the build reference for engineers implementing the epics and stories in `mobius-security-fabric-jira-plan.md`. It defines, per component: the exact interface contracts, data schemas, deployment topology, configuration surface, and failure behavior — precise enough that two engineers implementing the same component independently would produce interoperable results.

**In scope:** every component in §5, the SpiceDB schema migration in §6, and the reconciliation with existing services in §7.
**Out of scope:** UI/UX for any admin console; a mandated cloud KMS provider; the specific Rego/SpiceDB policy *content* beyond the schema shape given in §6 (policy authoring is a separate workstream from this architecture).

**Launch scope vs. fast-follow.** Target: 4 months to launch, given the product is pre-production with a small user base (this removes the need for live-traffic migration caution — no coexistence gateway, no observation windows). Sections marked **fast-follow** below (§5.2.5 artifact attestation, §5.14 entitlement service, §5.7.4 inbound webhooks pending confirmation, §6 Steps 2–5 of the SpiceDB migration) are deferred past launch on stated, specific reasoning — each is either defense-in-depth on top of an already-sufficient primary control, or matters most once real usage/stakes exist. The companion JIRA plan's "Launch scope vs. fast-follow" section is the authoritative, itemized list.

---

## 2. Relationship to Prior Documents

| Document | Role |
|---|---|
| Security Fabric Design Specification v1.0 | Normative source of truth for invariants, threat model, conformance tests (§3, §20, §25 of that document), referenced here by section number. |
| Security Scenario Catalogue | Evidence for exposures closed (`SC-XX`). |
| Architecture Map Review Findings (8 Aug) | Evidence for architecture gaps closed in §5–§6 below, cited as `MAP-XX`/`T-XX`. |
| `acl-readme.md` | Describes the *intended* ACL design (hybrid RBAC+ReBAC, ABAC caveats). Where it conflicts with the direct schema read the review performed, this document treats the schema read as current-state truth and the README as the migration target (§6). |
| IAM/ACL Swagger inventories | Ground truth for the API surface that already exists (§7). |
| `mobius-security-fabric-jira-plan.md` | The work breakdown — every section below maps to one or more epics/stories, cited inline. |
| Excalidraw diagrams (`diagrams/01`–`04`) | Interaction-level visual counterpart to §5. |

---

## 3. Technology & Reuse Decisions

Fixed architectural decisions, each with its rationale — including the two that need explicit chief-architect input before being treated as fully settled (flagged below, not silently resolved).

| Concern | Decision | Rationale |
|---|---|---|
| Workload identity | **Decided: SPIRE Server/Agent infrastructure is built in Phase 1, in parallel with the rest of the fabric — not gated behind it.** Istio's CA (`istiod`) is used as the interim identity issuer so every other component's development proceeds now. | SPIRE closes the gap Istio's CA structurally can't (binary/digest-level attestation, non-Kubernetes workloads, many federated trust domains — MAP-07, MAP-36), but stands it up takes real infra time. Building it in parallel rather than sequentially avoids blocking the STS/PDP/Broker/Vault/Registry build, because all of those consume "a verified SPIFFE ID over mTLS" as an abstraction — they don't care which CA issued it. The one hard constraint that makes the later swap clean: SPIRE's workload-attestation selectors MUST be configured to issue the identical SPIFFE ID string Istio issues today (§5.2.1a). Cutover mechanics are in §5.2.1b. |
| Policy enforcement point | Envoy's native `jwt_authn` filter for cryptographic checks + an `ext_authz` filter calling a purpose-built Breath Validator service for Mobius-specific checks | Envoy's native JWT filter already does signature/algorithm/issuer/audience/expiry correctly. The Mobius-specific checks (tenant/world/capability/one-use/policy-epoch) aren't expressible in Envoy's native filters and need a real service. |
| Relationship-based policy | SpiceDB, **with a mandated schema migration (§6)** | SpiceDB is already deployed, but the deployed schema (confirmed by direct read, 8 Aug) is a flat 65-definition access list with zero traversals and zero caveats, and models `credentials`/`web3_wallets`/`ledger`/`authority` with the same template as `notification`/`widgets` — an active containment bypass (MAP-15/T-03). The migration in §6 is a prerequisite for trusting SpiceDB's answers, not an optional improvement. |
| Attribute/risk-based policy | OPA, net-new, reading existing IAM role assignments as an input | Fills the gap SpiceDB's schema and the existing RBAC role-assignment APIs don't cover; doesn't reimplement role storage that `mobius-iam-service` already has. |
| One-use / replay store | Redis, already in the stack | No reason to introduce a second cache technology for a simple atomic check-and-set. |
| Secrets storage | Vault, already deployed, reconfigured, **with a hard identity-binding requirement independent of ACL/SpiceDB (§5.8)** | Already running; the fix is policy design, not product replacement — and the binding requirement closes the SpiceDB-schema bypass (MAP-15/T-03) even before §6's migration ships. |
| Credential/execution broker topology | Sharded by risk class from day one: LLM/API providers, financial/payment providers, blockchain signing | Given the scale of external connectors implied by the existing agent catalogue, retrofitting sharding after a monolith is live is a much larger change than building it sharded from the start. |
| Blockchain signing | Web3Signer, HSM/KMS-backed, **non-exportability conditional on signature scheme (§5.8, §9)** | Purpose-built for exactly this; Web3Signer's own documentation shows the non-exportable guarantee holds for Eth1-style PKCS#11 signing but not for Eth2/BLS, which loads keys into process memory (MAP-32/T-09). |
| Human IdP | Keycloak, already deployed, reconfigured. `mobius-iam-service`'s own `/v2.0/login` **and** `/v3.0/login` are both retired | Both endpoints (confirmed via Swagger) accept `userName`/`password`/`productId`/`provider`/`platformId` — v3.0 is "enhanced... with improved validation," not a protocol change. Neither is a fix. |
| MFA | Reuse the existing `mobius-iam-service` 2FA Controller (TOTP); existing users re-enroll directly in Keycloak (not a credential-migration pipeline), then the standalone controller is retired | An existing TOTP enrollment/validation flow already exists (`POST /v1.0/2fa/submit`, `/v1.0/2fa/reset-mfa-disable`); given the current small user base, a one-time re-enrollment is cheaper than building Admin-API secret-migration tooling (§5.1). |
| Human-approval workflow | Extend the ACL service's existing accessibility-request API (`/v1/accessibility/requests`, `/respond`) rather than build a new approval system | An owner-approves-access-request workflow already exists in `mobius-acl-web`; the new work is an `EXECUTION_APPROVAL` request type and intent-hash binding, not the approve/reject mechanics. |

---

## 4. Deployment Topology

### 4.1 Trust domains

Per source spec §4.3 (MUST): production and non-production use separate Istio trust domains and root CAs.

```
spiffe://prod.mobius.internal
spiffe://nonprod.mobius.internal
```

Any sovereign/customer-isolated deployment gets its own trust domain (`spiffe://customer-<id>.mobius.internal`) rather than sharing the multi-tenant production domain. **If per-marketplace trust-domain isolation turns out to be a real requirement (§3, §9), this section needs to grow to one trust domain per marketplace, federated per source spec §6.5 — that is the open scoping question this document does not resolve.**

### 4.2 Namespace / service grouping

Kubernetes namespace boundaries are the primary blast-radius control — each maps to a distinct Istio identity, a distinct Vault policy binding, and a distinct `NetworkPolicy`.

| Namespace | Contains | Why isolated |
|---|---|---|
| `mobius-idp` | Keycloak, the BFF | Human-identity trust boundary; separate from everything else. |
| `mobius-resolve` | Resolve service (§5.0) | Owns authoritative tenant/world/human-actor/resource resolution — a distinct, high-trust lookup boundary the PDP and STS both depend on. |
| `mobius-control` | Capability Registry, PDP orchestrator, OPA sidecar/service, Mobius STS, Entitlement Service | The "decide" layer — highest call volume, needs independent scaling from everything else. |
| `mobius-replay` | Redis (dedicated instance or logical DB, not shared with unrelated caching use) | One-use token state is security-critical; must not share failure domain with general-purpose caching. |
| `mobius-secrets` | Vault (if self-hosted), Credential Provisioning Controller | Secrets-plane trust boundary. |
| `mobius-broker-llm` | Broker shard: external LLM/API providers | Isolated blast radius per §3's sharding decision. |
| `mobius-broker-financial` | Broker shard: financial/payment providers | Same. |
| `mobius-broker-chain` | Broker shard: blockchain signing | Same. |
| `mobius-signing` | Web3Signer, KMS/HSM adapter | Highest-value key material; smallest possible namespace membership. |
| `mobius-assets` | Non-API asset adapters (DB proxy, object-store broker, repo-access broker, model/GPU gateway, Kafka consumer adapters) | Grouped because they share the "attest→authorize→adapter→evidence" pattern, but each still gets its own `ServiceAccount` and SPIFFE ID. |
| `mobius-approval` | Human Approval Service (§5.13) | Human-facing, step-up-authenticated boundary, distinct from the machine-to-machine control plane. |
| `mobius-evidence` | Chitra (pending story 0.5) | Audit trust boundary — write-heavy, append-only, different backup/retention posture than everything else. |
| `acl-system` (existing) | `mobius-acl-layer`, `mobius-acl-web` | Existing service, retained under current operational ownership through the coexistence period (§7.3) — not torn down, migrated in place. |
| `iam-system` (existing) | `mobius-iam-service` | Same — retained, with specific endpoints retired per §3/§7.1 as Keycloak migration completes. |

Every new namespace above MUST have `PeerAuthentication` set to `STRICT` (closes SC-E3) and a default-deny `NetworkPolicy` with explicit allow rules only to the namespaces it legitimately talks to per §5's interaction contracts.

### 4.3 Availability targets

| Component | Minimum replicas (prod) | Notes |
|---|---|---|
| Resolve service | 3 | Stateless, hot path — every breath-authority request calls it first. |
| Mobius STS | 3 | Stateless; horizontal scale on request rate, not just failover. |
| PDP orchestrator | 3 | Same. |
| OPA | 3 (sidecar-per-STS-replica or standalone HA cluster) | Prefer sidecar-per-caller to avoid a network hop on the hot path. |
| Entitlement Service | 3 | Hot path — called on every metered-capability decision. |
| SpiceDB | Per SpiceDB's own HA guidance (already running) | Not newly introduced by this spec. |
| Redis (replay store) | HA pair minimum (primary + replica), Sentinel or cluster mode | A replay-store outage that fails open defeats the entire one-use guarantee — see §11. |
| Broker (each shard) | 2 minimum per shard | Shards scale independently of each other. |
| Human Approval Service | 2 | Lower QPS than the machine-to-machine control plane — only high-risk operations route through it. |
| Web3Signer | 2, active-active behind the HSM/KMS's own HA | Signing must not become a single point of failure for on-chain operations. |
| Istio control plane (`istiod`) | Per Istio's own multi-replica guidance | Verify existing HA posture as part of story 2.1. |
| SPIRE Server tier | 3, with HA-backed datastore (Postgres) | Root-of-trust service — treat with the same rigor as a certificate authority, because that's what it is. |
| SPIRE Agent | One per eligible node (DaemonSet) | Node-local attestation; not independently scaled beyond node count. |

---

## 5. Component Implementation Specifications

### 5.0 Resolve Service

Source spec §8.1 step 2 requires tenant, world, human actor, capability version, resource, and connection references to be resolved "from authoritative systems" — as distinct from being read off a request body or a token claim. Without an explicit owner for this step, nothing stops the same defect that exists in the current system (a caller-supplied `platformId` becoming a trusted `world_id` with no authoritative check) from being silently reproduced in the new one (MAP-13/T-07).

**API:**
```
POST /security/v1/resolve
{
  "workload_spiffe_id": "...",
  "raw_context": {"platform_id": "...", "product_id": "...", "requester_type": "..."}
}
->
{
  "tenant_id": "tn_...", "world_id": "wd_...",
  "jurisdiction": "EU" | "US" | ...,
  "resolution_source": "tenant_realm_directory@v14"
}
```
This service owns the lookup tables that today are scattered (`tenant_realm`, `user_realm_directory`, the `platformId → world_id` mapping) and is the **only** component permitted to produce an authoritative `tenant_id`/`world_id` pair. `raw_context` fields are explicitly untrusted hints, per source spec Invariant 6 — the PDP orchestrator (§5.4) calls Resolve first and evaluates policy only against Resolve's output, never against `raw_context` directly. (Directly closes SC-A4 — a caller-supplied identifier can no longer become a trusted claim, because nothing downstream of Resolve accepts one.)

**Corrected during Epic 3's grilling pass (2026-08-13):** an earlier draft of this response also carried `human_actor` and `capability_version`/`resource`. Both were removed as out of scope for this service — `human_actor` is already owned end-to-end by the STS (§5.5), sourced directly from the BFF's `initiating_human` request field, and this service's request has no input to derive it from independently; `capability_version`/`resource` require a `capability_id` this service's request never carries, so resolving them is the calling workload's/PDP's job (§5.4), not this service's.

**Data access:** these lookup tables live in MongoDB, owned by `mobius-iam-service` (per the Uma design), not in Keycloak and not in a database Resolve owns itself. Resolve reads them via an internal API on `mobius-iam-service` (not a direct database connection), and maintains a local cache invalidated by Kafka events on `iam.realm.*`/`tenant.*` topics — a synchronous call per request would put `mobius-iam-service` on the hot path of every breath-authority request, and a direct DB read would couple Resolve to `mobius-iam-service`'s internal schema. This duplicates, in principle, the Postgres-based issuer registry in §5.3.1; reconciling the two into one source of truth for realm/tenant/issuer metadata is a reasonable fast-follow simplification once both are running, not a launch blocker.

**Jurisdiction field:** carried as a resolved attribute — beyond what the source spec strictly requires, but load-bearing for the SpiceDB caveat work in §6. Resolve doesn't make legal judgments; it makes the jurisdiction fact available to OPA and to SpiceDB's caveats, which apply whatever cross-border rule policy defines.

---

### 5.1 Human Identity Provider (Keycloak + existing `mobius-iam-service`)

**Realm topology:**
- `master` — Keycloak administration only. No tenant-facing or product clients. **One explicit, narrow exception:** a realm-provisioning service account lives here, because Keycloak's realm-creation and cross-realm management roles only exist on `master`-resident `<realm-name>-realm` clients — this is a structural property of Keycloak itself, not a design choice we could avoid. Scope this account to `create-realm`/`manage-realm` on the realms it provisions, nothing broader. CI-enforced: no *other* client type may be added here.
- `platform` — cross-tenant machine clients not tied to any single tenant (e.g. a Client Credentials service account calling Mobius's own STS), platform admin human accounts, break-glass identities. Does **not** hold tenant product clients, and has **no OIDC trust/federation relationship with tenant realms** — realms in this topology are isolated from each other, never federated.
- `t-<tenantId>` — one per tenant and per agent-tenant, created automatically when a `Tenant` or `AgentTenant` entity is created upstream. **Tenant product clients are registered inside each tenant's own realm**, per the Uma design ("products are created as clients inside the tenant's realm") — not centralized in `platform` or anywhere else.

**Client configuration per realm (production):**
```
standardFlowEnabled: true
directAccessGrantsEnabled: false      # kills ROPC
implicitFlowEnabled: false
serviceAccountsEnabled: false          # true only for genuine machine clients
pkceCodeChallengeMethod: S256
redirectUris: [exact URIs only — no wildcards]
```

**Interactive flows implemented:**
| Client type | Flow | Endpoint sequence |
|---|---|---|
| Browser (via BFF) | Authorization Code + PKCE | `GET /realms/{realm}/protocol/openid-connect/auth` → BFF exchanges code server-side |
| Native CLI with browser | Authorization Code + PKCE, loopback redirect | Same, `redirect_uri=http://127.0.0.1:{ephemeral_port}/callback` |
| Constrained CLI | Device Authorization Grant | `POST /v1/oauth/device/authorize` → poll `/v1/oauth/device/token` |
| Machine-to-Mobius-STS client | Client Credentials + `private_key_jwt` (or mTLS client auth where supported) | `POST /realms/platform/protocol/openid-connect/token` |

**Session/token policy (Keycloak realm settings):**
- Access token lifespan: 5–15 minutes.
- Refresh token: rotation enabled, reuse detection enabled.
- Max session idle: per-realm policy, default 8h; break-glass identities: 15 min.
- Required action `acr=mfa` enforced on every realm-admin write operation.
- OIDC discovery (`/.well-known/openid-configuration`) fetched at startup and the resolved issuer pinned against config — not hardcoded/string-built endpoint URLs.

**BFF contract** (new component, sits in front of Keycloak for browser clients):
```
GET  /bff/login              -> 302 redirect to Keycloak auth endpoint (state+nonce+PKCE set)
GET  /bff/callback           -> validates state/nonce/PKCE, exchanges code, sets HttpOnly session cookie
POST /bff/logout             -> Keycloak back-channel logout + clears session cookie
GET  /bff/session            -> returns non-sensitive session metadata to the SPA (never the token)
```
The BFF is the only component that ever holds the human's access/refresh token. Downstream services never see it — they see a Mobius breath JWT (§5.5), obtained via the BFF calling the STS on the user's behalf, and the BFF forwards the human's `(iss, sub)` plus authentication assurance into that call as the initiating-human context (§5.5).

**Retirement of the existing custom login surface.** `mobius-iam-service`'s Swagger confirms both `POST /v2.0/login` and `POST /v3.0/login` accept `userName`/`password`/`productId`/`provider`/`platformId` — v3.0 is described as "enhanced... with improved validation," not a protocol change, so both are retired in favor of direct browser/CLI-to-Keycloak Authorization Code + PKCE above. `POST /v1.0/login/refresh-token` and `/v1.0/refresh-token/login` are likewise retired in favor of Keycloak-native refresh with rotation and reuse detection. **This retirement MUST delete `KCLoginServiceImpl` in full, not just stop routing to it** — the class itself mutates the user record with a caller-supplied value that a protocol mapper later emits as a trusted claim (SC-A5); leaving the class present but unreferenced would still be a live landmine for the next person who wires a new endpoint to it.

**Session revocation on deactivation/suspension (closes SC-K5).** Deactivating a user or suspending a tenant MUST synchronously call Keycloak's own session-revocation endpoint (`POST /admin/realms/{realm}/users/{id}/logout`, or the realm-wide equivalent for a tenant suspension) as part of the same transaction — not as a best-effort side effect. Today, no such call exists, so a deactivated user's already-issued session/tokens remain valid until natural expiry. This closes the human-session half of revocation; the machine/breath-token half is already closed by the policy-epoch mechanism (§5.4).

**Realm configuration as code, with drift detection (closes SC-L7).** No realm definition exists in version control today, so a backup restore or an undocumented console change can silently reintroduce a retired identity or a stale policy setting, with no review and no way to detect it. Realm configuration (clients, flows, session policy, required actions) MUST be managed as versioned config — exported via Keycloak's own export tooling or a Terraform/GitOps provider — with a scheduled job that diffs live realm state against the versioned source of truth and alerts on drift, rather than trusting that console changes are rare enough not to need this.

**MFA: direct re-enrollment, not a migration pipeline.** `mobius-iam-service` already has a working 2FA flow (`POST /v1.0/2fa/submit` for TOTP device enrollment, `POST /v1.0/2fa/reset-mfa-disable`). Given the product's current small user base, this ships as a one-time re-enrollment communicated to existing users rather than an Admin-API secret-migration job — building migration tooling to avoid a low-cost re-enrollment isn't worth the engineering time at current scale. The standalone 2FA Controller is retired once Keycloak-native MFA is confirmed working, not kept running as a long-lived bridge. (If the user base grows substantially before this ships, revisit toward a real migration job — the cost/benefit flips.)

**Existing role-assignment APIs feed OPA; they aren't replaced by it.** `mobius-iam-service`'s Role Controller (`POST /v2.0/roles/custom`, `/v2.0/roles/platform/custom`, `/v2.0/users/assign-custom-role`, and the revoke/platform variants of each) is the existing RBAC layer the ACL README describes as "the global view." §5.4's OPA integration reads these role assignments as a policy input — via a lookup, or via role claims already embedded in the human's OIDC token — rather than re-implementing role storage.

**Decided:** `POST /v1.0/emails/sign-up`, `/otp-verify`, `/login-otp` (the existing passwordless email-OTP path) are retired in favor of Keycloak-native email/OTP — the small current user base makes a custom-authenticator-SPI bridge not worth building. Removal folds into the login-facade retirement work.

---

### 5.2 Workload Identity & Mesh Enforcement (Istio)

#### 5.2.1 Istio CA / SVID issuance

No new control plane. `istiod` issues each workload's identity from its `ServiceAccount` + namespace:
```
spiffe://prod.mobius.internal/ns/<namespace>/sa/<service-account>
```
`PeerAuthentication` STRICT is applied per-namespace. Certificate lifetime follows Istio's default rotation (workload certs typically rotate on the order of hours; no application-level action required).

**Shared-process limitation (source spec §5.5):** if two logical agents ever share one pod/container, they get *one* SPIFFE identity between them. The registration reconciler (§5.2.2 in the source spec's terms — implemented here via the Capability Registry's `approved_workloads` list) treats this as a hard constraint on deployment topology: security-distinct agents MUST run in separate pods, not "separate processes in one pod."

**What this decision does not give Mobius, stated plainly:** Istio's identity is bound to a deployment slot (the ServiceAccount) — any pod that can run under an approved ServiceAccount inherits its identity, regardless of what binary is actually running. SPIRE's workload selectors can additionally bind identity to a specific binary/digest. §5.2.5 (artifact attestation) is the compensating control for this gap in the interim, and remains valuable even after SPIRE lands.

#### 5.2.1a SPIRE infrastructure build (parallel workstream)

Built alongside everything else in §5, not gated behind it and not gating it. Required components:

- **HA SPIRE Server tier** (≥3 replicas) with a protected datastore (Postgres) — a root-of-trust service, operated with the same rigor as a certificate authority.
- **SPIRE Agent** as a per-node DaemonSet, communicating with workloads over the local SPIFFE Workload API socket.
- **Node attestation plugin** appropriate to the infrastructure — `k8s_psat` for in-cluster nodes; a cloud-specific plugin (AWS IID, GCP IIT) or equivalent if bare-metal/VM workloads are in scope for this phase.
- **Workload attestation selectors — the hard constraint.** Each registration entry MUST be authored so that the resulting SPIFFE ID is byte-identical to the one Istio issues today for the same workload: `spiffe://prod.mobius.internal/ns/<namespace>/sa/<service-account>`. This is what makes the cutover in §5.2.1b a non-event for every downstream consumer of that string. The registration reconciler (story 2.4) is extended to also emit SPIRE registration entries from the same source of truth it already uses for Istio/Capability Registry consistency, so the two systems can never drift apart during the parallel-build period.
- **Trust-bundle and signing-key management**, HSM/KMS-protected per source spec §6.6.
- **Federation and additional trust domains**, if per-marketplace isolation or non-Kubernetes workload support is in scope for this phase rather than a later one — this is where that work is actually done; it is additive (new trust domains) rather than a change to the existing single mesh domain.

#### 5.2.1b Cutover from Istio-issued to SPIRE-issued identity

This is an infrastructure/config change, not an application-level rework, provided §5.2.1a's ID-format constraint held.

1. **Choose the integration pattern**: either (a) point each Envoy sidecar's SDS configuration directly at the local SPIRE Agent's Workload API socket instead of `istiod`'s managed provisioning, or (b) configure SPIRE as Istio's upstream/external CA so `istiod` continues to orchestrate cert lifecycle but signs against SPIRE's intermediate. Either preserves every existing `PeerAuthentication`/`AuthorizationPolicy` untouched, since those operate on the SPIFFE ID, not on which CA issued the cert.
2. **Dual-trust overlap**: every verifier (sidecars, Vault's `auth/cert` trust bundle, the Breath Validator's trust config) adds SPIRE's root/intermediate to its trusted bundle *before* any workload actually cuts over — mirroring the planned-overlap pattern already specified for JWKS key rotation (source spec §21.4).
3. **Verify identity stability**: an automated test comparing, for a sample of workloads, the SPIFFE ID string issued by SPIRE against the one previously issued by Istio for that same workload — confirming byte-for-byte equality before proceeding.
4. **Roll out gradually, per namespace**, not as a single flip — monitor mTLS handshake failure rates, keep the Istio-CA path available as an immediate rollback until confidence is established.
5. **Retire the interim Istio-CA trust root** only after the full mesh has cut over and an observation window (mirroring the legacy-token-retirement pattern in Epic 8) shows zero handshake failures attributable to the change.

#### 5.2.2 EnvoyFilter PEP architecture

This is a two-filter chain per protected service, not a single custom filter:

**Filter 1 — `RequestAuthentication` (Istio CRD, wraps Envoy's native `jwt_authn`):**
```yaml
apiVersion: security.istio.io/v1
kind: RequestAuthentication
metadata:
  name: breath-jwt
  namespace: mobius-control
spec:
  jwtRules:
    - issuer: "https://security.mobius.internal/sts"
      jwksUri: "https://security.mobius.internal/sts/.well-known/jwks.json"
      audiences: ["mobius:execution-broker"]     # exact audience per PEP, not wildcarded
      forwardOriginalToken: true
```
This handles signature verification, algorithm allow-list, issuer match, audience match, and `exp`/`nbf`/`iat` validation. A companion `AuthorizationPolicy` MUST require `requestPrincipals` (i.e., a validated JWT MUST be present) with a default-deny fallback — an unauthenticated request that presents no token at all is rejected by the mesh, not merely left unvalidated:
```yaml
apiVersion: security.istio.io/v1
kind: AuthorizationPolicy
metadata: {name: require-breath-jwt, namespace: mobius-control}
spec:
  action: ALLOW
  rules:
    - from: [{source: {requestPrincipals: ["https://security.mobius.internal/sts/*"]}}]
# no rule matches an unauthenticated request → implicit deny, since AuthorizationPolicy
# defaults to deny-all once any ALLOW policy exists in the namespace
```

**Filter 2 — `ext_authz` calling the Breath Validator service:**
```yaml
apiVersion: networking.istio.io/v1alpha3
kind: EnvoyFilter
metadata:
  name: breath-validator-ext-authz
spec:
  configPatches:
    - applyTo: HTTP_FILTER
      match: {context: SIDECAR_INBOUND}
      patch:
        operation: INSERT_BEFORE
        value:
          name: envoy.filters.http.ext_authz
          typed_config:
            "@type": type.googleapis.com/envoy.extensions.filters.http.ext_authz.v3.ExtAuthz
            grpc_service:
              envoy_grpc: {cluster_name: outbound|9000||breath-validator.mobius-control.svc.cluster.local}
            failure_mode_allow: false   # fail closed — see §11
```
The **Breath Validator** is a small gRPC service (implements Envoy's `CheckRequest`/`CheckResponse` external authorization protocol) that receives the already-JWT-verified claims (forwarded by Filter 1) plus the mTLS peer identity (from the `x-forwarded-client-cert` header Istio injects) and performs the remainder of the source spec's §8.6 checklist:

| Check | Data source | Consumes replay state? |
|---|---|---|
| Workload subject == mTLS peer identity | Compare JWT `sub` to XFCC-derived SPIFFE URI | No |
| Tenant/world match | JWT claims vs. a fresh Resolve (§5.0) call | No |
| Capability/action/resource match | JWT claims vs. the Capability Registry (§5.3) — resolved once, at mint time, not by Resolve | No |
| `policy_epoch` freshness | JWT claim vs. current minimum-accepted epoch (§5.4) | No |
| `intent_hash` match | JWT claim vs. recomputed hash of canonicalized request | No |
| Delegation depth / chain (`act` claim, §5.5) | JWT claims | No |
| One-use / replay | `EXISTS jti:{jti}` in Redis (§5.6) — **existence check only** | **No** |

The one-use check here is deliberately a *peek*, never a delete. The mesh layer rejects fast if the key is already gone (good UX, avoids a wasted round-trip for an obviously-replayed token) — but **the only component that atomically deletes the key is the broker (§5.7.1)**, because only the component that actually executes the action knows the action was executed. If both this mesh-layer check and the broker independently deleted the same key, whichever ran first would cause the other to see a false replay and reject a legitimate first-time request — so the split above (mesh peeks, broker consumes) is a hard design constraint, not a stylistic choice, and MUST be preserved by anyone touching this code later.

Independently-testable acceptance criteria for this filter chain (each is a distinct rejection path inside the Breath Validator, unit-testable without a live mesh): a token valid for Broker A is rejected by Broker B; a token for Tenant A/World A cannot access Tenant B/World B; a token for one capability/action/resource/connection cannot be substituted for another; a changed intent hash requires fresh authorization; a one-use token is rejected on a second or concurrent attempt (enforced at the broker, per above); authority is rejected after max age, policy-epoch revocation, capability disablement, or connection suspension; delegated authority cannot exceed its parent or the maximum delegation depth; "signature valid" alone, without the complete claim/context checklist, does not pass.

#### 5.2.3 Istio Egress Gateway

```yaml
apiVersion: networking.istio.io/v1alpha3
kind: ServiceEntry
metadata: {name: approved-provider-openai}
spec:
  hosts: ["api.openai.com"]
  ports: [{number: 443, name: https, protocol: TLS}]
  resolution: DNS
  location: MESH_EXTERNAL
```
One `ServiceEntry` per approved external destination — no wildcard entries. DNS re-resolution is forced on every connection (`STRICT_DNS` resolution mode with a short TTL, not cached indefinitely) to close the DNS-rebinding path. Agent-namespace `Sidecar` resources set `outboundTrafficPolicy.mode: REGISTRY_ONLY` so anything not explicitly listed is refused at the sidecar, not merely logged.

#### 5.2.4 Identity-header sanitization

**Root cause being fixed:** `acl-lib`'s `TenantIdExtractor` currently reads `tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId` from HTTP headers keyed off a `requesterType` header (confirmed live values per the ACL Swagger: `TENANT`, `TENANT_USER`, `CONSUMER`, `AGENT_TENANT`, `AGENT_USER`) with zero verification against the caller's token, across all 88 files of `mobius-acl-layer`. Today's mitigation strips only `tenantId`, only at the ingress gateway — `tenantUserId` (the specific header `requesterType: TENANT_USER` selects) passes through untouched, and any in-mesh workload can set all six headers on an east-west call since the existing filter is `context: GATEWAY` only (MAP-08, T-02).

**This is compounded by a tracked platform vulnerability class, not just an application bug.** Istio/Envoy's default is to trust private-IP sources as internal and not sanitize their headers (`ISTIO-SECURITY-2021-008`, `ISTIO-SECURITY-2024-006`; open issue `istio/istio#53402` argues Envoy should untrust all IPs by default under a zero-trust model). Fixing the application-level header trust without also fixing the platform-level default leaves the same failure mode reachable through a different door (MAP-31).

**Required controls, all mandatory:**
1. **Platform level:** configure Istio's trusted-proxy settings (`numTrustedProxies` / Envoy's `xff_num_trusted_hops` and `internal_address_config`) so that no IP range is trusted as internal by default.
2. **Header-stripping level:** an `EnvoyFilter` strips all six identity headers (`tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId`, `requesterType`, `platformId`) on every inbound path — ingress *and* every sidecar's inbound listener (`SIDECAR_INBOUND`, not just `GATEWAY`) — before request routing.
3. **Application level:** the sidecar (or the Breath Validator) projects *verified* claims (from the breath JWT, resolved via §5.0) into a header namespace application code can read but the outside world cannot set (e.g. `x-mobius-verified-tenant-id`, injected only by the trusted internal hop). `acl-layer`'s `TenantIdExtractor` is **deleted**, not bypassed — no remaining code path should read the original six headers.

#### 5.2.5 Artifact attestation — fast-follow

The compensating control for §5.2.1's deployment-slot-vs-code gap (MAP-11/T-06): admission-time enforcement that the running image's digest matches a signed, reviewed provenance record before the pod is scheduled — a Kubernetes admission webhook (or a policy engine like Kyverno/OPA Gatekeeper, reusing the OPA investment from §5.4) verifying image signatures against a trusted signer and pinning digests, rejecting unsigned or unreviewed images outright. Cheap relative to everything else in this document, and useful regardless of which CA (Istio or SPIRE, before or after cutover) issued the workload's identity. **Deferred to fast-follow, not launch scope**: this defends against a supply-chain/insider-threat scenario (a compromised CI pipeline deploying a different binary under an already-approved ServiceAccount), which is real but lower-urgency than the live, confirmed exposures the rest of §5.2 closes.

#### 5.2.6 Non-mesh enforcement path

If the PEP is purely an `EnvoyFilter`, anything without an Envoy sidecar has no enforcement point: Kafka consumers, Kubernetes `Job`s (which have real, well-documented friction with Istio sidecar injection — the sidecar container doesn't exit when the Job's main container completes), cron, CI runners (MAP-12/MAP-27, T-05/T-10).

**Control:** a lightweight client SDK (matching the ACL/IAM services' existing stack) wrapping direct gRPC calls to the Breath Validator's `Check` API — the same logic the `ext_authz` filter calls, exposed as a library any workload can call regardless of whether it's behind a sidecar. Non-mesh workloads authenticate to the Breath Validator using a workload-specific credential appropriate to their environment (e.g. a Kubernetes projected service-account token for in-cluster non-sidecar workloads) rather than mTLS-via-sidecar.

**Open item requiring one file read, not a design decision (T-10):** the ACL flow includes a Kafka fallback (`node-relation-v2` topic, consumed by `NodeRelationCreationV2Consumer.java`) for permission-graph writes that fail the synchronous API path. Whether that consumer re-authorizes the write or trusts the queued message is unverified — see §9. If it trusts the message, it's a second, currently-unenforced write path into the exact permission graph §6 is trying to make trustworthy, and needs its own gate via this same SDK.

---

### 5.3 Capability Registry

**Storage:** Postgres. **State machine:** `draft → pending_approval → active → deprecated → revoked`.

**Schema:**
```sql
CREATE TABLE capabilities (
  capability_id       TEXT NOT NULL,
  version              TEXT NOT NULL,
  owner                TEXT NOT NULL,
  semantics_ref        TEXT,
  actions              TEXT[] NOT NULL,
  resource_types       TEXT[] NOT NULL,
  side_effect          TEXT NOT NULL,
  approved_workloads   JSONB NOT NULL,   -- [{spiffe_id, artifact_policy}]
  connection_classes    TEXT[],
  data_classes         TEXT[],
  policy_package       TEXT,
  evidence_profile     TEXT,
  state                TEXT NOT NULL DEFAULT 'draft',
  created_by           TEXT NOT NULL,
  approved_by          TEXT,
  created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
  approved_at          TIMESTAMPTZ,
  PRIMARY KEY (capability_id, version)
);
```

**API:**
```
POST /security/v1/capabilities                    # creates a draft; caller identity recorded as created_by
POST /security/v1/capabilities/{id}/{v}/submit     # draft -> pending_approval; caller must be created_by
POST /security/v1/capabilities/{id}/{v}/approve    # pending_approval -> active; requires a distinct approver identity — see enforcement rule
POST /security/v1/capabilities/{id}/{v}/deprecate  # active -> deprecated; ordinary retirement
POST /security/v1/capabilities/{id}/{v}/revoke     # active or deprecated -> revoked; emergency path
GET  /security/v1/capabilities/{id}/{v}            # read, used by PDP and Breath Validator
GET  /security/v1/capabilities/{id}/{v}/status
```
**Enforcement rule:** the `/approve` endpoint MUST reject a request where the calling identity equals `created_by`. This one-line, load-bearing check is what stops a compromised workload from self-escalating its own capability into `active` state. `/submit`, `/deprecate`, and `/revoke` carry no such restriction. (Endpoint set completed during Epic 3's grilling pass, 2026-08-13 — the original draft only had `/approve`, leaving two of the four state-machine transitions with no API path at all.)

#### 5.3.1 Issuer registry

Per-tenant Keycloak realms (§5.1) mean many issuers. Source spec §23.4's retirement gate requires "no unknown production issuer... remain" — this table is what makes that statement checkable (MAP-05):
```sql
CREATE TABLE issuers (
  issuer_url TEXT PRIMARY KEY,
  realm TEXT NOT NULL,
  tenant_id TEXT,
  state TEXT NOT NULL DEFAULT 'pending',  -- pending -> active -> retired
  activated_at TIMESTAMPTZ,
  retired_at TIMESTAMPTZ
);
```
API surface, mirroring the Capability Registry's own explicit-endpoint pattern above rather than leaving the state machine as unmanaged prose: `POST /security/v1/issuers` (realm provisioning writes a `pending` row — the only caller), `POST /security/v1/issuers/{issuer_url}/activate` (admin-only, `pending → active`), `POST /security/v1/issuers/{issuer_url}/retire` (admin-only, `active → retired`), `GET /security/v1/issuers/{issuer_url}`.

The Breath Validator and STS check the token's `iss` against this registry's `active` entries, not merely against a single hardcoded expected issuer.

**Flagged as unresolved during Epic 3's grilling pass (2026-08-13), not decided here:** the breath JWT (§5.5) has a single, exact, always-the-same Mobius STS `iss` claim — checking that one value against this many-row registry is a permanent no-op. The more plausible reading is that the STS and Breath Validator should instead check the `initiating_human`'s nested `act` claim's issuer (the per-tenant Keycloak realm that authenticated that human) against this registry — but §5.5 doesn't currently describe that check. Do not build either side of this check until resolved with whoever owns the per-tenant-realm design (also tracked in §9's open-decisions list).

---

### 5.4 Policy Decision Point (SpiceDB + OPA; Entitlement as a pluggable no-op until §5.14 ships)

```
POST /security/v1/policy/decide
{
  "resolved_context": {"tenant_id": "...", "world_id": "...", "jurisdiction": "...", ...},  # from Resolve (§5.0)
  "workload_spiffe_id": "...",
  "actor": {"iss": "...", "sub": "..."},
  "capability_id": "...", "capability_version": "...",
  "action": "...", "resource": "...", "connection_id": "...",
  "delegation_chain": [{"act": {"sub": "..."}}],   # RFC 8693 nested act claims, see §5.5
  "risk_context": {...}
}
```
- **SpiceDB call:** `CheckPermission` on the relevant relation. `credentials`/`web3_wallets`/`ledger`/`authority` are excluded from SpiceDB's decidable resource set entirely, by construction (§6 Step 1, launch scope) — they are never resolvable via a SpiceDB check, regardless of whether §6's later steps (real traversal-based permissions, caveats — fast-follow) have landed yet.
- **OPA call:** `POST /v1/data/mobius/authz/v1/decision`, evaluating tenant/world/risk/jurisdiction rules and reading existing IAM role assignments (§5.1) as an input rather than reimplementing RBAC storage. Rego package convention:
  ```rego
  package mobius.authz.v1

  default allow = false

  allow {
    input.resolved_context.tenant_id == data.tenant_registry[input.workload_spiffe_id].tenant_id
    input.action in data.capability_actions[input.capability_id]
    not risk_denied
  }
  ```
- **Entitlement call:** `POST /security/v1/entitlement/check-and-reserve` — **built as an interface with a default no-op implementation (`allowed: true` unconditionally) at launch.** The real Entitlement Service (§5.14) is fast-follow; the orchestrator calls the interface either way, so swapping in the real implementation later requires no PDP code change, only a configuration/implementation swap.
- **Combination rule:** deny-overrides across all three. Any of SpiceDB, OPA, or Entitlement unreachable or timing out (budget: 50ms combined, configurable) → `deny` (fail-closed, source spec §15.5).

**Response shape:**
```json
{
  "decision_id": "dec_...",
  "effect": "allow",
  "matched_policy": ["opa/mobius/authz/v1", "spicedb/resource-access-v3"],
  "permissions": ["provider.invoke"],
  "obligations": {"one_use": true, "max_token_seconds": 60, "require_human_approval": false, "redaction_profile": "restricted-v3"},
  "resolved": {"tenant_id": "...", "world_id": "...", "resource": "..."}
}
```
Deny is the default. A policy error, timeout, stale policy bundle, unknown capability, or unresolved context MUST deny consequential execution.

**Policy epoch:** the PDP orchestrator maintains a monotonic `policy_epoch` counter (persisted in Postgres alongside the Capability Registry, incremented via a dedicated admin-only endpoint `POST /security/v1/policy/epoch/increment`). This is the emergency-revocation lever — the Breath Validator rejects any token whose `policy_epoch` claim is below the current stored minimum, without waiting for token expiry.

---

### 5.5 Mobius Security Token Service (STS)

**Endpoint:**
```
POST /security/v1/breath-authority
mTLS: required (caller's SPIFFE identity read from the verified client cert — never from the request body)
```

**Claims:**
| Claim | Requirement |
|---|---|
| `iss` | Exact Mobius STS issuer |
| `sub` | Authenticated workload SPIFFE ID |
| `aud` | Exact PEP or execution broker audience |
| `iat`, `nbf`, `exp` | Issuance, not-before, expiration |
| `jti` | Unique token identifier |
| `breath_id` | Unique metabolic-breath correlation ID |
| `tenant_id`, `world_id` | Server-resolved, from Resolve (§5.0) — never caller-supplied |
| `capability_id`, `capability_version` | Approved capability |
| `action`, `resource` | Canonical allowed operation and resource identifier |
| `decision_id`, `policy_epoch` | From the PDP decision (§5.4) |
| `intent_hash` | Hash of the canonicalized approved intent — see below for producer |
| `permissions` | Narrow permission set |
| `cnf` | Sender/holder binding — **required** for 30–60s one-use/high-risk tier tokens (mTLS-bound, using the caller's own SPIFFE cert per RFC 8705); extending this requirement to the default/ordinary tiers (closing SC-C1 completely, rather than only mitigating it via short lifetime) is fast-follow |
| `act` | **Nested actor claim (RFC 8693)** — see below |

**Signing:** ES256 (or another approved asymmetric algorithm), key material in KMS/HSM (§5.8), `kid` rotated per source spec §21.4. JWKS published at `GET /security/v1/.well-known/jwks.json`, cached by PEPs with a max-age respecting planned key overlap.

**Lifetime policy:**
| Tier | Lifetime |
|---|---|
| Default | 2 minutes |
| Maximum ordinary | 10 minutes |
| High-risk | 30–60 seconds, `one_use: true` |
| Clock skew allowance | ≤30 seconds |

**Claim resolution discipline — the highest-risk part of this component to get wrong:** every claim above MUST be populated from a server-side lookup, never copied from a request field. The STS's request-handling code should have exactly one function that resolves `(tenant_id, world_id)` — by calling Resolve (§5.0) — and every other code path calls that function. A developer taking a shortcut and copying a caller-supplied field into a claim instead of resolving it server-side is exactly the SC-A4/SC-D1 bug class reproducing itself in the new system, and is what the "fuzz the request body" test in the JIRA plan's acceptance criteria is checking for.

**Initiating-human claim (MAP-06/T-04).** The breath-authority request gains an optional field, populated by the BFF (§5.1) when the action is human-delegated:
```json
{ "initiating_human": {"iss": "...", "sub": "...", "auth_time": "...", "acr": "mfa"} }
```
The STS carries this as the outermost `act` claim (RFC 8693) — never conflated with `sub`, which stays the workload's own SPIFFE ID. The PDP treats presence/absence of this claim as a mandatory input for any capability flagged as requiring human delegation (a payout, a wallet transfer) — absence is a deny for those capabilities, not a silent gap.

**Delegation chain via RFC 8693's nested `act` claim (MAP-18).**
```json
{
  "sub": "spiffe://prod.mobius.internal/ns/payments/sa/payments-service",
  "act": {
    "sub": "iss:https://id.mobius.internal|sub:alice@mobius",
    "act": { "sub": "spiffe://.../ns/agents/sa/orchestrator-agent" }
  }
}
```
"The outermost `act` claim represents the current actor while nested `act` claims represent prior actors" (RFC 8693) — the shape needed for agent→agent delegation (an orchestrator agent acting on behalf of a human, calling a payments service which acts on behalf of the agent). Depth limit and the "never widens scope" constraint (source spec §8.7) are enforced by the Breath Validator walking the chain.

**`intent_hash` producer (MAP-14):** the *calling workload* (or the Human Approval Service, §5.13, when in the path) canonicalizes the proposed action — deterministic JSON field ordering over `{action, resource, parameters}` — and computes a `sha256` before calling the STS. The STS does not compute this itself; it only carries and later validates it. If a Human Approval Service step is in the path, its recorded approval is bound to this same hash, and a changed hash at execution time invalidates the approval.

---

### 5.6 Replay / One-Use Store (Redis)

**Key schema:**
```
jti:{jti}          -> "1"     (EX = token exp - now, in seconds)
```

| Component | Operation | Effect |
|---|---|---|
| Mobius STS (mint time) | `SET jti:{jti} 1 EX {ttl} NX` | Registers the token |
| Breath Validator (mesh layer, §5.2.2) | `EXISTS jti:{jti}` | Peek only — fast-fail if already gone, never deletes |
| Broker (§5.7.1) or the executing non-API adapter | `GETDEL jti:{jti}` | **Sole authoritative consumption** — the only component permitted to delete this key |

This split (register at mint, peek at the mesh layer, consume exactly once at the point of actual execution) is what makes one-use enforcement real rather than decorative: a short-lived, one-use token looks like the strongest control on the diagram, but if nothing ever atomically consumes it, it can be presented twice and succeed twice.

**Deployment:** dedicated Redis instance or logical database (`SELECT` index) — not shared with general application caching, so an unrelated cache eviction policy or memory-pressure event cannot silently drop replay-critical keys.

---

### 5.7 Credential & Execution Broker

**Sharding implementation:** three independently deployed services, each with its own `ServiceAccount` (→ own SPIFFE ID), own Vault policy (§5.8), own namespace (§4.2). They share a common library (not a common runtime) for the request-validation logic below.

#### 5.7.1 Broker request validation

```
POST /execution/v1/operations
Authorization: Bearer <breath-jwt>
Mutual-TLS: required
Idempotency-Key: <idem_key>
{
  "breath_id": "...", "connection_id": "...", "operation": "...",
  "parameters": {...}, "intent_hash": "..."
}
```
Validation order (fail on first mismatch, return typed error per §5.7.5):
1. mTLS peer identity extracted from XFCC.
2. Breath JWT: signature/audience/tenant/world/capability/decision_id/policy_epoch/intent_hash — the same checklist as the PEP (§5.2.2), re-verified independently inside the broker process, not trusted from the PEP having already passed it.
3. Token `sub` (or outermost `act`, if delegated) == mTLS peer identity.
4. `connection_id` belongs to the tenant/world in the token, and its `allowed_capabilities` includes the requested capability — looked up from the Connection Catalog (§5.7.2).
5. Connection `status == active`.
6. **One-use consumption:** `GETDEL jti:{jti}` against Redis (§5.6) if the token is flagged `one_use`. This is the only place in the system that deletes this key. If `GETDEL` returns nil, the token was already consumed — deny with `REPLAY_DETECTED`.
7. **Credential resolution:** resolve `connection_id` → credential via Vault, using the broker's own SPIFFE-authenticated `auth/cert` identity (§5.8), never a caller-supplied one. A Vault read failure or missing `credential_ref` denies with `CREDENTIAL_UNAVAILABLE`.

Only after all seven pass does the broker execute.

**Idempotency (constitution §0):** the `Idempotency-Key` header above is distinct from the one-use `jti` check — `jti` stops a *token* authorizing execution twice; `Idempotency-Key` stops a *retried request* re-executing against the provider. Compute a `payload_hash` over `{operation, parameters}`; look up `(tenant_id, Idempotency-Key)` in a dedicated idempotency store (separate from §5.6's replay store — different consumption semantics). A hit with matching `payload_hash` returns the cached provider response without a second provider call; a hit with a different `payload_hash` is a rejected conflict, never executed against either payload; a miss proceeds to call the provider and caches the result with a bounded TTL.

**Evidence-emission failure (`EVIDENCE_UNAVAILABLE`), two checkpoints with different semantics because the provider call is often irreversible:** a pre-execution "intent" evidence event, written after step 7 and before calling the provider — if this durable write fails, deny with `EVIDENCE_UNAVAILABLE` before the provider is ever called (fail-closed, no side effect yet to protect against); a post-execution "outcome" evidence event, written after the provider call returns — if this write fails, the provider-side action already happened, so there is nothing left to deny; this is a reconciliation incident routed to a fallback alerting channel, not surfaced to the caller as a request failure.

#### 5.7.2 Connection Catalog

```json
{
  "connection_id": "cn_8b22",
  "tenant_id": "tn_7c89",
  "world_constraints": ["wd_42af"],
  "provider": "provider-name",
  "provider_account_id": "acct_provider_opaque",
  "environment": "production",
  "auth_profile": {"scheme": "oauth2", "grant": "client_credentials", "client_auth": "private_key_jwt"},
  "credential_ref": "secretref_opaque_7ba1",
  "allowed_capabilities": ["cap.external.provider.operation"],
  "status": "active"
}
```
Storage: Postgres, one row per `connection_id`. `credential_ref` is an opaque foreign key into Vault (§5.8) — the catalog itself never stores secret material, only the reference.

#### 5.7.3 Outbound connector definitions

One typed adapter per provider or provider-class, registered in code (not a caller-supplied template) — e.g. `connectors/openai_responses.go`, `connectors/stripe_charges.go`. Each defines allowed method/path templates, request/response JSON schema, header allowlist, and size limits. "Allowlisted connector" means a finite, code-reviewed set of operations per provider, not a generic passthrough proxy.

#### 5.7.4 Inbound webhook validation — fast-follow, pending confirmation

**Deferred on the assumption that no live inbound webhook integrations exist yet.** Confirm this before treating it as deferred — if any provider currently calls into Mobius via webhook, this section moves back to launch scope immediately, since an unvalidated inbound path is a live gap, not hardening. External providers calling *into* Mobius (payment-provider webhooks, OAuth provider callbacks) get an equally specified path:
```
POST /execution/v1/webhooks/{provider}
```
1. Signature verification against the provider's published scheme (HMAC over the raw body with a per-connection shared secret, or the provider's asymmetric webhook-signing key) — before any parsing of the payload.
2. Replay protection: provider-supplied event ID checked against a short-lived dedup store (same Redis instance, `webhook:{provider}:{event_id}` key prefix).
3. The webhook handler does not execute the implied action directly — it translates the verified event into a breath-authority request through the normal Resolve→PDP→STS→broker path, so an inbound event is authorized exactly like an outbound-triggered one, not given implicit trust for having arrived on an authenticated channel.

#### 5.7.5 Error model

`IDENTITY_INVALID`, `AUTHORITY_INVALID`, `POLICY_DENIED`, `CONTEXT_UNRESOLVED`, `CONNECTION_INACTIVE`, `CREDENTIAL_UNAVAILABLE`, `PROVIDER_REAUTH_REQUIRED`, `PROVIDER_AUTH_FAILED`, `PROVIDER_SCOPE_INSUFFICIENT`, `REPLAY_DETECTED` (the response to a `GETDEL` miss in §5.7.1), `EVIDENCE_UNAVAILABLE`. Error responses MUST NOT reveal tokens, keys, vault paths, provider secrets, internal stack traces, or cross-tenant metadata.

---

### 5.8 Secrets & Cryptographic Key Plane (Vault + KMS/HSM)

**Vault path convention:**
```
secret/mobius/{environment}/{connection_class}/{provider_account}/{connection_id}/{version}
```
Example: `secret/mobius/prod/oauth2-client-credentials/acct_7f3a/cn_8b22/v3`

**Policy template per broker shard (illustrative HCL):**
```hcl
path "secret/data/mobius/prod/*" {
  capabilities = ["read"]
}
# scoped further per shard in practice — e.g. broker-llm's policy only grants
# read on connection_class in {oauth2-client-credentials, api-key-brokered},
# tied to that shard's Vault auth role, not a wildcard across all classes.
```
**Vault auth method:** cert-based auth (`auth/cert`), bound to each workload's SPIFFE-derived mTLS certificate — not a static Vault token.

**Separation of duties:** four distinct policies per secret class — write (Provisioning Controller only), read (broker, scoped to its own shard), rotate (Provisioning Controller only), policy-admin (break-glass only, dual-control).

**Hard requirement, independent of any ACL/ReBAC system:**

> Vault's `auth/cert` policy binding for the broker's secret paths MUST name **only** the broker's own SPIFFE identity. This MUST hold regardless of what SpiceDB (or any other relationship-graph system) says about who has a `vault_read`/`vault_write` relation on a `credentials`-typed resource. A relation-graph grant is a statement about the ACL system's model of the world; it is not, and must never become, a Vault credential.

This is one of two independent controls that close the credential-exfiltration path described in MAP-15/T-03 — a plain ACL grant on a `credentials`-type object (which the *current* SpiceDB schema permits, see §6) cannot produce a Vault read, because the broker's Vault access was never derived from SpiceDB's answer in the first place. The second control is §6's schema migration itself, which removes the grantable permission at the source; this Vault-side binding holds even before that migration ships.

**KMS/HSM key inventory:**
| Key | Used by | Non-exportable? |
|---|---|---|
| STS signing key (ES256) | Mobius STS | Yes — standard asymmetric KMS/HSM signing API, no BLS involved |
| Web3Signer chain keys — Eth1-style (secp256k1) signing | Remote Signing Service | Yes — PKCS#11 to HSM, key material never leaves the device unencrypted |
| Web3Signer chain keys — Eth2/BLS signing, if used | Remote Signing Service | **No** — Web3Signer's own documentation states BLS private keys are loaded into process memory for the life of the signing operation |
| Vault transit/unseal keys | Vault itself | No (per Vault's own model) |

**Blocking open item:** which signature scheme Mobius's blockchain (and, if applicable, validator) operations actually require is unresolved — `tedaas` (179 Go files, on disk since 31 Jul) has not been read for its existing key-custody design, and this is also the last unverified Critical finding from the original IAM Review (F-13/OQ-165). §5.11 and this table cannot be finalized until that's answered (§9).

---

### 5.9 Credential Provisioning Controller

**State machine** (persisted as a Postgres state column with a transition-audit table, not an in-memory flag). The linear arrows below are a simplification for readability, not a literal forced sequence — e.g. `active` can go directly to `degraded`/`reauthorization_required`/`suspended` without passing through `rotating` first:
```
requested → pending_approval → provisioning → validating → active ←→ rotating
active → (degraded | reauthorization_required) → suspended → revoking → revoked → destroyed
```
**Ownership** (completed during Epic 4's grilling pass, 2026-08-13 — the six states from `degraded` onward had no owning story until then): `requested`→`active` is stories 5.3/5.4; the `active`↔`rotating` cycle is story 5.5; entry into `reauthorization_required` (a classified provider auth failure) is story 4.6; recovery out of `reauthorization_required`, and the admin-triggered `suspend`/`revoke`/`destroy` transitions, are story 5.9.

**Connection creation (completed during Epic 5's grilling pass, 2026-08-13 — previously undescribed anywhere):** `POST /security/v1/connections {tenant_id, world_constraints, provider, provider_account_id, environment, auth_profile, connection_class, provisioning_path: "programmatic" | "interactive"}` creates the Connection Catalog (§5.7.2) row in `requested`; story 5.3 owns this shared endpoint, `provisioning_path` selects which of 5.3's or 5.4's flow handles everything from there. **High-privilege second-approver gate applies to both paths identically** — a high-privilege connection cannot leave `pending_approval` without a distinct approver's action regardless of whether it was provisioned programmatically or interactively; privilege level gates approval, not path.

**Naming note:** the rotation pipeline's `revoke` stage below retires an old key version while the connection stays `active` — a smaller-scope concept than the connection-level `revoking`/`revoked` state above, which permanently kills the whole connection. Both are named "revoke" but operate at different scopes.

**Rotation state machine** (the 9 steps as literal pipeline stages with recorded evidence per stage):
```
prepare → create → store → canary → promote → observe → revoke → negative_test → close
```
Each stage transition writes a row to `rotation_events` (connection_id, stage, timestamp, actor, result, evidence_ref). The `close` stage MUST be blocked from completing unless `revoke` and `negative_test` both have a recorded `success` result — the guard against "changing only the Vault value" counting as completed rotation.

**Interactive enrollment ingress:** a one-time endpoint using Vault's response-wrapping (`wrap-ttl` on the write), so the application tier that served the form cannot itself retrieve the plaintext afterward — only the intended one-time unwrap can. The UI displays only success, fingerprint, and metadata; it never redisplays the secret.

**Bootstrap discipline:** every connector's first credential (to talk to a provider's own management API) needs a documented bootstrap mechanism (platform workload identity, HSM-backed key, cloud workload federation, an approved human ceremony, or a one-time wrapped secret). An undocumented permanent bootstrap key is prohibited.

---

### 5.10 Non-API Asset Adapters

Each adapter is a separate small service (not a shared "asset gateway monolith"), following the same pattern: attest (mTLS/SVID, or the non-mesh SDK from §5.2.6) → authorize (breath JWT + PDP) → adapter-specific native action → evidence.

**Open, flagged during Epic 6's grilling (2026-08-13), not decided here:** several adapters below reference policy/config data — the database adapter's query-template registry, the Remote Signing Service's (§5.11) contract/function-selector allowlists and value/gas ceilings — with no specified storage location. The Connection Catalog (§5.7.2) has no field for this today. Whether this becomes a Catalog `adapter_config` extension or dedicated per-adapter tables is unresolved (also tracked in §9).

| Adapter | Native mechanism |
|---|---|
| Database | Vault's database secrets engine issues short-lived DB creds per breath; adapter is a query-template gateway, not a raw SQL passthrough |
| Object store | Cloud-native short-lived scoped URLs (e.g., S3 pre-signed URL scoped to bucket/prefix/operation), minted per breath |
| Repository | Provider installation tokens (e.g., GitHub App installation token) scoped to one repo + operation class, minted per breath, never a static PAT |
| Model/GPU | Separate SVID per job; broker/Vault access explicitly denied via `NetworkPolicy` + absence of any Vault policy binding (an active deny, not merely "no credential handed out") |
| Kafka consumers | Each consumer group requests fresh breath authority per message batch via the non-mesh SDK (§5.2.6), rather than trusting whatever authority (if any) was attached to the message at enqueue time — implementing source spec §9.4's "message carries an immutable job reference... worker requests fresh authority at execution time" for the specific case of queued, potentially long-delayed work |

---

### 5.11 Remote Signing Service

**Product:** Web3Signer, HSM/KMS-backed key store.

```
POST /signing/v1/transactions
Authorization: Bearer <high-risk-breath-jwt, one_use=true>
{
  "chain_id": "...", "contract": "...", "function_selector": "...",
  "value": "...", "gas": "...", "nonce_policy": "...",
  "intent_hash": "..."
}
```

**Six controls, all required (source spec §17.9):**
1. **Contract allowlist** — only approved contract addresses may be signed against.
2. **Function-selector allowlist** — only approved methods on those contracts.
3. **Value/gas ceilings** — enforced before signing, not just logged.
4. **Chain-ID pinning** — the transaction builder rejects any request whose target chain doesn't match the connection's registered chain.
5. **Nonce control** — the transaction builder tracks per-account nonce state itself; it does not accept a caller-supplied nonce, and rejects or queues on conflict, closing the "duplicated or stuck transaction" failure mode explicitly.
6. **Simulation** — before signing, the transaction builder simulates the call against current chain state and rejects if the simulated result doesn't match the expected effect declared in the breath-authority request, catching a logically-valid-but-wrong transaction before it's irreversibly signed.

**Transaction builder** (runs before Web3Signer is called): rebuilds the chain-appropriate signing bytes deterministically from the validated fields above. **Web3Signer never receives caller-supplied signing bytes** — only the validated field set, which the transaction builder reconstructs into bytes itself.

**Human approval thresholds** are carried by the PDP's `require_human_approval` obligation (§5.4) plus the Human Approval Service (§5.13) — a high-value or high-risk signing request is gated on a recorded, intent-hash-bound approval before the STS will even mint the high-risk token that reaches this service.

**Policy enforcement, defense in depth:** contract/function-selector allowlist and value/gas ceilings are checked once in the blockchain broker shard (§5.7) and re-checked in Web3Signer's own policy hook before signing.

**Key-exportability caveat:** see §5.8's KMS/HSM table — the non-exportable guarantee holds for Eth1-style PKCS#11 signing and does not hold for Eth2/BLS. This must be resolved (§9) before this service is finalized for any BLS-signing use case.

---

### 5.12 Chitra Evidence Plane

**Important caveat, unresolved as of this specification:** confirm whether Chitra is a real existing service before assigning engineering time to "integrate with Chitra" vs. "build Chitra" — nothing in the documents reviewed for this specification proves it exists in running code (§9).

**Event schema:**
```json
{
  "event_id": "evt_...", "event_type": "execution.completed",
  "observed_at": "...", "breath_id": "...", "decision_id": "...",
  "token_jti": "...", "workload_id": "...", "actor": {"iss": "...", "sub": "..."},
  "tenant_id": "...", "world_id": "...", "capability_id": "...", "capability_version": "...",
  "connection_id": "...", "action": "...", "resource_hash": "sha256:...",
  "provider_request_id": "...", "result_class": "success", "policy_epoch": 912,
  "evidence_profile": "...", "previous_event_hash": "sha256:...", "event_hash": "sha256:..."
}
```

**Redaction discipline:** the event-ingestion API validates the incoming payload against an **allowlisted JSON Schema** — any field not in the schema is rejected at ingestion, not merely stripped. This is the structural fix for the class of incident where secrets end up in logs because masking was opt-in per call site rather than the ingestion boundary enforcing what's allowed.

**Storage:** append-only object storage or a database table with `INSERT`-only grants for producer identities (no `UPDATE`/`DELETE` role at all, enforced at the database-role level). Hash chaining (`previous_event_hash`/`event_hash`) provides tamper evidence independent of storage-layer access controls.

**Emitters (seven components, all mandatory):** STS, PDP orchestrator, Breath Validator (mesh-layer PEP), Broker (all shards), Credential Provisioning Controller, Remote Signing Service, and **the BFF/Keycloak authentication layer** (§5.1) — login, MFA step-up, session revocation, and logout events are in scope, not just the machine-to-machine control plane.

**Audit access:** a separate API with its own PDP-enforced permissions — audit access is itself a privileged capability; auditors don't automatically inherit secret/provider access.

---

### 5.13 Human Approval Service

Built as an extension of `mobius-acl-web`'s existing accessibility-request workflow (`POST /v1/accessibility/requests`, `GET /v1/accessibility/requests/{id}`, `POST /v1/accessibility/requests/{id}/respond` — confirmed live in the ACL Swagger), which already implements "request → owner reviews → approve/reject," just for resource-access requests rather than execution approval.

**Extension, not replacement:**
1. A new access-request type (e.g. `accessType: EXECUTION_APPROVAL`) carries `intent_hash`, `capability_id`, a human-readable rendering of the intent (amount, counterparty, action — whatever the capability's registered `evidence_profile` requires be shown), and an expiry.
2. `POST /v1/accessibility/requests` (existing endpoint, extended payload) creates the approval request; the designated approver is resolved via existing role/relationship data (the migrated SpiceDB schema, §6, or the RBAC role assignments, §5.1) rather than new plumbing.
3. `POST /v1/accessibility/requests/{id}/respond` (existing endpoint) records the decision. The response is only valid if the `intent_hash` presented at breath-authority request time still matches what was approved — a modified amount, recipient, or action after approval invalidates it.
4. The STS (§5.5) requires a valid, matching, unexpired approval record before minting a token for any capability whose PDP obligation includes `require_human_approval`.

---

### 5.14 Entitlement Service — fast-follow

**Deferred past launch:** consumption-budget enforcement matters most once there's real paid usage at stake, which isn't the case yet at current scale. §5.4's PDP is built with a no-op interface for this from day one, so this service slots in later with zero PDP changes.

**Sized and scheduled differently from everything else in this document once it is scheduled:** this is the one component with no cited industry precedent as an authorization-time mechanism — existing patterns (token-bucket gateway rate limiting, cloud service quotas) throttle *speed*, not *remaining entitlement*. Treat this as original design work, not integration of a known pattern.

**Requirement:** whether an action is permitted depends on remaining purchased/allocated budget, evaluated *at authorization time*, not enforced as a throttle after the fact — a tenant consuming steadily within every rate limit can still run past a purchased quota indefinitely if entitlement is never checked at the decision point.

**Illustrative shape (subject to real design work):**
```
POST /security/v1/entitlement/check-and-reserve
{ "tenant_id": "...", "meter": "breaths" | "meaning_calculations" | ..., "amount": 1 }
-> { "allowed": true, "remaining": 41822 }   # reservation held pending result

POST /security/v1/entitlement/reconcile
{ "reservation_id": "...", "actual_amount": 1, "result": "success" | "failed" }
```
`check-and-reserve` is a mandatory PDP input (§5.4) before `allow` can be returned for any metered capability; `reconcile` adjusts the reservation once the actual operation completes (some operations may consume more or less than reserved, e.g. variable-length model calls). Storage: a per-tenant counter with the same atomicity requirements as the replay store (§5.6) — likely the same Redis cluster, different key space, given the check-and-decrement shape is structurally similar to one-use consumption.

---

### 5.15 Mandatory Secret-Redaction Logging Hook

**Root cause being fixed (SC-C4, live-confirmed):** `mobius-masking-service` exists but registers no logging hook — masking is opt-in per call site, so a token or password written to a log line, span, error body, or URL is only redacted if the specific code path that logged it happened to remember to call the masking service. This is the same structural mistake §5.12 (Chitra) explicitly avoids for evidence events (an allowlist enforced at ingestion, not opt-in redaction at the producer) — applied here to general application logging, which has no equivalent boundary today.

**Fix:** register `mobius-masking-service` as a mandatory hook in the shared logging middleware/library every service already uses (log formatter or appender level, not a function callers must remember to invoke) so every log line, span attribute, and error body passes through redaction before it leaves the process — opt-out (for a reviewed, explicitly non-sensitive field) rather than opt-in. This is a logging-infrastructure change, not a per-service one; it ships once, in the shared library, and every service picks it up on their next dependency bump.

**Distinct from §5.12's evidence redaction:** Chitra's allowlist governs the audit/evidence plane specifically; this hook governs general application logs, which are a different, much larger, and previously uncontrolled surface.

---

## 6. SpiceDB Schema Migration Plan

**Launch scope vs. fast-follow:** Step 1 below ships at launch (P0) — combined with §5.8's Vault hard-binding, it's one of two independent controls that each alone close the MAP-15/T-03 exfiltration path. Steps 2–5 (real traversal-based permissions, caveats, jurisdiction gating, shadow-comparison cutover) are real, valuable work but not launch-blocking, and are scheduled as fast-follow.

### 6.1 What's wrong with the deployed schema

Direct read of `mobius-aclweb/src/main/resources/spicedb-schema.zed` (1113 lines) found:
- 65 resource-type definitions, every one an identical copy of a 7-permission template (`gread`/`read`, `gwrite`/`write`, `gexecute`/`execute`, `gapproval`/`approval`, `gdecrypt`/`decrypt`, `gvault_read`/`vault_read`, `gvault_write`/`vault_write`), each permission a 1:1 alias of its relation.
- **Zero** unions, intersections, or arrow (`->`) traversals — no permission is ever computed *from* another relationship (e.g., "editor of the parent folder can read the file"). This is a flat access-control list wearing a graph database.
- **Zero** caveats declared, despite `acl-readme.md` describing `generic_abac` caveats as an active part of the design (`relation gwrite: tenant_user with generic_abac`). This is a real discrepancy between documented intent and deployed reality — this migration treats the README as the target, not as current-state fact.
- `credentials`, `web3_wallets`, `ledger`, and `authority` are four of the 65 definitions, using the exact same template as `notification` and `widgets` — no risk tiering, and `vault_read`/`vault_write` are ordinary grantable permissions reachable via the same `node-relation` grant API as everything else.

### 6.2 Why this is a live containment bypass, not a theoretical one

An identity obtained via header spoofing (before §5.2.4's fix lands) can call the existing, working `POST /v1/node-relation` API to grant itself `gvault_read` on a `credentials`-typed object. SpiceDB faithfully records and honors that grant. The broker was never in that path. This defeats the entire containment argument for the secrets plane (source spec Invariants 5 and 8) via a supported feature, not a bug (MAP-15/T-03).

### 6.3 Migration steps

**Step 1 — remove secret-adjacent types from the generic template.** `credentials`, `web3_wallets`, `ledger`, `authority` (and any other type whose "access" means "can obtain something that resolves to a real credential or signing capability") are redefined with no relation or permission that maps to actual secret material access at all. Any `vault_read`/`vault_write`-shaped question about these types is answered exclusively by §5.8's Vault-binds-broker-only rule — SpiceDB is no longer in that decision path for these four types, by construction. What SpiceDB can still answer about them: metadata-level questions (does this user know this connection exists, can they see its non-secret description) as a genuinely separate, low-risk permission set.

**Step 2 — give the remaining resource types real computed permissions.** Replace the flat 1:1 alias pattern with actual traversals for anything with a real ownership/hierarchy relationship:
```zed
definition dataverse {
  relation owner: tenant_user
  relation parent: dataverse
  relation direct_read: tenant_user | tenant
  permission read = direct_read + owner + parent->read
}
```
This is what makes SpiceDB worth having — transitive permission via ownership/hierarchy — versus the current flat list, which any relational table could equally serve.

**Step 3 — implement the caveats the README already claims exist.** Add `generic_abac` caveats for at least the risk-tiered resource types:
```zed
caveat generic_abac(context map<any>, expected map<any>) {
  context.isSubset(expected)
}
definition dataverse {
  relation direct_read: tenant_user with generic_abac | tenant with generic_abac
  ...
}
```
This is also the natural carrier for the jurisdiction check from §5.0 — a caveat evaluated against the resolved `jurisdiction` attribute for cross-tenant grants on data-bearing resource types. The *legal* rule (which jurisdictions may grant to which) is authored in OPA/policy, not hardcoded into the caveat; the caveat's job is to make the attribute available for evaluation.

**Step 4 — gate whole-organization grants for sensitive resource types.** The `relation gread: tenant | tenant_user` pattern (subject can be an entire tenant, not just a user) is a designed capability for genuine cross-tenant collaboration (per the README's B2B example), not a bug. For data-bearing types where cross-border transfer is a real legal question, require the Step 3 caveat on the `tenant`-typed grant specifically, so a whole-org grant is evaluated against jurisdiction rather than recorded unconditionally.

**Step 5 — shadow-comparison cutover.** Deploy the new schema definitions alongside the old ones (SpiceDB supports schema evolution without a hard cutover). Run a shadow-comparison period: for a sample of live authorization checks, evaluate against both the old and new schema and alert on divergence, before switching any enforcement point to trust the new schema's answer. Backfill relations for existing resources via a migration job. Remove the old flat definitions only after the shadow period shows no unexplained divergence and Step 1's secret-adjacent types have zero remaining relations under the old template.

This is a schema programme, sized as one — run in parallel with, not blocking, the rest of the decision-layer build.

---

## 7. Existing Service Inventory

### 7.1 `mobius-iam-service`

| Existing API | Disposition |
|---|---|
| `POST /v2.0/login`, `POST /v3.0/login` | Retired (§5.1) — both password-mediated; v3.0 is not a protocol fix |
| `POST /v1.0/login/refresh-token`, `POST /v1.0/refresh-token/login` | Retired — replaced by Keycloak-native refresh with rotation/reuse detection |
| `POST /v1.0/2fa/submit`, `/v1.0/2fa/reset-mfa-disable` | Retired — users re-enroll directly in Keycloak (not migrated), given current small user base (§5.1) |
| `POST /v1.0/emails/sign-up`, `/otp-verify`, `/login-otp` | Retired (§5.1) — decided, not spiked; folds into the login-facade retirement work (stories 1.1/1.11) |
| `POST /v1.0/users`, `/v1.0/users/reset-password`, `/initiate-reset-password` | Retired for interactive users; may remain for genuine machine/service-account provisioning, TBD |
| `POST /v2.0/roles/custom`, `/v2.0/roles/platform/custom`, `/assign-custom-role`, `/revoke-custom-role` (product and platform variants) | Reused as-is — feeds OPA as an RBAC input (§5.1, §5.4), not replaced |

### 7.2 ACL service (`mobius-acl-lib` / `mobius-acl-layer` / `mobius-acl-web`)

| Existing component/API | Disposition |
|---|---|
| `TenantIdExtractor` (`acl-lib`, used throughout `acl-layer`) | Deleted (§5.2.4) — replaced by verified-claim headers projected by the trusted internal hop |
| `POST /v1/node-relation`, `/bulk`; `GET /v1/node-relation` | Reused as-is at the API level — the *schema* these relations are written against is migrated (§6) |
| `POST /v1/node-permission/grant`, `/revoke`, bulk variants | Reused as-is, subject to the same schema migration; explicitly excluded from ever granting `vault_read`/`vault_write`-equivalent access post-migration |
| `POST /v1/accessibility/requests`, `GET /{id}`, `POST /{id}/respond` | Reused and extended — foundation of the Human Approval Service (§5.13) |
| `POST /v1/bulk-validation`, `POST /v1/constructs`, `POST /v1/resources/look-up` | Reused as-is — read-path APIs, not part of the write/grant surface this spec is concerned with |
| `node-relation-v2` Kafka topic + `NodeRelationCreationV2Consumer` | Unverified — see §5.2.6/§9; must be read before this write path is considered covered |
| SpiceDB schema (`spicedb-schema.zed`) | Migrated per §6, not reused as-is |
| `mobius-acl-layer`'s Kafka/Redis/TiDB dependencies | Reused as-is — no change to the underlying data infrastructure, only to what's modeled in it |

### 7.3 Coexistence

Both services keep running throughout the migration — this spec does not propose a rewrite of either. **Given neither service carries live production traffic yet, retirement does not need source spec §23.3's full coexistence pattern (compatibility gateway, observation window) — verify the new path works end-to-end, then cut over directly and delete the old code.** Re-introduce the fuller coexistence pattern only if real production usage accumulates on a legacy path before cutover happens.

---

## 8. Token & Identity Reference

| Token/identity | Issued by | Format | Lifetime | Audience |
|---|---|---|---|---|
| Human OIDC token | Keycloak | JWT (RS256) | 5–15 min access / rotating refresh | BFF only |
| Workload SVID | Istio CA | X.509 | Hours (auto-rotated) | mTLS peer auth, mesh-wide |
| Breath JWT | Mobius STS | JWT (ES256), `typ: mobius-breath+jwt`, with nested `act` claim for delegation/initiating-human | 2 min default / 10 min max / 30–60s high-risk | Exact PEP/broker, per-token |
| Provider OAuth/API-key | External provider | Provider-native | Provider-defined | Broker-internal only, never leaves broker memory |

---

## 9. Open Decisions & Assumptions

Explicitly unresolved — do not treat any of the following as settled:

1. **SPIRE build scope** — decided: SPIRE is built in Phase 1, in parallel (§5.2.1a), with Istio as the interim issuer and a defined cutover (§5.2.1b). Sub-questions still open: (a) SDS-direct vs. Istio-external-CA integration pattern for the cutover itself; (b) whether per-marketplace multi-trust-domain federation is in scope for this same build or genuinely deferred; (c) whether non-Kubernetes workload attestation (VMs, bare metal) is in scope now (MAP-07, MAP-36).
2. **Web3Signer signature scheme** — read `tedaas`'s existing key-custody code before finalizing §5.8/§5.11; determines whether the non-exportability guarantee holds for Mobius's actual signing operations (MAP-32/T-09, and the original IAM Review's F-13/OQ-165).
3. **`node-relation-v2` Kafka consumer behavior** — read `NodeRelationCreationV2Consumer.java` before considering §5.2.6/§6's permission-write path fully covered (T-10).
4. **Chitra's existence** — gates §5.12's scope (extend vs. build from scratch).
5. **Cloud KMS vs. self-hosted HSM** — either is compatible with this spec.
6. **Exact OPA/Rego policy content**, **SpiceDB Redis deployment mode** (Sentinel vs. Cluster) — left to policy-authoring and ops teams respectively; this document specifies the architecture, not the policy content or deployment mode.
7. **Inbound webhook integrations** (§5.7.4) — confirm none exist live today before treating that section as fast-follow; if any do, it moves back to launch scope.
8. **Synchronous vs. buffered evidence emission** (MAP-30) — this document doesn't state which, for any of the seven emitters in §5.12. Lowest-severity open item in the 8 Aug review; likely closeable by a documentation decision once the emitters exist, rather than requiring new design.
9. **Capability *production* from onboarded APIs** (MAP-35) — the Capability Registry (§5.3) governs capabilities once they exist as drafts; nothing in this document specifies how a capability gets created from an "eaten"/onboarded external API in the first place. Real design work, unscoped as of this document.
10. **Which `iss` the issuer registry (§5.3.1) actually checks** — flagged during Epic 3's grilling pass (2026-08-13): §5.3.1 exists because per-tenant Keycloak realms mean many issuers, but the breath JWT's own `iss` (§5.5) is a single fixed value, making a check against a many-row registry a no-op. The registry more plausibly needs to gate the `initiating_human`'s nested `act` claim's issuer instead — unresolved, needs input from whoever owns the per-tenant-realm design before either the STS or the Breath Validator builds this check.
11. **Where adapter-specific policy config lives** — flagged during Epic 6's grilling pass (2026-08-13): the database adapter's query-template registry (§5.10) and the Remote Signing Service's contract/function-selector allowlists and value/gas ceilings (§5.11) are referenced by story text with no specified storage location — the Connection Catalog (§5.7.2) has no field for any of this today. Unresolved: a Catalog `adapter_config` JSONB extension vs. dedicated per-adapter tables.

*(Email-OTP disposition and TOTP migration approach, previously open here, are now decided in §5.1 — direct retirement/re-enrollment, given the current small user base.)*

---

## 10. Traceability Matrix

| Spec section | Closes (Scenario Catalogue / review findings) |
|---|---|
| §5.0 Resolve | MAP-13, T-07, SC-A4 |
| §5.1 Human IdP, MFA reuse, role-assignment reuse | SC-A1–A3, SC-A5, SC-C7, SC-H5, SC-K5, SC-L7, MAP-04, MAP-34 |
| §5.2.1–5.2.3 Workload identity, PEP, egress | SC-C2, SC-E2/E3, SC-H1/H2/H7 |
| §5.2.1a SPIRE infrastructure build, §5.2.1b cutover | MAP-07, MAP-36 |
| §5.2.2 one-use peek/consume split | MAP-10, MAP-22, T-01 |
| §5.2.4 Header sanitization | MAP-08, MAP-31, T-02 |
| §5.2.5 Artifact attestation | MAP-11, T-06 |
| §5.2.6 Non-mesh enforcement | MAP-12, MAP-27, T-05, T-10 |
| §5.3 Capability Registry + §5.3.1 issuer registry | Self-escalation risk, MAP-05 |
| §5.4 PDP + Entitlement input | SC-D7, SC-C6, SC-K4, MAP-16, MAP-17, MAP-19 |
| §5.5 STS, human/delegation claims, intent_hash producer | SC-B1–B3/B8/B9/C1 (one-use tier fully; default tier fast-follow), SC-C3, MAP-06, MAP-14, MAP-18, MAP-33, T-04 |
| §5.6/§5.7.1 Replay store + broker-only consumption | SC-C5, MAP-10, MAP-22, T-01 |
| §5.7.1 Broker validation order | MAP-23 |
| §5.7 Broker sharding | MAP-24 |
| §5.7.4 Inbound webhooks | MAP-28 |
| §5.8 Vault hard-binding + Web3Signer scheme caveat | SC-G2 (containment), MAP-15/T-03 (partial — see §6 for the rest), MAP-32/T-09 |
| §5.9 Provisioning Controller | MAP-20, MAP-21 (partial) |
| §5.10 Kafka adapter | SC-I1–I10, SC-F8, MAP-27 |
| §5.11 Signing controls (all six) | SC-J1–J7 (entire Group J), MAP-26 |
| §5.12 Evidence scope incl. auth layer | SC-G9, MAP-29 |
| §5.13 Human Approval Service | MAP-25 |
| §5.14 Entitlement Service | MAP-19, T-08 |
| §5.15 Mandatory redaction hook | SC-C4 |
| §6 SpiceDB migration | MAP-15, T-03 |
| §7 Existing service reconciliation | Cross-cutting — grounds every "new" component above in what already exists |

**Still genuinely open, not closed by any section above:** MAP-30 (no statement on synchronous-vs-buffered evidence emission on consequential paths — lowest severity in the source review, plausibly closeable by a documentation decision rather than a code change) and MAP-35 (nothing in this spec creates a capability *from* an onboarded/"eaten" API — the Capability Registry, §5.3, only governs capabilities that already exist as drafts; capability *production* is unbuilt design work, not yet scoped).
