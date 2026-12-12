# Mobius Security Fabric — Interview Prep

Prepared 2026-12-08 from `gaiangroup/mobius-security-fabric` at `dev@80291469c`; reorganized for interviews 2026-12-09.
Every code claim was traced to source. Ownership was checked against git history and Jira (MCE project).

**How this doc is laid out**
- **Part 1: what you say.** Your script, definitions, whiteboard, deep dives, stories and Q&A. Practise this out loud.
- **Part 2: resume.** Bullets and keywords, with nothing invented.
- **Part 3: reference.** The code-level evidence behind Part 1 (file paths, diagrams, workflows, Jira tickets). Read it for depth; don't memorise it.

**Prep plan**
- **The day before:** say section 1 out loud twice, practise "How to elaborate each resume bullet" in Part 2, read section 2, draw section 3 from memory, skim sections 5 and 8.
- **One hour before:** section 10 only.

---

## 0. Ground rules for every interview

1. **Pick your lead by role.**
   - Java/backend role: lead with the **ACL service** (Spring Boot, SpiceDB, Kafka, gRPC).
   - Platform/Go/distributed-systems role: lead with the **Breath Validator** and the token path.
2. **Say "I" only for your work, and "we" for the team's.**

   | Say "I" | Say "we" / "the team" |
   |---|---|
   | ACL: write authorization + race fix, Kafka consumer (built and secured), typed tenant grants, ABAC, gRPC for 44 endpoints, SpiceDB model migration (Epic 9), moving schema writes to deploy time | The overall architecture (it came from a separate design phase) |
   | Breath Validator (you created it), Issuer Registry | STS, Broker, PDP core, Resolve, Entitlement, BFF |
   | Identity-header stripping at the mesh, token `typ`/max-age hardening, secret scanning in CI | End-to-end sandbox results ("~2s revocation", "exactly one winner in a race") |
   | Concurrency fixes (idempotency race, provisioning lease) | |
   | IAM: session revocation on tenant suspend/user deactivate, retiring email login | |

3. **Confidentiality.** Talk in patterns ("services trusted a tenant ID from the request, so we…"). Don't name tenants, endpoints, vulnerability counts or chain IDs. Check what your employment agreement lets you say about the employer and product.
4. **No invented numbers.** No load tests were run, so there are no latency, throughput or percentage figures. Talk about impact in words (see section 8).
5. **Status, in one honest line:** *"The service-to-service path is proven end to end on our sandbox cluster, and app teams like payments have run their flows through it. Connectors for Stripe and OpenAlex are built; running them against live providers and the human login path are the next phase."* Detail: Part 3, R0.

---

## 1. Your script

### 1.1 Intros by length

**30 seconds**
> I worked on Mobius Security Fabric, a zero-trust security platform for a multi-tenant system. Services used to trust
> whatever tenant ID the caller sent. We replaced that: services prove identity with mTLS, a central service resolves the
> real tenant, a policy decision point decides using SpiceDB and OPA, and every sensitive action gets a short-lived signed
> token. I owned the Java authorization service over SpiceDB and created the Go service that validates those tokens at the mesh.

**1 minute** (add this)
> On the Java side, I moved our permission model in SpiceDB from a flat access list to real relationships with inheritance and
> conditions. I also made writes to the permission graph themselves authorized, and closed a check-then-write race with an atomic
> SpiceDB precondition. I built the Kafka path for creating relationships asynchronously, and later secured it so the consumer
> re-verifies who sent each message. On the Go side, I created the Breath Validator: Envoy asks it about every protected request,
> and it binds the token to the calling service's identity, the route, the tenant and the current policy version. If Redis or a
> dependency is down, it fails closed. Everything is tested against real SpiceDB, Postgres, Redis and Kafka using Testcontainers.

**2–3 minutes:** use the four answers in 1.2, in order. Draw the section 3 diagram while you do "How does it work?"

### 1.2 The four answers

**Q: What is the project?**
> Mobius Security Fabric is a centralized security and authorization platform for a multi-tenant application. Its goal is that
> only authorized users and services can access specific resources or perform sensitive operations. It handles identity
> verification, permission checks, policy evaluation and secure service-to-service communication in one place.

*In your head:* an office building. Check the ID at the desk, check which company the person works for, check whether they may
enter that room, then hand them a pass that works for **one door, one time, for two minutes**.

**Q: What problem does it solve?**
> Before this, each service did authentication and authorization its own way. Some trusted the tenant ID or identity sent in the
> API request, so a caller could change a header and act as another customer. Permission logic was inconsistent and hard to
> change, because it lived in many services. We moved to a model where identity comes from a trusted source, and every permission
> decision is made centrally.

**Q: How does it work?** (five steps)
> 1. **Identity.** Users log in through Keycloak. Services are identified by SPIFFE IDs over mTLS, which Istio sets up automatically.
> 2. **Tenant resolution.** A service called Resolve looks up the caller's real tenant from trusted records, never from the request.
> 3. **Authorization.** The Policy Decision Point asks three things in parallel: SpiceDB for relationships, OPA for policy rules and
>    an entitlement check for plan/quota. If any says no, or any fails, the answer is deny.
> 4. **Token.** The STS issues a Breath Token: a signed JWT valid for about two minutes, for one action, for one caller.
> 5. **Enforcement.** Istio/Envoy checks the signature, the Breath Validator checks the token is bound to this caller, route, tenant
>    and policy version, and the Broker verifies it again, uses it up so it can't be replayed, then performs the operation.
>
> Stack: Java, Spring Boot, Go, gRPC, REST, SpiceDB, OPA, Kafka, Redis, PostgreSQL, Keycloak, Istio, Docker and Kubernetes.

*Who calls whom* (a common follow-up): the caller talks only to the **STS**. The STS calls Resolve, the Capability Registry and the PDP for it.

**Q: What did you work on?**
> My main contributions were the Java ACL service and the Go Breath Validator.

**ACL service (Java / Spring Boot)**
- Centralized authorization on SpiceDB: permission checks and relationship management between users, tenants and resources.
- Migrated the SpiceDB model from a flat access list to relationships with inheritance and conditions (Epic 9).
- Authorization checks before creating or changing relationships, with an atomic SpiceDB precondition that closes a race.
- ABAC: attribute-based conditions, using SpiceDB caveats.
- Tenant-specific grant APIs that can only hand out read/write access, never ownership.
- Built the Kafka consumer for asynchronous relationship creation, and later secured it so it re-verifies the sender's identity.
- Added a gRPC interface for the service's 44 REST endpoints.

**Breath Validator (Go / gRPC)**
- Created the service. Envoy calls it (ext_authz) before letting a request through.
- Token checks: type, maximum age, audience, and that the token's caller matches the SPIFFE identity of the actual connection.
- Redis: an early "already used?" check. The Broker does the atomic one-time consume.
- Resolve: confirms the calling service really belongs to the tenant named in the token.
- Policy epoch: rejects tokens minted before the latest permission change, so revocation takes effect in seconds.

**If there's time:** the Issuer Registry (which identity providers we trust, with suspend/retire), and the mesh filter that strips
identity headers clients could forge.

### 1.3 Understand it first: the four answers explained in simple words

Read this to *understand* what you're saying in 1.2, so you can answer follow-ups in your own words.

#### What is the project?
A company runs one platform used by many customer companies (tenants). Lots of small services (payments, AI agents,
blockchain and so on) do sensitive things. This project is a **security layer in front of all of them**. Before any
sensitive action happens, it answers three questions:

1. **Who are you?** (identity)
2. **Which customer do you really belong to?** (tenant)
3. **Are you allowed to do this exact action right now?** (authorization)

If all three answers are yes, it gives the caller a **one-time ticket** for that one action.

**Analogy:** an office building. Security checks your ID at the front desk, checks which company you work for, and checks
whether you may enter that room. Then you get a **visitor pass that works for one door, one time, for 2 minutes**.

Two terms worth adding when you explain it:
- **Zero trust:** no service trusts another just because it's inside the network. Every call must prove who it is.
- **Fail closed:** if anything is broken or unclear (a database is down, a policy is missing), the answer is **deny**, never allow.

#### What problem does it solve?
Before this project, each service did its own security checks, in its own way. Some services read the tenant ID straight
from the request, for example from a header like `tenantId: 123`. Anyone could change that value and act as another customer.

Three problems came from this:
- **Security risk:** if you trust what the caller says about itself, the caller can lie.
- **Inconsistency:** 10 services meant 10 different permission implementations, some with bugs.
- **Hard to maintain:** changing a rule meant changing many services.

**The fix in one line:** "Don't trust what the request says. Look it up from a trusted source, and make every permission
decision in one place."

**Good example to give:** "A request could carry someone else's tenant ID in a header, and the service would believe it.
We changed it so the tenant comes from a trusted lookup service called Resolve, and identity headers coming from outside
are stripped at the mesh."

#### How does it work? (who calls whom)
The caller only talks to the **STS**. The STS then talks to Resolve and the PDP on the caller's behalf. Interviewers often ask this.

```
Caller ──► STS ──► Resolve   (which tenant are you really?)
            │──► PDP       (allowed?)  ──► SpiceDB + OPA + Entitlement
            │
            ▼
      Breath Token (short-lived ticket)
            │
Caller ──► Istio/Envoy ──► Breath Validator (checks ticket) ──► Broker (checks again, uses ticket once) ──► provider
```

**Step 1: Identity**
- **Users** log in with **Keycloak**, a login server, and get a login token.
- **Services** have no password. Each one gets an automatic ID card called a **SPIFFE ID**, for example
  `spiffe://cluster.local/ns/payments/sa/payment-service`.
- They prove that ID with **mTLS**: both sides show certificates when they connect. Istio does this automatically.

**Step 2: Resolve (the "true tenant" lookup)**
- Resolve answers: "This SPIFFE ID (or user) belongs to which tenant?"
- The answer comes from Resolve's own records, **never from the request**. That is the fix for the problem above.

**Step 3: PDP (Policy Decision Point), the "judge"**

It asks three experts at the same time:

| Expert | What it checks | Simple example |
|---|---|---|
| **SpiceDB** | Relationships: who is connected to what | "Is Amol an editor of workspace X?" (based on Google's Zanzibar paper) |
| **OPA** | Rules written as code (Rego) | "Transfers above a limit need human approval" |
| **Entitlement** | Plan and quota | "Has this tenant used up its quota?" |

- **Deny overrides:** if any one of them says no, the answer is no. If any one of them errors, the answer is also no (fail closed).

**Step 4: STS mints the Breath Token**
- It is a **JWT**, a signed piece of JSON, signed with **ES256**.
- It is **short-lived**: 2 minutes by default, 60 seconds if it can only be used once.
- It is **narrow**: it names the exact action, resource, tenant and caller, and it carries the policy epoch.
- **Why short and narrow:** if it is stolen, it is almost useless. It expires fast, works for one action only, and works
  only for the service it was issued to.

**Step 5: Validate and execute**
- **Istio/Envoy** (the mesh) checks the signature first: a cheap, fast filter.
- Envoy then asks the **Breath Validator**, through a hook called **ext_authz**, for deeper checks.
- The **Broker** verifies the token **again** and then **uses it up**, so it can never be reused. Only after that does it
  call the outside provider.
- **Why check twice:** defence in depth. If the mesh is ever misconfigured, the Broker still protects itself.

#### What providers does the Broker call? (checked in code 2026-12-09)
The Broker can only call a **fixed list of operations written into its code**. There is no "call any URL" option, so adding a
provider means adding a new, reviewed file to `services/broker/internal/connectors/`.

| Provider | Broker shard | Operations | What it is |
|---|---|---|---|
| **Stripe** (payments) | financial | `stripe.retrieve_charge`, `stripe.retrieve_payment_intent`, `stripe.retrieve_refund`, `stripe.retrieve_balance_transaction`, `stripe.probe_credential` | **Read-only** lookups of payment records, plus a check that the stored Stripe key still works. Nothing creates charges or moves money yet. |
| **OpenAlex** (`api.openalex.org`) | knowledge | `openalex.get_work` | Fetches a research-paper record from a public academic database. |
| **Sandbox echo** | any (test) | `sandbox.echo` | A fake provider used to test the full token path without touching a real one. |
| **Blockchain** (via the Remote Signing Service) | chain | signing a transaction | The Broker forwards the request to the signing service, which checks the token again itself. That service currently refuses every request: its key vault isn't set up and no account is confirmed as its own. |

There are four shards (`llm`, `financial`, `chain`, `knowledge`), each running separately for one risk class. The **LLM shard has
no connector yet**.

**Why it's built this way (good interview point):**
- Every request goes to a host, method and path fixed in code, and callers can't change them.
- Request fields the Broker doesn't recognise are rejected, not quietly removed.
- Redirects aren't followed.
- Error messages never include the provider's response body or the credential.

So a stolen token can only ever trigger one of these few reviewed calls.

**What to say:**
> "The Broker executes through typed connectors, a fixed list of reviewed operations per provider: Stripe payment lookups on the
> financial shard, a research-data API on the knowledge shard, and blockchain signing through a separate signing service. Only the
> Broker holds the provider credentials."

> **Careful about status.** The October sandbox proof stopped at the fake echo provider. The Stripe and OpenAlex connectors were
> added on 4–7 December; whether either has run against the real provider on the cluster isn't confirmed. Say "the connectors are
> built", not "they're live". If asked: *"End to end is proven for service-to-service in our sandbox: minting, validation,
> one-time use and replay rejection. Typed connectors for Stripe and OpenAlex are built; running them against the live providers
> and the human login path are the next phase."*

#### What did you work on? (each bullet explained)

**ACL service (Java / Spring Boot).** The existing permissions service. Other services call it to ask "can X do Y on Z?"
and to record "X is now an owner of Z." Behind it is SpiceDB.

- **Centralized authorization using SpiceDB.** SpiceDB stores permissions as relationships, like a graph:
  `workspace:42#owner@user:amol`. A check walks that graph: "Amol owns the workspace, the document is inside the
  workspace, so Amol can edit the document." These are called **parent arrows**.
- **Authorization before creating or modifying relationships** (stories 6.2 and 6.9).
  - *The bug:* anyone who called "create relationship" could make themselves an **owner** of anything. The service wrote
    what it was told without checking.
  - *Your fix:* before writing, check the caller is allowed to attach things there (`requireMayAttach`).
  - *Strong detail:* you also closed a **race condition**. Checking and then writing in two steps leaves a gap where two
    requests can both pass. You used a SpiceDB **precondition**: "write this only if no owner exists yet"
    (`OPERATION_MUST_NOT_MATCH`), which happens atomically in one step.
- **ABAC.** RBAC asks "are you an admin?" ABAC asks "are you an admin **and** is the request from region X **and** is the
  amount under Y?" In SpiceDB these conditions are **caveats**. If SpiceDB answers "it depends" (CONDITIONAL), the code
  treats that as **deny**.
- **Tenant-specific grant APIs.** Give or take away access inside one tenant, safely. Only read/write grants get written,
  so the API can't be abused to hand out ownership.
- **Kafka consumer for relationship creation** (you built it, then secured it):
  - *Why Kafka:* some callers need to create many relationships without waiting for each write. They drop a message on a
    Kafka topic, and your consumer writes it to SpiceDB in the background. The caller is faster, and if SpiceDB is briefly
    slow, messages wait in Kafka instead of failing. **Analogy:** posting a letter instead of standing at the counter.
  - *The security problem:* the consumer believed whatever the message said ("I am user X from tenant Y, make me owner of
    Z"). Anyone who could put a message on the topic could make themselves owner of anything.
  - *The fix (story 6.2):* verify identity when the message is read (ask Resolve, don't trust the message); run the same
    permission check as the REST API through one shared helper; retry temporary errors with `@RetryableTopic`, and drop and
    log permanent ones, since retrying would never change the answer.
- **gRPC.** gRPC is faster than REST/JSON and uses strict contracts (protobuf). Part of the ACL platform-alignment work.
- **SpiceDB model migration (Epic 9).** The old schema was a flat list: dozens of object types copied from one generic
  template, with no inheritance, and secrets modelled as grantable resources. You moved it to a proper model with
  relationships, inheritance and caveats.

**Breath Validator (Go / gRPC).** A small, fast service that Envoy asks, for every protected request, "should I let this in?"

- **Created the service** (story 2.5 is assigned to you).
- **JWT validation, expiry and caller identity.** It checks the signature and issuer, expiry and audience, and
  **caller binding**: the token names a caller, and the validator compares that with the **SPIFFE ID from the actual mTLS
  connection** (from the XFCC header Envoy adds). A stolen token used by a different service fails. It also checks the
  **request matches**: you can't take a "read" ticket and use it for "delete."
- **Redis replay check.** The validator does **not** use the token up. It only **peeks** (Redis `EXISTS`): "has this ticket
  already been used?" The one-time use (`GETDEL`, read and delete in one atomic step) happens in the **Broker**. *Why split it:*
  if the validator used the ticket up, the Broker would see it as already used and reject the legitimate request.
- **Resolve integration.** The validator asks Resolve: "Is this calling service really bound to the tenant written in the
  token?" It trusts **Resolve's answer, not the token's claim**. If Resolve is down, the result is an error, never an allow.
- **Policy epoch for revocation.** You can't "un-issue" a JWT, so a token minted a minute ago stays valid after a permission
  is removed. The fix is a version number for permissions, the **policy epoch**. When permissions change, the PDP increases
  it; the validator keeps the latest epoch in a cache and rejects any token carrying an older one. Revocation works within
  seconds (the team measured about 2 seconds in the sandbox; say "we measured").

#### Follow-up questions to expect

| Question | Short answer |
|---|---|
| Why short-lived tokens and not sessions? | A stolen token expires quickly, and the services don't need to store sessions. |
| Why check the token twice? | Defence in depth: the Broker protects itself even if the mesh is misconfigured. |
| What happens if Redis or SpiceDB is down? | Deny (fail closed). It's safer to block a valid request than to allow a bad one. |
| SpiceDB vs. just a DB table? | Inherited permissions ("owner of folder means editor of file") are graph walks, and SpiceDB does them fast and consistently. |
| How did you stop the check-then-write race? | SpiceDB preconditions: the write fails atomically if an owner already exists. |
| What if the same Kafka message is delivered twice? | Kafka guarantees "at least once" delivery, so duplicates can happen. The write must be safe to repeat (idempotent): writing the same relationship twice gives the same result. |
| Why not retry forbidden messages? | Permission won't change on retry. Retrying would only clog the topic. |
| What's a DLT? | A dead-letter topic: where messages go after all retries fail, so someone can inspect them. |
| Why check identity at consume time, not at send time? | The queue can't be trusted. Whoever reads the message must verify it, because anything could have been written to the topic. |
| Sync or async: when do you pick which? | Sync when the caller needs the answer now (permission checks). Async when it can be done later and you want speed and resilience (bulk relationship creation). |

---

## 2. Glossary: one-line definitions to say in an interview

| Term | Definition |
|---|---|
| **Zero trust** | No one is trusted just because they are inside the network. Every request must prove who it is and what it's allowed to do. |
| **Keycloak** | An open-source login server for users. It checks a username and password (or SSO) and gives the user a signed login token. |
| **SPIFFE** | A standard ID card for services. Each service gets a unique name like `spiffe://cluster.local/ns/payments/sa/payment-service`, so services can identify each other without passwords. |
| **mTLS** | Mutual TLS: both sides show a certificate when they connect, so each one knows who the other is. The traffic is also encrypted. |
| **Istio / Envoy** | Istio is a service mesh: it puts an Envoy proxy next to every service. Envoy handles mTLS, checks tokens and routes traffic, so services don't have to do it themselves. |
| **Resolve** | Our service that answers "which tenant does this caller really belong to?" from trusted records. It never trusts the tenant ID sent in the request. |
| **PDP** | Policy Decision Point, the "judge." It takes who, what action and which resource, and answers allow or deny. |
| **OPA policies** | Open Policy Agent: security rules written as code (in a language called Rego). For example, "a payment above a limit needs human approval." |
| **Entitlement rules** | Checks on what a tenant has paid for or how much it has left. For example, "has this tenant used up its quota or plan limit?" |
| **STS** | Security Token Service. After the PDP says allow, it issues a short-lived signed token (the Breath Token) for that one action. |
| **Fail closed** | If anything goes wrong (a service down, a policy missing, an unclear answer), the system **denies** the request. It's safer to block a valid request than to let a bad one through. |
| **SpiceDB** | A permissions database that stores relationships like "Amol is owner of workspace X." It works out inherited access, for example owner of folder means editor of the files in it. |
| **Breath Token** | Our short-lived JWT ticket: valid for about 2 minutes, for one action, for one caller. If it's stolen, it's almost useless. |
| **Breath Validator** | The service Envoy asks before letting a request in. It checks the token's signature, expiry, caller, tenant and policy epoch. |
| **Broker** | The last gate before the real action. It verifies the token again, uses it up so it can't be reused, and then calls the provider. |
| **Policy epoch** | A version number for permissions. When permissions change, the number goes up, and tokens carrying the old number are rejected. That is how revocation works quickly. |
| **JWT** | JSON Web Token: a small piece of signed JSON. Anyone can read it, but nobody can change it without breaking the signature. |
| **Replay attack** | Capturing a valid token and sending it again. We block it by allowing each token to be used only once, tracked in Redis. |
| **ext_authz** | An Envoy hook: before forwarding a request, Envoy asks an outside service "allow or deny?" The Breath Validator is that service. |
| **Caveat (SpiceDB)** | A condition attached to a permission, checked at request time. For example, "allowed only from this jurisdiction." |
| **Precondition (SpiceDB)** | "Do this write only if this other relationship does (or doesn't) exist", checked atomically with the write. |

**One sentence that ties it together:**
> "Users log in through Keycloak and services prove identity with SPIFFE over mTLS. Resolve finds the real tenant, the PDP decides using SpiceDB, OPA and entitlements, the STS issues a short-lived token, and Istio/Envoy, the Breath Validator and the Broker check it. Everything is zero trust and fail closed."

---

## 3. Whiteboard: draw this in under a minute

**Simple version (start here)**
```
Caller ──► STS ──► Resolve   (which tenant are you really?)
            │──► PDP       (allowed?)  ──► SpiceDB + OPA + Entitlement
            ▼
      Breath Token (short-lived, one action)
            │
Caller ──► Istio/Envoy ──► Breath Validator ──► Broker (verify again, use once) ──► provider
```

**Detailed version (if they want more)**
```
User ─► Gateway(strip headers) ─► BFF ─► Keycloak
Workload ─mTLS─► STS ─► Resolve / CapReg(+Issuers) / PDP(SpiceDB+OPA+Ent) / Human Approval
                  └─► Redis SET NX jti ─► breath (ES256, ≤10m)
Workload ─breath─► Envoy jwt_authn ─► BreathValidator(ext_authz: sub=SPIFFE, aud, route,
                                       epoch, EXISTS jti, Resolve tenant==claim, issuer ACTIVE)
                 ─► Broker (verify again, GETDEL one-use, idempotency) ─► Vault ─► Provider
ACL (Spring) = only SpiceDB writer: check / typed grants / write-gate+precondition / Kafka verify-at-consume
```

**Talk track, left to right**
- **Edge:** strips any identity header a client could forge.
- **Identity:** Keycloak for people, SPIFFE for services, Resolve for "which tenant, really".
- **Decide:** the PDP combines relationships, rules and entitlements. The STS turns an allow into a short, narrow token.
- **Enforce:** the mesh checks the signature, the Breath Validator checks the binding, the Broker re-verifies and consumes.
- **Credentials:** only the Broker ever touches real provider credentials, and it can only make a fixed set of reviewed calls (Stripe lookups, OpenAlex, chain signing; see 1.3).

**Why check the token three times?** Defence in depth. The mesh is a cheap filter. The validator checks things the mesh can't
express (this caller, this route, this tenant). The Broker is the last step before money or keys move, so it doesn't trust the network.

---

## 4. Your work, explained ("tell me more about X")

Each item: what it is, why it mattered, how it works, and what they'll ask next.

### 4.1 Authorizing writes to the permission graph (ACL, STORY-6.9) ⭐ strongest Java story
- **Problem:** the "create relationship" API wrote whatever it was told. A caller could attach their resource under someone
  else's parent and inherit permissions, or make themselves owner.
- **Fix:** before writing, check the caller has `write` on the parent (`requireMayAttach`). The child is checked if it already exists.
  Detaching needs write on either end.
- **Race:** a check, then a write, leaves a gap where two requests both pass. The write carries a SpiceDB **precondition**
  ("only if no owner exists yet", `OPERATION_MUST_NOT_MATCH`), evaluated atomically with the write. A loser gets `409 NODE_ALREADY_OWNED`.
- **Follow-ups:** *Why not a distributed lock?* A precondition is atomic inside SpiceDB itself, with no lock service to run or fail.
  *Cost?* Extra fully-consistent reads on every write; correct for security, slower.

### 4.2 Kafka consumer for relationship creation (ACL) — you built it, then secured it (STORY-6.2)
- **Why Kafka:** bulk callers drop a message instead of waiting on each write. If SpiceDB is slow, messages wait instead of failing.
- **The security gap:** the consumer believed the identity written in the message, so anyone who could publish could grant themselves access.
- **Fix:** the identity in the message is only a *candidate*. The consumer verifies it with Resolve, then runs the **same** permission
  check as the REST path, through one shared helper.
- **Failures:** temporary (Resolve or SpiceDB down) → retry via `@RetryableTopic`. Permanent (forbidden, bad identity) → drop and log.
- **Follow-ups:** *Duplicates?* Kafka is at-least-once, so writes must be idempotent; SpiceDB `TOUCH` makes a repeat write harmless.
  *Poison messages?* A dead-letter topic after max retries, alert on its depth. *Remaining gap?* A message can't prove who
  published it; signed messages were deferred (ADR-0071).

### 4.3 Typed tenant grants (METACOM-3660/3969)
- **Problem:** the generic grant API wrote an exclusive `owner` relation on shared objects, so **only the first tenant could ever onboard**.
- **Fix:** a narrow API (`/v1/tenant-grant/grant|revoke|check`) that writes only read/write grants, never owner, on objects from
  an allowlist that's validated against the SpiceDB schema at startup. Grants are idempotent (`TOUCH`). Later extended to per-object patterns.
- **Follow-up:** *Why not add checks to the generic API?* A small, typed endpoint is easier to review, and the mesh can restrict who may call it.

### 4.4 ABAC with SpiceDB caveats (STORY-9.3, 9.4)
- **RBAC vs ABAC:** RBAC asks "are you an admin?" ABAC adds conditions: "…and from this jurisdiction, and under this amount."
- **How:** a caveat (`generic_abac`) stores the expected attributes on the grant. The check supplies the request's attributes, and it
  passes only if they match. Whole-organization grants were gated behind a jurisdiction caveat.
- **Key rule:** if SpiceDB answers "conditional" (attributes missing), we treat it as **deny**.

### 4.5 Migrating the SpiceDB permission model (Epic 9) — say this, it's often forgotten
- **Before:** a flat access list. Dozens of object types copied one generic template, with no inheritance and no conditions.
- **After:** computed permissions with hierarchy (`permission write = gwrite + owner + parent->write`: write on the parent means write on
  the child), ABAC caveats, a whole-org gate, a capability object with liveness, and approver grants.
- **Follow-up:** *How did you test it?* Against a real SpiceDB in Testcontainers, loading the real schema; mocks would hide schema bugs.
  *How do schema changes ship?* Only through a reviewed deploy-time job. You removed the runtime "write schema" endpoint (ADR-0077),
  because anyone who could call it could rewrite the authorization model.

### 4.6 gRPC on a Spring Boot REST service
- Wrote proto contracts for 44 endpoints, generated Java at build time, and ran a plain `io.grpc` Netty server on Java 21 virtual
  threads, with limits (message size, concurrent calls, HTTP/2 Rapid Reset cap). gRPC reuses the REST service code, and parity tests compare answers.
- **Follow-ups:** *Why virtual threads?* Handlers block on SpiceDB, JDBC and HTTP calls; virtual threads make blocking cheap.
  *Why not the grpc-spring-boot-starter?* Control over lifecycle and limits. *Idempotency?* Request fingerprint (SHA-256 of method, path, body, scope); same key and different body is a 409.

### 4.7 Breath Validator (Go) ⭐ strongest Go story
- **What:** a gRPC service Envoy calls (ext_authz) on every protected request.
- **Checks, in order:** token type and max age → body/route match (a "read" token can't be used for "delete") → token's caller equals
  the SPIFFE ID of the real connection → audience and capability → Redis "already used?" peek → policy epoch → Resolve confirms the
  caller belongs to the token's tenant → issuer is active (for user-delegated tokens).
- **Peek vs consume (great answer):** the validator only checks `EXISTS`. The Broker does the atomic `GETDEL`. If the validator used the
  token up, the Broker would see the legitimate request as a replay.
- **Outage vs bad token:** you fixed a bug where Redis/Resolve errors were reported as "bad token". Now an outage is an internal error and
  a bad token is a typed denial, which matters for clients and on-call.
- **Follow-ups:** *Why doesn't it verify the signature?* Istio's `RequestAuthentication` already does, and the service refuses to start
  unless mesh enforcement is confirmed. Be honest that a local JWKS check would be stronger. *What if the epoch cache is stale?* Older than
  30s → deny.

### 4.8 Issuer Registry (Go, STORY-3.7)
- Which identity providers we trust. A Postgres-backed state machine: PENDING → ACTIVE ↔ SUSPENDED → RETIRED, with an append-only
  transition log. The STS and Breath Validator refuse tokens from any issuer that isn't ACTIVE, so you can cut off a compromised
  provider instantly. (Suspend/unsuspend was added later by a teammate.)

### 4.9 Identity-header stripping (STORY-2.7)
- An Envoy filter inserted **first** at the gateway and every sidecar removes headers like `tenantId` and our own `x-mobius-*` identity
  headers, so a client can't forge them. You deleted the old code that read `tenantId` from the request, and moved idempotency keys off that header.

---

## 5. Stories for behavioural questions

**Which story for which question**

| If they ask… | Use story |
|---|---|
| "Tell me about a security problem you found and fixed" | 1 or 2 |
| "Tell me about a hard bug" | 7 (database race) or 4 |
| "A design trade-off you made" | 3 or 6 |
| "Changing something without breaking other teams" | 5 |
| "Feedback in code review" | 1 (multiple review rounds) |
| "Something you owned end to end" | Breath Validator (4.7) or Issuer Registry (4.8) |

Tell each one as **Situation → Task → Action → Result**, in about 90 seconds.

1. **Authorizing writes to the authorization graph** (STORY-6.9)
   - *Problem:* relation writes weren't authorized, so a caller could attach under another tenant's parent.
   - *Investigation:* traced the sync and Kafka paths and found that both trusted the request.
   - *Solution:* a write-permission check on the parent, the child-exists rule, detach on either end, and a precondition to close TOCTOU.
   - *Trade-offs:* extra fully-consistent reads per write, and batch semantics needed care. Review found deletable calls and a guard that refused owners, which I fixed across rounds.
   - *Outcome:* ADR-0050 accepted.
2. **The queue as an identity bypass** (STORY-6.2)
   - The Kafka path trusted the message body's identity. I resolved it through Resolve at consume time, retried only transient failures, and documented the remaining gap (ADR-0071).
3. **Multi-tenant onboarding broke on shared objects** (METACOM-3660)
   - The exclusive `owner` relation meant only the first tenant could onboard. I designed a typed grant surface that never writes owner, proved it against a real SpiceDB, and evolved it to per-object patterns.
4. **Distinguishing outages from bad tokens** (Breath Validator)
   - Redis and Resolve errors were surfacing as token rejections, which is misleading for clients and on-call.
   - I separated them: Internal for outages, typed denial for the token.
5. **Header trust removal without breaking callers** (STORY-2.7)
   - Stripping `tenantId` broke idempotency scoping and needed a verified-identity contract. I wrote the EnvoyFilter, deleted `TenantIdExtractor` and wrote the header standard. I also moved idempotency to global keys instead of trusting a header.
6. **Fail-open on revoke** (STORY-9.6)
   - Event-only projection would leave a revoked capability live in SpiceDB if the call was lost. I added a revision-polling reconciler alongside the synchronous projection.
7. **Concurrency bugs under READ COMMITTED** (idempotency race) **and two-lock races** (PBC-1771)
   - Both were found through CI flakiness or explicit race tests and fixed with classification and binding.
8. **Redis Cluster plus TLS in Java** (cache-wrapper / Lettuce)
   - Topology refresh dialled pod IPs, so TLS hostname verification failed. I bumped Lettuce and set the correct TLS properties.

---

## 6. Technical Q&A

### 6.1 Architecture talking points

- **Why microservices here:** they are *separate trust boundaries*, not about scale. The Broker holds credentials and nothing else may.
  The STS holds the signing key. Separation limits blast radius and lets the mesh enforce who may call whom.
- **Communication:** synchronous gRPC over mTLS for decisions. Kafka only where eventual consistency is acceptable.
- **Failures:** typed denials, outage ≠ bad token, readiness checks per dependency, a production profile that refuses to start with an unwired dependency.
- **Scale:** the services are stateless (state lives in Postgres/SpiceDB/Redis), so they scale horizontally. Brokers are sharded by risk class.
  Breath verification is offline (a JWKS cache). The hot spots are Resolve and SpiceDB fully-consistent reads.

### 6.2 Technical questions (45)

> Format: **Q** · *evaluating* · **A** · refs · ↪ follow-ups

**Architecture**

1. **Q: Walk me through the architecture.** · *system design communication* · **A:** Use the section 3 whiteboard: edge → identity → control plane → enforcement → broker.
   Emphasise *why* each boundary exists. · `CONTEXT.md` · ↪ What would you merge if you had to cut services? (Answer: Issuer Registry already lives inside the Capability Registry. Co-location is fine when the trust boundary is the same.)
2. **Q: Why short-lived tokens instead of sessions?** · *security reasoning* · **A:** Blast radius. Lifetimes are 2 min default, 10 min max, 60s one-use for high-risk
   (`services/sts/internal/tier/tier.go:19-28`). Bound to action, resource, caller (`sub`) and proof-of-possession (`cnf.x5t#S256`), so a stolen token is nearly useless.
   · ↪ How do you revoke before expiry? (Policy epoch: a token below the current epoch is rejected. Plus the replay-key absence check, `TOKEN_REVOKED`.)
3. **Q: Why does the Broker verify the token again if the mesh already did?** · *defence in depth* · **A:** The Broker is the last hop before money or keys move.
   It must not depend on mesh config being right. It also *consumes* one-use tokens atomically (GETDEL). · `libs/broker/jwt.go:77`
4. **Q: What does "fail closed" mean concretely here?** · **A:** An unwired dependency is `clients.Unavailable`, which denies. A stale OPA bundle or epoch cache (>30s) denies. A SpiceDB
   `CONDITIONAL_PERMISSION` denies. A missing replay key denies. · ↪ How do you stop fail-closed becoming an outage? (Readiness probes, distinct error codes, alerts on deny-reason rates, the production profile gate.)
5. **Q: What's the role of Resolve?** · **A:** The single authority for tenant/world. Callers send *candidates*; Resolve returns *verified*. ACL cross-checks that the candidate equals the resolved value. · ↪ Isn't Resolve a SPOF? (Yes, it's on the critical path. Mitigations: TTL cache plus Kafka invalidation, replicas. A Resolve outage returns 503, never allow.)
6. **Q: Monorepo or polyrepo, and why?** · **A:** A monorepo with `go.work` and a buf workspace. Cross-service contract changes are atomic, and CI gates (drift, conventions) run once. The cost is CI size and coupling.

**Java / Spring Boot**

7. **Q: How is the ACL service layered?** · **A:** Controller interface + impl → service → `AuthorizationServiceImpl` (SpiceDB gateway) + JPA/JdbcTemplate repositories + Redis `CacheOperation`. Kafka consumers call the same service methods.
8. **Q: Why both JPA and JdbcTemplate?** · **A:** JPA for simple entity CRUD and versioning tables. `JdbcTemplate` (`NodeRelationRepositoryImpl`) for bulk and custom queries where ORM overhead and N+1 risk aren't worth it. · ↪ How would you batch inserts in Hibernate? (`hibernate.jdbc.batch_size`, ordered inserts, avoid IDENTITY ids.)
9. **Q: How did you add gRPC to a Spring Boot REST service?** · **A:** A plain `io.grpc.Server` bean (`GrpcServerLifecycle`) on `NettyServerBuilder` with a virtual-thread executor, max concurrent calls, message size limits, keepalive and an RST-frame cap. I didn't use grpc-spring-boot-starter, to control lifecycle and limits. A servlet-request adapter reuses identity code. · ↪ Why grpc-java 1.60.2? (`maxRstFramesPerWindow`, HTTP/2 Rapid Reset CVE-2023-44487.)
10. **Q: Why virtual threads for the gRPC executor?** · **A:** Handlers make blocking calls (SpiceDB blocking stubs, JDBC, Resolve HTTP). Virtual threads let blocking code scale without a huge platform-thread pool. · ↪ Pinning risk? (`synchronized` blocks around I/O pin carrier threads before Java 24. Prefer `ReentrantLock`, and watch JDBC drivers.)
11. **Q: How do Spring profiles control behaviour?** · **A:** Profile files set `mobius.grpc.enabled` (true in default, false in master), `acl.abac.*` flags, and the datasource choice via `@ConditionalOnProperty` (Postgres vs TiDB). · ↪ Risk? (Behaviour differs per environment, so test both profiles.)
12. **Q: How is exception handling done?** · **A:** `ApiException(AclError)` carries an HTTP status and numeric code. A thin `@RestControllerAdvice` handles unreadable bodies. On gRPC, HTTP statuses map to gRPC codes plus an `x-acl-error-code` trailer. · ↪ Improve it? (A full `@ControllerAdvice` with RFC 7807 problem details, and a consistent mapping table tested both ways.)
13. **Q: How did you implement idempotency for gRPC?** · **A:** `GrpcIdempotency.apply` mirrors `@GlobalIdempotency`. A missing key is a 400. The fingerprint is SHA-256 of method, path, canonical body and scope; a mismatch is a 409. Responses are stored as Base64 proto bytes, and replays carry a marker. The key is never logged. · ↪ Weakness? (The store fails open on a Redis outage and has no in-flight lock, so two concurrent first requests can both execute. Fix it with `SET NX` of an in-flight marker.)
14. **Q: Why move idempotency off the `tenantId` header?** · **A:** The mesh EnvoyFilter now strips `tenantId`, and idempotency-lib 0.0.4 scoped keys by it. I moved to global idempotency (lib 0.0.11) rather than fall back to an unverified header. The trade-off is that keys must be globally unique.
15. **Q: How are Kafka failures handled in the ACL consumer?** · **A:** `@RetryableTopic`. Transient errors (Resolve unavailable, store 503) are retried. Deterministic ones (forbidden, bad identity) are dropped and logged, because retrying won't change them.
    · ↪ Poison messages? (A DLT after max attempts. Alert on DLT depth.)
16. **Q: Why does Surefire fork a JVM per test class?** · **A:** Isolation of Spring context and Testcontainers state across integration classes. It's slower but deterministic.
17. **Q: How is code generation handled in the Java build?** · **A:** `protobuf-maven-plugin` generates Java at build time, so it isn't committed. buf only emits the merged swagger, and CI fails with a message naming what drifted.

**OOP / SOLID / patterns**

18. **Q: Show me SOLID in this code.** · **A:**
    - *SRP:* `NodeRelationWriteAuthorizer` only decides write authorization.
    - *DIP:* Go ports declared in the consumer (`pdp/internal/policy/inputs.go`).
    - *OCP:* new caveat attribute sources plug into `CompositeCaveatContextSource`.
    - *ISP:* the Capability Registry talks to ACL through a narrow `ACL` port with just register/retire.
19. **Q: Which design patterns?** · **A:**
    - Adapter (`GrpcServletRequests`)
    - Composite + Strategy (caveat sources)
    - Gateway (`AuthorizationServiceImpl`)
    - State machine (capability, issuer, approval lifecycles)
    - Cache-aside
    - Reconciler/control loop (projection)
    - Factory (IAM picks Keycloak vs Azure AD via `I*InstanceFactory`)
    - Null Object (`NoOp` entitlement; `clients.Unavailable`, a "deny object")
20. **Q: Where's a class you'd refactor?** · **A:** `NodeRelationServiceImpl` (~1000 lines). I'd split it into attach/detach command handlers, a versioning writer and a SpiceDB writer. The package restructure is tracked as METACOM-3665.

**REST / API design**

21. **Q: How did you design new endpoints?** · **A:** Contract-first. I filled in the API contract template (resource, command, state, event, policy, observability, idempotency) and passed a design-gate review before coding. I did this for ACL's 44 endpoints (METACOM-3662).
22. **Q: Why return 410 for the deprecated email endpoints instead of 404?** · **A:** 410 Gone says the resource *existed and is permanently removed*, which tells clients to stop retrying and to migrate. It is documented in OpenAPI with a pointer to the replacement (Keycloak-native email/OTP).
23. **Q: Why typed grant endpoints instead of one generic grant API?** · **A:** The generic API could write `owner`, the exclusive relation, which broke multi-tenant onboarding. A typed endpoint writes only `gread`/`gwrite`, on allowlisted objects validated against the schema at boot, and can be fenced by its own mesh AuthorizationPolicy.
24. **Q: How do you keep REST and gRPC behaviour identical?** · **A:** Both go through the same service methods. Parity tests (`GrpcHandlerParityTest`, `ListConstructsGrpcParity`) assert the same answer. I'm honest that full parity was still an open AC.

**Database**

25. **Q: How do you enforce "creator cannot approve" robustly?** · **A:** Three layers: the handler, then `SELECT … FOR UPDATE` with a content-hash predicate, then a DB `CHECK (approved_by <> created_by)`. The DB is the last line, so app bugs can't bypass it.
26. **Q: How do you make an audit ledger append-only?** · **A:** Triggers that raise on UPDATE/DELETE/TRUNCATE of `capability_transitions`.
27. **Q: Explain the raced-Reserve bug you fixed.** · **A:** The idempotency store used one `INSERT … ON CONFLICT DO NOTHING … UNION ALL SELECT`. Under READ COMMITTED, a concurrent uncommitted insert makes ON CONFLICT wait and then skip, while the SELECT's snapshot predates the other commit, so the statement returns zero rows. That was reported as Internal. I added `classifyAfterRace` to re-read and return `ErrInFlight` (Aborted) or the replay. · `libs/platform/idempotency/postgres.go` · ↪ Alternatives? (A SERIALIZABLE retry loop, or advisory locks.)
28. **Q: How do you avoid deadlocks?** · **A:** Lock rows in a deterministic order (Entitlement locks grants `ORDER BY`), and keep `Reserve`'s initial read unlocked so it doesn't invert Settle's lock order.
29. **Q: Why add indexes to the versioning tables?** · **A:** They never had them, and lookups by node/version scanned. I also gave them their own index names to avoid collisions. Deploy order mattered, so I wrote a backfill handover doc.

**SpiceDB / authorization**

30. **Q: Model "write the parent ⇒ write the child".** · **A:** `relation parent: dataverse` and `permission write = gwrite + owner + parent->write`. The arrow follows the relation.
31. **Q: What's a caveat and how did you use it?** · **A:** A CEL condition on a tuple, evaluated at check time with context. `generic_abac` stores `expected` on the grant, and the check supplies `provided`; it passes if `expected.isSubtreeOf(provided)`. Missing context gives CONDITIONAL, which we treat as deny.
32. **Q: How did you close the check-then-write race?** · **A:** A SpiceDB precondition (`MUST_NOT_MATCH owner`) in the same `WriteRelationships` call. SpiceDB evaluates it atomically, so if someone took ownership meanwhile, the write fails with `NODE_ALREADY_OWNED`.
33. **Q: Consistency choices?** · **A:** Fully consistent for security checks and gates (you can't approve on a stale graph). `minimize_latency` is acceptable for non-security reads. ZedTokens would give at-least-as-fresh semantics more cheaply.
34. **Q: Why remove the runtime schema-write endpoint?** · **A:** Anyone able to call it could rewrite the authorization model. Schema now ships via a reviewed deploy-time job. A read-only preview remains for tooling, and CI fails if code reintroduces a runtime write.

**Concurrency / Go**

35. **Q: How does the PDP get low latency with three inputs?** · **A:** A goroutine per input under `context.WithTimeout(budget)`, WaitGroup, mutex-guarded results, then deny-overrides combination. Latency is the max of the three, not the sum. · `orchestrator.go:824`
36. **Q: How does replay protection work across three services?** · **A:** STS `SET NX jti` with TTL; Validator `EXISTS` only (least-privilege Redis ACL, verified at boot); Broker `GETDEL` for one-use, which is atomic. · ↪ Redis Cluster concerns? (A single-key op is fine on cluster. Cluster forbids a non-zero DB, and the code refuses that.)
37. **Q: Describe the provisioning lease bug.** · **A:** Two independent locks (the approval CAS and the attempt lease) allowed a different, late approver to take the lease. Every caller then errored even though the connection was active. The fix binds the lease to the recorded approver and refuses others with `ErrApprovalAlreadyDecided`.

**Security**

38. **Q: How do you stop header spoofing?** · **A:** An EnvoyFilter `HeaderMutation` inserted *first* at the gateway and sidecar inbound strips legacy trust headers and both `x-mobius-*` namespaces. Code reads only candidates and re-verifies them with Resolve. A CI gate stops code reading any X-Mobius header the filter doesn't strip.
39. **Q: Why is it OK that the Breath Validator doesn't verify the signature?** · **A:** Because Istio `RequestAuthentication` runs first and does verify it. The validator refuses to start without a confirmation flag. I'd call that flag a weak guard, though. A self-check, such as verifying against the JWKS anyway or asserting the policy is present, would be stronger.
40. **Q: Why add `typ` and max-age checks?** · **A:** `typ=mobius-breath+jwt` prevents token confusion (another JWT from the same key used as a breath). Max age (`exp - iat ≤ 600s`, `iat ≤ now + 30s`) stops a mis-minted long-lived token from being accepted. I put them in shared `libs/broker` so every verifier applies the same rule.
41. **Q: How do you keep secrets out of the repo?** · **A:**
    - gitleaks on every PR/push range, plus a weekly full-history scan of all refs
    - a SHA-pinned binary
    - a self-test that plants a fake token to prove the scanner can still fail
    - `--redact`, with known historical findings baselined
42. **Q: Logging secrets?** · **A:** In Go, by type: `logging.Secret` renders `[REDACTED]` in every formatter. In IAM, masking-lib masks by key name. Type-based masking is safer, because a key-name heuristic misses renamed fields.

**Deployment / infra / testing**

43. **Q: How does code get to the cluster?** · **A:** A push to `dev` runs the conformance suite. If it's green, buildx bakes images, the workflow bumps the tag in the Helm chart repo (`k8s-files-master@security-fabric`), and Argo syncs. Charts live in another repo by decision: code here, deployment there.
44. **Q: How do you test against SpiceDB?** · **A:** Testcontainers `authzed/spicedb:v1.35.3`, loading the real `.zed`. Schema tests assert permissions, and integration tests drive REST/gRPC end to end.
45. **Q: What's the conformance suite?** · **A:** 50 spec tests in `tests/conformance/registry.yaml`. Each part is in-process, deployed or exercise. A skipped implemented test fails the run, and "mutants" prove the suite goes red. Many deployed parts are still pending, so be honest about it.

---

## 7. Scenario questions

- **The database goes down.**
  - Capability Registry / HAS / Entitlement: readiness fails, so pods are pulled from load balancing. The PDP's epoch store
    check fails, and decisions deny.
  - ACL: SpiceDB down means checks error, which is 503, not allow. Postgres down means writes fail. Redis cache down
    falls back to the DB. Idempotency-lib *fails open* on a Redis outage (a known gap).
  - *Improve:* Postgres HA (Patroni/managed), circuit breakers, alert on deny-reason=INPUT_UNAVAILABLE.
- **An external API (Resolve or a provider) is slow.**
  - PDP inputs run under a deadline budget, and a timeout denies with a typed reason.
  - The STS has `MintFinishBudget`. Resolve has a TTL cache.
  - *Improve:* hedged requests, per-dependency latency SLOs, bulkheads per broker shard (sharding already isolates risk classes).
- **10x traffic.**
  - Services are stateless, so scale horizontally with HPA.
  - The hot spots are Resolve, SpiceDB fully-consistent reads and the Redis replay store.
  - *Improve:* ZedToken consistency instead of fully consistent where safe, SpiceDB dispatch clustering, Redis Cluster
    (already supported), short-window decision caching keyed by (caller, capability, resource, epoch), and pre-minting where policy allows.
- **High CPU or memory.**
  - Go: pprof on the *admin port* (`libs/platform/adminserver`), so `go tool pprof http://pod:admin/debug/pprof/profile`. Metrics via OTel/Prometheus.
  - Java: JFR, async-profiler, heap dump, Micrometer.
  - Typical suspects: JSON canonicalization for fingerprints, Rego evaluation, large SpiceDB bulk checks.
- **Preventing duplicate processing.**
  - Idempotency keys with a body fingerprint (REST and gRPC).
  - SpiceDB `TOUCH` is idempotent.
  - Kafka at-least-once delivery means consumer writes must be idempotent.
  - One-use tokens are consumed with GETDEL.
  - Entitlement reservations are keyed by `decision_id` + request hash (same means replay, different means conflict).
- **Concurrent requests on the same resource.**
  - SpiceDB preconditions (optimistic).
  - Postgres `FOR UPDATE` with ordered locking (pessimistic).
  - A lease bound to the recorded approver.
  - Race classification in the idempotency store.
- **Slow API.**
  - Trace it via OTel spans per RPC. Check whether SpiceDB bulk checks are fully consistent and N items wide, whether there's an N+1 in JPA, or a cache miss.
  - *Improve:* batch, use consistency tokens, project read models.
- **A production bottleneck.**
  - Use RED metrics per RPC, then traces, then the deny-reason histogram, then dependency latency.
  - Remember that fail-closed systems turn slowness into *denials*, so watch deny rates, not just errors.

---

## 8. Tough questions, honest answers

- **"Is this in production?"**
  > "The service-to-service path is proven end to end on our sandbox cluster, and application teams like payments have run their
  > flows through it. Typed connectors for Stripe and OpenAlex are built; running them against live providers and the human login path are the next phase." Don't say more until you've confirmed
  > what's live and what you may share (Part 3, R9).
- **"Did you design the architecture?"**
  > "The overall design came from a planning phase before I joined the build. I designed within my components, and wrote the decision
  > records for write authorization, queued-message identity, typed grants and deploy-time-only schema changes, which went through a design review."
- **"What impact did it have? Any numbers?"**
  > No load tests were run, so don't give figures. Talk about impact in words: closed an ownership-takeover path, unblocked onboarding
  > of more than one tenant on shared objects, made revocation take effect in seconds instead of at token expiry ("we measured about 2s").
- **"What would you do differently?"**
  - Split `NodeRelationServiceImpl` (~1000 lines) into smaller command handlers.
  - The ACL idempotency library fails open when Redis is down and has no in-flight lock; I'd fix both.
  - Make the Breath Validator verify the signature itself too, rather than rely on a "mesh is enforcing" flag.
- **"What's the biggest weakness of the system?"**
  > Fail-closed makes a misconfiguration look like an ordinary denial, so it's hard to diagnose. And the token signing key is not in a
  > KMS yet, so there's no real key rotation.
- **"What did others build?"** The STS, Broker, PDP core, Resolve, Entitlement and BFF. Say it plainly; it makes your own claims more credible.
- **"Did you use AI tools?"** If you did, say so: "for scaffolding and boilerplate; I reviewed everything and can walk through any line."
  Then be ready to whiteboard the Issuer Registry states and the precondition logic without notes.

---

## 9. Questions to ask the interviewer

- How do your services authenticate each other today: mTLS, API keys, shared secrets?
- Where are authorization decisions made: in each service, a shared library, or a central service?
- How do you handle multi-tenancy: separate databases, row-level, or a tenant ID in every query?
- What does on-call look like, and how do you find out an authorization change broke something?
- What would success look like for this role in the first six months?

---

## 10. Last-minute checklist (one hour before)

- [ ] Say the 30-second intro once.
- [ ] Draw the simple whiteboard diagram from memory.
- [ ] Five steps: identity → resolve → decide → token → enforce.
- [ ] **Peek vs consume:** Breath Validator checks `EXISTS`; Broker does atomic `GETDEL`.
- [ ] **Race fix:** SpiceDB precondition, atomic with the write.
- [ ] **Kafka:** built it; secured it; temporary errors retry, permanent errors drop.
- [ ] **Policy epoch:** version number for permissions; old tokens rejected.
- [ ] **Fail closed:** anything broken or unclear → deny.
- [ ] Say "we" for the architecture and the ~2s/race results. No invented numbers.

---

# Part 2: Resume

**Project title:** Zero-Trust Authorization & Token Control Plane (Security Fabric) for a Multi-Tenant Platform

**One-liner:** A microservices security control plane combining SpiceDB relationship-based access control, OPA policy,
short-lived signed capability tokens and Istio mTLS to replace header-trusted, session-based authorization.

**Stack:** Java 21, Spring Boot, Spring Data JPA, Spring Kafka, Go, gRPC, Protocol Buffers (buf, protovalidate), grpc-gateway,
SpiceDB, OPA/Rego, PostgreSQL, Redis (Cluster), Kafka, Keycloak, HashiCorp Vault, Istio/Envoy (ext_authz, EnvoyFilter),
SPIFFE, Kubernetes, Helm, Docker, GitHub Actions, Testcontainers, JUnit 5, JaCoCo, OpenTelemetry, Prometheus.

**Your resume bullets (the version on your resume, updated 2026-12-09)**
- Developed a Go-based Breath Validator microservice using gRPC and Envoy ext_authz to validate short-lived JWT capability tokens against workload identity, tenant, route and policy epoch.
- Implemented a PostgreSQL-backed Issuer Registry with state management, lifecycle transitions and REST/gRPC APIs to manage trusted token issuers.
- Implemented Envoy identity-header sanitization and authored a verified-identity header standard, so authorization decisions no longer rely on caller-controlled identity headers.
- Built and extended bulk authorization APIs (bulk grant/revoke, bulk detach, bulk permission checks) in a Java Spring Boot ACL service over SpiceDB, and exposed them over gRPC, letting clients check or change many permissions in one call instead of one request each.
- Implemented Attribute-Based Access Control (ABAC) using SpiceDB caveats, enabling context-aware permission checks across individual and bulk authorization APIs.

*What changed and why:*
- **Bullet 3:** "standardized verified-identity propagation" became "authored a verified-identity header standard". The standard was still a proposal and hadn't been ratified, so "standardized" overstated it.
- **Bullet 4:** "improving authorization throughput and reducing client-side requests" became "letting clients check or change many permissions in one call instead of one request each".
  - Throughput was never measured; the ACL load-test ticket (PB-1731) is still To Do.
  - The SpiceDB bulk-check call itself predates you (added in 2024 by someone else). Your bulk work: grant/revoke, detach, the bulk cache, ABAC on the bulk endpoints, and gRPC.

### How to elaborate each resume bullet in an interview

For each bullet: what to say out loud (about 30 seconds), the deeper detail if they dig in, and the follow-up questions to expect.

#### Bullet 1: Breath Validator (Go, gRPC, Envoy ext_authz)

**Say:**
> "In our platform, every sensitive action needs a short-lived signed token called a breath, minted for one action. I built the service that checks that token at the mesh. Envoy calls it through ext_authz before any request reaches a protected service, and it answers allow or deny. It checks four bindings: the token's caller must match the SPIFFE identity of the real mTLS connection, the tenant must match what our Resolve service says, the route must match the action the token was minted for, and the token's policy epoch must be current. If any dependency is down, it denies."

**If they dig in:**
- **Order of checks:**
  1. token type and maximum age
  2. the request body matches what the token was minted for
  3. route mapped to an action (an unmapped route is denied)
  4. caller equals the SPIFFE ID from the XFCC header
  5. audience
  6. Redis "already used?" check
  7. policy epoch
  8. Resolve tenant check
  9. issuer is active
- **Only checks, never uses up:** the validator runs Redis `EXISTS`. The Broker runs the atomic `GETDEL`. If the validator consumed the token, the Broker would reject the real request as a replay.
- **Policy epoch:** you can't un-issue a JWT. When permissions change, the epoch number goes up, and the validator caches the latest one (refreshed every 2 seconds). Older tokens are rejected. If the cache is more than 30 seconds stale, it denies.
- **A bug you fixed:** Redis or Resolve outages were reported as "bad token". You split them: an outage is an internal error, and a bad token gets a typed denial. That matters for clients and for whoever is on call.

**Follow-ups:**
| Question | Answer |
|---|---|
| Why a separate service and not a library in each app? | One place to get it right, in any language. Apps behind the mesh don't re-implement token checks. |
| Does it verify the signature? | Istio's `jwt_authn` verifies it first. The validator refuses to start unless mesh enforcement is confirmed. Be honest that a local JWKS check would be stronger. |
| Why gRPC? | Envoy's ext_authz is a gRPC API, it's fast, and the contract is typed. |
| Latency? | It's on every request, so it's kept cheap: an epoch cache, one Redis `EXISTS`, one Resolve call with a timeout. Don't give numbers. |

#### Bullet 2: Issuer Registry (PostgreSQL, lifecycle, REST/gRPC)

**Say:**
> "Tokens for people come from identity providers like Keycloak realms. We needed one place that says which issuers we trust right now, so a compromised or retired provider can be cut off instantly. I built the Issuer Registry: a Postgres-backed state machine with an API, used by the STS before it mints and by the Breath Validator before it admits a token."

**If they dig in:**
- **States:** create → PENDING → ACTIVE ↔ SUSPENDED → RETIRED. RETIRED is final. Only ACTIVE counts as trusted.
- **Storage:** an `issuers` table plus a **transition ledger** recording every state change, so there's an audit trail. There's also an in-memory store for unit tests.
- **API:** `POST /security/v1/issuers`, `/activate`, `/retire`. It's a gRPC service with REST through grpc-gateway.
- **Fail closed:** in the clients, "not found" means not active, and a registry error means deny.
- Suspend/unsuspend was added later by a teammate. Say so if they ask.

**Follow-ups:**
| Question | Answer |
|---|---|
| How do you stop invalid transitions? | The state machine validates each one in code, and the write checks the current state, so two concurrent changes can't both apply. |
| Why a ledger table? | Who changed trust, and when, must be auditable. A plain `UPDATE` loses history. |
| Why not just a config file? | Revocation has to be instant and audited, without a redeploy. |
| What happens to tokens already issued by a suspended issuer? | The validator checks the issuer on every request, so they stop working immediately. |

#### Bullet 3: Identity-header sanitization

**Say:**
> "Some services trusted headers like `tenantId` straight from the request, so a caller could just set another tenant's ID. I wrote an Envoy filter that runs first at the gateway and at every sidecar and strips those headers, including our own identity headers, so nothing from outside can forge them. Services now get identity in two tiers: 'candidate', meaning the token signature was checked, and 'verified', meaning Resolve confirmed it. I also deleted the old code that read the tenant from the header."

**If they dig in:**
- Envoy `HeaderMutation`, inserted with `INSERT_FIRST` so no other filter sees the forged header.
- Side effect you handled: idempotency keys had been scoped by the `tenantId` header, so you moved them to global keys rather than keep trusting the header.
- A CI check fails the build if code reads an identity header that the filter doesn't strip.

**Follow-ups:**
| Question | Answer |
|---|---|
| Why strip at the mesh rather than in each service? | One place, enforced before any code runs. A service can't forget to do it. |
| What if a legitimate internal caller needs to pass a tenant? | It passes it as a candidate, and the receiver verifies it with Resolve. |
| How did you avoid breaking callers? | Callers that sent the headers got stricter answers, not wrong ones. The idempotency change was planned ahead. |

#### Bullet 4: Bulk authorization (Java, gRPC, SpiceDB)

**Say:**
> "Clients often need to check or change permissions on many resources at once, like a list page showing which items you can edit. Instead of one call per item, the bulk APIs take a list and answer in one request, using SpiceDB's bulk permission check. I built the bulk grant/revoke and detach endpoints, refactored the caching for bulk calls, extended attribute-based checks to the bulk endpoints, and added gRPC for all 44 endpoints, the bulk ones included."

**If they dig in:**
- Each item gets its own allow or deny. One denied item doesn't fail the whole batch.
- Checks are fully consistent, because security decisions can't run on stale data.
- The bulk detach bug: duplicate parent tuples in one SpiceDB write made it fail with a 500. You de-duplicated them before writing.

**Follow-ups:**
| Question | Answer |
|---|---|
| "How much did throughput improve?" | "We didn't benchmark it formally. The gain is structural: N round trips become one." Never invent a number. |
| Partial failure in a batch? | Per-item results for checks. Writes go to SpiceDB in one request, so they apply together or not at all. |
| Why gRPC for this? | Smaller payloads (protobuf), typed contracts, and HTTP/2 for many calls over one connection. |
| Limits on batch size? | Mention gRPC message-size limits, and that very large batches should be split. |

#### Bullet 5: ABAC with SpiceDB caveats

**Say:**
> "Role-based checks weren't enough. Some permissions depend on context, like 'allowed only in this jurisdiction'. I added attribute-based checks using SpiceDB caveats. When a permission is granted, the expected attributes are stored with it. At check time, the service supplies the request's attributes, and SpiceDB allows it only if they match. I wired this into both the single and bulk check APIs, and used it to gate whole-organization grants behind a jurisdiction condition."

**If they dig in:**
- The caveat is `generic_abac`: the grant stores `expected`, the check passes `provided`, and access is allowed if `expected` is contained in `provided` (`isSubtreeOf`).
- **Missing attributes:** SpiceDB answers CONDITIONAL ("it depends"), and the code treats that as **deny**.
- The attributes come from a trusted source (Resolve and the condition sources), never from caller-written fields.
- On review you closed an "owner bypass" in the whole-org gate, where an owner path skipped the caveat (STORY-9.4, PR #127).

**Follow-ups:**
| Question | Answer |
|---|---|
| RBAC vs ReBAC vs ABAC? | RBAC: by role. ReBAC: by relationship ("owner of the parent folder"). ABAC: by attributes ("in region X"). SpiceDB does ReBAC natively and ABAC through caveats. |
| Why not do ABAC in OPA? | OPA handles platform-wide rules. Caveats keep the condition on the grant itself, so it's checked in the same graph walk. |
| What's a caveat written in? | CEL, Google's Common Expression Language. |
| Where do attributes come from? | Trusted sources, never request fields. Otherwise ABAC would just be header trust again. |

**Other project bullets you can swap in** (all supported by git/Jira)
- Engineered a Spring Boot (Java 21) authorization service over SpiceDB. Added a write-authorization gate that checks permission on the parent node and re-asserts it atomically as a SpiceDB precondition, eliminating a check-then-write race.
- Designed a typed, allowlist-driven tenant-grant API that never writes exclusive ownership, unblocking multi-tenant onboarding on shared resources. Validated the allowlist against the authorization schema at startup.
- Built a Go gRPC Envoy ext_authz service that validates short-lived capability tokens: binding them to the caller's SPIFFE identity, route, tenant and policy epoch, with Redis-backed replay checks and fail-closed handling of dependency outages.
- Implemented a token Issuer Registry (Postgres-backed state machine with an audit ledger and REST/gRPC API) consumed by the token service and edge validator to revoke trust in an identity provider.
- Added a gRPC interface to 44 existing REST endpoints (proto contracts, build-time code generation, virtual-thread Netty server, request-fingerprint idempotency) with REST/gRPC parity tests.
- Built the Kafka consumer for asynchronous relationship creation in the ACL service, then secured it by re-verifying message identity at consume time, with retry topics for transient failures and drop-on-forbidden semantics.

**Experience bullets (individual contributions)**
- Owned feature development on the ACL authorization microservice (Spring Boot, SpiceDB, PostgreSQL, Redis, Kafka), including migrating it into the platform monorepo and holding an 80% JaCoCo line-coverage gate with Testcontainers integration suites.
- Authored architecture decision records and API contracts for write authorization, queued-message identity, typed grants and deploy-time-only schema changes. Each passed a design-review gate.
- Fixed concurrency defects in shared infrastructure: a PostgreSQL READ COMMITTED idempotency race, and a lease/approval double-lock race in a provisioning workflow.
- Hardened token verification across services (typ and maximum-age enforcement in a shared library), and added commit-range and full-history secret scanning to CI.
- Delivered Keycloak-backed IAM changes in Spring Boot: tenant suspension with realm-wide session revocation, user deactivation, and API deprecation with 410 semantics.

**ATS description**
> Backend/platform engineer on a zero-trust security control plane for a multi-tenant SaaS platform. Built and hardened
> Java Spring Boot and Go gRPC microservices for relationship-based authorization (SpiceDB), policy evaluation (OPA),
> short-lived JWT capability tokens, and Istio service-mesh enforcement (mTLS, ext_authz). Work spanned REST and gRPC API
> design, PostgreSQL schema and concurrency control, Redis replay protection, Kafka consumers, idempotency, Testcontainers
> integration testing, and CI/CD security gates.

**Keywords (all supported by the code):** Java, Spring Boot, Spring Data JPA, Hibernate, JdbcTemplate, Spring Kafka, Maven,
JUnit 5, Testcontainers, JaCoCo, Go, gRPC, Protocol Buffers, REST API, OpenAPI/Swagger, microservices, distributed systems,
authorization, RBAC, ReBAC, ABAC, SpiceDB, Zanzibar, OPA, JWT, OAuth2/OIDC, Keycloak, mTLS, SPIFFE, Istio, Envoy,
Kubernetes, Helm, Docker, PostgreSQL, Redis, Redis Cluster, Kafka, idempotency, concurrency control, optimistic locking,
state machines, HashiCorp Vault, OpenTelemetry, Prometheus, GitHub Actions, CI/CD, secret scanning, zero trust, fail-closed design.

**Do not put on the resume:**
- latency, throughput or percentage claims (none measured)
- "production traffic of X" (unknown)
- "designed the overall architecture" (it came from a separate planning engagement)
- "built the STS / Broker / PDP" (teammates did; you contributed to the PDP)

---

# Part 3: Reference (evidence behind Part 1)

Section numbers carry an **R** prefix. File paths are relative to the repo root.

## R0. End-to-end status in detail

**End-to-end status (checked in Jira and the committed evidence on 2026-12-08).** The repo's `AGENTS.md` and
   spec `status:` fields are **stale** on this point. Jira is the source of truth (MCE project).
   - **Proven:** the machine-to-machine breath path ran end to end on a sandbox cluster on **2026-10-07/08**
     (MCE-3163 / STORY-0.12, Done 2026-12-04; evidence in `docs/evidence/story-0.12/run-evidence.md`).
     - Real PDP decision over deployed SpiceDB + OPA.
     - STS mint.
     - Mesh `jwt_authn` + Breath Validator admit, which **peeked** (jti still in Redis).
     - Broker `GETDEL` consume.
     - Replay refused with `REPLAY_DETECTED`.
     - A concurrency race where **exactly one** request won the GETDEL.
     - Epoch bump propagation to the PEP of **~2 seconds** (matching the 2s refresh interval).
   - **Not proven in that run:**
     - The human path (BFF login → `initiating_human` delegation). The person-token path is still being turned on: MCE-4260 In Progress, and MCE-4148 "prove a mobius:iam breath end to end" To Do.
     - Forged-token rejection at the mesh.
     - A real provider call. The run terminates at a fake connector with `OPERATION_UNSUPPORTED`, by design. (Since then, read-only Stripe and OpenAlex connectors have been added, on 2026-12-04..07.)
     - Production-grade Redis credentials. The sandbox used `*_ALLOW_UNSCOPED_CREDENTIAL=yes-development-only`.
   - 19 defects were found in that run (5 service, 14 runbook) in `docs/evidence/story-0.12/findings.md`. S4 (PEP vs broker body shape) is still open.
   - **Since then:** application teams ran their own flows end to end on the MSF cluster in Nov 2026: TEDaaS demo (MCE-3996), payment service in local kind (MCE-3544), SAI/LoRa offer (MCE-3938), DSS (MCE-3916), customer API key through the marketplace courier (MCE-3721). The PDP chart's OPA policy has been filled (MCE-3700), so "the deployed PDP denies everything" is no longer true.
   - The ~2s epoch figure and "exactly one wins" are **team results, not yours**. You can cite them as system properties ("we measured…"), not as your achievement.

---

## R1. Project overview

### R1.1 The business problem (simple version)
Mobius is a multi-tenant platform: IAM, marketplace, AI agents, payments, blockchain. A security review gave
its login/token/authorization implementation a **NO-GO**. Services trusted identity values the *caller* wrote
(a `tenantId` header, a `platformId` claim), tokens were long-lived sessions, the SpiceDB permission model was a
flat access list, and services held raw provider credentials and keys.

**Security Fabric** replaces that with a *control plane*. Every sensitive action is:

1. **identified.** The workload is identified by mTLS/SPIFFE, and the human by a verified token.
2. **resolved.** The tenant and world come from an authoritative service, never from the request.
3. **decided.** A Policy Decision Point composes relationships (SpiceDB), rules (OPA) and budget (Entitlement).
4. **tokenized.** The STS mints a **breath**: a short-lived (2–10 min), single-purpose signed token for exactly one action.
5. **enforced.** The mesh, the Breath Validator and the Broker each re-check it.
6. **executed by a broker.** The Broker is the only component that may ever touch a real provider credential.
7. **evidenced.** Every step emits an audit event.

### R1.2 End-user versus system perspective
- **End user / tenant admin:** logs in through Keycloak, grants teammates access to resources, approves
  high-risk actions (human approval), and gets denied when not entitled.
- **System:** each service-to-service call carries mTLS identity, and each consequential operation carries a
  breath token bound to that caller, action, resource, tenant and policy epoch.

### R1.3 Technology stack (verified in code)
| Area | Technology | Where |
|---|---|---|
| New services | Go 1.25, gRPC, buf, protovalidate, grpc-gateway (REST), OpenAPI v2 | `go.work`, `buf.yaml`, `services/*/proto` |
| Java services | Java 21, Spring Boot 3.1.5 (ACL) / 3.5.14 (IAM), Maven wrapper | `services/mobius-acl-web/pom.xml:8-23`, `services/mobius-iam-service/pom.xml` |
| AuthZ store | SpiceDB (Zanzibar-style ReBAC), authzed Java client 0.6.0 and Go client | `services/mobius-acl-web/src/main/resources/spicedb-schema.zed` |
| Policy | OPA / Rego (sidecar to PDP) | `services/pdp/policy/mobius/authz/v1/decision.rego` |
| Identity | Keycloak (humans), Istio CA now / SPIRE in parallel (workloads, SPIFFE IDs) | `infra/mesh`, `infra/terraform/keycloak` |
| Relational DB | PostgreSQL (goose migrations in Go; JPA/Hibernate + JdbcTemplate in ACL) | `services/capability-registry/internal/store/migrations` |
| Cache / replay | Redis (go-redis UniversalClient; Lettuce via cache-wrapper-lib in Java) | `libs/replay/redis.go`, ACL `utils/CacheOperation` |
| Messaging | Kafka (ACL consumers, Resolve cache invalidation, IAM) | ACL `kafka/`, `services/resolve/internal/events/consumer.go:78` |
| Secrets | HashiCorp Vault (KV, response wrapping, planned PKI/Transit) | `infra/terraform/vault`, `infra/terraform/spire-vault` |
| Mesh | Istio: STRICT mTLS, AuthorizationPolicy, RequestAuthentication, EnvoyFilter, ext_authz | `infra/mesh/` |
| Observability | slog + explicit Secret masking, OpenTelemetry, Prometheus, pprof on admin port | `libs/platform/` |
| Testing | Testcontainers (Postgres, SpiceDB, Redis, Kafka, OPA, Keycloak), envtest, JaCoCo 80% gate | `services/*/tests`, ACL `pom.xml:656` |
| Delivery | GitHub Actions, docker buildx bake, Helm charts in `k8s-files-master`, Argo | `.github/workflows/go-services-ci.yml` |

### R1.4 Repository structure
```
docs/          specs (one file per story), ADRs (~85), standards, handover contracts, as-built evidence
services/      one dir per service (Go modules + 2 Java Maven projects)
libs/          shared Go modules: platform (observability, identity, idempotency), broker, replay, routemap...
infra/         mesh (Istio YAML), terraform (Vault/Keycloak/SPIRE), k8s, OPA conftest policy, Dockerfiles
deploy/local/  kind + Istio laptop replica rendering the real Helm charts
tests/         conformance suite (spec §25, 50 tests) and e2e scenarios
scripts/       CI guard scripts (spiffe convention, secrets, drift, topology)
```
It is a **monorepo with a Go workspace** (`go.work`): one `go.mod` per service, plus a buf workspace with one
proto module per service.

---

## R2. Architecture deep dive

### R2.1 Architectural style
**Microservices control plane on a service mesh, zero-trust, fail-closed.** It is not event-driven at its core:
the decision path is **synchronous gRPC**, because authorization needs an answer *now*. Kafka is used at the
edges, for cache invalidation (Resolve) and as a write fallback (ACL node-relation queue).

Each service follows a **hexagonal / ports-and-adapters** shape. Interfaces are declared where they are
*consumed* (for example `services/pdp/internal/policy/inputs.go:287-312`), and fakes back the unit tests while
real containers back the integration tests.

### R2.2 High-level system architecture
```mermaid
flowchart LR
  subgraph Humans
    U[User / Tenant admin]
  end
  subgraph Edge
    GW[Istio Ingress Gateway<br/>EnvoyFilter strips identity headers]
    BFF[BFF<br/>OIDC, cookies]
  end
  subgraph Identity
    KC[Keycloak<br/>humans]
    IAM[mobius-iam-service<br/>Java/Spring]
    RES[Resolve<br/>workload → tenant/world]
  end
  subgraph ControlPlane[Control plane]
    STS[STS<br/>mints breath JWT ES256]
    PDP[PDP<br/>SpiceDB + OPA + Entitlement]
    CR[Capability Registry<br/>+ Issuer Registry]
    HAS[Human Approval Service]
    ENT[Entitlement Service]
    ACL[mobius-acl-web<br/>Java/Spring → SpiceDB]
  end
  subgraph Enforcement
    BV[Breath Validator<br/>Envoy ext_authz]
    BR[Broker shards<br/>llm / financial / chain / knowledge]
  end
  subgraph Stores
    SDB[(SpiceDB)]
    PG[(Postgres)]
    RD[(Redis<br/>replay + cache)]
    VA[(Vault)]
    KF[[Kafka]]
  end
  EXT[External providers<br/>LLM, payments, chain]

  U --> GW --> BFF --> KC
  BFF --> STS
  STS --> RES & CR & PDP & HAS
  STS --> RD
  PDP --> SDB & CR & RES & ENT
  PDP --- OPA[OPA sidecar]
  CR -- liveness projection --> ACL --> SDB
  HAS -- approver grants --> ACL
  ACL --> RES
  ACL --> RD & PG
  KF --> ACL
  KF --> RES
  IAM --> KC
  RES --> IAM
  Caller[Workload with breath] --> BV
  BV --> RES & PDP & CR & RD
  Caller --> BR --> VA
  BR --> EXT
  ENT --> PG
  CR --> PG
  HAS --> PG
```
**How to explain it on a whiteboard, left to right:**
- **The edge** strips any identity header a client could forge.
- **Identity** answers "who": Keycloak for humans, SPIFFE for workloads, and Resolve for "which tenant/world does this belong to, authoritatively".
- **The control plane** answers "may they": the Capability Registry says what actions exist and are approved, the PDP decides, and the STS packages that decision as a breath.
- **Enforcement** checks the breath at the door: the mesh verifies the signature, the Breath Validator checks the binding, and the Broker verifies it independently and consumes one-use breaths.
- **The Broker** is the only holder of real credentials.

### R2.3 Component responsibilities
| Component | Responsibility | Why it exists |
|---|---|---|
| **Resolve** | SPIFFE ID (+ hints) → authoritative tenant / world / jurisdiction | Stops caller-supplied IDs from becoming trusted claims |
| **Capability Registry** | Versioned catalogue of actions; draft → pending → active lifecycle; two-person approval | A policy can only reference actions that a second human approved |
| **Issuer Registry** (inside Capability Registry) | Which token issuers are trusted (PENDING/ACTIVE/SUSPENDED/RETIRED) | Lets you cut off a realm/issuer instantly; STS and BV refuse non-ACTIVE |
| **PDP** | Composes SpiceDB + OPA + Entitlement → allow/deny + obligations | One place for decisions, fail-closed by construction |
| **STS** | Mints breath tokens (ES256 JWS) after PDP allow | Turns a decision into a short, bound, verifiable credential |
| **Breath Validator** | Envoy ext_authz: binds breath to caller, route, tenant, epoch, replay state | Protected services don't each re-implement token checks |
| **Broker** | Verifies breath itself, consumes one-use, executes via provider connector | Credential custody — only it reads Vault secrets |
| **Human Approval Service** | Approval requests, single-use consume, approver grants | High-risk actions require a human bound to an `intent_hash` |
| **Entitlement Service** | Budget ledger: reserve / settle / release | Economic limits at decision time |
| **mobius-acl-web** (Java) | REST/gRPC facade over SpiceDB: grants, relations, checks, typed grant surfaces | Owns the relationship graph and its write authorization |
| **mobius-iam-service** (Java) | Wraps Keycloak (and Azure AD) admin: users, roles, tenants | Existing service, hardened in place |

### R2.4 How components communicate
- **gRPC with mTLS** service to service. In mesh mode the sidecar terminates mTLS and the app reads the verified
  identity from the **XFCC** header (`libs/platform/identity/caller.go:44`). It reads the peer certificate first,
  then XFCC, and never the request body.
- **REST via grpc-gateway** for HTTP-facing services. The gateway dials its own gRPC server over loopback, so
  protovalidate also runs for HTTP calls (`services/sts/cmd/sts/main.go:446-465`).
- **REST (Spring MVC)** for the Java services, plus a **plain `io.grpc.Server`** in ACL.
- **Kafka** for asynchronous paths, **Redis** for replay state and caching, **Postgres** for ledgers.

### R2.5 Request lifecycle: the breath path (mint → enforce → execute)
```mermaid
sequenceDiagram
  autonumber
  participant W as Calling workload
  participant STS
  participant RES as Resolve
  participant CR as Capability Registry
  participant PDP
  participant HAS as Human Approval
  participant R as Redis
  participant Mesh as Envoy (jwt_authn)
  participant BV as Breath Validator
  participant BR as Broker
  W->>STS: MintBreathAuthority(capability, action, resource) over mTLS
  STS->>STS: caller identity from mTLS / XFCC
  STS->>RES: resolve actor → tenant, world
  STS->>CR: capability ACTIVE? action registered?
  STS->>PDP: Decide(...)
  PDP-->>STS: allow + permissions + obligations + policy_epoch
  STS->>HAS: approval required? look up / step-up
  STS->>STS: sign ES256 JWS (typ=mobius-breath+jwt, exp ≤ 600s)
  STS->>R: SET NX jti (TTL = time to exp)
  STS->>HAS: consume approval (after signing)
  STS-->>W: breath
  W->>Mesh: request + Authorization: Bearer breath
  Mesh->>Mesh: verify signature / iss / exp via JWKS
  Mesh->>BV: ext_authz Check
  BV->>BV: typ, max age, sub == XFCC SPIFFE, aud, route → action/resource
  BV->>R: EXISTS jti (peek, never consume)
  BV->>RES: tenant/world for this workload == claims?
  BV-->>Mesh: OK / deny
  Mesh->>BR: ExecuteOperation
  BR->>BR: verify JWS again (go-jose, ES256, kid via STS JWKS)
  BR->>R: GETDEL jti (one-use consume)
  BR->>BR: idempotency(tenant, key) → connector → provider
```
Code anchors:
- STS: `services/sts/internal/server/server.go:202-325`, `services/sts/internal/claims/assemble.go:277,515-600`
- BV: `services/breath-validator/internal/server/server.go:102-294`, `internal/policy/validator.go:169-350`
- Broker: `services/broker/internal/server/server.go:242+`, `libs/broker/jwt.go:77-169`

**Why three layers check the same token (defence in depth):**
- The mesh rejects forged tokens cheaply.
- The Breath Validator binds the token to *this caller and this route*, which the mesh cannot express.
- The Broker verifies again because it is the last line before money or keys move, so it must not trust the network path.

### R2.6 Data persistence
| Store | Owner | What |
|---|---|---|
| Postgres | Capability Registry | `capabilities` (PK `capability_id, version`), append-only `capability_transitions` (triggers block UPDATE/TRUNCATE), `issuers` + transitions |
| Postgres | Human Approval | `approvals`, `approval_approvers`, `approval_initiators` |
| Postgres | Entitlement | `meters`, `grants` (`CHECK consumed+reserved <= amount`), `reservations`, draws, events |
| Postgres (or TiDB) | ACL | `NodeRelation`, `NodePermission`, `NodeAccessibilityRequest` + `*Versioning` tables |
| SpiceDB | ACL (only writer) | Relationship tuples; schema `spicedb-schema.zed` (~90 definitions) |
| Redis | STS / BV / Broker | `jti` replay keys (SET NX / EXISTS / GETDEL) |
| Redis | ACL | Cache-aside existence cache for relations/permissions |

```mermaid
erDiagram
  CAPABILITY ||--o{ CAPABILITY_TRANSITION : "append-only ledger"
  CAPABILITY {
    text capability_id PK
    int version PK
    text state "draft|pending_approval|active|deprecated|revoked"
    text side_effect "read|write|consequential"
    text content_hash "SHA-256 of content"
    text created_by
    text approved_by "CHECK approved_by <> created_by"
    jsonb action_permissions "STORY-3.12"
  }
  ISSUER ||--o{ ISSUER_TRANSITION : ledger
  ISSUER {
    text issuer_url PK
    text state "PENDING|ACTIVE|SUSPENDED|RETIRED"
  }
  NODE_RELATION ||--o{ NODE_RELATION_VERSIONING : history
  NODE_PERMISSION ||--o{ NODE_PERMISSION_VERSIONING : history
  NODE_ACCESSIBILITY_REQUEST ||--o{ NODE_ACCESSIBILITY_REQUEST_VERSIONING : history
```
(Only the columns I verified are shown. ACL tables are drawn at entity level.)

### R2.7 Authentication and authorization model
- **Workloads:** SPIFFE IDs `spiffe://<trust-domain>/ns/<ns>/sa/<sa>`. The template is locked and CI-checked
  (`scripts/check_spiffe_convention.py`). STRICT mTLS is enforced mesh-wide (`infra/mesh/peer-authentication/mesh-default.yaml`).
- **Humans:** Keycloak tokens. Their issuer must be ACTIVE in the Issuer Registry.
- **Two-tier claims (ADR-0026):** `x-mobius-candidate-*` means the signature was checked and the value is *asserted*.
  `x-mobius-verified-*` means Resolve confirmed it. Every inbound listener strips both namespaces
  (`infra/mesh/identity-header-sanitization.yaml`, which you wrote).
- **ReBAC:** SpiceDB relations with parent inheritance (`permission write = gwrite + owner + parent->write`).
- **ABAC:** SpiceDB caveats (`generic_abac`: `expected.isSubtreeOf(provided)`), with OPA for rules.

### R2.8 Error handling and logging
- **Go:** typed deny reasons (`DENY_REASON_*`). gRPC codes separate "your token is bad" (PermissionDenied /
  Unauthenticated) from "a dependency is down" (Internal / Unavailable). You fixed a bug where outages
  were misattributed as bad tokens (commit `c12f658cc`).
- **Java ACL:** `ApiException(AclError.X)` from `error-spring-lib` with numeric codes (401000, 403003, 409008, 503005).
  `AclGlobalExceptionHandler` (`@RestControllerAdvice`) only handles `HttpMessageNotReadableException`.
  gRPC maps HTTP→gRPC status with an `x-acl-error-code` trailer (`server/GrpcCalls.respond`).
- **Logging:** Go uses `slog`, and secrets are masked by an explicit wrapper type, `logging.Secret`
  (`libs/platform/logging/logging.go:313`), rather than by key name. Java IAM uses `mobius-masking-lib`, which
  masks by key-name configuration. That contrast makes a good talking point.

### R2.9 Configuration and dependency injection
- **Go:** env vars, constructor injection in `main.go`, explicit wiring. An unwired dependency becomes a
  `clients.Unavailable` that **denies** (`services/sts/cmd/sts/main.go:242-293`). The production profile's
  `profile.Gate` refuses to start with an unwired dependency.
- **Java:** Spring profiles (`application-default.properties`, `application-master.properties`), `@ConditionalOnProperty`
  (Postgres vs TiDB datasource, ABAC flags, gRPC enabled), and `@Configuration` beans (`SpiceDbConfig`, `AbacCaveatConfig`, `GrpcServerLifecycle`).

---

## R3. End-to-end workflows (traced)

### W1. Permission check (ACL, Java) — "can user X read node Y?"
1. **Trigger:** a platform service calls `POST /v1/bulk-validation`.
2. **Receiver:** `NodePermissionControllerImpl.bulkValidationV2` (controller/impl, `:108`). It returns 403 if `isProhibited`.
3. **Identity:** `RequesterInfoUtil.getRequesterDetail` → `VerifiedRequestIdentity.resolve`. This reads only the
   `x-mobius-candidate-*` headers and POSTs them to Resolve via `HttpTenantResolver`. The resolved tenant
   must equal the candidate tenant, or the result is `IDENTITY_INTEGRITY_FAILURE`.
4. **Transform:** `AuthorizationServiceImpl.convertMapToBulkCheckPermissionRequestV2` (`:662-690`). The subject is
   `requesterType:requesterId`, and the resource is `nodeId_version_<frozen>_appVersion_platformId`.
5. **Store call:** `checkPermissionForGivenBulkResource` (`:499`) calls SpiceDB's experimental `bulkCheckPermission`
   with **fully consistent** reads. The caveat context comes from `CaveatContextSource` (ABAC).
6. **Failure:** `CONDITIONAL_PERMISSION` (a caveat that couldn't be evaluated) is treated as a **deny** (`:545`).
   A Resolve outage returns `RESOLVE_UNAVAILABLE`, which is a 503, not a 403.
7. **Response:** a per-item allow/deny list.

### W2. Node-relation create (ACL, Java) — attach a child resource under a parent ⭐ your work (STORY-6.9, ADR-0050)
```mermaid
sequenceDiagram
  participant C as Caller
  participant CTL as NodeRelationController
  participant S as NodeRelationServiceImpl
  participant A as NodeRelationWriteAuthorizer
  participant SDB as SpiceDB
  participant DB as Postgres
  participant RD as Redis
  C->>CTL: POST /v1/node-relation (@GlobalIdempotency)
  CTL->>S: createNodeRelationWithVersioning
  S->>S: verified identity (Resolve)
  S->>A: requireMayAttach(dto, requester)
  A->>SDB: CheckPermission(write on parent) fully consistent
  A->>SDB: ReadRelationships(child has any tuple?)
  A-->>S: AttachDecision or WRITE_FORBIDDEN
  S->>SDB: WriteRelationships(parent tuples, precondition MUST_NOT_MATCH owner)
  S->>DB: saveAll(NodeRelation + versioning)
  S->>RD: cache write
  S-->>C: 201 / 403 / 409 NODE_ALREADY_OWNED
```
- **The problem:** callers could write relationships into the permission graph *without the graph authorizing the
  write*, for example attaching their node under someone else's parent to inherit permissions.
- **The gate:** the caller must hold `write` on the parent. The child is checked only if it already has any
  tuple (D4: "a node exists if it has any tuple"). Detach needs write on *either* end (D5).
- **Check-then-write race:** between the check and the write, another request could claim ownership. This is
  closed by sending the assumption as a SpiceDB **precondition** (`OPERATION_MUST_NOT_MATCH owner`,
  `AuthorizationServiceImpl.java:296,431`). SpiceDB evaluates the precondition atomically with the write, so it
  acts as an optimistic-concurrency guard.
- **Batches:** `requireMayAttachAll` treats a parent created earlier in the same batch as satisfied, and memoizes store answers per request.

### W3. Node-relation via Kafka (ACL) ⭐ your work (STORY-6.2, ADR-0071)
1. A producer publishes to `${construct.acl.nodeRelationTopicV2}`.
2. `NodeRelationCreationV2Consumer.receiveV2` handles it.
3. The message body's identity is a **candidate**, not trusted. `VerifiedQueuedIdentity.verify` runs it through the
   same Resolve verification as HTTP and tags it `IdentityBinding.QUEUED_CLAIM`.
4. It then calls the **same** helper as the sync path, so the same `requireMayAttach` gate applies.
5. **Failure semantics:** `WRITE_FORBIDDEN` and identity failures are **dropped** (retrying won't change the answer).
   `RESOLVE_UNAVAILABLE` and store-unavailable (503005) are **retried** via Spring Kafka `@RetryableTopic`.
6. **Known limitation:** a queued claim never *binds* the principal to the caller, so the "self-rooted" exemption
   stays closed on the queue. A live principal publishing on behalf of another is narrowed but not eliminated.
   Producer-signed messages (ADR-0052) are deferred.

### W4. Typed tenant grant ⭐ your work (METACOM-3660/3969, ADR-0059)
- **The problem:** the generic path wrote an exclusive `owner` relation on shared objects like `account:wallets`,
  so **only the first tenant could ever be onboarded**.
- **The solution:** a narrow surface, `/v1/tenant-grant/grant|revoke|check` (`tenantgrant/TenantGrantService.java`).
  - It writes only `gread`/`gwrite`, never `owner` (`GRANTABLE_RELATIONS`, `:120`).
  - It uses `OPERATION_TOUCH`, so a repeated grant is idempotent (`:490`).
  - Objects come from a config allowlist, validated against the schema at boot (`SpiceDbSchemaFacts`).
  - METACOM-3969 added per-object patterns (`jobs/*#gread|gwrite`).
- **Caller control:** an Istio AuthorizationPolicy (`infra/mesh/tenant-grant-authz-policy.yaml`). No in-process caller identity is resolved, which is an honest trade-off to mention.

### W5. Breath validation at the edge ⭐ your work (STORY-2.5, created the service)
1. Envoy calls `Check` (`envoy_service_auth_v3`) on the Breath Validator.
2. It decodes the JWT **without** verifying the signature (`internal/server/jwt.go:34`, `extractUnverifiedClaims`).
   That is safe only because Istio `RequestAuthentication` already verified it. The service refuses to start unless
   `CONFIRM_MESH_ENFORCEMENT_ACTIVE=true`.
3. It checks `alg=ES256` and `typ=mobius-breath+jwt`, plus maximum age via `broker.CheckMaximumAge`
   (`libs/broker/jwt.go:169`, `MaxBreathLifetime=600s`). The typ/max-age checks are yours (MCE-4079).
4. It verifies body integrity, maps the route to a canonical action/resource (`libs/routemap`; unmapped routes fail closed),
   and checks that `sub` equals the XFCC SPIFFE ID, plus `aud` and the capability.
5. **Replay peek:** EXISTS on the jti. It never consumes; the Broker consumes. A missing key means TOKEN_REVOKED.
   A Redis error returns Internal, not a token error.
6. **Policy epoch:** the token's epoch must be ≥ the cached PDP epoch, refreshed every 2s. If the cache is older
   than 30s the check **fails closed**.
7. **Tenant/world isolation:** Resolve is asked about the XFCC workload, and the answer must equal the token's
   claims (yours, `c12f658cc`).
8. **Issuer:** for human-delegated tokens, the issuer must be ACTIVE in the Issuer Registry (yours, STORY-3.7).

### W6. Issuer Registry lifecycle ⭐ your work (STORY-3.7, PR #56)
- REST endpoints: `POST /security/v1/issuers` and `POST /security/v1/issuers/{url}/activate|retire|suspend|unsuspend`.
- State machine (`services/capability-registry/internal/lifecycle/issuer.go:47-53`):
  - create → PENDING
  - PENDING → ACTIVE
  - ACTIVE ↔ SUSPENDED
  - ACTIVE|SUSPENDED → RETIRED
- Storage: Postgres migration `00002_issuers.sql` plus a transition ledger, with an in-memory store for tests.
- Consumers: the STS (`clients/issuer.go`, only ACTIVE counts as active) and the Breath Validator (`issuer_client.go`).
  NotFound means "not active", and a registry error means deny.
- Suspend/unsuspend was added later by a teammate (METACOM-3412).

### W7. Capability approval and liveness projection ⭐ your work (STORY-9.6)
- **Approval integrity:** creator ≠ approver is enforced three times: in the handler, in SQL
  (`SELECT … FOR UPDATE` + content_hash predicate), and in the database (`CHECK (approved_by <> created_by)`).
- **Projection:** when a capability version becomes active or retired, the registry tells ACL
  (`/v1/execution-approval/versions/register|retire`) to write `capability_version:<id>|<ver>` liveness into SpiceDB.
  It does this two ways:
  - a **synchronous** best-effort call on each transition
  - a **revision-polling reconciler** (`internal/projection/projection.go:162,225`)

  Why both: a write that only happens on the event path *fails open on revoke* if the call is lost. The reconciler guarantees eventual convergence.

### W8. Execution-approver grants ⭐ your work (STORY-9.7, ADR-0048)
- `GrantExecutionApprover` / `RevokeExecutionApprover` in Human Approval (`internal/server/appoint.go`).
- The relation and object type are hard-coded constants, and writes go to an ACL endpoint dedicated to this,
  never the generic grant API. That narrowness is tested.
- Only the realm role `execution-approval-admin` may appoint. Self-appointment is refused in three places
  (handler, grants path, ACL controller).
- Known gap: the MFA `acr` claim is checked but its age is not (`APPROVAL_MAX_AUTH_AGE=0`).

### W9. Tenant suspend → revoke sessions ⭐ your work (IAM, Java, PR #36)
- `PUT /v1.0/tenants/{tenantId}/suspend` → `UserControllerImpl.suspendTenant` (admin tenant only) →
  `KCUserServiceImpl.suspendTenant` sets the realm disabled, then calls `realmResource.logoutAll()`.
- `POST /v1.0/users/{userId}/deactivate` authorizes, then calls `userResource.logout()` and disables the user. There is an Azure AD counterpart.
- **Later hardening by teammates (know it):**
  - The realm is taken from the verified `iss`, not an editable claim.
  - The Issuer Registry is suspended *before* Keycloak, so a partial failure still fails closed.
  - The cache is evicted after suspend.

---

## R4. Important classes and components

### Java — mobius-acl-web (your primary service)
| Class | Responsibility | Patterns / notes |
|---|---|---|
| `AuthorizationServiceImpl` | Gateway to SpiceDB: checks, writes, preconditions, caveats | Gateway/Adapter; wraps blocking gRPC stubs |
| `NodeRelationServiceImpl` (~1000 lines) | Relation create/detach with versioning, DB + SpiceDB + cache | Service layer; a refactor candidate (god class) |
| `NodeRelationWriteAuthorizer` | ADR-0050 gate: parent write, child-exists, detach either end | Policy object / guard; per-request memo |
| `VerifiedRequestIdentity`, `VerifiedQueuedIdentity` | Candidate → verified identity via Resolve | Same verification for HTTP and Kafka (DRY security) |
| `TenantGrantService` | Typed narrow grant surface | Allowlist + schema validation at boot |
| `SpiceDbSchemaFacts` | Parses the `.zed` schema at startup | Fail fast on impossible config |
| `GrpcServerLifecycle` | Plain `io.grpc.Server` on Netty with virtual threads, limits, RST cap | `SmartLifecycle`-style bean; avoids starter lock-in |
| `GrpcIdempotency` | Re-implements `@GlobalIdempotency` for gRPC | SHA-256 fingerprint (method, path, canonical body, scope) |
| `GrpcServletRequests` | Adapts gRPC metadata into an `HttpServletRequest` proxy | Adapter, so identity code is reused unchanged |
| `CompositeCaveatContextSource` + `ConditionAttributeSource` / `JurisdictionAttributeSource` | ABAC caveat context | Composite + Strategy; TTL cache for Resolve/OPA |
| `CacheOperation` | Redis cache-aside for existence checks | Cache-aside |
| `NodeRelationCreationV2Consumer` | Kafka listener → same helper as sync path | `@RetryableTopic` retry/DLT semantics |
| `SpiceDbConfig`, `DatabaseConfig`, `TidbConfig`/`PostgresConfig` | Wiring | `@ConditionalOnProperty` datasource selection |

### Go — key types
| Type | Where | Role |
|---|---|---|
| `Orchestrator.Decide` / `gather` | `services/pdp/internal/policy/orchestrator.go:251,824` | Parallel fan-out to 3 inputs under a deadline; deny-overrides |
| `ActionPermissionMap.Resolve` | `services/pdp/internal/policy/actionpermission.go:107` | Capability-record mapping beats config (your STORY-3.12) |
| `Assembler.Assemble` | `services/sts/internal/claims/assemble.go:277` | Ordered checks before minting |
| `policy.ValidateBreathToken` | `services/breath-validator/internal/policy/validator.go:169` | Validator rule chain (yours originally) |
| `broker.CheckMaximumAge` | `libs/broker/jwt.go:169` | Shared age rule (yours, MCE-4079) |
| `replay.Open` | `libs/replay/redis.go` | Redis standalone/cluster/sentinel, TLS, least-privilege verify |
| `idempotency.classifyAfterRace` | `libs/platform/idempotency/postgres.go` | Your race-classification fix |
| `logging.Secret` | `libs/platform/logging/logging.go:313` | Masking by type |

### Java — mobius-iam-service (your changes)
- `EmailVerificationControllerImpl`: deprecated, every method returns **410 Gone**, documented with OpenAPI `@ApiResponse(410)`.
- `KCUserServiceImpl.suspendTenant` / `deactivateUser`: session revocation.
- `KCRoleServiceImpl.persistBatchRole`: `POST /v1.0/roles:batch?productId=`, base roles for purchased product listings.
- Logging switched to `mobius-masking-lib` 1.0.4, which masks by key configuration.

---

## R5. Technology deep dives (why, where, how, alternatives, trade-offs)

**SpiceDB (Zanzibar ReBAC)**
- *Why:* permissions are a *graph*: tenant → dataverse → entity, with inheritance via `parent->write`.
  A flat ACL table cannot express "anyone who can write the parent can write the child" without denormalising.
- *How it works:* you store tuples (`entity:123#parent@dataverse:9`). The schema defines permissions as
  set algebra over relations and arrows. Checks walk the graph, and consistency is chosen per request
  (`minimize_latency` vs `fully_consistent` vs at-least-as-fresh ZedToken). Caveats are CEL expressions
  evaluated with context at check time.
- *Alternatives:* OpenFGA, Ory Keto, Cedar/AVP, a hand-rolled SQL ACL, OPA-only.
- *Trade-offs:* fully consistent reads cost latency (ACL uses them for checks *and* write gates; that is
  correct for security but slower). Schema migration is risky, so it was moved to deploy-time only (ADR-0077, your METACOM-4075).

**OPA / Rego**
- *Why:* attribute rules (jurisdiction, risk, obligations like one-use, step-up MFA) are better as declarative policy than as code.
- *How:* a sidecar to the PDP. The bundle carries an epoch, and a stale bundle denies.
- *Trade-off:* two policy languages (zed + Rego) to keep coherent. The PDP passes OPA *Resolve's* context, not the caller's (`withResolvedContext`), so Rego never reads caller-written attributes.

**gRPC + protobuf + buf + protovalidate + grpc-gateway**
- *Why:* strongly typed internal contracts, a single source of truth producing Go stubs, REST and OpenAPI, and request validation declared in the proto.
- *Your Java angle (METACOM-3663/3664/3666):*
  - authored protos for ACL's 44 REST endpoints
  - generated Java at build time with `protobuf-maven-plugin` instead of committing it
  - stood up a plain Netty gRPC server with virtual threads
  - added a CI drift gate on the swagger
- *Trade-off:* the gRPC surface shares business logic with REST through a servlet-request adapter. That is pragmatic but couples gRPC to servlet abstractions.

**Spring Boot (ACL / IAM)**
- *Used:*
  - Spring MVC controllers with an interface + impl split
  - Spring Data JPA plus `JdbcTemplate` custom repositories
  - spring-kafka `@KafkaListener` / `@RetryableTopic`
  - `@ConditionalOnProperty` profiles and `@RestControllerAdvice`
  - springdoc OpenAPI, Micrometer/Prometheus, `@WithSpan` OTel
- *Interview hooks:*
  - why `JdbcTemplate` next to JPA: bulk and custom queries where an ORM is overhead
  - why one JVM per test class (Surefire `reuseForks=false`, `pom.xml:554`): Testcontainers state isolation
  - why Lettuce was pinned to 6.6.0 (`pom.xml:40-65`): 6.2.6's cluster topology refresh dialled pod IPs and failed TLS hostname verification

**Redis**
- **Replay store** (Go):
  - The STS writes the jti with `SET NX` and a TTL equal to the time to exp.
  - The validator only runs `EXISTS` (least privilege, verified at boot).
  - The Broker runs `GETDEL` to consume one-use tokens atomically.
  - Cluster mode goes through `redis.NewUniversalClient` (your PR #82 brought the validator onto it).
- **Cache** (Java): cache-aside existence checks. The trade-off is staleness versus SpiceDB as the source of truth, so security decisions are never served from the cache.

**Kafka**
- *ACL:* an async write path for node relations, with retry topics.
- *Resolve:* consumes IAM change events to invalidate its cache.
- The core decision path is deliberately synchronous.
- *Trade-off:* at-least-once delivery, so consumers must be idempotent. The ACL write uses `TOUCH` and preconditions.
- *Tech debt:* two near-identical consumer classes listen on the same topic (`NodeRelationCreationConsumer` and the V2 class).

**Postgres**
- *Integrity in the database, not just the app:*
  - CHECK constraints (`approved_by <> created_by`, `consumed + reserved <= amount`)
  - triggers making ledgers append-only
  - `SELECT … FOR UPDATE` with deterministic lock order (Entitlement locks grants `ORDER BY` to avoid deadlock)
- Migrations use goose in Go.

**Istio / Envoy**
- STRICT mTLS everywhere, AuthorizationPolicy per endpoint (you authored several), and RequestAuthentication (jwt_authn) for breaths.
- `ext_authz` delegates to the Breath Validator.
- EnvoyFilter `HeaderMutation` with `INSERT_FIRST` strips identity headers before any other filter (you authored it).

**Testcontainers / envtest**
- Integration tests run against real SpiceDB `v1.35.3`, OPA `1.4.2`, Postgres 15/16, Redis 7 and Kafka, not mocks. Mocks of SpiceDB would hide schema and consistency bugs.
- Your STORY-9.6 commit message literally says "prove ADR-0055's claims against a real SpiceDB, not a mock".

---

## R6. Design decisions and trade-offs

| # | Decision | Problem solved | Alternatives | Pros / cons | Production improvement |
|---|---|---|---|---|---|
| 1 | **Fail closed everywhere** (unwired dep → deny, stale epoch → deny, conditional caveat → deny) | A security system that fails open is worse than none | Fail open with alerting | + safe by default; − availability depends on every dependency, and misconfig looks like "denied" | Better operator diagnostics (the docs admit "nothing names the wiring") |
| 2 | **Short-lived breath tokens, not sessions** | Stolen long-lived tokens = long exposure | Opaque tokens + introspection; longer JWTs + revocation lists | + small blast radius, offline verify; − mint latency on every action | Token caching per (caller, action) window where policy allows |
| 3 | **Resolve as the only authority for tenant/world** | Caller-supplied IDs were trusted | Put tenant in token claims and trust signature | + one source of truth; − Resolve becomes critical path | Cache + Kafka invalidation (exists), multi-replica, SLOs |
| 4 | **Check + precondition for writes** (your ADR-0050) | TOCTOU between authz check and write | Distributed lock; serializable txn | + atomic in SpiceDB, no lock service; − only guards relations expressible as preconditions | — |
| 5 | **Typed narrow endpoints instead of generic grant API** (tenant-grant, execution-approval, economic-authority) | Generic API could write `owner` or anything | Fine-grained checks on the generic API | + reviewable, small blast radius, mesh-policy-able; − more endpoints | — |
| 6 | **Schema written only at deploy time** (your ADR-0077) | Runtime schema write = anyone with that endpoint can rewrite authz | Runtime API with auth | + change review via git; − slower schema iteration; preview endpoint kept | — |
| 7 | **Three independent token checks** | Network path cannot be trusted at the last hop | Single gateway check | + defence in depth; − duplicated logic → shared `libs/broker` (you consolidated max-age there) | — |
| 8 | **Parallel PDP inputs with deny-overrides** | Latency of 3 sequential calls | Sequential short-circuit | + latency = max not sum; − always pays for all three | Short-circuit cancel on first deny |
| 9 | **Monorepo + go.work + buf workspace** | Contracts drift between services | Polyrepo + published packages | + atomic cross-service change, CI gates; − big CI, coupling | — |
| 10 | **Testcontainers over mocks** | Mocks hide real behaviour | Mocks/in-memory fakes | + real fidelity; − slower CI, Docker needed | — |

**Concurrency examples to name:**
- PDP `gather` uses a goroutine per input, a WaitGroup, a mutex-guarded map and `context.WithTimeout`.
- Entitlement uses `FOR UPDATE` with ordered locking, and classifies a lost insert race as replay vs conflict.
- Your `classifyAfterRace`: under READ COMMITTED, an `INSERT … ON CONFLICT … UNION ALL` read could return zero rows
  when racing another in-flight request. It was reported as Internal and now correctly returns `ErrInFlight`.
- Provisioning Controller (your PBC-1771): two separate locks (approval CAS and attempt lease) let a late approver
  take the lease, so callers got errors even though the connection reached `active`. The fix binds the lease to the recorded approver.
- ACL gRPC uses virtual threads (Java 21) as the executor.

**Technical debt and limitations:**
- The ACL idempotency lib fails open on a Redis outage and has no in-flight lock.
- Duplicate Kafka consumers on one topic.
- `NodeRelationServiceImpl` is ~1000 lines.
- The global exception handler is thin.
- ABAC flags default off, and gRPC is off in the master profile.
- The STS signing key is software-only and regenerated per boot (the KMS signer, STORY-5.6, is not built), so there is no real key rotation.
- The Breath Validator trusts the mesh for the signature, and the startup guard is a self-declared env var.
- Evidence goes to logs, because Chitra (the audit plane) does not exist yet.
- The IAM masking-by-key-config means the master profile only lists `tokenClientId`, a possible gap in email masking.
- `logoutAll()` logs out the entire realm.

---

## R7. Your contributions

### A. Directly supported by Git history (strong, claim confidently)
| Area | What | Evidence |
|---|---|---|
| **ACL migration** | Migrated `mobius-acl-web` into the monorepo (277 files, +28.6k) | `c2a046dd9`, PR #2, 2026-08-14 |
| **ACL SpiceDB modelling** | Owner relations, parent-hierarchy inheritance, new subject types, dedup of parent tuples (fixed a detach-bulk 500), table-name refactor, 80% coverage push | commits 2026-09-15..17 |
| **ACL ABAC** | `generic_abac` caveats declared on grant, resolved on check; covered bulk endpoints (STORY-9.3) | 2026-09-22 |
| **Whole-org grant gate** | Gated whole-organization grants behind the jurisdiction caveat; closed an owner bypass (STORY-9.4) | 2026-10-01, PR #127 |
| **Write authorization** | `NodeRelationWriteAuthorizer`, ADR-0050, precondition pinning (STORY-6.9) | 2026-10-26..28, PR #209 |
| **Queued identity** | Kafka message identity resolved at consume time, ADR-0071 (STORY-6.2) | 2026-11-16..18 |
| **Typed grants** | account-grant → tenant-grant, per-object grants, ADR-0059 (METACOM-3660/3969) | 2026-11-02..23 |
| **Domain types** | Economic authority (STORY-10.5), economic vocabulary (10.18), marketplace (METACOM-3534), `pi_records`, `sai_profile` | Oct–Nov |
| **ACL API modernisation** | Contract template + audit for 44 endpoints; protos; gRPC server; gRPC idempotency; build-time codegen; swagger drift gate (METACOM-3662..3694) | 2026-11-04..19 |
| **Schema safety** | Removed runtime schema write, preview-only surface, ADR-0077 (METACOM-4075) | 2026-11-20..27 |
| **Breath Validator** | **Created the service** (first gRPC ext_authz), validator, JWT, XFCC, epoch cache, tenant/world isolation, outage-vs-deny fix, k8s/mesh manifests, Redis cluster/auth via `libs/replay` | `3cadfea03` 2026-08-28 … `696d0df06` PR #82 |
| **Issuer Registry** | End-to-end: state machine, Postgres store, API, STS + BV clients (STORY-3.7) | `3c186dfea`, PR #56, +5.7k |
| **Capability / approvals** | Liveness projection + reconciler, execution-approval endpoint, authority seam (STORY-9.6); approver grant surface (STORY-9.7, ADR-0048); action→permission map in capability record (STORY-3.12) | Sep 29 – Oct 22 |
| **Header trust** | Identity-header sanitization EnvoyFilter; deleted `TenantIdExtractor`; verified-identity header standard (STORY-2.7) | 2026-09-24..25 |
| **Token hardening** | `typ` + maximum-age check in every breath verifier (MCE-4079) | 2026-12-02..03 |
| **Concurrency fixes** | Idempotency raced-Reserve classification; provisioning lease bound to approver (PBC-1771) | Oct 9, Sep 30 |
| **IAM (Java)** | Email signup/login deprecated → 410; session revoke on suspend/deactivate (#36); masking-lib logging; batch base roles for product listings | Aug 2026, Jul 2026 |
| **Security CI** | Secret scanning of commits and full history (gitleaks, pinned, self-test) (MCE-4076); SPIFFE guard fix | 2026-11-30..12-02 |
| **Standards / docs** | `breath-read-authorization.md` (accepted by design gate), ADRs 0044/0048/0050/0059/0071/0077, several handover contracts | — |

### A2. Confirmed in Jira: you are the assignee (checked 2026-12-08)
Jira (MCE project; the older PBC/METACOM keys map onto it) confirms **ownership**, not just authorship:
- **Breath Validator:** **2.5 EnvoyFilter-based PEPs: jwt_authn + ext_authz Breath Validator (MCE-3213)**, with its subtasks: scaffold & observability, gRPC server & 401/403 contract, core token validation, Resolve & Redis integration, k8s & mesh manifests. Also 3.4c "Breath Validator peeks, and only peeks" (MCE-3263) and PBC-1791 Redis cluster/auth.
- **Issuer Registry:** **3.7 Issuer registry (MCE-3235)**, with 5 subtasks (schema & data layer, APIs & state transitions, realm-provisioning integration, STS/BV validation, tests).
- **IAM:**
  - 1.13 session/token revocation on deactivate/suspend (MCE-3179)
  - 1.11 retire email-OTP login (MCE-3185)
  - 8.3 retire the legacy login facade, ROPC and refresh endpoints (MCE-3334)
  - 1.12 mandatory secret-redaction logging hook (MCE-3186)
- **Header trust:** 2.7 identity-header sanitization (MCE-3215) and 8.7 delete TenantIdExtractor (MCE-3337).
- **SpiceDB / Epic 9, the whole epic's core stories:**
  - 9.1 (MCE-3342)
  - 9.2 computed permissions with hierarchy traversals (MCE-3341), plus 5 subtasks
  - 9.3 generic_abac (MCE-3340)
  - 9.4 whole-org gate (MCE-3343)
  - 9.5 shadow-comparison cutover (MCE-3048)
  - 9.6 capability object (MCE-3350)
  - 9.7 approver grants (MCE-3420)
  - 9.x connection definition (MCE-3351)
- **ACL write authorization:** 6.9 (MCE-3419) and 6.2 Kafka (MCE-3323). Spike 0.8 read the V2 consumer (MCE-3159).
- **ACL platform alignment:** MCE-3559 and part 2 MCE-3694, covering contract template, protos, buf/CI gates, package restructure (MCE-3665, Done), gRPC server, and the /v1 conformance freeze (MCE-3667, Done). Also ACL migration (MCE-3160).
- **Typed grants / domain:**
  - MCE-3660 tenant grants
  - MCE-3969 per-object grants (a Bug: lease/job/receipt returned 403)
  - MCE-3693 PI records
  - MCE-3534 marketplace
  - 10.5 economic authority (MCE-3389)
  - 10.18 (MCE-3047)
  - 3.12 (MCE-3413)
  - 11.6 (MCE-3374)
  - MCE-3049 (canonical resource mapping for body-carried fields)
- **Schema safety:** 17.16 remove `/v1/schemas/create` (MCE-4075), 17.4 deny schema endpoints at the chart (MCE-4063), schema migration to the deployed cluster (MCE-3918/3919/3920).
- **Hardening:** 17.20 typ + max age (MCE-4079, Done). Also MCE-3957 breath-read analysis, which became the accepted standard.
- **Open / in flight:**
  - 17.17 secret scanning (MCE-4076, Code Review)
  - 17.2 echo demo off the public gateway + rotate the SpiceDB key (MCE-4061, Code Review)
  - **STS job grants:** MCE-4267 issue a job grant through the parent exchange (In Progress, branch `MCE-4267-job-grant-issuance`), MCE-4268 mint job-bound breaths (To Do), MCE-4269 revoke job grants (To Do)
  - 12.17 PI tenant-scoped DB credentials design gate (MCE-3014)
  - MCE-4176 schema-job pre-flight + drift detection
- **Before this program (MPH project, Jun–Aug 2026):**
  - ABAC in ACL (MPH-971)
  - acl-data-surface plus its integration and e2e tests (MPH-978/944/1021)
  - "Design architecture and flow diagram for acl-web" (MPH-1020)
  - the platform-lifecycle-consumer library for async operations, integrated into acl-web and payment-service (MPH-915/926/928)
  - platform logging SDK (MPH-843)
  - error-spring-lib / logging-lib / API versioning in acl-web and payment-service (MPH-873..878)
  - STAAS node types in ACL (MPH-859)

  This gives you a longer Java/Spring story: you owned acl-web *before* the security program too.
- **You confirmed (2026-12-09): you built the Kafka consumer for relationship creation** (`NodeRelationCreationV2Consumer`)
  in the pre-program ACL work. Git can't show this: ACL history arrived in this repo as a migration commit, so the
  original authorship lives in the standalone acl-web repo. You built the async path, and later (STORY-6.2) secured it by
  re-verifying identity at consume time.
- **No load-test numbers exist:** "Load testing of mobius-acl-web" (PB-1731) and the related tickets are still To Do. Don't quote throughput.

### B. Plausible, but confirm before claiming
- **MCE-3640 "STS: a breath for a person, minted by a shared workload" is assigned to you and Done**, but the
  code (METACOM-3651, ADR-0065) was committed by abhijeetTehra. Did you review, test or co-design it? Don't claim it as yours unless you did.
- **Bulk-closed tickets:** many of your tickets show the same 2026-10-15 15:41–15:56 update stamp, which looks like a board clean-up. The Done status is real, but the date isn't your completion date. Use the git dates.
- **Design authorship:** your ADRs record "decisions pending @reviewer" and "design-gate rulings". Did you propose the design, or implement a design someone else ruled on?
- **AI assistance:** the STORY-3.7 squash commit carries an AI co-author trailer, and the repo vendors agent skills.
  That's fine and increasingly normal, but **be ready to explain every line you claim**. Interviewers will probe the Issuer Registry state machine and the precondition logic.
- **The `mobius-acl-web` pre-history** (2025 commits such as "validation param") came from the standalone repo. Were you on ACL before the program?
- **Production impact:** is ACL deployed with your write-gate live in dev or prod? Do you know any real traffic or tenant numbers you are *allowed* to share?

### C. Not yours: don't claim these
- STS minting and JWT signing, `libs/replay` core (sudharshanraju-c)
- Broker and `libs/broker` core (durga-prasad), though you added `CheckMaximumAge` to it
- PDP orchestrator core (durga/Ashutosh/sudharshan); you added STORY-3.12 and Rego rows
- Entitlement Service, Resolve, BFF, toolchain/observability baseline (`libs/platform` scaffolding by alokn)
- `VerifiedRequestIdentity` / `HttpTenantResolver` in ACL (abhijeetTehra, STORY-1.8). You *deleted* the old `TenantIdExtractor` and built on it
- Issuer suspend/unsuspend (AmanGour214)

---

## R8. Production readiness assessment

**Exists today**
- **Deployment:** Helm charts per service and Argo. CI deploys only if the conformance suite is green. There is a local kind replica rendering the real charts.
- **Health:** liveness/readiness per dependency, on a separate admin port with pprof and `/metrics`.
- **Observability:** OTel traces and metrics on every RPC (StatsHandler), slog with type-based secret masking, a span attribute allowlist. Java uses Micrometer and `@WithSpan`.
- **Security:**
  - STRICT mTLS, per-endpoint AuthorizationPolicies, header stripping
  - short-lived tokens with replay protection
  - a least-privilege Redis role verified at boot, TLS required unless explicitly opted out for dev
  - secret scanning
- **Testing:** unit tests with fakes, Testcontainers against real deps, envtest for the controller, the conformance suite with mutation proof, and a JaCoCo gate in Java.
- **CI guards:** about 30 repo guards (SPIFFE convention, contract drift, deployed topology, no runtime schema write, unstripped headers).

**Missing or weak (recommendations)**
1. **End-to-end coverage gaps.** The machine-to-machine path was proven in a sandbox (Oct 2026), and app teams ran their flows on the MSF cluster in Nov. Still missing:
   - the human/BFF delegation path (MCE-4260, MCE-4148)
   - mesh forged-token tests
   - a real provider call in the proof (Stripe read-only and OpenAlex connectors were added 2026-12-04..07; a live run against them is unconfirmed)
   - scoped Redis credentials instead of the dev-only opt-outs
   - open finding S4 (PEP and broker disagree on the request body)
2. **Signing keys:** software key regenerated per boot, no KMS, no rotation (STORY-5.6). Needs a KMS/HSM signer, kid rotation with JWKS overlap, and key ceremony docs.
3. **Audit plane:** evidence goes to logs, and Chitra is not built. Needs a tamper-evident (hash-chained) evidence store.
4. **Entitlement:** the PDP defaults to the NoOp, which allows everything.
5. **Idempotency (Java lib):** fails open on a Redis outage, with no in-flight lock.
6. **Go unit tests in CI:** the old `ci-code.yml` was deleted. Confirm the external workflow runs `go test -race` on every service.
7. **Operational diagnosability:** fail-closed misconfig looks like an ordinary denial. Add a startup self-test and distinct alerts per deny reason.
8. **Breath Validator:** relies on an env-var claim that the mesh verifies signatures. Add a cheap local JWKS verification or a policy-presence check.
9. **Infra as code gaps:** Redis/KMS Terraform is documented but absent, and the SPIRE Vault Terraform doesn't apply to the current Vault.
10. **Capacity:** no load tests or SLOs found. Define p99 budgets for mint and Check, and load-test SpiceDB fully-consistent bulk checks.

---

## R9. Questions to confirm with yourself before interviews

1. ~~Assigned owner?~~ **Answered by Jira:** you are the assignee on 2.5 (Breath Validator), 3.7, Epic 9's core stories, 6.2/6.9 and the ACL alignment stories. Still open: MCE-3640 is assigned to you, but a teammate committed the code. What was your part?
2. For ADR-0050/0059/0071/0077, did you **propose** the decision, or implement a ruling from the design gate or architect?
3. Is your ACL write gate **live in any running environment**? Can you name a real (sharable) impact, such as onboarding unblocked for N tenants?
4. How much of the STORY-3.7 Issuer Registry did you write versus generate with an AI assistant? Can you whiteboard its transitions and the Postgres store without notes?
5. Did you work on mobius-acl-web **before** this program (the 2025 commits)? That adds tenure to the Java story.
6. What are you **allowed** to say publicly about the employer, product and security findings?
