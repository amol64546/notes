# Mobius Security Fabric — Sequence Diagrams

Eleven diagrams, one per workflow, cross-referenced to implementation spec sections. Mermaid syntax — paste directly into the spec's Markdown wherever it belongs.

## D1 — Human Login (Authorization Code + PKCE via BFF) — §5.1

```mermaid
sequenceDiagram
    participant U as Browser/CLI
    participant BFF as BFF
    participant KC as Keycloak (tenant realm)

    U->>BFF: GET /bff/login
    BFF->>BFF: generate state, nonce, PKCE verifier
    BFF-->>U: 302 redirect to Keycloak /auth
    U->>KC: GET /auth?client_id&redirect_uri&state&nonce&code_challenge
    KC->>U: login form (+ MFA if required)
    U->>KC: submit credentials
    KC-->>U: 302 redirect to BFF /callback?code&state
    U->>BFF: GET /bff/callback?code&state
    BFF->>BFF: validate state, nonce
    BFF->>KC: POST /token (code + PKCE verifier)
    KC-->>BFF: access_token, id_token, refresh_token
    BFF->>BFF: set HttpOnly Secure session cookie
    BFF-->>U: 302 to app (cookie set, tokens never touch browser JS)
    Note over BFF,KC: Mobius never receives the password — only Keycloak does.
```

## D2 — Breath Authority Issuance ("Decide") — §5.0, §5.3, §5.4, §5.5, §5.6

```mermaid
sequenceDiagram
    participant W as Workload (SPIFFE-identified)
    participant R as Resolve
    participant PDP as PDP Orchestrator
    participant SDB as SpiceDB
    participant OPA as OPA
    participant ENT as Entitlement (no-op at launch)
    participant STS as Mobius STS
    participant RD as Redis

    W->>R: POST /security/v1/resolve (raw_context hints)
    R->>R: look up authoritative tenant/world/capability_version
    R-->>W: resolved_context (tenant_id, world_id, jurisdiction...)
    W->>STS: POST /security/v1/breath-authority (mTLS, resolved_context, capability_id, intent_hash)
    STS->>STS: read caller SPIFFE ID from verified client cert
    STS->>PDP: POST /security/v1/policy/decide
    par parallel policy checks
        PDP->>SDB: CheckPermission
        PDP->>OPA: /v1/data/mobius/authz/v1/decision
        PDP->>ENT: check-and-reserve (always allow pre-launch)
    end
    SDB-->>PDP: allow/deny
    OPA-->>PDP: allow/deny
    ENT-->>PDP: allowed: true
    PDP-->>STS: decision (allow, obligations, policy_epoch)
    STS->>RD: SET jti NX EX ttl (register)
    STS-->>W: breath JWT (2min/10min/30-60s, one_use if high-risk)
    Note over PDP: Deny-overrides. Any dependency timeout = deny (fail-closed).
```

## D3 — Mesh Validation + Broker Execution ("Spend"), including a replay attempt — §5.2.2, §5.6, §5.7.1, §5.8

```mermaid
sequenceDiagram
    participant W as Workload
    participant JWT as Envoy jwt_authn
    participant BV as Breath Validator (ext_authz)
    participant RD as Redis
    participant BRK as Broker
    participant VLT as Vault
    participant P as External Provider

    W->>JWT: request + breath JWT (mTLS)
    JWT->>JWT: verify signature, alg, iss, aud, exp
    JWT->>BV: forward verified claims + XFCC identity
    BV->>BV: compare sub to mTLS peer identity
    BV->>RD: EXISTS jti (PEEK ONLY — never deletes)
    RD-->>BV: exists
    BV-->>W: ALLOW (mesh-layer checks passed)
    W->>BRK: POST /execution/v1/operations (breath JWT)
    BRK->>BRK: re-validate full JWT independently
    BRK->>RD: GETDEL jti (SOLE atomic consumption)
    RD-->>BRK: value (was present — success)
    BRK->>VLT: resolve connection_id -> credential (broker's own SPIFFE identity)
    VLT-->>BRK: credential (in broker memory only)
    BRK->>P: outbound request, credential injected
    P-->>BRK: response
    BRK-->>W: normalized result (credential never returned)
    Note over BV,RD: Mesh layer PEEKS. Broker CONSUMES. Never both delete — this is the bug fix from Rev 2.

    Note over W,BRK: --- Same token replayed ---
    W->>BRK: POST /execution/v1/operations (SAME breath JWT)
    BRK->>RD: GETDEL jti
    RD-->>BRK: nil (already consumed)
    BRK-->>W: 409 REPLAY_DETECTED
```

## D4 — Human-Delegated High-Risk Action with Approval (e.g. a payout) — §5.3 (3.8), §5.5, §5.13

```mermaid
sequenceDiagram
    participant H as Human (via BFF session)
    participant SVC as Payments Service (workload)
    participant HA as Human Approval Service (ACL accessibility-request)
    participant APP as Approver
    participant STS as Mobius STS
    participant BRK as Broker (financial shard)

    H->>SVC: initiate payout (amount, recipient)
    SVC->>SVC: canonicalize intent -> intent_hash
    SVC->>HA: POST /v1/accessibility/requests (type=EXECUTION_APPROVAL, intent_hash, rendering)
    HA-->>APP: notify: approve/reject?
    APP->>HA: POST /v1/accessibility/requests/{id}/respond (approve)
    HA->>HA: record approval bound to intent_hash
    SVC->>STS: POST /breath-authority (intent_hash, initiating_human via act claim)
    STS->>HA: verify approval exists, matches intent_hash, unexpired
    HA-->>STS: approved
    STS-->>SVC: breath JWT (one_use, act={H}, intent_hash)
    SVC->>BRK: execute payout
    BRK->>BRK: verify intent_hash still matches at execution
    BRK-->>SVC: success
    Note over HA,BRK: Change the amount after approval -> intent_hash mismatch -> rejected everywhere downstream.
```

## D5 — Blockchain Signing — §5.11, §5.7 (4.4)

```mermaid
sequenceDiagram
    participant BRKc as Broker (blockchain shard)
    participant TB as Transaction Builder
    participant RS as Remote Signer (Web3Signer)
    participant HSM as KMS/HSM
    participant BESU as Besu

    BRKc->>TB: unsigned intent (chain, contract, method, value, breath authority)
    TB->>TB: check contract/function allowlist, value/gas ceilings, chain-ID
    TB->>TB: assign next nonce (tracked internally, not caller-supplied)
    TB->>TB: simulate call against current chain state
    alt simulation matches declared intent
        TB->>TB: rebuild deterministic signing bytes
        TB->>RS: sign(bytes) + breath authority
        RS->>RS: verify breath authority + signing policy
        RS->>HSM: sign (key never leaves HSM for Eth1/secp256k1)
        HSM-->>RS: signature
        RS-->>TB: signed transaction
        TB->>BESU: broadcast signed transaction
        BESU-->>TB: transaction hash / receipt
    else simulation diverges
        TB-->>BRKc: reject — declared intent does not match simulated effect
    end
    Note over BRKc,BESU: Besu only ever broadcasts. It never holds or sees a private key.
```

## D6 — Credential Provisioning (programmatic path) — §5.9, story 5.3

```mermaid
sequenceDiagram
    participant OP as Operator/CI
    participant PC as Provisioning Controller
    participant PM as Provider Management API
    participant VLT as Vault

    OP->>PC: create connection enrollment request
    PC->>PC: PDP check: account, owner, scope, environment
    PC->>PM: authenticate (own bootstrap credential)
    PM-->>PC: one-time secret material
    PC->>PC: hold in protected memory (never logged)
    PC->>VLT: write secret immediately
    VLT-->>PC: secret_ref
    PC->>PM: canary call using new credential
    PM-->>PC: success
    PC->>PC: mark connection active
    Note over PC,PM: The bootstrap credential itself needs its own documented origin — never an undocumented permanent key.
```

## D7 — Zero-Downtime Credential Rotation — §5.9 (source spec §12.5)

```mermaid
sequenceDiagram
    participant PC as Provisioning Controller
    participant PM as Provider Management API
    participant VLT as Vault
    participant BRK as Broker

    PC->>PC: prepare (authorize rotation, check provider limits)
    PC->>PM: create NEW key (old key still active)
    PM-->>PC: new key material
    PC->>VLT: store new secret version
    PC->>PM: canary call using NEW key only
    PM-->>PC: success
    PC->>BRK: promote — broker now resolves the new version
    Note over PC,BRK: observe window — monitor for failures using new key
    PC->>PM: revoke OLD key at the provider
    PM-->>PC: old key revoked
    PC->>PM: negative test — attempt to use old key
    PM-->>PC: rejected (confirms revocation actually took)
    PC->>PC: close — rotation complete, evidence recorded
    Note over PC,PM: Changing only the Vault value without these provider-side steps is NOT a completed rotation.
```

## D8 — Inbound Webhook Validation — §5.7.4

```mermaid
sequenceDiagram
    participant P as External Provider
    participant BRK as Broker (webhook endpoint)
    participant RD as Redis (dedup)
    participant R as Resolve
    participant PDP as PDP
    participant STS as STS

    P->>BRK: POST /execution/v1/webhooks/{provider} (signed payload)
    BRK->>BRK: verify provider signature BEFORE parsing
    alt signature invalid
        BRK-->>P: reject (no parsing occurs)
    else signature valid
        BRK->>RD: check event_id (dedup)
        alt already seen
            BRK-->>P: reject (replay)
        else new event
            BRK->>R: resolve context from verified event
            R->>PDP: (via STS) normal breath-authority request
            PDP-->>STS: decision
            STS-->>BRK: breath JWT
            BRK->>BRK: proceed as a normal authorized action
        end
    end
    Note over BRK: An inbound event gets NO more trust than any outbound-triggered request — same Resolve to PDP to STS path.
```

## D9 — Kafka/Queue Job with Fresh Authority at Execution — §5.10

```mermaid
sequenceDiagram
    participant PROD as Producer
    participant K as Kafka topic
    participant CON as Consumer (later, maybe much later)
    participant SDK as Non-mesh SDK
    participant BV as Breath Validator
    participant ADP as Adapter

    PROD->>K: enqueue job_reference, intent_hash, non-secret context
    Note over K: NO authority token placed on the queue.
    Note over K: time passes — minutes, hours, a revoked role...
    CON->>K: consume message
    CON->>SDK: request fresh breath authority for this job
    SDK->>BV: Check (gRPC, same logic as ext_authz, no sidecar needed)
    BV-->>SDK: current authority — allow or deny based on CURRENT state
    alt still authorized
        SDK-->>CON: breath JWT
        CON->>ADP: execute with fresh authority
    else no longer authorized (e.g. role revoked since enqueue)
        SDK-->>CON: deny
        CON->>CON: job fails safely, does not execute
    end
```

## D10 — Workload Identity Issuance: Istio (interim) vs SPIRE (post-cutover) — §5.2.1, §5.2.1a/b

```mermaid
sequenceDiagram
    participant P as Pod/Workload
    participant SC as Envoy Sidecar
    participant IST as istiod (interim)
    participant SPA as SPIRE Agent (post-cutover)
    participant SPS as SPIRE Server

    rect rgb(230,240,255)
    Note over P,IST: INTERIM — before cutover
    SC->>IST: request workload certificate
    IST->>IST: verify ServiceAccount + namespace
    IST-->>SC: X.509 SVID (spiffe://prod.mobius.internal/ns/.../sa/...)
    end

    rect rgb(255,240,230)
    Note over P,SPS: AFTER cutover (story 2.13)
    SC->>SPA: fetch SVID via local Workload API socket
    SPA->>SPS: attest node + workload selectors
    SPS-->>SPA: signed SVID
    SPA-->>SC: X.509 SVID (byte-identical spiffe:// string)
    end
    Note over IST,SPS: Same SPIFFE ID string either way — nothing downstream (Vault policy, Capability Registry, RequestAuthentication) needs to change at cutover.
```

## D11 — Chitra Evidence Fan-in with Hash Chaining — §5.12

```mermaid
sequenceDiagram
    participant STS as STS
    participant PDP as PDP
    participant BV as Breath Validator
    participant BRK as Broker
    participant CH as Chitra (ingestion)
    participant LOG as Per-tenant chain (storage)

    par independent producers, arbitrary interleaving
        STS->>CH: event(decision minted, breath_id, jti...)
        PDP->>CH: event(policy decision, decision_id...)
        BV->>CH: event(allow/deny at enforcement)
        BRK->>CH: event(execution result)
    end
    CH->>CH: validate payload against allowlisted schema (reject unknown fields)
    CH->>LOG: read current chain tip for this tenant
    LOG-->>CH: previous_event_hash
    CH->>CH: compute event_hash (includes previous_event_hash)
    CH->>LOG: append (atomic)
    Note over CH,LOG: Producers never compute previous_event_hash themselves — only Chitra assigns chain position, at ingestion, per tenant.
```
