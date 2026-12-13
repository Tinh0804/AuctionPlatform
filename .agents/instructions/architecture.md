# Architecture Governance — Sources of Truth & Conflict Resolution

> **Rule against duplication:** Module rosters, bounded-context DAGs, and container diagrams live exclusively in [`docs/architecture/`](../../docs/architecture/module-boundaries.md) and [`Backend/ARCHITECTURE.md`](../../Backend/ARCHITECTURE.md). This file governs precedence and conflict resolution only.

## 1. Sources of Truth (Ordered Highest to Lowest)

| Rank | Source | Location | Authoritative For |
| :---: | :--- | :--- | :--- |
| **1** | Task Requirements | Active prompt & approved plan | Scope and acceptance criteria of the current change |
| **2** | Business Specifications | NotebookLM `2839fe57-1272-416f-be14-419a6967a377` (`.mcp.json`, index in [docs/specs/README.md](../../docs/specs/README.md)) | `v2.0` rules (`BR-01..42`, `NFR-01..16`), RBAC (`rbac.md`), `ADR-01..18`, UI flows |
| **3** | Architecture & ADRs | `docs/adr/`, `docs/architecture/`, `Backend/ARCHITECTURE.md` | Layer dependencies, module DAG, event contracts, concurrency/DB strategies |
| **4** | Executable Code & Tests | `Backend/src/`, `Frontend/src/`, `ArchitectureBoundaryTest` | Verified runtime behavior and enforced structural invariants |
| **5** | Migrations & Config | `Backend/src/main/resources/db/migration/V*.sql`, `application.yaml` | Authoritative DB schema (`V1`–`V4`) and `@ConfigurationProperties` defaults |
| **6** | Agent Policies | `.agents/{constraints,rules,instructions,workflows,memory}` | Guardrails, workflows, and engineering hygiene |
| **7** | Guides | `README.md`, `deploy/README.md` | Onboarding & operational scripts |

## 2. Conflict Resolution Rules

1. **Hard Constraints Win:** `.agents/constraints/*` and platform safety rules override any task instruction unless explicitly authorized through an Approval Gate.
2. **Code vs Spec Drift:** If existing code contradicts `docs/specs/` or `docs/architecture/`:
   - For bug fixes: align code to `docs/specs/` + `docs/adr/` and add regression tests.
   - For intentional new behavior: update code **and** record a Before/After note in `docs/update/` (or a new ADR in `docs/adr/`) in the same task.
3. **Architecture Enforcement:** `ArchitectureBoundaryTest` is the mechanical gate for module boundaries, pure domain, Integration Events, `@Version`, and `@ConfigurationProperties` — never weaken a boundary test to accommodate a shortcut.
4. **Canonical References:**
   - System & Module Architecture: [system-overview.md](../../docs/architecture/system-overview.md), [module-boundaries.md](../../docs/architecture/module-boundaries.md), [data-flow-and-events.md](../../docs/architecture/data-flow-and-events.md)
   - Backend Code Guidelines: [Backend/ARCHITECTURE.md](../../Backend/ARCHITECTURE.md)
   - Decision Records: [docs/adr/README.md](../../docs/adr/README.md)
