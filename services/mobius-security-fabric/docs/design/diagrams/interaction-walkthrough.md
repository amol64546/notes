# Mobius Security Fabric — Interaction Walkthrough

Speaking notes for walking someone through the 4 interaction diagrams. Organized in the order you'd naturally narrate each diagram — one arrow at a time, in the sequence a real request actually flows.

---

## Diagram 1 — Identity & Authorization (9 interactions)

**Framing line to open with:** "This diagram answers one question: how does a workload earn the right to do one specific thing, for one specific tenant, for the next few minutes?"

### 1. Client ⇄ Keycloak — "Auth Code+PKCE ⇄ session"
A human opens the browser or CLI and authenticates directly against Keycloak using the OAuth Authorization Code flow with PKCE. Keycloak — not Mobius — sees the password.
- **Why it matters:** today, `mobius-iam-service` itself receives the raw password at `POST /v2.0/login` and forwards it to Keycloak (Resource Owner Password Credentials grant). That's the #1 finding in the IAM Review (F-01) and the top confirmed exposure in the Scenario Catalogue (SC-A1). This arrow is the fix: Mobius stops being a password-handling service entirely.
- **One-liner:** "We stop being the thing that touches your password."

### 2. Client → Istio mesh — "mTLS traffic enters mesh"
Once authenticated, the client's request enters the service mesh, where every hop from here on is over mutual TLS.
- **Why it matters:** this is the entry point into a zero-trust boundary — nothing past this line trusts network location alone.

### 3. Istio CA → EnvoyFilter PEP — "issues SVID per sidecar"
Istio's own certificate authority (`istiod`) issues every workload a short-lived, SPIFFE-shaped identity certificate. The PEP box here represents any service sitting behind Envoy.
- **Why it matters:** today there's no cryptographic proof of *which workload* is calling — a copied token works from anywhere (SC-C2). This is what makes the mesh able to answer "which specific running service is this, really?" We're reusing Istio's existing CA instead of standing up a parallel SPIRE server — same guarantee, one less system to run.

### 4. EnvoyFilter PEP ⇄ Mobius STS — "breath-authority request (mTLS) ⇄ breath JWT"
The authenticated workload asks the new Security Token Service for permission to do one specific thing, and — if approved — gets back a short-lived token (2 minutes default, 10 minutes max, 30–60 seconds for anything high-risk).
- **Why it matters:** today's access token is a 12-hour bearer token with no scoping to a specific action (SC-C1, F-04). This is the single biggest lifetime reduction in the whole redesign — it shrinks the "if this leaks, how long is the attacker inside" window from half a day to under two minutes for most things.

### 5. Mobius STS → Redis — "register/check jti"
For anything flagged high-risk, the STS writes a unique token ID into Redis so it can only ever be used once.
- **Why it matters:** today there's no replay protection at all — the same authorized action (say, an on-chain transaction) can be executed twice with the same token (SC-C5). This is the one-line fix: consume the token ID atomically, so a second attempt — even a concurrent one — is rejected.

### 6. Mobius STS ⇄ Policy Decision Point — "policy eval ⇄ decision"
Before minting anything, the STS asks the PDP: is this workload, for this tenant, for this action, actually allowed right now? The PDP answers allow / deny / allow-with-conditions.
- **Why it matters:** today, authorization is basically "does the token decode and have a role that sounds right." This is where real authorization — not just authentication — actually happens.

### 7. PDP → Capability Registry — "read capability + status"
The PDP checks whether the thing being requested is actually a registered, approved capability — not something a workload just decided to claim.
- **Why it matters:** without this, a compromised or misconfigured workload could effectively grant itself new abilities. The registry is deliberately "read but not self-write" — a workload can submit a request to register a new capability, but it can't approve itself.

### 8. PDP → SpiceDB — "ReBAC query"
For anything about ownership or delegation ("does this user actually own this resource, does this sub-alliance have a legitimate grant"), the PDP asks SpiceDB, which is already running in production for exactly this.
- **Why it matters:** we're deliberately reusing this instead of introducing a second relationship-graph engine — no reason to duplicate something that already works.

### 9. PDP → OPA — "ABAC/RBAC eval"
For everything else — tenant boundaries, world boundaries, risk-based rules, time-of-day, whatever policy needs to check — the PDP asks OPA, which is net-new.
- **Why it matters:** this is specifically what closes the "a coarse role is enough to do anything" problem. Today, one wildcard-ish role (`resource_access.*_KYA_*`) is the entire authorization model (F-07). OPA is where the fine-grained "this action, on this resource, in this tenant, right now" logic actually lives.

**Closing line for this diagram:** "Nothing gets executed yet — this whole diagram just produces one small, short-lived, very specific piece of paper saying 'yes, for the next two minutes, this workload may do this one thing.'"

---

## Diagram 2 — Execution & Brokering (5 interactions)

**Framing line to open with:** "This is what happens once that piece of paper actually gets spent."

### 1. PEP ⇄ Credential & Execution Broker — "validated request ⇄ result"
The workload presents its breath token to the broker, which re-validates it independently (yes, again — defense in depth) before doing anything.
- **Why it matters:** the broker is the single highest-value target in the whole system, so it never simply trusts that "the PEP already checked this." Note the broker box says "sharded: LLM/API · Financial · Blockchain" — in the real deployment this is three separate, isolated services, not one. We collapsed them into one box here purely so this diagram stays readable; the sharding decision is real and documented separately.

### 2. PEP ⇄ Non-API assets — "validated request ⇄ result"
Anything that isn't an HTTP call — a database query, an object-store read, a model invocation — goes through the same attest-then-authorize sequence, just via a different adapter than the broker.
- **Why it matters:** it would be easy to assume "the security model is only about API calls." This arrow is there specifically to say: no, a database query gets exactly the same treatment as a call to an external API.

### 3. Broker ⇄ Vault — "resolve connection_id ⇄ credential (broker memory only)"
The broker takes an opaque reference — never a raw secret — and asks Vault, using its own identity (not the calling workload's), to resolve it into an actual usable credential. That credential exists only inside the broker's memory for the duration of the call.
- **Why it matters:** today, end-user passwords are stored in a form the application can read back (SC-G2), and there's no clear boundary for where a secret's plaintext form is allowed to exist. This arrow *is* that boundary. If someone asks "where can a raw secret ever legally sit in memory," the answer is: right here, in the broker, briefly, and nowhere else.

### 4. Broker ⇄ Istio Egress Gateway — "outbound ⇄ sanitized response"
The broker doesn't call the internet directly — it goes through Istio's egress gateway, which enforces which destinations are even reachable, and the response coming back is scrubbed of anything sensitive before the broker sees it.
- **Why it matters:** this is the layer that stops a compromised or tricked component from being redirected to send a credential to an attacker-controlled host (SSRF). We're reusing Istio's existing egress gateway configuration here rather than building a new network chokepoint from scratch.

### 5. Egress Gateway ⇄ External Providers — "credential applied ⇄ provider response"
Only at this final hop does the actual provider-native credential (an API key, an OAuth token) get attached to the outbound request.
- **Why it matters:** this is the literal answer to "at what point does a real, usable secret touch the network." As late as possible, and only from one place.

**Closing line for this diagram:** "Notice the agent or workload that started this never sees a real credential at any point — it only ever holds an opaque reference and a token that says it's allowed to ask the broker to use that reference."

---

## Diagram 3 — Secrets Lifecycle (left) & Blockchain Signing (right) — 5 interactions

**Framing line to open with:** "These two flows don't happen on every request — they're the 'how credentials get created and rotated' and 'how we sign something irreversible' paths."

### 1. Credential Provisioning Controller ⇄ Vault — "write secret/rotation ⇄ version ref"
When a new provider credential is created or rotated, the Provisioning Controller writes it into Vault and gets back a version reference — never the secret itself flowing anywhere else.
- **Why it matters:** this is the machinery behind the zero-downtime rotation state machine (prepare → create → canary → promote → revoke → negative-test). The point worth emphasizing: "changing the value stored in Vault" is explicitly *not* the same thing as "rotation" — rotation isn't done until the *old* credential is also revoked at the actual provider and proven not to work anymore.

### 2. Provisioning Controller → External Providers — "programmatic / human-mediated enrollment"
Depending on the provider, a new credential is either created automatically via the provider's own management API, or a human completes the provider's own MFA/CAPTCHA and the resulting secret is captured through a one-time protected form that never lets anyone view it again afterward.
- **Why it matters:** the design deliberately never tries to automate around a provider's own human-verification controls (CAPTCHA, MFA) — if a provider requires a human, Mobius gets a human, through a controlled one-time process, rather than trying to script past it.

### 3. Broker (blockchain shard) → Remote Signer — "unsigned tx intent + breath authority"
The blockchain broker shard sends an *unsigned* transaction intent — chain, contract, method, value, gas, nonce — plus its breath authority, to the remote signer.
- **Why it matters:** critically, this is *intent*, not signed bytes. The signer is going to rebuild the actual bytes itself rather than trust whatever the caller hands it — that distinction is the whole point of the next arrow.

### 4. Remote Signer ⇄ KMS/HSM — "sign request ⇄ signature (no key export)"
The signer asks the KMS/HSM to produce a cryptographic signature over the transaction bytes it just rebuilt itself. The private key never leaves the HSM — it performs the signing operation internally and only returns the signature.
- **Why it matters:** this closes the entire "a general application service can sign arbitrary transactions" problem (the whole Group J in the Scenario Catalogue — SC-J1 through SC-J7). Nobody — not the broker, not an agent, not even the signer itself — ever holds the raw private key.

### 5. Remote Signer → Besu — "signed tx (broadcast only)"
The already-signed transaction goes to Besu purely to be broadcast onto the chain.
- **Why it matters:** worth stating explicitly, because it's counterintuitive: Besu is *not* the custodian of any signing key in this design. Its only job here is relaying an already-complete, already-signed transaction.

**Closing line for this diagram:** "Two very different kinds of 'privileged operation' — creating a credential, and creating a signature — and neither one ever exposes the underlying secret to anything outside its own tightly-scoped box."

---

## Diagram 4 — Evidence Plane (6 interactions, all the same shape)

**Framing line to open with:** "Every box in the previous three diagrams also does one more thing on every decision: it tells Chitra what just happened."

### 1–6. STS / PDP / EnvoyFilter PEP / Broker (all shards) / Provisioning Controller / Remote Signer → Chitra — "evidence: [decision / policy / execution / rotation]"
Each of these six components emits a structured event — who, what, when, which decision, which token, what happened — every single time it does anything consequential. All six arrows mean exactly the same thing; only the source differs.
- **Why it matters, and this is worth saying plainly:** the reason this diagram exists at all is the 31 July incident — tokens and passwords ended up in application logs because masking was opt-in per call site, so it was trivially easy to forget. This design flips that: fields are *allowlisted* into evidence records, not blocklisted out of them. If a field isn't explicitly approved for logging, it structurally cannot appear — there's no "someone forgot to redact this one" failure mode anymore.
- **The one caveat to flag out loud:** we don't yet know for certain that Chitra exists as a running service today — that's an open question (story 0.5 in the implementation plan) that needs an answer before anyone commits engineering time to "extending" it versus building it from scratch.

**Closing line for this diagram:** "This is the layer that lets you answer, six months from now, 'who did this, and was it actually authorized' — without that answer requiring you to have logged the secret itself."

---

## If someone asks "why is this simpler diagram missing X arrow from the original"

Two intentional simplifications, both explained on the diagrams themselves:
- The three broker shards (LLM/API, Financial, Blockchain) are drawn as one box in Diagram 2, with a note pointing to Diagram 3 for the blockchain-specific detail. In production these are three isolated services — collapsing them here was purely to keep this diagram legible.
- Diagram 4 shows one representative arrow per source component rather than fanning out separately for each of the three broker shards — all three behave identically for evidence purposes, so drawing it three times added nothing but clutter.
