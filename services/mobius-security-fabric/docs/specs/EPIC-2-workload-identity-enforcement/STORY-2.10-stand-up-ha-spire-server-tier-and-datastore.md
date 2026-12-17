---
story_id: "2.10"
epic: 2
title: "Stand up HA SPIRE Server tier and datastore"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.10 — Stand up HA SPIRE Server tier and datastore

- **Owner:** Platform Eng · **Points:** 8 · **Labels:** `epic-2`, `spire-build`, `parallel-with-epic-3`, `depends-on-2.1`
- **Design:** Deploy the SPIRE Server tier with ≥3 replicas backed by an HA Postgres datastore, per §4.3's availability target — this is a root-of-trust service and must be operated with certificate-authority-grade rigor: least-privilege, named/audited admin access (no broad cluster-admin), auditable change control on registration entries and trust-bundle changes, and network/namespace isolation from general workload namespaces (its own namespace, not co-located with application workloads). This tier is built in parallel with the rest of §5 — it does not block, and is not blocked by, stories 2.2–2.9 or Epic 3, per §3's technology-decision table (SPIRE is decided-and-built-in-Phase-1, with Istio's CA as the interim issuer so everything else can proceed). Trust-bundle and signing-key material must be HSM/KMS-protected per source spec §6.6, and this story should also settle whether federation/additional trust domains (per-marketplace isolation, non-Kubernetes workload support) are built now as part of this tier or explicitly deferred, per story 2.1's open-scope decision.
- **AC:** an HA failover test (kill one of the ≥3 replicas) shows no disruption to identity issuance for running or newly-registering workloads; administrative access to the SPIRE Server tier is scoped to a named, audited role distinct from general cluster-admin, verified by an access-review; the datastore itself survives a Postgres primary failure without data loss of registration entries (failover test against the HA datastore, not just the SPIRE Server pods); trust-bundle/signing-key material is confirmed HSM/KMS-backed, not stored as a plain Kubernetes `Secret`.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
