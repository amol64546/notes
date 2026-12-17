# Story specs — generated index

Regenerate with `scripts/explode-jira-plan.py`. Don't hand-edit this file.

## Epic 0 — Evidence, Inventory & Ownership

- [STORY-0.1-inventory-all-keycloak-realms-clients-and-grant-types](EPIC-0-evidence-inventory-ownership/STORY-0.1-inventory-all-keycloak-realms-clients-and-grant-types.md)
- [STORY-0.2-decode-and-document-every-current-token-class](EPIC-0-evidence-inventory-ownership/STORY-0.2-decode-and-document-every-current-token-class.md)
- [STORY-0.3-inventory-external-provider-connections-and-credential-stora](EPIC-0-evidence-inventory-ownership/STORY-0.3-inventory-external-provider-connections-and-credential-stora.md)
- [STORY-0.4-audit-vault-policies-and-identity-bindings](EPIC-0-evidence-inventory-ownership/STORY-0.4-audit-vault-policies-and-identity-bindings.md)
- [STORY-0.5-confirm-whether-chitra-exists-as-a-running-service](EPIC-0-evidence-inventory-ownership/STORY-0.5-confirm-whether-chitra-exists-as-a-running-service.md)
- [STORY-0.6-produce-as-built-data-flow-trust-boundary-diagram](EPIC-0-evidence-inventory-ownership/STORY-0.6-produce-as-built-data-flow-trust-boundary-diagram.md)
- [STORY-0.7-spike-read-tedaas-key-custody-code-determine-required-signin](EPIC-0-evidence-inventory-ownership/STORY-0.7-spike-read-tedaas-key-custody-code-determine-required-signin.md)
- [STORY-0.8-spike-read-noderelationcreationv2consumer-java](EPIC-0-evidence-inventory-ownership/STORY-0.8-spike-read-noderelationcreationv2consumer-java.md)
- [STORY-0.9-spike-confirm-no-live-inbound-webhook-integrations-exist](EPIC-0-evidence-inventory-ownership/STORY-0.9-spike-confirm-no-live-inbound-webhook-integrations-exist.md)

## Epic 1 — Human IAM & Token Hygiene

- [STORY-1.1-disable-direct-access-grant-ropc-on-all-production-clients-r](EPIC-1-human-iam-token-hygiene/STORY-1.1-disable-direct-access-grant-ropc-on-all-production-clients-r.md)
- [STORY-1.10-retire-the-standalone-2fa-controller-existing-users-re-enrol](EPIC-1-human-iam-token-hygiene/STORY-1.10-retire-the-standalone-2fa-controller-existing-users-re-enrol.md)
- [STORY-1.11-decision-retire-email-otp-login-endpoints-in-favor-of-keyclo](EPIC-1-human-iam-token-hygiene/STORY-1.11-decision-retire-email-otp-login-endpoints-in-favor-of-keyclo.md)
- [STORY-1.12-mandatory-secret-redaction-logging-hook](EPIC-1-human-iam-token-hygiene/STORY-1.12-mandatory-secret-redaction-logging-hook.md)
- [STORY-1.13-force-session-token-revocation-on-user-deactivation-or-tenan](EPIC-1-human-iam-token-hygiene/STORY-1.13-force-session-token-revocation-on-user-deactivation-or-tenan.md)
- [STORY-1.14-realm-configuration-as-code-with-drift-detection](EPIC-1-human-iam-token-hygiene/STORY-1.14-realm-configuration-as-code-with-drift-detection.md)
- [STORY-1.15-spike-define-cause-specific-401-signaling-contract](EPIC-1-human-iam-token-hygiene/STORY-1.15-spike-define-cause-specific-401-signaling-contract.md)
- [STORY-1.16-fast-follow-risk-based-mfa-step-up-trigger](EPIC-1-human-iam-token-hygiene/STORY-1.16-fast-follow-risk-based-mfa-step-up-trigger.md)
- [STORY-1.2-authorization-code-pkce-via-backend-for-frontend](EPIC-1-human-iam-token-hygiene/STORY-1.2-authorization-code-pkce-via-backend-for-frontend.md)
- [STORY-1.3-oauth-device-authorization-grant-for-constrained-clis](EPIC-1-human-iam-token-hygiene/STORY-1.3-oauth-device-authorization-grant-for-constrained-clis.md)
- [STORY-1.4-dedicated-production-realms-lock-master-to-admin-one-scoped-](EPIC-1-human-iam-token-hygiene/STORY-1.4-dedicated-production-realms-lock-master-to-admin-one-scoped-.md)
- [STORY-1.5-short-access-token-lifetime-refresh-rotation-reuse-detection](EPIC-1-human-iam-token-hygiene/STORY-1.5-short-access-token-lifetime-refresh-rotation-reuse-detection.md)
- [STORY-1.6-cause-specific-401-handling](EPIC-1-human-iam-token-hygiene/STORY-1.6-cause-specific-401-handling.md)
- [STORY-1.7-resource-server-validation-profile](EPIC-1-human-iam-token-hygiene/STORY-1.7-resource-server-validation-profile.md)
- [STORY-1.8-server-side-tenant-world-resolution](EPIC-1-human-iam-token-hygiene/STORY-1.8-server-side-tenant-world-resolution.md)
- [STORY-1.9-mfa-step-up-authentication-flow](EPIC-1-human-iam-token-hygiene/STORY-1.9-mfa-step-up-authentication-flow.md)

## Epic 2 — Workload Identity & Enforcement

- [STORY-2.1-lock-the-spiffe-id-trust-domain-naming-convention-istio-toda](EPIC-2-workload-identity-enforcement/STORY-2.1-lock-the-spiffe-id-trust-domain-naming-convention-istio-toda.md)
- [STORY-2.10-stand-up-ha-spire-server-tier-and-datastore](EPIC-2-workload-identity-enforcement/STORY-2.10-stand-up-ha-spire-server-tier-and-datastore.md)
- [STORY-2.11-deploy-spire-agent-and-node-attestation](EPIC-2-workload-identity-enforcement/STORY-2.11-deploy-spire-agent-and-node-attestation.md)
- [STORY-2.12-workload-attestation-selectors-matching-the-locked-id-conven](EPIC-2-workload-identity-enforcement/STORY-2.12-workload-attestation-selectors-matching-the-locked-id-conven.md)
- [STORY-2.13-cutover-swap-envoys-certificate-source-from-istio-managed-to](EPIC-2-workload-identity-enforcement/STORY-2.13-cutover-swap-envoys-certificate-source-from-istio-managed-to.md)
- [STORY-2.14-default-deny-networkpolicy-per-namespace](EPIC-2-workload-identity-enforcement/STORY-2.14-default-deny-networkpolicy-per-namespace.md)
- [STORY-2.2-enforce-mtls-strict-mesh-wide](EPIC-2-workload-identity-enforcement/STORY-2.2-enforce-mtls-strict-mesh-wide.md)
- [STORY-2.3-separate-trust-domains-for-production-vs-non-production](EPIC-2-workload-identity-enforcement/STORY-2.3-separate-trust-domains-for-production-vs-non-production.md)
- [STORY-2.4-registration-reconciler-tying-workload-selectors-to-the-capa](EPIC-2-workload-identity-enforcement/STORY-2.4-registration-reconciler-tying-workload-selectors-to-the-capa.md)
- [STORY-2.5-envoyfilter-based-peps-jwt-authn-ext-authz-breath-validator](EPIC-2-workload-identity-enforcement/STORY-2.5-envoyfilter-based-peps-jwt-authn-ext-authz-breath-validator.md)
- [STORY-2.6-istio-egress-gateway-as-the-controlled-egress-gateway](EPIC-2-workload-identity-enforcement/STORY-2.6-istio-egress-gateway-as-the-controlled-egress-gateway.md)
- [STORY-2.7-identity-header-sanitization-envoy-delete-tenantidextractor](EPIC-2-workload-identity-enforcement/STORY-2.7-identity-header-sanitization-envoy-delete-tenantidextractor.md)
- [STORY-2.8-artifact-attestation-at-admission-fast-follow](EPIC-2-workload-identity-enforcement/STORY-2.8-artifact-attestation-at-admission-fast-follow.md)
- [STORY-2.9-non-mesh-enforcement-sdk](EPIC-2-workload-identity-enforcement/STORY-2.9-non-mesh-enforcement-sdk.md)

## Epic 3 — Capability Registry, PDP, STS, Resolve, Approval & Entitlement

- [STORY-3.1-capability-registry-with-draft-approval-workflow](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.1-capability-registry-with-draft-approval-workflow.md)
- [STORY-3.2-pdp-spicedb-opa-composition-entitlement-input-built-as-a-plu](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.2-pdp-spicedb-opa-composition-entitlement-input-built-as-a-plu.md)
- [STORY-3.3-mobius-sts-breath-jwts-with-human-delegation-claims](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.3-mobius-sts-breath-jwts-with-human-delegation-claims.md)
- [STORY-3.4-redis-backed-one-use-replay-store-with-corrected-role-split](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.4-redis-backed-one-use-replay-store-with-corrected-role-split.md)
- [STORY-3.5-emergency-policy-epoch-revocation](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.5-emergency-policy-epoch-revocation.md)
- [STORY-3.6-resolve-service](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.6-resolve-service.md)
- [STORY-3.7-issuer-registry](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.7-issuer-registry.md)
- [STORY-3.8-human-approval-service-extends-existing-acl-accessibility-re](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.8-human-approval-service-extends-existing-acl-accessibility-re.md)
- [STORY-3.9-entitlement-service-fast-follow](EPIC-3-capability-registry-pdp-sts-resolve-approval-entitlement/STORY-3.9-entitlement-service-fast-follow.md)

## Epic 4 — Credential & Execution Broker

- [STORY-4.1-broker-core-request-validation-connection-resolution-sole-on](EPIC-4-credential-execution-broker/STORY-4.1-broker-core-request-validation-connection-resolution-sole-on.md)
- [STORY-4.2-broker-shard-external-llm-api-providers](EPIC-4-credential-execution-broker/STORY-4.2-broker-shard-external-llm-api-providers.md)
- [STORY-4.3-broker-shard-financial-payment-providers](EPIC-4-credential-execution-broker/STORY-4.3-broker-shard-financial-payment-providers.md)
- [STORY-4.4-broker-shard-blockchain-signing-path](EPIC-4-credential-execution-broker/STORY-4.4-broker-shard-blockchain-signing-path.md)
- [STORY-4.5-outbound-connector-definitions](EPIC-4-credential-execution-broker/STORY-4.5-outbound-connector-definitions.md)
- [STORY-4.6-cause-specific-provider-response-handling](EPIC-4-credential-execution-broker/STORY-4.6-cause-specific-provider-response-handling.md)
- [STORY-4.7-inbound-webhook-validation-fast-follow-confirm-assumption-fi](EPIC-4-credential-execution-broker/STORY-4.7-inbound-webhook-validation-fast-follow-confirm-assumption-fi.md)

## Epic 5 — Secrets, API-Key & Signing-Key Lifecycle

- [STORY-5.1-reconfigure-vault-policies-to-bind-workload-spiffe-identity](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.1-reconfigure-vault-policies-to-bind-workload-spiffe-identity.md)
- [STORY-5.2-eliminate-recoverable-end-user-password-storage](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.2-eliminate-recoverable-end-user-password-storage.md)
- [STORY-5.3-credential-provisioning-controller-programmatic-path](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.3-credential-provisioning-controller-programmatic-path.md)
- [STORY-5.4-credential-provisioning-controller-interactive-path](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.4-credential-provisioning-controller-interactive-path.md)
- [STORY-5.5-zero-downtime-api-key-rotation-state-machine](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.5-zero-downtime-api-key-rotation-state-machine.md)
- [STORY-5.6-kms-hsm-for-non-exportable-sts-signing-keys](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.6-kms-hsm-for-non-exportable-sts-signing-keys.md)
- [STORY-5.7-eliminate-undocumented-permanent-bootstrap-keys](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.7-eliminate-undocumented-permanent-bootstrap-keys.md)
- [STORY-5.8-vault-policy-hard-binding-to-broker-spiffe-identity-only-ind](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.8-vault-policy-hard-binding-to-broker-spiffe-identity-only-ind.md)
- [STORY-5.9-connection-lifecycle-reauthorization-recovery-suspend-revoke](EPIC-5-secrets-api-key-signing-key-lifecycle/STORY-5.9-connection-lifecycle-reauthorization-recovery-suspend-revoke.md)

## Epic 6 — Non-API Execution Surfaces & Blockchain Signing

- [STORY-6.1-dynamic-database-credentials](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.1-dynamic-database-credentials.md)
- [STORY-6.2-queue-kafka-job-reference-pattern-with-fresh-authority-per-b](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.2-queue-kafka-job-reference-pattern-with-fresh-authority-per-b.md)
- [STORY-6.3-brokered-object-store-access](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.3-brokered-object-store-access.md)
- [STORY-6.4-least-privilege-repository-package-registry-access](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.4-least-privilege-repository-package-registry-access.md)
- [STORY-6.5-isolate-model-gpu-containers-from-broker-vault-access](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.5-isolate-model-gpu-containers-from-broker-vault-access.md)
- [STORY-6.6-local-execution-sandbox-supervisor](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.6-local-execution-sandbox-supervisor.md)
- [STORY-6.7-remote-signing-service-all-six-17-9-controls](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.7-remote-signing-service-all-six-17-9-controls.md)
- [STORY-6.8-human-task-approval-with-intent-hashing-delivered-via-human-](EPIC-6-non-api-execution-surfaces-blockchain-signing/STORY-6.8-human-task-approval-with-intent-hashing-delivered-via-human-.md)

## Epic 7 — Chitra Evidence Plane

- [STORY-7.1-hash-chained-evidence-ingestion](EPIC-7-chitra-evidence-plane/STORY-7.1-hash-chained-evidence-ingestion.md)
- [STORY-7.2-wire-evidence-emission-into-all-seven-emitting-components](EPIC-7-chitra-evidence-plane/STORY-7.2-wire-evidence-emission-into-all-seven-emitting-components.md)
- [STORY-7.3-audit-access-api-with-its-own-pdp-enforced-permissions](EPIC-7-chitra-evidence-plane/STORY-7.3-audit-access-api-with-its-own-pdp-enforced-permissions.md)
- [STORY-7.4-blockchain-checkpoint-anchoring-optional](EPIC-7-chitra-evidence-plane/STORY-7.4-blockchain-checkpoint-anchoring-optional.md)

## Epic 8 — Retirement & Conformance (trimmed — pre-production, no coexistence period needed)

- [STORY-8.2-automate-the-full-conformance-suite-as-a-ci-gate](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.2-automate-the-full-conformance-suite-as-a-ci-gate.md)
- [STORY-8.3-retire-the-legacy-login-facade-ropc-path-and-both-refresh-en](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.3-retire-the-legacy-login-facade-ropc-path-and-both-refresh-en.md)
- [STORY-8.4-adversarial-verification-pass](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.4-adversarial-verification-pass.md)
- [STORY-8.5-decommission-mobius-iam-service-legacy-login-refresh-endpoin](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.5-decommission-mobius-iam-service-legacy-login-refresh-endpoin.md)
- [STORY-8.6-decommission-the-standalone-2fa-controller](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.6-decommission-the-standalone-2fa-controller.md)
- [STORY-8.7-delete-tenantidextractor-and-legacy-header-trust-code](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.7-delete-tenantidextractor-and-legacy-header-trust-code.md)
- [STORY-8.8-switch-ci-security-scanning-from-passive-only-to-active](EPIC-8-retirement-conformance-trimmed-pre-production-no-coexistence/STORY-8.8-switch-ci-security-scanning-from-passive-only-to-active.md)

## Epic 9 — SpiceDB Schema Migration (split: 9.1 launch-critical, 9.2–9.5 fast-follow)

- [STORY-9.1-remove-credentials-web3-wallets-ledger-authority-from-the-ge](EPIC-9-spicedb-schema-migration-split-9-1-launch-critical-9-2-9-5-f/STORY-9.1-remove-credentials-web3-wallets-ledger-authority-from-the-ge.md)
- [STORY-9.2-implement-computed-permissions-with-traversals-for-ownership](EPIC-9-spicedb-schema-migration-split-9-1-launch-critical-9-2-9-5-f/STORY-9.2-implement-computed-permissions-with-traversals-for-ownership.md)
- [STORY-9.3-implement-generic-abac-caveats-including-a-jurisdiction-cave](EPIC-9-spicedb-schema-migration-split-9-1-launch-critical-9-2-9-5-f/STORY-9.3-implement-generic-abac-caveats-including-a-jurisdiction-cave.md)
- [STORY-9.4-gate-whole-organization-tenant-as-subject-grants-on-sensitiv](EPIC-9-spicedb-schema-migration-split-9-1-launch-critical-9-2-9-5-f/STORY-9.4-gate-whole-organization-tenant-as-subject-grants-on-sensitiv.md)
- [STORY-9.5-shadow-comparison-cutover-fast-follow](EPIC-9-spicedb-schema-migration-split-9-1-launch-critical-9-2-9-5-f/STORY-9.5-shadow-comparison-cutover-fast-follow.md)
