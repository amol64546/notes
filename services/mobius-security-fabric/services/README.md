# services/

One directory per service. Two categories, both currently placeholders:

- **New components** (`resolve`, `capability-registry`, `pdp`, `sts`,
  `broker`, `provisioning-controller`, `remote-signing-service`, `chitra`,
  `human-approval-service`, `entitlement-service`, `non-api-adapters`) — no
  existing repo, built here from scratch per the spec section noted in each
  one's `README.md`. **Every API surface in these services is a new
  capability surface** in the sense of the Chief Architect's Platform
  Engineering Design Specifications — see `docs/constitution.md` §0 and
  `docs/adr/0004-adopt-platform-api-design-standard.md` before designing
  any endpoint here, not after.
- **Pending migration** (`mobius-iam-service`, `mobius-acl-web`, `tedaas`) —
  real services that exist in their own repos today. Empty here until
  `docs/migration/SERVICE-MIGRATION-PLAN.md` has actually run. Don't add
  code to these directories before that.

Mesh config (Istio/SPIRE), Vault/KMS policy, and Redis deployment are
infra-as-code, not application services — see `infra/`, not `services/`.

Language split (once code lands): SecPlat control-plane services (Resolve,
PDP, STS, Broker, Provisioning Controller, Human Approval, Entitlement) are
unspecified in the spec beyond API contracts — pick per-service based on
team ownership (see the JIRA plan's owner-role table) and note the choice
in that service's own `AGENTS.md` once decided; don't assume Java or Go by
default.
