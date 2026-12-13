---
name: release
description: "Prepare production releases, Flyway migration checks, and deployment readiness verification."
type: workflow
applies_when: [release, deployment-prep]
priority: normal
enforcement: procedural
skills: [auction-prepush-review, auction-spec-sync, verification-before-completion]
rules: [engineering, secure-coding, git-and-commits, communication-and-output]
constraints: [repository-safety, secrets-and-external-access, resource-budgets]
---

# Workflow: Release & Deployment Prep

1. **Approval Check:** Enforce Gates `G2` (Schema/Flyway) and `G7` (Merge/Deploy) before touching `main` or production compose files.
2. **Migration Audit:** Review `Backend/src/main/resources/db/migration/V*.sql` against PostgreSQL target schema and `deploy/README.md` (`FLYWAY_ENABLED=true` + `JPA_DDL_AUTO=validate` readiness).
3. **Full Verification:** Run `cd Backend && mvn clean compile && mvn test` and `cd Frontend && npm run build` after the final edit.
4. **Release Summary:** Document included commits, required manual migrations/env flags, and rollback procedure without executing unapproved deploys.
