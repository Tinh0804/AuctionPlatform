---
name: change-delivery
description: "Orchestrate feature, refactor, and configuration delivery across Backend and Frontend."
type: workflow
applies_when: [feature-request, refactor-request, configuration-change]
priority: normal
enforcement: procedural
skills: [auction-conventions, auction-spec-sync, test-driven-development]
rules: [engineering, secure-coding, git-and-commits, communication-and-output]
constraints: [repository-safety, secrets-and-external-access, resource-budgets]
---

# Workflow: Change Delivery (Feature / Refactor / Config)

1. **Context Load:** Load `.agents/constraints/*.md`, `.agents/rules/*.md`, `.agents/instructions/working-method.md`, `.agents/memory/{decisions,preferences}.md`, and `auction-conventions`.
2. **Scope & Gate Check:** Identify affected bounded contexts (`docs/architecture/module-boundaries.md`), Frontend modules, and specs (`docs/specs/`). Check Approval Gates `G1`–`G7` in `working-method.md` before changing DTOs, DB schemas, RBAC, or financial rules.
3. **Design & Tests First:** Outline minimal changes; write/update unit/integration tests for new domain invariants or API contracts.
4. **Implement & Spec Sync:** Apply atomic changes, run `auction-spec-sync` (`docs/update/<YYYYMMDDHHMMSS>-<module>.md`) if user behavior, pricing, limits, statuses, or error contracts changed.
5. **Verify & Report:** Run commands from `.agents/instructions/runbook.md` after final edit (`ArchitectureBoundaryTest`, `mvn clean compile && mvn test`, `npm run build`). Do not commit/push unless explicitly requested.
