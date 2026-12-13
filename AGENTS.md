# Agent Instructions — Auction Platform

## Policy Loading
1. Read `.agents/constraints/*.md`, then `.agents/rules/*.md`.
2. Read `.agents/instructions/working-method.md` (5 phases, 7 Approval Gates, Definition of Done).
3. Read `.agents/memory/decisions.md` and `.agents/memory/preferences.md` before changing behavior or architecture.
4. Match the request against `.agents/workflows/*.md` (`applies_when`); load only the matching workflow and its listed `SKILL.md` files.
5. Priority on conflict: **Platform policy > Constraints > Task request > Rules > Workflow > Skills**.

## Sources of Truth (Highest to Lowest)
1. Task requirements & acceptance criteria
2. Business specs (NotebookLM `2839fe57-1272-416f-be14-419a6967a377` via `gemini-notebook-mcp` in `.mcp.json` — module index in `docs/specs/README.md`)
3. Architecture docs (`docs/adr/`, `docs/architecture/`, `Backend/ARCHITECTURE.md`)
4. Executable code & boundary/unit tests (`ArchitectureBoundaryTest`, `mvn test`)
5. Database migrations (`Backend/src/main/resources/db/migration/V*.sql`) & `application.yaml`
6. `.agents/` policies
7. `README.md` guides

See `.agents/instructions/architecture.md` for conflict resolution rules.

## Spec & Decision Sync
- Any change to user behavior, auction pricing/anti-snipe rules, escrow/fees, limits, statuses, or error contracts must record a Before/After note in `docs/update/<YYYYMMDDHHMMSS>-<module>.md` in the same commit (use `.agents/skills/auction-spec-sync/SKILL.md`).
- Record non-obvious technical/architecture choices in `.agents/memory/decisions.md` (or `docs/adr/` if cross-cutting / infrastructure / third-party).

## Runbook Baseline
| Scope | Focused check | Full check |
| :--- | :--- | :--- |
| **Backend** | `cd Backend && mvn test -Dtest=ArchitectureBoundaryTest` | `cd Backend && mvn clean compile && mvn test` |
| **Frontend** | `cd Frontend && npm run build` | `cd Frontend && npm run build` |

Full command matrix: `.agents/instructions/runbook.md`.

## Commit Policy
- **Never** create commits, push, or merge into `main`/`develop` unless explicitly requested by the user.
