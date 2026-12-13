---
name: auction-prepush-review
description: "Run pre-push verification checks, architecture boundary validation, security/secrets scan, and spec/migration sync checks before committing or pushing."
---

# Auction Platform Pre-Push Review

Execute this checklist before committing, pushing, or opening a PR:

## 1. Automated Build & Architecture Gates
- **Backend Compile & Full Tests:**
  ```bash
  cd Backend && mvn clean compile && mvn test
  ```
  - Must report `Failures: 0, Errors: 0, Skipped: 0`.
  - Confirm `ArchitectureBoundaryTest` passes `14/14` (layer isolation, DFS acyclic DAG, Integration Event records, `@Version` on core entities, package-private `*JpaRepository`).
- **Frontend Production Build (when `Frontend/` changed):**
  ```bash
  cd Frontend && npm run build
  ```

## 2. Diff & Policy Audit
- Run `git status -s` and `git diff --stat`:
  - Verify `.env`, `.env.*`, `deploy/.env`, and 3rd-party `.agents/skills/*` are **not** tracked or staged.
  - Verify symlinks `CLAUDE.md -> AGENTS.md` and `GEMINI.md -> AGENTS.md` remain intact.
- **Database Migrations:** Any new column, index, or table in JPA entities has a matching Flyway script under `Backend/src/main/resources/db/migration/V*.sql`.
- **i18n:** Any new `ErrorCode` or `DomainErrorCode` has matching keys in both `messages_vi.properties` and `messages_en.properties`.
- **Spec Sync:** Behavior, pricing, status, RBAC, or error-contract changes have a `docs/update/<YYYYMMDDHHMMSS>-<module>.md` entry.
