---
name: bug-fix
description: "Diagnose root cause, apply minimal verified fixes, and prevent regressions."
type: workflow
applies_when: [bug-report, test-failure, runtime-error]
priority: normal
enforcement: procedural
skills: [auction-conventions, systematic-debugging, verification-before-completion]
rules: [engineering, secure-coding, git-and-commits, communication-and-output]
constraints: [repository-safety, secrets-and-external-access, resource-budgets]
---

# Workflow: Bug Fix

1. **Reproduce & Trace:** Locate the exact failing class/endpoint/log, reproduce the failure (unit test or build log), and inspect `.agents/memory/decisions.md` for known pitfalls.
2. **Root Cause Isolation:** Identify the underlying invariant/concurrency/contract gap rather than masking symptoms. Respect the 2–3 retry limit in `.agents/constraints/resource-budgets.md`.
3. **Regression Test First:** Write a failing test proving the bug (anti-snipe, callback idempotency, frozen wallet, locking, routing, etc.).
4. **Minimal Fix:** Apply the smallest clean fix inside the rightful domain/application/FE layer without breaking `ArchitectureBoundaryTest` or unrelated contracts.
5. **Full Verification:** Re-run focused tests and full suite (`mvn clean compile && mvn test`, `npm run build` if FE changed) after the last edit. Add `docs/update/` note if observable rules changed.
