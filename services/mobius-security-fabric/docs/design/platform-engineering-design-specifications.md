# Platform Engineering Design Specifications

> Engineering Design First Principles for API Surface Modeling, Platform Extensibility, State, Events, Security, and Operability
> **Chief Architect Directive** — Issued by Chandra
> Mirrored from `Platform Engineering Design Specifications.docx.pdf` (added to the planning repo 2026-08-12) — verbatim content, reformatted as markdown.

**Purpose of this document:** a directive to move engineering away from backend solution development and toward platform surface design. Every API must become a durable, governed, idempotent, observable, event-emitting receptor surface. The backend may implement the surface; the backend must not define the surface around its own convenience.

## 1. Executive Directive

We are not building backend endpoints to solve today's use cases. We are modeling stable platform receptor surfaces: durable resources, lawful commands, explicit state transitions, idempotent execution, governed security, observable traces, and event emissions. The backend is allowed to implement the surface, but it is not allowed to define the surface around its own convenience.

This is now a design standard. Any team proposing a new endpoint must demonstrate that the endpoint is platform-shaped, not screen-shaped, not customer-shaped, and not workflow-fused. The team must prove that the endpoint can safely support retries, unhappy paths, events, security policy, future consumers, and future use cases.

> **Chandra's rule:** Do not let a developer hide a receptor inside backend code. The API surface itself must be a typed receptor: it receives intent, applies gates, moves lawful state, emits events, and leaves trace.

## 2. The Disease We Are Correcting

The recurring engineering mistake is that teams act as solution developers rather than platform developers — they look at the screen, workflow, or customer request and immediately build a backend function that satisfies that narrow case. That looks fast. It is not fast. It is deferred debt.

| Poor instinct | Platform instinct |
|---|---|
| What does this screen need? | What durable object, command, transition, event, and policy surface is being exposed? |
| Let us build an endpoint for this use case. | Let us model the reusable surface that many use cases can bind to. |
| The backend will figure it out. | The contract must declare state, idempotency, error behavior, security, and trace. |
| Just call the other services directly. | Emit canonical events and let subscribers react through governed contracts. |
| Add one more flag for this customer. | Use policy, workflow configuration, metadata envelopes, or extension hooks. |

## 3. Good API Surface vs. Bad API Surface

A poor API is a backend function wearing HTTP clothes. A good API is a stable platform contract.

| Dimension | Good platform API | Bad backend-shaped API |
|---|---|---|
| Object model | Acts on durable resources and stateful platform objects. | Acts on a scenario, screen, or special backend function. |
| State | State machine and transitions are explicit. | State is hidden in service code, booleans, or scattered flags. |
| Idempotency | Retry behavior is declared and safe. | Retries may duplicate rows, jobs, emails, charges, or workflows. |
| Unhappy path | Failure states and recovery actions are modeled. | Failure is an exception, log line, or vague error. |
| Events | State changes emit canonical events. | Downstream systems are called directly or query the database. |
| Security | Actor, tenant, scope, policy, and obligations are explicit. | Auth checks are scattered across handlers. |
| Observability | Command, state, event, policy, and trace are reconstructable. | Logs exist only for debugging. |
| Extensibility | New consumers bind to stable primitives. | New use cases require new custom endpoints. |
| Ownership | Boundary is strong and implementation is replaceable. | Internal service shape leaks into the contract. |

**The smell test:** if an endpoint name contains multiple verbs — `approveAndNotifyAndSync`, `createAndProvision`, `submitAndEmail` — the team is probably fusing workflow, state, notification, and side effects into one backend script.

## 4. Required Platform API Mental Model

Every platform surface must be understood across six layers: resource, command, state, event, policy, and observability. If a proposed endpoint cannot be placed cleanly into this model, it is not ready for implementation.

| Layer | Design requirement | Example |
|---|---|---|
| Resource surface | Durable nouns of the platform. | Application, Partner, Marketplace, Proposal, Contract, Workflow, Run, Task, Artifact, Event. |
| Command surface | Intentional requests to change something. | SubmitApplication, ApproveProposal, StartWorkflowRun, AttachEvidence. |
| State surface | Lawful lifecycle states and transitions. | `draft -> submitted -> under_review -> approved/rejected`. |
| Event surface | Facts emitted after important state changes. | `application.submitted`, `workflow.run.failed`, `policy.evaluation.completed`. |
| Policy surface | Security and governance decisions with obligations. | Allow, deny, require MFA, write audit, mask data, require approval. |
| Observability surface | Trace and causality across command, state, event, and side effects. | `request_id`, `command_id`, `correlation_id`, `causation_id`, `trace_id`. |

## 5. Design Diktats

1. Do not build endpoint-per-screen APIs. Screens change. Platform objects endure.
2. Do not build endpoint-per-customer APIs. Customer variation belongs in policy, configuration, workflow, or extension hooks.
3. Do not fuse state transition, workflow orchestration, notification, billing, audit, and external sync into one endpoint.
4. Every mutating API must have idempotency behavior. No exceptions.
5. Every important object must have explicit lifecycle states and lawful transitions.
6. Every important state change must emit an event.
7. Events and notifications must remain separate. An event is a platform fact. A notification is a delivery attempt.
8. Security decisions must be explicit and contextual. Avoid role checks buried inside handlers.
9. Logging is not enough. The platform must reconstruct causality through traces.
10. Backend implementation is not the platform contract. The contract must outlive backend refactors.
11. Custom behavior must enter through extension points, not one-off branches.
12. No endpoint moves to build without a contract-first design review.

## 6. Colloquial Use Cases: How Bad Design Happens and How We Correct It

### 6.1 Vendor Approval

Bad instinct: `POST /approveVendorAndNotifyFinance` — updates vendor status, sends an email, notifies finance, starts onboarding, writes audit, maybe syncs the ERP. That is backend fusion.

Platform correction — model the durable object and transition:

```
POST /vendors/{vendor_id}/transitions
{
   "transition": "approve",
   "expected_state": "under_review",
   "idempotency_key": "client-key-123",
   "reason": "KYC and commercial checks passed"
}
```

The vendor service changes state and emits `vendor.approved`. Finance, ERP, notification, audit, and onboarding services subscribe or are orchestrated by a workflow manager. The vendor service does not need to know every downstream consumer.

### 6.2 Customer Signup With Subscription

Bad instinct: `POST /createCustomerWithSubscriptionAndBillingPlan` — fuses identity, account creation, plan selection, billing intent, notification, and provisioning.

Platform correction — split durable resources and commands:

```
POST /customers
POST /accounts
POST /subscriptions/intents
POST /provisioning-runs
```

The UI may still present one signup flow. The platform must not collapse the entire flow into one ungoverned backend function.

### 6.3 Patent Workflow or AI Labor Run

Bad instinct: `POST /runPatentWorkflowForUser` — hides actor, input artifact, workflow version, model choice, policy checks, trace, retry, cost, output artifacts, and failure states.

Platform correction — model workflow, run, artifact, policy, and event:

```
POST /workflows/{workflow_id}/runs
{
   "input_artifacts": ["artifact:123"],
   "idempotency_key": "run-key-001",
   "requested_by": "actor:456",
   "workflow_version": "v3",
   "execution_mode": "async"
}
```

The platform returns a `run_id` immediately. The run moves through `queued`, `running`, `waiting_for_input`, `completed`, `failed`, `cancelled`, or `compensation_pending`. Output artifacts are separately addressable. Events tell other systems what happened.

### 6.4 Partner Status Change

Bad instinct: `POST /updateMarketplacePartnerStatusAndSendEmail` — reveals the API was designed around a side effect. Email is not the platform fact; the platform fact is the partner state transition.

Platform correction:

```
POST /partners/{partner_id}/transitions
{
   "transition": "activate",
   "expected_state": "approved",
   "idempotency_key": "partner-activate-001"
}
```

The event `partner.activated` can trigger notification, contract activation, listing publication, analytics, and downstream marketplace indexing without fusing them into the partner service.

### 6.5 Payment or Credit Consumption

Payment-like operations require strict idempotency and ledger thinking. Wrong: `POST /chargeCustomer`.

Platform design: create a payment intent, confirm the intent, record ledger entries, emit events, and never allow retries to duplicate financial effects.

```
POST /payment-intents
POST /payment-intents/{id}/confirm
GET /ledger-entries?subject=payment-intent:{id}
```

Retries should return the prior result or a clear conflict if the same idempotency key is reused with a different payload.

## 7. Idempotency Requirements

Every mutating command must support idempotency. This is not optional platform polish. It is a correctness requirement.

| Idempotency scenario | Required behavior |
|---|---|
| First request succeeds | Execute the command, persist result, and return canonical response. |
| Same request retried | Return the same result without repeating side effects. |
| Same key, different payload | Return conflict and do not execute. |
| Request timed out but completed | Retry returns completed result. |
| Downstream effect failed | Return durable partial or failure state; do not duplicate side effects. |

The idempotency record must store the idempotency key, actor, tenant, payload hash, command type, result, created time, and expiry policy.

> **Important correction:** idempotency is not merely avoiding duplicate database rows. It must also prevent duplicate emails, duplicate jobs, duplicate workflow runs, duplicate external calls, duplicate charges, duplicate artifact generation, and duplicate event publication.

## 8. State Management Requirements

The state model must tell the service what is lawful. The service must not privately decide state through scattered conditionals.

| Transition | From | To | Emits | Typical side-effect request |
|---|---|---|---|---|
| submit | draft | submitted | `application.submitted` | Start review workflow. |
| request_info | under_review | needs_information | `application.info_requested` | Notify applicant. |
| approve | under_review | approved | `application.approved` | Issue credential or activate account. |
| reject | under_review | rejected | `application.rejected` | Notify applicant and close tasks. |
| withdraw | submitted / under_review | withdrawn | `application.withdrawn` | Cancel active tasks. |

Avoid boolean state explosion. If the object has `isApproved`, `isSubmitted`, `isActive`, `isDeleted`, `needsReview`, `hasFailed`, and `isVerified`, the lifecycle has already escaped the model. Replace scattered booleans with an explicit status and controlled transitions.

## 9. Unhappy Path Requirements

Failure is not an exception afterthought. Failure is part of the platform grammar. A caller, workflow, agent, or support engineer must be able to understand what failed, whether it can be retried, and what action is required.

| Failure type | Platform modeling requirement |
|---|---|
| validation_failed | Return field-level or rule-level errors with required corrections. |
| authorization_denied | Return policy reason class, not sensitive internal policy details. |
| policy_blocked | Return required actions or obligations when safe. |
| dependency_unavailable | Declare retryability, retry-after, and current state. |
| external_call_failed | Persist failure state and avoid duplicate external calls. |
| partial_success | Expose completed steps, pending steps, and compensation requirements. |
| manual_review_required | Create task or workflow state; do not leave hidden limbo. |
| dead_lettered | Preserve event/message and expose remediation path. |

```json
{
     "error": {
        "code": "POLICY_BLOCKED",
        "message": "Application cannot be submitted until required evidence is attached.",
        "recoverable": true,
        "required_actions": [
          {"action": "attach_evidence", "resource_type": "identity_document"}
        ],
        "trace_id": "tr_123"
     }
}
```

## 10. Events, Notifications, and Side Effects

Events and notifications are not the same thing. An event is a durable platform fact. A notification is a delivery attempt over a channel. Do not fuse them.

| Concept | Meaning | Example |
|---|---|---|
| Event | Something happened in the platform. | `application.approved` |
| Notification | Tell someone something. | Email delivered to applicant |
| Command | A request to do something. | `ApproveApplication` |
| Workflow step | A managed part of a longer process. | Run compliance review |
| Side effect | A consequence triggered after state change. | Sync partner record to CRM |

Use the outbox pattern: when a service changes state and emits an event, write the state change and event record durably, publish asynchronously. Use the inbox pattern on consumers so the same event cannot be processed twice.

## 11. Security and Identity Requirements

Security must be modeled as a first-class platform surface. It cannot be sprinkled inside handlers. Every API must explicitly answer who is acting, in what tenant or world, on what resource, under what authority, with what scopes, through what policy, and with what obligations.

| Security concept | Required question |
|---|---|
| Authentication | Who is the actor? |
| Authorization | What action is the actor allowed to perform? |
| Tenancy | In which organization, marketplace, world, or customer boundary is this action occurring? |
| Delegation | Is the actor acting for self, another user, an agent, a workflow, or a service account? |
| Scope | What capability was granted to this token/session/client? |
| Policy | What contextual rule applies now? |
| Obligation | What must happen if access is allowed? |
| Audit | What must be recorded for governance and support? |

Avoid hardcoding role checks such as `if user.role == admin`. The correct model is: **can actor X perform action Y on resource Z in context C?** This allows human users, agents, workflows, service accounts, marketplace operators, partner systems, and compiler processes to coexist without corrupting the API surface.

## 12. Observability Requirements

Logging is not observability. Logging is text. Observability is the ability to reconstruct causality.

| Required record | Purpose |
|---|---|
| Command log | What was requested, by whom, with what idempotency key. |
| State transition log | What changed, from what state to what state. |
| Event log | What facts were emitted and what consumers saw them. |
| Policy log | What decision was made and what obligations were required. |
| Trace log | How request, command, workflow, event, and side effects connect. |

Every platform execution must carry `request_id`, `command_id`, `idempotency_key`, `correlation_id`, `causation_id`, `actor_id`, `tenant_id`, `resource_id`, `event_id`, `workflow_run_id`, and `policy_decision_id` where applicable.

## 13. Loose Coupling: The Correct Interpretation

Loose coupling does not mean weak contracts, random events, vague schemas, and everyone doing whatever they want. That is entropy. The paradox of platform engineering: to be loosely coupled internally, we must be strongly modeled at the boundary. Strong boundary contracts allow internal implementation to evolve safely.

| Bad loose coupling | Good loose coupling |
|---|---|
| No clear contract. | Explicit schemas and versioned contracts. |
| Random event names and payloads. | Canonical events with `event_id`, `type`, `version`, `subject`, `producer`, and causality. |
| Consumers query producer databases. | Consumers subscribe to events or use public APIs. |
| Backend services call each other directly for every side effect. | State owner emits facts; subscribers react through contracts. |
| No ownership. | Clear resource ownership and lifecycle authority. |

## 14. Required Design Patterns

| Pattern | When to use | What it prevents |
|---|---|---|
| Resource-command-event separation | For every important mutation. | Workflow fusion and hidden side effects. |
| State transition API | For lifecycle objects. | Illegal state changes and boolean explosion. |
| Idempotent command handler | For every mutation. | Duplicate records, jobs, payments, notifications. |
| Outbox pattern | When state change emits events. | DB updated but event not published. |
| Inbox pattern | For event consumers. | Duplicate event processing. |
| Saga / process manager | For long-running multi-step workflows. | Controller-based orchestration spaghetti. |
| Policy decision / enforcement split | For authorization and governance. | Scattered security conditionals. |
| Contract-first design | Before build starts. | Implementation-shaped APIs. |
| Consumer-driven contract tests | For key clients and partners. | Breaking downstream consumers silently. |
| Extension points | For variation across customers or worlds. | Custom branches and customer-specific endpoints. |

## 15. Pitfalls to Avoid

**15.1 Endpoint-per-screen.** If the API looks like the UI, the UI is driving the platform contract — backwards. The UI can compose platform primitives; it should not define them.
```
Bad:  GET /dashboardPageData
Bad:  POST /saveStepThreeForm
Good: GET /applications/{id}
Good: GET /tasks?assignee=user:123
Good: GET /events?subject=application:{id}
```

**15.2 Endpoint-per-customer.** Customer variation should not create customer-specific endpoints. Use policy, configuration, workflow definitions, metadata, and extension hooks.
```
Bad:  POST /createPartnerForHealthcareMarketplace
Bad:  POST /createPartnerForBankingMarketplace
Good: POST /partners
Good: POST /partner-applications
Good: POST /partner-applications/{id}/transitions
```

**15.3 Hidden side effects.** An endpoint that secretly updates state, sends email, starts workflow, writes audit, calls billing, and syncs CRM is not a platform API — it is a black box.

**15.4 Synchronous everything.** The caller should not wait for everything. Separate immediate validation, command acceptance, async workflow, eventual result, and event notification.
```json
{
     "status": "accepted",
     "run_id": "run_123",
     "state": "pending",
     "links": {"self": "/runs/run_123"}
}
```

**15.5 Internal services exposed as public contracts.** Internal service boundaries may evolve. Public platform contracts must be stable. Never expose internal microservice shape directly to external clients, agents, or long-lived platform consumers.

## 16. API Design Gate: Mandatory Checklist

No API endpoint may proceed to implementation until the design owner answers the following questions in writing:

1. What durable platform object does this endpoint belong to?
2. Is this a resource, command, query, transition, event, notification, or workflow run?
3. What actor, tenant, scope, and policy model applies?
4. What idempotency key is required and how is result replay handled?
5. What state transition occurs, if any?
6. What are the allowed previous states and resulting states?
7. What are the unhappy paths and recovery actions?
8. What events are emitted?
9. Which side effects are synchronous and which are asynchronous?
10. What audit and trace records are written?
11. What downstream systems are intentionally not coupled to this endpoint?
12. How will this support the second, third, and fourth use case?
13. What is the versioning strategy?
14. What extension points exist for marketplace, customer, workflow, or policy variation?

*(Numbered 1–14 here; the source document numbers this list 13–26 continuing a document-wide sequence — renumbered locally for clarity, content unchanged.)*

## 17. One-Page API Contract Template

See `docs/standards/api-contract-template.md` for a ready-to-copy version of this table.

| Field | Required content |
|---|---|
| API surface name | Human-readable name of the surface. |
| Resource | Durable object owned or affected. |
| Kind | Resource, command, query, transition, event, notification, workflow run. |
| Primary actor | Human, agent, workflow, service, partner, compiler, marketplace operator. |
| Tenant boundary | Organization, world, marketplace, customer, region, or other boundary. |
| Allowed states | Valid source and target states. |
| Preconditions | Validation, policy, evidence, and dependency requirements. |
| Postconditions | State changes, artifacts created, events emitted. |
| Idempotency rule | Key, payload hash, replay, conflict, expiry. |
| Synchronous result | What is returned immediately. |
| Asynchronous events | Events emitted and their schema versions. |
| Failure modes | Recoverable and non-recoverable errors. |
| Retry behavior | Safe retries, retry-after, duplicate prevention. |
| Compensation behavior | Rollback, reversal, cancellation, manual review. |
| Security policy | AuthN, AuthZ, scopes, tenancy, delegation, obligations. |
| Audit requirements | Records that must be persisted. |
| Observability fields | Trace, correlation, causation, command, event, workflow IDs. |
| Version | API, schema, event, and workflow versioning approach. |
| Extension points | Policy hooks, workflow hooks, subscribers, schema extensions. |
| Non-goals | What this endpoint explicitly must not do. |

## 18. Non-Goals: The Most Important Section

Every API contract must include non-goals. This is how we stop tight coupling before it enters code.

- This endpoint does not send emails directly.
- This endpoint does not call billing directly unless it owns a payment intent or ledger command.
- This endpoint does not know all downstream consumers.
- This endpoint does not encode marketplace-specific rules in code.
- This endpoint does not expose internal service structure.
- This endpoint does not bypass policy evaluation.
- This endpoint does not mutate state without an auditable command record.
- This endpoint does not emit unversioned events.

## 19. Engineering Review Rubric

| Score | Meaning | Action |
|---|---|---|
| 0 | Backend function disguised as API. | Reject. Redesign from resource/command/state/event model. |
| 1 | Usable for one screen or one workflow only. | Reject or send back for platform modeling. |
| 2 | Some platform qualities but missing idempotency, state, security, or events. | Hold. Must complete design gate. |
| 3 | Platform-shaped and safe for current use cases. | Approve with review notes. |
| 4 | Reusable, idempotent, observable, evented, policy-governed, versioned. | Approve. Candidate reference pattern. |
| 5 | Reference-grade receptor surface; extensible across agents, workflows, marketplaces, and future consumers. | Promote as standard pattern. |

## 20. Final Directive to Engineering

The engineering organization must stop treating APIs as quick pipes into backend code. Every endpoint is a public act of platform modeling. Once released, it becomes part of the grammar by which users, agents, workflows, partners, marketplaces, and future systems interact with the platform.

**Standard:** API surfaces must be object-centered, command-aware, state-explicit, idempotent, event-emitting, policy-governed, observable, composable, versioned, extension-ready, and failure-literate.

> **Closing instruction:** Build surfaces, not scripts. Model receptors, not shortcuts. Let the backend serve the platform contract, not corrupt it.
