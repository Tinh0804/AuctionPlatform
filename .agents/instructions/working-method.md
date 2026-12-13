# Working Method — 5 Phases, 7 Approval Gates & Definition of Done

## 1. 5-Phase Execution Workflow

1. **Discover:** Read only relevant bounded context files (`presentation`, `application`, `domain`, `infrastructure`), `.agents/memory/{decisions,preferences}.md`, and the matching workflow/skills (`applies_when`).
2. **Plan:** For multi-step, architectural, or ambiguous changes, clarify unknowns (1 question at a time via `/grill-me`), align on a clear plan with verification steps, and obtain approval at any triggered Approval Gate before writing code.
3. **Implement:** Make minimal, atomic edits adhering to Clean DDD v3.0, existing helpers, and `design` conventions. Record behavioral changes in `docs/update/` when applicable.
4. **Verify:** Run focused tests during iteration and the full applicable suite (`mvn test`, `ArchitectureBoundaryTest`, `npm run build`) **after the final edit**.
5. **Report:** Summarize changed files with clickable links, exact command results observed, open risks/migrations, and leave Git commit/push to explicit user request.

## 2. The 7 Approval Gates (Stop & Ask First)

| Gate | Trigger | Required Before Proceeding |
| :---: | :--- | :--- |
| **G1** | Breaking API / DTO / WebSocket contract change | Explicit user confirmation of endpoint & payload changes |
| **G2** | Database schema / PostgreSQL enum / Flyway migration change | Approval of schema impact & rollback/migration plan |
| **G3** | Auth, JWT, SecurityConfig, RBAC, or `.env` access | Explicit approval before modifying security posture or reading secrets |
| **G4** | Financial rules (Wallet, Escrow, PlatformFee, Deposit, Dispute payout) | Clear specification check against `docs/specs/` & unit test plan |
| **G5** | Deleting files, directories, or disabling tests | User confirmation of exact paths to delete |
| **G6** | Adding or upgrading Maven/npm dependencies | Explanation of reason + pinned version approved by user |
| **G7** | Git commit, push, merge into `develop`/`main`, or production deploy | Explicit user command |

## 3. Definition of Done (DoD)

- [ ] Code compiles cleanly (`cd Backend && mvn clean compile`) and Frontend builds (`cd Frontend && npm run build`) when touched.
- [ ] `ArchitectureBoundaryTest` passes `14/14` with zero violations.
- [ ] Relevant unit/integration tests pass after the final edit (0 skipped, 0 relaxed assertions).
- [ ] No hardcoded secrets, debug logs, or unused legacy code added.
- [ ] `docs/update/` entry added for behavior/pricing/status/error-contract changes; `.agents/memory/decisions.md` or `docs/adr/` updated for non-obvious design choices.
