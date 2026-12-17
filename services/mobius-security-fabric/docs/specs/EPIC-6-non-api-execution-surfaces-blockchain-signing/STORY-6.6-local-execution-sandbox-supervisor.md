---
story_id: "6.6"
epic: 6
title: "Local-execution sandbox/supervisor"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.6 — Local-execution sandbox/supervisor

- **Owner:** Backend Eng · **Points:** 13 · **Labels:** `epic-6`, `closes-SC-I9`, `closes-SC-G6`
- **Design:** Build a supervisor that wraps any locally-executed agent process with an executable/artifact allowlist (only pre-approved binaries/scripts may run), filesystem isolation (restricted mount namespace / chroot-style boundary limiting writable and readable paths), network isolation (default-deny egress with explicit allowlisted destinations), resource constraints (CPU/memory/process-count ceilings), syscall constraints (seccomp-style filtering blocking dangerous syscall classes), and output redaction on anything captured from stdout/stderr/logs before it's surfaced or persisted. Critically, provider credentials passed to a general agent process must be scoped and injected per-job rather than sprayed as ambient environment variables readable by every process in that environment — credentials should be delivered through the same brokered/short-lived mechanisms used elsewhere (§5.7/§5.10), not baked into the process environment wholesale.
- **AC:** an attempt to execute a binary or script not on the allowlist is blocked before it runs; an attempt to write outside the sandbox's permitted filesystem paths fails; an attempt to open a network connection to a non-allowlisted destination is blocked; a process inspecting its own environment variables cannot read another job's provider credentials, only its own scoped set (or none, if delivered out-of-band); captured output containing a credential-shaped string is redacted before being logged or returned; the sandbox-escape attempt test suite (allowlist bypass, filesystem escape, syscall abuse, network egress bypass) passes in full (§25 t.41).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
